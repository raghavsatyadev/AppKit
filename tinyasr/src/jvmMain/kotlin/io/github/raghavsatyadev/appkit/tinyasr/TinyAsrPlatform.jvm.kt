package io.github.raghavsatyadev.appkit.tinyasr

import io.github.raghavsatyadev.appkit.tinyasr.internal.isWindowsX64

internal actual val platformIsSupported: Boolean = isWindowsX64

internal actual val platformDefaultThreads: Int =
  (Runtime.getRuntime().availableProcessors() / 2).coerceIn(1, 4)
