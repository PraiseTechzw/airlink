package com.example.core.networking

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.wifi.WifiManager
import com.example.core.diagnostics.DiagnosticLogger
import com.example.data.protocols.AirLinkProtocol
import com.example.domain.models.DevicePlatform
import com.example.domain.models.DiscoveredDevice
import com.example.domain.models.TransportType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress

/**
 * Dual-mode local network discovery requiring zero internet:
 * 1) UDP JSON broadcast beacon on LAN port 47589
 * 2) Android NSD (mDNS / DNS-SD) advertising & discovery for `_airlink._tcp.`
 */
class LocalNetworkDiscovery(
    private val context: Context,
    private val logger: DiagnosticLogger,
    private val onDeviceDiscovered: (DiscoveredDevice) -> Unit
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val nsdManager = context.getSystemService(Context.NSD_SERVICE) as? NsdManager
    private val wifiManager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager

    private var listenJob: Job? = null
    private var broadcastJob: Job? = null
    private var multicastLock: WifiManager.MulticastLock? = null
    private var registrationListener: NsdManager.RegistrationListener? = null
    private var discoveryListener: NsdManager.DiscoveryListener? = null
    private var activeSelfId: String = ""

    fun start(
        deviceId: String,
        deviceName: String,
        tcpPort: Int,
        androidVersion: String,
        wifiP2pSupported: Boolean,
        bleSupported: Boolean,
        publicKeyBase64: String,
        advertiseSelf: Boolean
    ) {
        activeSelfId = deviceId
        stop()

        runCatching {
            multicastLock = wifiManager?.createMulticastLock("airlink_lan_discovery")?.apply {
                setReferenceCounted(false)
                acquire()
            }
        }

        // Start UDP receiver loop
        listenJob = scope.launch {
            var socket: DatagramSocket? = null
            try {
                socket = DatagramSocket(null).apply {
                    reuseAddress = true
                    broadcast = true
                    bind(InetSocketAddress(AirLinkProtocol.DISCOVERY_UDP_PORT))
                    soTimeout = 2000
                }
                val buffer = ByteArray(4096)
                while (isActive) {
                    val packet = DatagramPacket(buffer, buffer.size)
                    try {
                        socket.receive(packet)
                        val data = packet.data.copyOf(packet.length)
                        val senderIp = packet.address.hostAddress ?: continue
                        val beacon = AirLinkProtocol.decodeDiscoveryBeacon(data, senderIp) ?: continue
                        if (beacon.deviceId == activeSelfId) continue
                        val transports = buildSet {
                            add(TransportType.LOCAL_NETWORK)
                            if (beacon.wifiP2pSupported) add(TransportType.WIFI_DIRECT)
                            if (beacon.bleSupported) add(TransportType.BLE_DISCOVERY)
                        }
                        onDeviceDiscovered(
                            DiscoveredDevice(
                                id = beacon.deviceId,
                                name = beacon.deviceName,
                                platform = beacon.platform,
                                androidVersion = beacon.androidVersion,
                                availableTransports = transports,
                                primaryTransport = TransportType.LOCAL_NETWORK,
                                ipAddress = beacon.ipAddress,
                                port = beacon.port,
                                publicKeyBase64 = beacon.publicKeyBase64,
                                lastSeenMillis = System.currentTimeMillis()
                            )
                        )
                    } catch (_: java.net.SocketTimeoutException) {
                        // Loop check for cancellation
                    }
                }
            } catch (err: Exception) {
                logger.warn("LAN", "UDP listener stopped: ${err.localizedMessage}")
            } finally {
                runCatching { socket?.close() }
            }
        }

        if (advertiseSelf) {
            broadcastJob = scope.launch {
                val beaconBytes = AirLinkProtocol.encodeDiscoveryBeacon(
                    deviceId = deviceId,
                    deviceName = deviceName,
                    tcpPort = tcpPort,
                    androidVersion = androidVersion,
                    wifiP2pSupported = wifiP2pSupported,
                    bleSupported = bleSupported,
                    publicKeyBase64 = publicKeyBase64
                )
                val broadcastAddr = runCatching { InetAddress.getByName("255.255.255.255") }.getOrNull()
                while (isActive && broadcastAddr != null) {
                    runCatching {
                        DatagramSocket().use { ds ->
                            ds.broadcast = true
                            val pkt = DatagramPacket(
                                beaconBytes,
                                beaconBytes.size,
                                broadcastAddr,
                                AirLinkProtocol.DISCOVERY_UDP_PORT
                            )
                            ds.send(pkt)
                        }
                    }
                    delay(2500L)
                }
            }
            registerNsd(deviceName, deviceId, tcpPort)
        }
        startNsdDiscovery()
        logger.info("LAN", "Local network discovery started (advertise=$advertiseSelf)")
    }

    private fun registerNsd(deviceName: String, deviceId: String, tcpPort: Int) {
        val mgr = nsdManager ?: return
        val safeName = "AirLink-${deviceName.replace(Regex("[^A-Za-z0-9_-]"), "").take(16)}-${deviceId.takeLast(4)}"
        val serviceInfo = NsdServiceInfo().apply {
            serviceName = safeName
            serviceType = AirLinkProtocol.NSD_SERVICE_TYPE
            port = tcpPort
            setAttribute("id", deviceId)
            setAttribute("name", deviceName.take(40))
            setAttribute("v", AirLinkProtocol.PROTOCOL_VERSION.toString())
        }
        val listener = object : NsdManager.RegistrationListener {
            override fun onServiceRegistered(info: NsdServiceInfo) {
                logger.info("NSD", "Registered ${info.serviceName}")
            }
            override fun onRegistrationFailed(info: NsdServiceInfo, errorCode: Int) {
                logger.warn("NSD", "Registration failed ($errorCode)")
            }
            override fun onServiceUnregistered(info: NsdServiceInfo) {}
            override fun onUnregistrationFailed(info: NsdServiceInfo, errorCode: Int) {}
        }
        registrationListener = listener
        runCatching {
            mgr.registerService(serviceInfo, NsdManager.PROTOCOL_DNS_SD, listener)
        }
    }

    private fun startNsdDiscovery() {
        val mgr = nsdManager ?: return
        val listener = object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(regType: String) {
                logger.info("NSD", "Discovery started for $regType")
            }

            override fun onServiceFound(serviceInfo: NsdServiceInfo) {
                if (!serviceInfo.serviceType.contains("_airlink")) return
                runCatching {
                    @Suppress("DEPRECATION")
                    mgr.resolveService(serviceInfo, object : NsdManager.ResolveListener {
                        override fun onResolveFailed(info: NsdServiceInfo, errorCode: Int) {}
                        override fun onServiceResolved(resolved: NsdServiceInfo) {
                            val id = resolved.attributes["id"]?.toString(Charsets.UTF_8)
                                ?: "nsd-${resolved.serviceName}"
                            if (id == activeSelfId) return
                            val name = resolved.attributes["name"]?.toString(Charsets.UTF_8)
                                ?: resolved.serviceName.removePrefix("AirLink-")
                            @Suppress("DEPRECATION")
                            val host = resolved.host?.hostAddress ?: return
                            onDeviceDiscovered(
                                DiscoveredDevice(
                                    id = id,
                                    name = name.take(40),
                                    platform = DevicePlatform.ANDROID,
                                    availableTransports = setOf(TransportType.LOCAL_NETWORK),
                                    primaryTransport = TransportType.LOCAL_NETWORK,
                                    ipAddress = host,
                                    port = resolved.port,
                                    lastSeenMillis = System.currentTimeMillis()
                                )
                            )
                        }
                    })
                }
            }

            override fun onServiceLost(serviceInfo: NsdServiceInfo) {}
            override fun onDiscoveryStopped(serviceType: String) {}
            override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {
                logger.warn("NSD", "Start discovery failed ($errorCode)")
            }
            override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {}
        }
        discoveryListener = listener
        runCatching {
            mgr.discoverServices(AirLinkProtocol.NSD_SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, listener)
        }
    }

    fun stop() {
        listenJob?.cancel()
        listenJob = null
        broadcastJob?.cancel()
        broadcastJob = null
        registrationListener?.let {
            runCatching { nsdManager?.unregisterService(it) }
            registrationListener = null
        }
        discoveryListener?.let {
            runCatching { nsdManager?.stopServiceDiscovery(it) }
            discoveryListener = null
        }
        runCatching {
            if (multicastLock?.isHeld == true) multicastLock?.release()
        }
        multicastLock = null
    }
}
