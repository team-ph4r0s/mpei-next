package kekmech.ru.shared.bars

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import kekmech.ru.feature_bars_shared.calculateTargetForecast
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
import kekmech.ru.res_strings_cmp.Res
import kekmech.ru.res_strings_cmp.blks_activity_attempts
import kekmech.ru.res_strings_cmp.blks_activity_retake
import kekmech.ru.res_strings_cmp.blks_activity_retaken_from
import kekmech.ru.res_strings_cmp.blks_activity_week
import kekmech.ru.res_strings_cmp.blks_activity_weight
import kekmech.ru.res_strings_cmp.blks_cd_collapse_details
import kekmech.ru.res_strings_cmp.blks_cd_expand_details
import kekmech.ru.res_strings_cmp.blks_marks_current_score
import kekmech.ru.res_strings_cmp.blks_marks_deadline
import kekmech.ru.res_strings_cmp.blks_marks_empty_subtitle
import kekmech.ru.res_strings_cmp.blks_marks_empty_title
import kekmech.ru.res_strings_cmp.blks_marks_filtered_debts_empty_subtitle
import kekmech.ru.res_strings_cmp.blks_marks_filtered_empty_title
import kekmech.ru.res_strings_cmp.blks_marks_filtered_search_empty_subtitle
import kekmech.ru.res_strings_cmp.blks_marks_final_mark
import kekmech.ru.res_strings_cmp.blks_marks_no_activities
import kekmech.ru.res_strings_cmp.blks_state_collapsed
import kekmech.ru.res_strings_cmp.blks_state_expanded
import kekmech.ru.res_strings_cmp.blks_unit_cu
import kekmech.ru.ui_icons.MpeiIcons
import kekmech.ru.ui_theme.color.MpeixPalette
import kekmech.ru.ui_theme.theme.MpeixTheme
import org.jetbrains.compose.resources.stringResource

private val MarksScreenPadding = 16.dp
private val MarksListItemSpacing = 12.dp
private val MarksCardCornerRadius = 12.dp
private val MarksCardBorderWidth = 1.dp
private val MarksCardHorizontalPadding = 14.dp
private val MarksCardVerticalPadding = 12.dp
private val MarksHeaderMinHeight = 48.dp
private val MarksHeaderSpacing = 10.dp
private val MarksSectionSpacing = 10.dp
private val MarksActivitySpacing = 10.dp
private val MarksActivityInnerSpacing = 6.dp
private val MarksSummaryTileSpacing = 8.dp
private val MarksChevronSize = 20.dp
private val MarksProgressBarHeight = 4.dp
private val MarksProgressBarCornerRadius = 2.dp
private val MarksDividerThickness = 1.dp

private const val MarksMinSearchDisciplines = 3
private const val MarksTabularNumerals = "tnum"
private const val MarksExpandDurationMs = 180
private const val MarksChevronRotationCollapsed = 0f
private const val MarksChevronRotationExpanded = 90f
private const val MarksMaxMarkValue = 5f
private const val MarksDisciplineKeySeparator = '\u001F'

// Backend parser tag matcher for Russian BARS "not admitted" tag.
private const val BackendNdTag = "НД"

// Backend parser keeps "(руководитель - X)" inside BarsDiscipline.person.
private val BackendSupervisorRegex = Regex(
    pattern = """\s*\(\s*руководитель\s*[-–—]\s*([^)]+?)\s*\)""",
    option = RegexOption.IGNORE_CASE,
)
private val WhitespaceRegex = Regex("""\s+""")

@Immutable
private data class IndexedDiscipline(
    val key: String,
    val discipline: BarsDiscipline,
)

@Immutable
internal data class MarksPillColors(
    val foreground: Color,
    val background: Color,
    val isNeutral: Boolean,
)

/**
 * Displays BARS semester marks with a compact collapsible rating header and expandable
 * discipline cards featuring WCAG AA mark pills and weighted activity progress bars.
 */
@Composable
public fun BarsMarksTab(
    state: BarsUiState.Content,
    onOpenTeacherSchedule: (String) -> Unit = {},
    onOpenDisciplineNotes: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var expandedKeys by remember(state.semesterId) { mutableStateOf(emptySet<String>()) }
    var ratingExpanded by remember(state.semesterId) { mutableStateOf(false) }
    var searchQuery by remember(state.semesterId) { mutableStateOf("") }
    var filterMode by remember(state.semesterId) { mutableStateOf(MarksFilterMode.ORDER) }
    val rating = state.rating?.takeIf { it.items.isNotEmpty() }
    val showSearch = state.disciplines.size >= MarksMinSearchDisciplines
    val indexedDisciplines = remember(state.disciplines) {
        val keys = buildDisciplineKeys(state.disciplines)
        state.disciplines.mapIndexed { index, discipline -> IndexedDiscipline(keys[index], discipline) }
    }
    val effectiveQuery = if (showSearch) searchQuery.trim() else ""
    val visibleDisciplines = remember(indexedDisciplines, effectiveQuery, filterMode) {
        filterAndSortDisciplines(indexedDisciplines, effectiveQuery, filterMode)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(vertical = MarksScreenPadding),
        verticalArrangement = Arrangement.spacedBy(MarksListItemSpacing),
    ) {
        if (rating != null) {
            item(key = "rating_header") {
                MarksRatingHeaderCard(
                    rating = rating,
                    expanded = ratingExpanded,
                    onToggle = { ratingExpanded = !ratingExpanded },
                    modifier = Modifier.padding(horizontal = MarksScreenPadding),
                )
            }
        }
        if (state.disciplines.isNotEmpty()) {
            item(key = "marks_controls") {
                MarksControlsSection(
                    showSearch = showSearch,
                    searchQuery = searchQuery,
                    onSearchQueryChange = { searchQuery = it },
                    filterMode = filterMode,
                    onFilterModeChange = { filterMode = it },
                )
            }
        }

        if (state.disciplines.isEmpty() && !state.loading) {
            item(key = "empty_disciplines") {
                MarksEmptyState(
                    title = stringResource(Res.string.blks_marks_empty_title),
                    subtitle = stringResource(Res.string.blks_marks_empty_subtitle),
                    modifier = Modifier.padding(horizontal = MarksScreenPadding),
                )
            }
        } else if (visibleDisciplines.isEmpty() && !state.loading) {
            item(key = "empty_filtered_disciplines") {
                MarksEmptyState(
                    title = stringResource(Res.string.blks_marks_filtered_empty_title),
                    subtitle = stringResource(
                        if (filterMode == MarksFilterMode.DEBTS && effectiveQuery.isEmpty()) {
                            Res.string.blks_marks_filtered_debts_empty_subtitle
                        } else {
                            Res.string.blks_marks_filtered_search_empty_subtitle
                        },
                    ),
                    modifier = Modifier.padding(horizontal = MarksScreenPadding),
                )
            }
        } else {
            items(items = visibleDisciplines, key = { item -> item.key }) { item ->
                val isExpanded = item.key in expandedKeys
                DisciplineCard(
                    discipline = item.discipline,
                    expanded = isExpanded,
                    onToggle = {
                        expandedKeys = if (isExpanded) expandedKeys - item.key else expandedKeys + item.key
                    },
                    onOpenTeacherSchedule = onOpenTeacherSchedule,
                    onOpenDisciplineNotes = onOpenDisciplineNotes,
                    modifier = Modifier.padding(horizontal = MarksScreenPadding),
                )
            }
        }
    }
}

@Composable
private fun DisciplineCard(
    discipline: BarsDiscipline,
    expanded: Boolean,
    onToggle: () -> Unit,
    onOpenTeacherSchedule: (String) -> Unit,
    onOpenDisciplineNotes: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = MpeixTheme.palette
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(MarksCardCornerRadius),
        color = palette.surface,
        border = BorderStroke(MarksCardBorderWidth, palette.outline),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Column(modifier = Modifier.fillMaxWidth().animateContentSize(tween(MarksExpandDurationMs))) {
            DisciplineHeader(discipline = discipline, expanded = expanded, onToggle = onToggle)
            if (expanded) {
                HorizontalDivider(thickness = MarksDividerThickness, color = palette.outline)
                DisciplineExpandedBody(
                    discipline = discipline,
                    onOpenTeacherSchedule = onOpenTeacherSchedule,
                    onOpenDisciplineNotes = onOpenDisciplineNotes,
                )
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
    val unitLabel = stringResource(Res.string.blks_unit_cu)
    val subtitle = remember(discipline.person, discipline.assessmentType, discipline.units, unitLabel) {
        listOfNotNull(
            formatPersonSubtitle(discipline.person).takeIf { it.isNotEmpty() },
            discipline.assessmentType.trim().takeIf { it.isNotEmpty() },
            formatBarsUnits(discipline.units, unitLabel),
        ).joinToString(" · ")
    }
    val statusKind = remember(discipline) { resolveDisciplineStatusKind(discipline) }
    val expandLabel = stringResource(if (expanded) Res.string.blks_cd_collapse_details else Res.string.blks_cd_expand_details)
    val stateLabel = stringResource(if (expanded) Res.string.blks_state_expanded else Res.string.blks_state_collapsed)
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) MarksChevronRotationExpanded else MarksChevronRotationCollapsed,
        animationSpec = tween(durationMillis = MarksExpandDurationMs),
        label = "disciplineChevronRotation",
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = MarksHeaderMinHeight)
            .clickable(role = Role.Button, onClickLabel = expandLabel, onClick = onToggle)
            .semantics { stateDescription = stateLabel }
            .padding(horizontal = MarksCardHorizontalPadding, vertical = MarksCardVerticalPadding),
        horizontalArrangement = Arrangement.spacedBy(MarksHeaderSpacing),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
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
                    maxLines = if (expanded) Int.MAX_VALUE else 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (!expanded && statusKind != null) {
                MarksStatusChip(kind = statusKind)
            }
        }
        MarksPill(text = formatMark(primaryMark), colors = markColors)
        Icon(MpeiIcons.ChevronRight, null, Modifier.size(MarksChevronSize).rotate(chevronRotation), palette.contentVariant)
    }
}

@Composable
private fun DisciplineExpandedBody(
    discipline: BarsDiscipline,
    onOpenTeacherSchedule: (String) -> Unit,
    onOpenDisciplineNotes: (String) -> Unit,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography
    val controlRows = discipline.controlActivities
    val forecast = remember(discipline) { calculateTargetForecast(discipline) }
    val extraSummaryRows = remember(discipline.activities) {
        discipline.summaryActivities.filter { it.type != BarsActivityType.CURRENT_SCORE && it.type != BarsActivityType.FINAL_MARK }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = MarksCardHorizontalPadding, vertical = MarksCardVerticalPadding),
        verticalArrangement = Arrangement.spacedBy(MarksSectionSpacing),
    ) {
        val deadline = discipline.deadline?.takeIf { it.isNotBlank() }
        if (deadline != null || discipline.notes.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                if (deadline != null) {
                    Text(stringResource(Res.string.blks_marks_deadline, deadline), style = typography.labelNormal, color = palette.contentVariant)
                }
                if (discipline.notes.isNotEmpty()) {
                    Text(discipline.notes.joinToString(", "), style = typography.labelNormal, color = palette.contentVariant)
                }
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(MarksSummaryTileSpacing)) {
            MarksScoreSummaryTile(
                label = stringResource(Res.string.blks_marks_current_score),
                mark = discipline.currentScore,
                colors = resolveMarkColors(discipline.currentScore, palette),
                modifier = Modifier.weight(1f),
            )
            MarksScoreSummaryTile(
                label = stringResource(Res.string.blks_marks_final_mark),
                mark = discipline.finalMark,
                colors = resolveMarkColors(discipline.finalMark, palette),
                modifier = Modifier.weight(1f),
            )
        }
        if (forecast != null) {
            TargetGradeCard(forecast = forecast)
        }
        DisciplineActionChipsRow(
            teacherName = discipline.person.trim().takeIf { it.isNotEmpty() },
            disciplineName = discipline.name.trim().takeIf { it.isNotEmpty() },
            onOpenTeacherSchedule = onOpenTeacherSchedule,
            onOpenDisciplineNotes = onOpenDisciplineNotes,
        )
        val allRows = controlRows + extraSummaryRows
        if (allRows.isEmpty()) {
            Text(stringResource(Res.string.blks_marks_no_activities), style = typography.labelNormal, color = palette.contentVariant)
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(MarksActivitySpacing)) {
                allRows.forEachIndexed { index, activity ->
                    if (index > 0) HorizontalDivider(thickness = MarksDividerThickness, color = palette.outline)
                    ActivityProgressRow(activity = activity)
                }
            }
        }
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
    val scoreStyle = typography.numericSmall.copy(fontFeatureSettings = MarksTabularNumerals)
    val indicatorColor = if (colors.isNeutral) palette.contentVariant else colors.foreground
    val hasRetakenFrom = !mark?.retakenFrom.isNullOrBlank()
    val weightText = normalizeWeightValue(activity.weight)?.let { stringResource(Res.string.blks_activity_weight, "$it%") }
    val weekText = activity.weekNum?.trim()?.takeIf { it.isNotEmpty() }?.let { stringResource(Res.string.blks_activity_week, it) }
    val retakeText = if (mark?.isRetaken == true && !hasRetakenFrom) stringResource(Res.string.blks_activity_retake) else null
    val metadata = remember(weightText, weekText, retakeText) { listOfNotNull(weightText, weekText, retakeText).joinToString(" · ") }
    val retakenFromLine = mark?.retakenFrom?.trim()?.takeIf { it.isNotEmpty() }?.let { from ->
        val dateSuffix = mark.retakenDate?.trim()?.takeIf { it.isNotEmpty() }?.let { " ($it)" }.orEmpty()
        stringResource(Res.string.blks_activity_retaken_from, "$from$dateSuffix")
    }
    val formattedAttempts = remember(mark?.attempts) {
        mark?.attempts
            .orEmpty()
            .filter { it.label.isNotBlank() || it.rawValue.isNotBlank() }
            .joinToString("; ", transform = ::formatAttempt)
            .takeIf { it.isNotEmpty() }
    }
    val attemptsLine = formattedAttempts?.let { stringResource(Res.string.blks_activity_attempts, it) }
    val noteLine = mark?.note?.trim()?.takeIf { it.isNotEmpty() }
    val detailLines = remember(retakenFromLine, attemptsLine, noteLine) { listOfNotNull(retakenFromLine, attemptsLine, noteLine) }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(MarksActivityInnerSpacing)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(activity.name, style = typography.paragraphNormal, color = palette.content, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (metadata.isNotEmpty()) {
                    Text(
                        text = metadata,
                        style = typography.labelNormal.copy(fontFeatureSettings = MarksTabularNumerals),
                        color = palette.contentVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                detailLines.forEach { detail ->
                    Text(
                        text = detail,
                        style = typography.labelNormal.copy(fontFeatureSettings = MarksTabularNumerals),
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
            LinearProgressIndicator(
                progress = { (numericValue / MarksMaxMarkValue).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(MarksProgressBarHeight)
                    .clip(RoundedCornerShape(MarksProgressBarCornerRadius)),
                color = indicatorColor,
                trackColor = palette.surfacePlus3,
                strokeCap = StrokeCap.Round,
                gapSize = 0.dp,
                drawStopIndicator = {},
            )
        }
    }
}

private fun filterAndSortDisciplines(
    items: List<IndexedDiscipline>,
    query: String,
    filterMode: MarksFilterMode,
): List<IndexedDiscipline> {
    val filtered = items.filter { item ->
        val matchesQuery = query.isEmpty() ||
            item.discipline.name.contains(query, ignoreCase = true) ||
            item.discipline.person.contains(query, ignoreCase = true)
        val matchesFilter = filterMode != MarksFilterMode.DEBTS || resolveDisciplineStatusKind(item.discipline) != null
        matchesQuery && matchesFilter
    }
    if (filterMode != MarksFilterMode.BY_SCORE) return filtered
    return filtered.sortedWith(
        compareBy<IndexedDiscipline, Float?>(nullsLast(reverseOrder())) { item ->
            (item.discipline.finalMark?.value ?: item.discipline.currentScore?.value)?.takeIf { it.isFinite() }
        },
    )
}

private fun resolveDisciplineStatusKind(discipline: BarsDiscipline): MarksStatusKind? {
    val relevantMarks = buildList {
        discipline.finalMark?.let(::add)
        discipline.controlActivities.forEach { it.mark?.let(::add) }
    }
    if (relevantMarks.any { it.tag?.trim()?.equals(BackendNdTag, ignoreCase = true) == true }) return MarksStatusKind.ND
    if (relevantMarks.any { classifyMark(it) == ScoreLevel.DANGER }) return MarksStatusKind.DEBT
    if (relevantMarks.any { it.isRetaken }) return MarksStatusKind.RETAKE
    return null
}

private fun buildDisciplineKeys(disciplines: List<BarsDiscipline>): List<String> {
    val seenCounts = mutableMapOf<String, Int>()
    return disciplines.map { discipline ->
        val baseKey = listOf(discipline.name, discipline.assessmentType, discipline.person)
            .joinToString(MarksDisciplineKeySeparator.toString())
        val occurrence = seenCounts[baseKey] ?: 0
        seenCounts[baseKey] = occurrence + 1
        if (occurrence == 0) baseKey else "$baseKey$MarksDisciplineKeySeparator$occurrence"
    }
}

private fun resolveMarkColors(mark: BarsMark?, palette: MpeixPalette): MarksPillColors = when (classifyMark(mark)) {
    ScoreLevel.GOOD -> MarksPillColors(palette.greenMarkColor, palette.greenBgMarkColor, isNeutral = false)
    ScoreLevel.WARN -> MarksPillColors(palette.yellowMarkColor, palette.yellowBgMarkColor, isNeutral = false)
    ScoreLevel.DANGER -> MarksPillColors(palette.redMarkColor, palette.redBgMarkColor, isNeutral = false)
    ScoreLevel.NEUTRAL -> MarksPillColors(palette.content, palette.surfacePlus2, isNeutral = true)
}

private fun formatAttempt(attempt: BarsAttempt): String = buildString {
    append(attempt.label.trim())
    if (attempt.label.isNotBlank() && attempt.rawValue.isNotBlank()) append(" — ")
    append(attempt.rawValue.trim())
    attempt.verdict?.trim()?.takeIf { it.isNotEmpty() }?.let { append(" / ").append(it) }
    val extras = listOfNotNull(attempt.tag?.trim()?.takeIf { it.isNotEmpty() }, attempt.date?.trim()?.takeIf { it.isNotEmpty() })
    if (extras.isNotEmpty()) append(" (").append(extras.joinToString(", ")).append(')')
}

private fun normalizeWeightValue(raw: String?): String? =
    raw?.trim()?.removeSuffix("%")?.trim()?.takeIf { it.isNotEmpty() }

private fun formatPersonSubtitle(person: String): String {
    val trimmed = person.trim()
    if (trimmed.isEmpty()) return ""
    val match = BackendSupervisorRegex.find(trimmed) ?: return trimmed
    val beforeSupervisor = trimmed.substring(0, match.range.first).trim()
    val supervisorName = match.groupValues[1].trim()
    return if (normalizeSubtitlePerson(beforeSupervisor) == normalizeSubtitlePerson(supervisorName)) {
        val afterSupervisor = trimmed.substring(match.range.last + 1).trim()
        listOf(beforeSupervisor, afterSupervisor).filter { it.isNotEmpty() }.joinToString(" ")
    } else {
        trimmed
    }
}

private fun normalizeSubtitlePerson(value: String): String =
    value.trim().replace(WhitespaceRegex, " ").lowercase()
