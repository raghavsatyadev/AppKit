import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.plugin.KotlinPlatformType

plugins {
  alias(libs.plugins.kotlin.multiplatform)
  alias(libs.plugins.kotlin.multiplatform.library)
  `maven-publish`
}

kotlin {
  jvmToolchain(21)

  android {
    namespace = "io.github.raghavsatyadev.appkit.database"
    compileSdk { version = release(37) { minorApiLevel = 2 } }
    minSdk = libs.versions.minSdk.get().toInt()
    compilerOptions { jvmTarget.set(JvmTarget.JVM_21) }
  }

  jvm {
    compilerOptions { jvmTarget.set(JvmTarget.JVM_21) }
  }

  // jvmCommonMain: the driver, shared by Android and desktop; each adds its own key store.
  @OptIn(ExperimentalKotlinGradlePluginApi::class)
  applyDefaultHierarchyTemplate {
    common {
      group("jvmCommon") {
        withJvm()
        withCompilations { it.platformType == KotlinPlatformType.androidJvm }
      }
    }
  }

  sourceSets {
    commonMain.dependencies {
      api(libs.room.sqlite.mp)
      implementation(libs.sealite)
    }
    jvmMain.dependencies {
      // DPAPI (Crypt32Util) for DpapiDatabaseKeyStore.
      implementation(libs.jna.platform)
      // D-Bus Secret Service for SecretServiceDatabaseKeyStore on Linux.
      implementation(libs.dbus.java.core)
      implementation(libs.dbus.java.transport.native.unixsocket)
    }
  }
}
