import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
  alias(libs.plugins.kotlin.multiplatform)
  alias(libs.plugins.kotlin.multiplatform.library)
  `maven-publish`
}

// Android-only helpers for Macrobenchmark / Baseline Profile modules (com.android.test).
kotlin {
  jvmToolchain(21)

  android {
    namespace = "io.github.raghavsatyadev.appkit.benchmark"
    compileSdk { version = release(37) { minorApiLevel = 2 } }
    minSdk = libs.versions.minSdk.get().toInt()
    compilerOptions { jvmTarget.set(JvmTarget.JVM_21) }
  }

  sourceSets {
    androidMain.dependencies {
      api(libs.androidx.benchmark.macro.junit4)
      api(libs.androidx.uiautomator)
      // InstrumentationRegistry (androidx.test:monitor).
      api(libs.androidx.runner)
    }
  }
}
