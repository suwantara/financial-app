package id.pribadi.keuanganv2.backup

import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.Mac
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * Format kontainer .kfb, port setia dari backup-crypto.ts + backup-format.ts:
 * header 48 byte big-endian, arsip dienkripsi AES-256-GCM per chunk 64 KB
 * (tag 16 byte setelah ciphertext, nonce = prefix + index, AAD = header +
 * index), kunci = PBKDF2-HMAC-SHA256 600.000 iterasi / 32 byte.
 */
object KfbCrypto {
    const val HEADER_BYTES = 48
    const val CHUNK_BYTES = 64 * 1024
    const val KDF_ITERATIONS = 600_000
    const val MAX_ARCHIVE_BYTES = 1_500_000_000L
    const val GCM_TAG_BYTES = 16
    private val MAGIC = byteArrayOf(0x4B, 0x46, 0x42, 0x4B) // KFBK
    private const val FORMAT_VERSION = 1
    private const val CIPHER_AES_256_GCM: Byte = 1
    private const val KDF_PBKDF2_HMAC_SHA256: Byte = 1

    data class Header(
        val bytes: ByteArray,
        val salt: ByteArray,
        val noncePrefix: ByteArray,
        val chunkSize: Int,
        val chunkCount: Int,
        val archiveBytes: Long,
    )

    class BackupCryptoException(message: String) : Exception(message)

    private fun uint32BE(value: Long): ByteArray = byteArrayOf(
        (value shr 24).toByte(),
        (value shr 16).toByte(),
        (value shr 8).toByte(),
        value.toByte(),
    )

    private fun uint16BE(value: Int): ByteArray = byteArrayOf(
        (value shr 8).toByte(),
        value.toByte(),
    )

    fun createHeader(salt: ByteArray, noncePrefix: ByteArray, archiveBytes: Long): Header {
        require(salt.size == 16 && noncePrefix.size == 8) { "Parameter acak cadangan tidak valid." }
        require(archiveBytes > 0 && archiveBytes <= MAX_ARCHIVE_BYTES) {
            "Ukuran arsip cadangan melebihi batas yang didukung."
        }
        val chunkCount = ((archiveBytes + CHUNK_BYTES - 1) / CHUNK_BYTES).toInt()
        val bytes = ByteArray(HEADER_BYTES)
        MAGIC.copyInto(bytes, 0)
        uint16BE(FORMAT_VERSION).copyInto(bytes, 4)
        bytes[6] = CIPHER_AES_256_GCM
        bytes[7] = KDF_PBKDF2_HMAC_SHA256
        uint32BE(KDF_ITERATIONS.toLong()).copyInto(bytes, 8)
        salt.copyInto(bytes, 12)
        noncePrefix.copyInto(bytes, 28)
        uint32BE(CHUNK_BYTES.toLong()).copyInto(bytes, 36)
        uint32BE(chunkCount.toLong()).copyInto(bytes, 40)
        uint32BE(archiveBytes).copyInto(bytes, 44)
        return Header(bytes, salt, noncePrefix, CHUNK_BYTES, chunkCount, archiveBytes)
    }

    fun parseHeader(bytes: ByteArray): Header {
        if (bytes.size != HEADER_BYTES || bytes.sliceArray(0..3).let { !it.contentEquals(MAGIC) }) {
            throw BackupCryptoException("Format file cadangan tidak dikenali.")
        }
        fun uint16(offset: Int) = ((bytes[offset].toInt() and 0xFF) shl 8) or (bytes[offset + 1].toInt() and 0xFF)
        fun uint32(offset: Int): Long {
            var value = 0L
            for (i in 0 until 4) value = (value shl 8) or (bytes[offset + i].toLong() and 0xFF)
            return value
        }
        val version = uint16(4)
        val cipher = bytes[6]
        val kdf = bytes[7]
        val iterations = uint32(8).toInt()
        val chunkSize = uint32(36).toInt()
        val chunkCount = uint32(40).toInt()
        val archiveBytes = uint32(44)

        if (version != FORMAT_VERSION || cipher != CIPHER_AES_256_GCM || kdf != KDF_PBKDF2_HMAC_SHA256) {
            throw BackupCryptoException("Versi atau algoritma cadangan ini belum didukung.")
        }
        if (
            iterations != KDF_ITERATIONS ||
            chunkSize != CHUNK_BYTES ||
            archiveBytes <= 0 ||
            archiveBytes > MAX_ARCHIVE_BYTES ||
            chunkCount != ((archiveBytes + CHUNK_BYTES - 1) / CHUNK_BYTES).toInt()
        ) {
            throw BackupCryptoException("Header file cadangan tidak valid.")
        }
        return Header(
            bytes = bytes.copyOf(),
            salt = bytes.copyOfRange(12, 28),
            noncePrefix = bytes.copyOfRange(28, 36),
            chunkSize = chunkSize,
            chunkCount = chunkCount,
            archiveBytes = archiveBytes,
        )
    }

    /**
     * PBKDF2-HMAC-SHA256 diimplementasikan langsung di atas javax Mac
     * supaya penyandian sandi (UTF-8) identik dengan pustaka noble di
     * React Native, tidak bergantung perilaku provider.
     */
    fun deriveKey(passphrase: String, salt: ByteArray): ByteArray {
        if (passphrase.length > 1024) throw BackupCryptoException("Kata sandi maksimal 1.024 karakter.")
        val mac = Mac.getInstance("HmacSHA256").apply {
            init(SecretKeySpec(passphrase.toByteArray(Charsets.UTF_8), "HmacSHA256"))
        }
        val keyLengthBytes = 32
        val blocks = (keyLengthBytes + 31) / 32
        val derived = ByteArray(blocks * 32)
        for (block in 1..blocks) {
            mac.update(salt)
            mac.update(uint32BE(block.toLong()))
            var u = mac.doFinal()
            val t = u.copyOf()
            for (round in 2..KDF_ITERATIONS) {
                u = mac.doFinal(u)
                for (i in t.indices) t[i] = (t[i].toInt() xor u[i].toInt()).toByte()
            }
            t.copyInto(derived, (block - 1) * 32)
        }
        return derived.copyOf(keyLengthBytes)
    }

    private fun nonceFor(header: Header, index: Int): ByteArray {
        val nonce = ByteArray(12)
        header.noncePrefix.copyInto(nonce, 0)
        uint32BE(index.toLong()).copyInto(nonce, 8)
        return nonce
    }

    private fun aadFor(header: Header, index: Int): ByteArray {
        val aad = ByteArray(HEADER_BYTES + 4)
        header.bytes.copyInto(aad, 0)
        uint32BE(index.toLong()).copyInto(aad, HEADER_BYTES)
        return aad
    }

    private fun readFully(input: BufferedInputStream, length: Int): ByteArray {
        val result = ByteArray(length)
        var offset = 0
        while (offset < length) {
            val read = input.read(result, offset, length - offset)
            if (read <= 0) throw BackupCryptoException("File cadangan terpotong.")
            offset += read
        }
        return result
    }

    fun encryptArchive(archiveFile: File, destinationFile: File, passphrase: String) {
        if (passphrase.trim().length < 12) {
            throw BackupCryptoException("Kata sandi cadangan minimal 12 karakter.")
        }
        val archiveBytes = archiveFile.length()
        if (archiveBytes <= 0 || archiveBytes > MAX_ARCHIVE_BYTES) {
            throw BackupCryptoException("Ukuran arsip cadangan melebihi batas yang didukung.")
        }

        val random = SecureRandom()
        val salt = ByteArray(16).also(random::nextBytes)
        val noncePrefix = ByteArray(8).also(random::nextBytes)
        val header = createHeader(salt, noncePrefix, archiveBytes)
        val key = deriveKey(passphrase, salt)

        BufferedInputStream(FileInputStream(archiveFile)).use { input ->
            BufferedOutputStream(FileOutputStream(destinationFile)).use { output ->
                output.write(header.bytes)
                for (index in 0 until header.chunkCount) {
                    val chunkLength = minOf(CHUNK_BYTES.toLong(), archiveBytes - index * CHUNK_BYTES.toLong()).toInt()
                    val plaintext = readFully(input, chunkLength)
                    val cipher = Cipher.getInstance("AES/GCM/NoPadding").apply {
                        init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(GCM_TAG_BYTES * 8, nonceFor(header, index)))
                        updateAAD(aadFor(header, index))
                    }
                    // javax menggabungkan ciphertext + tag pada doFinal.
                    output.write(cipher.doFinal(plaintext))
                }
            }
        }
    }

    fun decryptArchive(sourceFile: File, plaintextFile: File, passphrase: String): Header {
        if (passphrase.isEmpty()) throw BackupCryptoException("Masukkan kata sandi cadangan.")

        BufferedInputStream(FileInputStream(sourceFile)).use { input ->
            val header = parseHeader(readFully(input, HEADER_BYTES))
            val expectedSize = HEADER_BYTES + header.archiveBytes + header.chunkCount * GCM_TAG_BYTES
            if (sourceFile.length() != expectedSize) {
                throw BackupCryptoException("Ukuran file cadangan tidak cocok dengan header.")
            }

            val key = deriveKey(passphrase, header.salt)
            BufferedOutputStream(FileOutputStream(plaintextFile)).use { output ->
                for (index in 0 until header.chunkCount) {
                    val chunkLength = minOf(CHUNK_BYTES.toLong(), header.archiveBytes - index * CHUNK_BYTES.toLong()).toInt()
                    val ciphertext = readFully(input, chunkLength)
                    val tag = readFully(input, GCM_TAG_BYTES)
                    val cipher = Cipher.getInstance("AES/GCM/NoPadding").apply {
                        init(Cipher.DECRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(GCM_TAG_BYTES * 8, nonceFor(header, index)))
                        updateAAD(aadFor(header, index))
                    }
                    val plaintext = try {
                        cipher.doFinal(ciphertext + tag)
                    } catch (_: Exception) {
                        throw BackupCryptoException("Kata sandi salah atau file cadangan telah berubah.")
                    }
                    if (plaintext.size != chunkLength) {
                        throw BackupCryptoException("Panjang data cadangan tidak valid.")
                    }
                    output.write(plaintext)
                }
            }
            return header
        }
    }
}
