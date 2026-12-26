@file:OptIn(ExperimentalTime::class, ExperimentalMaterial3Api::class)

package kekmech.ru.shared

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.SaveableStateHolder
import androidx.compose.ui.Modifier
import kekmech.ru.feature_bars_shared.BarsController
import kekmech.ru.feature_map_shared.MapController
import kekmech.ru.feature_notes_shared.NotesController
import kekmech.ru.feature_schedule_shared.CampusDirectoryService
import kekmech.ru.feature_schedule_shared.DashboardController
import kekmech.ru.feature_schedule_shared.FavoriteSchedules
import kekmech.ru.feature_schedule_shared.RemindersController
import kekmech.ru.feature_schedule_shared.ScheduleController
import kekmech.ru.feature_schedule_shared.ScheduleService
import kekmech.ru.feature_schedule_shared.ScheduleType
import kekmech.ru.feature_schedule_shared.SelectedSchedule
import kekmech.ru.feature_schedule_shared.WeekLoader
import kekmech.ru.lib_bars_client.BarsApi
import kekmech.ru.lib_bars_client.BarsPublicService
import kekmech.ru.lib_settings.AppLanguage
import kekmech.ru.lib_settings.ThemeMode
import kekmech.ru.lib_settings.UserRole
import kekmech.ru.res_strings_cmp.Res
import kekmech.ru.res_strings_cmp.notes_title
import kekmech.ru.shared.bars.BarsDirectoryScreen
import kekmech.ru.shared.bars.BarsPortalScreen
import kekmech.ru.shared.bars.BarsScreen
import kekmech.ru.shared.bars.EmployeeSchedulesScreen
import kekmech.ru.shared.bars.QrPresenterScreen
import kekmech.ru.shared.bars.QrScannerScreen
import kekmech.ru.shared.dashboard.DashboardScreen
import kekmech.ru.shared.favorites.FavoritesScreen
import kekmech.ru.shared.map.MapDependencies
import kekmech.ru.shared.navigation.AppNavigator
import kekmech.ru.shared.navigation.AppRoute
import kekmech.ru.shared.navigation.RootTab
import kekmech.ru.shared.navigation.SwipeBackContainer
import kekmech.ru.shared.notes.NotesScreen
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
import kekmech.ru.ui_kit_topappbar.TopAppBar
import kekmech.ru.ui_map.CampusOfflineDownloader
import kekmech.ru.ui_map.MapScreen
import kekmech.ru.ui_map.TileLoader
import kekmech.ru.ui_theme.theme.MpeixThemeStyle
import kotlin.time.ExperimentalTime
import kotlinx.coroutines.CoroutineScope
import org.jetbrains.compose.resources.stringResource

private const val ROUTE_CROSSFADE_DURATION_MS = 160
private const val QR_LINK_FILE_NAME = "bars-qr-link.txt"
private const val PLAIN_TEXT_MIME_TYPE = "text/plain"

internal class AppShellControllers(
    val bars: BarsApi,
    val scheduleService: ScheduleService,
    val favorites: FavoriteSchedules,
    val map: MapDependencies,
    val scope: CoroutineScope,
    val navigator: AppNavigator,
    val stateHolder: SaveableStateHolder,
    val schedule: ScheduleController,
    val weekLoader: WeekLoader,
    val campusDirectory: CampusDirectoryService,
    val dashboard: DashboardController,
    val barsController: BarsController,
    val barsPublicService: BarsPublicService,
    val notes: NotesController,
    val mapController: MapController,
    val reminders: RemindersController,
    val tileLoader: TileLoader,
    val offlineDownloader: CampusOfflineDownloader?,
)

internal class AppShellProfileState(
    val themeStyle: MpeixThemeStyle,
    val themeMode: ThemeMode,
    val onThemeChange: (ThemeMode) -> Unit,
    val userRole: UserRole,
    val onUserRoleChange: (UserRole) -> Unit,
    val appLanguage: AppLanguage,
    val onAppLanguageChange: (AppLanguage) -> Unit,
    val isBarsSignedIn: Boolean,
    val onBarsLogout: () -> Unit,
    val onExportSchedule: () -> Unit,
    val onClearCache: () -> Unit,
    val statusMessage: String?,
)

/** Renders the active root tab or pushed sub-route with a short crossfade transition. */
@Composable
internal fun AppRouteContent(
    currentRoute: AppRoute,
    controllers: AppShellControllers,
    profile: AppShellProfileState,
    favoriteList: List<SelectedSchedule>,
    selected: SelectedSchedule?,
    initialFreeRoomsBuildingOid: Long?,
    onOpenFreeRooms: (Long?) -> Unit,
) {
    Crossfade(
        targetState = currentRoute,
        animationSpec = tween(durationMillis = ROUTE_CROSSFADE_DURATION_MS),
        label = "AppRouteTransition",
    ) { route ->
        when (route) {
            is AppRoute.Root -> controllers.stateHolder.SaveableStateProvider(key = route.tab.name) {
                RootTabContent(
                    tab = route.tab,
                    controllers = controllers,
                    profile = profile,
                    favorites = favoriteList,
                    selected = selected,
                    onOpenFreeRooms = onOpenFreeRooms,
                )
            }
            else -> PushedRouteContent(
                route = route,
                controllers = controllers,
                themeStyle = profile.themeStyle,
                selected = selected,
                initialFreeRoomsBuildingOid = initialFreeRoomsBuildingOid,
            )
        }
    }
}

@Composable
private fun RootTabContent(
    tab: RootTab,
    controllers: AppShellControllers,
    profile: AppShellProfileState,
    favorites: List<SelectedSchedule>,
    selected: SelectedSchedule?,
    onOpenFreeRooms: (Long?) -> Unit,
) {
    val navigator = controllers.navigator
    when (tab) {
        RootTab.HOME -> DashboardScreen(
            controller = controllers.dashboard,
            notes = controllers.notes,
            favorites = favorites,
            onChooseSchedule = {
                controllers.schedule.startSearch()
                navigator.selectTab(RootTab.SCHEDULE)
            },
            onSelectFavorite = controllers.schedule::switchTo,
            onOpenSettings = { navigator.selectTab(RootTab.PROFILE) },
            onOpenNotes = { navigator.push(AppRoute.Notes) },
            onOpenMap = { navigator.selectTab(RootTab.MAP) },
            onOpenFreeRooms = { onOpenFreeRooms(null) },
            onOpenEmployeeSchedules = { navigator.push(AppRoute.EmployeeSchedules) },
            onOpenQr = {
                val qrRoute = if (profile.userRole == UserRole.STAFF) {
                    AppRoute.QrPresenter
                } else {
                    AppRoute.QrScanner
                }
                navigator.push(qrRoute)
            },
            onOpenSearch = { navigator.push(AppRoute.GlobalSearch()) },
            onOpenFavorites = { navigator.push(AppRoute.Favorites) },
        )
        RootTab.SCHEDULE -> ScheduleScreen(
            controller = controllers.schedule,
            notes = controllers.notes,
            onPreviewSchedule = { preview ->
                navigator.push(AppRoute.SchedulePreview(name = preview.name, type = preview.type.name))
            },
            onOpenBars = { navigator.selectTab(RootTab.BARS) },
            onOpenAuditorium = { oid, name ->
                navigator.push(
                    AppRoute.AuditoriumSchedule(auditoriumOid = oid, name = name),
                )
            },
            onOpenBuildingFreeRooms = { buildingOid -> onOpenFreeRooms(buildingOid) },
        )
        RootTab.BARS -> BarsScreen(
            controller = controllers.barsController,
            onOpenPortal = { url, title -> navigator.push(AppRoute.BarsPortal(url, title)) },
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
        )
        RootTab.MAP -> MapScreen(
            controller = controllers.mapController,
            tileLoader = controllers.tileLoader,
            offlineDownloader = controllers.offlineDownloader,
            diskCache = controllers.map.diskCache,
            onOpenFreeRooms = { oid -> onOpenFreeRooms(oid) },
        )
        RootTab.PROFILE -> SettingsScreen(
            reminders = controllers.reminders,
            hasSchedule = selected != null,
            themeMode = profile.themeMode,
            onThemeChange = profile.onThemeChange,
            onBack = { navigator.handleBack() },
            userRole = profile.userRole,
            onUserRoleChange = profile.onUserRoleChange,
            appLanguage = profile.appLanguage,
            onAppLanguageChange = profile.onAppLanguageChange,
            isBarsSignedIn = profile.isBarsSignedIn,
            onBarsLogout = profile.onBarsLogout,
            onExportSchedule = profile.onExportSchedule,
            onClearCache = profile.onClearCache,
            onOpenAboutPrivacy = { navigator.push(AppRoute.AboutPrivacy) },
            statusMessage = profile.statusMessage,
            showBackButton = false,
        )
    }
}

@Composable
private fun PushedRouteContent(
    route: AppRoute,
    controllers: AppShellControllers,
    themeStyle: MpeixThemeStyle,
    selected: SelectedSchedule?,
    initialFreeRoomsBuildingOid: Long?,
) {
    val navigator = controllers.navigator
    when (route) {
        AppRoute.Notes -> NotesRouteContainer(controllers, selected?.name, "")
        is AppRoute.NotesFiltered -> NotesRouteContainer(controllers, selected?.name, route.initialQuery)
        AppRoute.Favorites -> SwipeBackContainer(enabled = true, onBack = { navigator.pop() }) {
            FavoritesScreen(
                favorites = controllers.favorites,
                selected = selected,
                onSelect = { chosen ->
                    controllers.schedule.switchTo(chosen)
                    navigator.pop()
                    navigator.selectTab(RootTab.SCHEDULE)
                },
                onAddSchedule = {
                    controllers.schedule.startSearch()
                    navigator.pop()
                    navigator.selectTab(RootTab.SCHEDULE)
                },
                onBack = { navigator.pop() },
            )
        }
        is AppRoute.GlobalSearch -> GlobalSearchRoute(route.initialQuery, controllers)
        is AppRoute.SchedulePreview -> SchedulePreviewRoute(route, controllers)
        AppRoute.AboutPrivacy -> SwipeBackContainer(enabled = true, onBack = { navigator.pop() }) {
            AboutPrivacyScreen(onBack = { navigator.pop() })
        }
        AppRoute.FreeAuditoriums -> FreeAuditoriumsRoute(controllers, initialFreeRoomsBuildingOid)
        is AppRoute.AuditoriumSchedule -> SwipeBackContainer(enabled = true, onBack = { navigator.pop() }) {
            AuditoriumScheduleScreen(
                auditoriumOid = route.auditoriumOid.toLongOrNull() ?: 0L,
                name = route.name,
                scheduleService = controllers.scheduleService,
                onBack = { navigator.pop() },
            )
        }
        is AppRoute.BarsPortal -> SwipeBackContainer(enabled = true, onBack = { navigator.pop() }) {
            BarsPortalScreen(
                url = route.url,
                title = route.title,
                cookies = controllers.bars.portalCookies(),
                darkMode = themeStyle == MpeixThemeStyle.DARK || themeStyle == MpeixThemeStyle.OLED,
                oledMode = themeStyle == MpeixThemeStyle.OLED,
                onSessionExpired = {
                    navigator.pop()
                    controllers.barsController.start()
                },
                onBack = { navigator.pop() },
            )
        }
        AppRoute.EmployeeSchedules -> EmployeeSchedulesRoute(controllers)
        AppRoute.BarsDirectory -> SwipeBackContainer(enabled = true, onBack = { navigator.pop() }) {
            BarsDirectoryScreen(
                publicService = controllers.barsPublicService,
                onOpenPortal = { url, title -> navigator.push(AppRoute.BarsPortal(url, title)) },
                onBack = { navigator.pop() },
            )
        }
        AppRoute.QrScanner -> SwipeBackContainer(enabled = true, onBack = { navigator.pop() }) {
            QrScannerScreen(
                onOpenPortal = { url, title ->
                    navigator.pop()
                    navigator.push(AppRoute.BarsPortal(url, title))
                },
                onBack = { navigator.pop() },
            )
        }
        AppRoute.QrPresenter -> SwipeBackContainer(enabled = true, onBack = { navigator.pop() }) {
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

@Composable
private fun NotesRouteContainer(
    controllers: AppShellControllers,
    scheduleName: String?,
    initialQuery: String,
) {
    val navigator = controllers.navigator
    SwipeBackContainer(enabled = true, onBack = { navigator.pop() }) {
        NotesRouteScreen(
            notes = controllers.notes,
            scheduleName = scheduleName,
            initialQuery = initialQuery,
            onBack = { navigator.pop() },
        )
    }
}

@Composable
private fun GlobalSearchRoute(
    initialQuery: String,
    controllers: AppShellControllers,
) {
    val navigator = controllers.navigator
    SwipeBackContainer(enabled = true, onBack = { navigator.pop() }) {
        val searchController = remember(
            initialQuery,
            controllers.scheduleService,
            controllers.map.markers,
            controllers.notes,
        ) {
            GlobalSearchController(
                scheduleService = controllers.scheduleService,
                markers = controllers.map.markers,
                notes = controllers.notes,
                scope = controllers.scope,
                initialQuery = initialQuery,
            )
        }
        LaunchedEffect(searchController) { searchController.start() }
        GlobalSearchScreen(
            controller = searchController,
            onSelectSchedule = { chosen ->
                controllers.schedule.switchTo(chosen)
                navigator.pop()
                navigator.selectTab(RootTab.SCHEDULE)
            },
            onPreviewSchedule = { preview ->
                navigator.push(AppRoute.SchedulePreview(name = preview.name, type = preview.type.name))
            },
            onSelectMarker = { marker ->
                controllers.mapController.openTab(marker.type)
                controllers.mapController.select(marker, focus = true)
                navigator.pop()
                navigator.selectTab(RootTab.MAP)
            },
            onOpenNotes = { navigator.push(AppRoute.Notes) },
            onBack = { navigator.pop() },
        )
    }
}

@Composable
private fun SchedulePreviewRoute(
    route: AppRoute.SchedulePreview,
    controllers: AppShellControllers,
) {
    val navigator = controllers.navigator
    SwipeBackContainer(enabled = true, onBack = { navigator.pop() }) {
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
            weekLoader = controllers.weekLoader,
            favorites = controllers.favorites,
            onSetPrimary = { chosen ->
                controllers.schedule.switchTo(chosen)
                navigator.resetTab(navigator.currentTab)
                navigator.replaceRoot(RootTab.SCHEDULE)
            },
            onBack = { navigator.pop() },
        )
    }
}

@Composable
private fun FreeAuditoriumsRoute(
    controllers: AppShellControllers,
    initialBuildingOid: Long?,
) {
    val navigator = controllers.navigator
    SwipeBackContainer(enabled = true, onBack = { navigator.pop() }) {
        val controller = remember(
            controllers.campusDirectory,
            controllers.scheduleService,
            controllers.scope,
            initialBuildingOid,
        ) {
            FreeAuditoriumsController(
                directory = controllers.campusDirectory,
                scheduleService = controllers.scheduleService,
                scope = controllers.scope,
                initialBuildingOid = initialBuildingOid,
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
            onBack = { navigator.pop() },
        )
    }
}

@Composable
private fun EmployeeSchedulesRoute(controllers: AppShellControllers) {
    val navigator = controllers.navigator
    SwipeBackContainer(enabled = true, onBack = { navigator.pop() }) {
        EmployeeSchedulesScreen(
            publicService = controllers.barsPublicService,
            onPreviewTeacher = { teacherName ->
                navigator.push(
                    AppRoute.SchedulePreview(name = teacherName, type = ScheduleType.PERSON.name),
                )
            },
            onOpenPortal = { url, title -> navigator.push(AppRoute.BarsPortal(url, title)) },
            onBack = { navigator.pop() },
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
