package io.github.raghavsatyadev.appkit.crypto

import com.sun.jna.platform.win32.Crypt32Util
import com.sun.jna.platform.win32.WinCrypt
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption

/**
 * Secrets encrypted with Windows DPAPI for this Windows user, one file each in [dir]. Another user,
 * another computer or a copied file can't read them; keep [dir] out of backups. [entropy] (the
 * app's id) keeps other apps of this user from reading them by accident; [legacyEntropy] values
 * (an app's old names) are read and sealed again under [entropy].
 */
class DpapiSecretStore(
  private val dir: Path,
  entropy: String,
  legacyEntropy: List<String> = emptyList(),
) : SecretStore {
  private val entropyBytes = entropy.toByteArray(Charsets.UTF_8)
  private val legacyBytes = legacyEntropy.map { it.toByteArray(Charsets.UTF_8) }

  override val available = true

  override fun has(name: String): Boolean = Files.exists(file(name))

  override fun get(name: String): String? {
    val file = file(name)
    if (!Files.exists(file)) return null
    val sealed = Files.readAllBytes(file)
    unseal(sealed, entropyBytes)?.let {
      return it
    }
    for (old in legacyBytes) {
      unseal(sealed, old)?.let { value ->
        put(name, value)
        return value
      }
    }
    return null
  }

  /** `null` when the file was made by another user, on another computer or with other entropy. */
  private fun unseal(sealed: ByteArray, entropy: ByteArray): String? =
    try {
      String(Crypt32Util.cryptUnprotectData(sealed, entropy, FLAGS, null), Charsets.UTF_8)
    } catch (_: Exception) {
      null
    }

  override fun put(name: String, value: String) {
    Files.createDirectories(dir)
    val sealed = Crypt32Util.cryptProtectData(value.toByteArray(Charsets.UTF_8), entropyBytes, FLAGS, "", null)
    val temp = Files.createTempFile(dir, name, ".tmp")
    try {
      Files.write(temp, sealed)
      Files.move(temp, file(name), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
    } finally {
      Files.deleteIfExists(temp)
    }
  }

  override fun remove(name: String) {
    Files.deleteIfExists(file(name))
  }

  private fun file(name: String): Path = dir.resolve("${SecretStore.checkName(name)}.dpapi")

  private companion object {
    const val FLAGS = WinCrypt.CRYPTPROTECT_UI_FORBIDDEN
  }
}
