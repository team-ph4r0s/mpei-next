@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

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
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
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
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kekmech.ru.feature_bars_shared.BarsUiState
import kekmech.ru.feature_bars_shared.DisciplineTargetForecast
import kekmech.ru.feature_bars_shared.ScoreLevel
import kekmech.ru.feature_bars_shared.TargetGradeEstimate
import kekmech.ru.feature_bars_shared.TargetGradeOutcome
import kekmech.ru.feature_bars_shared.calculateTargetForecast
import kekmech.ru.feature_bars_shared.classifyMark
import kekmech.ru.feature_bars_shared.controlActivities
import kekmech.ru.feature_bars_shared.currentScore
import kekmech.ru.feature_bars_shared.finalMark
import kekmech.ru.feature_bars_shared.formatMark
import kekmech.ru.feature_bars_shared.formatScore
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
private val MarksChipCornerRadius = 8.dp
private val MarksChipSpacing = 8.dp
private val MarksSearchCornerRadius = 12.dp
private val MarksSearchIconSize = 18.dp
private val MarksMinTouchTarget = 48.dp
private val MarksBadgeCornerRadius = 6.dp
private val MarksBadgeHorizontalPadding = 6.dp
private val MarksBadgeVerticalPadding = 2.dp
private val MarksForecastPadding = 10.dp
private val MarksForecastSpacing = 8.dp
private val MarksForecastChipCornerRadius = 8.dp
private val MarksForecastChipHorizontalPadding = 8.dp
private val MarksForecastChipVerticalPadding = 4.dp
private val ActionChipHorizontalPadding = 12.dp
private val ActionChipVerticalPadding = 8.dp
private val ActionChipIconSpacing = 6.dp
private val ActionChipIconSize = 16.dp

private const val MarksMinSearchDisciplines = 3
private const val MarksOledChipBorderAlpha = 0.5f
private const val MarksBadgeBorderAlpha = 0.35f
private const val MarksPassTargetThreshold = 3f
private const val MarksNdTag = "НД"
private const val MarksSearchPlaceholder = "Поиск по дисциплине"
private const val MarksClearSearchDescription = "Очистить поиск"
private const val MarksFilterOrderLabel = "По порядку"
private const val MarksFilterScoreLabel = "По баллу"
private const val MarksFilterDebtsLabel = "Долги и НД"
private const val MarksFilteredEmptyTitle = "Ничего не найдено"
private const val MarksFilteredDebtsEmptySubtitle = "Долгов и пересдач в этом семестре нет"
private const val MarksFilteredSearchEmptySubtitle = "Попробуйте изменить запрос или фильтр"
private const val MarksForecastTitle = "Прогноз оценки"
private const val MarksForecastAchievedLabel = "Достигнуто"
private const val MarksDebtBadgeLabel = "Долг"
private const val MarksRetakeBadgeLabel = "Пересдача"
private const val ActionTeacherScheduleLabel = "Расписание преподавателя"
private const val ActionDisciplineNotesLabel = "Заметки по предмету"

private enum class MarksFilterMode(val label: String) {
    ORDER(MarksFilterOrderLabel),
    BY_SCORE(MarksFilterScoreLabel),
    DEBTS(MarksFilterDebtsLabel),
}

@Immutable
private data class IndexedDiscipline(
    val key: String,
    val discipline: BarsDiscipline,
)

@Immutable
private data class DisciplineStatusBadge(
    val label: String,
    val isDanger: Boolean,
)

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
    onOpenTeacherSchedule: (String) -> Unit = {},
    onOpenDisciplineNotes: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var expandedKeys by remember(state.semesterId) { mutableStateOf(emptySet<String>()) }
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
        contentPadding = PaddingValues(vertical = ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(ListItemSpacing),
    ) {
        if (rating != null) {
            item(key = "rating_header") {
                RatingHeaderCard(
                    rating = rating,
                    modifier = Modifier.padding(horizontal = ScreenPadding),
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
                    title = EmptyTitle,
                    subtitle = EmptySubtitle,
                    modifier = Modifier.padding(horizontal = ScreenPadding),
                )
            }
        } else if (visibleDisciplines.isEmpty() && !state.loading) {
            item(key = "empty_filtered_disciplines") {
                MarksEmptyState(
                    title = MarksFilteredEmptyTitle,
                    subtitle = if (filterMode == MarksFilterMode.DEBTS && effectiveQuery.isEmpty()) {
                        MarksFilteredDebtsEmptySubtitle
                    } else {
                        MarksFilteredSearchEmptySubtitle
                    },
                    modifier = Modifier.padding(horizontal = ScreenPadding),
                )
            }
        } else {
            items(
                items = visibleDisciplines,
                key = { item -> item.key },
            ) { item ->
                val isExpanded = item.key in expandedKeys
                DisciplineCard(
                    discipline = item.discipline,
                    expanded = isExpanded,
                    onToggle = {
                        expandedKeys = if (isExpanded) {
                            expandedKeys - item.key
                        } else {
                            expandedKeys + item.key
                        }
                    },
                    onOpenTeacherSchedule = onOpenTeacherSchedule,
                    onOpenDisciplineNotes = onOpenDisciplineNotes,
                    modifier = Modifier.padding(horizontal = ScreenPadding),
                )
            }
        }
    }
}

@Composable
private fun MarksControlsSection(
    showSearch: Boolean,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    filterMode: MarksFilterMode,
    onFilterModeChange: (MarksFilterMode) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(MarksChipSpacing)) {
        if (showSearch) {
            MarksSearchField(
                query = searchQuery,
                onQueryChange = onSearchQueryChange,
                modifier = Modifier.padding(horizontal = ScreenPadding),
            )
        }
        MarksFilterChipRow(
            selected = filterMode,
            onSelect = onFilterModeChange,
        )
    }
}

@Composable
private fun MarksSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography
    val focusManager = LocalFocusManager.current

    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier.fillMaxWidth(),
        singleLine = true,
        shape = RoundedCornerShape(MarksSearchCornerRadius),
        textStyle = typography.paragraphNormal.copy(color = palette.content),
        placeholder = {
            Text(
                text = MarksSearchPlaceholder,
                style = typography.paragraphNormal,
                color = palette.contentDisabled,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        leadingIcon = {
            Icon(
                imageVector = MpeiIcons.Search,
                contentDescription = null,
                modifier = Modifier.size(MarksSearchIconSize),
                tint = palette.contentVariant,
            )
        },
        trailingIcon = if (query.isNotEmpty()) {
            {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier.sizeIn(
                        minWidth = MarksMinTouchTarget,
                        minHeight = MarksMinTouchTarget,
                    ),
                ) {
                    Icon(
                        imageVector = MpeiIcons.Close,
                        contentDescription = MarksClearSearchDescription,
                        modifier = Modifier.size(MarksSearchIconSize),
                        tint = palette.contentVariant,
                    )
                }
            }
        } else {
            null
        },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
        colors = marksSearchFieldColors(),
    )
}

@Composable
private fun marksSearchFieldColors(): TextFieldColors {
    val palette = MpeixTheme.palette
    return OutlinedTextFieldDefaults.colors(
        focusedTextColor = palette.content,
        unfocusedTextColor = palette.content,
        focusedContainerColor = if (palette.isOled) palette.surface else palette.surfacePlus1,
        unfocusedContainerColor = if (palette.isOled) palette.surface else palette.surfacePlus1,
        cursorColor = palette.primary,
        focusedBorderColor = palette.primary,
        unfocusedBorderColor = palette.outline,
        focusedLeadingIconColor = palette.primary,
        unfocusedLeadingIconColor = palette.contentVariant,
        focusedTrailingIconColor = palette.contentVariant,
        unfocusedTrailingIconColor = palette.contentVariant,
    )
}

@Composable
private fun MarksFilterChipRow(
    selected: MarksFilterMode,
    onSelect: (MarksFilterMode) -> Unit,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = ScreenPadding),
        horizontalArrangement = Arrangement.spacedBy(MarksChipSpacing),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items(items = MarksFilterMode.entries, key = { it.name }) { mode ->
            val isSelected = mode == selected
            FilterChip(
                selected = isSelected,
                onClick = { onSelect(mode) },
                label = { Text(text = mode.label, style = typography.labelBig, maxLines = 1) },
                shape = RoundedCornerShape(MarksChipCornerRadius),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = isSelected,
                    borderColor = palette.outline,
                    selectedBorderColor = if (palette.isOled) {
                        palette.primary.copy(alpha = MarksOledChipBorderAlpha)
                    } else {
                        palette.primaryContainer
                    },
                    borderWidth = CardBorderWidth,
                    selectedBorderWidth = CardBorderWidth,
                ),
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = palette.surface,
                    labelColor = palette.contentVariant,
                    selectedContainerColor = palette.primaryContainer,
                    selectedLabelColor = palette.onPrimaryContainer,
                ),
            )
        }
    }
}

@Composable
private fun MarksEmptyState(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
) {
    MpeiEmptyState(
        title = title,
        subtitle = subtitle,
        modifier = modifier,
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
    onOpenTeacherSchedule: (String) -> Unit,
    onOpenDisciplineNotes: (String) -> Unit,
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
    val subtitle = remember(discipline.person, discipline.assessmentType, discipline.units) {
        listOf(discipline.person, discipline.assessmentType, discipline.units)
            .filter { it.isNotBlank() }
            .joinToString(" · ")
    }
    val statusBadge = remember(discipline) { resolveDisciplineStatusBadge(discipline) }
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
            if (!expanded && statusBadge != null) {
                DisciplineStatusChip(badge = statusBadge)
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
    onOpenTeacherSchedule: (String) -> Unit,
    onOpenDisciplineNotes: (String) -> Unit,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography
    val controlRows = discipline.controlActivities
    val forecast = remember(discipline) { calculateTargetForecast(discipline) }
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

        if (forecast != null) {
            TargetGradeCard(forecast = forecast)
        }

        val teacherName = discipline.person.trim().takeIf { it.isNotEmpty() }
        val disciplineName = discipline.name.trim().takeIf { it.isNotEmpty() }
        if (teacherName != null || disciplineName != null) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(MarksChipSpacing),
                verticalArrangement = Arrangement.spacedBy(MarksChipSpacing),
            ) {
                if (teacherName != null) {
                    DisciplineActionChip(
                        label = ActionTeacherScheduleLabel,
                        icon = MpeiIcons.Calendar,
                        onClick = { onOpenTeacherSchedule(teacherName) },
                    )
                }
                if (disciplineName != null) {
                    DisciplineActionChip(
                        label = ActionDisciplineNotesLabel,
                        icon = MpeiIcons.Note,
                        onClick = { onOpenDisciplineNotes(disciplineName) },
                    )
                }
            }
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
private fun DisciplineActionChip(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography
    Surface(
        onClick = onClick,
        modifier = Modifier.heightIn(min = MarksMinTouchTarget),
        shape = RoundedCornerShape(MarksChipCornerRadius),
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

@Composable
private fun DisciplineStatusChip(badge: DisciplineStatusBadge) {
    val palette = MpeixTheme.palette
    val foreground = if (badge.isDanger) palette.redMarkColor else palette.yellowMarkColor
    val background = if (badge.isDanger) palette.redBgMarkColor else palette.yellowBgMarkColor
    Surface(
        modifier = Modifier.padding(top = 2.dp),
        shape = RoundedCornerShape(MarksBadgeCornerRadius),
        color = background,
        border = BorderStroke(CardBorderWidth, foreground.copy(alpha = MarksBadgeBorderAlpha)),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Text(
            text = badge.label,
            style = MpeixTheme.typography.labelMini,
            color = foreground,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(
                horizontal = MarksBadgeHorizontalPadding,
                vertical = MarksBadgeVerticalPadding,
            ),
        )
    }
}

@Composable
private fun TargetGradeCard(
    forecast: DisciplineTargetForecast,
    modifier: Modifier = Modifier,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography
    val numericStyle = typography.labelNormal.copy(fontFeatureSettings = TABULAR_NUMERALS)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(PillCornerRadius),
        color = if (palette.isOled) palette.surface else palette.surfacePlus1,
        border = BorderStroke(CardBorderWidth, cardOutlineColor(palette)),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(MarksForecastPadding),
            verticalArrangement = Arrangement.spacedBy(MarksForecastSpacing),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(MarksChipSpacing),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = MarksForecastTitle,
                    style = typography.labelBig,
                    color = palette.content,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "Балл ${formatScore(forecast.weightedCurrentScore)} · ост. ${forecast.remainingWeightPercent}%",
                    style = numericStyle,
                    color = palette.contentVariant,
                    maxLines = 1,
                    softWrap = false,
                )
            }
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(MarksChipSpacing),
                verticalArrangement = Arrangement.spacedBy(MarksChipSpacing),
            ) {
                forecast.estimates.forEach { estimate ->
                    TargetEstimateChip(estimate = estimate)
                }
            }
        }
    }
}

@Composable
private fun TargetEstimateChip(estimate: TargetGradeEstimate) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography
    val (foreground, background, borderColor) = when (estimate.outcome) {
        TargetGradeOutcome.Achieved -> Triple(
            palette.greenMarkColor,
            palette.greenBgMarkColor,
            palette.greenMarkColor.copy(alpha = MarksBadgeBorderAlpha),
        )
        is TargetGradeOutcome.Reachable -> Triple(
            palette.content,
            palette.surfacePlus2,
            palette.outline,
        )
        is TargetGradeOutcome.Unreachable -> if (estimate.targetScore <= MarksPassTargetThreshold) {
            Triple(
                palette.redMarkColor,
                palette.redBgMarkColor,
                palette.redMarkColor.copy(alpha = MarksBadgeBorderAlpha),
            )
        } else {
            Triple(palette.contentVariant, palette.surfacePlus1, palette.outline)
        }
    }
    val outcomeText = when (val outcome = estimate.outcome) {
        TargetGradeOutcome.Achieved -> MarksForecastAchievedLabel
        is TargetGradeOutcome.Reachable -> "≥ ${formatScore(outcome.requiredAverage)}"
        is TargetGradeOutcome.Unreachable -> "макс. ${formatScore(outcome.maxPossible)}"
    }

    Surface(
        shape = RoundedCornerShape(MarksForecastChipCornerRadius),
        color = background,
        border = BorderStroke(CardBorderWidth, borderColor),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = Modifier.semantics(mergeDescendants = true) {},
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = MarksForecastChipHorizontalPadding,
                vertical = MarksForecastChipVerticalPadding,
            ),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = estimate.label,
                style = typography.numericSmall.copy(fontFeatureSettings = TABULAR_NUMERALS),
                color = foreground,
                maxLines = 1,
                softWrap = false,
            )
            Text(
                text = outcomeText,
                style = typography.labelNormal.copy(fontFeatureSettings = TABULAR_NUMERALS),
                color = foreground,
                maxLines = 1,
                softWrap = false,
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
        val matchesFilter = filterMode != MarksFilterMode.DEBTS ||
            resolveDisciplineStatusBadge(item.discipline) != null
        matchesQuery && matchesFilter
    }
    if (filterMode != MarksFilterMode.BY_SCORE) return filtered
    return filtered.sortedWith(
        compareBy<IndexedDiscipline, Float?>(nullsLast(reverseOrder<Float>())) { item ->
            val score = item.discipline.finalMark?.value ?: item.discipline.currentScore?.value
            score?.takeIf { it.isFinite() }
        },
    )
}

private fun resolveDisciplineStatusBadge(discipline: BarsDiscipline): DisciplineStatusBadge? {
    val relevantMarks = buildList {
        discipline.finalMark?.let(::add)
        discipline.controlActivities.forEach { it.mark?.let(::add) }
    }
    if (relevantMarks.any { it.tag?.trim()?.equals(MarksNdTag, ignoreCase = true) == true }) {
        return DisciplineStatusBadge(label = MarksNdTag, isDanger = true)
    }
    if (relevantMarks.any { classifyMark(it) == ScoreLevel.DANGER }) {
        return DisciplineStatusBadge(label = MarksDebtBadgeLabel, isDanger = true)
    }
    if (relevantMarks.any { it.isRetaken }) {
        return DisciplineStatusBadge(label = MarksRetakeBadgeLabel, isDanger = false)
    }
    return null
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
