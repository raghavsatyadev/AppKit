import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// Android-only. Consumers add it to DevDebug / GitRelease only, never ProdRelease (Play).
plugins {
  alias(libs.plugins.kotlin.multiplatform)
  alias(libs.plugins.kotlin.multiplatform.library)
  `maven-publish`
}

kotlin {
  jvmToolchain(21)

  android {
    namespace = "io.github.raghavsatyadev.appkit.updater.android"
    compileSdk { version = release(37) { minorApiLevel = 2 } }
    minSdk = libs.versions.minSdk.get().toInt()
    compilerOptions { jvmTarget.set(JvmTarget.JVM_21) }
    androidResources { enable = true }
  }

  sourceSets {
    androidMain.dependencies {
      api(project(":updater-core"))
      implementation(libs.androidx.core.ktx)
    }
  }
}
