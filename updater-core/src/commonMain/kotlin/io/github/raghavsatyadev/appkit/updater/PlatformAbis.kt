package io.github.raghavsatyadev.appkit.updater

/** The device's ABIs, most preferred first; empty where APKs are not installed. */
internal expect fun platformSupportedAbis(): List<String>
