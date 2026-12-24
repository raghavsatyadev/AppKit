# AppKit

Shared Kotlin Multiplatform and Compose Multiplatform modules for my apps. Each module is small and
can be used on its own, so an app only pulls in what it needs.

Targets: Android, desktop (JVM) and iOS (arm64 and simulator), unless a module says otherwise.

## Modules

| Module | What it does |
| --- | --- |
| `diagnostics-core` | Opt-in, local-only crash and log capture. Redacts personal data, then opens a prefilled GitHub issue (copies the report to the clipboard if the URL is too long). Coroutines only. |
| `diagnostics-ui` | The diagnostics switch and report section for Settings (`DiagnosticsSettingsSection`), the same content in a flat dialog (`DiagnosticsDialog`, with no card inside the dialog), and `DiagnosticsButton` for a top bar. |
| `theme-reveal` | Light and dark modes (`AppThemeMode`), the circular theme reveal from the tapped button, and system bars that follow the theme. No Material dependency. |
| `theme-ui` | Material 3 Expressive theme: Google Sans Flex typography, brand colour schemes, contrast helpers, and the theme toggle button and switch row. |
| `ui-motion` | Motion tokens (`AppMotion`), reduced-motion support, count-up numbers, delayed loading, stagger and ripple effects. No Material dependency. |
| `ui-components` | Common widgets: tooltips, status pills, segmented list shapes, floating tab bar, scroll bars, drag-to-select, loading/empty/error states, confirm dialog, celebration overlay, haptics, About section, privacy link, onboarding pager and `PreviewHost`. |
| `ui-nav3` | Navigation 3 helpers: container transforms between a card and its screen, screen transitions where Back and predictive back look the same, and in-screen predictive back. |
| `onboarding` | First-run flows that do the real setup in place: text boxes, permissions, live tasks that tick off as they finish, choices, checklists, feature lists or your own content, with or without a graphic or video. Phone, desktop and watch layouts. System Back goes to the previous step, and the current step and answers survive navigation detours, configuration changes and process death. |
| `updater-core` | Checks GitHub Releases for a newer build and downloads it. |
| `updater-ui` | Update prompt and progress UI. |
| `updater-android-installer` | Installs a downloaded APK, or a local one with `installLocalApk` (silent on Android 12+ where allowed). Android only, and only for builds that ship outside Google Play. |
| `settings-transfer` | Exports and imports app settings as a file. |
| `desktop-window` | Desktop window state: size, position and restore. JVM only. |
| `desktop-tray` | Desktop system tray icon and menu. JVM only. |
| `lan-discovery` | Finds devices running the same app on the local network, and announces this one (`LanAnnouncer` on desktop, `NsdAnnouncer` on Android). |
| `backup-crypto` | Encryption helpers for backups, and `SecretStore`s backed by DPAPI, the Keychain and the Android Keystore. |
| `encrypted-database` | Android, Windows and Linux. A Room driver that keeps the database file encrypted (SQLCipher through [Sealite](https://github.com/pasichDev/Sealite)) with a key held by the Android Keystore, sealed with Windows DPAPI, or stored in the Linux Secret Service keyring over D-Bus, and moves the data of an existing plain database across. |
| `core-utils` | Helpers with no UI: `Resource` flows, `DispatcherProvider`, UTC dates and relative times, CSV formatting, JSON decode helpers and validators. |
| `sample-mode` | Demo data mode for screenshots and store listings: the `SampleMode` switch, a banner and a Settings entry, plus an Android intent-extra toggle for test runs. |
| `benchmark-support` | Android only. Macrobenchmark and Baseline Profile helpers: shell and permission grants, start-and-wait, find/click text, dismiss dialogs and settle. Add it to a `com.android.test` module. |
| `catalog` | The shared Gradle version catalog: every library and plugin version my apps use, all AppKit modules, bundles, and the `update-libs` bundle. |

## Use it

AppKit is published on JitPack. Add the repository:

```kotlin
// settings.gradle.kts
dependencyResolutionManagement {
  repositories {
    maven("https://jitpack.io")
  }
}
```

Then add the modules you need:

```kotlin
commonMain.dependencies {
  implementation("com.github.raghavsatyadev.AppKit:theme-ui:0.2.27")
  implementation("com.github.raghavsatyadev.AppKit:ui-components:0.2.27")
}
```

For local work, run `./gradlew publishToMavenLocal` and add `mavenLocal()` to the app's repositories.

### Shared version catalog

`catalog` publishes `gradle/libs.versions.toml`, so every app can take the same versions from one
place:

```kotlin
// settings.gradle.kts
dependencyResolutionManagement {
  versionCatalogs {
    create("appkit") {
      from("com.github.raghavsatyadev.AppKit:catalog:0.2.27")
    }
  }
}
```

Then use it like any catalog:

```kotlin
commonMain.dependencies {
  implementation(appkit.bundles.appkit.theme)
  implementation(appkit.bundles.compose.mp)
  implementation(appkit.appkit.diagnostics.core)
}
```

Useful bundles: `appkit-diagnostics`, `appkit-theme`, `appkit-ui`, `appkit-updater-play-clean`
(Play builds), `appkit-updater-git` (adds the APK installer for GitHub builds), `appkit-desktop`,
`compose-mp`, `koin-mp`, `lifecycle-mp`, `navigation-mp`, `room-mp`, `ktor-client`, `coil-mp`,
`kotlin`, `benchmark`, `test` and `androidTest`.

To check every third-party library for upgrades, the `update-libs` bundle lists them all. Uncomment
this line in an Android app module and Android Studio highlights each newer version in the catalog;
comment it out again before a real build:

```kotlin
dependencies {
  // debugImplementation(libs.bundles.update.libs)   // or appkit.bundles.update.libs with the shared catalog
}
```

## Releases

The current version is `0.2.27`.

| Version | Changes |
| --- | --- |
| `0.2.27` | The updater picks the APK for the device's ABI, else a universal APK. Apps with their own asset selector are unchanged. |
| `0.2.26` | Shorter licence headers. No code change. |
| `0.2.25` | All of AppKit is MIT, including the seven files that were GPL-3.0-or-later. |
| `0.2.24` | Licence notice corrected: seven files in `ui-components` (drag to select, scroll bar, segmented item shapes) are GPL-3.0-or-later, not MIT. |
| `0.2.23` | AppKit is now MIT licensed. Removed `SettingsFuzzySearchEngine` and `StreamingBackupCrypto`, which came from GPL-3 code. |
| `0.2.10` | Dialogs and message cards keep their 520 dp width on wide windows instead of stretching from edge to edge. |
| `0.2.9` | Onboarding: new text input, permission, live task and custom steps, feature lists in walkthroughs, and a centred layout for steps without a graphic. Passwords typed into a step are never saved with the answers. |
| `0.2.8` | Onboarding: setup cards stack the status under the text at large font sizes, so words no longer break. |
| `0.2.7` | Onboarding: the storyboard graphic sits above the video caption instead of behind it, and setup cards stay readable on a watch. |
| `0.2.6` | Onboarding: a video caption no longer covers the storyboard subtitle. |
| `0.2.5` | `OverflowMenu`: the shared three-dot menu that ends a top bar. |
| `0.2.4` | Formatted Markdown and clickable links in `UpdateDialog` release notes, plus commit-based GitHub Release changelogs. |
| `0.2.3` | Tighter `AlertDialog` horizontal margins (`usePlatformDefaultWidth = false`), updated brand assets, and automated GitHub Releases. |
| `0.2.2` | Flat `DiagnosticsDialog`, without a card nested inside the dialog. |
| `0.2.1` | Onboarding handles system Back and saves its step and answers. Badges wrap on choice and setup cards. |
| `0.2.0` | New `onboarding` module, Android Keystore `SecretStore`, `NsdAnnouncer` and local APK install. |

## Diagnostics and privacy

Diagnostics are off until the user turns them on. Nothing is sent anywhere by the library: logs stay
on the device, and a report is only shared when the user opens the GitHub issue themselves.

## Build

JDK 21. From the repo root:

```bash
./gradlew build --no-daemon -Pkotlin.compiler.execution.strategy=in-process
```

## License

[MIT](LICENSE). Drag to select, the scroll bar and the segmented item shapes in `ui-components` come from [PixelPlayerOSS](https://github.com/PixelPlayerHQ/PixelPlayer) and are used under MIT.

The bundled Google Sans Flex font keeps its own licence, the SIL Open Font License 1.1.
