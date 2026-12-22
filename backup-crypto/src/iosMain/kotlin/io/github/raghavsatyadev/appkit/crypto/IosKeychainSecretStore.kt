@file:OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)

package io.github.raghavsatyadev.appkit.crypto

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
import platform.Foundation.create
import platform.Security.SecItemAdd
import platform.Security.SecItemCopyMatching
import platform.Security.SecItemDelete
import platform.Security.errSecItemNotFound
import platform.Security.errSecSuccess
import platform.Security.kSecAttrAccessible
import platform.Security.kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly
import platform.Security.kSecAttrAccount
import platform.Security.kSecAttrService
import platform.Security.kSecClass
import platform.Security.kSecClassGenericPassword
import platform.Security.kSecMatchLimit
import platform.Security.kSecMatchLimitOne
import platform.Security.kSecReturnData
import platform.Security.kSecValueData
import platform.posix.memcpy

/**
 * Secrets in the iOS Keychain under [service] (the app's id), one generic password each, kept on
 * this device only (never synced or restored to another phone). Deleting the app can lose them.
 */
class IosKeychainSecretStore(private val service: String) : SecretStore {
  override val available = true

  override fun has(name: String): Boolean {
    val query = query(SecretStore.checkName(name))
    CFDictionaryAddValue(query, kSecMatchLimit, kSecMatchLimitOne)
    val status = SecItemCopyMatching(query, null)
    CFRelease(query)
    // A locked keychain is not a missing item.
    return status != errSecItemNotFound
  }

  override fun get(name: String): String? = memScoped {
    val query = query(SecretStore.checkName(name))
    CFDictionaryAddValue(query, kSecReturnData, kCFBooleanTrue)
    CFDictionaryAddValue(query, kSecMatchLimit, kSecMatchLimitOne)
    val result = alloc<CFTypeRefVar>()
    val status = SecItemCopyMatching(query, result.ptr)
    CFRelease(query)
    if (status != errSecSuccess) return null
    (CFBridgingRelease(result.value) as? NSData)?.toByteArray()?.decodeToString()
  }

  override fun put(name: String, value: String) {
    remove(name)
    val query = query(SecretStore.checkName(name))
    val data = CFBridgingRetain(value.encodeToByteArray().toNSData())
    CFDictionaryAddValue(query, kSecValueData, data)
    CFDictionaryAddValue(query, kSecAttrAccessible, kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly)
    val status = SecItemAdd(query, null)
    CFRelease(data)
    CFRelease(query)
    check(status == errSecSuccess) { "The Keychain did not save the secret ($status)" }
  }

  override fun remove(name: String) {
    val query = query(SecretStore.checkName(name))
    SecItemDelete(query)
    CFRelease(query)
  }

  private fun query(account: String): CFMutableDictionaryRef? {
    val query =
      CFDictionaryCreateMutable(null, 0, kCFTypeDictionaryKeyCallBacks.ptr, kCFTypeDictionaryValueCallBacks.ptr)
    CFDictionaryAddValue(query, kSecClass, kSecClassGenericPassword)
    val serviceRef = CFBridgingRetain(service)
    val accountRef = CFBridgingRetain(account)
    CFDictionaryAddValue(query, kSecAttrService, serviceRef)
    CFDictionaryAddValue(query, kSecAttrAccount, accountRef)
    CFRelease(serviceRef)
    CFRelease(accountRef)
    return query
  }
}

private fun ByteArray.toNSData(): NSData =
  if (isEmpty()) NSData() else usePinned { NSData.create(bytes = it.addressOf(0), length = size.toULong()) }

private fun NSData.toByteArray(): ByteArray {
  val size = length.toInt()
  if (size == 0) return ByteArray(0)
  return ByteArray(size).apply { usePinned { memcpy(it.addressOf(0), bytes, length) } }
}
