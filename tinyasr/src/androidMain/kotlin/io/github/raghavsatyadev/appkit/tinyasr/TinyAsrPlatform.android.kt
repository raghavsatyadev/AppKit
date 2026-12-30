package io.github.raghavsatyadev.appkit.tinyasr

import android.os.Build

internal actual val platformIsSupported: Boolean =
  Build.SUPPORTED_ABIS.any { it == "arm64-v8a" || it == "armeabi-v7a" || it == "x86_64" }

// Only the fast cores help: a step waits for its slowest thread.
internal actual val platformDefaultThreads: Int =
  (Runtime.getRuntime().availableProcessors() / 4).coerceIn(1, 4)
