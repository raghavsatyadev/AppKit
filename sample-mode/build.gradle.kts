import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
  alias(libs.plugins.kotlin.multiplatform)
  alias(libs.plugins.kotlin.multiplatform.library)
  alias(libs.plugins.compose.multiplatform)
  alias(libs.plugins.compose.compiler)
  `maven-publish`
}

kotlin {
  jvmToolchain(21)

  android {
    namespace = "io.github.raghavsatyadev.appkit.sample"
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
      api(project(":energy-widgets"))
      api(libs.kotlinx.coroutines.core)
      api(libs.compose.runtime)
      implementation(libs.compose.foundation)
      implementation(libs.compose.ui)
      implementation(libs.compose.material3)
      implementation(libs.compose.ui.tooling.preview)
    }
  }
}
