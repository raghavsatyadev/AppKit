package io.github.raghavsatyadev.appkit.diagnostics

/** Runs [block] while holding a process-wide reentrant lock for mutable diagnostics state. */
internal expect fun <T> withDiagnosticsLock(block: () -> T): T
