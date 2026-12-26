@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalTime::class)

package kekmech.ru.shared.schedule

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kekmech.ru.ext_datetime.moscowDate
import kekmech.ru.feature_schedule_shared.ScheduleService
import kekmech.ru.feature_schedule_shared.Week
import kekmech.ru.feature_schedule_shared.WeekOfSemester
import kekmech.ru.res_strings_cmp.Res
import kekmech.ru.res_strings_cmp.rooms_action_back
import kekmech.ru.res_strings_cmp.rooms_action_refresh
import kekmech.ru.res_strings_cmp.rooms_action_refresh_schedule
import kekmech.ru.res_strings_cmp.rooms_action_retry
import kekmech.ru.res_strings_cmp.rooms_cd_next_week
import kekmech.ru.res_strings_cmp.rooms_cd_previous_week
import kekmech.ru.res_strings_cmp.rooms_month_gen_apr
import kekmech.ru.res_strings_cmp.rooms_month_gen_aug
import kekmech.ru.res_strings_cmp.rooms_month_gen_dec
import kekmech.ru.res_strings_cmp.rooms_month_gen_feb
import kekmech.ru.res_strings_cmp.rooms_month_gen_jan
import kekmech.ru.res_strings_cmp.rooms_month_gen_jul
import kekmech.ru.res_strings_cmp.rooms_month_gen_jun
import kekmech.ru.res_strings_cmp.rooms_month_gen_mar
import kekmech.ru.res_strings_cmp.rooms_month_gen_may
import kekmech.ru.res_strings_cmp.rooms_month_gen_nov
import kekmech.ru.res_strings_cmp.rooms_month_gen_oct
import kekmech.ru.res_strings_cmp.rooms_month_gen_sep
import kekmech.ru.res_strings_cmp.rooms_month_short_apr
import kekmech.ru.res_strings_cmp.rooms_month_short_aug
import kekmech.ru.res_strings_cmp.rooms_month_short_dec
import kekmech.ru.res_strings_cmp.rooms_month_short_feb
import kekmech.ru.res_strings_cmp.rooms_month_short_jan
import kekmech.ru.res_strings_cmp.rooms_month_short_jul
import kekmech.ru.res_strings_cmp.rooms_month_short_jun
import kekmech.ru.res_strings_cmp.rooms_month_short_mar
import kekmech.ru.res_strings_cmp.rooms_month_short_may
import kekmech.ru.res_strings_cmp.rooms_month_short_nov
import kekmech.ru.res_strings_cmp.rooms_month_short_oct
import kekmech.ru.res_strings_cmp.rooms_month_short_sep
import kekmech.ru.res_strings_cmp.rooms_schedule_default_title
import kekmech.ru.res_strings_cmp.rooms_schedule_empty_day_subtitle
import kekmech.ru.res_strings_cmp.rooms_schedule_empty_day_title
import kekmech.ru.res_strings_cmp.rooms_schedule_empty_no_data_subtitle
import kekmech.ru.res_strings_cmp.rooms_schedule_empty_no_data_title
import kekmech.ru.res_strings_cmp.rooms_schedule_empty_week_subtitle
import kekmech.ru.res_strings_cmp.rooms_schedule_empty_week_title
import kekmech.ru.res_strings_cmp.rooms_schedule_error_default_message
import kekmech.ru.res_strings_cmp.rooms_schedule_error_title
import kekmech.ru.res_strings_cmp.rooms_week_current
import kekmech.ru.res_strings_cmp.rooms_week_non_studying
import kekmech.ru.res_strings_cmp.rooms_week_offset_negative
import kekmech.ru.res_strings_cmp.rooms_week_offset_positive
import kekmech.ru.res_strings_cmp.rooms_week_studying
import kekmech.ru.shared.ClassCard
import kekmech.ru.ui_icons.MpeiIcons
import kekmech.ru.ui_kit_topappbar.TopAppBar
import kekmech.ru.ui_shimmer.MpeiEmptyState
import kekmech.ru.ui_shimmer.MpeiErrorState
import kekmech.ru.ui_shimmer.MpeiSkeletonCard
import kekmech.ru.ui_theme.theme.MpeixTheme
import kotlinx.coroutines.CancellationException
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource
import kotlin.time.ExperimentalTime

private val ScreenHorizontalPadding = 16.dp
private val ListVerticalPadding = 12.dp
private val CardSpacing = 8.dp
private val BorderWidth = 1.dp
private val TouchTargetSize = 48.dp
private val ActionIconSize = 20.dp
private val StateIconSize = 32.dp
private const val FLIP_ROTATION_DEGREES = 180f
private const val SKELETON_COUNT = 4
private const val SKELETON_LINES = 3
private const val TABULAR_NUMERALS = "tnum"
private const val EN_DASH = "\u2013"

@Immutable
private sealed interface AuditoriumLoadState {
    data object Loading : AuditoriumLoadState
    data class Ready(val week: Week?) : AuditoriumLoadState
    data class Error(val message: String?) : AuditoriumLoadState
}

/**
 * Full-screen weekly timetable for a single auditorium loaded via [ScheduleService.getAuditoriumWeek].
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalTime::class)
@Composable
public fun AuditoriumScheduleScreen(
    auditoriumOid: Long,
    name: String,
    scheduleService: ScheduleService,
    onBack: () -> Unit,
) {
    val palette = MpeixTheme.palette
    val today = remember { moscowDate() }
    var weekOffset by remember(auditoriumOid, name) { mutableIntStateOf(0) }
    var reloadTrigger by remember(auditoriumOid, name) { mutableIntStateOf(0) }
    var loadState by remember(auditoriumOid, name) {
        mutableStateOf<AuditoriumLoadState>(AuditoriumLoadState.Loading)
    }

    LaunchedEffect(auditoriumOid, name, scheduleService, weekOffset, reloadTrigger) {
        loadState = AuditoriumLoadState.Loading
        loadState = try {
            val schedule = scheduleService.getAuditoriumWeek(
                auditoriumOid = auditoriumOid,
                name = name,
                weekOffset = weekOffset,
            )
            AuditoriumLoadState.Ready(schedule.weeks.firstOrNull())
        } catch (e: CancellationException) {
            throw e
        } catch (@Suppress("TooGenericExceptionCaught") e: Exception) {
            AuditoriumLoadState.Error(e.message)
        }
    }

    val activeWeek = (loadState as? AuditoriumLoadState.Ready)?.week
    val isLoading = loadState is AuditoriumLoadState.Loading
    val defaultRoomLabel = stringResource(Res.string.rooms_schedule_default_title)
    val displayTitle = name.ifBlank { defaultRoomLabel }
    val displaySubtitle = if (name.isBlank()) null else defaultRoomLabel

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .safeDrawingPadding(),
        containerColor = palette.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = displayTitle,
                subtitle = displaySubtitle,
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.size(TouchTargetSize),
                    ) {
                        Icon(
                            imageVector = MpeiIcons.Back,
                            contentDescription = stringResource(Res.string.rooms_action_back),
                            tint = palette.content,
                            modifier = Modifier.size(ActionIconSize),
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { reloadTrigger += 1 },
                        enabled = !isLoading,
                        modifier = Modifier.size(TouchTargetSize),
                    ) {
                        Icon(
                            imageVector = MpeiIcons.Refresh,
                            contentDescription = stringResource(Res.string.rooms_action_refresh_schedule),
                            tint = if (isLoading) palette.contentDisabled else palette.contentVariant,
                            modifier = Modifier.size(ActionIconSize),
                        )
                    }
                },
                windowInsets = WindowInsets(0, 0, 0, 0),
                showDivider = true,
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            AuditoriumWeekNavigationRow(
                label = auditoriumWeekLabel(week = activeWeek, weekOffset = weekOffset),
                dateRange = if (activeWeek != null) auditoriumWeekDateRange(activeWeek) else null,
                onPrevious = { weekOffset -= 1 },
                onNext = { weekOffset += 1 },
            )
            HorizontalDivider(thickness = BorderWidth, color = palette.outline)

            when (val current = loadState) {
                AuditoriumLoadState.Loading -> AuditoriumLoadingContent(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                )
                is AuditoriumLoadState.Error -> Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    contentAlignment = Alignment.Center,
                ) {
                    MpeiErrorState(
                        title = stringResource(Res.string.rooms_schedule_error_title),
                        message = current.message?.takeIf { it.isNotBlank() }
                            ?: stringResource(Res.string.rooms_schedule_error_default_message),
                        retryLabel = stringResource(Res.string.rooms_action_retry),
                        onRetry = { reloadTrigger += 1 },
                        icon = {
                            Icon(
                                imageVector = MpeiIcons.Error,
                                contentDescription = null,
                                tint = palette.error,
                                modifier = Modifier.size(StateIconSize),
                            )
                        },
                    )
                }
                is AuditoriumLoadState.Ready -> AuditoriumWeekContent(
                    auditoriumOid = auditoriumOid,
                    week = current.week,
                    today = today,
                    onRefresh = { reloadTrigger += 1 },
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                )
            }
        }
    }
}

@Composable
private fun AuditoriumWeekNavigationRow(
    label: String,
    dateRange: String?,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        IconButton(
            onClick = onPrevious,
            modifier = Modifier.size(TouchTargetSize),
        ) {
            Icon(
                imageVector = MpeiIcons.ChevronRight,
                contentDescription = stringResource(Res.string.rooms_cd_previous_week),
                tint = palette.content,
                modifier = Modifier
                    .size(ActionIconSize)
                    .rotate(FLIP_ROTATION_DEGREES),
            )
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = label,
                style = typography.numericNormal.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = TABULAR_NUMERALS,
                ),
                color = palette.content,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
            if (dateRange != null) {
                Text(
                    text = dateRange,
                    style = typography.labelNormal.copy(fontFeatureSettings = TABULAR_NUMERALS),
                    color = palette.contentVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
            }
        }
        IconButton(
            onClick = onNext,
            modifier = Modifier.size(TouchTargetSize),
        ) {
            Icon(
                imageVector = MpeiIcons.ChevronRight,
                contentDescription = stringResource(Res.string.rooms_cd_next_week),
                tint = palette.content,
                modifier = Modifier.size(ActionIconSize),
            )
        }
    }
}

@Composable
private fun AuditoriumLoadingContent(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(
            horizontal = ScreenHorizontalPadding,
            vertical = ListVerticalPadding,
        ),
        verticalArrangement = Arrangement.spacedBy(CardSpacing),
    ) {
        repeat(SKELETON_COUNT) {
            MpeiSkeletonCard(lines = SKELETON_LINES)
        }
    }
}

@Composable
private fun AuditoriumWeekContent(
    auditoriumOid: Long,
    week: Week?,
    today: LocalDate,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = MpeixTheme.palette

    if (week == null || week.days.isEmpty()) {
        Box(
            modifier = modifier.verticalScroll(rememberScrollState()),
            contentAlignment = Alignment.Center,
        ) {
            MpeiEmptyState(
                title = stringResource(Res.string.rooms_schedule_empty_no_data_title),
                subtitle = stringResource(Res.string.rooms_schedule_empty_no_data_subtitle),
                actionLabel = stringResource(Res.string.rooms_action_refresh),
                onAction = onRefresh,
                icon = {
                    Icon(
                        imageVector = MpeiIcons.Calendar,
                        contentDescription = null,
                        tint = palette.contentVariant,
                        modifier = Modifier.size(StateIconSize),
                    )
                },
            )
        }
        return
    }

    val hasClassesInWeek = remember(week) { week.days.any { it.classes.isNotEmpty() } }
    if (!hasClassesInWeek) {
        Box(
            modifier = modifier.verticalScroll(rememberScrollState()),
            contentAlignment = Alignment.Center,
        ) {
            MpeiEmptyState(
                title = stringResource(Res.string.rooms_schedule_empty_week_title),
                subtitle = stringResource(Res.string.rooms_schedule_empty_week_subtitle),
                icon = {
                    Icon(
                        imageVector = MpeiIcons.Calendar,
                        contentDescription = null,
                        tint = palette.contentVariant,
                        modifier = Modifier.size(StateIconSize),
                    )
                },
            )
        }
        return
    }

    var selectedDayIndex by remember(auditoriumOid, week.firstDayOfWeek) {
        mutableIntStateOf(initialDayIndex(week, today))
    }
    val day = week.days.getOrNull(selectedDayIndex) ?: week.days.first()

    Column(modifier = modifier) {
        DaySelector(
            week = week,
            today = today,
            selected = selectedDayIndex,
            onSelect = { selectedDayIndex = it },
        )
        Spacer(modifier = Modifier.height(4.dp))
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
            item(key = "day_title_${day.date}") {
                Text(
                    text = dayTitle(day.date),
                    style = MpeixTheme.typography.paragraphBigAccent.copy(
                        fontFeatureSettings = TABULAR_NUMERALS,
                    ),
                    color = palette.content,
                    modifier = Modifier.padding(bottom = 2.dp),
                )
            }
            if (day.classes.isEmpty()) {
                item(key = "empty_day_${day.date}") {
                    MpeiEmptyState(
                        title = stringResource(Res.string.rooms_schedule_empty_day_title),
                        subtitle = stringResource(Res.string.rooms_schedule_empty_day_subtitle),
                        icon = {
                            Icon(
                                imageVector = MpeiIcons.Calendar,
                                contentDescription = null,
                                tint = palette.contentVariant,
                                modifier = Modifier.size(StateIconSize),
                            )
                        },
                    )
                }
            } else {
                itemsIndexed(
                    items = day.classes,
                    key = { index, classes -> "${day.date}_${index}_${classes.name}_${classes.time.start}" },
                ) { _, classes ->
                    ClassCard(
                        classes = classes,
                        note = null,
                    )
                }
            }
        }
    }
}

@Composable
private fun auditoriumWeekLabel(week: Week?, weekOffset: Int): String {
    if (week == null) {
        return when {
            weekOffset == 0 -> stringResource(Res.string.rooms_week_current)
            weekOffset > 0 -> stringResource(Res.string.rooms_week_offset_positive, weekOffset)
            else -> stringResource(Res.string.rooms_week_offset_negative, weekOffset)
        }
    }
    return when (val number = week.weekOfSemester) {
        is WeekOfSemester.Studying -> stringResource(Res.string.rooms_week_studying, number.num)
        WeekOfSemester.NonStudying -> stringResource(Res.string.rooms_week_non_studying)
    }
}

@Composable
private fun auditoriumWeekDateRange(week: Week): String? {
    val first = week.days.firstOrNull()?.date ?: return null
    val last = week.days.lastOrNull()?.date ?: return null
    return if (first.month == last.month) {
        "${first.day}$EN_DASH${last.day} ${monthGenitive(last.month.ordinal)}"
    } else {
        "${first.day} ${monthShort(first.month.ordinal)} $EN_DASH ${last.day} ${monthShort(last.month.ordinal)}"
    }
}

@Composable
private fun monthGenitive(monthIndex: Int): String = stringResource(
    when (monthIndex) {
        0 -> Res.string.rooms_month_gen_jan
        1 -> Res.string.rooms_month_gen_feb
        2 -> Res.string.rooms_month_gen_mar
        3 -> Res.string.rooms_month_gen_apr
        4 -> Res.string.rooms_month_gen_may
        5 -> Res.string.rooms_month_gen_jun
        6 -> Res.string.rooms_month_gen_jul
        7 -> Res.string.rooms_month_gen_aug
        8 -> Res.string.rooms_month_gen_sep
        9 -> Res.string.rooms_month_gen_oct
        10 -> Res.string.rooms_month_gen_nov
        else -> Res.string.rooms_month_gen_dec
    },
)

@Composable
private fun monthShort(monthIndex: Int): String = stringResource(
    when (monthIndex) {
        0 -> Res.string.rooms_month_short_jan
        1 -> Res.string.rooms_month_short_feb
        2 -> Res.string.rooms_month_short_mar
        3 -> Res.string.rooms_month_short_apr
        4 -> Res.string.rooms_month_short_may
        5 -> Res.string.rooms_month_short_jun
        6 -> Res.string.rooms_month_short_jul
        7 -> Res.string.rooms_month_short_aug
        8 -> Res.string.rooms_month_short_sep
        9 -> Res.string.rooms_month_short_oct
        10 -> Res.string.rooms_month_short_nov
        else -> Res.string.rooms_month_short_dec
    },
)
