import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi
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
    namespace = "io.github.raghavsatyadev.appkit.nav"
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

  @OptIn(ExperimentalKotlinGradlePluginApi::class)
  applyDefaultHierarchyTemplate {
    common {
      group("nonAndroid") {
        withJvm()
        withIos()
      }
    }
  }

  sourceSets {
    commonMain.dependencies {
      api(project(":ui-motion"))
      api(libs.navigationevent.compose)
      api(libs.kotlinx.serialization.json)
      api(libs.compose.runtime)
      api(libs.compose.animation)
      implementation(libs.compose.foundation)
      api(libs.compose.ui)
    }

    androidMain.dependencies {
      api(libs.androidx.navigation.compose)
    }

    val nonAndroidMain by getting {
      dependencies {
        api(libs.navigation.compose.mp)
      }
    }
  }
}
