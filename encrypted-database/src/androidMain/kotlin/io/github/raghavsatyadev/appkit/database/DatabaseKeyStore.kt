package io.github.raghavsatyadev.appkit.database

import android.content.Context
import android.os.SystemClock
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyPermanentlyInvalidatedException
import android.security.keystore.KeyProperties
import android.util.AtomicFile
import java.io.File
import java.io.IOException
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Keeps the random database key on disk, wrapped by an AES-GCM key that never leaves the Android
 * Keystore.
 *
 * The wrapped key lives in [Context.getNoBackupFilesDir]: a Keystore key cannot move to another
 * device, so a restored copy of the file would be useless there. The Keystore key needs no unlocked
 * screen, so background work can read the database while the phone is locked.
 */
internal class DatabaseKeyStore(
  context: Context,
  private val keyAlias: String,
  keyFileName: String,
) {
  private val keyFile = File(context.noBackupFilesDir, keyFileName)

  /**
   * Returns the stored key, or null when there is none or it can never be unwrapped again. Throws
   * when the Keystore fails for a reason that may pass, so a caller never mistakes a hiccup for a
   * lost key. The caller wipes the returned bytes.
   */
  fun load(): ByteArray? {
    repeat(LOAD_ATTEMPTS - 1) { attempt ->
      runCatching { unwrapStoredKey() }.getOrNull()?.let { return it }
      if (!keyFile.exists()) return null
      SystemClock.sleep(RETRY_DELAY_MS * (attempt + 1))
    }
    return try {
      unwrapStoredKey()
    } catch (_: AEADBadTagException) {
      null
    } catch (_: KeyPermanentlyInvalidatedException) {
      null
    }
  }

  /** Creates a new key and returns it only once its wrapped copy is synced to disk. */
  fun create(): ByteArray {
    val databaseKey = ByteArray(DATABASE_KEY_BYTES).also(SecureRandom()::nextBytes)
    val cipher = Cipher.getInstance(TRANSFORMATION)
    cipher.init(Cipher.ENCRYPT_MODE, wrappingKey() ?: createWrappingKey())
    val wrapped = cipher.iv + cipher.doFinal(databaseKey)
    val file = AtomicFile(keyFile)
    val stream = file.startWrite()
    try {
      stream.write(wrapped)
      file.finishWrite(stream)
    } catch (e: IOException) {
      file.failWrite(stream)
      throw e
    }
    // AtomicFile only logs a failed rename or sync, so prove the key can be read back.
    val stored = unwrapStoredKey()
    check(stored != null && stored.contentEquals(databaseKey)) { "Database key was not saved" }
    stored.fill(0)
    return databaseKey
  }

  private fun unwrapStoredKey(): ByteArray? {
    if (!keyFile.exists()) return null
    val wrapped = AtomicFile(keyFile).readFully()
    if (wrapped.size != WRAPPED_KEY_BYTES) return null
    val wrappingKey = wrappingKey() ?: return null
    val cipher = Cipher.getInstance(TRANSFORMATION)
    cipher.init(Cipher.DECRYPT_MODE, wrappingKey, GCMParameterSpec(TAG_BITS, wrapped, 0, IV_BYTES))
    return cipher.doFinal(wrapped, IV_BYTES, wrapped.size - IV_BYTES)
  }

  private fun wrappingKey(): SecretKey? {
    val keyStore = KeyStore.getInstance(PROVIDER).apply { load(null) }
    return keyStore.getKey(keyAlias, null) as SecretKey?
  }

  private fun createWrappingKey(): SecretKey {
    val purposes = KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
    val spec =
      KeyGenParameterSpec.Builder(keyAlias, purposes)
        .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
        .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
        .setKeySize(WRAPPING_KEY_BITS)
        .build()
    return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, PROVIDER)
      .apply { init(spec) }
      .generateKey()
  }

  private companion object {
    const val PROVIDER = "AndroidKeyStore"
    const val TRANSFORMATION = "AES/GCM/NoPadding"
    const val DATABASE_KEY_BYTES = 32
    const val WRAPPING_KEY_BITS = 256
    const val IV_BYTES = 12
    const val TAG_BITS = 128
    const val WRAPPED_KEY_BYTES = IV_BYTES + DATABASE_KEY_BYTES + TAG_BITS / 8
    const val LOAD_ATTEMPTS = 3
    const val RETRY_DELAY_MS = 100L
  }
}
