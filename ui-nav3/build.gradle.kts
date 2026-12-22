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
    namespace = "io.github.raghavsatyadev.appkit.nav3"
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
      api(project(":ui-motion"))
      api(libs.navigation3.ui.mp)
      api(libs.compose.runtime)
      implementation(libs.compose.animation)
      implementation(libs.compose.foundation)
      api(libs.compose.ui)
    }

    androidMain.dependencies {
      api(libs.navigation3.runtime)
      api(libs.navigation3.ui)
      api(libs.androidx.compose.animation)
      api(libs.androidx.compose.foundation)
      api(libs.androidx.compose.ui)
    }
  }
}
