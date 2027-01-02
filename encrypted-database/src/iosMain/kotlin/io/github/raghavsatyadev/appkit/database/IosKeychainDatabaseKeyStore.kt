@file:OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)

package io.github.raghavsatyadev.appkit.database

import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.usePinned
import kotlinx.cinterop.value
import platform.CoreFoundation.CFDictionaryAddValue
import platform.CoreFoundation.CFDictionaryCreateMutable
import platform.CoreFoundation.CFMutableDictionaryRef
import platform.CoreFoundation.CFRelease
import platform.CoreFoundation.CFTypeRefVar
import platform.CoreFoundation.kCFBooleanTrue
import platform.CoreFoundation.kCFTypeDictionaryKeyCallBacks
import platform.CoreFoundation.kCFTypeDictionaryValueCallBacks
import platform.Foundation.CFBridgingRelease
import platform.Foundation.CFBridgingRetain
import platform.Foundation.NSData
import platform.Security.SecItemAdd
import platform.Security.SecItemCopyMatching
import platform.Security.SecItemDelete
import platform.Security.SecRandomCopyBytes
import platform.Security.errSecAuthFailed
import platform.Security.errSecInteractionNotAllowed
import platform.Security.errSecItemNotFound
import platform.Security.errSecSuccess
import platform.Security.errSecUserCanceled
import platform.Security.kSecAttrAccessible
import platform.Security.kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly
import platform.Security.kSecAttrAccount
import platform.Security.kSecAttrService
import platform.Security.kSecClass
import platform.Security.kSecClassGenericPassword
import platform.Security.kSecMatchLimit
import platform.Security.kSecMatchLimitOne
import platform.Security.kSecRandomDefault
import platform.Security.kSecReturnData
import platform.Security.kSecValueData

/**
 * Keeps the random 32-byte database key in the iOS Keychain under [service] and [account] with
 * `kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly`, so background tasks can open the database
 * after the device has been unlocked once since boot and the key never leaves this device via
 * iCloud Keychain or unencrypted device backups.
 */
internal class IosKeychainDatabaseKeyStore(
  private val service: String,
  private val account: String,
) : DatabaseKeyStore {

  override fun load(): ByteArray? = memScoped {
    val q = baseQuery()
    CFDictionaryAddValue(q, kSecReturnData, kCFBooleanTrue)
    CFDictionaryAddValue(q, kSecMatchLimit, kSecMatchLimitOne)
    val result = alloc<CFTypeRefVar>()
    val status = SecItemCopyMatching(q, result.ptr)
    CFRelease(q)
    when (status) {
      errSecSuccess -> {
        val bytes = (CFBridgingRelease(result.value) as? NSData)?.toKotlinByteArray()
        if (bytes != null && bytes.size == DATABASE_KEY_BYTES) {
          bytes
        } else {
          bytes?.fill(0)
          null
        }
      }
      errSecItemNotFound -> null
      errSecInteractionNotAllowed,
      errSecAuthFailed,
      errSecUserCanceled ->
        throw DatabaseKeyStoreException(
          DatabaseKeyStoreException.Reason.LOCKED,
          "iOS Keychain item is locked ($status)",
        )
      else ->
        throw DatabaseKeyStoreException(
          DatabaseKeyStoreException.Reason.UNAVAILABLE,
          "iOS Keychain query failed ($status)",
        )
    }
  }

  override fun create(): ByteArray {
    val key = generateRandomKey()
    try {
      deleteExisting()
      val q = baseQuery()
      val dataRef = CFBridgingRetain(key.toFoundationData())
      CFDictionaryAddValue(q, kSecValueData, dataRef)
      CFDictionaryAddValue(q, kSecAttrAccessible, kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly)
      val status = SecItemAdd(q, null)
      CFRelease(dataRef)
      CFRelease(q)
      if (status != errSecSuccess) {
        val reason =
          if (
            status == errSecInteractionNotAllowed ||
              status == errSecAuthFailed ||
              status == errSecUserCanceled
          ) {
            DatabaseKeyStoreException.Reason.LOCKED
          } else {
            DatabaseKeyStoreException.Reason.UNAVAILABLE
          }
        throw DatabaseKeyStoreException(
          reason,
          "iOS Keychain did not save the database key ($status)",
        )
      }
      val stored = load()
      val verified = stored != null && stored.contentEquals(key)
      stored?.fill(0)
      if (!verified) {
        throw DatabaseKeyStoreException(
          DatabaseKeyStoreException.Reason.UNAVAILABLE,
          "iOS Keychain key verification failed after write",
        )
      }
      return key
    } catch (t: Throwable) {
      key.fill(0)
      throw t
    }
  }

  private fun deleteExisting() {
    val q = baseQuery()
    SecItemDelete(q)
    CFRelease(q)
  }

  private fun generateRandomKey(): ByteArray {
    val bytes = ByteArray(DATABASE_KEY_BYTES)
    val rc =
      bytes.usePinned { pinned ->
        SecRandomCopyBytes(kSecRandomDefault, DATABASE_KEY_BYTES.toULong(), pinned.addressOf(0))
      }
    if (rc != errSecSuccess) {
      bytes.fill(0)
      throw DatabaseKeyStoreException(
        DatabaseKeyStoreException.Reason.UNAVAILABLE,
        "SecRandomCopyBytes failed ($rc)",
      )
    }
    return bytes
  }

  private fun baseQuery(): CFMutableDictionaryRef? {
    val q =
      CFDictionaryCreateMutable(
        null,
        0,
        kCFTypeDictionaryKeyCallBacks.ptr,
        kCFTypeDictionaryValueCallBacks.ptr,
      )
    CFDictionaryAddValue(q, kSecClass, kSecClassGenericPassword)
    val serviceRef = CFBridgingRetain(service)
    val accountRef = CFBridgingRetain(account)
    CFDictionaryAddValue(q, kSecAttrService, serviceRef)
    CFDictionaryAddValue(q, kSecAttrAccount, accountRef)
    CFRelease(serviceRef)
    CFRelease(accountRef)
    return q
  }
}
