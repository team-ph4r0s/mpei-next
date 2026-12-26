package kekmech.ru.shared.bars

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kekmech.ru.feature_bars_shared.BarsUiState
import kekmech.ru.feature_bars_shared.ScoreLevel
import kekmech.ru.feature_bars_shared.classifyMark
import kekmech.ru.feature_bars_shared.controlActivities
import kekmech.ru.feature_bars_shared.currentScore
import kekmech.ru.feature_bars_shared.finalMark
import kekmech.ru.feature_bars_shared.formatMark
import kekmech.ru.feature_bars_shared.summaryActivities
import kekmech.ru.lib_bars_parser.BarsActivity
import kekmech.ru.lib_bars_parser.BarsActivityType
import kekmech.ru.lib_bars_parser.BarsAttempt
import kekmech.ru.lib_bars_parser.BarsDiscipline
import kekmech.ru.lib_bars_parser.BarsMark
import kekmech.ru.lib_bars_parser.BarsRating
import kekmech.ru.ui_icons.MpeiIcons
import kekmech.ru.ui_shimmer.MpeiEmptyState
import kekmech.ru.ui_theme.color.MpeixPalette
import kekmech.ru.ui_theme.theme.MpeixTheme

private val ScreenPadding = 16.dp
private val ListItemSpacing = 12.dp
private val CardCornerRadius = 12.dp
private val CardBorderWidth = 1.dp
private val CardHorizontalPadding = 14.dp
private val CardVerticalPadding = 12.dp
private val HeaderMinHeight = 48.dp
private val HeaderSpacing = 10.dp
private val SectionSpacing = 10.dp
private val ActivitySpacing = 10.dp
private val ActivityInnerSpacing = 6.dp
private val PillCornerRadius = 8.dp
private val PillHorizontalPadding = 8.dp
private val PillVerticalPadding = 4.dp
private val PillMaxWidth = 132.dp
private val SummaryTileSpacing = 8.dp
private val SummaryTilePadding = 10.dp
private val ChevronSize = 20.dp
private val HeaderIconSize = 16.dp
private val EmptyIconSize = 36.dp
private val ProgressBarHeight = 4.dp
private val ProgressBarCornerRadius = 2.dp
private val DividerThickness = 1.dp

private const val TABULAR_NUMERALS = "tnum"
private const val EXPAND_DURATION_MS = 180
private const val CHEVRON_ROTATION_COLLAPSED = 0f
private const val CHEVRON_ROTATION_EXPANDED = 90f
private const val MAX_MARK_VALUE = 5f
private const val DISCIPLINE_KEY_SEPARATOR = '\u001F'

private const val RatingTitle = "Рейтинг"
private const val EmptyTitle = "Нет дисциплин"
private const val EmptySubtitle = "В выбранном семестре оценки пока не появились"
private const val CurrentScoreLabel = "Текущий балл"
private const val FinalMarkLabel = "Итог"
private const val NoActivitiesLabel = "Контрольные мероприятия пока не указаны"
private const val ExpandActionLabel = "Показать подробности"
private const val CollapseActionLabel = "Скрыть подробности"
private const val ExpandedStateDescription = "Раскрыто"
private const val CollapsedStateDescription = "Свернуто"

@Immutable
private data class MarkColors(
    val foreground: Color,
    val background: Color,
    val isNeutral: Boolean,
)

/**
 * Displays BARS semester marks with an optional compact rating card and expandable
 * discipline cards featuring WCAG AA mark pills and weighted activity progress bars.
 */
@Composable
public fun BarsMarksTab(
    state: BarsUiState.Content,
    modifier: Modifier = Modifier,
) {
    var expandedKeys by remember(state.semesterId) { mutableStateOf(emptySet<String>()) }
    val rating = state.rating?.takeIf { it.items.isNotEmpty() }
    val disciplineKeys = remember(state.disciplines) { buildDisciplineKeys(state.disciplines) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(ListItemSpacing),
    ) {
        if (rating != null) {
            item(key = "rating_header") {
                RatingHeaderCard(rating = rating)
            }
        }

        if (state.disciplines.isEmpty() && !state.loading) {
            item(key = "empty_disciplines") {
                MpeiEmptyState(
                    title = EmptyTitle,
                    subtitle = EmptySubtitle,
                    icon = {
                        Icon(
                            imageVector = MpeiIcons.Bars,
                            contentDescription = null,
                            tint = MpeixTheme.palette.contentVariant,
                            modifier = Modifier.size(EmptyIconSize),
                        )
                    },
                )
            }
        } else {
            itemsIndexed(
                items = state.disciplines,
                key = { index, _ -> disciplineKeys[index] },
            ) { index, discipline ->
                val itemKey = disciplineKeys[index]
                val isExpanded = itemKey in expandedKeys
                DisciplineCard(
                    discipline = discipline,
                    expanded = isExpanded,
                    onToggle = {
                        expandedKeys = if (isExpanded) {
                            expandedKeys - itemKey
                        } else {
                            expandedKeys + itemKey
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun RatingHeaderCard(
    rating: BarsRating,
    modifier: Modifier = Modifier,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography
    val valueStyle = typography.numericSmall.copy(fontFeatureSettings = TABULAR_NUMERALS)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(CardCornerRadius),
        color = palette.surface,
        border = BorderStroke(CardBorderWidth, palette.outline),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier.padding(
                horizontal = CardHorizontalPadding,
                vertical = CardVerticalPadding,
            ),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = MpeiIcons.Bars,
                    contentDescription = null,
                    tint = palette.contentVariant,
                    modifier = Modifier.size(HeaderIconSize),
                )
                Text(
                    text = RatingTitle,
                    style = typography.paragraphNormalAccent,
                    color = palette.content,
                )
            }

            rating.items.forEachIndexed { index, item ->
                if (index > 0) {
                    HorizontalDivider(
                        thickness = DividerThickness,
                        color = palette.outline,
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics(mergeDescendants = true) {},
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = item.label,
                        style = typography.paragraphNormal,
                        color = palette.contentVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = item.raw,
                        style = valueStyle,
                        color = palette.content,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }
}

@Composable
private fun DisciplineCard(
    discipline: BarsDiscipline,
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = MpeixTheme.palette
    val cardShape = RoundedCornerShape(CardCornerRadius)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = cardShape,
        color = palette.surface,
        border = BorderStroke(CardBorderWidth, palette.outline),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize(animationSpec = tween(durationMillis = EXPAND_DURATION_MS)),
        ) {
            DisciplineHeader(
                discipline = discipline,
                expanded = expanded,
                onToggle = onToggle,
            )
            if (expanded) {
                HorizontalDivider(
                    thickness = DividerThickness,
                    color = palette.outline,
                )
                DisciplineExpandedBody(discipline = discipline)
            }
        }
    }
}

@Composable
private fun DisciplineHeader(
    discipline: BarsDiscipline,
    expanded: Boolean,
    onToggle: () -> Unit,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography
    val primaryMark = discipline.finalMark ?: discipline.currentScore
    val markColors = resolveMarkColors(primaryMark, palette)
    val subtitle = remember(discipline.person, discipline.assessmentType, discipline.units) {
        listOf(discipline.person, discipline.assessmentType, discipline.units)
            .filter { it.isNotBlank() }
            .joinToString(" · ")
    }
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) CHEVRON_ROTATION_EXPANDED else CHEVRON_ROTATION_COLLAPSED,
        animationSpec = tween(durationMillis = EXPAND_DURATION_MS),
        label = "disciplineChevronRotation",
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = HeaderMinHeight)
            .clickable(
                role = Role.Button,
                onClickLabel = if (expanded) CollapseActionLabel else ExpandActionLabel,
                onClick = onToggle,
            )
            .semantics {
                stateDescription = if (expanded) {
                    ExpandedStateDescription
                } else {
                    CollapsedStateDescription
                }
            }
            .padding(horizontal = CardHorizontalPadding, vertical = CardVerticalPadding),
        horizontalArrangement = Arrangement.spacedBy(HeaderSpacing),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = discipline.name,
                style = typography.paragraphNormalAccent,
                color = palette.content,
                maxLines = if (expanded) Int.MAX_VALUE else 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle.isNotEmpty()) {
                Text(
                    text = subtitle,
                    style = typography.labelNormal,
                    color = palette.contentVariant,
                    maxLines = if (expanded) Int.MAX_VALUE else 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        MarkPill(
            text = formatMark(primaryMark),
            colors = markColors,
        )

        Icon(
            imageVector = MpeiIcons.ChevronRight,
            contentDescription = null,
            tint = palette.contentVariant,
            modifier = Modifier
                .size(ChevronSize)
                .rotate(chevronRotation),
        )
    }
}

@Composable
private fun DisciplineExpandedBody(
    discipline: BarsDiscipline,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography
    val controlRows = discipline.controlActivities
    val extraSummaryRows = remember(discipline.activities) {
        discipline.summaryActivities.filter { activity ->
            activity.type != BarsActivityType.CURRENT_SCORE &&
                activity.type != BarsActivityType.FINAL_MARK
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = CardHorizontalPadding, vertical = CardVerticalPadding),
        verticalArrangement = Arrangement.spacedBy(SectionSpacing),
    ) {
        val deadline = discipline.deadline?.takeIf { it.isNotBlank() }
        if (deadline != null || discipline.notes.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                if (deadline != null) {
                    Text(
                        text = "Сдать до $deadline",
                        style = typography.labelNormal,
                        color = palette.contentVariant,
                    )
                }
                if (discipline.notes.isNotEmpty()) {
                    Text(
                        text = discipline.notes.joinToString(", "),
                        style = typography.labelNormal,
                        color = palette.contentVariant,
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(SummaryTileSpacing),
        ) {
            ScoreSummaryTile(
                label = CurrentScoreLabel,
                mark = discipline.currentScore,
                modifier = Modifier.weight(1f),
            )
            ScoreSummaryTile(
                label = FinalMarkLabel,
                mark = discipline.finalMark,
                modifier = Modifier.weight(1f),
            )
        }

        val allRows = controlRows + extraSummaryRows
        if (allRows.isEmpty()) {
            Text(
                text = NoActivitiesLabel,
                style = typography.labelNormal,
                color = palette.contentVariant,
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(ActivitySpacing)) {
                allRows.forEachIndexed { index, activity ->
                    if (index > 0) {
                        HorizontalDivider(
                            thickness = DividerThickness,
                            color = palette.outline,
                        )
                    }
                    ActivityProgressRow(activity = activity)
                }
            }
        }
    }
}

@Composable
private fun ScoreSummaryTile(
    label: String,
    mark: BarsMark?,
    modifier: Modifier = Modifier,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography
    val colors = resolveMarkColors(mark, palette)
    val scoreStyle = typography.numericNormal.copy(fontFeatureSettings = TABULAR_NUMERALS)

    Column(
        modifier = modifier
            .background(
                color = colors.background,
                shape = RoundedCornerShape(PillCornerRadius),
            )
            .padding(SummaryTilePadding)
            .semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = label,
            style = typography.labelNormal,
            color = colors.foreground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = formatMark(mark),
            style = scoreStyle,
            color = colors.foreground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ActivityProgressRow(
    activity: BarsActivity,
    modifier: Modifier = Modifier,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography
    val mark = activity.mark
    val colors = resolveMarkColors(mark, palette)
    val numericValue = mark?.value
    val scoreStyle = typography.numericSmall.copy(fontFeatureSettings = TABULAR_NUMERALS)
    val indicatorColor = if (colors.isNeutral) palette.contentVariant else colors.foreground
    val hasRetakenFrom = !mark?.retakenFrom.isNullOrBlank()
    val metadata = remember(activity.weight, activity.weekNum, mark?.isRetaken, hasRetakenFrom) {
        listOfNotNull(
            formatWeight(activity.weight),
            activity.weekNum?.trim()?.takeIf { it.isNotEmpty() }?.let { "неделя $it" },
            if (mark?.isRetaken == true && !hasRetakenFrom) "пересдача" else null,
        ).joinToString(" · ")
    }
    val detailLines = remember(mark?.retakenFrom, mark?.retakenDate, mark?.attempts, mark?.note) {
        buildMarkDetailLines(mark)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(ActivityInnerSpacing),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = activity.name,
                    style = typography.paragraphNormal,
                    color = palette.content,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (metadata.isNotEmpty()) {
                    Text(
                        text = metadata,
                        style = typography.labelNormal.copy(fontFeatureSettings = TABULAR_NUMERALS),
                        color = palette.contentVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                detailLines.forEach { detail ->
                    Text(
                        text = detail,
                        style = typography.labelNormal.copy(fontFeatureSettings = TABULAR_NUMERALS),
                        color = palette.contentVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Text(
                text = formatMark(mark),
                style = scoreStyle,
                color = if (colors.isNeutral) palette.content else colors.foreground,
                maxLines = 1,
                softWrap = false,
            )
        }

        if (numericValue != null) {
            val progress = (numericValue / MAX_MARK_VALUE).coerceIn(0f, 1f)
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(ProgressBarHeight)
                    .clip(RoundedCornerShape(ProgressBarCornerRadius)),
                color = indicatorColor,
                trackColor = palette.surfacePlus3,
                strokeCap = StrokeCap.Round,
                gapSize = 0.dp,
                drawStopIndicator = {},
            )
        }
    }
}

@Composable
private fun MarkPill(
    text: String,
    colors: MarkColors,
    modifier: Modifier = Modifier,
) {
    val textStyle = MpeixTheme.typography.numericSmall.copy(fontFeatureSettings = TABULAR_NUMERALS)

    Box(
        modifier = modifier
            .widthIn(max = PillMaxWidth)
            .background(
                color = colors.background,
                shape = RoundedCornerShape(PillCornerRadius),
            )
            .padding(
                horizontal = PillHorizontalPadding,
                vertical = PillVerticalPadding,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = textStyle,
            color = colors.foreground,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private fun buildDisciplineKeys(disciplines: List<BarsDiscipline>): List<String> {
    val seenCounts = mutableMapOf<String, Int>()
    return disciplines.map { discipline ->
        val baseKey = listOf(
            discipline.name,
            discipline.assessmentType,
            discipline.person,
        ).joinToString(DISCIPLINE_KEY_SEPARATOR.toString())
        val occurrence = seenCounts[baseKey] ?: 0
        seenCounts[baseKey] = occurrence + 1
        if (occurrence == 0) baseKey else "$baseKey$DISCIPLINE_KEY_SEPARATOR$occurrence"
    }
}

private fun resolveMarkColors(
    mark: BarsMark?,
    palette: MpeixPalette,
): MarkColors = when (classifyMark(mark)) {
    ScoreLevel.GOOD -> MarkColors(
        foreground = palette.greenMarkColor,
        background = palette.greenBgMarkColor,
        isNeutral = false,
    )
    ScoreLevel.WARN -> MarkColors(
        foreground = palette.yellowMarkColor,
        background = palette.yellowBgMarkColor,
        isNeutral = false,
    )
    ScoreLevel.DANGER -> MarkColors(
        foreground = palette.redMarkColor,
        background = palette.redBgMarkColor,
        isNeutral = false,
    )
    ScoreLevel.NEUTRAL -> MarkColors(
        foreground = palette.content,
        background = palette.surfacePlus2,
        isNeutral = true,
    )
}

private fun buildMarkDetailLines(mark: BarsMark?): List<String> {
    if (mark == null) return emptyList()
    return buildList {
        mark.retakenFrom?.trim()?.takeIf { it.isNotEmpty() }?.let { from ->
            val dateSuffix = mark.retakenDate?.trim()?.takeIf { it.isNotEmpty() }?.let { " ($it)" }.orEmpty()
            add("пересдано с $from$dateSuffix")
        }
        val formattedAttempts = mark.attempts
            .filter { it.label.isNotBlank() || it.rawValue.isNotBlank() }
            .map(::formatAttempt)
        if (formattedAttempts.isNotEmpty()) {
            add("попытки: ${formattedAttempts.joinToString("; ")}")
        }
        mark.note?.trim()?.takeIf { it.isNotEmpty() }?.let(::add)
    }
}

private fun formatAttempt(attempt: BarsAttempt): String = buildString {
    append(attempt.label.trim())
    if (attempt.label.isNotBlank() && attempt.rawValue.isNotBlank()) {
        append(" — ")
    }
    append(attempt.rawValue.trim())
    attempt.verdict?.trim()?.takeIf { it.isNotEmpty() }?.let { append(" / ").append(it) }
    val extras = listOfNotNull(
        attempt.tag?.trim()?.takeIf { it.isNotEmpty() },
        attempt.date?.trim()?.takeIf { it.isNotEmpty() },
    )
    if (extras.isNotEmpty()) {
        append(" (").append(extras.joinToString(", ")).append(')')
    }
}

private fun formatWeight(raw: String?): String? {
    val trimmed = raw?.trim()?.removeSuffix("%")?.trim().orEmpty()
    return trimmed.takeIf { it.isNotEmpty() }?.let { "вес $it%" }
}
