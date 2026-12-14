package io.github.raghavsatyadev.appkit.crypto

import dev.whyoleg.cryptography.CryptographyProvider
import dev.whyoleg.cryptography.providers.jdk.JDK

internal actual val appKitCryptoProvider: CryptographyProvider
  get() = CryptographyProvider.JDK
