package kekmech.ru.shared.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kekmech.ru.ext_datetime.moscowDateTime
import kekmech.ru.feature_notes_shared.Note
import kekmech.ru.feature_notes_shared.NotesController
import kekmech.ru.feature_schedule_shared.DashboardController
import kekmech.ru.feature_schedule_shared.DashboardUiState
import kekmech.ru.feature_schedule_shared.SelectedSchedule
import kekmech.ru.feature_schedule_shared.UPCOMING_DAYS
import kekmech.ru.feature_schedule_shared.UpcomingClass
import kekmech.ru.feature_schedule_shared.WeekOfSemester
import kekmech.ru.feature_schedule_shared.firstDayClasses
import kekmech.ru.feature_schedule_shared.formatTimeLeft
import kekmech.ru.feature_schedule_shared.isLunchTime
import kekmech.ru.feature_schedule_shared.minutesUntilStart
import kekmech.ru.feature_schedule_shared.upcomingCaption
import kekmech.ru.res_strings_cmp.Res
import kekmech.ru.res_strings_cmp.dash_action_choose_schedule
import kekmech.ru.res_strings_cmp.dash_action_manage
import kekmech.ru.res_strings_cmp.dash_action_retry
import kekmech.ru.res_strings_cmp.dash_action_show_all
import kekmech.ru.res_strings_cmp.dash_cd_settings
import kekmech.ru.res_strings_cmp.dash_empty_schedule_subtitle
import kekmech.ru.res_strings_cmp.dash_empty_schedule_title
import kekmech.ru.res_strings_cmp.dash_error_schedule_title
import kekmech.ru.res_strings_cmp.dash_favorites_header
import kekmech.ru.res_strings_cmp.dash_favorites_subtitle
import kekmech.ru.res_strings_cmp.dash_notes_empty_subtitle
import kekmech.ru.res_strings_cmp.dash_notes_empty_title
import kekmech.ru.res_strings_cmp.dash_notes_header
import kekmech.ru.res_strings_cmp.dash_title_home
import kekmech.ru.res_strings_cmp.dash_upcoming_empty_subtitle
import kekmech.ru.res_strings_cmp.dash_upcoming_empty_title
import kekmech.ru.res_strings_cmp.dash_upcoming_header
import kekmech.ru.res_strings_cmp.dash_upcoming_in_progress
import kekmech.ru.res_strings_cmp.dash_upcoming_starts_in
import kekmech.ru.res_strings_cmp.dash_upcoming_until
import kekmech.ru.res_strings_cmp.dash_week_non_studying
import kekmech.ru.res_strings_cmp.dash_week_studying
import kekmech.ru.shared.NoteCard
import kekmech.ru.shared.schedule.dayTitle
import kekmech.ru.shared.schedule.formatTime
import kekmech.ru.ui_icons.MpeiIcons
import kekmech.ru.ui_shimmer.MpeiEmptyState
import kekmech.ru.ui_shimmer.MpeiErrorState
import kekmech.ru.ui_shimmer.MpeiSkeletonCard
import kekmech.ru.ui_theme.theme.MpeixTheme
import kotlin.time.ExperimentalTime
import kotlinx.coroutines.delay
import kotlinx.datetime.LocalDateTime
import org.jetbrains.compose.resources.stringResource

private val ScreenHorizontalPadding = 16.dp
private val ScreenVerticalPadding = 12.dp
private val SectionSpacing = 12.dp
private val EmptyIconSize = 32.dp
private val MinTouchTarget = 48.dp
private const val SKELETON_CARD_COUNT = 2
private const val SKELETON_CARD_LINES = 3
private const val COUNTDOWN_REFRESH_MS = 30_000L

/**
 * The home screen, the same blocks as on Android: the day and the week of the semester, the search, the chosen schedule,
 * quick campus tools, the lunch break, the classes that go now and come next with the time left, the notes of the week
 * and the favorites.
 *
 * @param favorites the schedules that the student has marked, to switch between them with a tap
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalTime::class)
@Suppress("LongParameterList")
@Composable
public fun DashboardScreen(
    controller: DashboardController,
    notes: NotesController,
    favorites: List<SelectedSchedule>,
    onChooseSchedule: () -> Unit,
    onSelectFavorite: (SelectedSchedule) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenNotes: () -> Unit,
    onOpenMap: () -> Unit,
    onOpenFreeRooms: () -> Unit = onChooseSchedule,
    onOpenEmployeeSchedules: () -> Unit = {},
    onOpenQr: () -> Unit = {},
    onOpenSchedule: () -> Unit = onChooseSchedule,
    onOpenSearch: () -> Unit = onChooseSchedule,
    onOpenFavorites: () -> Unit = onChooseSchedule,
) {
    val state by controller.state.collectAsState()
    val noteList by notes.notes.collectAsState()
    val palette = MpeixTheme.palette
    var now by remember { mutableStateOf(moscowDateTime()) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(COUNTDOWN_REFRESH_MS)
            now = moscowDateTime()
        }
    }

    PullToRefreshBox(
        isRefreshing = (state as? DashboardUiState.Content)?.isRefreshing == true,
        onRefresh = controller::refresh,
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background),
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                horizontal = ScreenHorizontalPadding,
                vertical = ScreenVerticalPadding,
            ),
            verticalArrangement = Arrangement.spacedBy(SectionSpacing),
        ) {
            when (val current = state) {
                DashboardUiState.NoSchedule -> noScheduleItems(
                    onChooseSchedule = onChooseSchedule,
                    onOpenSearch = onOpenSearch,
                    onOpenSettings = onOpenSettings,
                    onOpenFreeRooms = onOpenFreeRooms,
                    onOpenEmployeeSchedules = onOpenEmployeeSchedules,
                    onOpenQr = onOpenQr,
                    onOpenNotes = onOpenNotes,
                )
                is DashboardUiState.Loading -> loadingItems(
                    selected = current.selected,
                    onChooseSchedule = onChooseSchedule,
                    onOpenSearch = onOpenSearch,
                    onOpenSettings = onOpenSettings,
                )
                is DashboardUiState.Failed -> failedItems(
                    selected = current.selected,
                    message = current.message,
                    onChooseSchedule = onChooseSchedule,
                    onOpenSearch = onOpenSearch,
                    onOpenSettings = onOpenSettings,
                    onRetry = controller::refresh,
                )
                is DashboardUiState.Content -> contentItems(
                    state = current,
                    now = now,
                    notes = noteList,
                    favorites = favorites,
                    onChooseSchedule = onChooseSchedule,
                    onOpenSearch = onOpenSearch,
                    onOpenFavorites = onOpenFavorites,
                    onSelectFavorite = onSelectFavorite,
                    onOpenSettings = onOpenSettings,
                    onOpenNotes = onOpenNotes,
                    onOpenMap = onOpenMap,
                    onOpenFreeRooms = onOpenFreeRooms,
                    onOpenEmployeeSchedules = onOpenEmployeeSchedules,
                    onOpenQr = onOpenQr,
                    onOpenSchedule = onOpenSchedule,
                )
            }
        }
    }
}

private fun LazyListScope.noScheduleItems(
    onChooseSchedule: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenFreeRooms: () -> Unit,
    onOpenEmployeeSchedules: () -> Unit,
    onOpenQr: () -> Unit,
    onOpenNotes: () -> Unit,
) {
    item(key = "topbar") {
        TopBar(
            title = stringResource(Res.string.dash_title_home),
            subtitle = null,
            onOpenSettings = onOpenSettings,
        )
    }
    item(key = "search") {
        SearchField(onClick = onOpenSearch)
    }
    item(key = "empty_schedule") {
        MpeiEmptyState(
            title = stringResource(Res.string.dash_empty_schedule_title),
            subtitle = stringResource(Res.string.dash_empty_schedule_subtitle),
            icon = {
                Icon(
                    imageVector = MpeiIcons.Schedule,
                    contentDescription = null,
                    modifier = Modifier.size(EmptyIconSize),
                    tint = MpeixTheme.palette.contentVariant,
                )
            },
        )
    }
    item(key = "choose_schedule_cta") {
        PrimaryDashboardButton(
            text = stringResource(Res.string.dash_action_choose_schedule),
            onClick = onChooseSchedule,
        )
    }
    item(key = "quick_tools") {
        QuickToolsGrid(
            onOpenFreeRooms,
            onOpenEmployeeSchedules,
            onOpenQr,
            onOpenNotes,
        )
    }
}

private fun LazyListScope.loadingItems(
    selected: SelectedSchedule,
    onChooseSchedule: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    item(key = "topbar") {
        TopBar(
            title = stringResource(Res.string.dash_title_home),
            subtitle = null,
            onOpenSettings = onOpenSettings,
        )
    }
    item(key = "search") {
        SearchField(onClick = onOpenSearch)
    }
    item(key = "schedule_card") {
        ScheduleCard(selected = selected, onClick = onChooseSchedule)
    }
    items(count = SKELETON_CARD_COUNT, key = { index -> "skeleton_$index" }) {
        MpeiSkeletonCard(lines = SKELETON_CARD_LINES)
    }
}

private fun LazyListScope.failedItems(
    selected: SelectedSchedule,
    message: String,
    onChooseSchedule: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    onRetry: () -> Unit,
) {
    item(key = "topbar") {
        TopBar(
            title = stringResource(Res.string.dash_title_home),
            subtitle = null,
            onOpenSettings = onOpenSettings,
        )
    }
    item(key = "search") {
        SearchField(onClick = onOpenSearch)
    }
    item(key = "schedule_card") {
        ScheduleCard(selected = selected, onClick = onChooseSchedule)
    }
    item(key = "error") {
        MpeiErrorState(
            title = stringResource(Res.string.dash_error_schedule_title),
            message = message,
            retryLabel = stringResource(Res.string.dash_action_retry),
            onRetry = onRetry,
            icon = {
                Icon(
                    imageVector = MpeiIcons.Error,
                    contentDescription = null,
                    modifier = Modifier.size(EmptyIconSize),
                    tint = MpeixTheme.palette.error,
                )
            },
        )
    }
}

@Suppress("LongParameterList")
private fun LazyListScope.contentItems(
    state: DashboardUiState.Content,
    now: LocalDateTime,
    notes: List<Note>,
    favorites: List<SelectedSchedule>,
    onChooseSchedule: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenFavorites: () -> Unit,
    onSelectFavorite: (SelectedSchedule) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenNotes: () -> Unit,
    onOpenMap: () -> Unit,
    onOpenFreeRooms: () -> Unit,
    onOpenEmployeeSchedules: () -> Unit,
    onOpenQr: () -> Unit,
    onOpenSchedule: () -> Unit,
) {
    item(key = "topbar") {
        TopBar(
            title = dayTitle(state.today),
            subtitle = weekText(state.weekOfSemester),
            onOpenSettings = onOpenSettings,
        )
    }
    item(key = "search") {
        SearchField(onClick = onOpenSearch)
    }
    item(key = "schedule_card") {
        ScheduleCard(selected = state.selected, onClick = onChooseSchedule)
    }
    item(key = "quick_tools") {
        QuickToolsGrid(
            onOpenFreeRooms,
            onOpenEmployeeSchedules,
            onOpenQr,
            onOpenNotes,
        )
    }
    if (state.offline) {
        item(key = "offline_banner") {
            OfflineBanner()
        }
    }
    if (isLunchTime(now.time)) {
        item(key = "lunch_banner") {
            LunchBanner(onClick = onOpenMap)
        }
    }

    upcomingSection(
        state = state,
        now = now,
        notes = notes,
        onOpenSchedule = onOpenSchedule,
    )
    notesSection(
        state = state,
        notes = notes,
        onOpenNotes = onOpenNotes,
    )
    if (favorites.isNotEmpty()) {
        item(key = "favorites_header") {
            SectionHeader(
                title = stringResource(Res.string.dash_favorites_header),
                subtitle = stringResource(Res.string.dash_favorites_subtitle),
                action = stringResource(Res.string.dash_action_manage),
                onAction = onOpenFavorites,
            )
        }
        item(key = "favorites_strip") {
            FavoritesStrip(
                favorites = favorites,
                selected = state.selected,
                onSelect = onSelectFavorite,
                onManage = onOpenFavorites,
            )
        }
    }
}

private fun LazyListScope.upcomingSection(
    state: DashboardUiState.Content,
    now: LocalDateTime,
    notes: List<Note>,
    onOpenSchedule: () -> Unit,
) {
    item(key = "upcoming_header") {
        SectionHeader(
            title = stringResource(Res.string.dash_upcoming_header),
            subtitle = state.upcoming.firstOrNull()?.let { upcomingCaption(state.today, it.date) },
        )
    }
    if (state.upcoming.isEmpty()) {
        item(key = "upcoming_empty") {
            EmptySectionCard(
                title = stringResource(Res.string.dash_upcoming_empty_title),
                subtitle = stringResource(Res.string.dash_upcoming_empty_subtitle, UPCOMING_DAYS),
                icon = MpeiIcons.Calendar,
            )
        }
        return
    }
    val firstDay = firstDayClasses(state.upcoming)
    val first = state.upcoming.first()
    val firstStart = LocalDateTime(first.date, first.classes.time.start)
    val firstEnd = LocalDateTime(first.date, first.classes.time.end)
    val isFirstActive = firstStart <= now && firstEnd > now
    val timeRange = "${formatTime(first.classes.time.start)}–${formatTime(first.classes.time.end)}"
    val left = formatTimeLeft(minutesUntilStart(now, first))
    if (isFirstActive) {
        item(key = "upcoming_countdown") {
            UpcomingStatusRow(
                label = stringResource(Res.string.dash_upcoming_in_progress),
                value = stringResource(Res.string.dash_upcoming_until, formatTime(first.classes.time.end)),
                timeRange = timeRange,
                active = true,
            )
        }
    } else if (left.isNotEmpty()) {
        item(key = "upcoming_countdown") {
            UpcomingStatusRow(
                label = stringResource(Res.string.dash_upcoming_starts_in),
                value = left,
                timeRange = timeRange,
                active = false,
            )
        }
    }
    items(firstDay) { upcoming ->
        val classNotes = notesForUpcoming(upcoming, notes)
        UpcomingView(
            upcoming = upcoming,
            today = upcoming.date == state.today,
            now = now,
            note = classNotes.firstOrNull(),
            noteCount = classNotes.size,
            notePinned = classNotes.any { it.isPinned },
            onClick = onOpenSchedule,
        )
    }
}

private fun LazyListScope.notesSection(
    state: DashboardUiState.Content,
    notes: List<Note>,
    onOpenNotes: () -> Unit,
) {
    val actual = NotesController.actual(notes, state.today)
    item(key = "notes_header") {
        SectionHeader(
            title = stringResource(Res.string.dash_notes_header),
            action = stringResource(Res.string.dash_action_show_all),
            onAction = onOpenNotes,
        )
    }
    if (actual.isEmpty()) {
        item(key = "notes_empty") {
            EmptySectionCard(
                title = stringResource(Res.string.dash_notes_empty_title),
                subtitle = stringResource(Res.string.dash_notes_empty_subtitle),
                icon = MpeiIcons.Note,
            )
        }
    } else {
        items(actual) { note ->
            NoteCard(note, onClick = onOpenNotes)
        }
    }
}

@Composable
private fun weekText(week: WeekOfSemester?): String? = when (week) {
    is WeekOfSemester.Studying -> stringResource(Res.string.dash_week_studying, week.num)
    WeekOfSemester.NonStudying -> stringResource(Res.string.dash_week_non_studying)
    null -> null
}

@Composable
private fun TopBar(
    title: String,
    subtitle: String?,
    onOpenSettings: () -> Unit,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = typography.header3,
                color = palette.content,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = typography.labelBig,
                    color = palette.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        IconButton(
            onClick = onOpenSettings,
            modifier = Modifier.size(MinTouchTarget),
        ) {
            Icon(
                imageVector = MpeiIcons.Settings,
                contentDescription = stringResource(Res.string.dash_cd_settings),
                tint = palette.contentVariant,
            )
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    subtitle: String? = null,
    action: String? = null,
    onAction: () -> Unit = {},
) {
    val palette = MpeixTheme.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MpeixTheme.typography.header4,
                color = palette.content,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MpeixTheme.typography.labelNormal,
                    color = palette.contentVariant,
                )
            }
        }
        if (action != null) {
            TextButton(
                onClick = onAction,
                modifier = Modifier.heightIn(min = MinTouchTarget),
            ) {
                Text(
                    text = action,
                    style = MpeixTheme.typography.labelBig,
                    color = palette.primary,
                )
            }
        }
    }
}

private fun notesForUpcoming(upcoming: UpcomingClass, notes: List<Note>): List<Note> {
    val dateTime = LocalDateTime(upcoming.date, upcoming.classes.time.start)
    return NotesController.notesFor(notes, upcoming.classes.name, dateTime)
}
