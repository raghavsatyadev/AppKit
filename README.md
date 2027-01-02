<p align="center">
  <img src="docs/images/logo.png" width="104" alt="AppKit logo">
</p>

<h1 align="center">AppKit</h1>

<p align="center">
  Shared Kotlin Multiplatform and Compose Multiplatform modules, plus one Gradle version catalog, built for my Android, desktop and iOS apps.
</p>

<p align="center">
  <img src="https://img.shields.io/badge/release-0.2.49-1b6b46?style=flat-square" alt="Release 0.2.49">
  <img src="https://img.shields.io/badge/targets-Android%20%7C%20JVM%20%7C%20iOS%20%7C%20Linux-3b4cca?style=flat-square" alt="Targets: Android, JVM, iOS, Linux">
  <img src="https://img.shields.io/badge/license-MIT-d97706?style=flat-square" alt="MIT license">
</p>

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/images/module-overview-dark.svg">
    <source media="(prefers-color-scheme: light)" srcset="docs/images/module-overview-light.svg">
    <img src="docs/images/module-overview-light.svg" width="92%" alt="AppKit 0.2.29 module overview diagram showing 20 library modules and the shared Gradle version catalog">
  </picture>
</p>

<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/images/theme-home-dark.jpg">
    <source media="(prefers-color-scheme: light)" srcset="docs/images/theme-home-light.jpg">
    <img src="docs/images/theme-home-light.jpg" width="23%" alt="ReleaseDeck home screen with AppKit theme toggle button and Google Sans Flex typography">
  </picture>
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/images/update-screen-dark.jpg">
    <source media="(prefers-color-scheme: light)" srcset="docs/images/update-screen-light.jpg">
    <img src="docs/images/update-screen-light.jpg" width="23%" alt="ReleaseDeck update screen showing version comparison, checksum verification note and release notes">
  </picture>
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/images/settings-theme-dark.jpg">
    <source media="(prefers-color-scheme: light)" srcset="docs/images/settings-theme-light.jpg">
    <img src="docs/images/settings-theme-light.jpg" width="23%" alt="ReleaseDeck Settings showing the AppKit tonal Light and Dark theme switch row">
  </picture>
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/images/diagnostics-settings-dark.jpg">
    <source media="(prefers-color-scheme: light)" srcset="docs/images/diagnostics-settings-light.jpg">
    <img src="docs/images/diagnostics-settings-light.jpg" width="23%" alt="SCUS Settings showing the AppKit theme switch row and opt-in Diagnostics and Logs section">
  </picture>
</p>

<p align="center">
  <sub>AppKit modules running inside ReleaseDeck and SCUS (light and dark follow your GitHub theme).</sub>
</p>

## Install

### Install with an AI agent (recommended)

```text
Inspect https://github.com/raghavsatyadev/AppKit before changing my build.
Review the modules, Maven coordinates and version catalog at tag 0.2.49, check that
Play builds do not include updater-android-installer, report every file you plan to
edit, and wait for my approval before adding repositories or dependencies.
```

### Manual install

Add JitPack in `settings.gradle.kts`, attach the shared catalog if you want aligned dependency versions, and pick only the modules you need:

```kotlin
// settings.gradle.kts
dependencyResolutionManagement {
  repositories {
    maven("https://jitpack.io")
  }
  versionCatalogs {
    create("appkit") {
      from("com.github.raghavsatyadev.AppKit:catalog:0.2.49")
    }
  }
}
```

```kotlin
// build.gradle.kts (module)
commonMain.dependencies {
  implementation(appkit.bundles.appkit.theme)
  implementation(appkit.appkit.ui.components)
  implementation(appkit.appkit.diagnostics.core)
}
```

You can also skip the catalog and add individual Maven coordinates directly:

```kotlin
commonMain.dependencies {
  implementation("com.github.raghavsatyadev.AppKit:theme-ui:0.2.49")
  implementation("com.github.raghavsatyadev.AppKit:ui-components:0.2.49")
}
```

Available bundles in `catalog`: `appkit-diagnostics`, `appkit-theme`, `appkit-ui`, `appkit-energy`, `appkit-updater-play-clean` (Google Play builds, no APK installer), `appkit-updater-git` (adds `updater-android-installer` for GitHub Releases builds), `appkit-desktop`, `compose-mp`, `koin-mp`, `lifecycle-mp`, `navigation`, `navigation-mp`, `room-mp`, `ktor-client`, `coil-mp`, `kotlin`, `benchmark`, `test` and `androidTest`.

To highlight outdated third-party dependencies in Android Studio, uncomment `update-libs` inside an Android app module and comment it out again before a real build:

```kotlin
dependencies {
  // debugImplementation(appkit.bundles.update.libs)
}
```

For local development against an unpublished checkout, run `./gradlew publishToMavenLocal` and add `mavenLocal()` to the consumer's repositories.

## Modules

23 library modules plus `:catalog` (24 Gradle subprojects). Targets are Android, JVM desktop and iOS (arm64 and simulator) unless noted.

| Module | What it does |
| --- | --- |
| `diagnostics-core` | Opt-in, local-only crash and log capture with mutex locking. Redacts personal data (paths, tokens, IPs, emails) and builds a prefilled GitHub issue URL within a 4,800-character limit. Coroutines only. |
| `diagnostics-ui` | Settings switch and report section (`DiagnosticsSettingsSection`), flat dialog (`DiagnosticsDialog` without a nested card), top-bar button (`DiagnosticsButton`) and `DiagnosticsHost` (delays the consent prompt by 1,500 ms so setup guides stay uncovered). |
| `theme-reveal` | Light and dark modes only (`AppThemeMode`, coercing legacy `"SYSTEM"` or `"follow_system"` values), a 36 dp soft-edged circular theme reveal from the tapped button, and matching system bars. No Material dependency. |
| `theme-ui` | Material 3 Expressive theme with bundled Google Sans Flex typography, brand color schemes, contrast helpers, `AppGradientPalette` (20 gradients, 10 of them iridescent opals, with a text-safe backdrop brush), `ExpressiveThemeToggleButton` and tonal `ExpressiveThemeSwitchRow`. |
| `energy-core` | AI-Era Borealis color schemes (`energyDarkColorScheme`, `energyLightColorScheme`), 7 `EnergyHue` presets, reduced-motion aware `EnergyMotionSpecs`, deterministic `EnergyClock` and multiplatform AGSL/Skia shader uniforms (`EnergyShader`). |
| `energy-widgets` | Borealis AI-Era glass controls and surfaces (`EnergyScaffold`, `StageLight`, `GlassPanel`, `EnergyFloatingDock`, `EnergyNavRail`, `EnergyDialog`, `EnergySheet`, `EnergyButton`, `EnergyVolumetricOrb`, `EnergySwitch`, `EnergyCheckbox`, `EnergyRadio`, `EnergySlider`, `EnergyChip`, `EnergySegmentedRow`, `EnergyTextField`, `EnergyBadge`, `EnergyThemeToggleButton`, `EnergyThemeSwitchRow`). |
| `ui-motion` | Motion tokens (`AppMotion`), reduced-motion support, count-up numbers, delayed loading, stagger, `FlyToTarget` (a token that arcs from a source into a target), `LiquidRipple` and `LuminousEnergy`. No Material dependency. |
| `ui-components` | Shared widgets: `FloatingTabBar`, `OverflowMenu` (radio choices, dividers and badge), `AboutSection`, `RelatedAppsSection`, `CelebrationOverlay`, `StatusPill`, `IconTooltip`, `PrivacyPolicyLink`, `PreviewHost`, `OnboardingScaffold`, `DragToSelect`, `ExpressiveScrollBar`, `SegmentedItemShape`, `ShelfPager` (tilting card pager) and `PlayfulMotionSampleScreen`. |
| `ui-nav` | Pure Compose Navigation (`2.10.2`) helpers: shared-axis, fade-through and zero-hack container-transform transitions (`AppNavTransitions`, `Modifier.sharedContainer`, `LocalNavAnimatedVisibilityScope`), `selectTopLevelTab`, RFC-3986 `serializableNavType<T>()` and in-screen predictive back (`rememberPredictiveBack`). |
| `onboarding` | First-run flows with 8 step types (`ChoiceStep`, `SetupStep`, `WalkthroughStep`, `TextInputStep`, `TaskStep`, `PermissionStep`, `CustomStep`, `ReadyStep`), phone/desktop/watch scaffolds, graphic/video/interactive media, system Back handling, saveable state and in-memory-only `secrets`. |
| `updater-core` | Zero-HTTP-library GitHub Releases client with HTTPS checks, partial download resume, SHA-256 verification, `NoOpAppUpdates` for Play/iOS builds, and ABI-aware APK selection with universal fallback. |
| `updater-ui` | Update prompt and progress dialog (`UpdateDialog`) with formatted Markdown release notes and clickable links. |
| `updater-android-installer` | Android only, for builds shipped outside Google Play. Installs downloaded or local APKs (`installLocalApk`) via `PackageInstaller` with `ACTION_VIEW` fallback, does not re-prompt after user decline, and declares no `REQUEST_INSTALL_PACKAGES` permission in the library manifest. |
| `settings-transfer` | JSON export/import envelope (`$schema`, `schemaVersion`, `app`) and `AgentSettingsFolder` polling for `settings-import.json` and on-demand `settings-export.request` (temporary `settings.current.json` deleted after use). |
| `desktop-window` | JVM only. Custom frameless `AppWindowFrame` and `TitleBar`, native Windows caption hit-testing and theme, animated `WindowMotion`, fractional-DPI edge fix, single-instance lock, start-at-sign-in, sleep blocker, process priority and startup logging. |
| `desktop-tray` | JVM only. Windows and macOS system tray icon with dark app mode and a Compose `TrayFlyoutWindow`. |
| `lan-discovery` | DNS-SD discovery and announcing on the local network (`LanDiscovery`/`LanAnnouncer` on desktop, `NsdDiscovery`/`NsdAnnouncer` on Android), preferring private IPv4 addresses. |
| `backup-crypto` | AES-256-GCM backup encryption (`BackupCrypto`) and `SecretStore` implementations backed by Android Keystore, Windows DPAPI and macOS/iOS Keychain. |
| `encrypted-database` | Android, JVM (Windows, macOS, Linux) and iOS. Room driver encrypting database files via SQLCipher through [Sealite](https://github.com/pasichDev/Sealite), with keys in Android Keystore, Windows DPAPI, macOS/iOS Keychain or Linux Secret Service over D-Bus, plus verified plain-database migration. |
| `tinyasr` | On-device multilingual speech recognition and language detection runtime with downloadable model packs (Android and JVM desktop; stubbed cleanly on iOS). |
| `core-utils` | Non-UI helpers: `Resource` flows, `DispatcherProvider`, UTC dates and relative times, CSV formatting, `decodeOrNull` and validators. |
| `sample-mode` | Demo data mode for screenshots and store listings: `SampleMode`, `InMemorySampleMode`, `NoSampleMode`, `SampleModeBanner`, `SampleModeEntry` card (for sign-in, onboarding or empty screens) and `AndroidSampleMode.restarting`. |
| `benchmark-support` | Android only. Macrobenchmark and Baseline Profile helpers (`BenchmarkEnvironment` and `grantPermissions`) for `com.android.test` modules. |
| `catalog` | Published Gradle version catalog containing `gradle/libs.versions.toml`: shared versions, all 23 AppKit library modules, shared bundles and `update-libs`. |

## Privacy & Play Safety

Diagnostics are off by default and stay on the device until the user opens a GitHub issue themselves. Log redaction strips paths, tokens, IPs and emails before any report is generated.

No library manifest declares `REQUEST_INSTALL_PACKAGES` or `REQUEST_DELETE_PACKAGES`. Google Play builds use `appkit-updater-play-clean` (with `NoOpAppUpdates`); only Dev and GitHub Releases builds add `updater-android-installer`.

Onboarding `secrets` stay in memory only and are excluded from saved state and `toString()`. `encrypted-database` keeps keys in the OS key store instead of code, preferences or logs.

## Apps Using AppKit

Used by 15 repos: 12 on `0.2.27` (BulkYoutubeSearch, CameraButton, CashbackPicker, DashLink, GrammarFix, JobFinder, OpenEQ, PhoneBackup, ReleaseDeck, SCUS, TVFreedom and WardenPlus) and 3 on `0.2.21` (AndroidWorld, OpenPlayer and adb-menu).

## Releases

The current version is `0.2.49`.

| Version | Changes |
| --- | --- |
| `0.2.49` | Replaced `ui-nav3` with pure Compose Navigation `ui-nav` (`navigation-compose:2.10.2` on Android, `2.10.0` on Desktop/iOS); added macOS and iOS Keychain targets to `encrypted-database`; hardened Borealis accessibility semantics, `>= 48dp` touch targets, `>= 3:1` control borders, `IconTooltip` parent-data preservation, weighted `EnergyDialog` scrolling, `EnergyTextField` label focus/unmerged trailing icons, and landscape cutout insets. |
| `0.2.29` | `FlyToTarget` scales its flight timeout with the system animator duration scale, so tokens no longer snap mid-flight at 2x; `ShelfPageIndicator` gains a `pageDescription` parameter (default `"1 / 4"`, no English text) and interactive dots have 48dp touch targets.
| `0.2.28` | Playful motion: `FlyToTarget` in `ui-motion`; `ShelfPager`, `ShelfPageIndicator` and `PlayfulMotionSampleScreen` in `ui-components`. |
| `0.2.27` | Updater picks the APK matching the device ABI, falling back to a universal APK. Custom asset selectors remain unchanged. |
| `0.2.26` | Shorter license headers. No code change. |
| `0.2.25` | All of AppKit is MIT, including the seven `ui-components` files from PixelPlayerOSS (previously marked GPL-3.0-or-later in `0.2.24`). |
| `0.2.24` | Temporary license notice marking seven `ui-components` files (drag-to-select, scroll bar, segmented item shapes) as GPL-3.0-or-later; resolved to MIT in `0.2.25`. |
| `0.2.23` | AppKit relicensed under MIT; removed `SettingsFuzzySearchEngine` and `StreamingBackupCrypto`. |
| `0.2.22` | `encrypted-database` stores Linux keys in the Secret Service keyring over D-Bus. |
| `0.2.21` | Updater: cancelling the Android install prompt no longer asks again. |
| `0.2.20` | `ui-nav3` predictive back follows the finger again; library upgrades and bug fixes. |
| `0.2.19` | Hardened DPAPI key migration, WAL/parent directory handling, desktop diagnostics move and agent settings polling. |
| `0.2.18` | Desktop diagnostics stores consent and logs in `%LOCALAPPDATA%\<id>-data\diagnostics` so updates do not reset them. |
| `0.2.17` | `encrypted-database` adds Windows desktop support with a DPAPI-sealed key. |
| `0.2.16` | New `encrypted-database` module: encrypted Room driver for Android with plain-database migration. |
| `0.2.15` | `settings-transfer` writes `settings.current.json` only on request, deletes it afterwards and removes processed import files. |
| `0.2.14` | Bug fixes in diagnostics locking and redaction, onboarding, updater, desktop tray/window and accessibility. |
| `0.2.13` | Diagnostics delays the consent prompt while a setup guide is shown, with simpler wording. |
| `0.2.12` | Onboarding drops the Pending badge, makes status labels translatable and removes default check marks on summary rows. |
| `0.2.11` | `ExpressiveThemeSwitchRow` updated to a tonal card with a Light/Dark segmented pill. |
| `0.2.10` | Dialogs and message cards keep a 520 dp width on wide windows instead of stretching edge to edge. |
| `0.2.9` | Onboarding: text input, permission, live task and custom steps, feature lists in walkthroughs and centered layouts without a graphic. Passwords are excluded from saved answers. |
| `0.2.8` | Onboarding: setup cards stack status below text at large font sizes. |
| `0.2.7` | Onboarding: storyboard graphic sits above the video caption; setup cards fit watch screens. |
| `0.2.6` | Onboarding: video caption replaces the subtitle instead of covering it. |
| `0.2.5` | Added `OverflowMenu` for top bars. |
| `0.2.4` | Formatted Markdown and clickable links in `UpdateDialog` release notes, plus commit-based GitHub Release changelogs. |
| `0.2.3` | Tighter `AlertDialog` horizontal margins (`usePlatformDefaultWidth = false`), updated brand assets and automated GitHub Releases. |
| `0.2.2` | Flat `DiagnosticsDialog` without a nested card inside the dialog. |
| `0.2.1` | Onboarding handles system Back and saves step and answers; badges wrap on choice and setup cards. |
| `0.2.0` | Added `onboarding`, Android Keystore `SecretStore`, `NsdAnnouncer` and local APK install. |

<details>
<summary>Build from source &amp; developer notes</summary>

Requires JDK 21. From the repository root:

```bash
./gradlew build --no-daemon -Pkotlin.compiler.execution.strategy=in-process
```

Run static catalog and invariant checks (verifies all 21 subprojects, 137 library refs, Light/Dark-only `AppThemeMode` and zero install permissions in library manifests):

```bash
python .testbench/checks/check_catalog.py
```

Key catalog versions (`gradle/libs.versions.toml`): Gradle `9.9.4`, Kotlin `2.5.0`, AGP `9.6.0-rc01`, Compose Multiplatform `1.13.0`, Nav3 MP `1.2.0`, Room3 `3.1.0-rc01`, Sealite `1.0.2`, Ktor `3.6.3`, Koin `4.3.0-Beta1`, minSdk `24`, compileSdk/targetSdk `37`.

</details>

## Credits & License

[MIT](LICENSE). Drag-to-select, scroll bar and segmented item shapes in `ui-components` come from [PixelPlayerOSS](https://github.com/PixelPlayerHQ/PixelPlayer) under MIT. Encrypted database support uses [Sealite](https://github.com/pasichDev/Sealite).

The bundled Google Sans Flex font (`theme-ui/src/commonMain/composeResources/font/gflex_variable.ttf`) is licensed under the [SIL Open Font License 1.1](https://openfontlicense.org).
