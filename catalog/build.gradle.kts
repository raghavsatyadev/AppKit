// Publishes gradle/libs.versions.toml as com.github.raghavsatyadev.AppKit:catalog so apps share one
// set of versions:
//
//   dependencyResolutionManagement {
//     versionCatalogs { create("appkit") { from("com.github.raghavsatyadev.AppKit:catalog:0.2.29") } }
//   }
//
// To check every third-party library for upgrades in Android Studio, add this to an Android app
// module (keep it commented out in real builds):
//   // debugImplementation(libs.bundles.update.libs)
plugins {
  id("version-catalog")
  id("maven-publish")
}

catalog {
  versionCatalog {
    from(files("../gradle/libs.versions.toml"))
  }
}

publishing {
  publications {
    create<MavenPublication>("maven") {
      artifactId = "catalog"
      from(components["versionCatalog"])
    }
  }
}
