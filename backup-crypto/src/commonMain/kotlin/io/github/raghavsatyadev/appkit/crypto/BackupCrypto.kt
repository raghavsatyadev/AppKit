package io.github.raghavsatyadev.appkit.crypto

import dev.whyoleg.cryptography.BinarySize.Companion.bits
import dev.whyoleg.cryptography.CryptographySystem
import dev.whyoleg.cryptography.algorithms.AES
import dev.whyoleg.cryptography.algorithms.PBKDF2
import dev.whyoleg.cryptography.algorithms.SHA256
import kotlin.coroutines.cancellation.CancellationException

/**
 * Locked files (ported from JobFinder). No key ships with the app: a fresh random 256-bit file key
 * locks the payload with AES-256-GCM, and that file key is locked either by a key made from the
 * user's password (PBKDF2-HMAC-SHA256; the file opens anywhere) or by this device's own [DeviceKey]
 * from the system's key store (the file opens only here). A wrong password or a changed file fails
 * the GCM check of the file key, so nothing is read.
 *
 * The file, all numbers big-endian:
 * ```
 * magic | format version (1) | KDF id (1) | KDF parameters
 * | locked file key length (1) | locked file key: nonce (12) + key (32) + tag (16)
 * | payload: nonce (12) + ciphertext + tag (16)
 * ```
 *
 * KDF 1 is PBKDF2-HMAC-SHA256: iterations (4 bytes), salt length (1), salt. KDF 2 is a device key:
 * key id length (1), key id. The file key is locked with everything before it as associated data;
 * the payload with the whole header. The payload is opaque: bundle several files in a zip first.
 *
 * @param magic the app's own file signature, for example `"F2ALOCK"`; files without it are not
 *   locked (old plain backups, say).
 * @param appName used in error messages.
 */
class BackupCrypto(
  magic: String,
  private val appName: String,
  private val pbkdf2Iterations: Int = DEFAULT_PBKDF2_ITERATIONS,
  val minPasswordLength: Int = DEFAULT_MIN_PASSWORD_LENGTH,
) {
  private val magicBytes = magic.encodeToByteArray()

  init {
    require(magicBytes.isNotEmpty()) { "Empty magic" }
    require(pbkdf2Iterations in 1..MAX_ITERATIONS) { "Bad iteration count" }
  }

  /** `true` when [bytes] start like a locked file. */
  fun isLocked(bytes: ByteArray): Boolean =
    bytes.size > magicBytes.size && magicBytes.indices.all { bytes[it] == magicBytes[it] }

  /** `true` when locked [bytes] were locked with a device's own key, not a password. */
  fun isDeviceLocked(bytes: ByteArray): Boolean =
    isLocked(bytes) && bytes.size > magicBytes.size + 1 && bytes[magicBytes.size + 1] == KDF_DEVICE

  /** Locks [payload] with [password]. */
  suspend fun lock(payload: ByteArray, password: String): ByteArray {
    require(password.length >= minPasswordLength) { "The password is too short" }
    val salt = CryptographySystem.getDefaultRandom().nextBytes(SALT_BYTES)
    val kdfHeader =
      header(KDF_PBKDF2, intBytes(pbkdf2Iterations) + byteArrayOf(SALT_BYTES.toByte()) + salt)
    return seal(kdfHeader, passwordKey(password, salt, pbkdf2Iterations), payload)
  }

  /** Locks [payload] with this device's own [key]: only this device opens it. */
  suspend fun lock(payload: ByteArray, key: DeviceKey): ByteArray {
    require(key.id.size in 0..255) { "Device key id must fit in one byte (0..255 bytes)" }
    val kdfHeader = header(KDF_DEVICE, byteArrayOf(key.id.size.toByte()) + key.id)
    return seal(kdfHeader, aesKey(key.key), payload)
  }

  /**
   * Opens a password-locked file. Throws [BackupPasswordException] for a wrong password or a
   * changed file, and [BackupCryptoException] when it is no locked file this app can read.
   */
  suspend fun open(bytes: ByteArray, password: String): ByteArray =
    unseal(bytes) { kdf, params ->
      if (kdf != KDF_PBKDF2) notLocked()
      val iterations = readInt(params.next(4))
      if (iterations !in 1..MAX_ITERATIONS) notLocked()
      val salt = params.next(params.next(1)[0].toInt() and 0xff)
      passwordKey(password, salt, iterations)
    }

  /**
   * Opens a file locked with a device's own key. Throws [BackupOtherDeviceException] when another
   * device locked it, and [BackupPasswordException] when the file was changed.
   */
  suspend fun open(bytes: ByteArray, key: DeviceKey): ByteArray =
    unseal(bytes) { kdf, params ->
      if (kdf != KDF_DEVICE) notLocked()
      val id = params.next(params.next(1)[0].toInt() and 0xff)
      if (!id.contentEquals(key.id)) throw BackupOtherDeviceException()
      aesKey(key.key)
    }

  private fun header(kdf: Byte, params: ByteArray): ByteArray =
    magicBytes + byteArrayOf(VERSION, kdf) + params

  private suspend fun seal(kdfHeader: ByteArray, wrapKey: AES.GCM.Key, payload: ByteArray): ByteArray {
    val fileKey = appKitCryptoProvider.get(AES.GCM).keyGenerator(AES.Key.Size.B256).generateKey()
    val wrapped = wrapKey.cipher().encrypt(fileKey.encodeToByteArray(AES.Key.Format.RAW), kdfHeader)
    val header = kdfHeader + byteArrayOf(wrapped.size.toByte()) + wrapped
    return header + fileKey.cipher().encrypt(payload, header)
  }

  /** Reads a locked file's bytes in order. */
  private inner class Reader(private val bytes: ByteArray, var at: Int) {
    fun next(count: Int): ByteArray {
      if (count < 0 || at + count > bytes.size) notLocked()
      return bytes.copyOfRange(at, at + count).also { at += count }
    }
  }

  /** Reads the header, gets the key that locked the file key from [wrapKey], and opens the file. */
  private suspend fun unseal(
    bytes: ByteArray,
    wrapKey: suspend (kdf: Byte, params: Reader) -> AES.GCM.Key,
  ): ByteArray {
    if (!isLocked(bytes)) notLocked()
    val reader = Reader(bytes, magicBytes.size)
    if (reader.next(1)[0] > VERSION) newer()
    val kdf = reader.next(1)[0]
    if (kdf != KDF_PBKDF2 && kdf != KDF_DEVICE) newer()
    val key = wrapKey(kdf, reader)
    val kdfHeader = bytes.copyOfRange(0, reader.at)
    val wrapped = reader.next(reader.next(1)[0].toInt() and 0xff)
    val header = bytes.copyOfRange(0, reader.at)
    val ciphertext = bytes.copyOfRange(reader.at, bytes.size)
    val fileKey = checked { key.cipher().decrypt(wrapped, kdfHeader) }
    return checked { aesKey(fileKey).cipher().decrypt(ciphertext, header) }
  }

  private suspend fun aesKey(raw: ByteArray): AES.GCM.Key =
    appKitCryptoProvider.get(AES.GCM).keyDecoder().decodeFromByteArray(AES.Key.Format.RAW, raw)

  private suspend fun passwordKey(password: String, salt: ByteArray, iterations: Int): AES.GCM.Key =
    aesKey(
      appKitCryptoProvider
        .get(PBKDF2)
        .secretDerivation(SHA256, iterations, 256.bits, salt)
        .deriveSecretToByteArray(password.encodeToByteArray())
    )

  /** A failed GCM check, whatever the platform throws for it, as a wrong password. */
  private inline fun <T> checked(block: () -> T): T =
    try {
      block()
    } catch (e: CancellationException) {
      throw e
    } catch (_: Exception) {
      throw BackupPasswordException()
    }

  private fun notLocked(): Nothing = throw BackupCryptoException("This file is not a $appName backup.")

  private fun newer(): Nothing =
    throw BackupCryptoException(
      "This backup is from a newer version of $appName. Update the app, then import it."
    )

  companion object {
    const val DEFAULT_MIN_PASSWORD_LENGTH = 10
    const val DEFAULT_PBKDF2_ITERATIONS = 600_000

    private const val VERSION: Byte = 1
    private const val KDF_PBKDF2: Byte = 1
    private const val KDF_DEVICE: Byte = 2
    private const val SALT_BYTES = 16

    /** A file asking more work than this to open is refused: no app writes one. */
    private const val MAX_ITERATIONS = 10_000_000

    private fun intBytes(value: Int) =
      byteArrayOf((value ushr 24).toByte(), (value ushr 16).toByte(), (value ushr 8).toByte(), value.toByte())

    private fun readInt(b: ByteArray): Int =
      ((b[0].toInt() and 0xff) shl 24) or
        ((b[1].toInt() and 0xff) shl 16) or
        ((b[2].toInt() and 0xff) shl 8) or
        (b[3].toInt() and 0xff)
  }
}
