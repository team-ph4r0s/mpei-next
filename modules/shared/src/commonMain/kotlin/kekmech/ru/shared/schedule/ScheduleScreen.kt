@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalTime::class)

package kekmech.ru.shared.schedule

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kekmech.ru.ext_datetime.moscowDate
import kekmech.ru.feature_notes_shared.Note
import kekmech.ru.feature_notes_shared.NotesController
import kekmech.ru.feature_schedule_shared.Classes
import kekmech.ru.feature_schedule_shared.ScheduleController
import kekmech.ru.feature_schedule_shared.ScheduleType
import kekmech.ru.feature_schedule_shared.ScheduleUiState
import kekmech.ru.feature_schedule_shared.SearchResult
import kekmech.ru.feature_schedule_shared.SelectedSchedule
import kekmech.ru.feature_schedule_shared.Week
import kekmech.ru.feature_schedule_shared.WeekOfSemester
import kekmech.ru.feature_schedule_shared.WeeklyWorkloadSummary
import kekmech.ru.feature_schedule_shared.calculateWeeklyWorkload
import kekmech.ru.res_strings_cmp.Res
import kekmech.ru.res_strings_cmp.sched_action_cancel
import kekmech.ru.res_strings_cmp.sched_action_refresh
import kekmech.ru.res_strings_cmp.sched_action_reset_filters
import kekmech.ru.res_strings_cmp.sched_action_retry
import kekmech.ru.res_strings_cmp.sched_cd_add_favorite
import kekmech.ru.res_strings_cmp.sched_cd_change_schedule
import kekmech.ru.res_strings_cmp.sched_cd_clear_search
import kekmech.ru.res_strings_cmp.sched_cd_next_week
import kekmech.ru.res_strings_cmp.sched_cd_previous_week
import kekmech.ru.res_strings_cmp.sched_cd_refresh_schedule
import kekmech.ru.res_strings_cmp.sched_cd_remove_favorite
import kekmech.ru.res_strings_cmp.sched_date_range_diff_months
import kekmech.ru.res_strings_cmp.sched_date_range_same_month
import kekmech.ru.res_strings_cmp.sched_day_title
import kekmech.ru.res_strings_cmp.sched_empty_day_filtered_subtitle
import kekmech.ru.res_strings_cmp.sched_empty_day_free_subtitle
import kekmech.ru.res_strings_cmp.sched_empty_no_classes_title
import kekmech.ru.res_strings_cmp.sched_empty_not_found_title
import kekmech.ru.res_strings_cmp.sched_empty_week_data_subtitle
import kekmech.ru.res_strings_cmp.sched_empty_week_data_title
import kekmech.ru.res_strings_cmp.sched_empty_week_filtered_subtitle
import kekmech.ru.res_strings_cmp.sched_empty_week_free_subtitle
import kekmech.ru.res_strings_cmp.sched_empty_week_pending_subtitle
import kekmech.ru.res_strings_cmp.sched_error_load_message
import kekmech.ru.res_strings_cmp.sched_error_load_title
import kekmech.ru.res_strings_cmp.sched_favorites_header
import kekmech.ru.res_strings_cmp.sched_mode_day
import kekmech.ru.res_strings_cmp.sched_mode_week
import kekmech.ru.res_strings_cmp.sched_month_gen_apr
import kekmech.ru.res_strings_cmp.sched_month_gen_aug
import kekmech.ru.res_strings_cmp.sched_month_gen_dec
import kekmech.ru.res_strings_cmp.sched_month_gen_feb
import kekmech.ru.res_strings_cmp.sched_month_gen_jan
import kekmech.ru.res_strings_cmp.sched_month_gen_jul
import kekmech.ru.res_strings_cmp.sched_month_gen_jun
import kekmech.ru.res_strings_cmp.sched_month_gen_mar
import kekmech.ru.res_strings_cmp.sched_month_gen_may
import kekmech.ru.res_strings_cmp.sched_month_gen_nov
import kekmech.ru.res_strings_cmp.sched_month_gen_oct
import kekmech.ru.res_strings_cmp.sched_month_gen_sep
import kekmech.ru.res_strings_cmp.sched_month_short_apr
import kekmech.ru.res_strings_cmp.sched_month_short_aug
import kekmech.ru.res_strings_cmp.sched_month_short_dec
import kekmech.ru.res_strings_cmp.sched_month_short_feb
import kekmech.ru.res_strings_cmp.sched_month_short_jan
import kekmech.ru.res_strings_cmp.sched_month_short_jul
import kekmech.ru.res_strings_cmp.sched_month_short_jun
import kekmech.ru.res_strings_cmp.sched_month_short_mar
import kekmech.ru.res_strings_cmp.sched_month_short_may
import kekmech.ru.res_strings_cmp.sched_month_short_nov
import kekmech.ru.res_strings_cmp.sched_month_short_oct
import kekmech.ru.res_strings_cmp.sched_month_short_sep
import kekmech.ru.res_strings_cmp.sched_offline_banner
import kekmech.ru.res_strings_cmp.sched_search_empty_hint
import kekmech.ru.res_strings_cmp.sched_search_error_title
import kekmech.ru.res_strings_cmp.sched_search_field_label
import kekmech.ru.res_strings_cmp.sched_search_no_results_subtitle
import kekmech.ru.res_strings_cmp.sched_title
import kekmech.ru.res_strings_cmp.sched_type_group
import kekmech.ru.res_strings_cmp.sched_type_person
import kekmech.ru.res_strings_cmp.sched_week_non_studying
import kekmech.ru.res_strings_cmp.sched_week_offset
import kekmech.ru.res_strings_cmp.sched_week_studying
import kekmech.ru.res_strings_cmp.sched_week_this
import kekmech.ru.res_strings_cmp.sched_weekday_full_fri
import kekmech.ru.res_strings_cmp.sched_weekday_full_mon
import kekmech.ru.res_strings_cmp.sched_weekday_full_sat
import kekmech.ru.res_strings_cmp.sched_weekday_full_sun
import kekmech.ru.res_strings_cmp.sched_weekday_full_thu
import kekmech.ru.res_strings_cmp.sched_weekday_full_tue
import kekmech.ru.res_strings_cmp.sched_weekday_full_wed
import kekmech.ru.shared.ClassCard
import kekmech.ru.shared.notes.ClassNotesSheet
import kekmech.ru.ui_icons.MpeiIcons
import kekmech.ru.ui_kit_buttons.MpeiGhostButton
import kekmech.ru.ui_kit_segmented.SegmentedControl
import kekmech.ru.ui_shimmer.MpeiEmptyState
import kekmech.ru.ui_shimmer.MpeiErrorState
import kekmech.ru.ui_shimmer.MpeiSkeletonCard
import kekmech.ru.ui_theme.theme.MpeixTheme
import kotlin.time.ExperimentalTime
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.number
import org.jetbrains.compose.resources.stringResource

private val ScreenHorizontalPadding = 16.dp
private val HeaderVerticalPadding = 8.dp
private val ControlsVerticalPadding = 6.dp
private val ListVerticalPadding = 8.dp
private val CardSpacing = 8.dp
private val CardCornerRadius = 12.dp
private val InputCornerRadius = 12.dp
private val BadgeCornerRadius = 8.dp
private val BadgeSize = 36.dp
private val BadgeIconSize = 20.dp
private val ActionIconSize = 20.dp
private val BannerIconSize = 18.dp
private val StateIconSize = 32.dp
private val MinTouchTarget = 48.dp
private val BorderWidth = 1.dp
private const val FLIP_ROTATION_DEGREES = 180f
private const val ERROR_BORDER_ALPHA = 0.35f
private const val SKELETON_CARD_COUNT = 4
private const val SKELETON_CARD_LINES = 3
private const val SEARCH_SKELETON_COUNT = 2
private const val SEARCH_SKELETON_LINES = 2
private const val TABULAR_NUMERALS = "tnum"

private enum class ScheduleViewMode {
    DAY,
    WEEK,
}

@Immutable
private data class NoteTarget(val classes: Classes, val dateTime: LocalDateTime)

/** The schedule section: draws what [controller] says and [notes] keeps, and reports the taps to them. */
@Composable
public fun ScheduleScreen(
    controller: ScheduleController,
    notes: NotesController,
    onPreviewSchedule: (SelectedSchedule) -> Unit = {},
    onOpenBars: () -> Unit = {},
) {
    val state by controller.state.collectAsState()
    when (val current = state) {
        is ScheduleUiState.Search -> SearchView(
            state = current,
            onQuery = controller::onQueryChange,
            onSelect = controller::select,
            onFavorite = controller::openFavorite,
            onRemoveFavorite = controller::removeFavorite,
            onCancel = controller::cancelSearch,
        )
        is ScheduleUiState.Week -> WeekView(
            state = current,
            onPrevious = { controller.shiftWeek(-1) },
            onNext = { controller.shiftWeek(1) },
            onRefresh = controller::refresh,
            onChange = controller::startSearch,
            onToggleFavorite = controller::toggleFavorite,
            notes = notes,
            onPreviewSchedule = onPreviewSchedule,
            onOpenBars = onOpenBars,
        )
    }
}

@Composable
private fun SearchView(
    state: ScheduleUiState.Search,
    onQuery: (String) -> Unit,
    onSelect: (SearchResult) -> Unit,
    onFavorite: (SelectedSchedule) -> Unit,
    onRemoveFavorite: (SelectedSchedule) -> Unit,
    onCancel: () -> Unit,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .padding(horizontal = ScreenHorizontalPadding, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(Res.string.sched_title),
                style = typography.header3.copy(fontWeight = FontWeight.Bold),
                color = palette.content,
            )
            if (state.canCancel) {
                MpeiGhostButton(text = stringResource(Res.string.sched_action_cancel), onClick = onCancel)
            }
        }
        if (state.favorites.isEmpty() && state.query.isEmpty()) {
            Text(
                text = stringResource(Res.string.sched_search_empty_hint),
                style = typography.paragraphNormal,
                color = palette.contentVariant,
            )
        }
        OutlinedTextField(
            value = state.query,
            onValueChange = onQuery,
            label = { Text(stringResource(Res.string.sched_search_field_label), style = typography.labelNormal) },
            leadingIcon = {
                Icon(
                    imageVector = MpeiIcons.Search,
                    contentDescription = null,
                    tint = palette.contentVariant,
                    modifier = Modifier.size(ActionIconSize),
                )
            },
            trailingIcon = if (state.query.isNotEmpty()) {
                {
                    IconButton(
                        onClick = { onQuery("") },
                        modifier = Modifier.size(MinTouchTarget),
                    ) {
                        Icon(
                            imageVector = MpeiIcons.Close,
                            contentDescription = stringResource(Res.string.sched_cd_clear_search),
                            tint = palette.contentVariant,
                            modifier = Modifier.size(ActionIconSize),
                        )
                    }
                }
            } else {
                null
            },
            textStyle = typography.paragraphBig,
            singleLine = true,
            shape = RoundedCornerShape(InputCornerRadius),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = palette.content,
                unfocusedTextColor = palette.content,
                focusedContainerColor = palette.surface,
                unfocusedContainerColor = palette.surface,
                cursorColor = palette.primary,
                focusedBorderColor = palette.primary,
                unfocusedBorderColor = palette.outline,
                focusedLabelColor = palette.primary,
                unfocusedLabelColor = palette.contentVariant,
            ),
            modifier = Modifier.fillMaxWidth(),
        )
        when {
            state.busy -> Column(verticalArrangement = Arrangement.spacedBy(CardSpacing)) {
                repeat(SEARCH_SKELETON_COUNT) {
                    MpeiSkeletonCard(lines = SEARCH_SKELETON_LINES)
                }
            }
            state.error != null -> MpeiErrorState(
                title = stringResource(Res.string.sched_search_error_title),
                message = state.error.orEmpty(),
                icon = {
                    Icon(
                        imageVector = MpeiIcons.Error,
                        contentDescription = null,
                        modifier = Modifier.size(StateIconSize),
                    )
                },
            )
            state.query.trim().length >= 2 && state.results.isEmpty() -> MpeiEmptyState(
                title = stringResource(Res.string.sched_empty_not_found_title),
                subtitle = stringResource(Res.string.sched_search_no_results_subtitle),
                icon = {
                    Icon(
                        imageVector = MpeiIcons.Search,
                        contentDescription = null,
                        modifier = Modifier.size(StateIconSize),
                    )
                },
            )
        }
        LazyColumn(
            modifier = Modifier.fillMaxWidth().weight(1f),
            verticalArrangement = Arrangement.spacedBy(CardSpacing),
            contentPadding = PaddingValues(bottom = ListVerticalPadding),
        ) {
            if (state.query.trim().length < 2 && state.favorites.isNotEmpty()) {
                item(key = "favorites_header") {
                    Text(
                        text = stringResource(Res.string.sched_favorites_header),
                        style = typography.header4,
                        color = palette.content,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
                itemsIndexed(
                    items = state.favorites,
                    key = { index, favorite -> "fav_${favorite.type.name}_${favorite.name}_$index" },
                ) { _, favorite ->
                    ResultCard(onClick = { onFavorite(favorite) }) {
                        ScheduleTypeBadge(type = favorite.type)
                        Text(
                            text = favorite.name,
                            style = typography.paragraphBigAccent,
                            color = palette.content,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(
                            onClick = { onRemoveFavorite(favorite) },
                            modifier = Modifier.size(MinTouchTarget),
                        ) {
                            Icon(
                                imageVector = MpeiIcons.Bookmark,
                                contentDescription = stringResource(Res.string.sched_cd_remove_favorite),
                                tint = palette.primary,
                                modifier = Modifier.size(ActionIconSize),
                            )
                        }
                    }
                }
            }
            itemsIndexed(
                items = state.results,
                key = { index, result -> "res_${result.type.name}_${result.id}_$index" },
            ) { _, result ->
                ResultCard(onClick = { onSelect(result) }) {
                    ScheduleTypeBadge(type = result.type)
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = result.name,
                            style = typography.paragraphBigAccent,
                            color = palette.content,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val kind = scheduleTypeLabel(result.type)
                        Text(
                            text = listOf(kind, result.description)
                                .filter { it.isNotBlank() }
                                .distinct()
                                .joinToString(" · "),
                            style = typography.labelNormal,
                            color = palette.contentVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ScheduleTypeBadge(type: ScheduleType) {
    val palette = MpeixTheme.palette
    val icon = when (type) {
        ScheduleType.GROUP -> MpeiIcons.Group
        ScheduleType.PERSON -> MpeiIcons.Person
    }
    Box(
        modifier = Modifier
            .size(BadgeSize)
            .clip(RoundedCornerShape(BadgeCornerRadius))
            .background(palette.surfacePlus2),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = scheduleTypeLabel(type),
            tint = palette.contentVariant,
            modifier = Modifier.size(BadgeIconSize),
        )
    }
}

@Composable
private fun scheduleTypeLabel(type: ScheduleType): String = when (type) {
    ScheduleType.GROUP -> stringResource(Res.string.sched_type_group)
    ScheduleType.PERSON -> stringResource(Res.string.sched_type_person)
}

/** A row of the search: styled with [MpeixTheme.palette] for Light, Soft Dark, and OLED themes. */
@Composable
private fun ResultCard(onClick: () -> Unit, content: @Composable RowScope.() -> Unit) {
    val palette = MpeixTheme.palette
    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .semantics { role = Role.Button },
        shape = RoundedCornerShape(CardCornerRadius),
        color = palette.surface,
        contentColor = palette.content,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        border = BorderStroke(BorderWidth, palette.outline),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            content = content,
        )
    }
}

@Composable
private fun WeekView(
    state: ScheduleUiState.Week,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onRefresh: () -> Unit,
    onChange: () -> Unit,
    onToggleFavorite: () -> Unit,
    notes: NotesController,
    onPreviewSchedule: (SelectedSchedule) -> Unit,
    onOpenBars: () -> Unit,
) {
    val palette = MpeixTheme.palette
    val noteList by notes.notes.collectAsState()
    var selectedDetail by remember(state.selected) { mutableStateOf<NoteTarget?>(null) }
    var editingNote by remember(state.selected) { mutableStateOf<NoteTarget?>(null) }
    var viewMode by remember { mutableStateOf(ScheduleViewMode.DAY) }
    var filter by remember(state.selected) { mutableStateOf(ScheduleFilter()) }

    val today = remember { moscowDate() }
    val schedule = state.schedule
    val currentWeek = schedule?.weeks?.firstOrNull()
    var selectedDayIndex by rememberSaveable(
        state.selected.type.name,
        state.selected.name,
        currentWeek?.firstDayOfWeek?.toString(),
    ) {
        mutableIntStateOf(currentWeek?.let { initialDayIndex(it, today) } ?: 0)
    }
    val subGroups = remember(currentWeek) {
        currentWeek?.let { availableSubGroups(it) }.orEmpty()
    }
    val workloadSummary = remember(currentWeek, state.selected.type) {
        if (state.selected.type == ScheduleType.PERSON && currentWeek != null) {
            calculateWeeklyWorkload(currentWeek)
        } else {
            null
        }
    }

    selectedDetail?.let { target ->
        ClassDetailSheet(
            classes = target.classes,
            dateTime = target.dateTime,
            notes = notes,
            onOpenNotes = {
                selectedDetail = null
                editingNote = target
            },
            onPreviewGroup = { groupName ->
                selectedDetail = null
                if (groupName.isNotBlank()) {
                    onPreviewSchedule(SelectedSchedule(name = groupName, type = ScheduleType.GROUP))
                }
            },
            onPreviewTeacher = { teacherName ->
                selectedDetail = null
                if (teacherName.isNotBlank()) {
                    onPreviewSchedule(SelectedSchedule(name = teacherName, type = ScheduleType.PERSON))
                }
            },
            onOpenBars = {
                selectedDetail = null
                onOpenBars()
            },
            onDismiss = { selectedDetail = null },
        )
    }

    editingNote?.let { target ->
        ClassNotesSheet(
            classesName = target.classes.name,
            dateTime = target.dateTime,
            controller = notes,
            onDismiss = { editingNote = null },
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background),
    ) {
        WeekHeader(
            state = state,
            onToggleFavorite = onToggleFavorite,
            onRefresh = onRefresh,
            onChange = onChange,
        )
        WeekNavigationRow(
            state = state,
            week = currentWeek,
            onPrevious = onPrevious,
            onNext = onNext,
        )
        if (state.offline) {
            OfflineBanner(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = ScreenHorizontalPadding, vertical = ControlsVerticalPadding),
            )
        }
        if (currentWeek != null) {
            val dayModeLabel = stringResource(Res.string.sched_mode_day)
            val weekModeLabel = stringResource(Res.string.sched_mode_week)
            SegmentedControl(
                options = ScheduleViewMode.entries,
                selected = viewMode,
                onSelect = { viewMode = it },
                label = { mode ->
                    when (mode) {
                        ScheduleViewMode.DAY -> dayModeLabel
                        ScheduleViewMode.WEEK -> weekModeLabel
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = ScreenHorizontalPadding, vertical = ControlsVerticalPadding),
            )
            ScheduleFilterBar(
                filter = filter,
                subGroups = subGroups,
                onFilterChange = { filter = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = ControlsVerticalPadding),
            )
        }
        HorizontalDivider(thickness = BorderWidth, color = palette.outline)

        PullToRefreshBox(
            isRefreshing = state.loading && schedule != null,
            onRefresh = onRefresh,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            when {
                state.loading && schedule == null -> WeekSkeleton()
                schedule == null -> Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    contentAlignment = Alignment.Center,
                ) {
                    MpeiErrorState(
                        title = stringResource(Res.string.sched_error_load_title),
                        message = state.error ?: stringResource(Res.string.sched_error_load_message),
                        retryLabel = stringResource(Res.string.sched_action_retry),
                        onRetry = onRefresh,
                        icon = {
                            Icon(
                                imageVector = MpeiIcons.WifiOff,
                                contentDescription = null,
                                modifier = Modifier.size(StateIconSize),
                            )
                        },
                    )
                }
                currentWeek == null -> Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    contentAlignment = Alignment.Center,
                ) {
                    MpeiEmptyState(
                        title = stringResource(Res.string.sched_empty_week_data_title),
                        subtitle = stringResource(Res.string.sched_empty_week_data_subtitle),
                        actionLabel = stringResource(Res.string.sched_action_refresh),
                        onAction = onRefresh,
                        icon = {
                            Icon(
                                imageVector = MpeiIcons.Calendar,
                                contentDescription = null,
                                modifier = Modifier.size(StateIconSize),
                            )
                        },
                    )
                }
                viewMode == ScheduleViewMode.DAY -> DaysList(
                    week = currentWeek,
                    today = today,
                    selectedDayIndex = selectedDayIndex,
                    onSelectDay = { selectedDayIndex = it },
                    filter = filter,
                    notes = noteList,
                    workloadSummary = workloadSummary,
                    onResetFilter = { filter = ScheduleFilter() },
                    onSelectClass = { target -> selectedDetail = target },
                    onOpenNotes = { target -> editingNote = target },
                )
                else -> WeekGridContent(
                    week = currentWeek,
                    filter = filter,
                    workloadSummary = workloadSummary,
                    onResetFilter = { filter = ScheduleFilter() },
                    onSelectClass = { target -> selectedDetail = target },
                )
            }
        }
    }
}

@Composable
private fun WeekHeader(
    state: ScheduleUiState.Week,
    onToggleFavorite: () -> Unit,
    onRefresh: () -> Unit,
    onChange: () -> Unit,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = ScreenHorizontalPadding, end = 4.dp, top = HeaderVerticalPadding),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = state.selected.name,
                style = typography.header3.copy(fontWeight = FontWeight.Bold),
                color = palette.content,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = scheduleTypeLabel(state.selected.type),
                style = typography.labelNormal,
                color = palette.contentVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        IconButton(
            onClick = onToggleFavorite,
            modifier = Modifier.size(MinTouchTarget),
        ) {
            Icon(
                imageVector = MpeiIcons.Bookmark,
                contentDescription = stringResource(
                    if (state.favorite) Res.string.sched_cd_remove_favorite else Res.string.sched_cd_add_favorite,
                ),
                tint = if (state.favorite) palette.primary else palette.contentVariant,
                modifier = Modifier.size(ActionIconSize),
            )
        }
        IconButton(
            onClick = onRefresh,
            enabled = !state.loading,
            modifier = Modifier.size(MinTouchTarget),
        ) {
            Icon(
                imageVector = MpeiIcons.Refresh,
                contentDescription = stringResource(Res.string.sched_cd_refresh_schedule),
                tint = if (state.loading) palette.contentDisabled else palette.contentVariant,
                modifier = Modifier.size(ActionIconSize),
            )
        }
        IconButton(
            onClick = onChange,
            modifier = Modifier.size(MinTouchTarget),
        ) {
            Icon(
                imageVector = MpeiIcons.Search,
                contentDescription = stringResource(Res.string.sched_cd_change_schedule),
                tint = palette.contentVariant,
                modifier = Modifier.size(ActionIconSize),
            )
        }
    }
}

@Composable
private fun WeekNavigationRow(
    state: ScheduleUiState.Week,
    week: Week?,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        IconButton(
            onClick = onPrevious,
            modifier = Modifier.size(MinTouchTarget),
        ) {
            Icon(
                imageVector = MpeiIcons.ChevronRight,
                contentDescription = stringResource(Res.string.sched_cd_previous_week),
                tint = palette.content,
                modifier = Modifier
                    .size(ActionIconSize)
                    .rotate(FLIP_ROTATION_DEGREES),
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = weekTitle(state),
                style = typography.numericNormal.copy(fontWeight = FontWeight.SemiBold),
                color = palette.content,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            week?.let { currentWeek ->
                val dateRange = weekDateRange(currentWeek)
                if (dateRange != null) {
                    Text(
                        text = dateRange,
                        style = typography.labelNormal.copy(fontFeatureSettings = TABULAR_NUMERALS),
                        color = palette.contentVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        IconButton(
            onClick = onNext,
            modifier = Modifier.size(MinTouchTarget),
        ) {
            Icon(
                imageVector = MpeiIcons.ChevronRight,
                contentDescription = stringResource(Res.string.sched_cd_next_week),
                tint = palette.content,
                modifier = Modifier.size(ActionIconSize),
            )
        }
    }
}

@Composable
private fun OfflineBanner(modifier: Modifier = Modifier) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(CardCornerRadius),
        color = palette.errorContainer,
        contentColor = palette.onErrorContainer,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        border = BorderStroke(BorderWidth, palette.error.copy(alpha = ERROR_BORDER_ALPHA)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = MpeiIcons.WifiOff,
                contentDescription = null,
                tint = palette.onErrorContainer,
                modifier = Modifier.size(BannerIconSize),
            )
            Text(
                text = stringResource(Res.string.sched_offline_banner),
                style = typography.labelNormal,
                color = palette.onErrorContainer,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun DaysList(
    week: Week,
    today: LocalDate,
    selectedDayIndex: Int,
    onSelectDay: (Int) -> Unit,
    filter: ScheduleFilter,
    notes: List<Note>,
    workloadSummary: WeeklyWorkloadSummary?,
    onResetFilter: () -> Unit,
    onSelectClass: (NoteTarget) -> Unit,
    onOpenNotes: (NoteTarget) -> Unit,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography
    val selected = if (week.days.isEmpty()) 0 else selectedDayIndex.coerceIn(0, week.days.lastIndex)
    val day = week.days.getOrNull(selected)

    if (day == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            contentAlignment = Alignment.Center,
        ) {
            MpeiEmptyState(
                title = stringResource(Res.string.sched_empty_no_classes_title),
                subtitle = stringResource(Res.string.sched_empty_week_pending_subtitle),
                icon = {
                    Icon(
                        imageVector = MpeiIcons.Calendar,
                        contentDescription = null,
                        modifier = Modifier.size(StateIconSize),
                    )
                },
            )
        }
        return
    }

    val visibleClasses = remember(day.classes, filter) { filterClasses(day.classes, filter) }
    val isFilteredOut = day.classes.isNotEmpty() && visibleClasses.isEmpty()

    Column(modifier = Modifier.fillMaxSize()) {
        DaySelector(week, today, selected, onSelect = onSelectDay)
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(
                horizontal = ScreenHorizontalPadding,
                vertical = ListVerticalPadding,
            ),
            verticalArrangement = Arrangement.spacedBy(CardSpacing),
        ) {
            if (workloadSummary != null) {
                item(key = "teacher_workload_${week.firstDayOfWeek}") {
                    TeacherWorkloadCard(
                        summary = workloadSummary,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            item(key = "day_title_${day.date}") {
                Text(
                    text = dayTitle(day.date),
                    style = typography.paragraphBigAccent.copy(fontFeatureSettings = TABULAR_NUMERALS),
                    color = palette.content,
                    modifier = Modifier.padding(bottom = 2.dp),
                )
            }
            when {
                day.classes.isEmpty() -> item(key = "empty_day_${day.date}") {
                    MpeiEmptyState(
                        title = stringResource(Res.string.sched_empty_no_classes_title),
                        subtitle = stringResource(Res.string.sched_empty_day_free_subtitle),
                        icon = {
                            Icon(
                                imageVector = MpeiIcons.Calendar,
                                contentDescription = null,
                                modifier = Modifier.size(StateIconSize),
                            )
                        },
                    )
                }
                isFilteredOut -> item(key = "empty_filtered_${day.date}") {
                    MpeiEmptyState(
                        title = stringResource(Res.string.sched_empty_not_found_title),
                        subtitle = stringResource(Res.string.sched_empty_day_filtered_subtitle),
                        actionLabel = stringResource(Res.string.sched_action_reset_filters),
                        onAction = onResetFilter,
                        icon = {
                            Icon(
                                imageVector = MpeiIcons.Filter,
                                contentDescription = null,
                                modifier = Modifier.size(StateIconSize),
                            )
                        },
                    )
                }
                else -> itemsIndexed(
                    items = visibleClasses,
                    key = { index, classes -> "${day.date}_${index}_${classes.name}_${classes.time.start}" },
                ) { _, classes ->
                    val dateTime = LocalDateTime(day.date, classes.time.start)
                    val classNotes = NotesController.notesFor(notes, classes.name, dateTime)
                    val note = classNotes.firstOrNull()
                    val target = NoteTarget(classes, dateTime)
                    ClassCard(
                        classes = classes,
                        note = note,
                        noteCount = classNotes.size,
                        onClick = { onSelectClass(target) },
                        onNotesClick = { onOpenNotes(target) },
                    )
                }
            }
        }
    }
}

@Composable
private fun WeekGridContent(
    week: Week,
    filter: ScheduleFilter,
    workloadSummary: WeeklyWorkloadSummary?,
    onResetFilter: () -> Unit,
    onSelectClass: (NoteTarget) -> Unit,
) {
    val today = remember { moscowDate() }
    val filteredWeek = remember(week, filter) {
        week.copy(
            days = week.days.map { day ->
                day.copy(classes = filterClasses(day.classes, filter))
            },
        )
    }
    val hasAnyOriginal = remember(week) { week.days.any { it.classes.isNotEmpty() } }
    val hasAnyVisible = remember(filteredWeek) { filteredWeek.days.any { it.classes.isNotEmpty() } }

    Column(modifier = Modifier.fillMaxSize()) {
        if (workloadSummary != null) {
            TeacherWorkloadCard(
                summary = workloadSummary,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = ScreenHorizontalPadding, vertical = ListVerticalPadding),
            )
        }
        when {
            !hasAnyOriginal -> Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                contentAlignment = Alignment.Center,
            ) {
                MpeiEmptyState(
                    title = stringResource(Res.string.sched_empty_no_classes_title),
                    subtitle = stringResource(Res.string.sched_empty_week_free_subtitle),
                    icon = {
                        Icon(
                            imageVector = MpeiIcons.Calendar,
                            contentDescription = null,
                            modifier = Modifier.size(StateIconSize),
                        )
                    },
                )
            }
            filter.isActive && !hasAnyVisible -> Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                contentAlignment = Alignment.Center,
            ) {
                MpeiEmptyState(
                    title = stringResource(Res.string.sched_empty_not_found_title),
                    subtitle = stringResource(Res.string.sched_empty_week_filtered_subtitle),
                    actionLabel = stringResource(Res.string.sched_action_reset_filters),
                    onAction = onResetFilter,
                    icon = {
                        Icon(
                            imageVector = MpeiIcons.Filter,
                            contentDescription = null,
                            modifier = Modifier.size(StateIconSize),
                        )
                    },
                )
            }
            else -> WeeklyTimelineGrid(
                week = filteredWeek,
                today = today,
                onClassClick = { dateTime, classes -> onSelectClass(NoteTarget(classes, dateTime)) },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            )
        }
    }
}

@Composable
private fun weekTitle(state: ScheduleUiState.Week): String {
    val week = state.schedule?.weeks?.firstOrNull() ?: return when (state.weekOffset) {
        0 -> stringResource(Res.string.sched_week_this)
        else -> {
            val signed = if (state.weekOffset > 0) "+${state.weekOffset}" else state.weekOffset.toString()
            stringResource(Res.string.sched_week_offset, signed)
        }
    }
    return when (val number = week.weekOfSemester) {
        is WeekOfSemester.Studying -> stringResource(Res.string.sched_week_studying, number.num)
        WeekOfSemester.NonStudying -> stringResource(Res.string.sched_week_non_studying)
    }
}

@Composable
private fun weekDateRange(week: Week): String? {
    val first = week.days.firstOrNull()?.date ?: return null
    val last = week.days.lastOrNull()?.date ?: return null
    return if (first.month.number == last.month.number) {
        stringResource(
            Res.string.sched_date_range_same_month,
            first.day,
            last.day,
            monthGenitiveName(last.month.number),
        )
    } else {
        stringResource(
            Res.string.sched_date_range_diff_months,
            first.day,
            monthShortName(first.month.number),
            last.day,
            monthShortName(last.month.number),
        )
    }
}

@Composable
private fun weekdayFullName(dayOfWeek: DayOfWeek): String = when (dayOfWeek) {
    DayOfWeek.MONDAY -> stringResource(Res.string.sched_weekday_full_mon)
    DayOfWeek.TUESDAY -> stringResource(Res.string.sched_weekday_full_tue)
    DayOfWeek.WEDNESDAY -> stringResource(Res.string.sched_weekday_full_wed)
    DayOfWeek.THURSDAY -> stringResource(Res.string.sched_weekday_full_thu)
    DayOfWeek.FRIDAY -> stringResource(Res.string.sched_weekday_full_fri)
    DayOfWeek.SATURDAY -> stringResource(Res.string.sched_weekday_full_sat)
    DayOfWeek.SUNDAY -> stringResource(Res.string.sched_weekday_full_sun)
}

@Composable
private fun monthGenitiveName(monthNumber: Int): String = when (monthNumber) {
    1 -> stringResource(Res.string.sched_month_gen_jan)
    2 -> stringResource(Res.string.sched_month_gen_feb)
    3 -> stringResource(Res.string.sched_month_gen_mar)
    4 -> stringResource(Res.string.sched_month_gen_apr)
    5 -> stringResource(Res.string.sched_month_gen_may)
    6 -> stringResource(Res.string.sched_month_gen_jun)
    7 -> stringResource(Res.string.sched_month_gen_jul)
    8 -> stringResource(Res.string.sched_month_gen_aug)
    9 -> stringResource(Res.string.sched_month_gen_sep)
    10 -> stringResource(Res.string.sched_month_gen_oct)
    11 -> stringResource(Res.string.sched_month_gen_nov)
    12 -> stringResource(Res.string.sched_month_gen_dec)
    else -> ""
}

@Composable
private fun monthShortName(monthNumber: Int): String = when (monthNumber) {
    1 -> stringResource(Res.string.sched_month_short_jan)
    2 -> stringResource(Res.string.sched_month_short_feb)
    3 -> stringResource(Res.string.sched_month_short_mar)
    4 -> stringResource(Res.string.sched_month_short_apr)
    5 -> stringResource(Res.string.sched_month_short_may)
    6 -> stringResource(Res.string.sched_month_short_jun)
    7 -> stringResource(Res.string.sched_month_short_jul)
    8 -> stringResource(Res.string.sched_month_short_aug)
    9 -> stringResource(Res.string.sched_month_short_sep)
    10 -> stringResource(Res.string.sched_month_short_oct)
    11 -> stringResource(Res.string.sched_month_short_nov)
    12 -> stringResource(Res.string.sched_month_short_dec)
    else -> ""
}

@Composable
internal fun dayTitle(date: LocalDate): String = stringResource(
    Res.string.sched_day_title,
    weekdayFullName(date.dayOfWeek),
    date.day,
    monthGenitiveName(date.month.number),
)

internal fun formatTime(time: LocalTime): String =
    "${time.hour.toString().padStart(2, '0')}:${time.minute.toString().padStart(2, '0')}"

@Composable
private fun WeekSkeleton() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = ScreenHorizontalPadding, vertical = ListVerticalPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Spacer(modifier = Modifier.height(4.dp))
        repeat(SKELETON_CARD_COUNT) {
            MpeiSkeletonCard(lines = SKELETON_CARD_LINES)
        }
    }
}
