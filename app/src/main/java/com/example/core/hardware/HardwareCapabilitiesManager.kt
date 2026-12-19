package com.example.core.hardware

import com.example.domain.models.HardwareCapabilities
import com.example.domain.models.TransportType
import com.example.domain.models.UserSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Clean DI boundary allowing automated JVM/Robolectric tests to substitute
 * deterministic radio states without introducing fake devices into production.
 */
interface HardwareRadioProbe {
    fun probe(): HardwareCapabilities
}

/**
 * Central hardware intelligence manager providing real-time capability snapshots,
 * adaptive transport selection, and adaptive transfer chunk sizing.
 */
class HardwareCapabilitiesManager(
    private val probe: HardwareRadioProbe
) {
    private val _capabilities = MutableStateFlow(probe.probe())
    val capabilities: StateFlow<HardwareCapabilities> = _capabilities.asStateFlow()

    fun refresh(): HardwareCapabilities {
        val snapshot = probe.probe()
        _capabilities.value = snapshot
        return snapshot
    }

    /**
     * Picks the highest-throughput genuinely available transport for the current device & settings.
     */
    fun selectBestTransport(
        caps: HardwareCapabilities = _capabilities.value,
        settings: UserSettings = UserSettings()
    ): TransportType? {
        return when {
            settings.preferWifiDirect && caps.wifiDirectSupported && caps.wifiEnabled ->
                TransportType.WIFI_DIRECT
            settings.preferLocalNetwork && caps.localIpAddress != null ->
                TransportType.LOCAL_NETWORK
            settings.allowBluetoothFallback && caps.bluetoothEnabled ->
                TransportType.BLUETOOTH_RFCOMM
            else -> null
        }
    }

    /**
     * Chooses memory-safe chunk size based on available RAM, battery saver, and band capability.
     */
    fun recommendedChunkSizeBytes(caps: HardwareCapabilities = _capabilities.value): Int {
        val lowRam = caps.totalRamBytes in 1L..3_000_000_000L
        return when {
            lowRam || caps.isBatterySaverOn -> 32 * 1024 // 32 KB conservative
            caps.wifi6GhzSupported || caps.wifi5GhzSupported -> 128 * 1024 // 128 KB high-speed
            else -> 64 * 1024 // 64 KB default
        }
    }

    fun bandSummary(caps: HardwareCapabilities = _capabilities.value): String {
        val bands = buildList {
            if (caps.wifiPresent) add("2.4 GHz")
            if (caps.wifi5GhzSupported) add("5 GHz")
            if (caps.wifi6GhzSupported) add("6 GHz")
        }
        return if (bands.isEmpty()) "Unavailable" else bands.joinToString(" / ")
    }

    fun compatibilityWarnings(caps: HardwareCapabilities = _capabilities.value): List<String> {
        return buildList {
            if (!caps.bluetoothPresent) add("No Bluetooth adapter detected.")
            else if (!caps.bluetoothEnabled) add("Bluetooth is currently turned off.")
            if (!caps.wifiDirectSupported) add("Wi-Fi Direct (P2P) not advertised by hardware.")
            if (caps.localIpAddress == null) add("Not connected to a local Wi-Fi/Ethernet network.")
            if (caps.isBatterySaverOn) add("Battery Saver is active; discovery may be throttled.")
            if (!caps.keystoreAvailable) add("Android Keystore unavailable; using ephemeral JVM EC keys.")
            if (caps.availableStorageBytes in 1L..(200L * 1024L * 1024L)) {
                add("Low storage space (< 200 MB free).")
            }
        }
    }
}
