package com.example

import com.example.core.common.FormatUtils
import com.example.data.protocols.AirLinkProtocol
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AirLinkEcosystemHelpersTest {

    @Test
    fun sanitizeRelativePath_blocksTraversalAndNormalizesSlashes() {
        assertEquals(
            "Trip/Photos/img_01.jpg",
            FormatUtils.sanitizeRelativePath("/Trip\\../Photos/./img_01.jpg")
        )
        assertNull(FormatUtils.sanitizeRelativePath("../../.."))
        assertNull(FormatUtils.sanitizeRelativePath("   "))
    }

    @Test
    fun sanitizeHeaderValue_stripsCrlfInjection() {
        val clean = FormatUtils.sanitizeHeaderValue("text/plain\r\nX-Injected: evil")
        assertTrue(!clean.contains('\r') && !clean.contains('\n'))
        assertEquals("application/octet-stream", FormatUtils.sanitizeHeaderValue("\r\n"))
    }

    @Test
    fun extractFirstValidUrl_extractsHttpsUrlAndRejectsPlainText() {
        assertEquals(
            "https://example.org/airlink?v=1",
            FormatUtils.extractFirstValidUrl("Check this https://example.org/airlink?v=1.")
        )
        assertNull(FormatUtils.extractFirstValidUrl("just a regular note without links"))
    }

    @Test
    fun protocolConstants_useHighThroughputBuffers() {
        assertTrue(AirLinkProtocol.CHUNK_SIZE_BYTES >= 256 * 1024)
        assertTrue(AirLinkProtocol.SOCKET_BUFFER_BYTES >= 1024 * 1024)
        assertTrue(AirLinkProtocol.CHUNK_SIZE_BYTES < AirLinkProtocol.MAX_FRAME_SIZE_BYTES)
    }
}
