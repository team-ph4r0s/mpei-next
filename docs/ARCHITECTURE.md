# MPEI.Hub v1.1.0 Architecture

Concise engineering reference for the Compose Multiplatform (`Android` + `iOS`) architecture of MPEI.Hub (`ru.mpei.hub`).

Module names below match the Gradle project names generated automatically from `modules/` by `settings.gradle`.

---

## 1. High-Level Layer Diagram

```mermaid
flowchart TD
    subgraph Hosts["Platform Hosts"]
        AndroidApp[":app (Android host, MainActivity, MpeixApp)"]
        IosApp["iosApp/ (SwiftUI shell, iOSApp, ContentView, BackgroundRefresh)"]
    end

    subgraph Shared["Umbrella Module (:shared)"]
        Entry["MpeiHubApp / App / MainViewController / IosAppGraph"]
        Wiring["AppDependencies / MapDependencies / AppNavigator / DeepLinkRouter"]
        Screens["CmpOnboardingScreen, Dashboard, Schedule, BARS, Notes, Favorites, Search, Settings, QR, Portal"]
    end

    subgraph Domain["Shared Domain Modules"]
        BarsShared[":feature_bars_shared"]
        ScheduleShared[":feature_schedule_shared"]
        NotesShared[":feature_notes_shared"]
        MapShared[":feature_map_shared"]
    end

    subgraph UiRes["Shared UI and Resource Modules"]
        UiTheme[":ui_theme"]
        UiIcons[":ui_icons"]
        UiKit[":ui_kit_buttons, :ui_kit_navigationbar, :ui_kit_topappbar, :ui_kit_switch, :ui_kit_segmented"]
        UiShimmer[":ui_shimmer"]
        UiMap[":ui_map"]
        ResCmp[":res_strings_cmp"]
    end

    subgraph Core["Core Multiplatform Libraries"]
        BarsParser[":lib_bars_parser"]
        BarsClient[":lib_bars_client"]
        MpeiApi[":lib_mpei_api"]
        Http[":lib_http"]
        Settings[":lib_settings"]
        DateTime[":ext_datetime"]
    end

    subgraph Bridges["Retained Android Bridges"]
        Glance["ScheduleGlanceWidget (:feature_schedule_impl)"]
        Worker["ScheduleChangeWorker (:feature_schedule_impl)"]
        RoomBridge["RoomNotesMigrationBridge (:feature_notes_impl)"]
        LegacyStore["EncryptedBarsAccountStore (:feature_bars_impl)"]
    end

    AndroidApp --> Entry
    IosApp --> Entry
    AndroidApp --> Bridges
    Entry --> Wiring
    Wiring --> Screens
    Screens --> Domain
    Screens --> UiRes
    Domain --> Core
    UiMap --> MapShared
    MapShared --> Http
    MapShared --> Settings
    BarsClient --> BarsParser
    BarsClient --> Http
    MpeiApi --> Http
    ScheduleShared --> MpeiApi
    ScheduleShared --> Settings
    ScheduleShared --> DateTime
    NotesShared --> Settings
    NotesShared --> DateTime
    BarsShared --> BarsClient
    Glance --> ScheduleShared
    Worker --> ScheduleShared
    RoomBridge -. "JSON schema" .-> NotesShared
```

### Layer Notes

- **Platform hosts**:
  - `:app` (Android, `minSdk = 26`, `compileSdk = 36`, JVM 17) hosts `MpeixApp`, `AndroidBarsSessionStore`, manifest security hardening, and retained Android bridges.
  - `iosApp/` (SwiftUI) embeds the static `Shared` XCFramework (`iosArm64`, `iosSimulatorArm64`) via `MainViewController.kt` and wires background refresh (`BackgroundRefresh.swift` -> `IosBackground.kt` -> `IosAppGraph.kt`).
- **Umbrella (`:shared`)**:
  - `MpeiHubApp(dependencies: AppDependencies, onLanguageChanged: (AppLanguage) -> Unit)` delegates to `App(...)` in `modules/shared/src/commonMain/kotlin/kekmech/ru/shared/App.kt`.
  - `AppDependencies` bundles `BarsApi`, `ScheduleService`, `ScheduleCache`, `FavoriteSchedules`, `NotesStore`, `MapDependencies`, `ReminderScheduler`, `ScheduleChangeNotifier`, and `KeyValueStore`, plus derived `ClassReminderSettings`, `ScheduleChangeSettings`, `ThemeSettings`, and `ScheduleBackgroundSync`.
  - `AppNavigator` wraps the pure-Kotlin immutable `AppNavigatorState` with five root tabs (`HOME`, `SCHEDULE`, `BARS`, `MAP`, `PROFILE`) and independent per-tab back stacks.
  - `DeepLinkRouter` parses `mpeihub://` and `mpeix://` URIs into `AppRoute` values with strict input validation (`MAX_URI_LENGTH = 2048`, rejects control characters, userinfo, ports, backslashes, `..`, and invalid percent-encoding).
  - Shared screens include `CmpOnboardingScreen`, `DashboardScreen`, `ScheduleScreen`, `FreeAuditoriumsScreen`, `AuditoriumScheduleScreen`, `BarsScreen`, `BarsWorkspaceHubScreen`, `BarsPortalScreen`, `BarsDirectoryScreen`, `EmployeeSchedulesScreen`, `QrScannerScreen`, `QrPresenterScreen`, `NotesScreen`, `FavoritesScreen`, `GlobalSearchScreen`, `SettingsScreen`, and `AboutPrivacyScreen`.
  - Every Kotlin file across `modules/shared/src/commonMain` and `modules/ui/map/src/commonMain` is under 800 lines; larger screens are decomposed into focused files: `App`/`AppRouteContent`, `BarsMarksTab`/`BarsMarksControls`, `BarsAttendanceTab`/`BarsAttendanceCards`, `BarsSummaryTab`/`BarsSummaryHero`/`BarsSummaryCards`, `CmpOnboardingScreen`/`OnboardingIllustrations`/`OnboardingPages`/`OnboardingSetupPage`, `DashboardScreen`/`DashboardCards`, `ScheduleScreen`/`ScheduleDayContent`, `ClassDetailSheet`/`ClassDetailSections`, `FreeAuditoriumsScreen`/`FreeAuditoriumsList`, `GlobalSearchScreen`/`GlobalSearchResults`, `AboutPrivacyScreen`/`AboutPrivacyContent`, and `NotesScreen`/`NotesChecklistComponents`.
- **Shared domain helpers & resilience**:
  - `:feature_schedule_shared` includes the pure `ClassCountdown` helper (`computeClassCountdown`, `formatCountdownMinutes` in `ClassCountdown.kt`) for live class start/end countdowns.
  - `:feature_map_shared` uses `MapMarkersRepository.enrichBuildingOids` to fill missing (`null`) `buildingOid` values from bundled `markers.json` keyed by `uid` without overwriting existing non-null OIDs.
  - `:feature_notes_shared` implements the Notes 2.0 backward-compatible schema (`Note.isPinned`, `Note.completed`, `Note.updatedAtMs`, `NoteChecklistItem`) with `NotesController` v2 CRUD (`togglePinned`, `addChecklistItem`, `toggleChecklistItem`, `removeChecklistItem`, `addNoteWithChecklist`, `updateNoteWithChecklist`, `restoreNote`, `search`).
- **Shared UI & resources**:
  - `:shared` directly consumes `:ui_theme`, `:ui_icons`, `:ui_kit_buttons`, `:ui_kit_navigationbar`, `:ui_kit_topappbar`, `:ui_kit_switch`, `:ui_kit_segmented`, `:ui_shimmer`, `:ui_map`, and `:res_strings_cmp`.
  - `:res_strings_cmp` maintains 100% RU/EN localization parity across 15 XML pairs (`values/` and `values-en/`), enforced by `CmpLocalizationParityTest` (`modules/app/src/test/java/kekmech/ru/mpeiapp/CmpLocalizationParityTest.kt`).
  - Additional repository UI kit modules `:ui_kit_dialogs`, `:ui_kit_lists`, and `:ui_kit_demo` live under `modules/ui/kit/`.
- **Retained Android bridges** (upgrade compatibility and OS-specific surfaces):
  - `ScheduleGlanceWidget` (`modules/feature/schedule/impl/src/main/kotlin/kekmech/ru/feature_schedule_impl/presentation/widget/ScheduleGlanceWidget.kt`): Jetpack Glance home-screen widget. Updates triggered from `ScheduleRepositoryImpl` are guarded to `weekOffset == 0` for the selected schedule, skipped when `previous == schedule`, and rate-limited with a 10 s atomic cooldown (`WIDGET_UPDATE_COOLDOWN_MS = 10_000L`) to prevent refresh loops.
  - `ScheduleChangeWorker` (`modules/feature/schedule/impl/src/main/kotlin/kekmech/ru/feature_schedule_impl/notifications/ScheduleChangeWorker.kt`): WorkManager `CoroutineWorker` for periodic schedule change checks.
  - `RoomNotesMigrationBridge` (`modules/feature/notes/impl/src/main/kotlin/kekmech/ru/feature_notes_impl/data/database/RoomNotesMigrationBridge.kt`): pure-Kotlin converter from legacy Room `NormalNote` rows (`mpeix.db`) into `NotesStore` JSON (`mpeix_notes:` schema).
  - `EncryptedBarsAccountStore` (`modules/feature/bars/impl/src/main/kotlin/kekmech/ru/feature_bars_impl/data/repository/EncryptedBarsAccountStore.kt`): legacy Android Keystore AES-256-GCM store binding preference keys as GCM AAD, retained for upgrade compatibility and synchronous wipe on logout/expiry via `commit()`.

---

## 2. `expect` / `actual` Platform Contracts

| Contract | Module | Common declaration | Android actual | iOS actual |
| --- | --- | --- | --- | --- |
| `PlatformShare` | `:shared` | `expect fun shareTextFile(fileName: String, mimeType: String, content: String): Boolean` | `PlatformShare.android.kt` | `PlatformShare.ios.kt` |
| `BarsPortalWebView` | `:shared` | `@Composable expect fun BarsPortalWebView(...)` (sandboxed to `https://bars.mpei.ru`, isolated cookies, `PortalWebCommand`, dark/OLED stylesheet injection) | `BarsPortalWebView.android.kt` | `BarsPortalWebView.ios.kt` |
| `QrScannerView` | `:shared` | `@Composable expect fun QrScannerView(onCodeScanned, onManualFallbackRequired, modifier)` | `QrScannerView.android.kt` | `QrScannerView.ios.kt` |
| `PlatformBackHandler` | `:shared` | `@Composable expect fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit)` | `PlatformBackHandler.android.kt` | `PlatformBackHandler.ios.kt` |
| `DiskTileCache` | `:ui_map` | `interface DiskTileCache` + `expect fun createDiskTileCache(maxBytes: Long = DEFAULT_DISK_TILE_CACHE_BYTES): DiskTileCache` | `DiskTileCache.android.kt` | `DiskTileCache.ios.kt` |
| `MapLocationProvider` | `:ui_map` | `expect class MapLocationProvider()` with `lastKnownLocation(): Location?` (never prompts, never triggers active GPS, never throws) | `LocationProvider.android.kt` | `LocationProvider.ios.kt` |
| `SystemBarsEffect` | `:ui_theme` | `@Composable internal expect fun SystemBarsEffect(darkTheme: Boolean)` | `SystemBarsEffect.android.kt` | `SystemBarsEffect.ios.kt` |

Exact paths:
- `modules/shared/src/commonMain/kotlin/kekmech/ru/shared/platform/PlatformShare.kt`
- `modules/shared/src/commonMain/kotlin/kekmech/ru/shared/bars/BarsPortalWebView.kt`
- `modules/shared/src/commonMain/kotlin/kekmech/ru/shared/bars/QrScannerView.kt`
- `modules/shared/src/commonMain/kotlin/kekmech/ru/shared/navigation/PlatformBackHandler.kt`
- `modules/ui/map/src/commonMain/kotlin/kekmech/ru/ui_map/DiskTileCache.kt`
- `modules/ui/map/src/commonMain/kotlin/kekmech/ru/ui_map/LocationProvider.kt`
- `modules/ui/theme/src/commonMain/kotlin/kekmech/ru/ui_theme/theme/SystemBarsEffect.kt`

---

## 3. Security and 152-FZ Boundaries

MPEI.Hub operates no developer backend servers, databases, analytics pipelines, crash reporters, or ad SDKs. All traffic goes directly from the device to official MPEI endpoints or public map tile servers.

- **BARS Portal Allowlist (`BarsPortalRouter`, `:lib_bars_client`)**:
  - Accepts only `https://bars.mpei.ru` on standard port `443` with `MAX_URL_LENGTH = 2048`.
  - Rejects subdomains, userinfo, backslashes, ASCII control characters, and path traversal.
  - The three `LKS` routes mirror verified `BarsEndpoints` paths; `LKP`, `LKG`, `LKPOD`, `GEK`, and `COMMON` entries are canonical manual-section placeholders pending role-account verification.
- **QR Attendance Validation (`QrAttendanceParser`, `:lib_bars_client`)**:
  - Enforces `MAX_QR_LENGTH = 1024`, rejects empty strings and ASCII control characters, and validates canonical URLs via `BarsPortalRouter.resolveSafeUrl`.
  - Returns static Russian error strings in `QrParseResult.Invalid` and never echoes raw untrusted QR payloads.
- **Session Cookie Storage**:
  - **Android (`AndroidBarsSessionStore`, `:app`)**: encrypts serialized `BarsStoredSession` with an AES-256-GCM key generated inside `AndroidKeyStore`. Persists Base64 `IV || ciphertext` in `MODE_PRIVATE` `SharedPreferences`; clears on decrypt/decode failure; never logs cookies or plaintext.
  - **iOS (`KeychainBarsSessionStore`, `:lib_bars_client`)**: stores the session as a Keychain generic password (`service = "ru.mpei.hub.bars"`, `account = "session"`) with `kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly` so cookies remain encrypted on-device, readable for background refresh after first unlock, and excluded from cross-device restore/backup.
- **Cookie-Free Public BARS Client (`BarsPublicService`, `:lib_bars_client`)**:
  - Uses a dedicated Ktor client from `createPageHttpClient` deliberately omitting `HttpCookies` so no session cookies or credentials can leak to public employee-schedule or contact-directory endpoints.
  - Network-first with fallback cache, 20 s timeout, 2 MiB max body size, and strict `INSTITUTE_ID_REGEX` (`^[0-9a-zA-Z-]{1,64}$`) validation.
- **Tile Client Isolation**:
  - Map tiles are fetched through a dedicated HTTP client (`tileHttpClient`) carrying only a standard `User-Agent` (no cookies, credentials, or device identifiers).
- **Platform Privacy Declarations & Manifest Hardening**:
  - `iosApp/iosApp/PrivacyInfo.xcprivacy`: `NSPrivacyTracking = false`, empty `NSPrivacyTrackingDomains`, empty `NSPrivacyCollectedDataTypes`, and only `NSPrivacyAccessedAPICategoryUserDefaults` with reason `CA92.1`.
  - `modules/app/src/main/AndroidManifest.xml`: `usesCleartextTraffic="false"`, `allowBackup="false"`, explicit `networkSecurityConfig`, and `tools:node="remove"` on `ACCESS_ADSERVICES_AD_ID` and `ACCESS_ADSERVICES_ATTRIBUTION`.
  - Zero Google Mobile Services (GMS), Firebase, Crashlytics, third-party analytics, or advertising SDKs.

---

## 4. Offline Storage Strategy

| Store | Module | Backing | Bounds / Keying | Sign-out / Expiry Behavior |
| --- | --- | --- | --- | --- |
| `TileCacheIndex` + `DiskTileCache` | `:ui_map` | Filesystem (`mpei_tiles/`, `index.tsv`) | Default `DEFAULT_DISK_TILE_CACHE_BYTES = 80 MiB` (`80L * 1024L * 1024L`) LRU byte-size index; filenames hashed with 64-bit FNV-1a (`[0-9a-f]{16}.tile`) to prevent path traversal | Non-personal map data; bounded by LRU eviction or explicit `clear()` |
| `ScheduleCache` | `:feature_schedule_shared` | `KeyValueStore` | Selected schedule (`mpeix_schedule_selected`) plus up to `MAX_WEEKS = 12` indexed weeks (`mpeix_schedule_week:<type>:<name>:<monday>`, index `mpeix_schedule_weeks_index`) | Public timetable data; retained offline until replaced or cleared via `clearWeeks()` / `clearSelected()` |
| `NotesStore` | `:feature_notes_shared` | `KeyValueStore` | Per-schedule JSON list (`mpeix_notes:<name>`) with monotonic counter (`mpeix_notes_last_id`); backward-compatible Notes 2.0 schema (`Note.isPinned`, `NoteChecklistItem`, `ignoreUnknownKeys = true`) and `NotesController` v2 CRUD | Local user-owned notes; deleted per note or cleared with app data |
| `BarsSnapshotCache` | `:feature_bars_shared` | Interface (`InMemoryBarsSnapshotCache` default) | Holds latest `BarsSnapshot` (`BarsUiState.Content` + active `BarsRole`) for offline viewing | Must call `clear()` on sign-out or session expiry to wipe personal BARS data per 152-FZ minimization |

Legacy Android `EncryptedBarsAccountStore` (`:feature_bars_impl`) likewise wipes stored profiles, cached disciplines, and metadata synchronously using `SharedPreferences.Editor.commit()` on logout or session expiration to prevent resurrection races.
