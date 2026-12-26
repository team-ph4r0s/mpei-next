@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package kekmech.ru.shared.bars

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kekmech.ru.feature_bars_shared.AttendanceRisk
import kekmech.ru.feature_bars_shared.AttendanceRules
import kekmech.ru.feature_bars_shared.AttendanceSummary
import kekmech.ru.feature_bars_shared.BarsUiState
import kekmech.ru.feature_bars_shared.DisciplineAttendance
import kekmech.ru.lib_bars_parser.BarsAttendanceRecord
import kekmech.ru.lib_bars_parser.BarsAttendanceStatus
import kekmech.ru.ui_icons.MpeiIcons
import kekmech.ru.ui_kit_buttons.MpeiPrimaryButton
import kekmech.ru.ui_shimmer.MpeiEmptyState
import kekmech.ru.ui_shimmer.MpeiSkeletonCard
import kekmech.ru.ui_theme.theme.MpeixTheme

private val HorizontalPadding = 16.dp
private val VerticalPadding = 16.dp
private val SectionSpacing = 12.dp
private val CardPadding = 16.dp
private val CardInnerSpacing = 10.dp
private val CompactSpacing = 8.dp
private val TinySpacing = 4.dp
private val CardCornerRadius = 12.dp
private val CardBorderWidth = 1.dp
private val PillCornerRadius = 10.dp
private val PillHorizontalPadding = 8.dp
private val PillVerticalPadding = 8.dp
private val BadgeCornerRadius = 8.dp
private val BadgeHorizontalPadding = 8.dp
private val BadgeVerticalPadding = 4.dp
private val ChipCornerRadius = 8.dp
private val ChipBorderWidth = 1.dp
private val ProgressBarHeight = 8.dp
private val ProgressBarCornerRadius = 4.dp
private val QrIconSize = 18.dp
private val BadgeIconSize = 14.dp
private val ChevronSize = 18.dp
private val EmptyIconSize = 36.dp
private val ExpandRowMinHeight = 32.dp
private val RecordVerticalPadding = 8.dp
private val ActionChipMinHeight = 48.dp
private val ActionChipHorizontalPadding = 12.dp
private val ActionChipVerticalPadding = 8.dp
private val ActionChipIconSpacing = 6.dp
private val ActionChipIconSize = 16.dp
private const val SKELETON_DISCIPLINE_COUNT = 3
private const val SKELETON_OVERVIEW_LINES = 3
private const val SKELETON_DISCIPLINE_LINES = 3
private const val STREAK_WARNING_THRESHOLD = 2
private const val DIVIDER_ALPHA = 0.6f
private const val BADGE_BORDER_ALPHA = 0.3f
private const val OLED_SELECTED_CHIP_BORDER_ALPHA = 0.5f
private const val TABULAR_NUMERALS = "tnum"
private const val EXPANDED_ROTATION = 180f
private const val COLLAPSED_ROTATION = 0f
private const val MIN_DATE_DAY = 1
private const val MAX_DATE_DAY = 31
private const val MIN_DATE_MONTH = 1
private const val MAX_DATE_MONTH = 12
private val RECORD_DATE_REGEX = Regex("^(\\d{1,2})\\.(\\d{1,2})\\.(\\d{2}|\\d{4})$")

private const val QR_BUTTON_LABEL = "Отметиться по QR"
private const val QR_CARD_TITLE = "Отметка на занятии"
private const val QR_CARD_SUBTITLE = "Отсканируйте QR-код преподавателя для быстрой фиксации явки"
private const val OVERVIEW_TITLE = "Посещаемость за семестр"
private const val METRIC_PRESENT_LABEL = "Был"
private const val METRIC_EXCUSED_LABEL = "Уваж."
private const val METRIC_ABSENT_LABEL = "Пропуск"
private const val SORT_LABEL = "Сортировка"
private const val RULE_HINT =
    "Риск недопуска: от 25% неуважительных пропусков (при 4 и более занятиях) или 3 подряд."
private const val EMPTY_NOT_LOADED_TITLE = "Посещаемость не загружена"
private const val EMPTY_NOT_LOADED_SUBTITLE = "Обновите вкладку, чтобы загрузить отметки из БАРС"
private const val EMPTY_NO_RECORDS_TITLE = "Пока нет отметок о посещаемости"
private const val EMPTY_NO_RECORDS_SUBTITLE = "Записи появятся после первых отмеченных занятий"
private const val FILTER_RESET_LABEL = "Показать все"
private const val ACTION_TEACHER_SCHEDULE_LABEL = "Расписание преподавателя"
private const val ACTION_DISCIPLINE_NOTES_LABEL = "Заметки по предмету"

private enum class AttendanceFilter(val label: String) {
    ALL("Все"),
    ABSENT("Пропуски"),
    EXCUSED("Уваж."),
    PRESENT("Посещ."),
}

private enum class AttendanceSort(val label: String) {
    RISK("По риску"),
    NAME("По названию"),
}

@Immutable
private data class FilteredDiscipline(
    val discipline: DisciplineAttendance,
    val records: List<BarsAttendanceRecord>,
)

@Immutable
private data class RiskStyle(
    val label: String,
    val icon: ImageVector,
    val foreground: Color,
    val background: Color,
)

@Immutable
private data class StatusStyle(
    val label: String,
    val foreground: Color,
    val background: Color,
)

/**
 * Engineering-minimalism attendance tab for BARS MPEI.
 *
 * Shows a quick QR attendance check-in action card, an overall attendance progress card
 * with tabular-numeral counters, status filter and discipline sort chips, and
 * discipline risk breakdown cards with progress indicators and expandable class rows.
 */
@Composable
public fun BarsAttendanceTab(
    state: BarsUiState.Content,
    onOpenQrScanner: () -> Unit = {},
    onOpenTeacherSchedule: (String) -> Unit = {},
    onOpenDisciplineNotes: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var selectedFilter by remember { mutableStateOf(AttendanceFilter.ALL) }
    var selectedSort by remember { mutableStateOf(AttendanceSort.RISK) }
    var expandedOverrides by remember(selectedFilter) { mutableStateOf<Map<String, Boolean>>(emptyMap()) }
    val attendance = state.attendance

    val filteredDisciplines = remember(attendance, selectedFilter, selectedSort) {
        if (attendance == null) {
            emptyList()
        } else {
            val matchingDisciplines = attendance.disciplines.mapNotNull { discipline ->
                val matching = discipline.records.filter { record ->
                    matchesFilter(record.status, selectedFilter)
                }
                if (matching.isEmpty()) {
                    null
                } else {
                    FilteredDiscipline(discipline = discipline, records = matching)
                }
            }
            sortFilteredDisciplines(matchingDisciplines, selectedSort)
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MpeixTheme.palette.background),
        contentPadding = PaddingValues(vertical = VerticalPadding),
        verticalArrangement = Arrangement.spacedBy(SectionSpacing),
    ) {
        item(key = "attendance_qr_action") {
            QrAttendanceCard(
                onOpenQrScanner = onOpenQrScanner,
                modifier = Modifier.padding(horizontal = HorizontalPadding),
            )
        }

        when {
            state.loading && attendance == null -> {
                item(key = "attendance_skeleton_overview") {
                    MpeiSkeletonCard(
                        lines = SKELETON_OVERVIEW_LINES,
                        modifier = Modifier.padding(horizontal = HorizontalPadding),
                    )
                }
                items(
                    count = SKELETON_DISCIPLINE_COUNT,
                    key = { index -> "attendance_skeleton_discipline_$index" },
                ) {
                    MpeiSkeletonCard(
                        lines = SKELETON_DISCIPLINE_LINES,
                        modifier = Modifier.padding(horizontal = HorizontalPadding),
                    )
                }
            }

            attendance == null -> {
                item(key = "attendance_not_loaded") {
                    MpeiEmptyState(
                        title = EMPTY_NOT_LOADED_TITLE,
                        subtitle = EMPTY_NOT_LOADED_SUBTITLE,
                        icon = {
                            Icon(
                                imageVector = MpeiIcons.Calendar,
                                contentDescription = null,
                                tint = MpeixTheme.palette.contentVariant,
                                modifier = Modifier.size(EmptyIconSize),
                            )
                        },
                        modifier = Modifier.padding(horizontal = HorizontalPadding),
                    )
                }
            }

            !attendance.hasRecords -> {
                item(key = "attendance_empty_records") {
                    MpeiEmptyState(
                        title = EMPTY_NO_RECORDS_TITLE,
                        subtitle = EMPTY_NO_RECORDS_SUBTITLE,
                        icon = {
                            Icon(
                                imageVector = MpeiIcons.Calendar,
                                contentDescription = null,
                                tint = MpeixTheme.palette.contentVariant,
                                modifier = Modifier.size(EmptyIconSize),
                            )
                        },
                        modifier = Modifier.padding(horizontal = HorizontalPadding),
                    )
                }
            }

            else -> {
                item(key = "attendance_overview") {
                    AttendanceOverviewCard(
                        attendance = attendance,
                        modifier = Modifier.padding(horizontal = HorizontalPadding),
                    )
                }

                item(key = "attendance_filters") {
                    AttendanceFilterRow(
                        selected = selectedFilter,
                        onSelect = { selectedFilter = it },
                    )
                }

                item(key = "attendance_sort") {
                    AttendanceSortRow(
                        selected = selectedSort,
                        onSelect = { selectedSort = it },
                    )
                }

                if (filteredDisciplines.isEmpty()) {
                    item(key = "attendance_filter_empty") {
                        MpeiEmptyState(
                            title = emptyFilterMessage(selectedFilter),
                            actionLabel = FILTER_RESET_LABEL,
                            onAction = { selectedFilter = AttendanceFilter.ALL },
                            icon = {
                                Icon(
                                    imageVector = MpeiIcons.Success,
                                    contentDescription = null,
                                    tint = MpeixTheme.palette.greenMarkColor,
                                    modifier = Modifier.size(EmptyIconSize),
                                )
                            },
                            modifier = Modifier.padding(horizontal = HorizontalPadding),
                        )
                    }
                } else {
                    val defaultExpanded = selectedFilter != AttendanceFilter.ALL
                    items(
                        items = filteredDisciplines,
                        key = { item -> "attendance_discipline_${item.discipline.name}" },
                    ) { item ->
                        val isExpanded = expandedOverrides[item.discipline.name] ?: defaultExpanded
                        DisciplineAttendanceCard(
                            discipline = item.discipline,
                            records = item.records,
                            isExpanded = isExpanded,
                            onToggle = {
                                expandedOverrides = expandedOverrides + (item.discipline.name to !isExpanded)
                            },
                            onOpenTeacherSchedule = onOpenTeacherSchedule,
                            onOpenDisciplineNotes = onOpenDisciplineNotes,
                            modifier = Modifier.padding(horizontal = HorizontalPadding),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AttendanceSurface(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val palette = MpeixTheme.palette
    val shape = RoundedCornerShape(CardCornerRadius)
    val border = BorderStroke(CardBorderWidth, palette.outline)
    if (onClick != null) {
        Surface(onClick = onClick, modifier = modifier.fillMaxWidth(), shape = shape, color = palette.surface, border = border, content = content)
    } else {
        Surface(modifier = modifier.fillMaxWidth(), shape = shape, color = palette.surface, border = border, content = content)
    }
}

@Composable
private fun QrAttendanceCard(onOpenQrScanner: () -> Unit, modifier: Modifier = Modifier) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography
    AttendanceSurface(modifier = modifier) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(CardPadding),
            verticalArrangement = Arrangement.spacedBy(CardInnerSpacing),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(text = QR_CARD_TITLE, style = typography.labelBig, color = palette.content)
                Text(text = QR_CARD_SUBTITLE, style = typography.labelNormal, color = palette.contentVariant)
            }
            MpeiPrimaryButton(
                text = QR_BUTTON_LABEL,
                onClick = onOpenQrScanner,
                leadingIcon = { Icon(MpeiIcons.QrCode, contentDescription = null, modifier = Modifier.size(QrIconSize)) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun AttendanceOverviewCard(attendance: AttendanceSummary, modifier: Modifier = Modifier) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography
    val barColor = riskStyle(overallRisk(attendance)).foreground

    AttendanceSurface(modifier = modifier) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(CardPadding),
            verticalArrangement = Arrangement.spacedBy(CardInnerSpacing),
        ) {
            Text(text = OVERVIEW_TITLE, style = typography.labelBig, color = palette.contentVariant)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                Text(
                    text = "${attendance.percent}%",
                    style = typography.numericBig.copy(fontFeatureSettings = TABULAR_NUMERALS),
                    color = palette.content,
                )
                Text(
                    text = "${attendance.present + attendance.excused} из ${attendance.total}",
                    style = typography.numericSmall.copy(fontFeatureSettings = TABULAR_NUMERALS),
                    color = palette.contentVariant,
                )
            }
            AttendanceProgressBar(
                percent = attendance.percent,
                color = barColor,
                description = "Общая посещаемость ${attendance.percent}%",
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(CompactSpacing)) {
                AttendanceMetricPill(attendance.present, METRIC_PRESENT_LABEL, palette.greenMarkColor, palette.greenBgMarkColor, Modifier.weight(1f))
                AttendanceMetricPill(attendance.excused, METRIC_EXCUSED_LABEL, palette.yellowMarkColor, palette.yellowBgMarkColor, Modifier.weight(1f))
                AttendanceMetricPill(attendance.absent, METRIC_ABSENT_LABEL, palette.redMarkColor, palette.redBgMarkColor, Modifier.weight(1f))
            }
            Text(text = RULE_HINT, style = typography.labelNormal, color = palette.contentVariant)
        }
    }
}

@Composable
private fun AttendanceMetricPill(
    count: Int,
    label: String,
    foreground: Color,
    background: Color,
    modifier: Modifier = Modifier,
) {
    val typography = MpeixTheme.typography
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(PillCornerRadius),
        color = background,
        border = BorderStroke(CardBorderWidth, foreground.copy(alpha = BADGE_BORDER_ALPHA)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = PillHorizontalPadding, vertical = PillVerticalPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = count.toString(),
                style = typography.numericNormal.copy(fontFeatureSettings = TABULAR_NUMERALS),
                color = foreground,
                maxLines = 1,
            )
            Text(
                text = label,
                style = typography.labelNormal,
                color = foreground,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun AttendanceFilterRow(
    selected: AttendanceFilter,
    onSelect: (AttendanceFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = HorizontalPadding),
        horizontalArrangement = Arrangement.spacedBy(CompactSpacing),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items(items = AttendanceFilter.entries, key = { it.name }) { filter ->
            AttendanceFilterChip(
                label = filter.label,
                selected = filter == selected,
                onClick = { onSelect(filter) },
            )
        }
    }
}

@Composable
private fun AttendanceSortRow(
    selected: AttendanceSort,
    onSelect: (AttendanceSort) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = HorizontalPadding),
        horizontalArrangement = Arrangement.spacedBy(CompactSpacing),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        item(key = "attendance_sort_label") {
            Text(
                text = SORT_LABEL,
                style = typography.labelNormal,
                color = palette.contentVariant,
                maxLines = 1,
            )
        }
        items(items = AttendanceSort.entries, key = { it.name }) { option ->
            AttendanceFilterChip(
                label = option.label,
                selected = option == selected,
                onClick = { onSelect(option) },
            )
        }
    }
}

@Composable
private fun AttendanceFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(text = label, style = typography.labelBig, maxLines = 1) },
        shape = RoundedCornerShape(ChipCornerRadius),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = palette.outline,
            selectedBorderColor = if (palette.isOled) {
                palette.primary.copy(alpha = OLED_SELECTED_CHIP_BORDER_ALPHA)
            } else {
                palette.primaryContainer
            },
            borderWidth = ChipBorderWidth,
            selectedBorderWidth = ChipBorderWidth,
        ),
        colors = FilterChipDefaults.filterChipColors(
            containerColor = palette.surface,
            labelColor = palette.contentVariant,
            selectedContainerColor = palette.primaryContainer,
            selectedLabelColor = palette.onPrimaryContainer,
        ),
    )
}

@Composable
private fun DisciplineAttendanceCard(
    discipline: DisciplineAttendance,
    records: List<BarsAttendanceRecord>,
    isExpanded: Boolean,
    onToggle: () -> Unit,
    onOpenTeacherSchedule: (String) -> Unit,
    onOpenDisciplineNotes: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography
    val style = riskStyle(discipline.risk)
    val chevronRotation by animateFloatAsState(
        targetValue = if (isExpanded) EXPANDED_ROTATION else COLLAPSED_ROTATION,
        label = "attendanceChevronRotation",
    )

    AttendanceSurface(modifier = modifier, onClick = onToggle) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(CardPadding),
            verticalArrangement = Arrangement.spacedBy(CardInnerSpacing),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(CompactSpacing),
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = discipline.name,
                        style = typography.paragraphBigAccent,
                        color = palette.content,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    discipline.assessmentType?.takeIf(String::isNotBlank)?.let { type ->
                        Text(text = type, style = typography.labelNormal, color = palette.contentVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                RiskBadge(style = style)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(CompactSpacing),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AttendanceProgressBar(
                    percent = discipline.percent,
                    color = style.foreground,
                    description = "${discipline.name}: посещаемость ${discipline.percent}%",
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "${discipline.percent}%",
                    style = typography.numericNormal.copy(fontFeatureSettings = TABULAR_NUMERALS),
                    color = palette.content,
                    maxLines = 1,
                )
            }

            DisciplineCountersRow(discipline = discipline)

            if (discipline.currentSkipStreak >= STREAK_WARNING_THRESHOLD) {
                SkipStreakPill(streak = discipline.currentSkipStreak)
            }

            HorizontalDivider(thickness = CardBorderWidth, color = palette.outline.copy(alpha = DIVIDER_ALPHA))

            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = ExpandRowMinHeight),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (isExpanded) "Скрыть занятия (${records.size})" else "Показать занятия (${records.size})",
                    style = typography.labelBig,
                    color = palette.primary,
                )
                Icon(
                    imageVector = MpeiIcons.ChevronDown,
                    contentDescription = null,
                    tint = palette.primary,
                    modifier = Modifier.size(ChevronSize).rotate(chevronRotation),
                )
            }

            AnimatedVisibility(visible = isExpanded, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                val teacherName = remember(discipline.records) {
                    discipline.records
                        .map { it.teacher.trim() }
                        .filter { it.isNotEmpty() }
                        .distinct()
                        .singleOrNull()
                }
                val disciplineName = discipline.name.trim().takeIf { it.isNotEmpty() }
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(CompactSpacing),
                ) {
                    if (teacherName != null || disciplineName != null) {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(CompactSpacing),
                            verticalArrangement = Arrangement.spacedBy(CompactSpacing),
                        ) {
                            if (teacherName != null) {
                                AttendanceActionChip(
                                    label = ACTION_TEACHER_SCHEDULE_LABEL,
                                    icon = MpeiIcons.Calendar,
                                    onClick = { onOpenTeacherSchedule(teacherName) },
                                )
                            }
                            if (disciplineName != null) {
                                AttendanceActionChip(
                                    label = ACTION_DISCIPLINE_NOTES_LABEL,
                                    icon = MpeiIcons.Note,
                                    onClick = { onOpenDisciplineNotes(disciplineName) },
                                )
                            }
                        }
                    }
                    Column(modifier = Modifier.fillMaxWidth()) {
                        records.forEachIndexed { index, record ->
                            if (index > 0) {
                                HorizontalDivider(thickness = CardBorderWidth, color = palette.outline.copy(alpha = DIVIDER_ALPHA))
                            }
                            AttendanceRecordRow(record = record)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AttendanceActionChip(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography
    Surface(
        onClick = onClick,
        modifier = Modifier.heightIn(min = ActionChipMinHeight),
        shape = RoundedCornerShape(ChipCornerRadius),
        color = if (palette.isOled) palette.surface else palette.surfacePlus1,
        contentColor = palette.content,
        border = BorderStroke(CardBorderWidth, palette.outline),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = ActionChipHorizontalPadding,
                vertical = ActionChipVerticalPadding,
            ),
            horizontalArrangement = Arrangement.spacedBy(ActionChipIconSpacing),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = palette.primary,
                modifier = Modifier.size(ActionChipIconSize),
            )
            Text(
                text = label,
                style = typography.labelBig,
                color = palette.content,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun DisciplineCountersRow(discipline: DisciplineAttendance) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(CardInnerSpacing),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = "Всего: ${discipline.total}", style = typography.numericSmall, color = palette.contentVariant, maxLines = 1)
        Text(text = "Был: ${discipline.present}", style = typography.numericSmall, color = palette.greenMarkColor, maxLines = 1)
        if (discipline.excused > 0) {
            Text(text = "Уваж.: ${discipline.excused}", style = typography.numericSmall, color = palette.yellowMarkColor, maxLines = 1)
        }
        if (discipline.absent > 0) {
            Text(text = "Н: ${discipline.absent}", style = typography.numericSmall, color = palette.redMarkColor, maxLines = 1)
        }
    }
}

@Composable
private fun AttendanceRecordRow(record: BarsAttendanceRecord) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography
    val status = statusStyle(record.status)
    val headline = buildList {
        add(formatRecordDate(record.date))
        record.pair?.let { add("$it пара") }
        if (!record.timeStart.isNullOrBlank() && !record.timeEnd.isNullOrBlank()) {
            add("${record.timeStart}-${record.timeEnd}")
        }
    }.joinToString(", ")
    val details = buildList {
        if (record.kind.isNotBlank()) add(record.kind)
        if (record.teacher.isNotBlank()) add(record.teacher)
    }.joinToString(", ")

    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = RecordVerticalPadding),
        horizontalArrangement = Arrangement.spacedBy(CompactSpacing),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(text = headline, style = typography.numericSmall, color = palette.content, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (details.isNotBlank()) {
                Text(text = details, style = typography.labelNormal, color = palette.contentVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        AttendanceBadgePill(label = status.label, foreground = status.foreground, background = status.background)
    }
}

@Composable
private fun SkipStreakPill(streak: Int) {
    val palette = MpeixTheme.palette
    val isCritical = streak >= AttendanceRules.CRITICAL_STREAK
    AttendanceBadgePill(
        label = "Серия пропусков: $streak",
        foreground = if (isCritical) palette.redMarkColor else palette.yellowMarkColor,
        background = if (isCritical) palette.redBgMarkColor else palette.yellowBgMarkColor,
        icon = if (isCritical) MpeiIcons.Error else MpeiIcons.Warning,
        tabular = true,
    )
}

@Composable
private fun RiskBadge(style: RiskStyle) {
    AttendanceBadgePill(
        label = style.label,
        foreground = style.foreground,
        background = style.background,
        icon = style.icon,
    )
}

@Composable
private fun AttendanceBadgePill(
    label: String,
    foreground: Color,
    background: Color,
    icon: ImageVector? = null,
    tabular: Boolean = false,
) {
    val textStyle = MpeixTheme.typography.labelNormal.let { base ->
        if (tabular) base.copy(fontFeatureSettings = TABULAR_NUMERALS) else base
    }
    Surface(
        shape = RoundedCornerShape(BadgeCornerRadius),
        color = background,
        border = BorderStroke(CardBorderWidth, foreground.copy(alpha = BADGE_BORDER_ALPHA)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = BadgeHorizontalPadding, vertical = BadgeVerticalPadding),
            horizontalArrangement = Arrangement.spacedBy(TinySpacing),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) {
                Icon(imageVector = icon, contentDescription = null, tint = foreground, modifier = Modifier.size(BadgeIconSize))
            }
            Text(text = label, style = textStyle, color = foreground, maxLines = 1)
        }
    }
}

@Composable
private fun AttendanceProgressBar(
    percent: Int,
    color: Color,
    description: String,
    modifier: Modifier = Modifier,
) {
    val palette = MpeixTheme.palette
    val targetFraction = (percent.coerceIn(0, 100)) / 100f
    val animatedFraction by animateFloatAsState(
        targetValue = targetFraction,
        label = "attendanceProgressFraction",
    )
    val trackColor = if (palette.isDark) palette.outline else palette.surfacePlus3

    LinearProgressIndicator(
        progress = { animatedFraction },
        modifier = modifier
            .fillMaxWidth()
            .height(ProgressBarHeight)
            .clip(RoundedCornerShape(ProgressBarCornerRadius))
            .semantics { contentDescription = description },
        color = color,
        trackColor = trackColor,
        strokeCap = StrokeCap.Round,
        gapSize = 0.dp,
        drawStopIndicator = {},
    )
}

private fun overallRisk(attendance: AttendanceSummary): AttendanceRisk = when {
    attendance.absent == 0 -> AttendanceRisk.OK
    attendance.disciplines.any {
        it.longestSkipStreak >= AttendanceRules.CRITICAL_STREAK ||
            it.currentSkipStreak >= AttendanceRules.CRITICAL_STREAK
    } -> AttendanceRisk.CRITICAL
    attendance.total >= AttendanceRules.MIN_CLASSES_FOR_SHARE &&
        attendance.absent.toDouble() / attendance.total >= AttendanceRules.CRITICAL_SKIP_SHARE ->
        AttendanceRisk.CRITICAL
    else -> AttendanceRisk.WARNING
}

@Composable
private fun riskStyle(risk: AttendanceRisk): RiskStyle {
    val palette = MpeixTheme.palette
    return when (risk) {
        AttendanceRisk.OK -> RiskStyle("Норма", MpeiIcons.Success, palette.greenMarkColor, palette.greenBgMarkColor)
        AttendanceRisk.WARNING -> RiskStyle("Есть пропуски", MpeiIcons.Warning, palette.yellowMarkColor, palette.yellowBgMarkColor)
        AttendanceRisk.CRITICAL -> RiskStyle("Риск недопуска", MpeiIcons.Error, palette.redMarkColor, palette.redBgMarkColor)
    }
}

@Composable
private fun statusStyle(status: BarsAttendanceStatus): StatusStyle {
    val palette = MpeixTheme.palette
    return when (status) {
        BarsAttendanceStatus.PRESENT -> StatusStyle("Был", palette.greenMarkColor, palette.greenBgMarkColor)
        BarsAttendanceStatus.EXCUSED -> StatusStyle("Уваж.", palette.yellowMarkColor, palette.yellowBgMarkColor)
        BarsAttendanceStatus.ABSENT -> StatusStyle("Пропуск", palette.redMarkColor, palette.redBgMarkColor)
        BarsAttendanceStatus.UNKNOWN -> StatusStyle("Неизв.", palette.contentVariant, palette.surfacePlus2)
    }
}

private fun sortFilteredDisciplines(
    items: List<FilteredDiscipline>,
    sort: AttendanceSort,
): List<FilteredDiscipline> = when (sort) {
    AttendanceSort.RISK -> items.sortedWith(
        compareByDescending<FilteredDiscipline> { it.discipline.risk }
            .thenByDescending { it.discipline.absent }
            .thenBy { it.discipline.name.lowercase() },
    )
    AttendanceSort.NAME -> items.sortedBy { it.discipline.name.lowercase() }
}

private fun matchesFilter(
    status: BarsAttendanceStatus,
    filter: AttendanceFilter,
): Boolean = when (filter) {
    AttendanceFilter.ALL -> true
    AttendanceFilter.ABSENT -> status == BarsAttendanceStatus.ABSENT
    AttendanceFilter.EXCUSED -> status == BarsAttendanceStatus.EXCUSED
    AttendanceFilter.PRESENT -> status == BarsAttendanceStatus.PRESENT
}

private fun emptyFilterMessage(filter: AttendanceFilter): String = when (filter) {
    AttendanceFilter.ALL -> EMPTY_NO_RECORDS_TITLE
    AttendanceFilter.ABSENT -> "Нет неуважительных пропусков"
    AttendanceFilter.EXCUSED -> "Нет пропусков по уважительной причине"
    AttendanceFilter.PRESENT -> "Нет отметок о посещении"
}

private fun formatRecordDate(date: String): String {
    val trimmed = date.trim()
    val match = RECORD_DATE_REGEX.matchEntire(trimmed) ?: return trimmed
    val (dayRaw, monthRaw) = match.destructured
    val day = dayRaw.toIntOrNull() ?: return trimmed
    val month = monthRaw.toIntOrNull() ?: return trimmed
    if (day !in MIN_DATE_DAY..MAX_DATE_DAY || month !in MIN_DATE_MONTH..MAX_DATE_MONTH) return trimmed
    return "${day.toString().padStart(2, '0')}.${month.toString().padStart(2, '0')}"
}
