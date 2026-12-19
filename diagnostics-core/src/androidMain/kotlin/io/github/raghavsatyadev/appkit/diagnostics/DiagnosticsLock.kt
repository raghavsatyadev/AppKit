package io.github.raghavsatyadev.appkit.diagnostics

private val diagnosticsMonitor = Any()

internal actual fun <T> withDiagnosticsLock(block: () -> T): T =
  synchronized(diagnosticsMonitor, block)
