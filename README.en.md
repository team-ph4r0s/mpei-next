<div align="center">

<img src=".github/media/logo.png" width="112" height="112" alt="MPEI.Hub Logo" />

# MPEI.Hub

**Version 1.2.0** · Compose Multiplatform (Android and iOS)

[Русский](README.md) | English

[Features](#features) · [Privacy and Security](#privacy-and-security) · [Architecture and Stack](#architecture-and-technology-stack) · [Build and Tests](#building-and-testing) · [Documentation](docs/)

</div>

---

> [!NOTE]
> **MPEI.Hub** (МЭИ.Хаб) is an independent, open-source application for students and faculty of NRU "MPEI", based on the codebase of the original **MpeiX** project (created by Anton Kolomeytsev, `@tonykolomeytsev`).

## Identifiers

| Parameter | Value |
|---|---|
| Repository | `team-ph4r0s/mpei-next` |
| Version | `1.2.0` (build code `120`) |
| Android `applicationId` (release) | `ru.mpei.hub` |
| Android `applicationId` (debug / qa) | `ru.mpei.hub.dev` |
| iOS Bundle ID | `ru.mpei.hub` |
| Minimum OS versions | Android 8.0 (`minSdk 26`, `targetSdk 36`), iOS 15.0 |
| Distribution | GitHub Releases (signed Android APK, unsigned iOS `.ipa`), AAB ready for RuStore / Google Play |

---

## Screenshots

<div align="center">
<table>
  <tr>
    <td align="center"><img src=".github/media/store/01-dashboard.png" width="240" alt="Home screen" /></td>
    <td align="center"><img src=".github/media/store/02-schedule.png" width="240" alt="Schedule and class details" /></td>
    <td align="center"><img src=".github/media/store/03-auditoriums.png" width="240" alt="Free and occupied rooms" /></td>
  </tr>
  <tr>
    <td align="center"><img src=".github/media/store/04-bars-login.png" width="240" alt="Secure BARS sign-in" /></td>
    <td align="center"><img src=".github/media/store/05-bars-marks.png" width="240" alt="KM grades and target calculator" /></td>
    <td align="center"><img src=".github/media/store/06-bars-summary.png" width="240" alt="GPA and academic rating" /></td>
  </tr>
  <tr>
    <td align="center"><img src=".github/media/store/07-bars-attendance.png" width="240" alt="Attendance and QR check-in" /></td>
    <td align="center"><img src=".github/media/store/08-map.png" width="240" alt="Lefortovo campus map" /></td>
    <td align="center"><img src=".github/media/store/09-oled-staff.png" width="240" alt="OLED, staff workspace and RU / EN" /></td>
  </tr>
</table>
</div>

---

## Features

### Interface and Themes
* Unified **Compose Multiplatform** UI for Android and iOS.
* Three themes: **Light**, **Soft Dark**, and **OLED True Black**.
* Full RU / EN localization across shared screens (`res_strings_cmp`, 15 XML pairs) with runtime switching in Profile, zero Cyrillic in English resources, and automated `CmpLocalizationParityTest` verification.
* Tabular numerals (`tnum`) for times, dates, group numbers, and grades; WCAG 2.1 AA contrast compliance.
* Android home screen widget (Jetpack Glance) and adaptive layouts for tablets and foldable devices.

### Schedule (`ts.mpei.ru` v2)
* Direct integration with the official `https://ts.mpei.ru/api/` endpoint with no intermediary servers.
* 7-day view including Sunday; toggle between Day and Week modes.
* Teacher mode: workload summary, online class links, co-lecturers, and direct navigation to student group schedules.
* Non-destructive preview of another group's or teacher's schedule without overwriting the primary timetable.
* Live class countdown timer (`tnum`) and direct links from class details to room schedules and building free rooms.
* One-tap lecturer email copy from class details (`ts.mpei.ru`) and employee schedules with Snackbar feedback and `Copy -> Check` icon swap.
* Free and occupied auditoriums: `Free / Occupied / All` switcher, occupied room cards (subject, class type, lecturer, group/stream, occupied-until time), adjacent class chain, smart search by room, subject, lecturer surname, and group; schedule lookup for any selected auditorium.
* Schedule export to `.ics` (RFC 5545) via the system Share Sheet.
* Local caching and background change checks (WorkManager on Android, `BGTaskScheduler` on iOS), plus hardened Glance widget and notifications (loop guard, `FLAG_IMMUTABLE`, `POST_NOTIFICATIONS`, no schedule names in logs).

### Notes
* Multi-note system attached directly to academic classes with pinning (`isPinned`), interactive checklists with `done/total` (`tnum`) progress, and Dashboard / class-card sync.
* Automatic data migration from an existing Room database (`mpeix.db`).

### Offline Campus Map
* Custom Compose Multiplatform raster tile renderer (OpenStreetMap, Esri) in `:ui_map` and `:feature_map_shared`, with no `osmdroid` dependency and no paid API keys.
* **80 MB** disk LRU cache, parallel tile loading (up to 8 concurrent requests), faster retry (5 s), 1-tile border and parent-zoom prefetching (`TileLoader.prefetch`), and Lefortovo campus warmup on map open.
* Marker clustering and callouts adapted for Soft Dark and OLED True Black themes, with a building free-rooms button and `buildingOid` fallback.
* Optional on-device GPS location dot (requested only on user tap) and coordinate handoff to external navigation apps.

### MPEI BARS Ecosystem
* Native **LKS** (Student portal): compact collapsible rating header on Marks, target-grade KM calculator, credit-unit-weighted GPA summary ring, search/sort/debt/retake badges, attendance analytics, and offline snapshot timestamp.
* Proportional tab bar (`Attendance` never truncates), Key icon on the password field, and links from disciplines to lecturer schedules and discipline notes.
* Authentication with two-factor verification (2FA).
* Role switching and workspace access for `LKP`, `LKG`, `LKPOD`, and `GEK` portals.
* Isolated WebView for `https://bars.mpei.ru` with a built-in mobile grade input keypad.
* Public staff directory and consultation schedules with one-tap email copy (Snackbar feedback and `Copy -> Check` icon swap).
* Native QR attendance check-in: QR scanner and pure-Kotlin QR generator (ISO/IEC 18004).

---

## Privacy and Security

The project is designed for compliance with Russian Federal Law No. 152-FZ and operates no developer servers for storing user data:

* **Zero Trackers, Zero GMS/Firebase:** no analytics, telemetry, crash reporting, advertising SDKs, or dependencies on Google Play Services / Firebase.
* **BARS Session Protection:** authenticated session cookies are stored locally in **Android Keystore (AES-256-GCM)** on Android and **iOS Keychain** on iOS.
* **iOS Privacy Manifest:** `iosApp/iosApp/PrivacyInfo.xcprivacy` is bundled with the iOS application.
* **Strict HTTPS Allowlists:** cleartext HTTP traffic is disabled on Android (`usesCleartextTraffic="false"`). Network requests are restricted to allowed hosts (`ts.mpei.ru`, `bars.mpei.ru`, OpenStreetMap/Esri tile servers, static configuration on `raw.githubusercontent.com`).
* **Minimal Permissions:** camera (QR attendance scanning) and location (user dot on the campus map) are optional and requested only upon explicit user action, with on-device processing only.

Full data handling details are documented in [docs/PRIVACY_POLICY.md](docs/PRIVACY_POLICY.md).

---

## Architecture and Technology Stack

| Layer | Stack |
|---|---|
| Language and Build | Kotlin `2.2.21`, JDK `17`, AGP `8.12.3`, Gradle Composite Builds (`build-logic`) |
| UI | Compose Multiplatform `1.9.3`, Compose BOM `2025.08.00` (Android), Material 3, `MpeixTheme` |
| Architecture | Modular Clean Architecture, MVI/TEA (Elmslie `3.0.0`, `:lib_elm`, `:lib_elm_ui`) |
| Networking and Parsing | Ktor Client `3.3.3`, OkHttp `5.1.0`, Ksoup `0.2.5`, `kotlinx.serialization` `1.9.0`, `kotlinx.datetime` `0.7.1` |
| Persistence | Room `2.8.1` (KSP `2.2.21-2.0.5`), AndroidX DataStore `1.1.7`, Android Keystore / iOS Keychain |
| DI and Background | Koin `4.1.1`, AndroidX WorkManager `2.9.0`, Jetpack Glance `1.1.1`, `BGTaskScheduler` (iOS) |
| Map | Compose Multiplatform tile renderer (`:ui_map`, `:feature_map_shared`), 80 MB LRU cache |
| Quality and Testing | `kotlin.test`, Kotest `5.6.1`, JUnit Platform, Robolectric, Detekt `1.23.8` |

See [ARCHITECTURE.md](ARCHITECTURE.md) for module boundaries and contracts, and [docs/COMPOSE_MULTIPLATFORM_MIGRATION.md](docs/COMPOSE_MULTIPLATFORM_MIGRATION.md) for the KMP migration history and plan.

---

## Building and Testing

### Prerequisites
* **JDK 17** (Eclipse Adoptium Temurin 17 recommended).
* **Android SDK** (`compileSdk 36`, `buildToolsVersion 35.0.0`, `minSdk 26`).
* For iOS: macOS with **Xcode** and **[XcodeGen](https://github.com/yonaskolb/XcodeGen)**.

### Android and Shared KMP Modules (Gradle)

```bash
# Clone the repository
git clone https://github.com/team-ph4r0s/mpei-next.git
cd mpei-next

# Build debug APK (ru.mpei.hub.dev)
./gradlew :app:assembleDebug

# Build release APK and AAB (ru.mpei.hub)
./gradlew :app:assembleRelease :app:bundleRelease --no-configuration-cache

# JVM tests for BARS client and parser
./gradlew :lib_bars_parser:jvmTest :lib_bars_client:jvmTest :feature_bars_shared:jvmTest

# JVM tests for shared KMP modules
./gradlew :ext_kotlin:jvmTest :ext_koin:jvmTest :lib_coroutines:jvmTest :lib_elm:jvmTest \
  :ext_datetime:jvmTest :lib_settings:jvmTest :lib_http:jvmTest :lib_mpei_api:jvmTest \
  :lib_navigator:jvmTest :lib_navigator_compose:compileKotlinJvm :lib_elm_ui:jvmTest \
  :feature_schedule_shared:jvmTest :feature_notes_shared:jvmTest :feature_map_shared:jvmTest

# Android module unit tests
./gradlew testDebugUnitTest --continue

# Static analysis with Detekt
./gradlew detektCheck
```

**Release Signing:** signing keys are never committed to the repository. For a signed local release build, set environment variables or properties in `~/.gradle/gradle.properties`: `SIGNING_KEYSTORE_PATH`, `SIGNING_STORE_PASSWORD`, `SIGNING_KEY_ALIAS`, `SIGNING_KEY_PASSWORD`. Release packaging and store publishing (GitHub Releases, RuStore, Google Play) are documented in [docs/RELEASE.md](docs/RELEASE.md).

**Windows and Non-ASCII Paths:** if the checkout directory contains spaces or Cyrillic characters, create an NTFS junction to a short ASCII path (`mklink /J C:\mpei-next "C:\Users\<User>\Documents\...\mpei-next"`) and open the project from `C:\mpei-next`.

### iOS (XcodeGen)

The `.xcodeproj` file is not committed to git and is generated from `iosApp/project.yml`:

```bash
cd iosApp
xcodegen generate
open iosApp.xcodeproj
```

The Xcode pre-build phase automatically invokes `./gradlew :shared:embedAndSignAppleFrameworkForXcode` and links the static `Shared` framework. Unsigned CLI build (matching CI in `.github/workflows/ios.yaml`):

```bash
cd iosApp
xcodebuild \
  -project iosApp.xcodeproj \
  -scheme iosApp \
  -configuration Release \
  -sdk iphoneos \
  -destination 'generic/platform=iOS' \
  -derivedDataPath build \
  CODE_SIGNING_ALLOWED=NO CODE_SIGNING_REQUIRED=NO CODE_SIGNING_IDENTITY="" \
  build
```

For installing the `.ipa` without an Apple Developer Account, see [docs/IOS.md](docs/IOS.md).

---

## Repository Structure

```text
mpei-next/
├── build-logic/             # Gradle Convention Plugins
├── gradle/                  # Version Catalogs (libs.versions.toml, mpeix.versions.toml)
├── docs/                    # Documentation (RELEASE, IOS, PRIVACY_POLICY, CMP migration)
├── iosApp/                  # iOS shell (XcodeGen project.yml, PrivacyInfo.xcprivacy, Swift)
├── statics/                 # Static map markers and remote configuration
└── modules/
    ├── app/                 # Android entry point (ru.mpei.hub), navigation, SplashScreen
    ├── shared/              # Shared KMP umbrella module (exports Shared framework for iOS)
    ├── feature/             # Features: schedule, bars, map, notes, dashboard, search, onboarding, app/settings, app/update
    ├── ui/                  # Theme, icons, UI Kit, Compose map renderer (ui_map)
    ├── lib/                 # Networking, MPEI API, BARS parser/client, Room DB, ELM/MVI, navigation
    ├── ext/                 # Kotlin, Koin, datetime, json, and preferences extensions
    └── res/                 # Strings, images, and icons (including strings_cmp)
```

---

## Authors and Attribution

* **Rasul Rustamov** ([@ghostoftheeleven](https://github.com/ghostoftheeleven)) — architecture and development of MPEI.Hub
* **Team Ph4r0s** ([team-ph4r0s](https://github.com/team-ph4r0s)) — project organization
* **Johnny Wickky** ([@Johnny-Wickky](https://github.com/Johnny-Wickky)) — co-author, information security
* **Anton Kolomeytsev** ([@tonykolomeytsev](https://github.com/tonykolomeytsev)) — creator of the original **MpeiX** application

---

## Contributing

1. Fork the repository and create a branch (`git checkout -b feat/short-description`).
2. Follow Conventional Commits (`feat:`, `fix:`, `refactor:`, `docs:`, `test:`).
3. Open a Pull Request targeting `main`.

## License

This project is licensed under the [MIT License](LICENSE).

*Disclaimer: MPEI.Hub is an independent student project and is not an official application of the National Research University "MPEI" administration. All trademarks and names belong to their respective owners.*
