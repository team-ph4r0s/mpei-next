@file:OptIn(ExperimentalTime::class, ExperimentalComposeUiApi::class, ExperimentalMaterial3Api::class)

package kekmech.ru.shared

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.SaveableStateHolder
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import kekmech.ru.feature_bars_shared.BarsController
import kekmech.ru.feature_bars_shared.BarsUiState
import kekmech.ru.feature_map_shared.MapController
import kekmech.ru.feature_notes_shared.NotesController
import kekmech.ru.feature_schedule_shared.CampusDirectoryService
import kekmech.ru.feature_schedule_shared.DashboardController
import kekmech.ru.feature_schedule_shared.IcsExporter
import kekmech.ru.feature_schedule_shared.RemindersController
import kekmech.ru.feature_schedule_shared.ScheduleCache
import kekmech.ru.feature_schedule_shared.ScheduleController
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
import kekmech.ru.res_strings_cmp.shell_status_bars_signed_out
import kekmech.ru.res_strings_cmp.shell_status_cache_clear_failed
import kekmech.ru.res_strings_cmp.shell_status_cache_cleared
import kekmech.ru.res_strings_cmp.shell_status_export_failed
import kekmech.ru.res_strings_cmp.shell_status_file_ready
import kekmech.ru.res_strings_cmp.shell_status_preparing_file
import kekmech.ru.res_strings_cmp.shell_status_select_schedule_first
import kekmech.ru.res_strings_cmp.shell_status_share_failed
import kekmech.ru.shared.navigation.AppNavigator
import kekmech.ru.shared.navigation.AppRoute
import kekmech.ru.shared.navigation.DeepLinkQueue
import kekmech.ru.shared.navigation.DeepLinkRouter
import kekmech.ru.shared.navigation.PlatformBackHandler
import kekmech.ru.shared.navigation.RootTab
import kekmech.ru.shared.onboarding.CmpOnboardingScreen
import kekmech.ru.shared.platform.shareTextFile
import kekmech.ru.ui_kit_navigationbar.NavigationRailBreakpoint
import kekmech.ru.ui_map.CampusOfflineDownloader
import kekmech.ru.ui_map.DiskTileCache
import kekmech.ru.ui_map.TileLoader
import kekmech.ru.ui_theme.theme.MpeixTheme
import kekmech.ru.ui_theme.theme.MpeixThemeStyle
import kotlin.time.ExperimentalTime
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private const val ICS_MIME_TYPE = "text/calendar"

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
    val userSettings = remember(dependencies.settings) { UserSettings(dependencies.settings) }
    var themeMode by remember { mutableStateOf(dependencies.themeSettings.mode) }
    var userRole by remember { mutableStateOf(userSettings.role) }
    var appLanguage by remember { mutableStateOf(userSettings.language) }
    var onboardingCompleted by remember { mutableStateOf(userSettings.onboardingCompleted) }
    val themeStyle = resolveThemeStyle(themeMode, isSystemInDarkTheme())

    MpeixTheme(themeStyle = themeStyle) {
        if (!onboardingCompleted) {
            OnboardingShell(
                dependencies = dependencies,
                userSettings = userSettings,
                initialRole = userRole,
                initialLanguage = appLanguage,
                onLanguageChanged = { lang ->
                    appLanguage = lang
                    onLanguageChanged(lang)
                },
                onComplete = { selected, role, lang ->
                    userRole = role
                    userSettings.role = role
                    appLanguage = lang
                    userSettings.language = lang
                    onLanguageChanged(lang)
                    if (selected != null) dependencies.scheduleCache.saveSelected(selected)
                    userSettings.onboardingCompleted = true
                    onboardingCompleted = true
                },
            )
        } else {
            AppMainShell(
                dependencies = dependencies,
                themeStyle = themeStyle,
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
            )
        }
    }
}

private fun resolveThemeStyle(themeMode: ThemeMode, isSystemDark: Boolean): MpeixThemeStyle =
    when (themeMode) {
        ThemeMode.SYSTEM -> if (isSystemDark) MpeixThemeStyle.DARK else MpeixThemeStyle.LIGHT
        ThemeMode.LIGHT -> MpeixThemeStyle.LIGHT
        ThemeMode.DARK -> MpeixThemeStyle.DARK
        ThemeMode.OLED -> MpeixThemeStyle.OLED
    }

@Composable
private fun OnboardingShell(
    dependencies: AppDependencies,
    userSettings: UserSettings,
    initialRole: UserRole,
    initialLanguage: AppLanguage,
    onLanguageChanged: (AppLanguage) -> Unit,
    onComplete: (SelectedSchedule?, UserRole, AppLanguage) -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MpeixTheme.palette.background,
    ) {
        CmpOnboardingScreen(
            scheduleService = dependencies.scheduleService,
            initialRole = initialRole,
            initialLanguage = initialLanguage,
            onLanguageChange = { lang ->
                userSettings.language = lang
                onLanguageChanged(lang)
            },
            onComplete = onComplete,
        )
    }
}

@Composable
private fun AppMainShell(
    dependencies: AppDependencies,
    themeStyle: MpeixThemeStyle,
    themeMode: ThemeMode,
    onThemeChange: (ThemeMode) -> Unit,
    userRole: UserRole,
    onUserRoleChange: (UserRole) -> Unit,
    appLanguage: AppLanguage,
    onAppLanguageChange: (AppLanguage) -> Unit,
) {
    // No global imePadding() here so opening the keyboard never lifts the bottom navigation bar.
    Surface(Modifier.fillMaxSize()) {
        val scope = rememberCoroutineScope()
        val navigator = remember { AppNavigator() }
        val stateHolder = rememberSaveableStateHolder()
        val controllers = rememberAppShellControllers(dependencies, scope, navigator, stateHolder)
        val scheduleCache = dependencies.scheduleCache
        val favorites = dependencies.favorites
        var profileStatusMessageRes by remember { mutableStateOf<StringResource?>(null) }
        var initialFreeRoomsBuildingOid by remember { mutableStateOf<Long?>(null) }

        val barsState by controllers.barsController.state.collectAsState()
        val isBarsSignedIn = barsState is BarsUiState.Content
        val scheduleState by controllers.schedule.state.collectAsState()
        // While searching for another schedule, the previously selected schedule stays active.
        val selected = when (val state = scheduleState) {
            is ScheduleUiState.Week -> state.selected
            is ScheduleUiState.Search -> if (state.canCancel) scheduleCache.selected() else null
        }
        val currentTab = navigator.currentTab
        val currentRoute = navigator.currentRoute
        val showNavChrome = currentRoute is AppRoute.Root

        // Favorites can change from the schedule tab or FavoritesScreen, so refresh on route/tab/schedule changes.
        val favoriteList = remember(currentTab, currentRoute, selected) { favorites.list() }

        AppShellSideEffects(
            dependencies = dependencies,
            controllers = controllers,
            selected = selected,
            currentTab = currentTab,
            currentRoute = currentRoute,
            onClearProfileStatus = { profileStatusMessageRes = null },
            onResetFreeRoomsBuilding = { initialFreeRoomsBuildingOid = null },
        )

        val searchCanCancel = (scheduleState as? ScheduleUiState.Search)?.canCancel == true
        val shouldCancelScheduleSearch =
            !navigator.canPop && currentTab == RootTab.SCHEDULE && searchCanCancel
        PlatformBackHandler(enabled = shouldCancelScheduleSearch) {
            controllers.schedule.cancelSearch()
        }
        PlatformBackHandler(
            enabled = !shouldCancelScheduleSearch && (navigator.canPop || currentTab != RootTab.HOME),
        ) {
            navigator.handleBack()
        }

        val profileState = AppShellProfileState(
            themeStyle = themeStyle,
            themeMode = themeMode,
            onThemeChange = onThemeChange,
            userRole = userRole,
            onUserRoleChange = onUserRoleChange,
            appLanguage = appLanguage,
            onAppLanguageChange = onAppLanguageChange,
            isBarsSignedIn = isBarsSignedIn,
            onBarsLogout = {
                controllers.barsController.signOut()
                profileStatusMessageRes = Res.string.shell_status_bars_signed_out
            },
            onExportSchedule = {
                exportCurrentSchedule(
                    target = selected,
                    weekLoader = controllers.weekLoader,
                    scope = scope,
                    onStatus = { profileStatusMessageRes = it },
                )
            },
            onClearCache = {
                clearAppCache(
                    scheduleCache = scheduleCache,
                    tileLoader = controllers.tileLoader,
                    campusDirectory = controllers.campusDirectory,
                    diskCache = dependencies.map.diskCache,
                    scope = scope,
                    onStatus = { profileStatusMessageRes = it },
                )
            },
            statusMessage = profileStatusMessageRes?.let { stringResource(it) },
        )

        AppShellScaffold(
            showNavChrome = showNavChrome,
            currentTab = currentTab,
            onSelectTab = navigator::selectTab,
        ) {
            AppRouteContent(
                currentRoute = currentRoute,
                controllers = controllers,
                profile = profileState,
                favoriteList = favoriteList,
                selected = selected,
                initialFreeRoomsBuildingOid = initialFreeRoomsBuildingOid,
                onOpenFreeRooms = { oid ->
                    initialFreeRoomsBuildingOid = oid
                    navigator.push(AppRoute.FreeAuditoriums)
                },
            )
        }
    }
}

@Composable
private fun rememberAppShellControllers(
    dependencies: AppDependencies,
    scope: CoroutineScope,
    navigator: AppNavigator,
    stateHolder: SaveableStateHolder,
): AppShellControllers {
    val scheduleService = dependencies.scheduleService
    val scheduleCache = dependencies.scheduleCache
    val favorites = dependencies.favorites
    val map = dependencies.map
    val schedule = remember(scheduleService, scheduleCache, favorites) {
        ScheduleController(scheduleService, scheduleCache, favorites, scope)
    }
    val weekLoader = remember(scheduleService, scheduleCache) {
        WeekLoader(scheduleService, scheduleCache)
    }
    val campusDirectory = remember(scheduleService, dependencies.settings) {
        scheduleService.createDirectoryService(dependencies.settings)
    }
    val dashboard = remember(weekLoader) { DashboardController(weekLoader, scope) }
    val barsController = remember(dependencies.bars) { BarsController(dependencies.bars, scope) }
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
    val notes = remember(dependencies.notesStore) { NotesController(dependencies.notesStore) }
    val mapController = remember(map) { MapController(map.markers, map.settings, scope) }
    val reminders = remember(weekLoader, dependencies.reminderScheduler) {
        RemindersController(
            settings = dependencies.reminderSettings,
            changeSettings = dependencies.changeSettings,
            scheduler = dependencies.reminderScheduler,
            loadWeek = { selectedSchedule, offset -> weekLoader.load(selectedSchedule, offset).schedule },
            scope = scope,
        )
    }
    val tileLoader = remember(map) { TileLoader(scope, map.tiles, diskCache = map.diskCache) }
    val offlineDownloader = remember(map, scope) {
        map.diskCache?.let { CampusOfflineDownloader(map.tiles, it, scope) }
    }
    return remember(
        dependencies,
        scope,
        navigator,
        stateHolder,
        schedule,
        weekLoader,
        campusDirectory,
        dashboard,
        barsController,
        barsPublicService,
        notes,
        mapController,
        reminders,
        tileLoader,
        offlineDownloader,
    ) {
        AppShellControllers(
            bars = dependencies.bars,
            scheduleService = scheduleService,
            favorites = favorites,
            map = map,
            scope = scope,
            navigator = navigator,
            stateHolder = stateHolder,
            schedule = schedule,
            weekLoader = weekLoader,
            campusDirectory = campusDirectory,
            dashboard = dashboard,
            barsController = barsController,
            barsPublicService = barsPublicService,
            notes = notes,
            mapController = mapController,
            reminders = reminders,
            tileLoader = tileLoader,
            offlineDownloader = offlineDownloader,
        )
    }
}

@Composable
private fun AppShellSideEffects(
    dependencies: AppDependencies,
    controllers: AppShellControllers,
    selected: SelectedSchedule?,
    currentTab: RootTab,
    currentRoute: AppRoute,
    onClearProfileStatus: () -> Unit,
    onResetFreeRoomsBuilding: () -> Unit,
) {
    LaunchedEffect(currentTab) {
        if (currentTab != RootTab.PROFILE) onClearProfileStatus()
    }
    val pendingDeepLink by DeepLinkQueue.pending.collectAsState()
    LaunchedEffect(pendingDeepLink) {
        val rawUri = DeepLinkQueue.consume() ?: return@LaunchedEffect
        val targetRoute = DeepLinkRouter.parse(rawUri) ?: return@LaunchedEffect
        when (targetRoute) {
            is AppRoute.Root -> controllers.navigator.selectTab(targetRoute.tab)
            AppRoute.FreeAuditoriums -> {
                onResetFreeRoomsBuilding()
                controllers.navigator.push(targetRoute)
            }
            else -> controllers.navigator.push(targetRoute)
        }
    }
    // Reload from store on schedule/navigation changes so background Room migration appears immediately.
    LaunchedEffect(controllers.notes, selected?.name, currentTab, currentRoute) {
        controllers.notes.setSchedule(selected?.name)
    }
    // Reload dashboard whenever Home becomes active so relative "now" labels stay fresh.
    LaunchedEffect(controllers.dashboard, selected, currentTab) {
        if (currentTab == RootTab.HOME) controllers.dashboard.show(selected)
    }
    // Refresh schedule changes and reminders on launch and when the selected schedule changes.
    LaunchedEffect(controllers.reminders, selected) {
        controllers.reminders.attach(selected)
        if (selected == null) controllers.reminders.sync(null) else dependencies.backgroundSync.run()
    }
    LaunchedEffect(controllers.schedule) { controllers.schedule.start() }
    LaunchedEffect(controllers.barsController) { controllers.barsController.start() }
}

private fun exportCurrentSchedule(
    target: SelectedSchedule?,
    weekLoader: WeekLoader,
    scope: CoroutineScope,
    onStatus: (StringResource) -> Unit,
) {
    if (target == null) {
        onStatus(Res.string.shell_status_select_schedule_first)
        return
    }
    onStatus(Res.string.shell_status_preparing_file)
    scope.launch {
        try {
            val loaded = weekLoader.load(target, 0)
            val ics = IcsExporter.export(loaded.schedule)
            val fileName = IcsExporter.suggestedFileName(loaded.schedule)
            val shared = shareTextFile(fileName, ICS_MIME_TYPE, ics)
            onStatus(
                if (shared) Res.string.shell_status_file_ready else Res.string.shell_status_share_failed,
            )
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (@Suppress("TooGenericExceptionCaught") _: Exception) {
            onStatus(Res.string.shell_status_export_failed)
        }
    }
}

private fun clearAppCache(
    scheduleCache: ScheduleCache,
    tileLoader: TileLoader,
    campusDirectory: CampusDirectoryService,
    diskCache: DiskTileCache?,
    scope: CoroutineScope,
    onStatus: (StringResource) -> Unit,
) {
    val cleared = runCatching { scheduleCache.clearWeeks() }.isSuccess
    tileLoader.clearMemoryCache()
    onStatus(
        if (cleared) Res.string.shell_status_cache_cleared else Res.string.shell_status_cache_clear_failed,
    )
    scope.launch {
        runCatching { campusDirectory.clearCache() }
            .onFailure { error ->
                if (error is CancellationException) throw error
                onStatus(Res.string.shell_status_cache_clear_failed)
            }
        runCatching { withContext(Dispatchers.Default) { diskCache?.clear() } }
            .onFailure { error ->
                if (error is CancellationException) throw error
                onStatus(Res.string.shell_status_cache_clear_failed)
            }
    }
}

@Composable
private fun AppShellScaffold(
    showNavChrome: Boolean,
    currentTab: RootTab,
    onSelectTab: (RootTab) -> Unit,
    content: @Composable () -> Unit,
) {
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
                    AppNavigationRail(selectedTab = currentTab, onSelect = onSelectTab)
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .then(if (showNavChrome) Modifier.consumeWindowInsets(consumedStart) else Modifier)
                        .windowInsetsPadding(contentInsets),
                ) {
                    content()
                }
            }
        } else {
            Scaffold(
                // Insets are applied once on the content container; the bottom bar handles its own bottom inset.
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                bottomBar = {
                    if (showNavChrome) {
                        AppNavigationBar(selectedTab = currentTab, onSelect = onSelectTab)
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
                    content()
                }
            }
        }
    }
}
