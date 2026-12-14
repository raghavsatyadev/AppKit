package io.github.raghavsatyadev.appkit.crypto

import dev.whyoleg.cryptography.CryptographyProvider

/** CryptoKit for AES-GCM and CommonCrypto for PBKDF2, through the "optimal" provider. */
internal actual val appKitCryptoProvider: CryptographyProvider
  get() = CryptographyProvider.Default
