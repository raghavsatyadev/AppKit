package io.github.raghavsatyadev.appkit.crypto

import dev.whyoleg.cryptography.CryptographyProvider

/** The platform's crypto: the JDK's on desktop and Android, CryptoKit/CommonCrypto on iOS. */
internal expect val appKitCryptoProvider: CryptographyProvider
