import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.plugin.KotlinPlatformType

plugins {
  alias(libs.plugins.kotlin.multiplatform)
  alias(libs.plugins.kotlin.multiplatform.library)
  alias(libs.plugins.kotlin.serialization)
  `maven-publish`
}

// The native libraries in src/androidMain/jniLibs and src/jvmMain/resources/native are committed
// and rebuilt by hand with native/build-native.ps1; Gradle never runs cargo.
kotlin {
  jvmToolchain(21)

  android {
    namespace = "io.github.raghavsatyadev.appkit.tinyasr"
    compileSdk { version = release(37) { minorApiLevel = 2 } }
    minSdk = libs.versions.minSdk.get().toInt()
    optimization {
      consumerKeepRules.publish = true
      consumerKeepRules.file("consumer-rules.pro")
    }
    compilerOptions { jvmTarget.set(JvmTarget.JVM_21) }
  }

  jvm {
    compilerOptions { jvmTarget.set(JvmTarget.JVM_21) }
  }

  iosArm64()
  iosSimulatorArm64()

  // jvmCommonMain: JNI declarations, engine and model downloads shared by Android and desktop.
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
      api(libs.kotlinx.coroutines.core)
      implementation(libs.kotlinx.serialization.json)
    }
  }
}
