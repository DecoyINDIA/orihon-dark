package com.orihon.app.platform

import com.orihon.app.BuildConfig
import android.app.Application
import android.graphics.BitmapFactory
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.ByteArrayInputStream
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SubjectArtTest {
    private val key = ByteArray(32) { it.toByte() }
    private val keyHex = key.joinToString("") { "%02x".format(it) }

    private fun encrypt(bytes: ByteArray): ByteArray {
        val nonce = ByteArray(12) { (it + 1).toByte() } // Test fixture only.
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(128, nonce))
        return "ORIHON01".toByteArray() + nonce + cipher.doFinal(bytes)
    }

    @Test fun plainAndEncryptedRoundTrip() {
        val bytes = "image bytes".toByteArray()
        assertArrayEquals(bytes, openSubject(ByteArrayInputStream(bytes), "").use { it.readBytes() })
        assertArrayEquals(bytes, openSubject(ByteArrayInputStream(encrypt(bytes)), keyHex).use { it.readBytes() })
    }

    @Test fun tamperingFailsAuthentication() {
        val encrypted = encrypt("image bytes".toByteArray())
        encrypted[encrypted.lastIndex] = (encrypted.last().toInt() xor 1).toByte()
        assertThrows(AEADBadTagException::class.java) { openSubject(ByteArrayInputStream(encrypted), keyHex) }
    }

    @Test fun encryptedInputRequiresKey() {
        assertThrows(IllegalArgumentException::class.java) { openSubject(ByteArrayInputStream(encrypt(byteArrayOf(1))), "") }
    }

    @Test fun hostBitmapDecodeComparison() {
        val plain = RuntimeEnvironment.getApplication().assets.open("folds/2028/001/subject_${BuildConfig.PAPER_VARIANT}.webp").use { it.readBytes() }
        val encrypted = encrypt(plain)
        fun decode(bytes: ByteArray): Long {
            val start = System.nanoTime()
            val bitmap = openSubject(ByteArrayInputStream(bytes), keyHex).use { BitmapFactory.decodeStream(it) }
            assertNotNull(bitmap)
            val elapsed = System.nanoTime() - start
            bitmap.recycle()
            return elapsed
        }
        repeat(10) { decode(plain); decode(encrypted) }
        val normal = mutableListOf<Long>()
        val secured = mutableListOf<Long>()
        repeat(30) { i ->
            if (i % 2 == 0) { normal += decode(plain); secured += decode(encrypted) }
            else { secured += decode(encrypted); normal += decode(plain) }
        }
        println("HOST_DECODE bytes=${plain.size} iterations=30 plain_median_ns=${normal.sorted()[15]} encrypted_median_ns=${secured.sorted()[15]}")
    }
}
