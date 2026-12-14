package io.github.raghavsatyadev.appkit.crypto

/** A locked file that can't be opened; [message] is written for the user. */
open class BackupCryptoException(message: String) : Exception(message)

/** The password is wrong, or the locked file was changed or damaged (its check failed). */
class BackupPasswordException : BackupCryptoException("The password is wrong, or the file is damaged.")

/** The file was locked without a password on another device: only that one opens it. */
class BackupOtherDeviceException :
  BackupCryptoException(
    "This backup was saved without a password on another computer or phone. Import it there, or " +
      "export it there again with a password."
  )

/** This device's own backup key: random bytes kept in the system's key store, and its id. */
class DeviceKey(val id: ByteArray, val key: ByteArray) {
  init {
    require(id.size in 1..255) { "Bad key id" }
    require(key.size == 32) { "A device key is 32 bytes" }
  }

  override fun toString() = "DeviceKey"
}

/** This device's backup key, made on first use; `null` where the system can't keep it safe. */
fun interface DeviceKeys {
  suspend fun get(): DeviceKey?
}
