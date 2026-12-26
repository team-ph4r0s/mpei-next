package kekmech.ru.shared.bars

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kekmech.ru.feature_bars_shared.ScoreLevel
import kekmech.ru.feature_bars_shared.classifyMark
import kekmech.ru.feature_bars_shared.formatMark
import kekmech.ru.lib_bars_parser.BarsDiscipline
import kekmech.ru.lib_bars_parser.BarsMark
import kekmech.ru.lib_bars_parser.BarsMetaItem
import kekmech.ru.lib_bars_parser.BarsSummaryPage
import kekmech.ru.lib_bars_parser.BarsSummaryRow
import kekmech.ru.lib_bars_parser.BarsSummaryWeek
import kekmech.ru.res_strings_cmp.Res
import kekmech.ru.res_strings_cmp.blks_summary_cell_current
import kekmech.ru.res_strings_cmp.blks_summary_cell_final
import kekmech.ru.res_strings_cmp.blks_summary_cell_intermediate
import kekmech.ru.res_strings_cmp.blks_summary_week_chip
import kekmech.ru.res_strings_cmp.blks_unit_cu
import kekmech.ru.ui_theme.color.MpeixPalette
import kekmech.ru.ui_theme.theme.MpeixTheme
import kotlin.math.roundToInt
import org.jetbrains.compose.resources.stringResource

private const val PillBorderAlpha = 0.28f
private const val DisciplineTitleMaxLines = 2
private const val MetaLineMaxLines = 2
private const val BackendAverageScoreKey = "Средний балл"
private val BarsUnitsRegex = Regex("""(\d+(?:[.,]\d+)?)\s*(?:з\.?\s*е\.?)(?!\p{L})""", RegexOption.IGNORE_CASE)

internal enum class SummaryAverageSubtitle {
    FINAL_MARKS,
    CURRENT_AND_FINAL,
    PROFILE_DATA,
    NO_MARKS,
}

private val PillCornerRadius = 8.dp
private val PillHorizontalPadding = 10.dp
private val PillVerticalPadding = 6.dp
private val PillMinWidth = 48.dp
private val MetricGridSpacing = 8.dp
private val MetricCellCornerRadius = 8.dp
private val MetricCellHorizontalPadding = 10.dp
private val MetricCellVerticalPadding = 7.dp
private val WeekChipCornerRadius = 6.dp
private val WeekChipHorizontalPadding = 8.dp
private val WeekChipVerticalPadding = 4.dp
private val WeekChipSpacing = 6.dp

@Immutable
internal data class ScoreVisuals(
    val foreground: Color,
    val background: Color,
)

@Composable
internal fun SummaryDisciplineCard(
    row: BarsSummaryRow,
    units: String?,
    currentWeek: Int?,
    modifier: Modifier = Modifier,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography
    val outlineColor = cardOutlineColor(palette)
    val primaryMark = row.finalMark ?: row.intermediate ?: row.currentScore
    val unitLabel = stringResource(Res.string.blks_unit_cu)
    val metaText = remember(row.assessmentType, units, unitLabel) {
        listOfNotNull(
            row.assessmentType?.trim()?.takeIf(String::isNotEmpty),
            formatBarsUnits(units, unitLabel),
        ).joinToString(" · ")
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(SummaryCardCornerRadius),
        color = palette.surface,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        border = BorderStroke(SummaryCardBorderWidth, outlineColor),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(CompactCardPadding),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = row.discipline,
                        style = typography.paragraphBigAccent,
                        color = palette.content,
                        maxLines = DisciplineTitleMaxLines,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (metaText.isNotEmpty()) {
                        Text(
                            text = metaText,
                            style = typography.labelNormal,
                            color = palette.contentVariant,
                            maxLines = MetaLineMaxLines,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                ScorePill(mark = primaryMark)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(MetricGridSpacing),
            ) {
                SummaryScoreCell(
                    label = stringResource(Res.string.blks_summary_cell_current),
                    mark = row.currentScore,
                    modifier = Modifier.weight(1f),
                )
                SummaryScoreCell(
                    label = stringResource(Res.string.blks_summary_cell_intermediate),
                    mark = row.intermediate,
                    modifier = Modifier.weight(1f),
                )
                SummaryScoreCell(
                    label = stringResource(Res.string.blks_summary_cell_final),
                    mark = row.finalMark,
                    modifier = Modifier.weight(1f),
                )
            }

            if (row.weeks.isNotEmpty()) {
                WeeklyMarksStrip(
                    weeks = row.weeks,
                    currentWeek = currentWeek,
                )
            }
        }
    }
}

@Composable
private fun ScorePill(
    mark: BarsMark?,
    modifier: Modifier = Modifier,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography
    val visuals = scoreVisuals(mark = mark, palette = palette)
    val displayText = remember(mark) { formatCompactScore(mark) }
    val border = if (palette.isOled) {
        BorderStroke(SummaryCardBorderWidth, visuals.foreground.copy(alpha = PillBorderAlpha))
    } else {
        null
    }

    Surface(
        modifier = modifier.defaultMinSize(minWidth = PillMinWidth),
        shape = RoundedCornerShape(PillCornerRadius),
        color = visuals.background,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        border = border,
    ) {
        Box(
            modifier = Modifier.padding(
                horizontal = PillHorizontalPadding,
                vertical = PillVerticalPadding,
            ),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = displayText,
                style = typography.numericNormal.copy(
                    fontWeight = FontWeight.Bold,
                    lineHeight = 18.sp,
                    fontFeatureSettings = TabularNumerals,
                    lineHeightStyle = CenteredTrimmedLineHeightStyle,
                ),
                color = visuals.foreground,
                textAlign = TextAlign.Center,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun SummaryScoreCell(
    label: String,
    mark: BarsMark?,
    modifier: Modifier = Modifier,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography
    val textColor = if (mark != null) palette.content else palette.contentDisabled

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(MetricCellCornerRadius),
        color = palette.surfacePlus1,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        border = BorderStroke(SummaryCardBorderWidth, palette.outline.copy(alpha = SummaryDividerAlpha)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = MetricCellHorizontalPadding,
                    vertical = MetricCellVerticalPadding,
                ),
            verticalArrangement = Arrangement.spacedBy(2.dp),
            horizontalAlignment = Alignment.Start,
        ) {
            Text(
                text = label,
                style = typography.labelMini,
                color = palette.contentVariant,
                maxLines = 1,
            )
            Text(
                text = formatMark(mark),
                style = typography.numericSmall.copy(
                    fontWeight = if (mark != null) FontWeight.Bold else FontWeight.Medium,
                    fontFeatureSettings = TabularNumerals,
                    lineHeightStyle = CenteredTrimmedLineHeightStyle,
                ),
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun WeeklyMarksStrip(
    weeks: List<BarsSummaryWeek>,
    currentWeek: Int?,
    modifier: Modifier = Modifier,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(WeekChipSpacing),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        weeks.forEach { week ->
            val isCurrent = week.week == currentWeek
            val marksText = week.marks.joinToString(" ") { formatCompactScore(it.mark) }
            val containerColor = if (isCurrent) palette.primaryContainer else palette.surfacePlus2
            val contentColor = if (isCurrent) palette.onPrimaryContainer else palette.contentVariant
            val borderColor = if (isCurrent) {
                palette.primary.copy(alpha = PillBorderAlpha)
            } else {
                palette.outline.copy(alpha = SummaryDividerAlpha)
            }

            Surface(
                shape = RoundedCornerShape(WeekChipCornerRadius),
                color = containerColor,
                tonalElevation = 0.dp,
                shadowElevation = 0.dp,
                border = BorderStroke(SummaryCardBorderWidth, borderColor),
            ) {
                Text(
                    text = stringResource(Res.string.blks_summary_week_chip, week.week, marksText),
                    style = typography.labelNormal.copy(
                        fontFeatureSettings = TabularNumerals,
                        lineHeightStyle = CenteredTrimmedLineHeightStyle,
                    ),
                    color = contentColor,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(
                        horizontal = WeekChipHorizontalPadding,
                        vertical = WeekChipVerticalPadding,
                    ),
                )
            }
        }
    }
}

internal fun scoreVisuals(mark: BarsMark?, palette: MpeixPalette): ScoreVisuals =
    when (classifyMark(mark)) {
        ScoreLevel.GOOD -> ScoreVisuals(
            foreground = palette.greenMarkColor,
            background = palette.greenBgMarkColor,
        )
        ScoreLevel.WARN -> ScoreVisuals(
            foreground = palette.yellowMarkColor,
            background = palette.yellowBgMarkColor,
        )
        ScoreLevel.DANGER -> ScoreVisuals(
            foreground = palette.redMarkColor,
            background = palette.redBgMarkColor,
        )
        ScoreLevel.NEUTRAL -> ScoreVisuals(
            foreground = palette.contentVariant,
            background = palette.surfacePlus2,
        )
    }

internal fun computeSummaryMetrics(
    summary: BarsSummaryPage,
    meta: List<BarsMetaItem>,
): SummaryHeroMetrics {
    val rowScores = summary.rows.mapNotNull { row ->
        val score = row.finalMark?.value ?: row.intermediate?.value ?: row.currentScore?.value
        score?.takeIf { it.isFinite() && it >= 0f && it <= MaxScore }
    }
    val finalizedCount = summary.rows.count { it.finalMark != null }
    val gradedCount = summary.rows.count {
        it.finalMark != null || it.intermediate != null || it.currentScore != null
    }
    val metaAverage = if (rowScores.isEmpty()) {
        // Backend meta key matcher for BARS Russian HTML label.
        meta.firstOrNull { it.description.contains(BackendAverageScoreKey, ignoreCase = true) }
            ?.value
            ?.trim()
            ?.replace(',', '.')
            ?.toFloatOrNull()
            ?.takeIf { it.isFinite() && it >= 0f && it <= MaxScore }
    } else {
        null
    }

    val averageScore = if (rowScores.isNotEmpty()) rowScores.sum() / rowScores.size else metaAverage
    val subtitleKind = when {
        rowScores.isNotEmpty() && finalizedCount == rowScores.size -> SummaryAverageSubtitle.FINAL_MARKS
        rowScores.isNotEmpty() -> SummaryAverageSubtitle.CURRENT_AND_FINAL
        metaAverage != null -> SummaryAverageSubtitle.PROFILE_DATA
        else -> SummaryAverageSubtitle.NO_MARKS
    }

    return SummaryHeroMetrics(
        averageScore = averageScore,
        averageSubtitleKind = subtitleKind,
        totalDisciplines = summary.rows.size,
        gradedCount = gradedCount,
        finalizedCount = finalizedCount,
        currentWeek = summary.currentWeek,
    )
}

internal fun formatBarsUnits(raw: String?, unitLabel: String): String? {
    val trimmed = raw?.trim()?.takeIf(String::isNotEmpty) ?: return null
    return BarsUnitsRegex.replace(trimmed) { match ->
        "${match.groupValues[1]} $unitLabel"
    }
}

internal fun buildDisciplineUnitsMap(
    disciplines: List<BarsDiscipline>,
): Map<Pair<String, String>, String> =
    disciplines
        .filter { it.units.isNotBlank() }
        .associate {
            (normalizeKey(it.name) to normalizeKey(it.assessmentType)) to it.units.trim()
        }

internal fun normalizeKey(value: String): String =
    value.trim().lowercase()

internal fun formatAverageScore(value: Float): String {
    val scaled = (value * 100f).roundToInt()
    val whole = scaled / 100
    val fraction = (scaled % 100).let { if (it < 0) -it else it }
    return "$whole,${fraction.toString().padStart(2, '0')}"
}

internal fun formatCompactScore(mark: BarsMark?): String {
    if (mark == null) return EmptyPlaceholderDash
    val value = mark.value ?: return mark.raw.ifBlank { EmptyPlaceholderDash }
    val scaled = (value * 100f).roundToInt()
    if (scaled % 100 == 0) {
        return (scaled / 100).toString()
    }
    val whole = scaled / 100
    val fraction = (scaled % 100).let { if (it < 0) -it else it }
    val trimmedFraction = fraction.toString().padStart(2, '0').trimEnd('0')
    return "$whole,$trimmedFraction"
}
