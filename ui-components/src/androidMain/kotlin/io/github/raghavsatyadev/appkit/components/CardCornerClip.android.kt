package io.github.raghavsatyadev.appkit.components

import android.os.Build

internal actual val needsCardCornerClipFallback: Boolean =
  Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU
