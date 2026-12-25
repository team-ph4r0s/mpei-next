package kekmech.ru.shared.bars

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kekmech.ru.feature_bars_shared.BarsUiState
import kekmech.ru.feature_bars_shared.formatMark
import kekmech.ru.lib_bars_parser.BarsDiscipline
import kekmech.ru.lib_bars_parser.BarsMark
import kekmech.ru.lib_bars_parser.BarsMetaItem
import kekmech.ru.lib_bars_parser.BarsRating
import kekmech.ru.lib_bars_parser.BarsRatingItem
import kekmech.ru.lib_bars_parser.BarsSummaryPage
import kekmech.ru.lib_bars_parser.BarsSummaryRow
import kekmech.ru.lib_bars_parser.BarsSummaryWeek
import kekmech.ru.ui_icons.MpeiIcons
import kekmech.ru.ui_shimmer.MpeiEmptyState
import kekmech.ru.ui_shimmer.MpeiSkeletonCard
import kekmech.ru.ui_theme.color.MpeixPalette
import kekmech.ru.ui_theme.theme.MpeixTheme
import kotlin.math.roundToInt

private const val TabularNumerals = "tnum"
private const val MaxScore = 5f
private const val ExcellentThreshold = 4.25f
private const val GoodThreshold = 3.25f
private const val RingStartAngle = -90f
private const val RingFullSweep = 360f
private const val MinVisibleProgress = 0.002f
private const val RingAnimationDurationMs = 420
private const val PillBorderAlpha = 0.28f
private const val DividerAlpha = 0.65f
private const val MetricSubtitleMaxLines = 2
private const val DisciplineTitleMaxLines = 2
private const val MetaLineMaxLines = 1
private const val SkeletonHeroLines = 4
private const val SkeletonRowCount = 3
private const val SkeletonRowLines = 3
private const val EmptyPlaceholderDash = "—"

private val ScreenPadding = 16.dp
private val SectionSpacing = 12.dp
private val CardCornerRadius = 12.dp
private val CardBorderWidth = 1.dp
private val CardPadding = 16.dp
private val CompactCardPadding = 14.dp
private val HeroContentSpacing = 16.dp
private val RingSize = 104.dp
private val RingStrokeWidth = 9.dp
private val RingInnerGap = 2.dp
private val HeaderBadgeSize = 32.dp
private val HeaderBadgeRadius = 8.dp
private val HeaderBadgeIconSize = 18.dp
private val HeaderRowSpacing = 10.dp
private val RatingRowVerticalPadding = 8.dp
private val StatRowSpacing = 12.dp
private val StatDividerHeight = 1.dp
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
private val EmptyIconSize = 40.dp
private val SmallBadgeHorizontalPadding = 8.dp
private val SmallBadgeVerticalPadding = 3.dp
private val SmallBadgeCornerRadius = 6.dp

private val CenteredTrimmedLineHeightStyle = LineHeightStyle(
    alignment = LineHeightStyle.Alignment.Center,
    trim = LineHeightStyle.Trim.Both,
)

@Immutable
private data class SummaryHeroMetrics(
    val averageScore: Float?,
    val averageSubtitle: String,
    val totalDisciplines: Int,
    val gradedCount: Int,
    val finalizedCount: Int,
    val currentWeek: Int?,
)

@Immutable
private data class ScoreVisuals(
    val foreground: Color,
    val background: Color,
)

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
                title = "Сводка не загружена",
                subtitle = "Обновите экран, чтобы получить сводные оценки за выбранный семестр.",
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
    val unitsByDiscipline = remember(state.disciplines) {
        buildDisciplineUnitsMap(state.disciplines)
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
                    title = "В этом семестре пока нет оценок",
                    subtitle = "Оценки появятся здесь после первых контрольных мероприятий.",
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
                    title = "Дисциплины",
                    count = summary.rows.size,
                )
            }
            itemsIndexed(
                items = summary.rows,
                key = { index, row -> "${index}_${row.discipline}_${row.assessmentType.orEmpty()}" },
            ) { _, row ->
                val units = unitsByDiscipline[normalizeKey(row.discipline)]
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
private fun SummaryHeroCard(
    metrics: SummaryHeroMetrics,
    semesterLabel: String?,
    modifier: Modifier = Modifier,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography
    val outlineColor = cardOutlineColor(palette)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(CardCornerRadius),
        color = palette.surface,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        border = BorderStroke(CardBorderWidth, outlineColor),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(CardPadding),
            horizontalArrangement = Arrangement.spacedBy(HeroContentSpacing),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GpaProgressRing(
                averageScore = metrics.averageScore,
                modifier = Modifier.size(RingSize),
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Средний балл",
                        style = typography.header4,
                        color = palette.content,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = semesterLabel ?: metrics.averageSubtitle,
                        style = typography.labelNormal,
                        color = palette.contentVariant,
                        maxLines = MetricSubtitleMaxLines,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                HorizontalDivider(
                    thickness = StatDividerHeight,
                    color = palette.outline.copy(alpha = DividerAlpha),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(StatRowSpacing),
                ) {
                    HeroStatItem(
                        label = "Дисциплин",
                        value = metrics.totalDisciplines.toString(),
                        modifier = Modifier.weight(1f),
                    )
                    HeroStatItem(
                        label = if (metrics.finalizedCount > 0) "Итогов" else "С оценкой",
                        value = if (metrics.finalizedCount > 0) {
                            "${metrics.finalizedCount}/${metrics.totalDisciplines}"
                        } else {
                            "${metrics.gradedCount}/${metrics.totalDisciplines}"
                        },
                        modifier = Modifier.weight(1f),
                    )
                }

                metrics.currentWeek?.let { week ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = MpeiIcons.Calendar,
                            contentDescription = null,
                            tint = palette.primary,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = "Неделя $week",
                            style = typography.numericSmall.copy(
                                fontFeatureSettings = TabularNumerals,
                                lineHeightStyle = CenteredTrimmedLineHeightStyle,
                            ),
                            color = palette.contentVariant,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroStatItem(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = value,
            style = typography.numericNormal.copy(
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = TabularNumerals,
                lineHeightStyle = CenteredTrimmedLineHeightStyle,
            ),
            color = palette.content,
            maxLines = 1,
            softWrap = false,
        )
        Text(
            text = label,
            style = typography.labelMini,
            color = palette.contentVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun GpaProgressRing(
    averageScore: Float?,
    modifier: Modifier = Modifier,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography

    val targetProgress = if (averageScore != null) {
        (averageScore / MaxScore).coerceIn(0f, 1f)
    } else {
        0f
    }
    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(durationMillis = RingAnimationDurationMs, easing = FastOutSlowInEasing),
        label = "bars_gpa_ring_progress",
    )

    // Use palette.outline on dark/OLED so the track stays crisply legible on #121418 and #000000,
    // and palette.surfacePlus3 on light surfaces for a clean architectural ring track.
    val trackColor = if (palette.isDark) palette.outline else palette.surfacePlus3
    val progressColor = when {
        averageScore == null -> palette.outline
        averageScore >= ExcellentThreshold -> palette.greenMarkColor
        averageScore >= GoodThreshold -> palette.yellowMarkColor
        else -> palette.redMarkColor
    }
    val scoreText = averageScore?.let(::formatAverageScore) ?: EmptyPlaceholderDash
    val accessibilityText = if (averageScore != null) {
        "Средний балл $scoreText из 5"
    } else {
        "Средний балл отсутствует"
    }

    Box(
        modifier = modifier.semantics { contentDescription = accessibilityText },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = RingStrokeWidth.toPx()
            val arcDiameter = (size.minDimension - strokePx).coerceAtLeast(0f)
            val arcSize = Size(width = arcDiameter, height = arcDiameter)
            val topLeft = Offset(
                x = (size.width - arcDiameter) / 2f,
                y = (size.height - arcDiameter) / 2f,
            )

            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = RingFullSweep,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round),
            )

            if (animatedProgress > MinVisibleProgress) {
                drawArc(
                    color = progressColor,
                    startAngle = RingStartAngle,
                    sweepAngle = (animatedProgress * RingFullSweep).coerceIn(0f, RingFullSweep),
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round),
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(RingInnerGap),
        ) {
            Text(
                text = scoreText,
                style = typography.numericBig.copy(
                    fontSize = 24.sp,
                    lineHeight = 24.sp,
                    fontFeatureSettings = TabularNumerals,
                    lineHeightStyle = CenteredTrimmedLineHeightStyle,
                ),
                color = palette.content,
                textAlign = TextAlign.Center,
                maxLines = 1,
                softWrap = false,
            )
            Text(
                text = "из 5,0",
                style = typography.labelMini.copy(
                    lineHeight = 12.sp,
                    fontFeatureSettings = TabularNumerals,
                    lineHeightStyle = CenteredTrimmedLineHeightStyle,
                ),
                color = palette.contentVariant,
                textAlign = TextAlign.Center,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
private fun BarsRatingCard(
    rating: BarsRating,
    fallbackSemesterName: String?,
    modifier: Modifier = Modifier,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography
    val outlineColor = cardOutlineColor(palette)
    val semesterTitle = remember(rating, fallbackSemesterName) {
        rating.semesters.firstOrNull { it.selected }?.name
            ?: rating.semesterId?.let { id -> rating.semesters.firstOrNull { it.id == id }?.name }
            ?: fallbackSemesterName
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(CardCornerRadius),
        color = palette.surface,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        border = BorderStroke(CardBorderWidth, outlineColor),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(CompactCardPadding),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(HeaderRowSpacing),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(HeaderBadgeSize)
                        .background(
                            color = palette.primaryContainer,
                            shape = RoundedCornerShape(HeaderBadgeRadius),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = MpeiIcons.Bars,
                        contentDescription = null,
                        tint = palette.onPrimaryContainer,
                        modifier = Modifier.size(HeaderBadgeIconSize),
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Рейтинг",
                        style = typography.paragraphBigAccent,
                        color = palette.content,
                        maxLines = 1,
                    )
                    if (!semesterTitle.isNullOrBlank()) {
                        Text(
                            text = semesterTitle,
                            style = typography.labelNormal,
                            color = palette.contentVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            rating.items.forEachIndexed { index, item ->
                if (index > 0) {
                    HorizontalDivider(
                        thickness = StatDividerHeight,
                        color = palette.outline.copy(alpha = DividerAlpha),
                    )
                }
                RatingMetricRow(item = item)
            }
        }
    }
}

@Composable
private fun RatingMetricRow(item: BarsRatingItem) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = RatingRowVerticalPadding),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = item.label,
            style = typography.paragraphNormal,
            color = palette.contentVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .alignByBaseline(),
        )
        Text(
            text = item.raw.ifBlank { EmptyPlaceholderDash },
            style = typography.numericNormal.copy(
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = TabularNumerals,
                lineHeightStyle = CenteredTrimmedLineHeightStyle,
            ),
            color = palette.content,
            textAlign = TextAlign.End,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.alignByBaseline(),
        )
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

@Composable
private fun SummaryDisciplineCard(
    row: BarsSummaryRow,
    units: String?,
    currentWeek: Int?,
    modifier: Modifier = Modifier,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography
    val outlineColor = cardOutlineColor(palette)
    val primaryMark = row.finalMark ?: row.intermediate ?: row.currentScore
    val metaText = remember(row.assessmentType, units) {
        listOfNotNull(
            row.assessmentType?.trim()?.takeIf(String::isNotEmpty),
            units?.trim()?.takeIf(String::isNotEmpty),
        ).joinToString(" · ")
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(CardCornerRadius),
        color = palette.surface,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        border = BorderStroke(CardBorderWidth, outlineColor),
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
                    label = "ТБ",
                    mark = row.currentScore,
                    modifier = Modifier.weight(1f),
                )
                SummaryScoreCell(
                    label = "ПА",
                    mark = row.intermediate,
                    modifier = Modifier.weight(1f),
                )
                SummaryScoreCell(
                    label = "Итог",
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
        BorderStroke(CardBorderWidth, visuals.foreground.copy(alpha = PillBorderAlpha))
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
        border = BorderStroke(CardBorderWidth, palette.outline.copy(alpha = DividerAlpha)),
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
                palette.outline.copy(alpha = DividerAlpha)
            }

            Surface(
                shape = RoundedCornerShape(WeekChipCornerRadius),
                color = containerColor,
                tonalElevation = 0.dp,
                shadowElevation = 0.dp,
                border = BorderStroke(CardBorderWidth, borderColor),
            ) {
                Text(
                    text = "Н${week.week}: $marksText",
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

private fun cardOutlineColor(palette: MpeixPalette): Color = palette.outline

private fun scoreVisuals(mark: BarsMark?, palette: MpeixPalette): ScoreVisuals {
    if (mark == null) {
        return ScoreVisuals(
            foreground = palette.contentVariant,
            background = palette.surfacePlus2,
        )
    }

    val value = mark.value
    if (value != null && value.isFinite()) {
        return when {
            value >= ExcellentThreshold -> ScoreVisuals(
                foreground = palette.greenMarkColor,
                background = palette.greenBgMarkColor,
            )
            value >= GoodThreshold -> ScoreVisuals(
                foreground = palette.yellowMarkColor,
                background = palette.yellowBgMarkColor,
            )
            else -> ScoreVisuals(
                foreground = palette.redMarkColor,
                background = palette.redBgMarkColor,
            )
        }
    }

    val normalized = "${mark.verdict.orEmpty()} ${mark.raw}".lowercase()
    return when {
        normalized.contains("не зач") ||
            normalized.contains("н/я") ||
            normalized.contains("неуд") ||
            normalized.contains("недопуск") -> ScoreVisuals(
            foreground = palette.redMarkColor,
            background = palette.redBgMarkColor,
        )
        normalized.contains("зач") -> ScoreVisuals(
            foreground = palette.greenMarkColor,
            background = palette.greenBgMarkColor,
        )
        else -> ScoreVisuals(
            foreground = palette.contentVariant,
            background = palette.surfacePlus2,
        )
    }
}

private fun computeSummaryMetrics(
    summary: BarsSummaryPage,
    meta: List<BarsMetaItem>,
): SummaryHeroMetrics {
    val rowScores = summary.rows.mapNotNull { row ->
        val score = row.finalMark?.value ?: row.intermediate?.value ?: row.currentScore?.value
        score?.takeIf { it.isFinite() && it > 0f && it <= MaxScore }
    }
    val finalizedCount = summary.rows.count { it.finalMark != null }
    val gradedCount = summary.rows.count {
        it.finalMark != null || it.intermediate != null || it.currentScore != null
    }
    val metaAverage = if (rowScores.isEmpty()) {
        meta.firstOrNull { it.description.contains("Средний балл", ignoreCase = true) }
            ?.value
            ?.trim()
            ?.replace(',', '.')
            ?.toFloatOrNull()
            ?.takeIf { it.isFinite() && it > 0f && it <= MaxScore }
    } else {
        null
    }

    val averageScore = when {
        rowScores.isNotEmpty() -> rowScores.sum() / rowScores.size
        else -> metaAverage
    }
    val subtitle = when {
        rowScores.isNotEmpty() && finalizedCount == rowScores.size -> "По итоговым оценкам"
        rowScores.isNotEmpty() -> "По текущим и итоговым оценкам"
        metaAverage != null -> "По данным профиля"
        else -> "Оценки ещё не выставлены"
    }

    return SummaryHeroMetrics(
        averageScore = averageScore,
        averageSubtitle = subtitle,
        totalDisciplines = summary.rows.size,
        gradedCount = gradedCount,
        finalizedCount = finalizedCount,
        currentWeek = summary.currentWeek,
    )
}

private fun buildDisciplineUnitsMap(disciplines: List<BarsDiscipline>): Map<String, String> =
    disciplines
        .filter { it.units.isNotBlank() }
        .associate { normalizeKey(it.name) to it.units.trim() }

private fun normalizeKey(value: String): String =
    value.trim().lowercase()

private fun formatAverageScore(value: Float): String {
    val scaled = (value * 100f).roundToInt()
    val whole = scaled / 100
    val fraction = (scaled % 100).let { if (it < 0) -it else it }
    return "$whole,${fraction.toString().padStart(2, '0')}"
}

private fun formatCompactScore(mark: BarsMark?): String {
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
