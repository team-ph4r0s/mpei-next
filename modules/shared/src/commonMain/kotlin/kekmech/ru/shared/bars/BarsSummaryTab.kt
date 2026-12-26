package kekmech.ru.shared.bars

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.dp
import kekmech.ru.feature_bars_shared.BarsUiState
import kekmech.ru.feature_bars_shared.calculateWeightedGpa
import kekmech.ru.lib_bars_parser.BarsDiscipline
import kekmech.ru.lib_bars_parser.BarsRating
import kekmech.ru.lib_bars_parser.BarsSummaryPage
import kekmech.ru.lib_bars_parser.BarsSummaryRow
import kekmech.ru.res_strings_cmp.Res
import kekmech.ru.res_strings_cmp.blks_summary_disciplines_header
import kekmech.ru.res_strings_cmp.blks_summary_empty_subtitle
import kekmech.ru.res_strings_cmp.blks_summary_empty_title
import kekmech.ru.res_strings_cmp.blks_summary_missing_subtitle
import kekmech.ru.res_strings_cmp.blks_summary_missing_title
import kekmech.ru.ui_icons.MpeiIcons
import kekmech.ru.ui_shimmer.MpeiEmptyState
import kekmech.ru.ui_shimmer.MpeiSkeletonCard
import kekmech.ru.ui_theme.color.MpeixPalette
import kekmech.ru.ui_theme.theme.MpeixTheme
import org.jetbrains.compose.resources.stringResource

internal const val TabularNumerals = "tnum"
internal const val MaxScore = 5f
internal const val SummaryDividerAlpha = 0.65f
internal const val EmptyPlaceholderDash = "—"

internal val SummaryCardCornerRadius = 12.dp
internal val SummaryCardBorderWidth = 1.dp
internal val CompactCardPadding = 14.dp

internal val CenteredTrimmedLineHeightStyle = LineHeightStyle(
    alignment = LineHeightStyle.Alignment.Center,
    trim = LineHeightStyle.Trim.Both,
)

private const val SkeletonHeroLines = 4
private const val SkeletonRowCount = 3
private const val SkeletonRowLines = 3

private val ScreenPadding = 16.dp
private val SectionSpacing = 12.dp
private val EmptyIconSize = 40.dp
private val SmallBadgeHorizontalPadding = 8.dp
private val SmallBadgeVerticalPadding = 3.dp
private val SmallBadgeCornerRadius = 6.dp
private const val LightCardOutlineBlend = 0.06f
private const val DarkCardOutlineBlend = 0.08f
private const val OledCardOutlineBlend = 0.18f
private const val DarkDividerAlpha = 0.82f
private const val OledDividerAlpha = 0.95f

internal fun cardOutlineColor(palette: MpeixPalette): Color {
    val blendFactor = when {
        palette.isOled -> OledCardOutlineBlend
        palette.isDark -> DarkCardOutlineBlend
        else -> LightCardOutlineBlend
    }
    return lerp(palette.outline, palette.contentVariant, blendFactor)
}

internal fun summaryDividerColor(palette: MpeixPalette): Color {
    val alpha = when {
        palette.isOled -> OledDividerAlpha
        palette.isDark -> DarkDividerAlpha
        else -> SummaryDividerAlpha
    }
    return palette.outline.copy(alpha = alpha)
}

/**
 * Summary tab of the BARS cabinet with a theme-safe GPA circular progress ring,
 * rating breakdown card (when available), and per-discipline semester summary rows.
 */
@Composable
public fun BarsSummaryTab(
    state: BarsUiState.Content,
    modifier: Modifier = Modifier,
) {
    val summary = state.summary
    val rating = state.rating?.takeIf { it.items.isNotEmpty() }

    when {
        state.loading && summary == null -> SummaryLoadingSkeleton(modifier = modifier)
        summary == null -> SummaryMissingState(
            rating = rating,
            semesterName = state.semesterName,
            modifier = modifier,
        )
        else -> SummaryContentList(
            state = state,
            summary = summary,
            rating = rating,
            modifier = modifier,
        )
    }
}

@Composable
private fun SummaryLoadingSkeleton(modifier: Modifier = Modifier) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(SectionSpacing),
    ) {
        item(key = "hero_skeleton") {
            MpeiSkeletonCard(lines = SkeletonHeroLines)
        }
        itemsIndexed(
            items = List(SkeletonRowCount) { it },
            key = { index, _ -> "row_skeleton_$index" },
        ) { _, _ ->
            MpeiSkeletonCard(lines = SkeletonRowLines)
        }
    }
}

@Composable
private fun SummaryMissingState(
    rating: BarsRating?,
    semesterName: String?,
    modifier: Modifier = Modifier,
) {
    val palette = MpeixTheme.palette

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(SectionSpacing),
    ) {
        if (rating != null) {
            item(key = "rating_only") {
                BarsRatingCard(
                    rating = rating,
                    fallbackSemesterName = semesterName,
                )
            }
        }
        item(key = "missing_summary") {
            MpeiEmptyState(
                title = stringResource(Res.string.blks_summary_missing_title),
                subtitle = stringResource(Res.string.blks_summary_missing_subtitle),
                icon = {
                    Icon(
                        imageVector = MpeiIcons.Bars,
                        contentDescription = null,
                        tint = palette.contentVariant,
                        modifier = Modifier.size(EmptyIconSize),
                    )
                },
            )
        }
    }
}

@Composable
private fun SummaryContentList(
    state: BarsUiState.Content,
    summary: BarsSummaryPage,
    rating: BarsRating?,
    modifier: Modifier = Modifier,
) {
    val palette = MpeixTheme.palette
    val metrics = remember(summary, state.meta) {
        computeSummaryMetrics(summary = summary, meta = state.meta)
    }
    val weightedGpa = remember(state.disciplines) {
        calculateWeightedGpa(state.disciplines)
    }
    val unitsByDiscipline = remember(state.disciplines) {
        buildDisciplineUnitsMap(state.disciplines)
    }
    val rowKeys = remember(summary.rows, state.disciplines) {
        buildStableSummaryKeys(rows = summary.rows, disciplines = state.disciplines)
    }
    val semesterLabel = summary.semesterName ?: state.semesterName

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(SectionSpacing),
    ) {
        item(key = "hero_summary") {
            SummaryHeroCard(
                metrics = metrics,
                semesterLabel = semesterLabel,
                weightedGpa = weightedGpa,
            )
        }

        if (rating != null) {
            item(key = "rating_card") {
                BarsRatingCard(
                    rating = rating,
                    fallbackSemesterName = semesterLabel,
                )
            }
        }

        if (summary.rows.isEmpty()) {
            item(key = "empty_rows") {
                MpeiEmptyState(
                    title = stringResource(Res.string.blks_summary_empty_title),
                    subtitle = stringResource(Res.string.blks_summary_empty_subtitle),
                    icon = {
                        Icon(
                            imageVector = MpeiIcons.Bars,
                            contentDescription = null,
                            tint = palette.contentVariant,
                            modifier = Modifier.size(EmptyIconSize),
                        )
                    },
                )
            }
        } else {
            item(key = "disciplines_header") {
                SummarySectionHeader(
                    title = stringResource(Res.string.blks_summary_disciplines_header),
                    count = summary.rows.size,
                )
            }
            itemsIndexed(
                items = summary.rows,
                key = { index, _ -> rowKeys[index] },
            ) { _, row ->
                val lookupKey = normalizeKey(row.discipline) to
                    normalizeKey(row.assessmentType.orEmpty())
                val units = unitsByDiscipline[lookupKey]
                SummaryDisciplineCard(
                    row = row,
                    units = units,
                    currentWeek = summary.currentWeek,
                )
            }
        }
    }
}

@Composable
private fun SummarySectionHeader(
    title: String,
    count: Int,
    modifier: Modifier = Modifier,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = title,
            style = typography.labelBig,
            color = palette.contentVariant,
            modifier = Modifier.weight(1f),
        )
        Surface(
            shape = RoundedCornerShape(SmallBadgeCornerRadius),
            color = palette.surfacePlus2,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
        ) {
            Text(
                text = count.toString(),
                style = typography.numericSmall.copy(
                    fontFeatureSettings = TabularNumerals,
                    lineHeightStyle = CenteredTrimmedLineHeightStyle,
                ),
                color = palette.contentVariant,
                modifier = Modifier.padding(
                    horizontal = SmallBadgeHorizontalPadding,
                    vertical = SmallBadgeVerticalPadding,
                ),
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

private fun buildStableSummaryKeys(
    rows: List<BarsSummaryRow>,
    disciplines: List<BarsDiscipline>,
): List<String> {
    val personByPair = disciplines
        .groupBy { normalizeKey(it.name) to normalizeKey(it.assessmentType) }
        .mapValues { (_, matches) ->
            matches.map { normalizeKey(it.person) }.distinct().singleOrNull().orEmpty()
        }
    val seenCounts = mutableMapOf<String, Int>()
    return rows.map { row ->
        val nameKey = normalizeKey(row.discipline)
        val typeKey = normalizeKey(row.assessmentType.orEmpty())
        val personKey = personByPair[nameKey to typeKey].orEmpty()
        val baseKey = "row|$nameKey|$typeKey|$personKey"
        val occurrence = seenCounts[baseKey] ?: 0
        seenCounts[baseKey] = occurrence + 1
        if (occurrence == 0) baseKey else "$baseKey#$occurrence"
    }
}
