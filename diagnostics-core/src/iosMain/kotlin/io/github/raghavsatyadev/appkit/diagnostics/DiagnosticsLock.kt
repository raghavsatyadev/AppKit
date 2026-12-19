package io.github.raghavsatyadev.appkit.diagnostics

import platform.Foundation.NSRecursiveLock

private val diagnosticsLock = NSRecursiveLock()

internal actual fun <T> withDiagnosticsLock(block: () -> T): T {
  diagnosticsLock.lock()
  return try {
    block()
  } finally {
    diagnosticsLock.unlock()
  }
}
