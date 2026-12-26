plugins {
  alias(libs.plugins.kotlin.jvm)
  alias(libs.plugins.compose.multiplatform)
  alias(libs.plugins.compose.compiler)
  `maven-publish`
}

kotlin {
  jvmToolchain(21)
  compilerOptions { optIn.add("androidx.compose.material3.ExperimentalMaterial3Api") }
}

java {
  withSourcesJar()
}

dependencies {
  api(project(":theme-ui"))
  api(project(":ui-motion"))
  api(libs.jna.platform)
  api(libs.compose.runtime)
  api(libs.compose.foundation)
  api(libs.compose.ui)
  api(libs.compose.material3)
  implementation(libs.kotlinx.coroutines.core)
  // Swing main dispatcher and the desktop Compose window APIs (FrameWindowScope, WindowPlacement).
  implementation(compose.desktop.common)
}

publishing {
  publications {
    create<MavenPublication>("maven") {
      from(components["java"])
    }
  }
}
