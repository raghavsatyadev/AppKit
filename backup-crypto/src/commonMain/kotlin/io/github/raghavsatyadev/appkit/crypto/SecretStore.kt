package io.github.raghavsatyadev.appkit.crypto

import dev.whyoleg.cryptography.CryptographySystem
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Small secrets (API keys, device keys) kept by the system for this user only: DPAPI on Windows,
 * the Keychain on macOS and iOS, the Android Keystore on Android ([SecretStores] /
 * `IosKeychainSecretStore`). Names are `[a-z0-9-]+`.
 */
interface SecretStore {
  /** `false` where secrets can't be kept safely; features that need them are then unavailable. */
  val available: Boolean

  fun get(name: String): String?

  /** `true` when an entry for [name] exists in the store, even if it could not be decrypted. */
  fun has(name: String): Boolean = get(name) != null

  fun put(name: String, value: String)

  fun remove(name: String)

  companion object {
    /** Valid secret names. */
    val SAFE_NAME = Regex("[a-z0-9-]+")

    fun checkName(name: String): String {
      require(name.matches(SAFE_NAME)) { "Bad secret name" }
      return name
    }
  }
}

/** Keeps secrets in memory only; for tests, previews and sample mode. */
class MemorySecretStore : SecretStore {
  private val values = HashMap<String, String>()
  override val available = true

  override fun get(name: String): String? = values[SecretStore.checkName(name)]

  override fun put(name: String, value: String) {
    values[SecretStore.checkName(name)] = value
  }

  override fun remove(name: String) {
    values.remove(SecretStore.checkName(name))
  }
}

/** Where no system store exists: nothing is kept. */
object NoSecretStore : SecretStore {
  override val available = false

  override fun get(name: String): String? = null

  override fun put(name: String, value: String) = error("No secret store on this system")

  override fun remove(name: String) = Unit
}

/**
 * This device's [DeviceKey], made on first use and kept in [secrets] under [name] (Base64 of a
 * 16-byte id plus a 32-byte key). `null` when [secrets] is not [SecretStore.available]. Losing it (a
 * new OS install) makes files locked without a password unreadable.
 */
@OptIn(ExperimentalEncodingApi::class)
class SecretStoreDeviceKeys(private val secrets: SecretStore, private val name: String = "backup-key") :
  DeviceKeys {
  private val lock = Mutex()
  private var cached: DeviceKey? = null

  override suspend fun get(): DeviceKey? =
    lock.withLock {
      cached ?: load()?.also { cached = it }
    }

  private fun load(): DeviceKey? {
    if (!secrets.available) return null
    val stored =
      secrets.get(name)?.let { runCatching { Base64.decode(it.trim()) }.getOrNull() }?.takeIf {
        it.size == ID_BYTES + KEY_BYTES
      }
    if (stored == null && secrets.has(name)) return null
    val bytes =
      stored
        ?: CryptographySystem.getDefaultRandom().nextBytes(ID_BYTES + KEY_BYTES).also {
          secrets.put(name, Base64.encode(it))
        }
    return DeviceKey(bytes.copyOfRange(0, ID_BYTES), bytes.copyOfRange(ID_BYTES, bytes.size))
  }

  private companion object {
    const val ID_BYTES = 16
    const val KEY_BYTES = 32
  }
}
