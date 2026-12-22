package io.github.raghavsatyadev.appkit.crypto

import android.content.Context
import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.AtomicFile
import android.util.Log
import java.io.File
import java.io.FileNotFoundException
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Secrets sealed with an AES-256-GCM master key in the Android Keystore, one [AtomicFile] each in
 * [dir]. The key never leaves the Keystore, so a copied file can't be read on another device or by
 * another app, and [dir] should be kept out of backups (`noBackupFilesDir`).
 *
 * The key does not need an unlocked device, so a service started at boot can read secrets before
 * the user unlocks, as long as [dir] is in device-protected storage ([SecretStores.forAndroid] with
 * `directBoot = true`). Each file is the secret's name-bound ciphertext: a version byte, the 12-byte
 * IV, then the ciphertext and tag; a file moved to another name does not open.
 */
class KeystoreSecretStore(private val dir: File, private val keyAlias: String = DEFAULT_ALIAS) : SecretStore {
  override val available: Boolean by lazy {
    runCatching { masterKey() }.onFailure { Log.w(TAG, "Android Keystore unavailable", it) }.isSuccess
  }

  @Synchronized
  override fun has(name: String): Boolean {
    val base = File(dir, "${SecretStore.checkName(name)}.sealed")
    val backup = File("${base.path}.bak")
    return base.exists() || backup.exists()
  }

  @Synchronized
  override fun get(name: String): String? {
    val file = file(name)
    val bytes =
      try {
        // Call readFully() directly so AtomicFile restores `.bak` after a mid-write crash on API <= 29.
        file.readFully()
      } catch (_: FileNotFoundException) {
        return null
      } catch (e: Exception) {
        Log.w(TAG, "Could not read secret $name", e)
        return null
      }
    // `null` when the key was replaced or the file damaged, like a DPAPI file from another user.
    return runCatching { String(open(name, bytes), Charsets.UTF_8) }
      .onFailure { Log.w(TAG, "Could not read secret $name", it) }
      .getOrNull()
  }

  @Synchronized
  override fun put(name: String, value: String) {
    val sealed = seal(name, value.toByteArray(Charsets.UTF_8))
    dir.mkdirs()
    val file = file(name)
    val out = file.startWrite()
    try {
      out.write(sealed)
      file.finishWrite(out)
    } catch (e: Exception) {
      file.failWrite(out)
      throw e
    }
  }

  @Synchronized
  override fun remove(name: String) {
    file(name).delete()
  }

  private fun seal(name: String, plain: ByteArray): ByteArray {
    val cipher = Cipher.getInstance(TRANSFORMATION)
    // The Keystore picks the IV; GCM keys refuse one from the caller.
    cipher.init(Cipher.ENCRYPT_MODE, masterKey())
    cipher.updateAAD(aad(name))
    val iv = cipher.iv
    check(iv.size == IV_BYTES) { "Unexpected IV size" }
    val body = cipher.doFinal(plain)
    return byteArrayOf(FORMAT) + iv + body
  }

  private fun open(name: String, sealed: ByteArray): ByteArray {
    require(sealed.size > 1 + IV_BYTES && sealed[0] == FORMAT) { "Not a sealed secret" }
    val cipher = Cipher.getInstance(TRANSFORMATION)
    val iv = GCMParameterSpec(TAG_BITS, sealed, 1, IV_BYTES)
    cipher.init(Cipher.DECRYPT_MODE, masterKey(), iv)
    cipher.updateAAD(aad(name))
    return cipher.doFinal(sealed, 1 + IV_BYTES, sealed.size - 1 - IV_BYTES)
  }

  private fun aad(name: String): ByteArray = "appkit-secret:$name".toByteArray(Charsets.UTF_8)

  @Synchronized
  private fun masterKey(): SecretKey {
    val keyStore = KeyStore.getInstance(KEYSTORE).apply { load(null) }
    (keyStore.getKey(keyAlias, null) as? SecretKey)?.let {
      return it
    }
    val spec =
      KeyGenParameterSpec.Builder(keyAlias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
        .setKeySize(KEY_BITS)
        .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
        .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
        .setUserAuthenticationRequired(false)
        .apply {
          // Usable while locked, and before the first unlock after a reboot (headless boot).
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) setUnlockedDeviceRequired(false)
        }
        .build()
    return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE).run {
      init(spec)
      generateKey()
    }
  }

  private fun file(name: String): AtomicFile = AtomicFile(File(dir, "${SecretStore.checkName(name)}.sealed"))

  companion object {
    /** The Keystore alias used when none is given; one per app, as the Keystore is per app. */
    const val DEFAULT_ALIAS = "appkit-secret-store"

    private const val TAG = "AppKitSecrets"
    private const val KEYSTORE = "AndroidKeyStore"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val KEY_BITS = 256
    private const val TAG_BITS = 128
    private const val IV_BYTES = 12
    private const val FORMAT: Byte = 1
  }
}

/** The system secret store for this Android device. */
object SecretStores {
  /** Directory under `noBackupFilesDir` that holds the sealed secrets. */
  const val DIR = "appkit-secrets"

  /**
   * A [KeystoreSecretStore] in `noBackupFilesDir/appkit-secrets/`. With [directBoot] (the default)
   * that is device-protected storage, readable before the first unlock after a reboot, so a
   * direct-boot-aware service can use the secrets; otherwise credential-protected storage, readable
   * only once the user has unlocked since boot.
   */
  fun forAndroid(context: Context, directBoot: Boolean = true): SecretStore {
    val storage = if (directBoot) context.createDeviceProtectedStorageContext() else context
    return KeystoreSecretStore(File(storage.noBackupFilesDir, DIR))
  }
}
