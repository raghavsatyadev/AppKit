package io.github.raghavsatyadev.appkit.database

import com.sun.jna.platform.win32.Crypt32Util
import com.sun.jna.platform.win32.Win32Exception
import com.sun.jna.platform.win32.WinCrypt
import com.sun.jna.platform.win32.WinError
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.SecureRandom

/**
 * Keeps the random database key in [keyFile], sealed with Windows DPAPI for this Windows user.
 * Another user, another computer or a copied file can't open it.
 */
internal class DpapiDatabaseKeyStore(private val keyFile: File, appId: String) : DatabaseKeyStore {
  private val entropy = appId.toByteArray(Charsets.UTF_8)

  override fun load(): ByteArray? {
    repeat(LOAD_ATTEMPTS - 1) { attempt ->
      runCatching { unseal() }.getOrNull()?.let { return it }
      if (!keyFile.exists()) return null
      Thread.sleep(RETRY_DELAY_MS * (attempt + 1))
    }
    return try {
      unseal()
    } catch (e: Win32Exception) {
      if (e.errorCode in LOST_KEY_ERRORS) null else throw e
    }
  }

  override fun create(): ByteArray {
    keyFile.parentFile.mkdirs()
    // A key that can't be read now may still open an old copy of the database: keep it.
    if (keyFile.exists()) {
      val kept = File(keyFile.path + ".unreadable-" + System.currentTimeMillis())
      Files.move(keyFile.toPath(), kept.toPath())
    }
    val key = ByteArray(DATABASE_KEY_BYTES).also(SecureRandom()::nextBytes)
    val sealed = Crypt32Util.cryptProtectData(key, entropy, FLAGS, "", null)
    val temp = File(keyFile.path + ".tmp")
    FileOutputStream(temp).use {
      it.write(sealed)
      it.fd.sync()
    }
    try {
      Files.move(
        temp.toPath(),
        keyFile.toPath(),
        StandardCopyOption.REPLACE_EXISTING,
        StandardCopyOption.ATOMIC_MOVE,
      )
    } catch (_: AtomicMoveNotSupportedException) {
      Files.move(temp.toPath(), keyFile.toPath(), StandardCopyOption.REPLACE_EXISTING)
    } catch (_: IOException) {
      Thread.sleep(RETRY_DELAY_MS)
      Files.move(temp.toPath(), keyFile.toPath(), StandardCopyOption.REPLACE_EXISTING)
    }
    val stored = unseal()
    check(stored != null && stored.contentEquals(key)) { "Database key was not saved" }
    stored.fill(0)
    return key
  }

  private fun unseal(): ByteArray? {
    if (!keyFile.exists()) return null
    val sealed = keyFile.readBytes()
    if (sealed.isEmpty()) return null
    val key = Crypt32Util.cryptUnprotectData(sealed, entropy, FLAGS, null)
    return key.takeIf { it.size == DATABASE_KEY_BYTES }
  }

  private companion object {
    const val FLAGS = WinCrypt.CRYPTPROTECT_UI_FORBIDDEN
    const val LOAD_ATTEMPTS = 3
    const val RETRY_DELAY_MS = 100L
    /** The sealed key is damaged, or belongs to another Windows user or another password. */
    val LOST_KEY_ERRORS =
      setOf(
        WinError.ERROR_INVALID_DATA,
        WinError.ERROR_INVALID_PARAMETER,
        NTE_BAD_DATA,
        NTE_BAD_KEY_STATE,
      )
  }
}

private const val NTE_BAD_DATA = 0x80090005.toInt()
private const val NTE_BAD_KEY_STATE = 0x8009000B.toInt()
