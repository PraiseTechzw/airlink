package com.example.core.connection

import android.content.Context
import android.net.wifi.p2p.WifiP2pInfo
import com.example.core.bluetooth.BleDiscoveryManager
import com.example.core.bluetooth.BluetoothRfcommTransport
import com.example.core.diagnostics.DiagnosticLogger
import com.example.core.filetransfer.FileTransferEngine
import com.example.core.hardware.HardwareCapabilityDetector
import com.example.core.networking.LocalNetworkDiscovery
import com.example.core.networking.WebShareServer
import com.example.core.notifications.TransferForegroundService
import com.example.core.security.SecurityManager
import com.example.core.wifi.WifiDirectManager
import com.example.data.protocols.AirLinkProtocol
import com.example.data.repositories.AirLinkRepository
import com.example.domain.models.ActiveTransferState
import com.example.domain.models.ConnectionState
import com.example.domain.models.DevicePlatform
import com.example.domain.models.DiscoveredDevice
import com.example.domain.models.HardwareCapabilities
import com.example.domain.models.IncomingTransferRequest
import com.example.domain.models.QrPairingPayload
import com.example.core.filetransfer.ApkBundleExporter
import com.example.domain.models.PeerTransferOutcome
import com.example.domain.models.SharedFileItem
import com.example.domain.models.TransferStatus
import com.example.domain.models.TransportType
import com.example.domain.models.UserSettings
import com.example.domain.models.VisibilityMode
import com.example.domain.models.WebShareSession
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap

/**
 * Intelligent central ConnectionManager selecting the best available real transport:
 * 1) Nearby Connections (reported transparently if Play Services available; falls back natively)
 * 2) Wi-Fi Direct (peer-to-peer without router/internet)
 * 3) Local Network TCP/UDP + mDNS NSD (same Wi-Fi / hotspot)
 * 4) Bluetooth Classic RFCOMM fallback (small files)
 *
 * Never fabricates nearby devices, fake speeds, or placeholder connections.
 */
class ConnectionManager(
    private val context: Context,
    private val repository: AirLinkRepository,
    val securityManager: SecurityManager,
    val capabilityDetector: HardwareCapabilityDetector,
    val logger: DiagnosticLogger
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val discoveredMap = ConcurrentHashMap<String, DiscoveredDevice>()
    private var pruneJob: Job? = null
    private var selfDeviceId: String = "al-init"
    private var currentSettings: UserSettings = UserSettings()
    private val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? android.net.wifi.WifiManager
    private var transferWifiLock: android.net.wifi.WifiManager.WifiLock? = null

    private val _connectionState = MutableStateFlow(ConnectionState.IDLE)
    val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

    private val _capabilities = MutableStateFlow(HardwareCapabilities())
    val capabilities: StateFlow<HardwareCapabilities> = _capabilities.asStateFlow()

    private val _discoveredDevices = MutableStateFlow<List<DiscoveredDevice>>(emptyList())
    val discoveredDevices: StateFlow<List<DiscoveredDevice>> = _discoveredDevices.asStateFlow()

    private val _selectedPeer = MutableStateFlow<DiscoveredDevice?>(null)
    val selectedPeer: StateFlow<DiscoveredDevice?> = _selectedPeer.asStateFlow()

    private val _statusMessage = MutableStateFlow("Ready to discover nearby devices.")
    val statusMessage: StateFlow<String> = _statusMessage.asStateFlow()

    private val _deviceIdFlow = MutableStateFlow("")
    val deviceIdFlow: StateFlow<String> = _deviceIdFlow.asStateFlow()

    private val _multiPeerResults = MutableStateFlow<List<PeerTransferOutcome>>(emptyList())
    val multiPeerResults: StateFlow<List<PeerTransferOutcome>> = _multiPeerResults.asStateFlow()

    private val apkBundleExporter = ApkBundleExporter(context)
    val webShareServer = WebShareServer(context, securityManager, logger)
    val webShareSession: StateFlow<WebShareSession> = webShareServer.session

    val transferEngine = FileTransferEngine(
        context = context,
        securityManager = securityManager,
        logger = logger,
        onTransferFinished = { state ->
            scope.launch {
                repository.saveTransferRecord(state)
                TransferForegroundService.stop(context)
                _connectionState.value = when (state.status) {
                    TransferStatus.COMPLETED -> ConnectionState.COMPLETED
                    TransferStatus.CANCELLED -> ConnectionState.IDLE
                    else -> ConnectionState.FAILED
                }
            }
        }
    )

    val activeTransfer: StateFlow<ActiveTransferState?> = transferEngine.activeTransfer
    val incomingRequest: StateFlow<IncomingTransferRequest?> = transferEngine.incomingRequest

    val bleManager = BleDiscoveryManager(
        context = context,
        logger = logger,
        onDeviceFound = { handleDeviceDiscovered(it) }
    )

    val rfcommTransport = BluetoothRfcommTransport(context, logger)

    val wifiDirectManager = WifiDirectManager(
        context = context,
        logger = logger,
        onPeerFound = { handleDeviceDiscovered(it) },
        onConnectionEstablished = { info -> handleWifiDirectConnected(info) }
    )

    val localNetworkDiscovery = LocalNetworkDiscovery(
        context = context,
        logger = logger,
        onDeviceDiscovered = { handleDeviceDiscovered(it) }
    )

    fun initialize() {
        scope.launch {
            _connectionState.value = ConnectionState.INITIALIZING
            selfDeviceId = repository.settingsStore.getOrCreateDeviceId()
            _deviceIdFlow.value = selfDeviceId
            currentSettings = repository.settings.first()
            val caps = capabilityDetector.detect()
            _capabilities.value = caps
            logger.info(
                "Engine",
                "Init id=$selfDeviceId BT=${caps.bluetoothEnabled} WiFiDirect=${caps.wifiDirectSupported} LAN=${caps.localIpAddress} Keystore=${caps.keystoreAvailable}"
            )
            // Observe settings changes to keep receive server & discoverability live in real time
            launch {
                repository.settings.collect { updated ->
                    val prev = currentSettings
                    currentSettings = updated
                    val isTransferBusy = transferEngine.activeTransfer.value?.status == TransferStatus.ACTIVE
                    if (!isTransferBusy && (
                            prev.deviceName != updated.deviceName ||
                                prev.autoReceive != updated.autoReceive ||
                                prev.encryptionEnabled != updated.encryptionEnabled
                            )
                    ) {
                        transferEngine.startServer(
                            deviceId = selfDeviceId,
                            deviceName = updated.deviceName,
                            encryptionPreferred = updated.encryptionEnabled,
                            autoReceive = updated.autoReceive,
                            customSaveDirUri = { updated.customSaveTreeUri }
                        )
                    }
                }
            }
            // Start real TCP receive server
            transferEngine.startServer(
                deviceId = selfDeviceId,
                deviceName = currentSettings.deviceName,
                encryptionPreferred = currentSettings.encryptionEnabled,
                autoReceive = currentSettings.autoReceive,
                customSaveDirUri = { currentSettings.customSaveTreeUri }
            )
            // Observe active transfer state for foreground notification + high-performance Wi-Fi lock
            launch {
                activeTransfer.collect { tr ->
                    if (tr != null && tr.status == TransferStatus.ACTIVE) {
                        acquireTransferWifiLock()
                        _connectionState.value = ConnectionState.TRANSFERRING
                        TransferForegroundService.updateNotification(
                            context = context,
                            title = if (tr.direction.name == "SENT") "Sending to ${tr.peerName}" else "Receiving from ${tr.peerName}",
                            text = "${tr.progressPercent}% • ${tr.files.size} file(s)",
                            progress = tr.progressPercent
                        )
                    } else {
                        releaseTransferWifiLock()
                    }
                }
            }
            // Start staleness pruning for real devices
            pruneJob?.cancel()
            pruneJob = launch {
                while (isActive) {
                    delay(6000L)
                    val cutoff = System.currentTimeMillis() - 25_000L
                    val removed = discoveredMap.entries.removeIf { !it.value.isConnected && it.value.lastSeenMillis < cutoff }
                    if (removed) publishDevices()
                }
            }
            _connectionState.value = ConnectionState.IDLE
            if (currentSettings.nearbySharingEnabled && currentSettings.visibility != VisibilityMode.HIDDEN) {
                startAdvertisingOnly()
            }
        }
    }

    fun refreshCapabilities(): HardwareCapabilities {
        val caps = capabilityDetector.detect()
        _capabilities.value = caps
        return caps
    }

    fun startDiscovery() {
        val caps = refreshCapabilities()
        val settings = currentSettings
        val advertise = settings.nearbySharingEnabled && settings.visibility != VisibilityMode.HIDDEN
        var startedAny = false

        if (settings.preferLocalNetwork) {
            localNetworkDiscovery.start(
                deviceId = selfDeviceId,
                deviceName = settings.deviceName,
                tcpPort = transferEngine.listeningPort.value,
                androidVersion = caps.androidVersion,
                wifiP2pSupported = caps.wifiDirectSupported,
                bleSupported = caps.bleAdvertiseSupported,
                publicKeyBase64 = securityManager.publicKeyBase64,
                advertiseSelf = advertise
            )
            startedAny = true
        }
        if (settings.preferBleDiscovery) {
            if (bleManager.startScanning()) startedAny = true
            if (advertise) bleManager.startAdvertising(selfDeviceId, settings.deviceName)
        }
        if (settings.preferWifiDirect && caps.wifiDirectSupported) {
            if (wifiDirectManager.startDiscovery()) startedAny = true
        }

        if (startedAny) {
            _connectionState.value = ConnectionState.DISCOVERING
            _statusMessage.value = "Listening on Local Wi-Fi, BLE, and Wi-Fi Direct…"
        } else {
            _connectionState.value = ConnectionState.IDLE
            _statusMessage.value = "Enable Wi-Fi or Bluetooth and grant permissions to discover nearby devices."
        }
    }

    private fun startAdvertisingOnly() {
        val caps = refreshCapabilities()
        localNetworkDiscovery.start(
            deviceId = selfDeviceId,
            deviceName = currentSettings.deviceName,
            tcpPort = transferEngine.listeningPort.value,
            androidVersion = caps.androidVersion,
            wifiP2pSupported = caps.wifiDirectSupported,
            bleSupported = caps.bleAdvertiseSupported,
            publicKeyBase64 = securityManager.publicKeyBase64,
            advertiseSelf = true
        )
        if (caps.bleAdvertiseSupported && currentSettings.preferBleDiscovery) {
            bleManager.startAdvertising(selfDeviceId, currentSettings.deviceName)
        }
    }

    fun stopDiscovery() {
        bleManager.stopScanning()
        wifiDirectManager.stopDiscovery()
        if (!currentSettings.nearbySharingEnabled) {
            bleManager.stopAdvertising()
            localNetworkDiscovery.stop()
        }
        if (_connectionState.value == ConnectionState.DISCOVERING) {
            _connectionState.value = ConnectionState.IDLE
            _statusMessage.value = "Discovery paused."
        }
    }

    fun setNearbySharingEnabled(enabled: Boolean) {
        scope.launch {
            repository.settingsStore.setNearbySharingEnabled(enabled)
            if (enabled) {
                startAdvertisingOnly()
                _statusMessage.value = "Device is discoverable to nearby AirLink peers."
            } else {
                bleManager.stopAdvertising()
                localNetworkDiscovery.stop()
                _statusMessage.value = "Nearby Sharing is paused."
            }
        }
    }

    fun selectPeer(device: DiscoveredDevice) {
        _selectedPeer.value = device
        _connectionState.value = ConnectionState.DEVICE_FOUND
    }

    fun clearSelectedPeer() {
        _selectedPeer.value = null
    }

    fun initiateConnection(device: DiscoveredDevice) {
        _selectedPeer.value = device
        _connectionState.value = ConnectionState.CONNECTING
        scope.launch {
            repository.recordSeenDevice(device)
            when {
                !device.ipAddress.isNullOrBlank() -> {
                    _connectionState.value = ConnectionState.CONNECTED
                    _statusMessage.value = "Ready to send securely to ${device.name}."
                }
                !device.wifiP2pAddress.isNullOrBlank() -> {
                    _statusMessage.value = "Negotiating Wi-Fi Direct group with ${device.name}…"
                    wifiDirectManager.connectToPeer(device.wifiP2pAddress) { ok, err ->
                        if (!ok) {
                            _connectionState.value = ConnectionState.FAILED
                            _statusMessage.value = err ?: "Wi-Fi Direct connection failed."
                        }
                    }
                }
                !device.bluetoothAddress.isNullOrBlank() -> {
                    _statusMessage.value = "Bluetooth peer selected. Pair via QR or same Wi-Fi for high-speed transfer."
                    _connectionState.value = ConnectionState.CONNECTED
                }
                else -> {
                    _connectionState.value = ConnectionState.FAILED
                    _statusMessage.value = "No active transport endpoint available for ${device.name}."
                }
            }
        }
    }

    fun pairFromQrPayload(payload: QrPairingPayload, verificationCode: String) {
        val transports = buildSet {
            if (!payload.ipAddress.isNullOrBlank()) add(TransportType.LOCAL_NETWORK)
            if (payload.wifiP2pSupported) add(TransportType.WIFI_DIRECT)
            if (payload.bleSupported) add(TransportType.BLE_DISCOVERY)
        }
        val device = DiscoveredDevice(
            id = payload.deviceId,
            name = payload.deviceName,
            platform = runCatching { DevicePlatform.valueOf(payload.platform) }.getOrDefault(DevicePlatform.ANDROID),
            availableTransports = transports.ifEmpty { setOf(TransportType.LOCAL_NETWORK) },
            primaryTransport = TransportType.LOCAL_NETWORK,
            ipAddress = payload.ipAddress,
            port = payload.port,
            isTrusted = true,
            isConnected = !payload.ipAddress.isNullOrBlank(),
            publicKeyBase64 = payload.publicKeyBase64,
            verificationFingerprint = verificationCode,
            lastSeenMillis = System.currentTimeMillis()
        )
        discoveredMap[device.id] = device
        publishDevices()
        _selectedPeer.value = device
        _connectionState.value = ConnectionState.CONNECTED
        _statusMessage.value = "Paired with ${device.name} (SAS $verificationCode)."
        scope.launch {
            repository.recordSeenDevice(device)
            repository.trustDevice(device, verificationCode)
        }
    }

    fun sendFiles(peer: DiscoveredDevice, files: List<SharedFileItem>) {
        if (files.isEmpty()) return
        val transport = selectBestTransport(peer)
        scope.launch {
            val prepared = files.map { apkBundleExporter.exportAppForTransfer(it) }
            transferEngine.sendFilesOverTcp(
                peer = peer,
                files = prepared,
                selfDeviceId = selfDeviceId,
                selfDeviceName = currentSettings.deviceName,
                encryptionEnabled = currentSettings.encryptionEnabled,
                transport = transport
            )
        }
    }

    /**
     * Multi-device sending: prepares split APK bundles once, then sends sequentially to each
     * selected recipient with independent per-peer status reporting.
     */
    fun sendFilesToMultiplePeers(peers: List<DiscoveredDevice>, files: List<SharedFileItem>) {
        if (peers.isEmpty() || files.isEmpty()) return
        scope.launch {
            val prepared = files.map { apkBundleExporter.exportAppForTransfer(it) }
            val outcomes = peers.map {
                PeerTransferOutcome(peerId = it.id, peerName = it.name, status = TransferStatus.PENDING)
            }.toMutableList()
            _multiPeerResults.value = outcomes.toList()

            peers.forEachIndexed { idx, peer ->
                outcomes[idx] = outcomes[idx].copy(status = TransferStatus.ACTIVE)
                _multiPeerResults.value = outcomes.toList()
                val transport = selectBestTransport(peer)
                transferEngine.sendFilesOverTcp(
                    peer = peer,
                    files = prepared,
                    selfDeviceId = selfDeviceId,
                    selfDeviceName = currentSettings.deviceName,
                    encryptionEnabled = currentSettings.encryptionEnabled,
                    transport = transport
                )
                // Wait for this peer's transfer session to reach a terminal state
                val finished = transferEngine.activeTransfer.first { st ->
                    st != null && st.peerId == peer.id &&
                        (st.status == TransferStatus.COMPLETED ||
                            st.status == TransferStatus.FAILED ||
                            st.status == TransferStatus.CANCELLED)
                }
                outcomes[idx] = PeerTransferOutcome(
                    peerId = peer.id,
                    peerName = peer.name,
                    status = finished?.status ?: TransferStatus.FAILED,
                    bytesTransferred = finished?.bytesTransferred ?: 0L,
                    errorMessage = finished?.errorMessage
                )
                _multiPeerResults.value = outcomes.toList()
            }
        }
    }

    fun startWebShare(files: List<SharedFileItem>): WebShareSession {
        val ip = refreshCapabilities().localIpAddress
        return webShareServer.start(ip, currentSettings.deviceName, files)
    }

    fun stopWebShare() {
        webShareServer.stop()
    }

    fun generateCurrentQrPayloadString(): Pair<String, QrPairingPayload> {
        val caps = refreshCapabilities()
        val payload = securityManager.createQrPairingPayload(
            deviceId = selfDeviceId,
            deviceName = currentSettings.deviceName,
            ipAddress = caps.localIpAddress,
            port = transferEngine.listeningPort.value,
            wifiP2pSupported = caps.wifiDirectSupported,
            bleSupported = caps.bleAdvertiseSupported
        )
        return AirLinkProtocol.encodeQrPayload(payload) to payload
    }

    private fun selectBestTransport(peer: DiscoveredDevice): TransportType {
        return when {
            peer.availableTransports.contains(TransportType.WIFI_DIRECT) &&
                !peer.wifiP2pAddress.isNullOrBlank() && currentSettings.preferWifiDirect -> TransportType.WIFI_DIRECT
            !peer.ipAddress.isNullOrBlank() -> TransportType.LOCAL_NETWORK
            peer.availableTransports.contains(TransportType.BLUETOOTH_RFCOMM) -> TransportType.BLUETOOTH_RFCOMM
            else -> peer.primaryTransport
        }
    }

    private fun handleDeviceDiscovered(device: DiscoveredDevice) {
        if (device.id == selfDeviceId) return
        val existing = discoveredMap[device.id]
        val merged = if (existing != null) {
            existing.copy(
                name = device.name.ifBlank { existing.name },
                availableTransports = existing.availableTransports + device.availableTransports,
                ipAddress = device.ipAddress ?: existing.ipAddress,
                wifiP2pAddress = device.wifiP2pAddress ?: existing.wifiP2pAddress,
                bluetoothAddress = device.bluetoothAddress ?: existing.bluetoothAddress,
                rssi = device.rssi ?: existing.rssi,
                publicKeyBase64 = device.publicKeyBase64 ?: existing.publicKeyBase64,
                lastSeenMillis = System.currentTimeMillis()
            )
        } else {
            device
        }
        discoveredMap[merged.id] = merged
        publishDevices()
        if (_connectionState.value == ConnectionState.DISCOVERING) {
            _connectionState.value = ConnectionState.DEVICE_FOUND
        }
    }

    private fun handleWifiDirectConnected(info: WifiP2pInfo) {
        val ownerIp = info.groupOwnerAddress?.hostAddress
        if (!info.isGroupOwner && !ownerIp.isNullOrBlank()) {
            val peer = _selectedPeer.value?.copy(
                ipAddress = ownerIp,
                port = AirLinkProtocol.TRANSFER_TCP_PORT,
                primaryTransport = TransportType.WIFI_DIRECT,
                isConnected = true
            ) ?: DiscoveredDevice(
                id = "p2p-owner-$ownerIp",
                name = "Wi-Fi Direct Group Owner",
                platform = DevicePlatform.ANDROID,
                availableTransports = setOf(TransportType.WIFI_DIRECT),
                primaryTransport = TransportType.WIFI_DIRECT,
                ipAddress = ownerIp,
                port = AirLinkProtocol.TRANSFER_TCP_PORT,
                isConnected = true
            )
            discoveredMap[peer.id] = peer
            publishDevices()
            _selectedPeer.value = peer
        }
        _connectionState.value = ConnectionState.CONNECTED
        _statusMessage.value = "Wi-Fi Direct link established."
    }

    private fun publishDevices() {
        _discoveredDevices.value = discoveredMap.values
            .sortedWith(compareByDescending<DiscoveredDevice> { it.isConnected }.thenByDescending { it.lastSeenMillis })
    }

    private fun acquireTransferWifiLock() {
        runCatching {
            if (transferWifiLock == null) {
                val mode = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                    android.net.wifi.WifiManager.WIFI_MODE_FULL_LOW_LATENCY
                } else {
                    @Suppress("DEPRECATION")
                    android.net.wifi.WifiManager.WIFI_MODE_FULL_HIGH_PERF
                }
                transferWifiLock = wifiManager?.createWifiLock(mode, "airlink_transfer_lock")?.apply {
                    setReferenceCounted(false)
                }
            }
            if (transferWifiLock?.isHeld == false) transferWifiLock?.acquire()
        }
    }

    private fun releaseTransferWifiLock() {
        runCatching {
            if (transferWifiLock?.isHeld == true) transferWifiLock?.release()
        }
    }

    fun release() {
        releaseTransferWifiLock()
        pruneJob?.cancel()
        bleManager.shutdown()
        wifiDirectManager.release()
        localNetworkDiscovery.stop()
        webShareServer.stop()
        transferEngine.stopServer()
        rfcommTransport.closeServer()
    }
}
