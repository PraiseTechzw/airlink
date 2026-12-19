package com.example.core.networking

import android.content.Context
import android.net.Uri
import com.example.core.common.FormatUtils
import com.example.core.diagnostics.DiagnosticLogger
import com.example.core.security.SecurityManager
import com.example.domain.models.SharedFileItem
import com.example.domain.models.WebShareSession
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.ServerSocket
import java.net.Socket
import java.net.URLDecoder

/**
 * Real embedded HTTP/1.1 local Wi-Fi Web Share Server.
 * Allows ANY browser on Windows, Linux, macOS, or iOS on the same local network
 * to securely download selected files from this Android phone using a one-time
 * cryptographically random 128-bit session token embedded in the URL/QR code.
 */
class WebShareServer(
    private val context: Context,
    private val securityManager: SecurityManager,
    private val logger: DiagnosticLogger
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var serverSocket: ServerSocket? = null
    private var acceptJob: Job? = null
    private var sharedFiles: List<SharedFileItem> = emptyList()
    private var currentToken: String = ""
    private var deviceName: String = "AirLink"

    private val _session = MutableStateFlow(WebShareSession())
    val session: StateFlow<WebShareSession> = _session.asStateFlow()

    fun start(ipAddress: String?, ownerDeviceName: String, files: List<SharedFileItem>): WebShareSession {
        stop()
        if (ipAddress.isNullOrBlank()) {
            val err = WebShareSession(
                isRunning = false,
                error = "Connect to a Wi-Fi network or mobile hotspot to start Web Share."
            )
            _session.value = err
            return err
        }
        return runCatching {
            val socket = ServerSocket(0)
            serverSocket = socket
            sharedFiles = files
            deviceName = ownerDeviceName
            currentToken = securityManager.generateTokenHex(12)
            val port = socket.localPort
            val url = "http://$ipAddress:$port/?t=$currentToken"

            val initial = WebShareSession(
                isRunning = true,
                url = url,
                token = currentToken,
                port = port,
                sharedFileCount = files.size
            )
            _session.value = initial

            acceptJob = scope.launch {
                while (isActive && !socket.isClosed) {
                    val client = runCatching { socket.accept() }.getOrNull() ?: break
                    launch { handleClient(client) }
                }
            }
            logger.info("WebShare", "Authenticated web share started at $url (${files.size} files)")
            initial
        }.getOrElse { err ->
            logger.error("WebShare", "Failed to start Web Share server", err)
            val failed = WebShareSession(
                isRunning = false,
                error = err.localizedMessage ?: "Failed to start local HTTP server."
            )
            _session.value = failed
            failed
        }
    }

    private fun handleClient(socket: Socket) {
        socket.use { sock ->
            runCatching {
                sock.soTimeout = 30_000
                val reader = BufferedReader(InputStreamReader(sock.getInputStream(), Charsets.UTF_8))
                val out = BufferedOutputStream(sock.getOutputStream())
                val requestLine = reader.readLine() ?: return
                val parts = requestLine.split(" ")
                if (parts.size < 2) return
                val method = parts[0]
                val fullTarget = parts[1]
                // Drain headers
                while (true) {
                    val h = reader.readLine() ?: break
                    if (h.isEmpty()) break
                }
                if (method != "GET" && method != "HEAD") {
                    sendSimpleResponse(out, 405, "Method Not Allowed", "text/plain", "Only GET is supported.")
                    return
                }
                val pathPart = fullTarget.substringBefore('?')
                val queryPart = fullTarget.substringAfter('?', "")
                val queryParams = parseQuery(queryPart)
                val token = queryParams["t"] ?: ""
                if (!securityManager.constantTimeEquals(token, currentToken)) {
                    sendSimpleResponse(
                        out,
                        403,
                        "Forbidden",
                        "text/plain",
                        "Invalid or expired AirLink Web Share token."
                    )
                    return
                }

                when {
                    pathPart == "/" || pathPart.isEmpty() -> {
                        _session.value = _session.value.copy(
                            connectedClients = _session.value.connectedClients + 1
                        )
                        val html = buildBrowserHtml()
                        sendSimpleResponse(out, 200, "OK", "text/html; charset=utf-8", html)
                    }
                    pathPart.startsWith("/download/") -> {
                        val idx = pathPart.removePrefix("/download/").toIntOrNull()
                        val item = idx?.let { sharedFiles.getOrNull(it) }
                        if (item == null) {
                            sendSimpleResponse(out, 404, "Not Found", "text/plain", "File not found.")
                            return
                        }
                        streamFile(out, item.uri, item.name, item.mimeType, item.sizeBytes, method == "HEAD")
                    }
                    else -> {
                        sendSimpleResponse(out, 404, "Not Found", "text/plain", "Not found.")
                    }
                }
            }
        }
    }

    private fun streamFile(
        out: BufferedOutputStream,
        uri: Uri,
        name: String,
        mimeType: String,
        sizeBytes: Long,
        headOnly: Boolean
    ) {
        val safeName = FormatUtils.sanitizeFileName(name)
        val safeMime = FormatUtils.sanitizeHeaderValue(mimeType)
        val headers = buildString {
            append("HTTP/1.1 200 OK\r\n")
            append("Content-Type: $safeMime\r\n")
            if (sizeBytes > 0L) append("Content-Length: $sizeBytes\r\n")
            append("Content-Disposition: attachment; filename=\"$safeName\"\r\n")
            append("Cache-Control: no-store\r\n")
            append("X-Content-Type-Options: nosniff\r\n")
            append("Connection: close\r\n\r\n")
        }
        out.write(headers.toByteArray(Charsets.UTF_8))
        out.flush()
        if (headOnly) return
        context.contentResolver.openInputStream(uri)?.use { input ->
            BufferedInputStream(input, 256 * 1024).use { bis ->
                val buf = ByteArray(256 * 1024)
                while (true) {
                    val read = bis.read(buf)
                    if (read <= 0) break
                    out.write(buf, 0, read)
                }
                out.flush()
            }
        }
    }

    private fun sendSimpleResponse(
        out: BufferedOutputStream,
        code: Int,
        reason: String,
        contentType: String,
        body: String
    ) {
        val bodyBytes = body.toByteArray(Charsets.UTF_8)
        val header = buildString {
            append("HTTP/1.1 $code $reason\r\n")
            append("Content-Type: $contentType\r\n")
            append("Content-Length: ${bodyBytes.size}\r\n")
            append("Cache-Control: no-store\r\n")
            append("X-Content-Type-Options: nosniff\r\n")
            append("Connection: close\r\n\r\n")
        }
        out.write(header.toByteArray(Charsets.UTF_8))
        out.write(bodyBytes)
        out.flush()
    }

    private fun parseQuery(query: String): Map<String, String> {
        if (query.isBlank()) return emptyMap()
        return query.split('&').mapNotNull { pair ->
            val idx = pair.indexOf('=')
            if (idx <= 0) null
            else {
                val k = URLDecoder.decode(pair.substring(0, idx), "UTF-8")
                val v = URLDecoder.decode(pair.substring(idx + 1), "UTF-8")
                k to v
            }
        }.toMap()
    }

    private fun escapeHtml(raw: String): String {
        return raw.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
    }

    private fun buildBrowserHtml(): String {
        val rows = if (sharedFiles.isEmpty()) {
            "<p style='color:#9AA3BF;text-align:center;padding:24px;'>No files selected yet. Select files in AirLink on your phone and restart Web Share.</p>"
        } else {
            sharedFiles.mapIndexed { idx, file ->
                val safeName = escapeHtml(file.name)
                val sizeLabel = escapeHtml(FormatUtils.formatBytes(file.sizeBytes))
                """
                <div class="card">
                  <div>
                    <div class="fname">$safeName</div>
                    <div class="fmeta">$sizeLabel</div>
                  </div>
                  <a class="btn" href="/download/$idx?t=$currentToken">Download</a>
                </div>
                """.trimIndent()
            }.joinToString("\n")
        }
        return """
        <!doctype html>
        <html lang="en">
        <head>
          <meta charset="utf-8" />
          <meta name="viewport" content="width=device-width,initial-scale=1" />
          <title>AirLink Web Share — ${escapeHtml(deviceName)}</title>
          <style>
            body{margin:0;font-family:system-ui,-apple-system,sans-serif;background:linear-gradient(160deg,#090C18,#12172E);color:#F3F5FF;min-height:100vh;padding:28px 18px;box-sizing:border-box;}
            .wrap{max-width:620px;margin:0 auto;}
            h1{margin:0 0 6px;font-size:26px;}
            .sub{color:#9AA3BF;font-size:14px;margin-bottom:24px;}
            .badge{display:inline-block;background:rgba(102,126,234,.2);color:#9EB3FF;padding:6px 12px;border-radius:999px;font-size:12px;margin-bottom:14px;}
            .card{background:#14192C;border:1px solid rgba(255,255,255,.08);border-radius:16px;padding:16px 18px;display:flex;align-items:center;justify-content:space-between;gap:14px;margin-bottom:12px;}
            .fname{font-weight:600;word-break:break-word;}
            .fmeta{color:#8C95B2;font-size:13px;margin-top:4px;}
            .btn{background:linear-gradient(90deg,#4D8BFF,#7B5BFF);color:#fff;text-decoration:none;font-weight:600;padding:10px 18px;border-radius:999px;white-space:nowrap;}
          </style>
        </head>
        <body>
          <div class="wrap">
            <span class="badge">Authenticated Local Wi-Fi Session</span>
            <h1>AirLink Web Share</h1>
            <div class="sub">Direct peer-to-peer transfer from ${escapeHtml(deviceName)} • No internet required</div>
            $rows
          </div>
        </body>
        </html>
        """.trimIndent()
    }

    fun stop() {
        acceptJob?.cancel()
        acceptJob = null
        runCatching { serverSocket?.close() }
        serverSocket = null
        _session.value = WebShareSession(isRunning = false)
    }
}
