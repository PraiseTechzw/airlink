package com.example.data.protocols

import com.example.domain.models.DevicePlatform
import com.example.domain.models.QrPairingPayload
import org.json.JSONArray
import org.json.JSONObject

/**
 * AirLink Interoperability Protocol v1.
 *
 * Frame layout on TCP / RFCOMM streams:
 *   - 1 byte  : Frame type (0x01 = CONTROL_JSON, 0x02 = DATA_CHUNK, 0x03 = ENCRYPTED_FRAME)
 *   - 4 bytes : Payload length (big-endian unsigned int, bounded to MAX_FRAME_SIZE)
 *   - N bytes : Payload bytes
 *
 * When encryption is enabled, after the ECDH P-256 handshake (sent as unencrypted CONTROL_JSON),
 * every subsequent CONTROL_JSON and DATA_CHUNK frame is wrapped inside ENCRYPTED_FRAME using
 * AES-256-GCM with an explicit 12-byte random IV + monotonic 8-byte sequence counter (replay protection).
 */
object AirLinkProtocol {
    const val PROTOCOL_VERSION = 1
    const val DISCOVERY_UDP_PORT = 47589
    const val TRANSFER_TCP_PORT = 47590
    const val NSD_SERVICE_TYPE = "_airlink._tcp."
    const val BLE_SERVICE_UUID_STRING = "6e400001-b5a3-f393-e0a9-e50e24dcca9e"
    const val RFCOMM_UUID_STRING = "a92a1e40-8b2c-4f9e-9e6a-1f4b7c2d8e01"

    const val FRAME_CONTROL_JSON: Byte = 0x01
    const val FRAME_DATA_CHUNK: Byte = 0x02
    const val FRAME_ENCRYPTED: Byte = 0x03

    const val CHUNK_SIZE_BYTES = 256 * 1024 // 256 KB buffered streaming for Wi-Fi 5/6/6E throughput
    const val SOCKET_BUFFER_BYTES = 1024 * 1024 // 1 MB TCP send/receive window hint
    const val MAX_FRAME_SIZE_BYTES = 4 * 1024 * 1024 // 4 MB strict defensive cap
    const val QR_EXPIRY_MILLIS = 5 * 60 * 1000L // 5 minutes

    // Control message types
    const val MSG_HELLO = "HELLO"
    const val MSG_HELLO_ACK = "HELLO_ACK"
    const val MSG_TRANSFER_OFFER = "TRANSFER_OFFER"
    const val MSG_TRANSFER_ACCEPT = "TRANSFER_ACCEPT"
    const val MSG_TRANSFER_REJECT = "TRANSFER_REJECT"
    const val MSG_FILE_START = "FILE_START"
    const val MSG_FILE_RESUME_OFFSET = "FILE_RESUME_OFFSET"
    const val MSG_FILE_COMPLETE = "FILE_COMPLETE"
    const val MSG_FILE_ACK = "FILE_ACK"
    const val MSG_TRANSFER_DONE = "TRANSFER_DONE"
    const val MSG_CANCEL = "CANCEL"
    const val MSG_ERROR = "ERROR"

    fun encodeDiscoveryBeacon(
        deviceId: String,
        deviceName: String,
        tcpPort: Int,
        androidVersion: String,
        wifiP2pSupported: Boolean,
        bleSupported: Boolean,
        publicKeyBase64: String
    ): ByteArray {
        val json = JSONObject().apply {
            put("app", "AIRLINK")
            put("v", PROTOCOL_VERSION)
            put("id", deviceId)
            put("name", deviceName.take(64))
            put("platform", DevicePlatform.ANDROID.name)
            put("port", tcpPort)
            put("os", androidVersion.take(24))
            put("p2p", wifiP2pSupported)
            put("ble", bleSupported)
            put("pub", publicKeyBase64)
            put("ts", System.currentTimeMillis())
        }
        return json.toString().toByteArray(Charsets.UTF_8)
    }

    fun decodeDiscoveryBeacon(bytes: ByteArray, senderIp: String): DecodedBeacon? {
        return runCatching {
            val text = String(bytes, Charsets.UTF_8)
            val json = JSONObject(text)
            if (json.optString("app") != "AIRLINK") return null
            if (json.optInt("v", -1) != PROTOCOL_VERSION) return null
            val id = json.optString("id").takeIf { it.isNotBlank() } ?: return null
            val name = json.optString("name").takeIf { it.isNotBlank() } ?: "AirLink Device"
            val port = json.optInt("port", TRANSFER_TCP_PORT).takeIf { it in 1024..65535 }
                ?: TRANSFER_TCP_PORT
            val platformStr = json.optString("platform", DevicePlatform.ANDROID.name)
            val platform = runCatching { DevicePlatform.valueOf(platformStr) }
                .getOrDefault(DevicePlatform.ANDROID)
            DecodedBeacon(
                deviceId = id,
                deviceName = name.take(64),
                platform = platform,
                androidVersion = json.optString("os").takeIf { it.isNotBlank() },
                ipAddress = senderIp,
                port = port,
                wifiP2pSupported = json.optBoolean("p2p", false),
                bleSupported = json.optBoolean("ble", false),
                publicKeyBase64 = json.optString("pub").takeIf { it.isNotBlank() }
            )
        }.getOrNull()
    }

    fun encodeQrPayload(payload: QrPairingPayload): String {
        val json = JSONObject().apply {
            put("app", "AIRLINK")
            put("v", payload.version)
            put("sid", payload.sessionId)
            put("id", payload.deviceId)
            put("name", payload.deviceName.take(64))
            put("plat", payload.platform)
            put("ip", payload.ipAddress ?: "")
            put("port", payload.port)
            put("p2p", payload.wifiP2pSupported)
            put("ble", payload.bleSupported)
            put("pub", payload.publicKeyBase64)
            put("nonce", payload.nonce)
            put("exp", payload.expiresAtMillis)
            put("sig", payload.signatureBase64)
        }
        return "airlink://pair?d=${android.util.Base64.encodeToString(
            json.toString().toByteArray(Charsets.UTF_8),
            android.util.Base64.URL_SAFE or android.util.Base64.NO_WRAP or android.util.Base64.NO_PADDING
        )}"
    }

    fun decodeQrPayload(raw: String): QrPairingPayload? {
        return runCatching {
            val trimmed = raw.trim()
            val encoded = when {
                trimmed.startsWith("airlink://pair?d=") -> trimmed.removePrefix("airlink://pair?d=")
                trimmed.startsWith("{") -> null
                else -> return null
            }
            val jsonStr = if (encoded != null) {
                String(
                    android.util.Base64.decode(
                        encoded,
                        android.util.Base64.URL_SAFE or android.util.Base64.NO_WRAP or android.util.Base64.NO_PADDING
                    ),
                    Charsets.UTF_8
                )
            } else {
                trimmed
            }
            val json = JSONObject(jsonStr)
            if (json.optString("app") != "AIRLINK") return null
            val version = json.optInt("v", -1)
            if (version != PROTOCOL_VERSION) return null
            val sessionId = json.optString("sid").takeIf { it.isNotBlank() } ?: return null
            val deviceId = json.optString("id").takeIf { it.isNotBlank() } ?: return null
            val pub = json.optString("pub").takeIf { it.isNotBlank() } ?: return null
            val nonce = json.optString("nonce").takeIf { it.isNotBlank() } ?: return null
            val sig = json.optString("sig").takeIf { it.isNotBlank() } ?: return null
            val exp = json.optLong("exp", 0L)
            val port = json.optInt("port", TRANSFER_TCP_PORT)
            if (port !in 1024..65535) return null
            QrPairingPayload(
                version = version,
                sessionId = sessionId,
                deviceId = deviceId,
                deviceName = json.optString("name", "AirLink Device").take(64),
                platform = json.optString("plat", "ANDROID"),
                ipAddress = json.optString("ip").takeIf { it.isNotBlank() },
                port = port,
                wifiP2pSupported = json.optBoolean("p2p", false),
                bleSupported = json.optBoolean("ble", false),
                publicKeyBase64 = pub,
                nonce = nonce,
                expiresAtMillis = exp,
                signatureBase64 = sig
            )
        }.getOrNull()
    }

    fun buildOfferFilesJson(files: List<OfferFileMeta>): JSONArray {
        return JSONArray().apply {
            files.forEach { f ->
                put(JSONObject().apply {
                    put("id", f.id)
                    put("name", f.name)
                    put("size", f.sizeBytes)
                    put("mime", f.mimeType)
                    put("sha256", f.sha256 ?: "")
                })
            }
        }
    }

    data class DecodedBeacon(
        val deviceId: String,
        val deviceName: String,
        val platform: DevicePlatform,
        val androidVersion: String?,
        val ipAddress: String,
        val port: Int,
        val wifiP2pSupported: Boolean,
        val bleSupported: Boolean,
        val publicKeyBase64: String?
    )

    data class OfferFileMeta(
        val id: String,
        val name: String,
        val sizeBytes: Long,
        val mimeType: String,
        val sha256: String? = null
    )
}
