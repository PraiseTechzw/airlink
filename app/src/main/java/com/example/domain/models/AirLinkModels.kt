package com.example.domain.models

import android.net.Uri

enum class ConnectionState(val label: String) {
    IDLE("Ready"),
    INITIALIZING("Initializing…"),
    DISCOVERING("Discovering nearby devices…"),
    DEVICE_FOUND("Device found"),
    CONNECTING("Connecting…"),
    AUTHENTICATING("Authenticating…"),
    CONNECTED("Connected"),
    TRANSFERRING("Transferring"),
    COMPLETED("Completed"),
    FAILED("Failed"),
    DISCONNECTED("Disconnected")
}

enum class TransportType(val displayName: String, val priority: Int) {
    NEARBY_CONNECTIONS("Nearby Connections", 1),
    WIFI_DIRECT("Wi-Fi Direct", 2),
    LOCAL_NETWORK("Local Wi-Fi", 3),
    BLUETOOTH_RFCOMM("Bluetooth", 4),
    WEB_SHARE("Web Share", 5),
    BLE_DISCOVERY("BLE Discovery", 6)
}

enum class DevicePlatform(val label: String) {
    ANDROID("Android"),
    WINDOWS("Windows"),
    LINUX("Linux"),
    MACOS("macOS"),
    IOS("iOS"),
    WEB("Web")
}

enum class VisibilityMode(val label: String, val subtitle: String) {
    EVERYONE("Everyone nearby", "Discoverable to any AirLink device"),
    TRUSTED("Trusted devices", "Only previously paired devices"),
    HIDDEN("Hidden", "Not discoverable to others")
}

enum class TransferDirection {
    SENT, RECEIVED
}

enum class TransferStatus {
    PENDING, ACTIVE, PAUSED, COMPLETED, FAILED, CANCELLED
}

enum class FileCategory(val label: String) {
    RECENT("Recent"),
    IMAGES("Images"),
    VIDEOS("Videos"),
    DOCS("Docs"),
    APPS("Apps"),
    AUDIO("Audio")
}

data class DiscoveredDevice(
    val id: String,
    val name: String,
    val platform: DevicePlatform = DevicePlatform.ANDROID,
    val androidVersion: String? = null,
    val availableTransports: Set<TransportType> = emptySet(),
    val primaryTransport: TransportType = TransportType.LOCAL_NETWORK,
    val ipAddress: String? = null,
    val port: Int = 47590,
    val wifiP2pAddress: String? = null,
    val bluetoothAddress: String? = null,
    val rssi: Int? = null,
    val isTrusted: Boolean = false,
    val isConnected: Boolean = false,
    val publicKeyBase64: String? = null,
    val verificationFingerprint: String? = null,
    val lastSeenMillis: Long = System.currentTimeMillis()
)

data class SharedFileItem(
    val id: String,
    val uri: Uri,
    val name: String,
    val sizeBytes: Long,
    val mimeType: String,
    val category: FileCategory,
    val lastModifiedMillis: Long = System.currentTimeMillis(),
    val isAppApk: Boolean = false,
    val packageName: String? = null,
    val versionName: String? = null,
    val versionCode: Long? = null,
    val signingCertSha256: String? = null,
    val isSplitApk: Boolean = false,
    val splitApkCount: Int = 0,
    val isExportable: Boolean = true,
    val exportNote: String? = null,
    val relativePath: String? = null
)

data class TransferFileProgress(
    val fileId: String,
    val fileName: String,
    val mimeType: String,
    val totalBytes: Long,
    val transferredBytes: Long,
    val status: TransferStatus,
    val sha256Expected: String? = null,
    val sha256Actual: String? = null,
    val verified: Boolean = false,
    val localPathOrUri: String? = null,
    val previewUri: String? = null,
    val errorMessage: String? = null,
    val relativePath: String? = null
) {
    val progressFraction: Float
        get() = if (totalBytes <= 0L) {
            if (status == TransferStatus.COMPLETED) 1f else 0f
        } else {
            (transferredBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
        }
}

data class ActiveTransferState(
    val transferId: String,
    val peerName: String,
    val peerId: String,
    val direction: TransferDirection,
    val transport: TransportType,
    val encrypted: Boolean,
    val status: TransferStatus,
    val files: List<TransferFileProgress>,
    val bytesTransferred: Long,
    val totalBytes: Long,
    val speedBytesPerSec: Double,
    val startedAtMillis: Long,
    val completedAtMillis: Long? = null,
    val verificationCode: String? = null,
    val errorMessage: String? = null
) {
    val progressPercent: Int
        get() = if (totalBytes <= 0L) {
            if (status == TransferStatus.COMPLETED) 100 else 0
        } else {
            ((bytesTransferred * 100L) / totalBytes).toInt().coerceIn(0, 100)
        }
}

data class IncomingTransferRequest(
    val requestId: String,
    val senderId: String,
    val senderName: String,
    val senderPlatform: DevicePlatform,
    val transport: TransportType,
    val verificationCode: String,
    val encrypted: Boolean,
    val fileNames: List<String>,
    val totalBytes: Long,
    val receivedAtMillis: Long = System.currentTimeMillis()
)

data class PeerTransferOutcome(
    val peerId: String,
    val peerName: String,
    val status: TransferStatus,
    val bytesTransferred: Long = 0L,
    val errorMessage: String? = null
)

data class QrPairingPayload(
    val version: Int = 1,
    val sessionId: String,
    val deviceId: String,
    val deviceName: String,
    val platform: String = "ANDROID",
    val ipAddress: String?,
    val port: Int,
    val wifiP2pSupported: Boolean,
    val bleSupported: Boolean,
    val publicKeyBase64: String,
    val nonce: String,
    val expiresAtMillis: Long,
    val signatureBase64: String
)

data class HardwareCapabilities(
    val bluetoothPresent: Boolean = false,
    val bluetoothEnabled: Boolean = false,
    val bleScanSupported: Boolean = false,
    val bleAdvertiseSupported: Boolean = false,
    val wifiPresent: Boolean = false,
    val wifiEnabled: Boolean = false,
    val wifiDirectSupported: Boolean = false,
    val wifi5GhzSupported: Boolean = false,
    val wifi6GhzSupported: Boolean = false,
    val wifiLinkSpeedMbps: Int? = null,
    val wifiFrequencyMhz: Int? = null,
    val nfcPresent: Boolean = false,
    val nfcEnabled: Boolean = false,
    val localIpAddress: String? = null,
    val networkConnected: Boolean = false,
    val networkTransportLabel: String = "Disconnected",
    val nearbyPlayServicesAvailable: Boolean = false,
    val cameraPresent: Boolean = false,
    val keystoreAvailable: Boolean = false,
    val availableStorageBytes: Long = 0L,
    val totalRamBytes: Long = 0L,
    val availableRamBytes: Long = 0L,
    val batteryPercent: Int = -1,
    val isCharging: Boolean = false,
    val isBatterySaverOn: Boolean = false,
    val deviceManufacturer: String = android.os.Build.MANUFACTURER ?: "Unknown",
    val deviceModel: String = android.os.Build.MODEL ?: "Unknown",
    val androidVersion: String = android.os.Build.VERSION.RELEASE ?: "Unknown",
    val sdkInt: Int = android.os.Build.VERSION.SDK_INT
)

enum class DiagnosticTestStatus(val label: String) {
    PASSED("Passed"),
    FAILED("Failed"),
    UNSUPPORTED("Unsupported"),
    PERMISSION_REQUIRED("Permission Req"),
    NOT_TESTED("Not Tested")
}

enum class DiagnosticTestCategory(val label: String) {
    BLUETOOTH("Bluetooth & BLE"),
    WIFI("Wi-Fi & Network"),
    TRANSFER("Transfer & Integrity"),
    SECURITY("Security & Crypto"),
    COMPATIBILITY("Device Compatibility")
}

data class DiagnosticTestItem(
    val id: String,
    val category: DiagnosticTestCategory,
    val name: String,
    val description: String,
    val status: DiagnosticTestStatus = DiagnosticTestStatus.NOT_TESTED,
    val detail: String = "Ready to run",
    val elapsedMs: Long? = null
)

data class UserSettings(
    val deviceName: String = android.os.Build.MODEL ?: "Android Device",
    val visibility: VisibilityMode = VisibilityMode.EVERYONE,
    val autoReceive: Boolean = false,
    val encryptionEnabled: Boolean = true,
    val customSaveTreeUri: String? = null,
    val customSaveLabel: String = "Downloads / AirLink",
    val preferWifiDirect: Boolean = true,
    val preferLocalNetwork: Boolean = true,
    val preferBleDiscovery: Boolean = true,
    val allowBluetoothFallback: Boolean = true,
    val darkTheme: Boolean = true,
    val onboardingCompleted: Boolean = false,
    val nearbySharingEnabled: Boolean = true,
    val hapticFeedbackEnabled: Boolean = true,
    val reducedMotion: Boolean = false
)

data class WebShareSession(
    val isRunning: Boolean = false,
    val url: String? = null,
    val token: String? = null,
    val port: Int = 0,
    val sharedFileCount: Int = 0,
    val connectedClients: Int = 0,
    val receivedCount: Int = 0,
    val error: String? = null
)

data class TransferHistoryItem(
    val id: String,
    val peerId: String,
    val peerName: String,
    val peerPlatform: DevicePlatform,
    val direction: TransferDirection,
    val transport: TransportType,
    val status: TransferStatus,
    val fileCount: Int,
    val totalBytes: Long,
    val encrypted: Boolean,
    val sha256Verified: Boolean,
    val timestampMillis: Long,
    val files: List<TransferFileProgress> = emptyList(),
    val errorMessage: String? = null
)

data class DiagnosticEvent(
    val id: Long = 0,
    val timestampMillis: Long,
    val level: String,
    val tag: String,
    val message: String
)
