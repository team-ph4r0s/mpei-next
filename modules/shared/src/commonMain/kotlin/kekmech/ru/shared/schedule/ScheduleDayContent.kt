@file:OptIn(ExperimentalTime::class)

package kekmech.ru.shared.schedule

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kekmech.ru.ext_datetime.moscowDate
import kekmech.ru.feature_notes_shared.Note
import kekmech.ru.feature_notes_shared.NotesController
import kekmech.ru.feature_schedule_shared.Classes
import kekmech.ru.feature_schedule_shared.ScheduleUiState
import kekmech.ru.feature_schedule_shared.Week
import kekmech.ru.feature_schedule_shared.WeekOfSemester
import kekmech.ru.feature_schedule_shared.WeeklyWorkloadSummary
import kekmech.ru.res_strings_cmp.Res
import kekmech.ru.res_strings_cmp.sched_action_refresh
import kekmech.ru.res_strings_cmp.sched_action_reset_filters
import kekmech.ru.res_strings_cmp.sched_action_retry
import kekmech.ru.res_strings_cmp.sched_cd_next_week
import kekmech.ru.res_strings_cmp.sched_cd_previous_week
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
import kekmech.ru.res_strings_cmp.sched_error_load_title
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
import kekmech.ru.ui_icons.MpeiIcons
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

private val ContentHorizontalPadding = 16.dp
private val ContentListVerticalPadding = 8.dp
private val ContentCardSpacing = 8.dp
private val ContentCardCornerRadius = 12.dp
private val ContentActionIconSize = 20.dp
private val ContentBannerIconSize = 18.dp
private val ContentStateIconSize = 32.dp
private val ContentMinTouchTarget = 48.dp
private val ContentBorderWidth = 1.dp
private const val CONTENT_FLIP_ROTATION_DEGREES = 180f
private const val CONTENT_ERROR_BORDER_ALPHA = 0.35f
private const val CONTENT_SKELETON_CARD_COUNT = 4
private const val CONTENT_SKELETON_CARD_LINES = 3
private const val CONTENT_TABULAR_NUMERALS = "tnum"

@Immutable
internal data class ScheduleNoteTarget(
    val classes: Classes,
    val dateTime: LocalDateTime,
)

@Composable
internal fun ScheduleWeekNavigationRow(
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
            modifier = Modifier.size(ContentMinTouchTarget),
        ) {
            Icon(
                imageVector = MpeiIcons.ChevronRight,
                contentDescription = stringResource(Res.string.sched_cd_previous_week),
                tint = palette.content,
                modifier = Modifier
                    .size(ContentActionIconSize)
                    .rotate(CONTENT_FLIP_ROTATION_DEGREES),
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
                        style = typography.labelNormal.copy(fontFeatureSettings = CONTENT_TABULAR_NUMERALS),
                        color = palette.contentVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        IconButton(
            onClick = onNext,
            modifier = Modifier.size(ContentMinTouchTarget),
        ) {
            Icon(
                imageVector = MpeiIcons.ChevronRight,
                contentDescription = stringResource(Res.string.sched_cd_next_week),
                tint = palette.content,
                modifier = Modifier.size(ContentActionIconSize),
            )
        }
    }
}

@Composable
internal fun ScheduleOfflineBanner(modifier: Modifier = Modifier) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(ContentCardCornerRadius),
        color = palette.errorContainer,
        contentColor = palette.onErrorContainer,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        border = BorderStroke(ContentBorderWidth, palette.error.copy(alpha = CONTENT_ERROR_BORDER_ALPHA)),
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
                modifier = Modifier.size(ContentBannerIconSize),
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
internal fun ScheduleWeekErrorState(
    message: String,
    onRetry: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        contentAlignment = Alignment.Center,
    ) {
        MpeiErrorState(
            title = stringResource(Res.string.sched_error_load_title),
            message = message,
            retryLabel = stringResource(Res.string.sched_action_retry),
            onRetry = onRetry,
            icon = {
                Icon(
                    imageVector = MpeiIcons.WifiOff,
                    contentDescription = null,
                    modifier = Modifier.size(ContentStateIconSize),
                )
            },
        )
    }
}

@Composable
internal fun ScheduleWeekEmptyDataState(onRefresh: () -> Unit) {
    Box(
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
                    modifier = Modifier.size(ContentStateIconSize),
                )
            },
        )
    }
}

@Composable
internal fun ScheduleDaysList(
    week: Week,
    today: LocalDate,
    selectedDayIndex: Int,
    onSelectDay: (Int) -> Unit,
    filter: ScheduleFilter,
    notes: List<Note>,
    workloadSummary: WeeklyWorkloadSummary?,
    onResetFilter: () -> Unit,
    onSelectClass: (ScheduleNoteTarget) -> Unit,
    onOpenNotes: (ScheduleNoteTarget) -> Unit,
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
                        modifier = Modifier.size(ContentStateIconSize),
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
                horizontal = ContentHorizontalPadding,
                vertical = ContentListVerticalPadding,
            ),
            verticalArrangement = Arrangement.spacedBy(ContentCardSpacing),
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
                    style = typography.paragraphBigAccent.copy(fontFeatureSettings = CONTENT_TABULAR_NUMERALS),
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
                                modifier = Modifier.size(ContentStateIconSize),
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
                                modifier = Modifier.size(ContentStateIconSize),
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
                    val target = ScheduleNoteTarget(classes, dateTime)
                    ClassCard(
                        classes = classes,
                        note = note,
                        noteCount = classNotes.size,
                        notePinned = classNotes.any { it.isPinned },
                        onClick = { onSelectClass(target) },
                        onNotesClick = { onOpenNotes(target) },
                    )
                }
            }
        }
    }
}

@Composable
internal fun ScheduleWeekGridContent(
    week: Week,
    filter: ScheduleFilter,
    workloadSummary: WeeklyWorkloadSummary?,
    onResetFilter: () -> Unit,
    onSelectClass: (ScheduleNoteTarget) -> Unit,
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
                    .padding(horizontal = ContentHorizontalPadding, vertical = ContentListVerticalPadding),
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
                            modifier = Modifier.size(ContentStateIconSize),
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
                            modifier = Modifier.size(ContentStateIconSize),
                        )
                    },
                )
            }
            else -> WeeklyTimelineGrid(
                week = filteredWeek,
                today = today,
                onClassClick = { dateTime, classes -> onSelectClass(ScheduleNoteTarget(classes, dateTime)) },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            )
        }
    }
}

@Composable
internal fun ScheduleWeekSkeleton() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = ContentHorizontalPadding, vertical = ContentListVerticalPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Spacer(modifier = Modifier.height(4.dp))
        repeat(CONTENT_SKELETON_CARD_COUNT) {
            MpeiSkeletonCard(lines = CONTENT_SKELETON_CARD_LINES)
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
