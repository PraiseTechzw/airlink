import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.nio.ByteBuffer
import java.security.KeyFactory
import java.security.KeyPairGenerator
import java.security.MessageDigest
import java.security.SecureRandom
import java.security.spec.ECGenParameterSpec
import java.security.spec.X509EncodedKeySpec
import java.util.Base64
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import javax.crypto.Cipher
import javax.crypto.KeyAgreement
import javax.crypto.Mac
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec
import kotlin.concurrent.thread

/**
 * Shared AirLink Protocol v1 engine for the desktop companions (CLI + GUI).
 * Cross-platform: Linux, Windows, and any OS with Java 17+.
 *
 * - UDP discovery beacon on port 47589
 * - TCP transfer server/client on port 47590
 * - Ephemeral ECDH P-256 → HKDF-SHA256 → AES-256-GCM with replay protection
 * - Streaming SHA-256 verification, recursive folders, traversal-safe receiving
 */
const val PROTOCOL_VERSION: Int = 1
const val DISCOVERY_UDP_PORT: Int = 47589
const val TRANSFER_TCP_PORT: Int = 47590
const val CHUNK_SIZE_BYTES: Int = 256 * 1024
const val SOCKET_BUFFER_BYTES: Int = 1024 * 1024
const val MAX_FRAME_SIZE_BYTES: Int = 4 * 1024 * 1024

private const val FRAME_CONTROL_JSON: Byte = 0x01
private const val FRAME_DATA_CHUNK: Byte = 0x02
private const val FRAME_ENCRYPTED: Byte = 0x03

data class PeerInfo(
    val id: String,
    val name: String,
    val platform: String,
    val ip: String,
    val port: Int,
    val lastSeenMs: Long
)

data class TransferEvent(
    val kind: Kind,
    val message: String,
    val peer: String? = null,
    val path: String? = null
) {
    enum class Kind { INFO, SENT, RECEIVED, WARN }
}

internal class DesktopCrypto {
    private val keyPair = KeyPairGenerator.getInstance("EC").apply {
        initialize(ECGenParameterSpec("secp256r1"))
    }.generateKeyPair()
    private val random = SecureRandom()
    val publicKeyBase64: String = Base64.getEncoder().encodeToString(keyPair.public.encoded)

    fun deriveSession(peerPubB64: String): Session {
        val peerPubBytes = Base64.getDecoder().decode(peerPubB64)
        val peerPub = KeyFactory.getInstance("EC").generatePublic(X509EncodedKeySpec(peerPubBytes))
        val ka = KeyAgreement.getInstance("ECDH")
        ka.init(keyPair.private)
        ka.doPhase(peerPub, true)
        val shared = ka.generateSecret()
        val keyBytes = hkdfSha256(shared, "airlink-v1-salt".toByteArray(), "airlink-aes-gcm".toByteArray(), 32)
        return Session(SecretKeySpec(keyBytes, "AES"))
    }

    private fun hkdfSha256(ikm: ByteArray, salt: ByteArray, info: ByteArray, length: Int): ByteArray {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(salt, "HmacSHA256"))
        val prk = mac.doFinal(ikm)
        mac.init(SecretKeySpec(prk, "HmacSHA256"))
        mac.update(info)
        mac.update(byteArrayOf(1))
        return mac.doFinal().copyOf(length)
    }

    inner class Session(private val key: SecretKeySpec) {
        private val txSeq = AtomicLong(1L)
        private val rxSeq = AtomicLong(0L)

        fun encrypt(innerType: Byte, payload: ByteArray): ByteArray {
            val seq = txSeq.getAndIncrement()
            val iv = ByteArray(12).also { random.nextBytes(it) }
            val aad = ByteBuffer.allocate(9).put(PROTOCOL_VERSION.toByte()).putLong(seq).array()
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, iv))
            cipher.updateAAD(aad)
            val plain = ByteArray(1 + payload.size).also {
                it[0] = innerType
                System.arraycopy(payload, 0, it, 1, payload.size)
            }
            val encrypted = cipher.doFinal(plain)
            return ByteBuffer.allocate(12 + 8 + encrypted.size).put(iv).putLong(seq).put(encrypted).array()
        }

        fun decrypt(frame: ByteArray): Pair<Byte, ByteArray> {
            require(frame.size > 20) { "Truncated encrypted frame" }
            val buf = ByteBuffer.wrap(frame)
            val iv = ByteArray(12).also { buf.get(it) }
            val seq = buf.getLong()
            val prev = rxSeq.get()
            if (seq <= prev) throw SecurityException("Replay detected seq=$seq <= $prev")
            rxSeq.set(seq)
            val ct = ByteArray(buf.remaining()).also { buf.get(it) }
            val aad = ByteBuffer.allocate(9).put(PROTOCOL_VERSION.toByte()).putLong(seq).array()
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
            cipher.updateAAD(aad)
            val plain = cipher.doFinal(ct)
            return plain[0] to plain.copyOfRange(1, plain.size)
        }
    }
}

internal fun detectPlatform(): Pair<String, String> {
    val os = System.getProperty("os.name", "Unknown").lowercase()
    return when {
        os.contains("win") -> "WINDOWS" to "Windows"
        os.contains("mac") -> "MACOS" to "macOS"
        else -> "LINUX" to "Linux"
    }
}

internal fun sanitizeFileName(raw: String): String {
    val base = raw.substringAfterLast('/').substringAfterLast('\\')
        .replace(Regex("[\\r\\n\\t:*?\"<>|]"), "_").trim('.', ' ')
    return if (base.isEmpty() || base == "." || base == "..") "airlink_file_${System.currentTimeMillis()}"
    else base.take(180)
}

internal fun sanitizeRelativePath(raw: String?): String? {
    if (raw.isNullOrBlank()) return null
    val parts = raw.replace('\\', '/').trim().trimStart('/').split('/')
        .map { it.replace(Regex("[:*?\"<>|\\r\\n\\t\\u0000]"), "_").trim('.', ' ') }
        .filter { it.isNotEmpty() && it != "." && it != ".." }
    return if (parts.isEmpty()) null else parts.joinToString("/")
}

internal fun jsonStringField(json: String, key: String): String? =
    Regex("\"$key\"\\s*:\\s*\"([^\"]*)\"").find(json)?.groupValues?.get(1)

internal fun jsonLongField(json: String, key: String): Long? =
    Regex("\"$key\"\\s*:\\s*(\\d+)").find(json)?.groupValues?.get(1)?.toLongOrNull()

internal fun escapeJson(s: String): String =
    s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "")

private fun writeFrame(
    out: DataOutputStream,
    type: Byte,
    payload: ByteArray,
    session: DesktopCrypto.Session?,
    flush: Boolean = true
) {
    val (wireType, wireBytes) = if (session == null) {
        type to payload
    } else {
        FRAME_ENCRYPTED to session.encrypt(type, payload)
    }
    require(wireBytes.size <= MAX_FRAME_SIZE_BYTES)
    out.writeByte(wireType.toInt())
    out.writeInt(wireBytes.size)
    out.write(wireBytes)
    if (flush) out.flush()
}

private fun readFrame(input: DataInputStream, session: DesktopCrypto.Session?): Pair<Byte, ByteArray> {
    val type = input.readByte()
    val len = input.readInt()
    if (len < 0 || len > MAX_FRAME_SIZE_BYTES) throw SecurityException("Invalid frame length: $len")
    val bytes = ByteArray(len)
    input.readFully(bytes)
    if (session == null) return type to bytes
    if (type != FRAME_ENCRYPTED) throw SecurityException("Expected encrypted frame")
    return session.decrypt(bytes)
}

/**
 * Cross-platform AirLink desktop engine. Use from CLI, Swing GUI, or any JVM frontend.
 */
class AirLinkDesktopCore(
    private val onEvent: (TransferEvent) -> Unit = {}
) : AutoCloseable {

    val deviceId: String = "desktop-${detectPlatform().first.lowercase()}-${
        UUID.randomUUID().toString().replace("-", "").take(12)
    }"

    val hostName: String = runCatching {
        if (detectPlatform().first == "WINDOWS") System.getenv("COMPUTERNAME")
            ?: InetAddress.getLocalHost().hostName
        else InetAddress.getLocalHost().hostName
    }.getOrDefault("AirLink Desktop")

    val receiveDir: File = File(System.getProperty("user.home"), "Downloads/AirLink").apply { mkdirs() }

    private val crypto = DesktopCrypto()
    private val peers = ConcurrentHashMap<String, PeerInfo>()
    private val running = AtomicBoolean(false)
    private var serverSocket: ServerSocket? = null
    private var udpSocket: DatagramSocket? = null
    private var tcpPort: Int = TRANSFER_TCP_PORT

    fun start() {
        if (!running.compareAndSet(false, true)) return

        serverSocket = runCatching {
            ServerSocket().apply {
                reuseAddress = true
                bind(InetSocketAddress(TRANSFER_TCP_PORT))
            }
        }.getOrElse { ServerSocket(0) }
        tcpPort = serverSocket!!.localPort

        emit(TransferEvent.Kind.INFO, "AirLink ready as '$hostName' (TCP port $tcpPort)")
        emit(TransferEvent.Kind.INFO, "Receiving files into ${receiveDir.absolutePath}")

        thread(isDaemon = true, name = "airlink-tcp-accept") { acceptLoop() }
        udpSocket = runCatching {
            DatagramSocket(null).apply {
                reuseAddress = true
                broadcast = true
                bind(InetSocketAddress(DISCOVERY_UDP_PORT))
                soTimeout = 1000
            }
        }.getOrNull()
        thread(isDaemon = true, name = "airlink-udp-rx") { receiveLoop() }
        thread(isDaemon = true, name = "airlink-udp-tx") { beaconLoop() }
        thread(isDaemon = true, name = "airlink-prune") { pruneLoop() }
    }

    fun listeningPort(): Int = tcpPort

    fun peers(): List<PeerInfo> = peers.values.sortedByDescending { it.lastSeenMs }

    /** Sends one file or an entire folder tree to [peer]. Safe to call from a worker thread. */
    fun send(peer: PeerInfo, target: File): List<String> {
        require(target.exists()) { "File or folder does not exist: ${target.absolutePath}" }
        val files = if (target.isDirectory) {
            target.walkTopDown().filter { it.isFile }.toList()
        } else listOf(target)
        require(files.isNotEmpty()) { "Folder is empty: ${target.absolutePath}" }

        val sentNames = mutableListOf<String>()
        Socket().use { sock ->
            sock.tcpNoDelay = true
            sock.sendBufferSize = SOCKET_BUFFER_BYTES
            sock.receiveBufferSize = SOCKET_BUFFER_BYTES
            sock.connect(InetSocketAddress(peer.ip, peer.port), 10_000)

            val input = DataInputStream(BufferedInputStream(sock.getInputStream(), CHUNK_SIZE_BYTES))
            val output = DataOutputStream(BufferedOutputStream(sock.getOutputStream(), CHUNK_SIZE_BYTES))

            val hello = """{"type":"HELLO","v":1,"id":"$deviceId","name":"${escapeJson(hostName)}","plat":"${detectPlatform().first}","enc":true,"pub":"${crypto.publicKeyBase64}"}"""
            writeFrame(output, FRAME_CONTROL_JSON, hello.toByteArray(), null)

            val (_, ackBytes) = readFrame(input, null)
            val peerPub = jsonStringField(String(ackBytes, Charsets.UTF_8), "pub")
                ?: error("Peer did not send its public key")
            val session = crypto.deriveSession(peerPub)

            val filesArr = files.mapIndexed { idx, f ->
                """{"id":"f$idx","name":"${escapeJson(f.name)}","size":${f.length()},"mime":"application/octet-stream","sha256":""}"""
            }.joinToString(",")
            val total = files.sumOf { it.length() }
            val offer = """{"type":"TRANSFER_OFFER","tid":"${UUID.randomUUID()}","transport":"LOCAL_NETWORK","totalBytes":$total,"files":[$filesArr]}"""
            writeFrame(output, FRAME_CONTROL_JSON, offer.toByteArray(), session)

            val (_, decBytes) = readFrame(input, session)
            if (jsonStringField(String(decBytes, Charsets.UTF_8), "type") != "TRANSFER_ACCEPT") {
                error("${peer.name} declined the transfer")
            }

            val buf = ByteArray(CHUNK_SIZE_BYTES)
            files.forEachIndexed { idx, f ->
                val rel = if (target.isDirectory) {
                    sanitizeRelativePath("${target.name}/${f.relativeTo(target).path}")
                } else null
                val relPart = if (rel != null) ""","relPath":"${escapeJson(rel)}"""" else ""
                writeFrame(
                    output,
                    FRAME_CONTROL_JSON,
                    """{"type":"FILE_START","id":"f$idx","name":"${escapeJson(f.name)}","size":${f.length()},"mime":"application/octet-stream"$relPart}""".toByteArray(),
                    session
                )
                val digest = MessageDigest.getInstance("SHA-256")
                var sent = 0L
                BufferedInputStream(FileInputStream(f), CHUNK_SIZE_BYTES).use { bis ->
                    while (true) {
                        val r = bis.read(buf)
                        if (r <= 0) break
                        digest.update(buf, 0, r)
                        val chunk = if (r == buf.size) buf else buf.copyOf(r)
                        writeFrame(output, FRAME_DATA_CHUNK, chunk, session, flush = false)
                        sent += r
                    }
                }
                output.flush()
                val sha = digest.digest().joinToString("") { "%02x".format(it) }
                writeFrame(
                    output,
                    FRAME_CONTROL_JSON,
                    """{"type":"FILE_COMPLETE","id":"f$idx","size":$sent,"sha256":"$sha"}""".toByteArray(),
                    session
                )
                readFrame(input, session)
                val label = rel ?: f.name
                sentNames += label
                emit(TransferEvent.Kind.SENT, "Sent $label ($sent bytes)", peer.name, f.absolutePath)
            }
            writeFrame(output, FRAME_CONTROL_JSON, """{"type":"TRANSFER_DONE"}""".toByteArray(), session)
            emit(TransferEvent.Kind.INFO, "Completed ${files.size} file(s) to ${peer.name}", peer.name)
        }
        return sentNames
    }

    private fun acceptLoop() {
        val server = serverSocket ?: return
        while (running.get() && !server.isClosed) {
            val client = runCatching { server.accept() }.getOrNull() ?: break
            thread(isDaemon = true, name = "airlink-transfer") {
                runCatching { handleIncoming(client) }
                    .onFailure { emit(TransferEvent.Kind.WARN, "Transfer error: ${it.message}") }
            }
        }
    }

    private fun handleIncoming(client: Socket) {
        client.use { sock ->
            sock.tcpNoDelay = true
            sock.sendBufferSize = SOCKET_BUFFER_BYTES
            sock.receiveBufferSize = SOCKET_BUFFER_BYTES
            val input = DataInputStream(BufferedInputStream(sock.getInputStream(), CHUNK_SIZE_BYTES))
            val output = DataOutputStream(BufferedOutputStream(sock.getOutputStream(), CHUNK_SIZE_BYTES))

            val (_, helloBytes) = readFrame(input, null)
            val hello = String(helloBytes, Charsets.UTF_8)
            val peerName = jsonStringField(hello, "name") ?: "AirLink Peer"
            val peerPub = jsonStringField(hello, "pub") ?: return
            val ack = """{"type":"HELLO_ACK","v":1,"id":"$deviceId","name":"${escapeJson(hostName)}","enc":true,"pub":"${crypto.publicKeyBase64}"}"""
            writeFrame(output, FRAME_CONTROL_JSON, ack.toByteArray(), null)
            val session = crypto.deriveSession(peerPub)

            val (_, offerBytes) = readFrame(input, session)
            val offer = String(offerBytes, Charsets.UTF_8)
            if (jsonStringField(offer, "type") != "TRANSFER_OFFER") return
            emit(TransferEvent.Kind.INFO, "Incoming transfer from $peerName", peerName)
            writeFrame(output, FRAME_CONTROL_JSON, """{"type":"TRANSFER_ACCEPT"}""".toByteArray(), session)

            while (true) {
                val (t, p) = readFrame(input, session)
                if (t != FRAME_CONTROL_JSON) continue
                val msg = String(p, Charsets.UTF_8)
                when (jsonStringField(msg, "type")) {
                    "FILE_START" -> {
                        val fid = jsonStringField(msg, "id") ?: "0"
                        val name = sanitizeFileName(jsonStringField(msg, "name") ?: "file")
                        val rel = sanitizeRelativePath(jsonStringField(msg, "relPath"))
                        val targetDir = rel?.substringBeforeLast('/', "")
                            ?.takeIf { it.isNotBlank() && it != rel }
                            ?.let { File(receiveDir, it) } ?: receiveDir
                        targetDir.mkdirs()
                        val part = File.createTempFile("airlink_", ".part", receiveDir)
                        val digest = MessageDigest.getInstance("SHA-256")
                        var expectedSha: String? = null
                        BufferedOutputStream(FileOutputStream(part), CHUNK_SIZE_BYTES).use { bos ->
                            while (true) {
                                val (innerType, innerPayload) = readFrame(input, session)
                                if (innerType == FRAME_DATA_CHUNK) {
                                    bos.write(innerPayload)
                                    digest.update(innerPayload)
                                } else if (innerType == FRAME_CONTROL_JSON) {
                                    val end = String(innerPayload, Charsets.UTF_8)
                                    if (jsonStringField(end, "type") == "FILE_COMPLETE") {
                                        expectedSha = jsonStringField(end, "sha256")?.takeIf { it.isNotBlank() }
                                        break
                                    }
                                }
                            }
                        }
                        val actualSha = digest.digest().joinToString("") { "%02x".format(it) }
                        val verified = expectedSha == null ||
                            MessageDigest.isEqual(expectedSha!!.toByteArray(), actualSha.toByteArray())
                        if (verified) {
                            var dest = File(targetDir, name)
                            var c = 1
                            while (dest.exists()) {
                                val base = name.substringBeforeLast('.')
                                val ext = name.substringAfterLast('.', "")
                                val next = if (ext.isNotEmpty() && base != name) "$base ($c).$ext" else "$name ($c)"
                                dest = File(targetDir, next)
                                c++
                            }
                            part.renameTo(dest)
                            emit(TransferEvent.Kind.RECEIVED, "Saved ${dest.name} (SHA-256 verified)", peerName, dest.absolutePath)
                        } else {
                            part.delete()
                            emit(TransferEvent.Kind.WARN, "Rejected $name: integrity mismatch", peerName)
                        }
                        val ackJson = """{"type":"FILE_ACK","id":"$fid","verified":$verified,"sha256":"$actualSha"}"""
                        writeFrame(output, FRAME_CONTROL_JSON, ackJson.toByteArray(), session)
                    }
                    "TRANSFER_DONE" -> {
                        emit(TransferEvent.Kind.INFO, "Transfer from $peerName completed", peerName)
                        return
                    }
                }
            }
        }
    }

    private fun receiveLoop() {
        val socket = udpSocket ?: return
        val buf = ByteArray(4096)
        while (running.get() && !socket.isClosed) {
            val pkt = DatagramPacket(buf, buf.size)
            runCatching {
                socket.receive(pkt)
                val text = String(pkt.data, 0, pkt.length, Charsets.UTF_8)
                val id = jsonStringField(text, "id") ?: return@runCatching
                if (id == deviceId || jsonStringField(text, "app") != "AIRLINK") return@runCatching
                val name = jsonStringField(text, "name") ?: "AirLink Device"
                val plat = jsonStringField(text, "platform") ?: "ANDROID"
                val port = jsonLongField(text, "port")?.toInt() ?: TRANSFER_TCP_PORT
                peers[id] = PeerInfo(id, name, plat, pkt.address.hostAddress ?: "", port, System.currentTimeMillis())
            }
        }
    }

    private fun beaconLoop() {
        val socket = udpSocket ?: return
        val (platform, osLabel) = detectPlatform()
        val beacon = """{"app":"AIRLINK","v":1,"id":"$deviceId","name":"${escapeJson(hostName)}","platform":"$platform","port":$tcpPort,"os":"$osLabel","p2p":false,"ble":false,"pub":"${crypto.publicKeyBase64}"}"""
            .toByteArray(Charsets.UTF_8)
        while (running.get() && !socket.isClosed) {
            runCatching {
                socket.send(DatagramPacket(beacon, beacon.size, InetAddress.getByName("255.255.255.255"), DISCOVERY_UDP_PORT))
            }
            Thread.sleep(3000L)
        }
    }

    private fun pruneLoop() {
        while (running.get()) {
            val cutoff = System.currentTimeMillis() - 12_000L
            peers.entries.removeIf { it.value.lastSeenMs < cutoff }
            Thread.sleep(2000L)
        }
    }

    private fun emit(kind: TransferEvent.Kind, message: String, peer: String? = null, path: String? = null) {
        runCatching { onEvent(TransferEvent(kind, message, peer, path)) }
    }

    override fun close() {
        running.set(false)
        runCatching { udpSocket?.close() }
        runCatching { serverSocket?.close() }
    }
}
