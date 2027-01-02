package io.github.raghavsatyadev.appkit.database

/** Platform I/O base exception (`java.io.IOException` on JVM/Android, `Exception` on iOS). */
expect open class DatabaseIOException : Exception {
  constructor()
  constructor(message: String?)
  constructor(message: String?, cause: Throwable?)
  constructor(cause: Throwable?)
}

/**
 * Thrown when the database key cannot be read right now (for example, a locked keyring/Keychain, a
 * missing D-Bus session, a timeout or a key that is not in the keyring). The encrypted database is
 * left where it is, so opening it again later can work.
 */
class DatabaseKeyStoreException(
  val reason: Reason,
  message: String,
  cause: Throwable? = null,
) : DatabaseIOException(message, cause) {
  enum class Reason {
    /** The keyring/Keychain is locked and the unlock prompt was dismissed or did not unlock it. */
    LOCKED,
    /** No D-Bus session bus, Secret Service daemon, Keychain or default keyring is available. */
    UNAVAILABLE,
    /** The system keyring did not respond within the allowed time. */
    TIMEOUT,
    /**
     * The keyring works, but holds no key that opens the existing database. The key may be in
     * another keyring. [EncryptedDatabaseDriver.startEmpty] gives up on the old data.
     */
    KEY_MISSING,
  }
}
