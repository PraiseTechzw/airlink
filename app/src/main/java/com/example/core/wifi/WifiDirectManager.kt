package com.example.core.wifi

import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.NetworkInfo
import android.net.wifi.WpsInfo
import android.net.wifi.p2p.WifiP2pConfig
import android.net.wifi.p2p.WifiP2pDevice
import android.net.wifi.p2p.WifiP2pInfo
import android.net.wifi.p2p.WifiP2pManager
import android.os.Build
import android.os.Looper
import androidx.core.content.ContextCompat
import com.example.core.diagnostics.DiagnosticLogger
import com.example.core.permissions.PermissionManager
import com.example.domain.models.DevicePlatform
import com.example.domain.models.DiscoveredDevice
import com.example.domain.models.TransportType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class WifiDirectManager(
    private val context: Context,
    private val logger: DiagnosticLogger,
    private val onPeerFound: (DiscoveredDevice) -> Unit,
    private val onConnectionEstablished: (WifiP2pInfo) -> Unit
) {
    private val manager: WifiP2pManager? =
        context.getSystemService(Context.WIFI_P2P_SERVICE) as? WifiP2pManager
    private var channel: WifiP2pManager.Channel? = null
    private var receiverRegistered = false

    private val _isP2pEnabled = MutableStateFlow(false)
    val isP2pEnabled: StateFlow<Boolean> = _isP2pEnabled.asStateFlow()

    private val _isDiscovering = MutableStateFlow(false)
    val isDiscovering: StateFlow<Boolean> = _isDiscovering.asStateFlow()

    private val _connectionInfo = MutableStateFlow<WifiP2pInfo?>(null)
    val connectionInfo: StateFlow<WifiP2pInfo?> = _connectionInfo.asStateFlow()

    private val _lastError = MutableStateFlow<String?>(null)
    val lastError: StateFlow<String?> = _lastError.asStateFlow()

    private val receiver = object : BroadcastReceiver() {
        @SuppressLint("MissingPermission")
        override fun onReceive(ctx: Context, intent: Intent) {
            when (intent.action) {
                WifiP2pManager.WIFI_P2P_STATE_CHANGED_ACTION -> {
                    val state = intent.getIntExtra(WifiP2pManager.EXTRA_WIFI_STATE, -1)
                    _isP2pEnabled.value = state == WifiP2pManager.WIFI_P2P_STATE_ENABLED
                    logger.info("WiFiP2P", "State enabled=${_isP2pEnabled.value}")
                }
                WifiP2pManager.WIFI_P2P_PEERS_CHANGED_ACTION -> {
                    if (PermissionManager.hasWifiDirectPermission(ctx)) {
                        requestPeers()
                    }
                }
                WifiP2pManager.WIFI_P2P_CONNECTION_CHANGED_ACTION -> {
                    @Suppress("DEPRECATION")
                    val netInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        intent.getParcelableExtra(WifiP2pManager.EXTRA_NETWORK_INFO, NetworkInfo::class.java)
                    } else {
                        intent.getParcelableExtra(WifiP2pManager.EXTRA_NETWORK_INFO)
                    }
                    if (netInfo?.isConnected == true) {
                        requestConnectionInfo()
                    } else {
                        _connectionInfo.value = null
                    }
                }
            }
        }
    }

    fun initialize(): Boolean {
        if (manager == null) {
            _lastError.value = "Wi-Fi Direct hardware is unavailable."
            return false
        }
        if (channel == null) {
            channel = manager.initialize(context.applicationContext, Looper.getMainLooper()) {
                logger.warn("WiFiP2P", "Channel disconnected")
                _isDiscovering.value = false
            }
        }
        if (!receiverRegistered) {
            val filter = IntentFilter().apply {
                addAction(WifiP2pManager.WIFI_P2P_STATE_CHANGED_ACTION)
                addAction(WifiP2pManager.WIFI_P2P_PEERS_CHANGED_ACTION)
                addAction(WifiP2pManager.WIFI_P2P_CONNECTION_CHANGED_ACTION)
                addAction(WifiP2pManager.WIFI_P2P_THIS_DEVICE_CHANGED_ACTION)
            }
            ContextCompat.registerReceiver(
                context,
                receiver,
                filter,
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
            receiverRegistered = true
        }
        return true
    }

    @SuppressLint("MissingPermission")
    fun startDiscovery(): Boolean {
        if (!PermissionManager.hasWifiDirectPermission(context)) {
            _lastError.value = "Nearby Wi-Fi permission required for Wi-Fi Direct."
            return false
        }
        if (!initialize()) return false
        val ch = channel ?: return false
        manager?.discoverPeers(ch, object : WifiP2pManager.ActionListener {
            override fun onSuccess() {
                _isDiscovering.value = true
                _lastError.value = null
                logger.info("WiFiP2P", "Peer discovery initiated")
            }

            override fun onFailure(reason: Int) {
                _isDiscovering.value = false
                val msg = when (reason) {
                    WifiP2pManager.P2P_UNSUPPORTED -> "Wi-Fi Direct unsupported on this device."
                    WifiP2pManager.BUSY -> "Wi-Fi Direct radio is busy; retrying shortly."
                    else -> "Wi-Fi Direct discovery error ($reason)."
                }
                _lastError.value = msg
                logger.warn("WiFiP2P", msg)
            }
        })
        return true
    }

    @SuppressLint("MissingPermission")
    fun stopDiscovery() {
        val ch = channel ?: return
        runCatching {
            manager?.stopPeerDiscovery(ch, object : WifiP2pManager.ActionListener {
                override fun onSuccess() {
                    _isDiscovering.value = false
                }
                override fun onFailure(reason: Int) {
                    _isDiscovering.value = false
                }
            })
        }
        _isDiscovering.value = false
    }

    @SuppressLint("MissingPermission")
    fun requestPeers() {
        val ch = channel ?: return
        if (!PermissionManager.hasWifiDirectPermission(context)) return
        manager?.requestPeers(ch) { peerList ->
            peerList.deviceList.forEach { device: WifiP2pDevice ->
                onPeerFound(
                    DiscoveredDevice(
                        id = "p2p-${device.deviceAddress}",
                        name = device.deviceName.takeIf { it.isNotBlank() } ?: "Wi-Fi Direct Device",
                        platform = DevicePlatform.ANDROID,
                        availableTransports = setOf(TransportType.WIFI_DIRECT),
                        primaryTransport = TransportType.WIFI_DIRECT,
                        wifiP2pAddress = device.deviceAddress,
                        isConnected = device.status == WifiP2pDevice.CONNECTED,
                        lastSeenMillis = System.currentTimeMillis()
                    )
                )
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun connectToPeer(deviceAddress: String, onResult: (Boolean, String?) -> Unit) {
        if (!PermissionManager.hasWifiDirectPermission(context)) {
            onResult(false, "Nearby Wi-Fi permission required.")
            return
        }
        val ch = channel ?: run {
            onResult(false, "Wi-Fi Direct not initialized.")
            return
        }
        val config = WifiP2pConfig().apply {
            this.deviceAddress = deviceAddress
            wps.setup = WpsInfo.PBC
        }
        manager?.connect(ch, config, object : WifiP2pManager.ActionListener {
            override fun onSuccess() {
                logger.info("WiFiP2P", "Connection invitation sent to $deviceAddress")
                onResult(true, null)
            }

            override fun onFailure(reason: Int) {
                val msg = "Wi-Fi Direct connection failed (code $reason)."
                _lastError.value = msg
                logger.warn("WiFiP2P", msg)
                onResult(false, msg)
            }
        })
    }

    @SuppressLint("MissingPermission")
    fun requestConnectionInfo() {
        val ch = channel ?: return
        manager?.requestConnectionInfo(ch) { info ->
            if (info != null && info.groupFormed) {
                _connectionInfo.value = info
                logger.info("WiFiP2P", "Group formed. Owner=${info.isGroupOwner}, ip=${info.groupOwnerAddress?.hostAddress}")
                onConnectionEstablished(info)
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun disconnect() {
        val ch = channel ?: return
        runCatching {
            manager?.removeGroup(ch, object : WifiP2pManager.ActionListener {
                override fun onSuccess() {
                    _connectionInfo.value = null
                    logger.info("WiFiP2P", "Group removed")
                }
                override fun onFailure(reason: Int) {
                    _connectionInfo.value = null
                }
            })
        }
    }

    fun release() {
        stopDiscovery()
        if (receiverRegistered) {
            runCatching { context.unregisterReceiver(receiver) }
            receiverRegistered = false
        }
    }
}
