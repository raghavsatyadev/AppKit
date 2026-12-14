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
    namespace = "io.github.raghavsatyadev.appkit.theme.ui"
    compileSdk { version = release(37) { minorApiLevel = 2 } }
    minSdk = libs.versions.minSdk.get().toInt()
    compilerOptions { jvmTarget.set(JvmTarget.JVM_21) }
    androidResources { enable = true }
  }

  jvm {
    compilerOptions { jvmTarget.set(JvmTarget.JVM_21) }
  }

  iosArm64()
  iosSimulatorArm64()

  jvmToolchain(21)

  sourceSets {
    commonMain.dependencies {
      api(project(":theme-reveal"))
      api(libs.compose.runtime)
      implementation(libs.compose.foundation)
      implementation(libs.compose.animation)
      api(libs.compose.ui)
      api(libs.compose.material3)
      implementation(libs.compose.components.resources)
      implementation(libs.compose.ui.tooling.preview)
    }
  }
}

compose.resources {
  packageOfResClass = "io.github.raghavsatyadev.appkit.theme.resources"
  publicResClass = false
}
