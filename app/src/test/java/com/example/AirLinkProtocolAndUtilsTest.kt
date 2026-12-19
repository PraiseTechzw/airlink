package com.example

import com.example.core.common.FormatUtils
import com.example.data.protocols.AirLinkProtocol
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AirLinkProtocolAndUtilsTest {

    @Test
    fun formatBytes_scalesUnitsCorrectly() {
        assertEquals("0 B", FormatUtils.formatBytes(0L))
        assertEquals("512 B", FormatUtils.formatBytes(512L))
        assertEquals("1.0 KB", FormatUtils.formatBytes(1024L))
        assertEquals("2.5 MB", FormatUtils.formatBytes((2.5 * 1024 * 1024).toLong()))
    }

    @Test
    fun sanitizeFileName_blocksPathTraversalAndInvalidChars() {
        assertEquals("secret.pdf", FormatUtils.sanitizeFileName("../../etc/secret.pdf"))
        assertEquals("my_file_.txt", FormatUtils.sanitizeFileName("my:file?.txt"))
    }

    @Test
    fun rssiToBars_mapsSignalLevelsProperly() {
        assertEquals(4, FormatUtils.rssiToBars(-50))
        assertEquals(3, FormatUtils.rssiToBars(-62))
        assertEquals(2, FormatUtils.rssiToBars(-74))
        assertEquals(1, FormatUtils.rssiToBars(-88))
        assertEquals(0, FormatUtils.rssiToBars(-102))
        assertEquals(0, FormatUtils.rssiToBars(null))
    }

    @Test
    fun discoveryBeacon_roundTripsCorrectly() {
        val bytes = AirLinkProtocol.encodeDiscoveryBeacon(
            deviceId = "al-123456",
            deviceName = "Pixel Test",
            tcpPort = 47590,
            androidVersion = "15",
            wifiP2pSupported = true,
            bleSupported = true,
            publicKeyBase64 = "TEST_PUB_KEY"
        )
        val decoded = AirLinkProtocol.decodeDiscoveryBeacon(bytes, "192.168.1.42")
        assertNotNull(decoded)
        assertEquals("al-123456", decoded!!.deviceId)
        assertEquals("Pixel Test", decoded.deviceName)
        assertEquals("192.168.1.42", decoded.ipAddress)
        assertEquals(47590, decoded.port)
        assertEquals(true, decoded.wifiP2pSupported)
        assertEquals("TEST_PUB_KEY", decoded.publicKeyBase64)
    }

    @Test
    fun discoveryBeacon_rejectsInvalidAppTag() {
        val bad = """{"app":"OTHER","v":1,"id":"x"}""".toByteArray()
        assertNull(AirLinkProtocol.decodeDiscoveryBeacon(bad, "10.0.0.1"))
    }
}
