package io.github.raghavsatyadev.appkit.updater

internal actual fun platformSupportedAbis(): List<String> =
  android.os.Build.SUPPORTED_ABIS?.toList().orEmpty()
