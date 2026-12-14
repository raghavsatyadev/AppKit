import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
  alias(libs.plugins.kotlin.multiplatform)
  alias(libs.plugins.kotlin.multiplatform.library)
  alias(libs.plugins.compose.multiplatform)
  alias(libs.plugins.compose.compiler)
  `maven-publish`
}

kotlin {
  android {
    namespace = "io.github.raghavsatyadev.appkit.theme.reveal"
    compileSdk { version = release(37) { minorApiLevel = 2 } }
    minSdk = libs.versions.minSdk.get().toInt()
    compilerOptions { jvmTarget.set(JvmTarget.JVM_21) }

  }

  jvm {
    compilerOptions { jvmTarget.set(JvmTarget.JVM_21) }
  }

  iosArm64()
  iosSimulatorArm64()

  jvmToolchain(21)

  sourceSets {
    commonMain.dependencies {
      api(libs.compose.runtime)
      implementation(libs.compose.foundation)
      api(libs.compose.ui)
    }
    androidMain.dependencies {
      implementation(libs.androidx.activity.compose)
    }
  }
}
