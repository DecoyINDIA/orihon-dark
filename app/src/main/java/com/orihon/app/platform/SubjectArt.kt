package com.orihon.app.platform

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.ByteArrayInputStream
import java.io.InputStream
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

private val artMagic = "ORIHON01".toByteArray(Charsets.US_ASCII)

internal fun decodeArt(path: String, open: (String) -> InputStream, keyHex: String): Bitmap? =
    runCatching { openSubject(open(path), keyHex).use { BitmapFactory.decodeStream(it) } }.getOrNull()

/** Authentication completes before any decrypted bytes reach the image decoder. */
internal fun openSubject(input: InputStream, keyHex: String): InputStream {
    val stream = input.buffered()
    try {
        stream.mark(artMagic.size)
        val magic = ByteArray(artMagic.size)
        val count = stream.readNBytesCompat(magic)
        stream.reset()
        if (count != magic.size || !magic.contentEquals(artMagic)) return stream
        require(keyHex.matches(Regex("[0-9a-fA-F]{64}"))) { "Encrypted art requires a 256-bit key" }
        check(stream.readNBytesCompat(magic) == magic.size)
        val nonce = ByteArray(12)
        require(stream.readNBytesCompat(nonce) == nonce.size) { "Truncated encrypted art" }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        val key = keyHex.chunked(2).map { it.toInt(16).toByte() }.toByteArray()
        cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(128, nonce))
        val plaintext = cipher.doFinal(stream.readBytes())
        stream.close()
        return ByteArrayInputStream(plaintext)
    } catch (e: Exception) {
        stream.close()
        throw e
    }
}

private fun InputStream.readNBytesCompat(bytes: ByteArray): Int {
    var count = 0
    while (count < bytes.size) {
        val n = read(bytes, count, bytes.size - count)
        if (n < 0) break
        count += n
    }
    return count
}
