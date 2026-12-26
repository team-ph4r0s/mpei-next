@file:OptIn(ExperimentalMaterial3Api::class)

package kekmech.ru.shared.bars

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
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
import kekmech.ru.res_strings_cmp.Res
import kekmech.ru.res_strings_cmp.blks_att_empty_absent
import kekmech.ru.res_strings_cmp.blks_att_empty_excused
import kekmech.ru.res_strings_cmp.blks_att_empty_no_records_subtitle
import kekmech.ru.res_strings_cmp.blks_att_empty_no_records_title
import kekmech.ru.res_strings_cmp.blks_att_empty_not_loaded_subtitle
import kekmech.ru.res_strings_cmp.blks_att_empty_not_loaded_title
import kekmech.ru.res_strings_cmp.blks_att_empty_present
import kekmech.ru.res_strings_cmp.blks_att_filter_absent
import kekmech.ru.res_strings_cmp.blks_att_filter_all
import kekmech.ru.res_strings_cmp.blks_att_filter_excused
import kekmech.ru.res_strings_cmp.blks_att_filter_present
import kekmech.ru.res_strings_cmp.blks_att_filter_reset
import kekmech.ru.res_strings_cmp.blks_att_overview_title
import kekmech.ru.res_strings_cmp.blks_att_progress_cd
import kekmech.ru.res_strings_cmp.blks_att_qr_button
import kekmech.ru.res_strings_cmp.blks_att_qr_subtitle
import kekmech.ru.res_strings_cmp.blks_att_qr_title
import kekmech.ru.res_strings_cmp.blks_att_ratio
import kekmech.ru.res_strings_cmp.blks_att_rule_hint
import kekmech.ru.res_strings_cmp.blks_att_sort_label
import kekmech.ru.res_strings_cmp.blks_att_sort_name
import kekmech.ru.res_strings_cmp.blks_att_sort_risk
import kekmech.ru.res_strings_cmp.blks_att_status_absent
import kekmech.ru.res_strings_cmp.blks_att_status_excused
import kekmech.ru.res_strings_cmp.blks_att_status_present
import kekmech.ru.ui_icons.MpeiIcons
import kekmech.ru.ui_kit_buttons.MpeiPrimaryButton
import kekmech.ru.ui_shimmer.MpeiEmptyState
import kekmech.ru.ui_shimmer.MpeiSkeletonCard
import kekmech.ru.ui_theme.theme.MpeixTheme
import org.jetbrains.compose.resources.stringResource

private val AttendanceHorizontalPadding = 16.dp
private val AttendanceVerticalPadding = 16.dp
private val AttendanceSectionSpacing = 12.dp
private val AttendanceCardPadding = 16.dp
private val AttendanceCardInnerSpacing = 10.dp
private val AttendanceCompactSpacing = 8.dp
private val AttendanceCardBorderWidth = 1.dp
private val AttendancePillRadius = 10.dp
private val AttendanceChipRadius = 8.dp
private val AttendanceQrIconSize = 18.dp
private val AttendanceEmptyIconSize = 36.dp

private const val AttendanceSkeletonDisciplineCount = 3
private const val AttendanceSkeletonOverviewLines = 3
private const val AttendanceSkeletonDisciplineLines = 3
private const val AttendanceBadgeBorderAlpha = 0.3f
private const val AttendanceOledChipBorderAlpha = 0.5f
private const val AttendanceTabularNumerals = "tnum"

internal enum class AttendanceFilter {
    ALL,
    ABSENT,
    EXCUSED,
    PRESENT,
}

internal enum class AttendanceSort {
    RISK,
    NAME,
}

@Immutable
internal data class FilteredDiscipline(
    val discipline: DisciplineAttendance,
    val records: List<BarsAttendanceRecord>,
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
                val matching = discipline.records.filter { record -> matchesFilter(record.status, selectedFilter) }
                if (matching.isEmpty()) null else FilteredDiscipline(discipline = discipline, records = matching)
            }
            sortFilteredDisciplines(matchingDisciplines, selectedSort)
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MpeixTheme.palette.background),
        contentPadding = PaddingValues(vertical = AttendanceVerticalPadding),
        verticalArrangement = Arrangement.spacedBy(AttendanceSectionSpacing),
    ) {
        item(key = "attendance_qr_action") {
            QrAttendanceCard(
                onOpenQrScanner = onOpenQrScanner,
                modifier = Modifier.padding(horizontal = AttendanceHorizontalPadding),
            )
        }

        when {
            state.loading && attendance == null -> {
                item(key = "attendance_skeleton_overview") {
                    MpeiSkeletonCard(
                        lines = AttendanceSkeletonOverviewLines,
                        modifier = Modifier.padding(horizontal = AttendanceHorizontalPadding),
                    )
                }
                items(
                    count = AttendanceSkeletonDisciplineCount,
                    key = { index -> "attendance_skeleton_discipline_$index" },
                ) {
                    MpeiSkeletonCard(
                        lines = AttendanceSkeletonDisciplineLines,
                        modifier = Modifier.padding(horizontal = AttendanceHorizontalPadding),
                    )
                }
            }

            attendance == null -> {
                item(key = "attendance_not_loaded") {
                    MpeiEmptyState(
                        title = stringResource(Res.string.blks_att_empty_not_loaded_title),
                        subtitle = stringResource(Res.string.blks_att_empty_not_loaded_subtitle),
                        icon = { Icon(MpeiIcons.Calendar, null, Modifier.size(AttendanceEmptyIconSize), MpeixTheme.palette.contentVariant) },
                        modifier = Modifier.padding(horizontal = AttendanceHorizontalPadding),
                    )
                }
            }

            !attendance.hasRecords -> {
                item(key = "attendance_empty_records") {
                    MpeiEmptyState(
                        title = stringResource(Res.string.blks_att_empty_no_records_title),
                        subtitle = stringResource(Res.string.blks_att_empty_no_records_subtitle),
                        icon = { Icon(MpeiIcons.Calendar, null, Modifier.size(AttendanceEmptyIconSize), MpeixTheme.palette.contentVariant) },
                        modifier = Modifier.padding(horizontal = AttendanceHorizontalPadding),
                    )
                }
            }

            else -> {
                item(key = "attendance_overview") {
                    AttendanceOverviewCard(
                        attendance = attendance,
                        risk = overallRisk(attendance),
                        modifier = Modifier.padding(horizontal = AttendanceHorizontalPadding),
                    )
                }
                item(key = "attendance_filters") {
                    AttendanceFilterRow(selected = selectedFilter, onSelect = { selectedFilter = it })
                }
                item(key = "attendance_sort") {
                    AttendanceSortRow(selected = selectedSort, onSelect = { selectedSort = it })
                }
                if (filteredDisciplines.isEmpty()) {
                    item(key = "attendance_filter_empty") {
                        MpeiEmptyState(
                            title = emptyFilterMessage(selectedFilter),
                            actionLabel = stringResource(Res.string.blks_att_filter_reset),
                            onAction = { selectedFilter = AttendanceFilter.ALL },
                            icon = { Icon(MpeiIcons.Success, null, Modifier.size(AttendanceEmptyIconSize), MpeixTheme.palette.greenMarkColor) },
                            modifier = Modifier.padding(horizontal = AttendanceHorizontalPadding),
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
                            onToggle = { expandedOverrides = expandedOverrides + (item.discipline.name to !isExpanded) },
                            onOpenTeacherSchedule = onOpenTeacherSchedule,
                            onOpenDisciplineNotes = onOpenDisciplineNotes,
                            modifier = Modifier.padding(horizontal = AttendanceHorizontalPadding),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QrAttendanceCard(onOpenQrScanner: () -> Unit, modifier: Modifier = Modifier) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography
    AttendanceSurface(modifier = modifier) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(AttendanceCardPadding),
            verticalArrangement = Arrangement.spacedBy(AttendanceCardInnerSpacing),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(stringResource(Res.string.blks_att_qr_title), style = typography.labelBig, color = palette.content)
                Text(stringResource(Res.string.blks_att_qr_subtitle), style = typography.labelNormal, color = palette.contentVariant)
            }
            MpeiPrimaryButton(
                text = stringResource(Res.string.blks_att_qr_button),
                onClick = onOpenQrScanner,
                leadingIcon = { Icon(MpeiIcons.QrCode, null, Modifier.size(AttendanceQrIconSize)) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun AttendanceOverviewCard(
    attendance: AttendanceSummary,
    risk: AttendanceRisk,
    modifier: Modifier = Modifier,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography
    val barColor = attendanceRiskStyle(risk).foreground
    AttendanceSurface(modifier = modifier) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(AttendanceCardPadding),
            verticalArrangement = Arrangement.spacedBy(AttendanceCardInnerSpacing),
        ) {
            Text(stringResource(Res.string.blks_att_overview_title), style = typography.labelBig, color = palette.contentVariant)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                Text(
                    text = "${attendance.percent}%",
                    style = typography.numericBig.copy(fontFeatureSettings = AttendanceTabularNumerals),
                    color = palette.content,
                )
                Text(
                    text = stringResource(Res.string.blks_att_ratio, attendance.present + attendance.excused, attendance.total),
                    style = typography.numericSmall.copy(fontFeatureSettings = AttendanceTabularNumerals),
                    color = palette.contentVariant,
                )
            }
            AttendanceProgressBar(
                percent = attendance.percent,
                color = barColor,
                description = stringResource(Res.string.blks_att_progress_cd, "${attendance.percent}%"),
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(AttendanceCompactSpacing)) {
                AttendanceMetricPill(attendance.present, stringResource(Res.string.blks_att_status_present), palette.greenMarkColor, palette.greenBgMarkColor, Modifier.weight(1f))
                AttendanceMetricPill(attendance.excused, stringResource(Res.string.blks_att_status_excused), palette.yellowMarkColor, palette.yellowBgMarkColor, Modifier.weight(1f))
                AttendanceMetricPill(attendance.absent, stringResource(Res.string.blks_att_status_absent), palette.redMarkColor, palette.redBgMarkColor, Modifier.weight(1f))
            }
            Text(stringResource(Res.string.blks_att_rule_hint), style = typography.labelNormal, color = palette.contentVariant)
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
        shape = RoundedCornerShape(AttendancePillRadius),
        color = background,
        border = BorderStroke(AttendanceCardBorderWidth, foreground.copy(alpha = AttendanceBadgeBorderAlpha)),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(count.toString(), style = typography.numericNormal.copy(fontFeatureSettings = AttendanceTabularNumerals), color = foreground, maxLines = 1)
            Text(label, style = typography.labelNormal, color = foreground, textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
        contentPadding = PaddingValues(horizontal = AttendanceHorizontalPadding),
        horizontalArrangement = Arrangement.spacedBy(AttendanceCompactSpacing),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items(items = AttendanceFilter.entries, key = { it.name }) { filter ->
            val label = when (filter) {
                AttendanceFilter.ALL -> stringResource(Res.string.blks_att_filter_all)
                AttendanceFilter.ABSENT -> stringResource(Res.string.blks_att_filter_absent)
                AttendanceFilter.EXCUSED -> stringResource(Res.string.blks_att_filter_excused)
                AttendanceFilter.PRESENT -> stringResource(Res.string.blks_att_filter_present)
            }
            AttendanceFilterChip(label = label, selected = filter == selected, onClick = { onSelect(filter) })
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
        contentPadding = PaddingValues(horizontal = AttendanceHorizontalPadding),
        horizontalArrangement = Arrangement.spacedBy(AttendanceCompactSpacing),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        item(key = "attendance_sort_label") {
            Text(stringResource(Res.string.blks_att_sort_label), style = typography.labelNormal, color = palette.contentVariant, maxLines = 1)
        }
        items(items = AttendanceSort.entries, key = { it.name }) { option ->
            val label = when (option) {
                AttendanceSort.RISK -> stringResource(Res.string.blks_att_sort_risk)
                AttendanceSort.NAME -> stringResource(Res.string.blks_att_sort_name)
            }
            AttendanceFilterChip(label = label, selected = option == selected, onClick = { onSelect(option) })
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
        shape = RoundedCornerShape(AttendanceChipRadius),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = palette.outline,
            selectedBorderColor = if (palette.isOled) palette.primary.copy(alpha = AttendanceOledChipBorderAlpha) else palette.primaryContainer,
            borderWidth = AttendanceCardBorderWidth,
            selectedBorderWidth = AttendanceCardBorderWidth,
        ),
        colors = FilterChipDefaults.filterChipColors(
            containerColor = palette.surface,
            labelColor = palette.contentVariant,
            selectedContainerColor = palette.primaryContainer,
            selectedLabelColor = palette.onPrimaryContainer,
        ),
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

@Composable
private fun emptyFilterMessage(filter: AttendanceFilter): String = when (filter) {
    AttendanceFilter.ALL -> stringResource(Res.string.blks_att_empty_no_records_title)
    AttendanceFilter.ABSENT -> stringResource(Res.string.blks_att_empty_absent)
    AttendanceFilter.EXCUSED -> stringResource(Res.string.blks_att_empty_excused)
    AttendanceFilter.PRESENT -> stringResource(Res.string.blks_att_empty_present)
}
