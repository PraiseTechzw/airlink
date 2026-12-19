package com.example.core.filetransfer

import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.content.FileProvider
import com.example.core.common.FormatUtils
import com.example.domain.models.FileCategory
import com.example.domain.models.SharedFileItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Exports complete Android App Bundles (base.apk + all readable split_*.apk files)
 * into a verifiable `.apks` ZIP archive containing a real `manifest.json` with
 * package metadata, version code, signing certificate SHA-256 fingerprint,
 * and per-split SHA-256 checksums.
 *
 * Uses Play-policy compliant PackageManager lookups (no QUERY_ALL_PACKAGES).
 */
class ApkBundleExporter(private val context: Context) {

    suspend fun exportAppForTransfer(item: SharedFileItem): SharedFileItem = withContext(Dispatchers.IO) {
        if (!item.isAppApk || !item.isSplitApk || item.packageName.isNullOrBlank()) {
            return@withContext item
        }
        val pkg = item.packageName
        runCatching {
            val pm = context.packageManager
            val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(
                    pkg,
                    PackageManager.PackageInfoFlags.of(PackageManager.GET_SIGNING_CERTIFICATES.toLong())
                )
            } else {
                @Suppress("DEPRECATION")
                val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    PackageManager.GET_SIGNING_CERTIFICATES
                } else {
                    PackageManager.GET_SIGNATURES
                }
                pm.getPackageInfo(pkg, flags)
            }

            val appInfo = pkgInfo.applicationInfo ?: return@withContext item
            val basePath = appInfo.sourceDir ?: appInfo.publicSourceDir ?: return@withContext item
            val baseFile = File(basePath)
            if (!baseFile.exists() || !baseFile.canRead()) return@withContext item

            val splitFiles = appInfo.splitSourceDirs.orEmpty()
                .map { File(it) }
                .filter { it.exists() && it.canRead() }
            if (splitFiles.isEmpty()) return@withContext item

            val outDir = File(context.cacheDir, "shared").apply { mkdirs() }
            val safeLabel = FormatUtils.sanitizeFileName(item.name.removeSuffix(".apk"))
            val bundleFile = File(outDir, "${safeLabel}.apks")

            val certSha = readSigningCertSha256(pkgInfo)
            val versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                pkgInfo.longVersionCode
            } else {
                @Suppress("DEPRECATION")
                pkgInfo.versionCode.toLong()
            }

            val entriesMeta = JSONArray()
            val copyBuf = ByteArray(256 * 1024)

            ZipOutputStream(BufferedOutputStream(FileOutputStream(bundleFile), 256 * 1024)).use { zos ->
                val allParts = listOf("base.apk" to baseFile) +
                    splitFiles.map { f ->
                        FormatUtils.sanitizeFileName(f.name) to f
                    }
                for ((entryName, file) in allParts) {
                    val digest = MessageDigest.getInstance("SHA-256")
                    zos.putNextEntry(ZipEntry(entryName))
                    BufferedInputStream(FileInputStream(file), 256 * 1024).use { bis ->
                        while (true) {
                            val read = bis.read(copyBuf)
                            if (read <= 0) break
                            digest.update(copyBuf, 0, read)
                            zos.write(copyBuf, 0, read)
                        }
                    }
                    zos.closeEntry()
                    val sha = digest.digest().joinToString("") { "%02x".format(it) }
                    entriesMeta.put(JSONObject().apply {
                        put("name", entryName)
                        put("sizeBytes", file.length())
                        put("sha256", sha)
                    })
                }

                val manifest = JSONObject().apply {
                    put("format", "airlink-apks-v1")
                    put("packageName", pkg)
                    put("appName", safeLabel)
                    put("versionName", pkgInfo.versionName ?: "")
                    put("versionCode", versionCode)
                    put("signingCertSha256", certSha ?: "")
                    put("splitCount", splitFiles.size)
                    put("exportedAtMillis", System.currentTimeMillis())
                    put("apks", entriesMeta)
                }
                zos.putNextEntry(ZipEntry("manifest.json"))
                zos.write(manifest.toString(2).toByteArray(Charsets.UTF_8))
                zos.closeEntry()
            }

            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", bundleFile)
            item.copy(
                uri = uri,
                name = "${safeLabel}.apks",
                sizeBytes = bundleFile.length(),
                mimeType = "application/zip",
                category = FileCategory.APPS,
                versionCode = versionCode,
                signingCertSha256 = certSha,
                exportNote = "Complete App Bundle (${splitFiles.size + 1} APKs + manifest.json)"
            )
        }.getOrDefault(item)
    }

    private fun readSigningCertSha256(pkgInfo: android.content.pm.PackageInfo): String? {
        return runCatching {
            val sigBytes = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val info = pkgInfo.signingInfo ?: return@runCatching null
                val sigs = if (info.hasMultipleSigners()) info.apkContentsSigners else info.signingCertificateHistory
                sigs.firstOrNull()?.toByteArray()
            } else {
                @Suppress("DEPRECATION")
                pkgInfo.signatures?.firstOrNull()?.toByteArray()
            } ?: return@runCatching null
            MessageDigest.getInstance("SHA-256").digest(sigBytes)
                .joinToString(":") { "%02X".format(it) }
        }.getOrNull()
    }
}
