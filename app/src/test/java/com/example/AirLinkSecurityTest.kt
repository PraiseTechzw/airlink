package com.example

import com.example.core.security.SecurityManager
import com.example.data.protocols.AirLinkProtocol
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.security.KeyPairGenerator
import java.security.spec.ECGenParameterSpec
import javax.crypto.KeyAgreement
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec
import java.nio.ByteBuffer
import java.util.Base64

class AirLinkSecurityTest {

    @Test
    fun sessionCrypto_encryptsDecryptsAndBlocksReplay() {
        val keyBytes = ByteArray(32) { (it * 7 + 3).toByte() }
        val key = SecretKeySpec(keyBytes, "AES")
        val sender = SecurityManager.SessionCrypto(key, "123456")
        val receiver = SecurityManager.SessionCrypto(key, "123456")

        val payload = "AirLink encrypted chunk payload".toByteArray(Charsets.UTF_8)
        val encrypted = sender.encryptFrame(AirLinkProtocol.FRAME_DATA_CHUNK, payload)

        val (type, decrypted) = receiver.decryptFrame(encrypted)
        assertEquals(AirLinkProtocol.FRAME_DATA_CHUNK, type)
        assertArrayEquals(payload, decrypted)

        // Replay must throw SecurityException
        val replayThrown = runCatching { receiver.decryptFrame(encrypted) }.exceptionOrNull()
        assertTrue(replayThrown is SecurityException)
    }

    @Test
    fun sessionCrypto_detectsTampering() {
        val keyBytes = ByteArray(32) { (it + 11).toByte() }
        val key = SecretKeySpec(keyBytes, "AES")
        val sender = SecurityManager.SessionCrypto(key, "654321")
        val receiver = SecurityManager.SessionCrypto(key, "654321")

        val encrypted = sender.encryptFrame(AirLinkProtocol.FRAME_CONTROL_JSON, """{"ok":true}""".toByteArray())
        // Flip last byte (GCM tag)
        encrypted[encrypted.lastIndex] = (encrypted[encrypted.lastIndex].toInt() xor 0xFF).toByte()

        val failed = runCatching { receiver.decryptFrame(encrypted) }.isFailure
        assertTrue(failed)
    }

    @Test
    fun ecdhP256_producesMatchingSharedSecret() {
        val kpg = KeyPairGenerator.getInstance("EC").apply {
            initialize(ECGenParameterSpec("secp256r1"))
        }
        val alice = kpg.generateKeyPair()
        val bob = kpg.generateKeyPair()

        val kaA = KeyAgreement.getInstance("ECDH").apply {
            init(alice.private)
            doPhase(bob.public, true)
        }
        val kaB = KeyAgreement.getInstance("ECDH").apply {
            init(bob.private)
            doPhase(alice.public, true)
        }
        assertArrayEquals(kaA.generateSecret(), kaB.generateSecret())
    }
}
