package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.core.hardware.HardwareCapabilitiesManager
import com.example.core.hardware.HardwareRadioProbe
import com.example.core.security.SecurityManager
import com.example.core.testing.HardwareTestLab
import com.example.domain.models.DiagnosticTestStatus
import com.example.domain.models.HardwareCapabilities
import com.example.domain.models.TransportType
import com.example.domain.models.UserSettings
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Emulator-compatible automated test suite using DI test doubles ([FakeRadioProbe]).
 * STRICTLY TEST-ONLY — never ships fake hardware or simulated speeds in production.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class HardwareTestLabAndDoublesTest {

    private class FakeRadioProbe(var snapshot: HardwareCapabilities) : HardwareRadioProbe {
        override fun probe(): HardwareCapabilities = snapshot
    }

    @Test
    fun testDouble_selectBestTransport_prefersWifiDirectThenLanThenBluetooth() {
        val probe = FakeRadioProbe(
            HardwareCapabilities(
                bluetoothPresent = true,
                bluetoothEnabled = true,
                wifiPresent = true,
                wifiEnabled = true,
                wifiDirectSupported = true,
                localIpAddress = "192.168.1.42"
            )
        )
        val manager = HardwareCapabilitiesManager(probe)
        assertEquals(TransportType.WIFI_DIRECT, manager.selectBestTransport())

        // Simulate Wi-Fi Direct disabled in user settings
        assertEquals(
            TransportType.LOCAL_NETWORK,
            manager.selectBestTransport(settings = UserSettings(preferWifiDirect = false))
        )

        // Simulate LAN disconnected -> fallback to Bluetooth RFCOMM
        probe.snapshot = probe.snapshot.copy(wifiDirectSupported = false, localIpAddress = null)
        manager.refresh()
        assertEquals(TransportType.BLUETOOTH_RFCOMM, manager.selectBestTransport())

        // Simulate all radios off -> null (never claims fake connection)
        probe.snapshot = probe.snapshot.copy(bluetoothEnabled = false)
        manager.refresh()
        assertNull(manager.selectBestTransport())
    }

    @Test
    fun testDouble_adaptiveChunkSizing_respectsRamBatteryAndWifiBand() {
        val probe = FakeRadioProbe(HardwareCapabilities(totalRamBytes = 8_000_000_000L, wifi5GhzSupported = true))
        val manager = HardwareCapabilitiesManager(probe)
        assertEquals(128 * 1024, manager.recommendedChunkSizeBytes())

        // Battery Saver active -> drops conservatively to 32 KB
        probe.snapshot = probe.snapshot.copy(isBatterySaverOn = true)
        assertEquals(32 * 1024, manager.recommendedChunkSizeBytes(probe.snapshot))

        // Low RAM device -> 32 KB
        probe.snapshot = HardwareCapabilities(totalRamBytes = 2_000_000_000L, wifi5GhzSupported = true)
        assertEquals(32 * 1024, manager.recommendedChunkSizeBytes(probe.snapshot))

        // Standard 2.4 GHz device -> 64 KB
        probe.snapshot = HardwareCapabilities(totalRamBytes = 6_000_000_000L, wifiPresent = true)
        assertEquals(64 * 1024, manager.recommendedChunkSizeBytes(probe.snapshot))
    }

    @Test
    fun testDouble_compatibilityWarnings_reportsHonestHardwareLimitations() {
        val manager = HardwareCapabilitiesManager(
            FakeRadioProbe(
                HardwareCapabilities(
                    bluetoothPresent = false,
                    wifiDirectSupported = false,
                    localIpAddress = null,
                    isBatterySaverOn = true,
                    keystoreAvailable = false,
                    availableStorageBytes = 50L * 1024L * 1024L
                )
            )
        )
        val warnings = manager.compatibilityWarnings()
        assertTrue(warnings.any { it.contains("No Bluetooth") })
        assertTrue(warnings.any { it.contains("Wi-Fi Direct") })
        assertTrue(warnings.any { it.contains("Battery Saver") })
        assertTrue(warnings.any { it.contains("Low storage") })
        assertTrue(warnings.any { it.contains("Keystore") })
    }

    @Test
    fun hardwareTestLab_securityAndIntegritySelfTests_passOnJvm() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val security = SecurityManager(context)
        val manager = HardwareCapabilitiesManager(
            FakeRadioProbe(
                HardwareCapabilities(
                    bluetoothPresent = true,
                    bluetoothEnabled = true,
                    bleScanSupported = true,
                    bleAdvertiseSupported = true,
                    wifiPresent = true,
                    wifiEnabled = true,
                    wifiDirectSupported = true,
                    localIpAddress = "127.0.0.1",
                    availableStorageBytes = 2L * 1024L * 1024L * 1024L,
                    sdkInt = 36
                )
            )
        )
        val lab = HardwareTestLab(context, manager, security)
        val results = lab.runAll().associateBy { it.id }

        assertEquals(DiagnosticTestStatus.PASSED, results["sec_ecdh"]?.status)
        assertEquals(DiagnosticTestStatus.PASSED, results["sec_gcm"]?.status)
        assertEquals(DiagnosticTestStatus.PASSED, results["sec_qr_expiry"]?.status)
        assertEquals(DiagnosticTestStatus.PASSED, results["tx_sha256"]?.status)
        assertEquals(DiagnosticTestStatus.PASSED, results["tx_chunk"]?.status)
        assertEquals(DiagnosticTestStatus.PASSED, results["wifi_loopback"]?.status)
        assertTrue(results["wifi_loopback"]?.detail?.contains("not RF") == true)
    }
}
