package kekmech.ru.shared.bars

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kekmech.ru.lib_bars_parser.BarsRating
import kekmech.ru.lib_bars_parser.BarsRatingItem
import kekmech.ru.res_strings_cmp.Res
import kekmech.ru.res_strings_cmp.blks_rating_title
import kekmech.ru.res_strings_cmp.blks_summary_avg_title
import kekmech.ru.res_strings_cmp.blks_summary_of_five
import kekmech.ru.res_strings_cmp.blks_summary_ring_cd
import kekmech.ru.res_strings_cmp.blks_summary_ring_empty_cd
import kekmech.ru.res_strings_cmp.blks_summary_stat_disciplines
import kekmech.ru.res_strings_cmp.blks_summary_stat_finalized
import kekmech.ru.res_strings_cmp.blks_summary_stat_graded
import kekmech.ru.res_strings_cmp.blks_summary_sub_current_final
import kekmech.ru.res_strings_cmp.blks_summary_sub_final
import kekmech.ru.res_strings_cmp.blks_summary_sub_none
import kekmech.ru.res_strings_cmp.blks_summary_sub_profile
import kekmech.ru.res_strings_cmp.blks_summary_week
import kekmech.ru.res_strings_cmp.blks_summary_weighted_cd
import kekmech.ru.res_strings_cmp.blks_summary_weighted_label
import kekmech.ru.ui_icons.MpeiIcons
import kekmech.ru.ui_theme.color.MpeixPalette
import kekmech.ru.ui_theme.theme.MpeixTheme
import org.jetbrains.compose.resources.stringResource

private const val ExcellentThreshold = 4.25f
private const val GoodThreshold = 3.25f
private const val RingStartAngle = -90f
private const val RingFullSweep = 360f
private const val MinVisibleProgress = 0.002f
private const val RingAnimationDurationMs = 420
private const val MetricSubtitleMaxLines = 2

private val CardPadding = 16.dp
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
private val WeightedRowVerticalPadding = 10.dp
private val WeightedRowSpacing = 12.dp

@Immutable
internal data class SummaryHeroMetrics(
    val averageScore: Float?,
    val averageSubtitleKind: SummaryAverageSubtitle,
    val totalDisciplines: Int,
    val gradedCount: Int,
    val finalizedCount: Int,
    val currentWeek: Int?,
)

@Composable
internal fun SummaryHeroCard(
    metrics: SummaryHeroMetrics,
    semesterLabel: String?,
    weightedGpa: Float? = null,
    modifier: Modifier = Modifier,
) {
    val palette = MpeixTheme.palette
    val dividerColor = summaryDividerColor(palette)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(SummaryCardCornerRadius),
        color = palette.surface,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        border = BorderStroke(SummaryCardBorderWidth, cardOutlineColor(palette)),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            SummaryHeroBody(
                metrics = metrics,
                semesterLabel = semesterLabel,
                dividerColor = dividerColor,
            )
            if (weightedGpa != null && weightedGpa.isFinite()) {
                HorizontalDivider(
                    thickness = StatDividerHeight,
                    color = dividerColor,
                )
                WeightedGpaStrip(
                    weightedGpa = weightedGpa,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun SummaryHeroBody(
    metrics: SummaryHeroMetrics,
    semesterLabel: String?,
    dividerColor: Color,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography

    Row(
        modifier = Modifier.fillMaxWidth().padding(CardPadding),
        horizontalArrangement = Arrangement.spacedBy(HeroContentSpacing),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GpaProgressRing(averageScore = metrics.averageScore, modifier = Modifier.size(RingSize))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(Res.string.blks_summary_avg_title),
                    style = typography.header4,
                    color = palette.content,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val averageSubtitle = when (metrics.averageSubtitleKind) {
                    SummaryAverageSubtitle.FINAL_MARKS -> stringResource(Res.string.blks_summary_sub_final)
                    SummaryAverageSubtitle.CURRENT_AND_FINAL -> stringResource(Res.string.blks_summary_sub_current_final)
                    SummaryAverageSubtitle.PROFILE_DATA -> stringResource(Res.string.blks_summary_sub_profile)
                    SummaryAverageSubtitle.NO_MARKS -> stringResource(Res.string.blks_summary_sub_none)
                }
                Text(
                    text = semesterLabel ?: averageSubtitle,
                    style = typography.labelNormal,
                    color = palette.contentVariant,
                    maxLines = MetricSubtitleMaxLines,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            HorizontalDivider(
                thickness = StatDividerHeight,
                color = dividerColor,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(StatRowSpacing),
            ) {
                HeroStatItem(
                    label = stringResource(Res.string.blks_summary_stat_disciplines),
                    value = metrics.totalDisciplines.toString(),
                    modifier = Modifier.weight(1f),
                )
                val hasFinalized = metrics.finalizedCount > 0
                HeroStatItem(
                    label = stringResource(
                        if (hasFinalized) Res.string.blks_summary_stat_finalized else Res.string.blks_summary_stat_graded,
                    ),
                    value = "${if (hasFinalized) metrics.finalizedCount else metrics.gradedCount}/${metrics.totalDisciplines}",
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
                        text = stringResource(Res.string.blks_summary_week, week),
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

@Composable
private fun WeightedGpaStrip(
    weightedGpa: Float,
    modifier: Modifier = Modifier,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography
    val formattedValue = formatAverageScore(weightedGpa)
    val valueColor = scoreAccentColor(score = weightedGpa, palette = palette)
    val accessibilityText = stringResource(Res.string.blks_summary_weighted_cd, formattedValue)

    Row(
        modifier = modifier
            .background(palette.surfacePlus1)
            .padding(horizontal = CardPadding, vertical = WeightedRowVerticalPadding)
            .semantics(mergeDescendants = true) {
                contentDescription = accessibilityText
            },
        horizontalArrangement = Arrangement.spacedBy(WeightedRowSpacing),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(Res.string.blks_summary_weighted_label),
            style = typography.labelNormal,
            color = palette.contentVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = formattedValue,
            style = typography.numericNormal.copy(
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = TabularNumerals,
                lineHeightStyle = CenteredTrimmedLineHeightStyle,
            ),
            color = valueColor,
            textAlign = TextAlign.End,
            maxLines = 1,
            softWrap = false,
        )
    }
}

private fun scoreAccentColor(score: Float?, palette: MpeixPalette): Color = when {
    score == null -> palette.outline
    score >= ExcellentThreshold -> palette.greenMarkColor
    score >= GoodThreshold -> palette.yellowMarkColor
    else -> palette.redMarkColor
}

@Composable
private fun HeroStatItem(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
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
    val targetProgress = averageScore?.let { (it / MaxScore).coerceIn(0f, 1f) } ?: 0f
    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(durationMillis = RingAnimationDurationMs, easing = FastOutSlowInEasing),
        label = "bars_gpa_ring_progress",
    )

    // Use palette.outline on dark/OLED so the track stays crisply legible on #121418 and #000000,
    // and palette.surfacePlus3 on light surfaces for a clean architectural ring track.
    val trackColor = if (palette.isDark) palette.outline else palette.surfacePlus3
    val progressColor = scoreAccentColor(score = averageScore, palette = palette)
    val scoreText = averageScore?.let(::formatAverageScore) ?: EmptyPlaceholderDash
    val accessibilityText = if (averageScore != null) {
        stringResource(Res.string.blks_summary_ring_cd, scoreText)
    } else {
        stringResource(Res.string.blks_summary_ring_empty_cd)
    }

    Box(
        modifier = modifier.semantics { contentDescription = accessibilityText },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = RingStrokeWidth.toPx()
            val arcDiameter = (size.minDimension - strokePx).coerceAtLeast(0f)
            val arcSize = Size(width = arcDiameter, height = arcDiameter)
            val topLeft = Offset((size.width - arcDiameter) / 2f, (size.height - arcDiameter) / 2f)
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
                text = stringResource(Res.string.blks_summary_of_five),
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
internal fun BarsRatingCard(
    rating: BarsRating,
    fallbackSemesterName: String?,
    modifier: Modifier = Modifier,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography
    val semesterTitle = remember(rating, fallbackSemesterName) {
        rating.semesters.firstOrNull { it.selected }?.name
            ?: rating.semesterId?.let { id -> rating.semesters.firstOrNull { it.id == id }?.name }
            ?: fallbackSemesterName
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(SummaryCardCornerRadius),
        color = palette.surface,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        border = BorderStroke(SummaryCardBorderWidth, cardOutlineColor(palette)),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(CompactCardPadding)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(HeaderRowSpacing),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(HeaderBadgeSize)
                        .background(palette.primaryContainer, RoundedCornerShape(HeaderBadgeRadius)),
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
                        text = stringResource(Res.string.blks_rating_title),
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
                        color = summaryDividerColor(palette),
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
        modifier = Modifier.fillMaxWidth().padding(vertical = RatingRowVerticalPadding),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = item.label,
            style = typography.paragraphNormal,
            color = palette.contentVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).alignByBaseline(),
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
