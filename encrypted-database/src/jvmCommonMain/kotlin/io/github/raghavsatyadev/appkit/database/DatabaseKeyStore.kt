package io.github.raghavsatyadev.appkit.database

/** Keeps one random database key, protected by the system. The caller wipes the returned bytes. */
internal interface DatabaseKeyStore {
  /**
   * Returns the stored key, or null when there is none or it can never be read again. Throws when
   * the system fails for a reason that may pass, so a caller never mistakes a hiccup for a lost key.
   */
  fun load(): ByteArray?

  /** Creates a new key and returns it only once its protected copy is on disk. */
  fun create(): ByteArray
}

internal const val DATABASE_KEY_BYTES = 32
