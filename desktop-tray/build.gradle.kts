plugins {
  alias(libs.plugins.kotlin.jvm)
  alias(libs.plugins.compose.multiplatform)
  alias(libs.plugins.compose.compiler)
  `maven-publish`
}

kotlin {
  jvmToolchain(21)
}

java {
  withSourcesJar()
}

dependencies {
  api(project(":desktop-window"))
  api(libs.jna.platform)
  api(libs.kotlinx.coroutines.core)
  // DialogWindow and the other desktop Compose window APIs.
  implementation(compose.desktop.common)
}

publishing {
  publications {
    create<MavenPublication>("maven") {
      from(components["java"])
    }
  }
}
