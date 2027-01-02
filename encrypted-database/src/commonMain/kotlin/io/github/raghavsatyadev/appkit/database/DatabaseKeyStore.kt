package io.github.raghavsatyadev.appkit.database

/** Keeps one random database key, protected by the system. The caller wipes the returned bytes. */
internal interface DatabaseKeyStore {
  /**
   * Returns the stored key, or null when there is none or it can never be read again. Throws when
   * the system fails for a reason that may pass, so a caller never mistakes a hiccup for a lost key.
   */
  fun load(): ByteArray?

  /**
   * Returns the stored key that [opens] the existing database, or null when no stored key does.
   * Stores that can hold several keys override this to try each of them.
   */
  fun loadFor(opens: (ByteArray) -> Boolean): ByteArray? {
    val key = load() ?: return null
    if (opens(key)) return key
    key.fill(0)
    return null
  }

  /** Creates a new key and returns it only once its protected copy is on disk. */
  fun create(): ByteArray

  /**
   * Whether "no key opens the database" is final. When false, the key may only be out of reach (it
   * can live in another keyring), so the driver asks the user instead of starting a new database.
   */
  val lostKeyIsFinal: Boolean
    get() = true
}

internal const val DATABASE_KEY_BYTES = 32
