package io.github.raghavsatyadev.appkit.database

import java.io.IOException

/**
 * Thrown when the database key cannot be read right now (for example, a locked Linux keyring, a
 * missing D-Bus session, a timeout or a key that is not in the keyring). The encrypted database is
 * left where it is, so opening it again later can work.
 */
class DatabaseKeyStoreException(
  val reason: Reason,
  message: String,
  cause: Throwable? = null,
) : IOException(message, cause) {
  enum class Reason {
    /** The keyring is locked and the unlock prompt was dismissed or did not unlock it. */
    LOCKED,
    /** No D-Bus session bus, Secret Service daemon or default keyring collection is available. */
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
