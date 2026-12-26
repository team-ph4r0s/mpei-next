package kekmech.ru.shared.bars

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kekmech.ru.feature_bars_shared.AttendanceRisk
import kekmech.ru.feature_bars_shared.AttendanceRules
import kekmech.ru.feature_bars_shared.DisciplineAttendance
import kekmech.ru.lib_bars_parser.BarsAttendanceRecord
import kekmech.ru.lib_bars_parser.BarsAttendanceStatus
import kekmech.ru.res_strings_cmp.Res
import kekmech.ru.res_strings_cmp.blks_att_counter_absent
import kekmech.ru.res_strings_cmp.blks_att_counter_excused
import kekmech.ru.res_strings_cmp.blks_att_counter_present
import kekmech.ru.res_strings_cmp.blks_att_counter_total
import kekmech.ru.res_strings_cmp.blks_att_discipline_progress_cd
import kekmech.ru.res_strings_cmp.blks_att_hide_records
import kekmech.ru.res_strings_cmp.blks_att_pair_format
import kekmech.ru.res_strings_cmp.blks_att_risk_critical
import kekmech.ru.res_strings_cmp.blks_att_risk_ok
import kekmech.ru.res_strings_cmp.blks_att_risk_warning
import kekmech.ru.res_strings_cmp.blks_att_show_records
import kekmech.ru.res_strings_cmp.blks_att_skip_streak
import kekmech.ru.res_strings_cmp.blks_att_status_absent
import kekmech.ru.res_strings_cmp.blks_att_status_excused
import kekmech.ru.res_strings_cmp.blks_att_status_present
import kekmech.ru.res_strings_cmp.blks_att_status_unknown
import kekmech.ru.ui_icons.MpeiIcons
import kekmech.ru.ui_theme.theme.MpeixTheme
import org.jetbrains.compose.resources.stringResource

private val AttendanceCardsPadding = 16.dp
private val AttendanceCardsInnerSpacing = 10.dp
private val AttendanceCardsCompactSpacing = 8.dp
private val AttendanceCardsTinySpacing = 4.dp
private val AttendanceCardsCornerRadius = 12.dp
private val AttendanceCardsBorderWidth = 1.dp
private val AttendanceCardsBadgeRadius = 8.dp
private val AttendanceCardsProgressHeight = 8.dp
private val AttendanceCardsProgressRadius = 4.dp
private val AttendanceCardsBadgeIconSize = 14.dp
private val AttendanceCardsChevronSize = 18.dp
private val AttendanceCardsExpandRowMinHeight = 32.dp
private val AttendanceCardsRecordVerticalPadding = 8.dp

private const val AttendanceCardsStreakThreshold = 2
private const val AttendanceCardsDividerAlpha = 0.6f
private const val AttendanceCardsBadgeBorderAlpha = 0.3f
private const val AttendanceCardsTabularNumerals = "tnum"
private const val AttendanceCardsExpandedRotation = 180f
private const val AttendanceCardsMinDateDay = 1
private const val AttendanceCardsMaxDateDay = 31
private const val AttendanceCardsMinDateMonth = 1
private const val AttendanceCardsMaxDateMonth = 12
private val AttendanceCardsDateRegex = Regex("^(\\d{1,2})\\.(\\d{1,2})\\.(\\d{2}|\\d{4})$")

@Immutable
internal data class AttendanceRiskStyle(
    val label: String,
    val icon: ImageVector,
    val foreground: Color,
    val background: Color,
)

@Immutable
private data class AttendanceStatusStyle(
    val label: String,
    val foreground: Color,
    val background: Color,
)

@Composable
internal fun AttendanceSurface(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val palette = MpeixTheme.palette
    val shape = RoundedCornerShape(AttendanceCardsCornerRadius)
    val border = BorderStroke(AttendanceCardsBorderWidth, palette.outline)
    if (onClick != null) {
        Surface(onClick = onClick, modifier = modifier.fillMaxWidth(), shape = shape, color = palette.surface, border = border, content = content)
    } else {
        Surface(modifier = modifier.fillMaxWidth(), shape = shape, color = palette.surface, border = border, content = content)
    }
}

@Composable
internal fun DisciplineAttendanceCard(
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
    val style = attendanceRiskStyle(discipline.risk)
    val chevronRotation by animateFloatAsState(
        targetValue = if (isExpanded) AttendanceCardsExpandedRotation else 0f,
        label = "attendanceChevronRotation",
    )

    AttendanceSurface(modifier = modifier, onClick = onToggle) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(AttendanceCardsPadding),
            verticalArrangement = Arrangement.spacedBy(AttendanceCardsInnerSpacing),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(AttendanceCardsCompactSpacing),
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(discipline.name, style = typography.paragraphBigAccent, color = palette.content, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    discipline.assessmentType?.takeIf(String::isNotBlank)?.let { type ->
                        Text(type, style = typography.labelNormal, color = palette.contentVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                RiskBadge(style = style)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(AttendanceCardsCompactSpacing),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AttendanceProgressBar(
                    percent = discipline.percent,
                    color = style.foreground,
                    description = stringResource(Res.string.blks_att_discipline_progress_cd, discipline.name, "${discipline.percent}%"),
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "${discipline.percent}%",
                    style = typography.numericNormal.copy(fontFeatureSettings = AttendanceCardsTabularNumerals),
                    color = palette.content,
                    maxLines = 1,
                )
            }
            DisciplineCountersRow(discipline = discipline)
            if (discipline.currentSkipStreak >= AttendanceCardsStreakThreshold) {
                SkipStreakPill(streak = discipline.currentSkipStreak)
            }
            HorizontalDivider(thickness = AttendanceCardsBorderWidth, color = palette.outline.copy(alpha = AttendanceCardsDividerAlpha))
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = AttendanceCardsExpandRowMinHeight),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(if (isExpanded) Res.string.blks_att_hide_records else Res.string.blks_att_show_records, records.size),
                    style = typography.labelBig,
                    color = palette.primary,
                )
                Icon(MpeiIcons.ChevronDown, null, Modifier.size(AttendanceCardsChevronSize).rotate(chevronRotation), palette.primary)
            }
            AnimatedVisibility(visible = isExpanded, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                val teacherName = remember(discipline.records) {
                    discipline.records.map { it.teacher.trim() }.filter { it.isNotEmpty() }.distinct().singleOrNull()
                }
                Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(AttendanceCardsCompactSpacing)) {
                    DisciplineActionChipsRow(
                        teacherName = teacherName,
                        disciplineName = discipline.name.trim().takeIf { it.isNotEmpty() },
                        onOpenTeacherSchedule = onOpenTeacherSchedule,
                        onOpenDisciplineNotes = onOpenDisciplineNotes,
                    )
                    Column(modifier = Modifier.fillMaxWidth()) {
                        records.forEachIndexed { index, record ->
                            if (index > 0) {
                                HorizontalDivider(thickness = AttendanceCardsBorderWidth, color = palette.outline.copy(alpha = AttendanceCardsDividerAlpha))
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
private fun DisciplineCountersRow(discipline: DisciplineAttendance) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(AttendanceCardsInnerSpacing),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(stringResource(Res.string.blks_att_counter_total, discipline.total), style = typography.numericSmall, color = palette.contentVariant, maxLines = 1)
        Text(stringResource(Res.string.blks_att_counter_present, discipline.present), style = typography.numericSmall, color = palette.greenMarkColor, maxLines = 1)
        if (discipline.excused > 0) {
            Text(stringResource(Res.string.blks_att_counter_excused, discipline.excused), style = typography.numericSmall, color = palette.yellowMarkColor, maxLines = 1)
        }
        if (discipline.absent > 0) {
            Text(stringResource(Res.string.blks_att_counter_absent, discipline.absent), style = typography.numericSmall, color = palette.redMarkColor, maxLines = 1)
        }
    }
}

@Composable
private fun AttendanceRecordRow(record: BarsAttendanceRecord) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography
    val status = attendanceStatusStyle(record.status)
    val pairLabel = record.pair?.let { stringResource(Res.string.blks_att_pair_format, it) }
    val headline = buildList {
        add(formatRecordDate(record.date))
        if (pairLabel != null) add(pairLabel)
        if (!record.timeStart.isNullOrBlank() && !record.timeEnd.isNullOrBlank()) add("${record.timeStart}-${record.timeEnd}")
    }.joinToString(", ")
    val details = buildList {
        if (record.kind.isNotBlank()) add(record.kind)
        if (record.teacher.isNotBlank()) add(record.teacher)
    }.joinToString(", ")

    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = AttendanceCardsRecordVerticalPadding),
        horizontalArrangement = Arrangement.spacedBy(AttendanceCardsCompactSpacing),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(headline, style = typography.numericSmall, color = palette.content, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (details.isNotBlank()) {
                Text(details, style = typography.labelNormal, color = palette.contentVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
        label = stringResource(Res.string.blks_att_skip_streak, streak),
        foreground = if (isCritical) palette.redMarkColor else palette.yellowMarkColor,
        background = if (isCritical) palette.redBgMarkColor else palette.yellowBgMarkColor,
        icon = if (isCritical) MpeiIcons.Error else MpeiIcons.Warning,
        tabular = true,
    )
}

@Composable
private fun RiskBadge(style: AttendanceRiskStyle) {
    AttendanceBadgePill(label = style.label, foreground = style.foreground, background = style.background, icon = style.icon)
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
        if (tabular) base.copy(fontFeatureSettings = AttendanceCardsTabularNumerals) else base
    }
    Surface(
        shape = RoundedCornerShape(AttendanceCardsBadgeRadius),
        color = background,
        border = BorderStroke(AttendanceCardsBorderWidth, foreground.copy(alpha = AttendanceCardsBadgeBorderAlpha)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(AttendanceCardsTinySpacing),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) Icon(icon, null, Modifier.size(AttendanceCardsBadgeIconSize), foreground)
            Text(text = label, style = textStyle, color = foreground, maxLines = 1)
        }
    }
}

@Composable
internal fun AttendanceProgressBar(
    percent: Int,
    color: Color,
    description: String,
    modifier: Modifier = Modifier,
) {
    val palette = MpeixTheme.palette
    val animatedFraction by animateFloatAsState(
        targetValue = (percent.coerceIn(0, 100)) / 100f,
        label = "attendanceProgressFraction",
    )
    val trackColor = if (palette.isDark) palette.outline else palette.surfacePlus3
    LinearProgressIndicator(
        progress = { animatedFraction },
        modifier = modifier
            .fillMaxWidth()
            .height(AttendanceCardsProgressHeight)
            .clip(RoundedCornerShape(AttendanceCardsProgressRadius))
            .semantics { contentDescription = description },
        color = color,
        trackColor = trackColor,
        strokeCap = StrokeCap.Round,
        gapSize = 0.dp,
        drawStopIndicator = {},
    )
}

@Composable
internal fun attendanceRiskStyle(risk: AttendanceRisk): AttendanceRiskStyle {
    val palette = MpeixTheme.palette
    return when (risk) {
        AttendanceRisk.OK -> AttendanceRiskStyle(stringResource(Res.string.blks_att_risk_ok), MpeiIcons.Success, palette.greenMarkColor, palette.greenBgMarkColor)
        AttendanceRisk.WARNING -> AttendanceRiskStyle(stringResource(Res.string.blks_att_risk_warning), MpeiIcons.Warning, palette.yellowMarkColor, palette.yellowBgMarkColor)
        AttendanceRisk.CRITICAL -> AttendanceRiskStyle(stringResource(Res.string.blks_att_risk_critical), MpeiIcons.Error, palette.redMarkColor, palette.redBgMarkColor)
    }
}

@Composable
private fun attendanceStatusStyle(status: BarsAttendanceStatus): AttendanceStatusStyle {
    val palette = MpeixTheme.palette
    return when (status) {
        BarsAttendanceStatus.PRESENT -> AttendanceStatusStyle(stringResource(Res.string.blks_att_status_present), palette.greenMarkColor, palette.greenBgMarkColor)
        BarsAttendanceStatus.EXCUSED -> AttendanceStatusStyle(stringResource(Res.string.blks_att_status_excused), palette.yellowMarkColor, palette.yellowBgMarkColor)
        BarsAttendanceStatus.ABSENT -> AttendanceStatusStyle(stringResource(Res.string.blks_att_status_absent), palette.redMarkColor, palette.redBgMarkColor)
        BarsAttendanceStatus.UNKNOWN -> AttendanceStatusStyle(stringResource(Res.string.blks_att_status_unknown), palette.contentVariant, palette.surfacePlus2)
    }
}

private fun formatRecordDate(date: String): String {
    val trimmed = date.trim()
    val match = AttendanceCardsDateRegex.matchEntire(trimmed) ?: return trimmed
    val (dayRaw, monthRaw) = match.destructured
    val day = dayRaw.toIntOrNull() ?: return trimmed
    val month = monthRaw.toIntOrNull() ?: return trimmed
    if (day !in AttendanceCardsMinDateDay..AttendanceCardsMaxDateDay || month !in AttendanceCardsMinDateMonth..AttendanceCardsMaxDateMonth) {
        return trimmed
    }
    return "${day.toString().padStart(2, '0')}.${month.toString().padStart(2, '0')}"
}
