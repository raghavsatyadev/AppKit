import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
  alias(libs.plugins.kotlin.multiplatform)
  alias(libs.plugins.kotlin.multiplatform.library)
  `maven-publish`
}

kotlin {
  jvmToolchain(21)

  android {
    namespace = "io.github.raghavsatyadev.appkit.crypto"
    compileSdk { version = release(37) { minorApiLevel = 2 } }
    minSdk = libs.versions.minSdk.get().toInt()
    compilerOptions { jvmTarget.set(JvmTarget.JVM_21) }
  }

  jvm {
    compilerOptions { jvmTarget.set(JvmTarget.JVM_21) }
  }

  iosArm64()
  iosSimulatorArm64()

  sourceSets {
    commonMain.dependencies {
      implementation(libs.cryptography.core)
      implementation(libs.kotlinx.coroutines.core)
    }
    androidMain.dependencies {
      implementation(libs.cryptography.provider.jdk)
    }
    jvmMain.dependencies {
      implementation(libs.cryptography.provider.jdk)
      // DPAPI (Crypt32Util) for DpapiSecretStore.
      implementation(libs.jna.platform)
    }
    iosMain.dependencies {
      implementation(libs.cryptography.provider.optimal)
    }
    commonTest.dependencies {
      implementation(libs.kotlin.test)
    }
  }
}
