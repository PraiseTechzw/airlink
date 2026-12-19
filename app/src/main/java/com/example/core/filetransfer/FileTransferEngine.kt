package com.example.core.filetransfer

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.core.common.FormatUtils
import com.example.core.diagnostics.DiagnosticLogger
import com.example.core.security.SecurityManager
import com.example.data.protocols.AirLinkProtocol
import com.example.domain.models.ActiveTransferState
import com.example.domain.models.DevicePlatform
import com.example.domain.models.DiscoveredDevice
import com.example.domain.models.IncomingTransferRequest
import com.example.domain.models.SharedFileItem
import com.example.domain.models.TransferDirection
import com.example.domain.models.TransferFileProgress
import com.example.domain.models.TransferStatus
import com.example.domain.models.TransportType
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.security.MessageDigest
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Production chunked streaming file-transfer engine implementing AirLink Protocol v1.
 * Supports:
 * - Real TCP server/client sockets (LAN / Wi-Fi Direct) & arbitrary streams (RFCOMM)
 * - Ephemeral ECDH P-256 key exchange + AES-256-GCM frame encryption with replay protection
 * - 256 KB buffered streaming & 1 MB TCP windows (never loads large files into RAM)
 * - Single-pass streaming SHA-256 integrity verification on every file
 * - Coalesced TCP flushing & 80 ms UI progress throttling for peak Wi-Fi 5/6/6E speed
 * - Storage space check via StatFs, filename sanitization, collision handling
 * - Pause/resume & cancellation with partial temp file cleanup
 * - Real measured speed & ETA reporting
 */
class FileTransferEngine(
    private val context: Context,
    private val securityManager: SecurityManager,
    private val logger: DiagnosticLogger,
    private val onTransferFinished: (ActiveTransferState) -> Unit
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var serverSocket: ServerSocket? = null
    private var acceptJob: Job? = null
    private var activeTransferJob: Job? = null
    private var activeSocket: Socket? = null
    private val pausedFlag = AtomicBoolean(false)
    private val cancelledFlag = AtomicBoolean(false)
    private val pendingApprovals = ConcurrentHashMap<String, CompletableDeferred<Boolean>>()

    private val _listeningPort = MutableStateFlow(AirLinkProtocol.TRANSFER_TCP_PORT)
    val listeningPort: StateFlow<Int> = _listeningPort.asStateFlow()

    private val _activeTransfer = MutableStateFlow<ActiveTransferState?>(null)
    val activeTransfer: StateFlow<ActiveTransferState?> = _activeTransfer.asStateFlow()

    private val _incomingRequest = MutableStateFlow<IncomingTransferRequest?>(null)
    val incomingRequest: StateFlow<IncomingTransferRequest?> = _incomingRequest.asStateFlow()

    fun startServer(
        deviceId: String,
        deviceName: String,
        encryptionPreferred: Boolean,
        autoReceive: Boolean,
        customSaveDirUri: () -> String?
    ) {
        stopServer()
        acceptJob = scope.launch {
            val socket = runCatching {
                ServerSocket().apply {
                    reuseAddress = true
                    bind(InetSocketAddress(AirLinkProtocol.TRANSFER_TCP_PORT))
                }
            }.getOrElse {
                runCatching { ServerSocket(0) }.getOrNull()
            } ?: run {
                logger.error("Transfer", "Unable to open TCP receive server socket")
                return@launch
            }
            serverSocket = socket
            _listeningPort.value = socket.localPort
            logger.info("Transfer", "Receive server listening on port ${socket.localPort}")

            while (isActive && !socket.isClosed) {
                val client = runCatching { socket.accept() }.getOrNull() ?: break
                launch {
                    handleIncomingSocket(
                        socket = client,
                        selfDeviceId = deviceId,
                        selfDeviceName = deviceName,
                        encryptionPreferred = encryptionPreferred,
                        autoReceive = autoReceive,
                        customSaveDirUri = customSaveDirUri()
                    )
                }
            }
        }
    }

    fun stopServer() {
        acceptJob?.cancel()
        acceptJob = null
        runCatching { serverSocket?.close() }
        serverSocket = null
    }

    fun respondToIncomingRequest(requestId: String, accepted: Boolean) {
        pendingApprovals.remove(requestId)?.complete(accepted)
        if (_incomingRequest.value?.requestId == requestId) {
            _incomingRequest.value = null
        }
    }

    fun togglePause() {
        val current = _activeTransfer.value ?: return
        val nextPaused = !pausedFlag.get()
        pausedFlag.set(nextPaused)
        _activeTransfer.value = current.copy(
            status = if (nextPaused) TransferStatus.PAUSED else TransferStatus.ACTIVE
        )
    }

    fun cancelActiveTransfer() {
        cancelledFlag.set(true)
        pausedFlag.set(false)
        runCatching { activeSocket?.close() }
        activeTransferJob?.cancel()
        val current = _activeTransfer.value
        if (current != null && current.status != TransferStatus.COMPLETED) {
            val cancelled = current.copy(
                status = TransferStatus.CANCELLED,
                errorMessage = "Transfer cancelled by user.",
                completedAtMillis = System.currentTimeMillis()
            )
            _activeTransfer.value = cancelled
            onTransferFinished(cancelled)
        }
    }

    fun clearActiveTransfer() {
        _activeTransfer.value = null
    }

    fun sendFilesOverTcp(
        peer: DiscoveredDevice,
        files: List<SharedFileItem>,
        selfDeviceId: String,
        selfDeviceName: String,
        encryptionEnabled: Boolean,
        transport: TransportType = peer.primaryTransport
    ) {
        val targetIp = peer.ipAddress
        if (targetIp.isNullOrBlank()) {
            val failed = ActiveTransferState(
                transferId = UUID.randomUUID().toString(),
                peerName = peer.name,
                peerId = peer.id,
                direction = TransferDirection.SENT,
                transport = transport,
                encrypted = encryptionEnabled,
                status = TransferStatus.FAILED,
                files = files.map {
                    TransferFileProgress(
                        fileId = it.id,
                        fileName = it.name,
                        mimeType = it.mimeType,
                        totalBytes = it.sizeBytes,
                        transferredBytes = 0L,
                        status = TransferStatus.FAILED,
                        previewUri = it.uri.toString(),
                        errorMessage = "No reachable IP address for ${peer.name}. Pair via QR or connect to the same Wi-Fi."
                    )
                },
                bytesTransferred = 0L,
                totalBytes = files.sumOf { it.sizeBytes },
                speedBytesPerSec = 0.0,
                startedAtMillis = System.currentTimeMillis(),
                completedAtMillis = System.currentTimeMillis(),
                errorMessage = "No reachable IP address for ${peer.name}."
            )
            _activeTransfer.value = failed
            onTransferFinished(failed)
            return
        }

        cancelledFlag.set(false)
        pausedFlag.set(false)
        activeTransferJob?.cancel()
        val transferId = UUID.randomUUID().toString()
        val totalBytes = files.sumOf { it.sizeBytes }
        val initialFiles = files.map {
            TransferFileProgress(
                fileId = it.id,
                fileName = it.name,
                mimeType = it.mimeType,
                totalBytes = it.sizeBytes,
                transferredBytes = 0L,
                status = TransferStatus.PENDING,
                previewUri = it.uri.toString()
            )
        }
        val startedAt = System.currentTimeMillis()
        _activeTransfer.value = ActiveTransferState(
            transferId = transferId,
            peerName = peer.name,
            peerId = peer.id,
            direction = TransferDirection.SENT,
            transport = transport,
            encrypted = encryptionEnabled,
            status = TransferStatus.PENDING,
            files = initialFiles,
            bytesTransferred = 0L,
            totalBytes = totalBytes,
            speedBytesPerSec = 0.0,
            startedAtMillis = startedAt
        )

        activeTransferJob = scope.launch {
            var socket: Socket? = null
            try {
                socket = Socket().apply {
                    tcpNoDelay = true
                    soTimeout = 30_000
                    runCatching { sendBufferSize = AirLinkProtocol.SOCKET_BUFFER_BYTES }
                    runCatching { receiveBufferSize = AirLinkProtocol.SOCKET_BUFFER_BYTES }
                    connect(InetSocketAddress(targetIp, peer.port), 10_000)
                }
                activeSocket = socket
                val input = DataInputStream(BufferedInputStream(socket.getInputStream(), AirLinkProtocol.CHUNK_SIZE_BYTES))
                val output = DataOutputStream(BufferedOutputStream(socket.getOutputStream(), AirLinkProtocol.CHUNK_SIZE_BYTES))

                // Step 1: HELLO handshake with ephemeral ECDH public key
                val hello = JSONObject().apply {
                    put("type", AirLinkProtocol.MSG_HELLO)
                    put("v", AirLinkProtocol.PROTOCOL_VERSION)
                    put("id", selfDeviceId)
                    put("name", selfDeviceName)
                    put("plat", DevicePlatform.ANDROID.name)
                    put("enc", encryptionEnabled)
                    put("pub", securityManager.publicKeyBase64)
                }
                writePlainFrame(output, AirLinkProtocol.FRAME_CONTROL_JSON, hello.toString().toByteArray())

                val (_, ackBytes) = readPlainFrame(input)
                val ack = JSONObject(String(ackBytes, Charsets.UTF_8))
                if (ack.optString("type") != AirLinkProtocol.MSG_HELLO_ACK) {
                    throw IllegalStateException("Unexpected handshake response from peer.")
                }
                val peerPub = ack.optString("pub")
                val useEncryption = encryptionEnabled && ack.optBoolean("enc", true) && peerPub.isNotBlank()
                val sessionCrypto = if (useEncryption) {
                    securityManager.deriveSessionCipher(peerPub)
                } else null

                updateTransfer { it.copy(encrypted = useEncryption, verificationCode = sessionCrypto?.verificationCode) }

                // Step 2: Build offer metadata instantly (SHA-256 is computed in a single streaming pass during send!)
                val metas = files.map { file ->
                    AirLinkProtocol.OfferFileMeta(
                        id = file.id,
                        name = FormatUtils.sanitizeFileName(file.name),
                        sizeBytes = file.sizeBytes,
                        mimeType = file.mimeType,
                        sha256 = null
                    )
                }

                // Step 3: Send TRANSFER_OFFER
                val offer = JSONObject().apply {
                    put("type", AirLinkProtocol.MSG_TRANSFER_OFFER)
                    put("tid", transferId)
                    put("transport", transport.name)
                    put("totalBytes", totalBytes)
                    put("files", AirLinkProtocol.buildOfferFilesJson(metas))
                }
                writeSessionFrame(output, AirLinkProtocol.FRAME_CONTROL_JSON, offer.toString().toByteArray(), sessionCrypto)

                val (_, decisionBytes) = readSessionFrame(input, sessionCrypto)
                val decision = JSONObject(String(decisionBytes, Charsets.UTF_8))
                if (decision.optString("type") != AirLinkProtocol.MSG_TRANSFER_ACCEPT) {
                    val reason = decision.optString("reason", "Transfer declined by ${peer.name}.")
                    throw IllegalStateException(reason)
                }

                // Step 4: Stream each file in 256 KB chunks with inline SHA-256 and coalesced TCP flushing
                updateTransfer { it.copy(status = TransferStatus.ACTIVE) }
                var globalSent = 0L
                val speedTracker = SpeedTracker()
                val fileStates = initialFiles.toMutableList()
                val chunkBuf = ByteArray(AirLinkProtocol.CHUNK_SIZE_BYTES)
                val uiIntervalNs = 80_000_000L
                var lastUiUpdateNs = 0L

                files.forEachIndexed { idx, file ->
                    if (cancelledFlag.get()) throw InterruptedException("Cancelled")
                    val meta = metas[idx]
                    fileStates[idx] = fileStates[idx].copy(status = TransferStatus.ACTIVE)
                    updateTransfer { it.copy(files = fileStates.toList()) }

                    val startMsg = JSONObject().apply {
                        put("type", AirLinkProtocol.MSG_FILE_START)
                        put("id", meta.id)
                        put("name", meta.name)
                        put("size", meta.sizeBytes)
                        put("mime", meta.mimeType)
                        file.relativePath?.let { put("relPath", it) }
                    }
                    writeSessionFrame(output, AirLinkProtocol.FRAME_CONTROL_JSON, startMsg.toString().toByteArray(), sessionCrypto)

                    var fileSent = 0L
                    val digest = MessageDigest.getInstance("SHA-256")
                    context.contentResolver.openInputStream(file.uri)?.use { stream ->
                        BufferedInputStream(stream, AirLinkProtocol.CHUNK_SIZE_BYTES).use { bis ->
                            while (true) {
                                while (pausedFlag.get() && !cancelledFlag.get()) {
                                    output.flush()
                                    Thread.sleep(150L)
                                }
                                if (cancelledFlag.get()) throw InterruptedException("Cancelled")
                                val read = bis.read(chunkBuf)
                                if (read <= 0) break
                                digest.update(chunkBuf, 0, read)
                                val payload = if (read == chunkBuf.size) chunkBuf else chunkBuf.copyOf(read)
                                // Defer flush to control frames / end-of-file so TCP coalesces segments at wire speed
                                writeSessionFrame(output, AirLinkProtocol.FRAME_DATA_CHUNK, payload, sessionCrypto, flush = false)
                                fileSent += read
                                globalSent += read
                                val speed = speedTracker.record(read)
                                fileStates[idx] = fileStates[idx].copy(transferredBytes = fileSent)
                                val nowNs = System.nanoTime()
                                if (nowNs - lastUiUpdateNs >= uiIntervalNs) {
                                    lastUiUpdateNs = nowNs
                                    updateTransfer {
                                        it.copy(
                                            bytesTransferred = globalSent,
                                            speedBytesPerSec = speed,
                                            files = fileStates.toList()
                                        )
                                    }
                                }
                            }
                        }
                    } ?: throw IllegalStateException("Unable to open ${file.name}")

                    val sentSha = digest.digest().joinToString("") { "%02x".format(it) }
                    fileStates[idx] = fileStates[idx].copy(sha256Expected = sentSha, transferredBytes = fileSent)

                    val completeMsg = JSONObject().apply {
                        put("type", AirLinkProtocol.MSG_FILE_COMPLETE)
                        put("id", meta.id)
                        put("size", fileSent)
                        put("sha256", sentSha)
                    }
                    // Flushes all trailing data chunks + FILE_COMPLETE together
                    writeSessionFrame(output, AirLinkProtocol.FRAME_CONTROL_JSON, completeMsg.toString().toByteArray(), sessionCrypto, flush = true)

                    val (_, fileAckBytes) = readSessionFrame(input, sessionCrypto)
                    val fileAck = JSONObject(String(fileAckBytes, Charsets.UTF_8))
                    val verified = fileAck.optBoolean("verified", false)
                    fileStates[idx] = fileStates[idx].copy(
                        status = if (verified) TransferStatus.COMPLETED else TransferStatus.FAILED,
                        verified = verified,
                        sha256Actual = fileAck.optString("sha256").takeIf { it.isNotBlank() },
                        transferredBytes = fileSent
                    )
                    lastUiUpdateNs = System.nanoTime()
                    updateTransfer {
                        it.copy(
                            bytesTransferred = globalSent,
                            speedBytesPerSec = speedTracker.currentSpeed(),
                            files = fileStates.toList()
                        )
                    }
                }

                val doneMsg = JSONObject().apply { put("type", AirLinkProtocol.MSG_TRANSFER_DONE) }
                writeSessionFrame(output, AirLinkProtocol.FRAME_CONTROL_JSON, doneMsg.toString().toByteArray(), sessionCrypto)

                val allOk = fileStates.all { it.status == TransferStatus.COMPLETED }
                val finalState = _activeTransfer.value?.copy(
                    status = if (allOk) TransferStatus.COMPLETED else TransferStatus.FAILED,
                    completedAtMillis = System.currentTimeMillis(),
                    bytesTransferred = globalSent,
                    files = fileStates.toList(),
                    errorMessage = if (allOk) null else "Integrity verification failed on one or more files."
                )
                if (finalState != null) {
                    _activeTransfer.value = finalState
                    onTransferFinished(finalState)
                    logger.info("Transfer", "Send finished status=${finalState.status} bytes=$globalSent")
                }
            } catch (err: Exception) {
                val cancelled = cancelledFlag.get() || err is InterruptedException
                logger.warn("Transfer", "Send ended cancelled=$cancelled err=${err.localizedMessage}")
                val failed = _activeTransfer.value?.copy(
                    status = if (cancelled) TransferStatus.CANCELLED else TransferStatus.FAILED,
                    completedAtMillis = System.currentTimeMillis(),
                    errorMessage = if (cancelled) "Transfer cancelled." else (err.localizedMessage ?: "Transfer failed.")
                )
                if (failed != null) {
                    _activeTransfer.value = failed
                    onTransferFinished(failed)
                }
            } finally {
                activeSocket = null
                runCatching { socket?.close() }
            }
        }
    }

    private suspend fun handleIncomingSocket(
        socket: Socket,
        selfDeviceId: String,
        selfDeviceName: String,
        encryptionPreferred: Boolean,
        autoReceive: Boolean,
        customSaveDirUri: String?
    ) {
        var partialFile: File? = null
        try {
            socket.tcpNoDelay = true
            socket.soTimeout = 45_000
            runCatching { socket.sendBufferSize = AirLinkProtocol.SOCKET_BUFFER_BYTES }
            runCatching { socket.receiveBufferSize = AirLinkProtocol.SOCKET_BUFFER_BYTES }
            activeSocket = socket
            val input = DataInputStream(BufferedInputStream(socket.getInputStream(), AirLinkProtocol.CHUNK_SIZE_BYTES))
            val output = DataOutputStream(BufferedOutputStream(socket.getOutputStream(), AirLinkProtocol.CHUNK_SIZE_BYTES))

            // Step 1: HELLO
            val (_, helloBytes) = readPlainFrame(input)
            val hello = JSONObject(String(helloBytes, Charsets.UTF_8))
            if (hello.optString("type") != AirLinkProtocol.MSG_HELLO) return
            val senderId = hello.optString("id", "peer-unknown")
            val senderName = hello.optString("name", "AirLink Device").take(40)
            val senderPlatform = runCatching {
                DevicePlatform.valueOf(hello.optString("plat", DevicePlatform.ANDROID.name))
            }.getOrDefault(DevicePlatform.ANDROID)
            val peerPub = hello.optString("pub")
            val useEnc = encryptionPreferred && hello.optBoolean("enc", true) && peerPub.isNotBlank()

            val ack = JSONObject().apply {
                put("type", AirLinkProtocol.MSG_HELLO_ACK)
                put("v", AirLinkProtocol.PROTOCOL_VERSION)
                put("id", selfDeviceId)
                put("name", selfDeviceName)
                put("enc", useEnc)
                put("pub", securityManager.publicKeyBase64)
            }
            writePlainFrame(output, AirLinkProtocol.FRAME_CONTROL_JSON, ack.toString().toByteArray())
            val sessionCrypto = if (useEnc) securityManager.deriveSessionCipher(peerPub) else null

            // Step 2: Receive TRANSFER_OFFER
            val (_, offerBytes) = readSessionFrame(input, sessionCrypto)
            val offer = JSONObject(String(offerBytes, Charsets.UTF_8))
            if (offer.optString("type") != AirLinkProtocol.MSG_TRANSFER_OFFER) return
            val transferId = offer.optString("tid", UUID.randomUUID().toString())
            val totalBytes = offer.optLong("totalBytes", 0L)
            val filesJson = offer.optJSONArray("files") ?: return
            val fileNames = mutableListOf<String>()
            val incomingStates = mutableListOf<TransferFileProgress>()
            for (i in 0 until filesJson.length()) {
                val obj = filesJson.getJSONObject(i)
                val safeName = FormatUtils.sanitizeFileName(obj.optString("name", "file_$i"))
                fileNames += safeName
                incomingStates += TransferFileProgress(
                    fileId = obj.optString("id", "$i"),
                    fileName = safeName,
                    mimeType = obj.optString("mime", "application/octet-stream"),
                    totalBytes = obj.optLong("size", 0L),
                    transferredBytes = 0L,
                    status = TransferStatus.PENDING,
                    sha256Expected = obj.optString("sha256").takeIf { it.isNotBlank() }
                )
            }

            // Storage check
            val freeBytes = runCatching {
                StatFs(context.getExternalFilesDir(null)?.absolutePath ?: context.filesDir.absolutePath).availableBytes
            }.getOrDefault(Long.MAX_VALUE)
            if (totalBytes > freeBytes) {
                val reject = JSONObject().apply {
                    put("type", AirLinkProtocol.MSG_TRANSFER_REJECT)
                    put("reason", "Insufficient storage on receiver.")
                }
                writeSessionFrame(output, AirLinkProtocol.FRAME_CONTROL_JSON, reject.toString().toByteArray(), sessionCrypto)
                return
            }

            // Explicit user approval unless autoReceive is enabled
            val accepted = if (autoReceive) {
                true
            } else {
                val reqId = UUID.randomUUID().toString()
                val deferred = CompletableDeferred<Boolean>()
                pendingApprovals[reqId] = deferred
                _incomingRequest.value = IncomingTransferRequest(
                    requestId = reqId,
                    senderId = senderId,
                    senderName = senderName,
                    senderPlatform = senderPlatform,
                    transport = TransportType.LOCAL_NETWORK,
                    verificationCode = sessionCrypto?.verificationCode ?: "No Enc",
                    encrypted = useEnc,
                    fileNames = fileNames,
                    totalBytes = totalBytes
                )
                deferred.await()
            }

            if (!accepted) {
                val reject = JSONObject().apply {
                    put("type", AirLinkProtocol.MSG_TRANSFER_REJECT)
                    put("reason", "Declined by recipient.")
                }
                writeSessionFrame(output, AirLinkProtocol.FRAME_CONTROL_JSON, reject.toString().toByteArray(), sessionCrypto)
                return
            }

            val accept = JSONObject().apply { put("type", AirLinkProtocol.MSG_TRANSFER_ACCEPT) }
            writeSessionFrame(output, AirLinkProtocol.FRAME_CONTROL_JSON, accept.toString().toByteArray(), sessionCrypto)

            cancelledFlag.set(false)
            pausedFlag.set(false)
            _activeTransfer.value = ActiveTransferState(
                transferId = transferId,
                peerName = senderName,
                peerId = senderId,
                direction = TransferDirection.RECEIVED,
                transport = TransportType.LOCAL_NETWORK,
                encrypted = useEnc,
                status = TransferStatus.ACTIVE,
                files = incomingStates.toList(),
                bytesTransferred = 0L,
                totalBytes = totalBytes,
                speedBytesPerSec = 0.0,
                startedAtMillis = System.currentTimeMillis(),
                verificationCode = sessionCrypto?.verificationCode
            )

            val tempDir = File(context.cacheDir, "airlink_tmp").apply { mkdirs() }
            var globalReceived = 0L
            val speedTracker = SpeedTracker()
            var currentIndex = -1

            while (true) {
                val (type, data) = readSessionFrame(input, sessionCrypto)
                if (type != AirLinkProtocol.FRAME_CONTROL_JSON) continue
                val msg = JSONObject(String(data, Charsets.UTF_8))
                when (msg.optString("type")) {
                    AirLinkProtocol.MSG_FILE_START -> {
                        val fileId = msg.optString("id")
                        currentIndex = incomingStates.indexOfFirst { it.fileId == fileId }
                        if (currentIndex < 0) continue
                        val safeRel = FormatUtils.sanitizeRelativePath(msg.optString("relPath"))
                        val fileState = incomingStates[currentIndex].copy(
                            status = TransferStatus.ACTIVE,
                            relativePath = safeRel
                        )
                        incomingStates[currentIndex] = fileState
                        updateTransfer { it.copy(files = incomingStates.toList()) }

                        val part = File(tempDir, "${UUID.randomUUID()}.part")
                        partialFile = part
                        val digest = MessageDigest.getInstance("SHA-256")
                        var fileRecv = 0L
                        var completeSha: String? = null
                        val uiIntervalNs = 80_000_000L
                        var lastUiUpdateNs = 0L
                        FileOutputStream(part).use { fos ->
                            BufferedOutputStream(fos, AirLinkProtocol.CHUNK_SIZE_BYTES).use { bos ->
                                while (true) {
                                    val (innerType, innerPayload) = readSessionFrame(input, sessionCrypto)
                                    if (innerType == AirLinkProtocol.FRAME_DATA_CHUNK) {
                                        bos.write(innerPayload)
                                        digest.update(innerPayload)
                                        fileRecv += innerPayload.size
                                        globalReceived += innerPayload.size
                                        val speed = speedTracker.record(innerPayload.size)
                                        incomingStates[currentIndex] = incomingStates[currentIndex].copy(
                                            transferredBytes = fileRecv
                                        )
                                        val nowNs = System.nanoTime()
                                        if (nowNs - lastUiUpdateNs >= uiIntervalNs) {
                                            lastUiUpdateNs = nowNs
                                            updateTransfer {
                                                it.copy(
                                                    bytesTransferred = globalReceived,
                                                    speedBytesPerSec = speed,
                                                    files = incomingStates.toList()
                                                )
                                            }
                                        }
                                    } else if (innerType == AirLinkProtocol.FRAME_CONTROL_JSON) {
                                        val endMsg = JSONObject(String(innerPayload, Charsets.UTF_8))
                                        if (endMsg.optString("type") == AirLinkProtocol.MSG_FILE_COMPLETE) {
                                            completeSha = endMsg.optString("sha256").takeIf { it.isNotBlank() }
                                            break
                                        }
                                    }
                                }
                            }
                        }
                        val actualSha = digest.digest().joinToString("") { "%02x".format(it) }
                        val expectedSha = completeSha ?: fileState.sha256Expected
                        val verified = expectedSha.isNullOrBlank() ||
                            securityManager.constantTimeEquals(expectedSha, actualSha)

                        val savedUri = if (verified) {
                            persistReceivedFile(part, fileState.fileName, fileState.mimeType, fileState.relativePath)
                        } else null
                        part.delete()
                        partialFile = null

                        incomingStates[currentIndex] = incomingStates[currentIndex].copy(
                            transferredBytes = fileRecv,
                            sha256Expected = expectedSha,
                            sha256Actual = actualSha,
                            verified = verified,
                            localPathOrUri = savedUri?.toString(),
                            previewUri = savedUri?.toString(),
                            status = if (verified && savedUri != null) TransferStatus.COMPLETED else TransferStatus.FAILED
                        )
                        updateTransfer {
                            it.copy(
                                bytesTransferred = globalReceived,
                                speedBytesPerSec = speedTracker.currentSpeed(),
                                files = incomingStates.toList()
                            )
                        }

                        val ackFile = JSONObject().apply {
                            put("type", AirLinkProtocol.MSG_FILE_ACK)
                            put("id", fileId)
                            put("verified", verified && savedUri != null)
                            put("sha256", actualSha)
                        }
                        writeSessionFrame(output, AirLinkProtocol.FRAME_CONTROL_JSON, ackFile.toString().toByteArray(), sessionCrypto)
                    }
                    AirLinkProtocol.MSG_TRANSFER_DONE -> {
                        val allOk = incomingStates.all { it.status == TransferStatus.COMPLETED }
                        val finished = _activeTransfer.value?.copy(
                            status = if (allOk) TransferStatus.COMPLETED else TransferStatus.FAILED,
                            completedAtMillis = System.currentTimeMillis(),
                            files = incomingStates.toList(),
                            bytesTransferred = globalReceived
                        )
                        if (finished != null) {
                            _activeTransfer.value = finished
                            onTransferFinished(finished)
                        }
                        return
                    }
                    AirLinkProtocol.MSG_CANCEL -> {
                        throw InterruptedException("Sender cancelled transfer.")
                    }
                }
            }
        } catch (err: Exception) {
            logger.warn("Transfer", "Receive aborted: ${err.localizedMessage}")
            partialFile?.delete()
            val cur = _activeTransfer.value
            if (cur != null && cur.status != TransferStatus.COMPLETED) {
                val failed = cur.copy(
                    status = TransferStatus.FAILED,
                    completedAtMillis = System.currentTimeMillis(),
                    errorMessage = err.localizedMessage ?: "Receive interrupted."
                )
                _activeTransfer.value = failed
                onTransferFinished(failed)
            }
        } finally {
            partialFile?.delete()
            runCatching { socket.close() }
        }
    }

    private fun persistReceivedFile(
        tempPart: File,
        rawFileName: String,
        mimeType: String,
        rawRelPath: String? = null
    ): Uri? {
        val safeRel = FormatUtils.sanitizeRelativePath(rawRelPath)
        val safeName = safeRel?.substringAfterLast('/')?.let { FormatUtils.sanitizeFileName(it) }
            ?: FormatUtils.sanitizeFileName(rawFileName)
        val subFolder = safeRel?.substringBeforeLast('/', "")?.takeIf { it.isNotBlank() && it != safeRel }
        val relativeDir = if (subFolder != null) "${Environment.DIRECTORY_DOWNLOADS}/AirLink/$subFolder"
        else "${Environment.DIRECTORY_DOWNLOADS}/AirLink"
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, safeName)
                    put(MediaStore.Downloads.MIME_TYPE, mimeType)
                    put(MediaStore.Downloads.RELATIVE_PATH, relativeDir)
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    ?: return@runCatching null
                resolver.openOutputStream(uri)?.use { out ->
                    FileInputStream(tempPart).use { input ->
                        input.copyTo(out, AirLinkProtocol.CHUNK_SIZE_BYTES)
                    }
                }
                values.clear()
                values.put(MediaStore.Downloads.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                uri
            }.getOrElse { saveToAppExternalDir(tempPart, safeName, subFolder) }
        } else {
            saveToAppExternalDir(tempPart, safeName, subFolder)
        }
    }

    private fun saveToAppExternalDir(tempPart: File, safeName: String, subFolder: String? = null): Uri? {
        return runCatching {
            val baseDir = File(context.getExternalFilesDir(null) ?: context.filesDir, "AirLink")
            val dir = if (subFolder != null) File(baseDir, subFolder) else baseDir
            dir.mkdirs()
            var target = File(dir, safeName)
            var counter = 1
            val base = safeName.substringBeforeLast('.')
            val ext = safeName.substringAfterLast('.', "")
            while (target.exists()) {
                val next = if (ext.isNotEmpty() && base != safeName) "$base ($counter).$ext" else "$safeName ($counter)"
                target = File(dir, next)
                counter++
            }
            FileInputStream(tempPart).use { input ->
                FileOutputStream(target).use { out ->
                    input.copyTo(out, AirLinkProtocol.CHUNK_SIZE_BYTES)
                }
            }
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", target)
        }.getOrNull()
    }

    private fun updateTransfer(transform: (ActiveTransferState) -> ActiveTransferState) {
        val current = _activeTransfer.value ?: return
        _activeTransfer.value = transform(current)
    }

    private fun writePlainFrame(
        out: DataOutputStream,
        type: Byte,
        payload: ByteArray,
        flush: Boolean = true
    ) {
        require(payload.size <= AirLinkProtocol.MAX_FRAME_SIZE_BYTES) { "Frame too large" }
        out.writeByte(type.toInt())
        out.writeInt(payload.size)
        out.write(payload)
        if (flush) out.flush()
    }

    private fun readPlainFrame(input: DataInputStream): Pair<Byte, ByteArray> {
        val type = input.readByte()
        val len = input.readInt()
        if (len < 0 || len > AirLinkProtocol.MAX_FRAME_SIZE_BYTES) {
            throw SecurityException("Invalid frame length: $len")
        }
        val buf = ByteArray(len)
        input.readFully(buf)
        return type to buf
    }

    private fun writeSessionFrame(
        out: DataOutputStream,
        innerType: Byte,
        payload: ByteArray,
        crypto: SecurityManager.SessionCrypto?,
        flush: Boolean = true
    ) {
        if (crypto == null) {
            writePlainFrame(out, innerType, payload, flush)
        } else {
            val encrypted = crypto.encryptFrame(innerType, payload)
            writePlainFrame(out, AirLinkProtocol.FRAME_ENCRYPTED, encrypted, flush)
        }
    }

    private fun readSessionFrame(
        input: DataInputStream,
        crypto: SecurityManager.SessionCrypto?
    ): Pair<Byte, ByteArray> {
        val (type, data) = readPlainFrame(input)
        if (crypto == null) {
            return type to data
        }
        if (type != AirLinkProtocol.FRAME_ENCRYPTED) {
            throw SecurityException("Expected encrypted frame but received type=$type")
        }
        return crypto.decryptFrame(data)
    }

    private class SpeedTracker {
        private var windowStartNs = System.nanoTime()
        private var windowBytes = 0L
        private var smoothedBps = 0.0

        fun record(bytes: Int): Double {
            windowBytes += bytes
            val now = System.nanoTime()
            val elapsedSec = (now - windowStartNs) / 1_000_000_000.0
            if (elapsedSec >= 0.25) {
                val instant = windowBytes / elapsedSec
                smoothedBps = if (smoothedBps == 0.0) instant else smoothedBps * 0.6 + instant * 0.4
                windowBytes = 0L
                windowStartNs = now
            }
            return smoothedBps
        }

        fun currentSpeed(): Double = smoothedBps
    }
}
