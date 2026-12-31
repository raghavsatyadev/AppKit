rootProject.name = "AppKit"

pluginManagement {
  repositories {
    google()
    mavenCentral()
    gradlePluginPortal()
  }
}

dependencyResolutionManagement {
  repositoriesMode.set(RepositoriesMode.PREFER_SETTINGS)
  repositories {
    google()
    mavenCentral()
  }
}

include(":diagnostics-core")
include(":diagnostics-ui")
include(":theme-reveal")
include(":theme-ui")
include(":ui-motion")
include(":ui-components")
include(":ui-nav3")
include(":energy-core")
include(":energy-widgets")
include(":onboarding")
include(":updater-core")
include(":updater-ui")
include(":updater-android-installer")
include(":settings-transfer")
include(":desktop-window")
include(":desktop-tray")
include(":lan-discovery")
include(":backup-crypto")
include(":encrypted-database")
include(":tinyasr")
include(":core-utils")
include(":sample-mode")
include(":benchmark-support")

include(":catalog")
