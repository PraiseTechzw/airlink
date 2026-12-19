package com.example.core.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothServerSocket
import android.bluetooth.BluetoothSocket
import android.content.Context
import com.example.core.diagnostics.DiagnosticLogger
import com.example.core.permissions.PermissionManager
import com.example.data.protocols.AirLinkProtocol
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.InputStream
import java.io.OutputStream
import java.util.UUID

/**
 * Bluetooth Classic RFCOMM fallback transport for small transfers when Wi-Fi Direct / LAN is unavailable.
 */
class BluetoothRfcommTransport(
    private val context: Context,
    private val logger: DiagnosticLogger
) {
    private val rfcommUuid: UUID = UUID.fromString(AirLinkProtocol.RFCOMM_UUID_STRING)
    private var serverSocket: BluetoothServerSocket? = null

    data class StreamPair(
        val input: InputStream,
        val output: OutputStream,
        val peerName: String,
        val close: () -> Unit
    )

    @SuppressLint("MissingPermission")
    suspend fun connectClient(bluetoothAddress: String): StreamPair? = withContext(Dispatchers.IO) {
        if (!PermissionManager.hasBluetoothPermissions(context)) {
            logger.warn("RFCOMM", "Missing Bluetooth connect permission")
            return@withContext null
        }
        val btManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        val adapter = btManager?.adapter ?: return@withContext null
        if (!adapter.isEnabled) return@withContext null
        runCatching {
            val device = adapter.getRemoteDevice(bluetoothAddress)
            val socket: BluetoothSocket = device.createRfcommSocketToServiceRecord(rfcommUuid)
            if (PermissionManager.hasBluetoothPermissions(context)) {
                adapter.cancelDiscovery()
            }
            socket.connect()
            val name = runCatching { device.name }.getOrNull() ?: bluetoothAddress
            StreamPair(socket.inputStream, socket.outputStream, name) {
                runCatching { socket.close() }
            }
        }.getOrElse { err ->
            logger.error("RFCOMM", "Client connect failed", err)
            null
        }
    }

    @SuppressLint("MissingPermission")
    fun listenServer(): BluetoothServerSocket? {
        if (!PermissionManager.hasBluetoothPermissions(context)) return null
        val btManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        val adapter = btManager?.adapter ?: return null
        if (!adapter.isEnabled) return null
        return runCatching {
            serverSocket?.close()
            adapter.listenUsingRfcommWithServiceRecord("AirLink", rfcommUuid).also {
                serverSocket = it
            }
        }.getOrElse { err ->
            logger.error("RFCOMM", "Unable to start RFCOMM server", err)
            null
        }
    }

    fun closeServer() {
        runCatching { serverSocket?.close() }
        serverSocket = null
    }
}
