package io.github.raghavsatyadev.appkit.crypto

import java.io.InputStream
import java.io.OutputStream
import java.nio.ByteBuffer
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.CipherInputStream
import javax.crypto.CipherOutputStream
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Streaming password encryption for large archives (ported from OpenPlayer), so a multi-gigabyte
 * backup never sits in memory.
 *
 * Layout written after the caller's own file magic: [marker], a 16-byte random salt, a 12-byte
 * random GCM IV, a big-endian PBKDF2 iteration count, then the AES-256-GCM ciphertext of
 * everything written to the stream. Key derivation is PBKDF2-HMAC-SHA256; the iteration count is
 * stored so it can be raised later without breaking old files.
 *
 * GCM authenticates only at the end: a wrong password or a changed file surfaces as an exception
 * when the decrypting stream is fully read (see [isAuthFailure]), so restore into a temporary
 * place and commit only after the stream ends cleanly.
 */
class StreamingBackupCrypto(
  marker: String,
  private val iterations: Int = DEFAULT_ITERATIONS,
) {
  private val markerBytes = marker.encodeToByteArray()

  init {
    require(markerBytes.isNotEmpty()) { "Empty marker" }
    require(iterations in 1..MAX_HEADER_ITERATIONS) { "Bad iteration count" }
  }

  /** Bytes the header takes after the caller's magic. */
  val headerSize: Int
    get() = markerBytes.size + SALT_BYTES + IV_BYTES + 4

  /**
   * Writes the header to [raw] (positioned right after the caller's magic) and returns a stream
   * that encrypts everything written to it. Closing it writes the GCM tag and closes [raw].
   */
  fun encryptingStream(raw: OutputStream, password: String): OutputStream {
    val salt = ByteArray(SALT_BYTES).also(random::nextBytes)
    val iv = ByteArray(IV_BYTES).also(random::nextBytes)
    raw.write(markerBytes)
    raw.write(salt)
    raw.write(iv)
    raw.write(ByteBuffer.allocate(4).putInt(iterations).array())
    val cipher = Cipher.getInstance(TRANSFORMATION)
    cipher.init(Cipher.ENCRYPT_MODE, deriveKey(password, salt, iterations), GCMParameterSpec(TAG_BITS, iv))
    return CipherOutputStream(raw, cipher)
  }

  /** `true` when [raw]'s next bytes are this [marker] (marks and resets when supported). */
  fun startsWithMarker(raw: InputStream): Boolean {
    if (!raw.markSupported()) return false
    raw.mark(markerBytes.size)
    return try {
      readFully(raw, markerBytes.size).contentEquals(markerBytes)
    } catch (_: IllegalArgumentException) {
      false
    } finally {
      raw.reset()
    }
  }

  /**
   * Reads the header from [raw] (positioned right after the caller's magic) and returns a stream
   * that decrypts the rest.
   */
  fun decryptingStream(raw: InputStream, password: String): InputStream {
    require(readFully(raw, markerBytes.size).contentEquals(markerBytes)) { "Not an encrypted file." }
    val salt = readFully(raw, SALT_BYTES)
    val iv = readFully(raw, IV_BYTES)
    val stored = ByteBuffer.wrap(readFully(raw, 4)).int
    require(stored in 1..MAX_HEADER_ITERATIONS) { "Corrupted encryption header." }
    val cipher = Cipher.getInstance(TRANSFORMATION)
    cipher.init(Cipher.DECRYPT_MODE, deriveKey(password, salt, stored), GCMParameterSpec(TAG_BITS, iv))
    return CipherInputStream(raw, cipher)
  }

  private fun deriveKey(password: String, salt: ByteArray, iterations: Int): SecretKeySpec {
    val spec = PBEKeySpec(password.toCharArray(), salt, iterations, KEY_BITS)
    try {
      val key = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec)
      return SecretKeySpec(key.encoded, "AES")
    } finally {
      spec.clearPassword()
    }
  }

  private fun readFully(input: InputStream, count: Int): ByteArray {
    val buffer = ByteArray(count)
    var offset = 0
    while (offset < count) {
      val read = input.read(buffer, offset, count - offset)
      if (read == -1) throw IllegalArgumentException("Encrypted header is truncated.")
      offset += read
    }
    return buffer
  }

  companion object {
    const val DEFAULT_ITERATIONS = 210_000
    private const val MAX_HEADER_ITERATIONS = 5_000_000
    private const val SALT_BYTES = 16
    private const val IV_BYTES = 12
    private const val KEY_BITS = 256
    private const val TAG_BITS = 128
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private val random = SecureRandom()

    /**
     * `true` when [error] (thrown while reading a decrypting stream) is a failed GCM check: a
     * wrong password or a changed file.
     */
    fun isAuthFailure(error: Throwable): Boolean =
      generateSequence(error) { it.cause }.any {
        it is javax.crypto.AEADBadTagException ||
          (it is java.io.IOException && it.message.orEmpty().contains("mac check", ignoreCase = true))
      }
  }
}
