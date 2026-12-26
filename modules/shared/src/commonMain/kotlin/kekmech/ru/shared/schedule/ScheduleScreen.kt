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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kekmech.ru.ext_datetime.moscowDate
import kekmech.ru.feature_notes_shared.NotesController
import kekmech.ru.feature_schedule_shared.ScheduleController
import kekmech.ru.feature_schedule_shared.ScheduleType
import kekmech.ru.feature_schedule_shared.ScheduleUiState
import kekmech.ru.feature_schedule_shared.SearchResult
import kekmech.ru.feature_schedule_shared.SelectedSchedule
import kekmech.ru.feature_schedule_shared.calculateWeeklyWorkload
import kekmech.ru.res_strings_cmp.Res
import kekmech.ru.res_strings_cmp.sched_action_cancel
import kekmech.ru.res_strings_cmp.sched_cd_add_favorite
import kekmech.ru.res_strings_cmp.sched_cd_change_schedule
import kekmech.ru.res_strings_cmp.sched_cd_clear_search
import kekmech.ru.res_strings_cmp.sched_cd_refresh_schedule
import kekmech.ru.res_strings_cmp.sched_cd_remove_favorite
import kekmech.ru.res_strings_cmp.sched_empty_not_found_title
import kekmech.ru.res_strings_cmp.sched_error_load_message
import kekmech.ru.res_strings_cmp.sched_favorites_header
import kekmech.ru.res_strings_cmp.sched_mode_day
import kekmech.ru.res_strings_cmp.sched_mode_week
import kekmech.ru.res_strings_cmp.sched_search_empty_hint
import kekmech.ru.res_strings_cmp.sched_search_error_title
import kekmech.ru.res_strings_cmp.sched_search_field_label
import kekmech.ru.res_strings_cmp.sched_search_no_results_subtitle
import kekmech.ru.res_strings_cmp.sched_title
import kekmech.ru.res_strings_cmp.sched_type_group
import kekmech.ru.res_strings_cmp.sched_type_person
import kekmech.ru.shared.notes.ClassNotesSheet
import kekmech.ru.ui_icons.MpeiIcons
import kekmech.ru.ui_kit_buttons.MpeiGhostButton
import kekmech.ru.ui_kit_segmented.SegmentedControl
import kekmech.ru.ui_shimmer.MpeiEmptyState
import kekmech.ru.ui_shimmer.MpeiErrorState
import kekmech.ru.ui_shimmer.MpeiSkeletonCard
import kekmech.ru.ui_theme.theme.MpeixTheme
import kotlin.time.ExperimentalTime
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
private val StateIconSize = 32.dp
private val MinTouchTarget = 48.dp
private val BorderWidth = 1.dp
private const val SEARCH_SKELETON_COUNT = 2
private const val SEARCH_SKELETON_LINES = 2

private enum class ScheduleViewMode {
    DAY,
    WEEK,
}

/** The schedule section: draws what [controller] says and [notes] keeps, and reports the taps to them. */
@Composable
public fun ScheduleScreen(
    controller: ScheduleController,
    notes: NotesController,
    onPreviewSchedule: (SelectedSchedule) -> Unit = {},
    onOpenBars: () -> Unit = {},
    onOpenAuditorium: ((auditoriumOid: String, name: String) -> Unit)? = null,
    onOpenBuildingFreeRooms: ((buildingOid: Long) -> Unit)? = null,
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
            onOpenAuditorium = onOpenAuditorium,
            onOpenBuildingFreeRooms = onOpenBuildingFreeRooms,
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
    onOpenAuditorium: ((auditoriumOid: String, name: String) -> Unit)?,
    onOpenBuildingFreeRooms: ((buildingOid: Long) -> Unit)?,
) {
    val palette = MpeixTheme.palette
    val noteList by notes.notes.collectAsState()
    var selectedDetail by remember(state.selected) { mutableStateOf<ScheduleNoteTarget?>(null) }
    var editingNote by remember(state.selected) { mutableStateOf<ScheduleNoteTarget?>(null) }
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
            onOpenAuditorium = onOpenAuditorium?.let { callback ->
                { auditoriumOid, name ->
                    selectedDetail = null
                    callback(auditoriumOid, name)
                }
            },
            onOpenBuildingFreeRooms = onOpenBuildingFreeRooms?.let { callback ->
                { buildingOid ->
                    selectedDetail = null
                    callback(buildingOid)
                }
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
        ScheduleWeekNavigationRow(
            state = state,
            week = currentWeek,
            onPrevious = onPrevious,
            onNext = onNext,
        )
        if (state.offline) {
            ScheduleOfflineBanner(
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
                state.loading && schedule == null -> ScheduleWeekSkeleton()
                schedule == null -> ScheduleWeekErrorState(
                    message = state.error ?: stringResource(Res.string.sched_error_load_message),
                    onRetry = onRefresh,
                )
                currentWeek == null -> ScheduleWeekEmptyDataState(onRefresh = onRefresh)
                viewMode == ScheduleViewMode.DAY -> ScheduleDaysList(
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
                else -> ScheduleWeekGridContent(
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
