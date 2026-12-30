# Keep JNI bridge class and native methods for TinyASR release builds.
-keep class io.github.raghavsatyadev.appkit.tinyasr.internal.TinyAsrNative {
    native <methods>;
}
