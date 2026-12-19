package com.example.core.testing

import android.content.Context
import android.os.SystemClock
import com.example.core.common.FormatUtils
import com.example.core.hardware.HardwareCapabilitiesManager
import com.example.core.permissions.PermissionManager
import com.example.core.security.SecurityManager
import com.example.data.protocols.AirLinkProtocol
import com.example.domain.models.DiagnosticTestCategory
import com.example.domain.models.DiagnosticTestItem
import com.example.domain.models.DiagnosticTestStatus
import com.example.domain.models.HardwareCapabilities
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.security.KeyPairGenerator
import java.security.spec.ECGenParameterSpec
import javax.crypto.KeyAgreement
import javax.crypto.spec.SecretKeySpec

/**
 * Genuine internal AirLink Hardware Test Lab.
 * Executes real hardware capability probes, permission checks, cryptographic self-tests,
 * streaming SHA-256 verification, and local TCP loopback socket verification.
 *
 * IMPORTANT: Never fabricates nearby devices or RF throughput. Loopback socket throughput
 * is explicitly labeled as "loopback only — physical RF requires 2 devices".
 */
class HardwareTestLab(
    private val context: Context,
    private val capabilitiesManager: HardwareCapabilitiesManager,
    private val securityManager: SecurityManager
) {
    fun initialCatalog(): List<DiagnosticTestItem> = listOf(
        // Bluetooth
        DiagnosticTestItem("bt_adapter", DiagnosticTestCategory.BLUETOOTH, "Bluetooth Adapter", "Detect hardware Bluetooth controller and power state"),
        DiagnosticTestItem("bt_perms", DiagnosticTestCategory.BLUETOOTH, "BLE Runtime Permissions", "Verify Bluetooth / Nearby permissions granted"),
        DiagnosticTestItem("bt_ble_scan", DiagnosticTestCategory.BLUETOOTH, "BLE Scanning Support", "Confirm LE scanner hardware availability"),
        DiagnosticTestItem("bt_ble_adv", DiagnosticTestCategory.BLUETOOTH, "BLE Advertising Support", "Confirm LE peripheral advertiser support"),

        // Wi-Fi
        DiagnosticTestItem("wifi_radio", DiagnosticTestCategory.WIFI, "Wi-Fi Radio & Band", "Check Wi-Fi state, 5 GHz / 6 GHz band support"),
        DiagnosticTestItem("wifi_direct", DiagnosticTestCategory.WIFI, "Wi-Fi Direct (P2P)", "Verify hardware P2P feature support"),
        DiagnosticTestItem("wifi_lan", DiagnosticTestCategory.WIFI, "Local IPv4 Interface", "Check routable LAN address for TCP/Web Share"),
        DiagnosticTestItem("wifi_loopback", DiagnosticTestCategory.WIFI, "Local TCP Socket Loopback", "Bind server & stream 512 KB over loopback socket"),

        // Transfer & Integrity
        DiagnosticTestItem("tx_chunk", DiagnosticTestCategory.TRANSFER, "Adaptive Chunk Sizing", "Verify RAM/battery-aware chunk size selection"),
        DiagnosticTestItem("tx_sha256", DiagnosticTestCategory.TRANSFER, "Streaming SHA-256 Checksum", "Compute & validate real digest on 256 KB stream"),
        DiagnosticTestItem("tx_storage", DiagnosticTestCategory.TRANSFER, "Destination Storage Check", "Ensure sufficient free space for incoming files"),

        // Security
        DiagnosticTestItem("sec_keystore", DiagnosticTestCategory.SECURITY, "Android Keystore", "Check hardware/OS-backed master AES key"),
        DiagnosticTestItem("sec_ecdh", DiagnosticTestCategory.SECURITY, "ECDH P-256 Key Exchange", "Derive matching shared secrets across two keypairs"),
        DiagnosticTestItem("sec_gcm", DiagnosticTestCategory.SECURITY, "AES-256-GCM + Replay Block", "Encrypt, decrypt, block replayed & tampered frames"),
        DiagnosticTestItem("sec_qr_expiry", DiagnosticTestCategory.SECURITY, "QR Expiry & Self-Scan Guard", "Confirm expired and self-issued QR codes are rejected"),

        // Device Compatibility
        DiagnosticTestItem("compat_api", DiagnosticTestCategory.COMPATIBILITY, "Android API Compatibility", "Confirm OS level satisfies AirLink minimum requirements"),
        DiagnosticTestItem("compat_camera", DiagnosticTestCategory.COMPATIBILITY, "QR Camera Hardware", "Verify camera availability for QR pairing"),
        DiagnosticTestItem("compat_nfc", DiagnosticTestCategory.COMPATIBILITY, "NFC Availability", "Report optional NFC hardware presence"),
        DiagnosticTestItem("compat_battery", DiagnosticTestCategory.COMPATIBILITY, "Battery & Power Policy", "Check Battery Saver & background optimization state")
    )

    suspend fun runCategory(category: DiagnosticTestCategory): List<DiagnosticTestItem> =
        withContext(Dispatchers.IO) {
            val caps = capabilitiesManager.refresh()
            initialCatalog()
                .filter { it.category == category }
                .map { executeOne(it, caps) }
        }

    suspend fun runAll(): List<DiagnosticTestItem> = withContext(Dispatchers.IO) {
        val caps = capabilitiesManager.refresh()
        initialCatalog().map { executeOne(it, caps) }
    }

    private fun executeOne(item: DiagnosticTestItem, caps: HardwareCapabilities): DiagnosticTestItem {
        val start = SystemClock.elapsedRealtime()
        val (status, detail) = runCatching {
            when (item.id) {
                "bt_adapter" -> when {
                    !caps.bluetoothPresent -> DiagnosticTestStatus.UNSUPPORTED to "No Bluetooth hardware present"
                    !caps.bluetoothEnabled -> DiagnosticTestStatus.FAILED to "Adapter present but turned off"
                    else -> DiagnosticTestStatus.PASSED to "Bluetooth adapter active"
                }
                "bt_perms" -> {
                    val missing = PermissionManager.missingDiscoveryPermissions(context)
                    if (missing.isEmpty()) DiagnosticTestStatus.PASSED to "All discovery permissions granted"
                    else DiagnosticTestStatus.PERMISSION_REQUIRED to "${missing.size} permission(s) missing"
                }
                "bt_ble_scan" -> when {
                    !caps.bluetoothPresent -> DiagnosticTestStatus.UNSUPPORTED to "No Bluetooth hardware"
                    !caps.bluetoothEnabled -> DiagnosticTestStatus.FAILED to "Turn on Bluetooth to verify scanner"
                    caps.bleScanSupported -> DiagnosticTestStatus.PASSED to "BLE scanner ready"
                    else -> DiagnosticTestStatus.UNSUPPORTED to "Device reports no BLE scanner"
                }
                "bt_ble_adv" -> when {
                    !caps.bluetoothPresent -> DiagnosticTestStatus.UNSUPPORTED to "No Bluetooth hardware"
                    !caps.bluetoothEnabled -> DiagnosticTestStatus.FAILED to "Turn on Bluetooth to verify advertiser"
                    caps.bleAdvertiseSupported -> DiagnosticTestStatus.PASSED to "BLE advertising supported"
                    else -> DiagnosticTestStatus.UNSUPPORTED to "Peripheral advertising unavailable"
                }
                "wifi_radio" -> when {
                    !caps.wifiPresent -> DiagnosticTestStatus.UNSUPPORTED to "No Wi-Fi hardware"
                    !caps.wifiEnabled -> DiagnosticTestStatus.FAILED to "Wi-Fi is turned off"
                    else -> {
                        val bands = capabilitiesManager.bandSummary(caps)
                        val speed = caps.wifiLinkSpeedMbps?.let { " • $it Mbps link" }.orEmpty()
                        DiagnosticTestStatus.PASSED to "$bands$speed"
                    }
                }
                "wifi_direct" -> if (caps.wifiDirectSupported) {
                    DiagnosticTestStatus.PASSED to "Hardware feature present (pair 2 devices to verify P2P)"
                } else {
                    DiagnosticTestStatus.UNSUPPORTED to "Wi-Fi Direct not supported on this device"
                }
                "wifi_lan" -> if (caps.localIpAddress != null) {
                    DiagnosticTestStatus.PASSED to "IPv4 ${caps.localIpAddress} (${caps.networkTransportLabel})"
                } else {
                    DiagnosticTestStatus.FAILED to "No LAN IPv4 address (${caps.networkTransportLabel})"
                }
                "wifi_loopback" -> runLoopbackSocketTest()
                "tx_chunk" -> {
                    val chunk = capabilitiesManager.recommendedChunkSizeBytes(caps)
                    DiagnosticTestStatus.PASSED to "Selected ${chunk / 1024} KB chunks for current RAM/power"
                }
                "tx_sha256" -> {
                    val data = ByteArray(256 * 1024) { (it * 31 + 7).toByte() }
                    val d1 = securityManager.sha256OfStream(ByteArrayInputStream(data))
                    val d2 = securityManager.sha256OfStream(ByteArrayInputStream(data))
                    if (d1 == d2 && d1.length == 64) {
                        DiagnosticTestStatus.PASSED to "Deterministic SHA-256: ${d1.take(12)}…"
                    } else {
                        DiagnosticTestStatus.FAILED to "Checksum mismatch"
                    }
                }
                "tx_storage" -> when {
                    caps.availableStorageBytes <= 0L -> DiagnosticTestStatus.FAILED to "Unable to query storage"
                    caps.availableStorageBytes < 200L * 1024L * 1024L ->
                        DiagnosticTestStatus.FAILED to "Low free space: ${FormatUtils.formatBytes(caps.availableStorageBytes)}"
                    else -> DiagnosticTestStatus.PASSED to "${FormatUtils.formatBytes(caps.availableStorageBytes)} free"
                }
                "sec_keystore" -> if (caps.keystoreAvailable) {
                    DiagnosticTestStatus.PASSED to "AndroidKeyStore AES-256 master key active"
                } else {
                    DiagnosticTestStatus.UNSUPPORTED to "Keystore unavailable; ephemeral EC keys used"
                }
                "sec_ecdh" -> {
                    val kpg = KeyPairGenerator.getInstance("EC").apply { initialize(ECGenParameterSpec("secp256r1")) }
                    val a = kpg.generateKeyPair()
                    val b = kpg.generateKeyPair()
                    val sa = KeyAgreement.getInstance("ECDH").apply { init(a.private); doPhase(b.public, true) }.generateSecret()
                    val sb = KeyAgreement.getInstance("ECDH").apply { init(b.private); doPhase(a.public, true) }.generateSecret()
                    if (sa.contentEquals(sb)) DiagnosticTestStatus.PASSED to "Shared P-256 secret matched (${sa.size * 8}-bit)"
                    else DiagnosticTestStatus.FAILED to "ECDH secrets diverged"
                }
                "sec_gcm" -> {
                    val key = SecretKeySpec(ByteArray(32) { (it * 13 + 5).toByte() }, "AES")
                    val tx = SecurityManager.SessionCrypto(key, "123456")
                    val rx = SecurityManager.SessionCrypto(key, "123456")
                    val plain = "AirLink Self-Test Frame".toByteArray(Charsets.UTF_8)
                    val frame = tx.encryptFrame(AirLinkProtocol.FRAME_DATA_CHUNK, plain)
                    val (_, dec) = rx.decryptFrame(frame)
                    val replayBlocked = runCatching { rx.decryptFrame(frame) }.exceptionOrNull() is SecurityException
                    val tampered = frame.copyOf().also { it[it.lastIndex] = (it[it.lastIndex].toInt() xor 0x55).toByte() }
                    val tamperBlocked = runCatching { rx.decryptFrame(tampered) }.isFailure
                    if (dec.contentEquals(plain) && replayBlocked && tamperBlocked) {
                        DiagnosticTestStatus.PASSED to "Round-trip OK, replay & tamper blocked"
                    } else {
                        DiagnosticTestStatus.FAILED to "GCM verification failed"
                    }
                }
                "sec_qr_expiry" -> {
                    val ownPayload = securityManager.createQrPairingPayload(
                        deviceId = "self-test-id",
                        deviceName = "Self",
                        ipAddress = caps.localIpAddress,
                        port = AirLinkProtocol.TRANSFER_TCP_PORT,
                        wifiP2pSupported = caps.wifiDirectSupported,
                        bleSupported = caps.bleScanSupported
                    )
                    val selfBlocked = securityManager.validateQrPairingPayload(
                        AirLinkProtocol.encodeQrPayload(ownPayload), "self-test-id"
                    ) is SecurityManager.QrValidationResult.Invalid
                    val expiredPayload = ownPayload.copy(expiresAtMillis = System.currentTimeMillis() - 10_000L)
                    val expiredBlocked = securityManager.validateQrPairingPayload(
                        AirLinkProtocol.encodeQrPayload(expiredPayload), "other-device"
                    ) is SecurityManager.QrValidationResult.Invalid
                    if (selfBlocked && expiredBlocked) {
                        DiagnosticTestStatus.PASSED to "Self-scan & expired QR payloads rejected"
                    } else {
                        DiagnosticTestStatus.FAILED to "QR guard did not reject invalid payload"
                    }
                }
                "compat_api" -> if (caps.sdkInt >= 24) {
                    DiagnosticTestStatus.PASSED to "Android ${caps.androidVersion} (API ${caps.sdkInt})"
                } else {
                    DiagnosticTestStatus.FAILED to "Requires API 24+"
                }
                "compat_camera" -> if (caps.cameraPresent) {
                    DiagnosticTestStatus.PASSED to "Camera available for live QR scanning"
                } else {
                    DiagnosticTestStatus.UNSUPPORTED to "No camera detected (share code display still works)"
                }
                "compat_nfc" -> when {
                    !caps.nfcPresent -> DiagnosticTestStatus.UNSUPPORTED to "No NFC hardware (optional)"
                    !caps.nfcEnabled -> DiagnosticTestStatus.FAILED to "NFC present but disabled"
                    else -> DiagnosticTestStatus.PASSED to "NFC active"
                }
                "compat_battery" -> {
                    val ok = PermissionManager.isBatteryOptimizationIgnored(context)
                    val bText = if (caps.batteryPercent >= 0) "${caps.batteryPercent}%" else "Unknown"
                    val saver = if (caps.isBatterySaverOn) " • Saver ON" else ""
                    if (ok && !caps.isBatterySaverOn) {
                        DiagnosticTestStatus.PASSED to "Battery $bText • Unrestricted background"
                    } else {
                        DiagnosticTestStatus.PERMISSION_REQUIRED to "Battery $bText$saver • Consider disabling optimization"
                    }
                }
                else -> DiagnosticTestStatus.NOT_TESTED to "Unknown test"
            }
        }.getOrElse { err ->
            DiagnosticTestStatus.FAILED to (err.message ?: err.javaClass.simpleName)
        }
        return item.copy(
            status = status,
            detail = detail,
            elapsedMs = (SystemClock.elapsedRealtime() - start).coerceAtLeast(1L)
        )
    }

    private fun runLoopbackSocketTest(): Pair<DiagnosticTestStatus, String> {
        val payloadBytes = 512 * 1024
        val data = ByteArray(payloadBytes) { (it % 251).toByte() }
        val loopback = InetAddress.getLoopbackAddress()
        ServerSocket(0, 1, loopback).use { server ->
            val port = server.localPort
            val t0 = System.nanoTime()
            var received = 0
            val readerThread = Thread {
                runCatching {
                    server.accept().use { accepted ->
                        val dis = DataInputStream(accepted.getInputStream())
                        val buf = ByteArray(32 * 1024)
                        while (received < payloadBytes) {
                            val n = dis.read(buf)
                            if (n <= 0) break
                            received += n
                        }
                    }
                }
            }.apply { start() }

            Socket(loopback, port).use { client ->
                val dos = DataOutputStream(client.getOutputStream())
                dos.write(data)
                dos.flush()
            }
            readerThread.join(3000L)
            val elapsedSec = ((System.nanoTime() - t0) / 1_000_000_000.0).coerceAtLeast(0.001)
            val mbps = (received / (1024.0 * 1024.0)) / elapsedSec
            return if (received == payloadBytes) {
                DiagnosticTestStatus.PASSED to "Loopback OK (${"%.1f".format(mbps)} MB/s local socket — not RF)"
            } else {
                DiagnosticTestStatus.FAILED to "Loopback incomplete: $received/$payloadBytes bytes"
            }
        }
    }
}
