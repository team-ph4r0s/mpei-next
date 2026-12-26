@file:OptIn(ExperimentalTime::class, ExperimentalComposeUiApi::class, ExperimentalMaterial3Api::class)

package kekmech.ru.shared

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import kekmech.ru.shared.navigation.PlatformBackHandler
import kekmech.ru.feature_bars_shared.BarsController
import kekmech.ru.feature_bars_shared.BarsUiState
import kekmech.ru.feature_map_shared.MapController
import kekmech.ru.feature_notes_shared.NotesController
import kekmech.ru.feature_schedule_shared.DashboardController
import kekmech.ru.feature_schedule_shared.IcsExporter
import kekmech.ru.feature_schedule_shared.RemindersController
import kekmech.ru.feature_schedule_shared.ScheduleController
import kekmech.ru.feature_schedule_shared.ScheduleType
import kekmech.ru.feature_schedule_shared.ScheduleUiState
import kekmech.ru.feature_schedule_shared.SelectedSchedule
import kekmech.ru.feature_schedule_shared.WeekLoader
import kekmech.ru.lib_bars_client.BarsPublicService
import kekmech.ru.lib_bars_client.PublicTextCache
import kekmech.ru.lib_settings.AppLanguage
import kekmech.ru.lib_settings.ThemeMode
import kekmech.ru.lib_settings.UserRole
import kekmech.ru.lib_settings.UserSettings
import kekmech.ru.res_strings_cmp.Res
import kekmech.ru.res_strings_cmp.notes_title
import kekmech.ru.res_strings_cmp.shell_status_bars_signed_out
import kekmech.ru.res_strings_cmp.shell_status_cache_clear_failed
import kekmech.ru.res_strings_cmp.shell_status_cache_cleared
import kekmech.ru.res_strings_cmp.shell_status_export_failed
import kekmech.ru.res_strings_cmp.shell_status_file_ready
import kekmech.ru.res_strings_cmp.shell_status_preparing_file
import kekmech.ru.res_strings_cmp.shell_status_select_schedule_first
import kekmech.ru.res_strings_cmp.shell_status_share_failed
import kekmech.ru.shared.bars.BarsDirectoryScreen
import kekmech.ru.shared.bars.BarsPortalScreen
import kekmech.ru.shared.bars.BarsScreen
import kekmech.ru.shared.bars.EmployeeSchedulesScreen
import kekmech.ru.shared.bars.QrPresenterScreen
import kekmech.ru.shared.bars.QrScannerScreen
import kekmech.ru.shared.dashboard.DashboardScreen
import kekmech.ru.shared.favorites.FavoritesScreen
import kekmech.ru.shared.navigation.AppNavigator
import kekmech.ru.shared.navigation.AppRoute
import kekmech.ru.shared.navigation.DeepLinkQueue
import kekmech.ru.shared.navigation.DeepLinkRouter
import kekmech.ru.shared.navigation.RootTab
import kekmech.ru.shared.navigation.SwipeBackContainer
import kekmech.ru.shared.notes.NotesScreen
import kekmech.ru.shared.onboarding.CmpOnboardingScreen
import kekmech.ru.shared.platform.shareTextFile
import kekmech.ru.shared.schedule.AuditoriumScheduleScreen
import kekmech.ru.shared.schedule.FreeAuditoriumsController
import kekmech.ru.shared.schedule.FreeAuditoriumsScreen
import kekmech.ru.shared.schedule.SchedulePreviewRouteScreen
import kekmech.ru.shared.schedule.ScheduleScreen
import kekmech.ru.shared.search.GlobalSearchController
import kekmech.ru.shared.search.GlobalSearchScreen
import kekmech.ru.shared.settings.AboutPrivacyScreen
import kekmech.ru.shared.settings.SettingsScreen
import kekmech.ru.ui_kit_navigationbar.NavigationRailBreakpoint
import kekmech.ru.ui_kit_topappbar.TopAppBar
import kekmech.ru.ui_map.CampusOfflineDownloader
import kekmech.ru.ui_map.DiskTileCache
import kekmech.ru.ui_map.MapScreen
import kekmech.ru.ui_map.TileLoader
import kekmech.ru.ui_theme.theme.MpeixTheme
import kekmech.ru.ui_theme.theme.MpeixThemeStyle
import kotlin.time.ExperimentalTime
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private const val ROUTE_CROSSFADE_DURATION_MS = 160
private const val ICS_MIME_TYPE = "text/calendar"
private const val QR_LINK_FILE_NAME = "bars-qr-link.txt"
private const val PLAIN_TEXT_MIME_TYPE = "text/plain"

/** Unified v1.0 Compose Multiplatform entry point for MPEI.Hub. */
@Composable
public fun MpeiHubApp(
    dependencies: AppDependencies,
    onLanguageChanged: (AppLanguage) -> Unit = {},
) = App(dependencies = dependencies, onLanguageChanged = onLanguageChanged)

/**
 * Root Compose Multiplatform shell hosting the unified 5-tab layout (Home, Schedule, BARS, Map, Profile)
 * and sub-route navigation with per-tab state preservation and responsive rail/bar chrome.
 */
@Composable
public fun App(
    dependencies: AppDependencies,
    onLanguageChanged: (AppLanguage) -> Unit = {},
) {
    val bars = dependencies.bars
    val scheduleService = dependencies.scheduleService
    val scheduleCache = dependencies.scheduleCache
    val favorites = dependencies.favorites
    val notesStore = dependencies.notesStore
    val map = dependencies.map
    val reminderScheduler = dependencies.reminderScheduler
    val userSettings = remember(dependencies.settings) { UserSettings(dependencies.settings) }
    var themeMode by remember { mutableStateOf(dependencies.themeSettings.mode) }
    var userRole by remember { mutableStateOf(userSettings.role) }
    var appLanguage by remember { mutableStateOf(userSettings.language) }
    var onboardingCompleted by remember { mutableStateOf(userSettings.onboardingCompleted) }
    var profileStatusMessageRes by remember { mutableStateOf<StringResource?>(null) }
    val themeStyle = when (themeMode) {
        ThemeMode.SYSTEM -> if (isSystemInDarkTheme()) MpeixThemeStyle.DARK else MpeixThemeStyle.LIGHT
        ThemeMode.LIGHT -> MpeixThemeStyle.LIGHT
        ThemeMode.DARK -> MpeixThemeStyle.DARK
        ThemeMode.OLED -> MpeixThemeStyle.OLED
    }
    MpeixTheme(themeStyle = themeStyle) {
        if (!onboardingCompleted) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MpeixTheme.palette.background,
            ) {
                CmpOnboardingScreen(
                    scheduleService = scheduleService,
                    initialRole = userRole,
                    initialLanguage = appLanguage,
                    onLanguageChange = { lang ->
                        appLanguage = lang
                        userSettings.language = lang
                        onLanguageChanged(lang)
                    },
                    onComplete = { selected, role, lang ->
                        userRole = role
                        userSettings.role = role
                        appLanguage = lang
                        userSettings.language = lang
                        onLanguageChanged(lang)
                        if (selected != null) {
                            scheduleCache.saveSelected(selected)
                        }
                        userSettings.onboardingCompleted = true
                        onboardingCompleted = true
                    },
                )
            }
        } else {
            // No global imePadding() here so opening the keyboard never lifts the bottom navigation bar.
            Surface(Modifier.fillMaxSize()) {
            val scope = rememberCoroutineScope()
            val navigator = remember { AppNavigator() }
            val stateHolder = rememberSaveableStateHolder()
            val schedule = remember(scheduleService, scheduleCache, favorites) {
                ScheduleController(scheduleService, scheduleCache, favorites, scope)
            }
            val weekLoader = remember(scheduleService, scheduleCache) {
                WeekLoader(scheduleService, scheduleCache)
            }
            val campusDirectory = remember(scheduleService, dependencies.settings) {
                scheduleService.createDirectoryService(dependencies.settings)
            }
            val dashboard = remember(weekLoader) {
                DashboardController(weekLoader, scope)
            }
            val barsController = remember(bars) { BarsController(bars, scope) }
            val barsPublicService = remember(dependencies.settings) {
                BarsPublicService(
                    cache = object : PublicTextCache {
                        override fun get(key: String): String? = dependencies.settings.getString(key)
                        override fun put(key: String, value: String) {
                            dependencies.settings.putString(key, value)
                        }
                    },
                )
            }
            val notes = remember(notesStore) { NotesController(notesStore) }
            val mapController = remember(map) { MapController(map.markers, map.settings, scope) }
            val reminders = remember(weekLoader, reminderScheduler) {
                RemindersController(
                    settings = dependencies.reminderSettings,
                    changeSettings = dependencies.changeSettings,
                    scheduler = reminderScheduler,
                    loadWeek = { selectedSchedule, offset -> weekLoader.load(selectedSchedule, offset).schedule },
                    scope = scope,
                )
            }
            val tileLoader = remember(map) { TileLoader(scope, map.tiles, diskCache = map.diskCache) }
            val offlineDownloader = remember(map, scope) {
                map.diskCache?.let { CampusOfflineDownloader(map.tiles, it, scope) }
            }
            var initialFreeRoomsBuildingOid by remember { mutableStateOf<Long?>(null) }
            val barsState by barsController.state.collectAsState()
            val isBarsSignedIn = barsState is BarsUiState.Content
            val scheduleState by schedule.state.collectAsState()
            // While searching for another schedule, the previously selected schedule stays active.
            val selected = when (val state = scheduleState) {
                is ScheduleUiState.Week -> state.selected
                is ScheduleUiState.Search -> if (state.canCancel) scheduleCache.selected() else null
            }
            val currentTab = navigator.currentTab
            val currentRoute = navigator.currentRoute
            val showNavChrome = currentRoute is AppRoute.Root
            LaunchedEffect(currentTab) {
                if (currentTab != RootTab.PROFILE) profileStatusMessageRes = null
            }

            // Favorites can change from the schedule tab or FavoritesScreen, so refresh on route/tab/schedule changes.
            val favoriteList = remember(currentTab, currentRoute, selected) { favorites.list() }
            val pendingDeepLink by DeepLinkQueue.pending.collectAsState()
            LaunchedEffect(pendingDeepLink) {
                val rawUri = DeepLinkQueue.consume() ?: return@LaunchedEffect
                val targetRoute = DeepLinkRouter.parse(rawUri) ?: return@LaunchedEffect
                when (targetRoute) {
                    is AppRoute.Root -> navigator.selectTab(targetRoute.tab)
                    else -> navigator.push(targetRoute)
                }
            }
            // Reload from store on schedule/navigation changes so background Room migration appears immediately.
            LaunchedEffect(notes, selected?.name, currentTab, currentRoute) {
                notes.setSchedule(selected?.name)
            }
            // Reload dashboard whenever Home becomes active so relative "now" labels stay fresh.
            LaunchedEffect(dashboard, selected, currentTab) {
                if (currentTab == RootTab.HOME) dashboard.show(selected)
            }
            // Refresh schedule changes and reminders on launch and when the selected schedule changes.
            LaunchedEffect(reminders, selected) {
                reminders.attach(selected)
                if (selected == null) reminders.sync(null) else dependencies.backgroundSync.run()
            }
            LaunchedEffect(schedule) { schedule.start() }
            LaunchedEffect(barsController) { barsController.start() }

            val searchCanCancel = (scheduleState as? ScheduleUiState.Search)?.canCancel == true
            val shouldCancelScheduleSearch =
                !navigator.canPop && currentTab == RootTab.SCHEDULE && searchCanCancel
            PlatformBackHandler(enabled = shouldCancelScheduleSearch) {
                schedule.cancelSearch()
            }
            PlatformBackHandler(
                enabled = !shouldCancelScheduleSearch && (navigator.canPop || currentTab != RootTab.HOME),
            ) {
                if (currentRoute == AppRoute.FreeAuditoriums) {
                    initialFreeRoomsBuildingOid = null
                }
                navigator.handleBack()
            }

            val routeContent: @Composable () -> Unit = {
                Crossfade(
                    targetState = currentRoute,
                    animationSpec = tween(durationMillis = ROUTE_CROSSFADE_DURATION_MS),
                    label = "AppRouteTransition",
                ) { route ->
                    when (route) {
                        is AppRoute.Root -> stateHolder.SaveableStateProvider(key = route.tab.name) {
                            RootTabContent(
                                tab = route.tab,
                                dashboard = dashboard,
                                schedule = schedule,
                                notes = notes,
                                barsController = barsController,
                                mapController = mapController,
                                tileLoader = tileLoader,
                                offlineDownloader = offlineDownloader,
                                diskCache = map.diskCache,
                                reminders = reminders,
                                favorites = favoriteList,
                                selected = selected,
                                themeMode = themeMode,
                                onThemeChange = { mode ->
                                    themeMode = mode
                                    dependencies.themeSettings.mode = mode
                                },
                                userRole = userRole,
                                onUserRoleChange = { role ->
                                    userRole = role
                                    userSettings.role = role
                                },
                                appLanguage = appLanguage,
                                onAppLanguageChange = { language ->
                                    appLanguage = language
                                    userSettings.language = language
                                    onLanguageChanged(language)
                                },
                                isBarsSignedIn = isBarsSignedIn,
                                onBarsLogout = {
                                    barsController.signOut()
                                    profileStatusMessageRes = Res.string.shell_status_bars_signed_out
                                },
                                onExportSchedule = {
                                    val target = selected
                                    if (target == null) {
                                        profileStatusMessageRes = Res.string.shell_status_select_schedule_first
                                    } else {
                                        profileStatusMessageRes = Res.string.shell_status_preparing_file
                                        scope.launch {
                                            try {
                                                val loaded = weekLoader.load(target, 0)
                                                val ics = IcsExporter.export(loaded.schedule)
                                                val fileName = IcsExporter.suggestedFileName(loaded.schedule)
                                                val shared = shareTextFile(fileName, ICS_MIME_TYPE, ics)
                                                profileStatusMessageRes = if (shared) {
                                                    Res.string.shell_status_file_ready
                                                } else {
                                                    Res.string.shell_status_share_failed
                                                }
                                            } catch (cancelled: CancellationException) {
                                                throw cancelled
                                            } catch (@Suppress("TooGenericExceptionCaught") _: Exception) {
                                                profileStatusMessageRes = Res.string.shell_status_export_failed
                                            }
                                        }
                                    }
                                },
                                onClearCache = {
                                    val cleared = runCatching { scheduleCache.clearWeeks() }.isSuccess
                                    tileLoader.clearMemoryCache()
                                    profileStatusMessageRes = if (cleared) {
                                        Res.string.shell_status_cache_cleared
                                    } else {
                                        Res.string.shell_status_cache_clear_failed
                                    }
                                    scope.launch {
                                        runCatching { campusDirectory.clearCache() }
                                            .onFailure { error ->
                                                if (error is CancellationException) throw error
                                                profileStatusMessageRes = Res.string.shell_status_cache_clear_failed
                                            }
                                        runCatching { withContext(Dispatchers.Default) { map.diskCache?.clear() } }
                                            .onFailure { error ->
                                                if (error is CancellationException) throw error
                                                profileStatusMessageRes = Res.string.shell_status_cache_clear_failed
                                            }
                                    }
                                },
                                onOpenAboutPrivacy = { navigator.push(AppRoute.AboutPrivacy) },
                                profileStatusMessage = profileStatusMessageRes?.let { stringResource(it) },
                                onChooseSchedule = {
                                    schedule.startSearch()
                                    navigator.selectTab(RootTab.SCHEDULE)
                                },
                                onOpenNotes = { navigator.push(AppRoute.Notes) },
                                onOpenMap = { navigator.selectTab(RootTab.MAP) },
                                onOpenFreeRooms = {
                                    initialFreeRoomsBuildingOid = null
                                    navigator.push(AppRoute.FreeAuditoriums)
                                },
                                onOpenMapFreeRooms = { oid ->
                                    initialFreeRoomsBuildingOid = oid
                                    navigator.push(AppRoute.FreeAuditoriums)
                                },
                                onOpenSettings = { navigator.selectTab(RootTab.PROFILE) },
                                onOpenSearch = { navigator.push(AppRoute.GlobalSearch()) },
                                onOpenFavorites = { navigator.push(AppRoute.Favorites) },
                                onPreviewSchedule = { preview ->
                                    navigator.push(
                                        AppRoute.SchedulePreview(
                                            name = preview.name,
                                            type = preview.type.name,
                                        ),
                                    )
                                },
                                onOpenBars = { navigator.selectTab(RootTab.BARS) },
                                onOpenPortal = { url, title ->
                                    navigator.push(AppRoute.BarsPortal(url, title))
                                },
                                onOpenEmployeeSchedules = { navigator.push(AppRoute.EmployeeSchedules) },
                                onOpenDirectory = { navigator.push(AppRoute.BarsDirectory) },
                                onOpenQrScanner = { navigator.push(AppRoute.QrScanner) },
                                onOpenQrPresenter = { navigator.push(AppRoute.QrPresenter) },
                                onOpenTeacherSchedule = { teacherName ->
                                    navigator.push(AppRoute.SchedulePreview(name = teacherName, type = "person"))
                                },
                                onOpenDisciplineNotes = { disciplineName ->
                                    navigator.push(AppRoute.NotesFiltered(initialQuery = disciplineName))
                                },
                                onBackFromProfile = { navigator.handleBack() },
                            )
                        }
                        AppRoute.Notes -> SwipeBackContainer(
                            enabled = true,
                            onBack = { navigator.pop() },
                        ) {
                            NotesRouteScreen(
                                notes = notes,
                                scheduleName = selected?.name,
                                onBack = { navigator.pop() },
                            )
                        }
                        is AppRoute.NotesFiltered -> SwipeBackContainer(
                            enabled = true,
                            onBack = { navigator.pop() },
                        ) {
                            NotesRouteScreen(
                                notes = notes,
                                scheduleName = selected?.name,
                                initialQuery = route.initialQuery,
                                onBack = { navigator.pop() },
                            )
                        }
                        AppRoute.Favorites -> SwipeBackContainer(
                            enabled = true,
                            onBack = { navigator.pop() },
                        ) {
                            FavoritesScreen(
                                favorites = favorites,
                                selected = selected,
                                onSelect = { chosen ->
                                    schedule.switchTo(chosen)
                                    navigator.pop()
                                    navigator.selectTab(RootTab.SCHEDULE)
                                },
                                onAddSchedule = {
                                    schedule.startSearch()
                                    navigator.pop()
                                    navigator.selectTab(RootTab.SCHEDULE)
                                },
                                onBack = { navigator.pop() },
                            )
                        }
                        is AppRoute.GlobalSearch -> SwipeBackContainer(
                            enabled = true,
                            onBack = { navigator.pop() },
                        ) {
                            val searchController = remember(route.initialQuery, scheduleService, map.markers, notes) {
                                GlobalSearchController(
                                    scheduleService = scheduleService,
                                    markers = map.markers,
                                    notes = notes,
                                    scope = scope,
                                    initialQuery = route.initialQuery,
                                )
                            }
                            LaunchedEffect(searchController) { searchController.start() }
                            GlobalSearchScreen(
                                controller = searchController,
                                onSelectSchedule = { chosen ->
                                    schedule.switchTo(chosen)
                                    navigator.pop()
                                    navigator.selectTab(RootTab.SCHEDULE)
                                },
                                onPreviewSchedule = { preview ->
                                    navigator.push(
                                        AppRoute.SchedulePreview(
                                            name = preview.name,
                                            type = preview.type.name,
                                        ),
                                    )
                                },
                                onSelectMarker = { marker ->
                                    mapController.openTab(marker.type)
                                    mapController.select(marker, focus = true)
                                    navigator.pop()
                                    navigator.selectTab(RootTab.MAP)
                                },
                                onOpenNotes = { navigator.push(AppRoute.Notes) },
                                onBack = { navigator.pop() },
                            )
                        }
                        is AppRoute.SchedulePreview -> SwipeBackContainer(
                            enabled = true,
                            onBack = { navigator.pop() },
                        ) {
                            val previewType = remember(route.type) {
                                ScheduleType.entries.firstOrNull {
                                    it.name.equals(route.type, ignoreCase = true)
                                } ?: ScheduleType.GROUP
                            }
                            val previewSelected = remember(route.name, previewType) {
                                SelectedSchedule(type = previewType, name = route.name)
                            }
                            SchedulePreviewRouteScreen(
                                selected = previewSelected,
                                weekLoader = weekLoader,
                                favorites = favorites,
                                onSetPrimary = { chosen ->
                                    schedule.switchTo(chosen)
                                    navigator.resetTab(navigator.currentTab)
                                    navigator.replaceRoot(RootTab.SCHEDULE)
                                },
                                onBack = { navigator.pop() },
                            )
                        }
                        AppRoute.AboutPrivacy -> SwipeBackContainer(
                            enabled = true,
                            onBack = { navigator.pop() },
                        ) {
                            AboutPrivacyScreen(onBack = { navigator.pop() })
                        }
                        AppRoute.FreeAuditoriums -> SwipeBackContainer(
                            enabled = true,
                            onBack = {
                                initialFreeRoomsBuildingOid = null
                                navigator.pop()
                            },
                        ) {
                            val controller = remember(campusDirectory, scheduleService) {
                                FreeAuditoriumsController(
                                    directory = campusDirectory,
                                    scheduleService = scheduleService,
                                    scope = scope,
                                    initialBuildingOid = initialFreeRoomsBuildingOid,
                                )
                            }
                            LaunchedEffect(controller) { controller.start() }
                            FreeAuditoriumsScreen(
                                controller = controller,
                                onOpenAuditorium = { oid, name ->
                                    navigator.push(
                                        AppRoute.AuditoriumSchedule(
                                            auditoriumOid = oid.toString(),
                                            name = name,
                                        ),
                                    )
                                },
                                onBack = {
                                    initialFreeRoomsBuildingOid = null
                                    navigator.pop()
                                },
                            )
                        }
                        is AppRoute.AuditoriumSchedule -> SwipeBackContainer(
                            enabled = true,
                            onBack = { navigator.pop() },
                        ) {
                            AuditoriumScheduleScreen(
                                auditoriumOid = route.auditoriumOid.toLongOrNull() ?: 0L,
                                name = route.name,
                                scheduleService = scheduleService,
                                onBack = { navigator.pop() },
                            )
                        }
                        is AppRoute.BarsPortal -> SwipeBackContainer(
                            enabled = true,
                            onBack = { navigator.pop() },
                        ) {
                            BarsPortalScreen(
                                url = route.url,
                                title = route.title,
                                cookies = bars.portalCookies(),
                                darkMode = themeStyle == MpeixThemeStyle.DARK || themeStyle == MpeixThemeStyle.OLED,
                                oledMode = themeStyle == MpeixThemeStyle.OLED,
                                onSessionExpired = {
                                    navigator.pop()
                                    barsController.start()
                                },
                                onBack = { navigator.pop() },
                            )
                        }
                        AppRoute.EmployeeSchedules -> SwipeBackContainer(
                            enabled = true,
                            onBack = { navigator.pop() },
                        ) {
                            EmployeeSchedulesScreen(
                                publicService = barsPublicService,
                                onPreviewTeacher = { teacherName ->
                                    navigator.push(
                                        AppRoute.SchedulePreview(
                                            name = teacherName,
                                            type = ScheduleType.PERSON.name,
                                        ),
                                    )
                                },
                                onOpenPortal = { url, title -> navigator.push(AppRoute.BarsPortal(url, title)) },
                                onBack = { navigator.pop() },
                            )
                        }
                        AppRoute.BarsDirectory -> SwipeBackContainer(
                            enabled = true,
                            onBack = { navigator.pop() },
                        ) {
                            BarsDirectoryScreen(
                                publicService = barsPublicService,
                                onOpenPortal = { url, title -> navigator.push(AppRoute.BarsPortal(url, title)) },
                                onBack = { navigator.pop() },
                            )
                        }
                        AppRoute.QrScanner -> SwipeBackContainer(
                            enabled = true,
                            onBack = { navigator.pop() },
                        ) {
                            QrScannerScreen(
                                onOpenPortal = { url, title ->
                                    navigator.pop()
                                    navigator.push(AppRoute.BarsPortal(url, title))
                                },
                                onBack = { navigator.pop() },
                            )
                        }
                        AppRoute.QrPresenter -> SwipeBackContainer(
                            enabled = true,
                            onBack = { navigator.pop() },
                        ) {
                            QrPresenterScreen(
                                onShareUrl = { url ->
                                    shareTextFile(
                                        fileName = QR_LINK_FILE_NAME,
                                        mimeType = PLAIN_TEXT_MIME_TYPE,
                                        content = url,
                                    )
                                },
                                onBack = { navigator.pop() },
                            )
                        }
                        else -> LaunchedEffect(route) { navigator.pop() }
                    }
                }
            }

            BoxWithConstraints(Modifier.fillMaxSize()) {
                if (maxWidth >= NavigationRailBreakpoint) {
                    val consumedStart = WindowInsets.safeDrawing.only(WindowInsetsSides.Start)
                    val contentInsets = if (showNavChrome) {
                        WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + WindowInsetsSides.End)
                    } else {
                        WindowInsets.safeDrawing
                    }
                    Row(Modifier.fillMaxSize()) {
                        if (showNavChrome) {
                            AppNavigationRail(
                                selectedTab = currentTab,
                                onSelect = navigator::selectTab,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .then(
                                    if (showNavChrome) {
                                        Modifier.consumeWindowInsets(consumedStart)
                                    } else {
                                        Modifier
                                    },
                                )
                                .windowInsetsPadding(contentInsets),
                        ) {
                            routeContent()
                        }
                    }
                } else {
                    Scaffold(
                        // Insets are applied once on the content container; the bottom bar handles its own bottom inset.
                        contentWindowInsets = WindowInsets(0, 0, 0, 0),
                        bottomBar = {
                            if (showNavChrome) {
                                AppNavigationBar(
                                    selectedTab = currentTab,
                                    onSelect = navigator::selectTab,
                                )
                            }
                        },
                    ) { padding ->
                        val contentInsets = if (showNavChrome) {
                            WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
                        } else {
                            WindowInsets.safeDrawing
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(padding)
                                .consumeWindowInsets(padding)
                                .windowInsetsPadding(contentInsets),
                        ) {
                            routeContent()
                        }
                    }
                }
                }
            }
        }
    }
}

@Suppress("LongParameterList")
@Composable
private fun RootTabContent(
    tab: RootTab,
    dashboard: DashboardController,
    schedule: ScheduleController,
    notes: NotesController,
    barsController: BarsController,
    mapController: MapController,
    tileLoader: TileLoader,
    offlineDownloader: CampusOfflineDownloader?,
    diskCache: DiskTileCache?,
    reminders: RemindersController,
    favorites: List<SelectedSchedule>,
    selected: SelectedSchedule?,
    themeMode: ThemeMode,
    onThemeChange: (ThemeMode) -> Unit,
    userRole: UserRole,
    onUserRoleChange: (UserRole) -> Unit,
    appLanguage: AppLanguage,
    onAppLanguageChange: (AppLanguage) -> Unit,
    isBarsSignedIn: Boolean,
    onBarsLogout: () -> Unit,
    onExportSchedule: () -> Unit,
    onClearCache: () -> Unit,
    onOpenAboutPrivacy: () -> Unit,
    profileStatusMessage: String?,
    onChooseSchedule: () -> Unit,
    onOpenNotes: () -> Unit,
    onOpenMap: () -> Unit,
    onOpenFreeRooms: () -> Unit,
    onOpenMapFreeRooms: (Long?) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenFavorites: () -> Unit,
    onPreviewSchedule: (SelectedSchedule) -> Unit,
    onOpenBars: () -> Unit,
    onOpenPortal: (url: String, title: String) -> Unit,
    onOpenEmployeeSchedules: () -> Unit,
    onOpenDirectory: () -> Unit,
    onOpenQrScanner: () -> Unit,
    onOpenQrPresenter: () -> Unit,
    onOpenTeacherSchedule: (String) -> Unit,
    onOpenDisciplineNotes: (String) -> Unit,
    onBackFromProfile: () -> Unit,
) {
    when (tab) {
        RootTab.HOME -> DashboardScreen(
            controller = dashboard,
            notes = notes,
            favorites = favorites,
            onChooseSchedule = onChooseSchedule,
            onSelectFavorite = schedule::switchTo,
            onOpenSettings = onOpenSettings,
            onOpenNotes = onOpenNotes,
            onOpenMap = onOpenMap,
            onOpenFreeRooms = onOpenFreeRooms,
            onOpenEmployeeSchedules = onOpenEmployeeSchedules,
            onOpenQr = {
                if (userRole == UserRole.STAFF) {
                    onOpenQrPresenter()
                } else {
                    onOpenQrScanner()
                }
            },
            onOpenSearch = onOpenSearch,
            onOpenFavorites = onOpenFavorites,
        )
        RootTab.SCHEDULE -> ScheduleScreen(
            controller = schedule,
            notes = notes,
            onPreviewSchedule = onPreviewSchedule,
            onOpenBars = onOpenBars,
        )
        RootTab.BARS -> BarsScreen(
            controller = barsController,
            onOpenPortal = onOpenPortal,
            onOpenEmployeeSchedules = onOpenEmployeeSchedules,
            onOpenDirectory = onOpenDirectory,
            onOpenQrScanner = onOpenQrScanner,
            onOpenQrPresenter = onOpenQrPresenter,
            onOpenTeacherSchedule = onOpenTeacherSchedule,
            onOpenDisciplineNotes = onOpenDisciplineNotes,
        )
        RootTab.MAP -> MapScreen(
            controller = mapController,
            tileLoader = tileLoader,
            offlineDownloader = offlineDownloader,
            diskCache = diskCache,
            onOpenFreeRooms = { oid -> onOpenMapFreeRooms(oid) },
        )
        RootTab.PROFILE -> SettingsScreen(
            reminders = reminders,
            hasSchedule = selected != null,
            themeMode = themeMode,
            onThemeChange = onThemeChange,
            onBack = onBackFromProfile,
            userRole = userRole,
            onUserRoleChange = onUserRoleChange,
            appLanguage = appLanguage,
            onAppLanguageChange = onAppLanguageChange,
            isBarsSignedIn = isBarsSignedIn,
            onBarsLogout = onBarsLogout,
            onExportSchedule = onExportSchedule,
            onClearCache = onClearCache,
            onOpenAboutPrivacy = onOpenAboutPrivacy,
            statusMessage = profileStatusMessage,
            showBackButton = false,
        )
    }
}

@Composable
private fun NotesRouteScreen(
    notes: NotesController,
    scheduleName: String?,
    onBack: () -> Unit,
    initialQuery: String = "",
) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(Modifier.fillMaxSize()) {
            TopAppBar(
                title = stringResource(Res.string.notes_title),
                navigationIcon = { BackIconButton(onClick = onBack) },
                windowInsets = WindowInsets(0, 0, 0, 0),
                showDivider = true,
            )
            NotesScreen(
                controller = notes,
                scheduleName = scheduleName,
                initialQuery = initialQuery,
            )
        }
    }
}
