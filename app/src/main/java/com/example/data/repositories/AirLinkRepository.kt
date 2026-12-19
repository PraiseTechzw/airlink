package com.example.data.repositories

import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import com.example.core.database.DeviceDao
import com.example.core.database.DeviceHistoryEntity
import com.example.core.database.TransferDao
import com.example.core.database.TransferFileEntity
import com.example.core.database.TransferRecordEntity
import com.example.core.database.TrustedDeviceEntity
import com.example.data.local.SettingsDataStore
import com.example.domain.models.ActiveTransferState
import com.example.domain.models.DevicePlatform
import com.example.domain.models.DiscoveredDevice
import com.example.domain.models.FileCategory
import com.example.domain.models.SharedFileItem
import com.example.domain.models.TransferDirection
import com.example.domain.models.TransferFileProgress
import com.example.domain.models.TransferHistoryItem
import com.example.domain.models.TransferStatus
import com.example.domain.models.TransportType
import com.example.domain.models.UserSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File

class AirLinkRepository(
    private val context: Context,
    private val deviceDao: DeviceDao,
    private val transferDao: TransferDao,
    val settingsStore: SettingsDataStore
) {
    val settings: Flow<UserSettings> = settingsStore.settingsFlow

    val trustedDevices: Flow<List<TrustedDeviceEntity>> = deviceDao.observeTrustedDevices()

    val recentDevices: Flow<List<DeviceHistoryEntity>> = deviceDao.observeRecentDevices()

    val transferHistory: Flow<List<TransferHistoryItem>> = transferDao.observeAllTransfers().map { list ->
        list.map { record ->
            val files = transferDao.getFilesForTransfer(record.id).map { f ->
                TransferFileProgress(
                    fileId = f.fileId,
                    fileName = f.fileName,
                    mimeType = f.mimeType,
                    totalBytes = f.totalBytes,
                    transferredBytes = f.transferredBytes,
                    status = runCatching { TransferStatus.valueOf(f.status) }.getOrDefault(TransferStatus.COMPLETED),
                    sha256Actual = f.sha256,
                    verified = f.verified,
                    localPathOrUri = f.localPathOrUri,
                    previewUri = f.localPathOrUri,
                    errorMessage = f.errorMessage
                )
            }
            TransferHistoryItem(
                id = record.id,
                peerId = record.peerId,
                peerName = record.peerName,
                peerPlatform = runCatching { DevicePlatform.valueOf(record.peerPlatform) }
                    .getOrDefault(DevicePlatform.ANDROID),
                direction = runCatching { TransferDirection.valueOf(record.direction) }
                    .getOrDefault(TransferDirection.SENT),
                transport = runCatching { TransportType.valueOf(record.transport) }
                    .getOrDefault(TransportType.LOCAL_NETWORK),
                status = runCatching { TransferStatus.valueOf(record.status) }
                    .getOrDefault(TransferStatus.COMPLETED),
                fileCount = record.fileCount,
                totalBytes = record.totalBytes,
                encrypted = record.encrypted,
                sha256Verified = record.sha256Verified,
                timestampMillis = record.timestampMillis,
                files = files,
                errorMessage = record.errorMessage
            )
        }
    }

    suspend fun saveTransferRecord(state: ActiveTransferState) {
        val verifiedAll = state.files.isNotEmpty() && state.files.all { it.verified }
        transferDao.insertRecord(
            TransferRecordEntity(
                id = state.transferId,
                peerId = state.peerId,
                peerName = state.peerName,
                peerPlatform = DevicePlatform.ANDROID.name,
                direction = state.direction.name,
                transport = state.transport.name,
                status = state.status.name,
                fileCount = state.files.size,
                totalBytes = state.totalBytes,
                encrypted = state.encrypted,
                sha256Verified = verifiedAll,
                timestampMillis = state.completedAtMillis ?: System.currentTimeMillis(),
                errorMessage = state.errorMessage
            )
        )
        transferDao.insertFiles(
            state.files.map { f ->
                TransferFileEntity(
                    transferId = state.transferId,
                    fileId = f.fileId,
                    fileName = f.fileName,
                    mimeType = f.mimeType,
                    totalBytes = f.totalBytes,
                    transferredBytes = f.transferredBytes,
                    status = f.status.name,
                    sha256 = f.sha256Actual ?: f.sha256Expected,
                    verified = f.verified,
                    localPathOrUri = f.localPathOrUri ?: f.previewUri,
                    errorMessage = f.errorMessage
                )
            }
        )
    }

    suspend fun deleteTransfer(id: String) = transferDao.deleteTransferById(id)

    suspend fun clearHistory() = transferDao.clearAllHistory()

    suspend fun recordSeenDevice(device: DiscoveredDevice) {
        deviceDao.upsertDevice(
            DeviceHistoryEntity(
                deviceId = device.id,
                name = device.name,
                platform = device.platform.name,
                androidVersion = device.androidVersion,
                lastIp = device.ipAddress,
                lastTransport = device.primaryTransport.name,
                lastSeenMillis = device.lastSeenMillis,
                publicKeyBase64 = device.publicKeyBase64
            )
        )
    }

    suspend fun trustDevice(device: DiscoveredDevice, fingerprint: String) {
        val pub = device.publicKeyBase64 ?: return
        deviceDao.upsertTrustedDevice(
            TrustedDeviceEntity(
                deviceId = device.id,
                name = device.name,
                platform = device.platform.name,
                publicKeyBase64 = pub,
                fingerprint = fingerprint,
                pairedAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun removeTrustedDevice(deviceId: String) = deviceDao.removeTrustedDevice(deviceId)

    /**
     * Resolves real metadata (name, size, MIME type) from any Android Content URI
     * returned by Photo Picker, Storage Access Framework, or Share Sheet intents.
     */
    suspend fun resolveFileMetadata(uri: Uri): SharedFileItem? = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            var name = uri.lastPathSegment ?: "Shared File"
            var size = 0L
            resolver.query(uri, null, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0) {
                        cursor.getString(nameIdx)?.takeIf { it.isNotBlank() }?.let { name = it }
                    }
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                        size = cursor.getLong(sizeIdx)
                    }
                }
            }
            val mime = resolver.getType(uri) ?: guessMimeFromName(name)
            val category = when {
                mime.startsWith("image/") -> FileCategory.IMAGES
                mime.startsWith("video/") -> FileCategory.VIDEOS
                mime.startsWith("audio/") -> FileCategory.AUDIO
                mime == "application/vnd.android.package-archive" || name.endsWith(".apk", true) -> FileCategory.APPS
                else -> FileCategory.DOCS
            }
            SharedFileItem(
                id = "${uri.hashCode()}-${System.nanoTime()}",
                uri = uri,
                name = name,
                sizeBytes = size,
                mimeType = mime,
                category = category
            )
        }.getOrNull()
    }

    suspend fun takePersistableReadPermission(uri: Uri) = withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }
    }

    suspend fun persistPickedUris(uris: List<Uri>) = withContext(Dispatchers.IO) {
        val existing = settingsStore.getPickedFileUris()
        val combined = (uris.map { it.toString() } + existing).distinct().take(120).toSet()
        settingsStore.savePickedFileUris(combined)
    }

    suspend fun loadPersistedPickedFiles(): List<SharedFileItem> = withContext(Dispatchers.IO) {
        val saved = settingsStore.getPickedFileUris()
        if (saved.isEmpty()) return@withContext emptyList()
        val valid = mutableListOf<SharedFileItem>()
        val validStrings = mutableSetOf<String>()
        for (raw in saved) {
            val uri = runCatching { Uri.parse(raw) }.getOrNull() ?: continue
            val item = resolveFileMetadata(uri)
            if (item != null) {
                valid += item
                validStrings += raw
            }
        }
        if (validStrings.size != saved.size) {
            settingsStore.savePickedFileUris(validStrings)
        }
        valid
    }

    /**
     * Recursively expands a SAF OpenDocumentTree URI into readable child SharedFileItems,
     * preserving safe nested relative paths so folders transfer with intact structure.
     * Capped at maxFiles=500 and maxDepth=8 to prevent memory spikes on huge storage roots.
     */
    suspend fun resolveFolderTreeFiles(
        treeUri: Uri,
        maxFiles: Int = 500,
        maxDepth: Int = 8
    ): List<SharedFileItem> = withContext(Dispatchers.IO) {
        val results = mutableListOf<SharedFileItem>()
        val rootDocId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull()
            ?: return@withContext emptyList()
        val resolver = context.contentResolver

        val rootName = runCatching {
            val rootDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, rootDocId)
            resolver.query(rootDocUri, arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME), null, null, null)
                ?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
        }.getOrNull()?.takeIf { it.isNotBlank() } ?: "Folder"

        fun walk(parentDocId: String, prefix: String, depth: Int) {
            if (depth > maxDepth || results.size >= maxFiles) return
            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
            val projection = arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE,
                DocumentsContract.Document.COLUMN_SIZE
            )
            runCatching {
                resolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                    while (cursor.moveToNext() && results.size < maxFiles) {
                        val docId = cursor.getString(0) ?: continue
                        val name = cursor.getString(1)?.takeIf { it.isNotBlank() } ?: "file"
                        val mime = cursor.getString(2) ?: guessMimeFromName(name)
                        val size = if (!cursor.isNull(3)) cursor.getLong(3) else 0L
                        val rel = if (prefix.isEmpty()) name else "$prefix/$name"
                        if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                            walk(docId, rel, depth + 1)
                        } else {
                            val fileUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                            val category = when {
                                mime.startsWith("image/") -> FileCategory.IMAGES
                                mime.startsWith("video/") -> FileCategory.VIDEOS
                                mime.startsWith("audio/") -> FileCategory.AUDIO
                                mime == "application/vnd.android.package-archive" || name.endsWith(".apk", true) -> FileCategory.APPS
                                else -> FileCategory.DOCS
                            }
                            results += SharedFileItem(
                                id = "tree-${fileUri.hashCode()}-${results.size}",
                                uri = fileUri,
                                name = name,
                                sizeBytes = size,
                                mimeType = mime,
                                category = category,
                                relativePath = com.example.core.common.FormatUtils.sanitizeRelativePath(rel)
                            )
                        }
                    }
                }
            }
        }

        walk(rootDocId, com.example.core.common.FormatUtils.sanitizeFileName(rootName), 0)
        results
    }

    /**
     * Lists user-launchable installed apps using Play-policy compliant <queries> MAIN/LAUNCHER intent.
     * Does NOT require QUERY_ALL_PACKAGES.
     * Accurately reports version name, split APK / app-bundle status, total accessible size,
     * and whether the app can be exported as a standalone APK.
     */
    suspend fun loadInstalledShareableApps(): List<SharedFileItem> = withContext(Dispatchers.IO) {
        runCatching {
            val pm = context.packageManager
            val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            // Do NOT pass MATCH_DEFAULT_ONLY: most launcher activities omit CATEGORY_DEFAULT,
            // which previously hid nearly all installed apps on real devices.
            val resolved = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(intent, 0)
            }
            resolved
                .distinctBy { it.activityInfo.packageName }
                .filter { it.activityInfo.packageName != context.packageName }
                .mapNotNull { info ->
                    val appInfo = info.activityInfo.applicationInfo
                    val apkPath = appInfo.sourceDir ?: appInfo.publicSourceDir
                    val apkFile = apkPath?.let { File(it) }
                    val readable = apkFile != null && apkFile.exists() && apkFile.canRead()
                    val splitDirs = appInfo.splitSourceDirs.orEmpty()
                    val splitFiles = splitDirs.map { File(it) }.filter { it.exists() && it.canRead() }
                    val isSplit = splitDirs.isNotEmpty()
                    val totalSize = (if (readable) apkFile!!.length() else 0L) +
                        splitFiles.sumOf { it.length() }

                    val versionName = runCatching {
                        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                            pm.getPackageInfo(appInfo.packageName, PackageManager.PackageInfoFlags.of(0L)).versionName
                        } else {
                            @Suppress("DEPRECATION")
                            pm.getPackageInfo(appInfo.packageName, 0).versionName
                        }
                    }.getOrNull()?.takeIf { it.isNotBlank() }

                    val label = info.loadLabel(pm)?.toString()?.takeIf { it.isNotBlank() }
                        ?: info.activityInfo.packageName

                    val exportNote = when {
                        !readable -> "Protected or inaccessible APK path"
                        isSplit -> "App Bundle (${splitDirs.size} split APK${if (splitDirs.size == 1) "" else "s"}) — base APK exported"
                        else -> "Standalone APK ready to share"
                    }

                    val targetUri = if (readable) Uri.fromFile(apkFile!!) else Uri.parse("package:${appInfo.packageName}")

                    SharedFileItem(
                        id = "app-${appInfo.packageName}",
                        uri = targetUri,
                        name = "$label.apk",
                        sizeBytes = totalSize,
                        mimeType = "application/vnd.android.package-archive",
                        category = FileCategory.APPS,
                        isAppApk = true,
                        packageName = appInfo.packageName,
                        versionName = versionName,
                        isSplitApk = isSplit,
                        splitApkCount = splitDirs.size,
                        isExportable = readable,
                        exportNote = exportNote
                    )
                }
                .sortedWith(compareByDescending<SharedFileItem> { it.isExportable }.thenBy { it.name.lowercase() })
        }.getOrDefault(emptyList())
    }

    /**
     * Writes shared plain text or URL into cacheDir/shared/ so it transfers via the exact same
     * encrypted AirLink Protocol v1 pipeline with SHA-256 verification.
     */
    suspend fun createSharedTextItem(text: String, titleHint: String? = null): SharedFileItem? =
        withContext(Dispatchers.IO) {
            val cleaned = text.trim()
            if (cleaned.isEmpty()) return@withContext null
            runCatching {
                val dir = File(context.cacheDir, "shared").apply { mkdirs() }
                val baseTitle = (titleHint?.takeIf { it.isNotBlank() } ?: cleaned.lineSequence().firstOrNull() ?: "Note")
                    .replace(Regex("[^a-zA-Z0-9._ -]"), "")
                    .trim()
                    .take(28)
                    .ifEmpty { "Note" }
                val file = File(dir, "${baseTitle}_${System.currentTimeMillis() % 10000}.txt")
                file.writeText(cleaned, Charsets.UTF_8)
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                SharedFileItem(
                    id = "note-${file.name}-${System.nanoTime()}",
                    uri = uri,
                    name = file.name,
                    sizeBytes = file.length(),
                    mimeType = "text/plain",
                    category = FileCategory.DOCS,
                    lastModifiedMillis = file.lastModified()
                )
            }.getOrNull()
        }

    /**
     * Exports this AirLink app's own installed base APK into cacheDir/shared/ so nearby friends
     * can install AirLink fast offline via QR Web Share or Android Share Sheet.
     */
    suspend fun exportSelfApkForInvite(): SharedFileItem? = withContext(Dispatchers.IO) {
        runCatching {
            val appInfo = context.applicationInfo
            val sourcePath = appInfo.sourceDir ?: appInfo.publicSourceDir ?: return@runCatching null
            val sourceFile = File(sourcePath)
            if (!sourceFile.exists() || !sourceFile.canRead()) return@runCatching null
            val versionName = runCatching {
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                    context.packageManager.getPackageInfo(
                        context.packageName,
                        PackageManager.PackageInfoFlags.of(0L)
                    ).versionName
                } else {
                    @Suppress("DEPRECATION")
                    context.packageManager.getPackageInfo(context.packageName, 0).versionName
                }
            }.getOrNull()?.takeIf { it.isNotBlank() } ?: "1.0.0"

            val dir = File(context.cacheDir, "shared").apply { mkdirs() }
            val dest = File(dir, "AirLink_v${versionName}.apk")
            sourceFile.inputStream().use { input ->
                dest.outputStream().use { output ->
                    input.copyTo(output, 256 * 1024)
                }
            }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", dest)
            SharedFileItem(
                id = "self-airlink-apk-$versionName",
                uri = uri,
                name = dest.name,
                sizeBytes = dest.length(),
                mimeType = "application/vnd.android.package-archive",
                category = FileCategory.APPS,
                isAppApk = true,
                packageName = context.packageName,
                versionName = versionName,
                exportNote = "Ready for offline invite & install"
            )
        }.getOrNull()
    }

    /**
     * Queries AirLink's own received files saved via MediaStore (zero broad storage permission required!).
     */
    suspend fun loadAirLinkSavedFiles(): List<SharedFileItem> = withContext(Dispatchers.IO) {
        runCatching {
            val result = mutableListOf<SharedFileItem>()
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                val projection = arrayOf(
                    MediaStore.Downloads._ID,
                    MediaStore.Downloads.DISPLAY_NAME,
                    MediaStore.Downloads.SIZE,
                    MediaStore.Downloads.MIME_TYPE,
                    MediaStore.Downloads.DATE_MODIFIED
                )
                val selection = "${MediaStore.Downloads.RELATIVE_PATH} LIKE ?"
                val selectionArgs = arrayOf("%AirLink%")
                context.contentResolver.query(
                    MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                    projection,
                    selection,
                    selectionArgs,
                    "${MediaStore.Downloads.DATE_MODIFIED} DESC"
                )?.use { cursor ->
                    val idCol = cursor.getColumnIndexOrThrow(MediaStore.Downloads._ID)
                    val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Downloads.DISPLAY_NAME)
                    val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Downloads.SIZE)
                    val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Downloads.MIME_TYPE)
                    val modCol = cursor.getColumnIndexOrThrow(MediaStore.Downloads.DATE_MODIFIED)
                    while (cursor.moveToNext()) {
                        val id = cursor.getLong(idCol)
                        val uri = ContentUris.withAppendedId(MediaStore.Downloads.EXTERNAL_CONTENT_URI, id)
                        val name = cursor.getString(nameCol) ?: "File"
                        val mime = cursor.getString(mimeCol) ?: guessMimeFromName(name)
                        val cat = when {
                            mime.startsWith("image/") -> FileCategory.IMAGES
                            mime.startsWith("video/") -> FileCategory.VIDEOS
                            mime.startsWith("audio/") -> FileCategory.AUDIO
                            else -> FileCategory.DOCS
                        }
                        result += SharedFileItem(
                            id = "dl-$id",
                            uri = uri,
                            name = name,
                            sizeBytes = cursor.getLong(sizeCol),
                            mimeType = mime,
                            category = cat,
                            lastModifiedMillis = cursor.getLong(modCol) * 1000L
                        )
                    }
                }
            }
            val appDir = File(context.getExternalFilesDir(null) ?: context.filesDir, "AirLink")
            if (appDir.exists() && appDir.isDirectory) {
                appDir.listFiles()?.filter { it.isFile }?.forEach { f ->
                    val mime = guessMimeFromName(f.name)
                    val cat = when {
                        mime.startsWith("image/") -> FileCategory.IMAGES
                        mime.startsWith("video/") -> FileCategory.VIDEOS
                        mime.startsWith("audio/") -> FileCategory.AUDIO
                        mime == "application/vnd.android.package-archive" -> FileCategory.APPS
                        else -> FileCategory.DOCS
                    }
                    val uri = runCatching {
                        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", f)
                    }.getOrNull() ?: Uri.fromFile(f)
                    result += SharedFileItem(
                        id = "appdl-${f.name}-${f.lastModified()}",
                        uri = uri,
                        name = f.name,
                        sizeBytes = f.length(),
                        mimeType = mime,
                        category = cat,
                        lastModifiedMillis = f.lastModified()
                    )
                }
            }
            result.sortedByDescending { it.lastModifiedMillis }
        }.getOrDefault(emptyList())
    }

    private fun guessMimeFromName(name: String): String {
        return when (name.substringAfterLast('.', "").lowercase()) {
            "jpg", "jpeg" -> "image/jpeg"
            "png" -> "image/png"
            "webp" -> "image/webp"
            "gif" -> "image/gif"
            "heic", "heif" -> "image/heic"
            "mp4", "mkv", "mov", "webm", "avi", "3gp" -> "video/mp4"
            "mp3", "wav", "m4a", "flac", "ogg", "aac", "opus" -> "audio/mpeg"
            "pdf" -> "application/pdf"
            "txt", "md", "csv", "log", "json" -> "text/plain"
            "doc", "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
            "xls", "xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
            "ppt", "pptx" -> "application/vnd.openxmlformats-officedocument.presentationml.presentation"
            "zip", "rar", "7z", "tar", "gz" -> "application/zip"
            "apk" -> "application/vnd.android.package-archive"
            else -> "application/octet-stream"
        }
    }
}
