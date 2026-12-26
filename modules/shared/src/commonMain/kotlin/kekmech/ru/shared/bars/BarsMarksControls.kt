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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kekmech.ru.feature_bars_shared.DisciplineTargetForecast
import kekmech.ru.feature_bars_shared.TargetGradeEstimate
import kekmech.ru.feature_bars_shared.TargetGradeOutcome
import kekmech.ru.feature_bars_shared.formatMark
import kekmech.ru.feature_bars_shared.formatScore
import kekmech.ru.lib_bars_parser.BarsMark
import kekmech.ru.lib_bars_parser.BarsRating
import kekmech.ru.res_strings_cmp.Res
import kekmech.ru.res_strings_cmp.blks_action_notes
import kekmech.ru.res_strings_cmp.blks_action_schedule
import kekmech.ru.res_strings_cmp.blks_badge_debt
import kekmech.ru.res_strings_cmp.blks_badge_nd
import kekmech.ru.res_strings_cmp.blks_badge_retake
import kekmech.ru.res_strings_cmp.blks_cd_collapse_details
import kekmech.ru.res_strings_cmp.blks_cd_expand_details
import kekmech.ru.res_strings_cmp.blks_forecast_achieved
import kekmech.ru.res_strings_cmp.blks_forecast_max
import kekmech.ru.res_strings_cmp.blks_forecast_summary
import kekmech.ru.res_strings_cmp.blks_forecast_title
import kekmech.ru.res_strings_cmp.blks_marks_cd_clear_search
import kekmech.ru.res_strings_cmp.blks_marks_filter_debts
import kekmech.ru.res_strings_cmp.blks_marks_filter_order
import kekmech.ru.res_strings_cmp.blks_marks_filter_score
import kekmech.ru.res_strings_cmp.blks_marks_search_placeholder
import kekmech.ru.res_strings_cmp.blks_rating_title
import kekmech.ru.res_strings_cmp.blks_state_collapsed
import kekmech.ru.res_strings_cmp.blks_state_expanded
import kekmech.ru.ui_icons.MpeiIcons
import kekmech.ru.ui_shimmer.MpeiEmptyState
import kekmech.ru.ui_theme.theme.MpeixTheme
import org.jetbrains.compose.resources.stringResource

private val ControlsScreenPadding = 16.dp
private val ControlsBorderWidth = 1.dp
private val ControlsCardRadius = 12.dp
private val ControlsChipRadius = 8.dp
private val ControlsChipSpacing = 8.dp
private val ControlsSearchRadius = 12.dp
private val ControlsSearchIconSize = 18.dp
private val ControlsMinTouch = 48.dp
private val ControlsEmptyIconSize = 36.dp
private val ControlsPillMaxWidth = 132.dp
private val ControlsForecastPadding = 10.dp
private val ControlsBadgeRadius = 6.dp
private val ControlsActionIconSize = 16.dp
private val ControlsHeaderIconSize = 16.dp
private val ControlsChevronSize = 20.dp

private const val ControlsOledChipBorderAlpha = 0.5f
private const val ControlsBadgeBorderAlpha = 0.35f
private const val ControlsPassTargetThreshold = 3f
private const val ControlsTabularNumerals = "tnum"
private const val ControlsExpandDurationMs = 180
private const val ControlsChevronExpanded = 90f

internal enum class MarksFilterMode {
    ORDER,
    BY_SCORE,
    DEBTS,
}

internal enum class MarksStatusKind(val isDanger: Boolean) {
    ND(isDanger = true),
    DEBT(isDanger = true),
    RETAKE(isDanger = false),
}

@Composable
internal fun MarksRatingHeaderCard(
    rating: BarsRating,
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography
    val valueStyle = typography.numericSmall.copy(fontFeatureSettings = ControlsTabularNumerals)
    val keyRatingValue = remember(rating.items) { rating.items.firstOrNull { it.raw.isNotBlank() }?.raw?.trim() }
    val expandLabel = stringResource(if (expanded) Res.string.blks_cd_collapse_details else Res.string.blks_cd_expand_details)
    val stateLabel = stringResource(if (expanded) Res.string.blks_state_expanded else Res.string.blks_state_collapsed)
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) ControlsChevronExpanded else 0f,
        animationSpec = tween(durationMillis = ControlsExpandDurationMs),
        label = "ratingChevronRotation",
    )

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(ControlsCardRadius),
        color = palette.surface,
        border = BorderStroke(ControlsBorderWidth, palette.outline),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Column(modifier = Modifier.fillMaxWidth().animateContentSize(tween(ControlsExpandDurationMs))) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = ControlsMinTouch)
                    .clickable(role = Role.Button, onClickLabel = expandLabel, onClick = onToggle)
                    .semantics { stateDescription = stateLabel }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(MpeiIcons.Bars, null, Modifier.size(ControlsHeaderIconSize), palette.contentVariant)
                Text(
                    text = stringResource(Res.string.blks_rating_title),
                    style = typography.paragraphNormalAccent,
                    color = palette.content,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (!expanded && keyRatingValue != null) {
                    Text(keyRatingValue, style = valueStyle, color = palette.content, maxLines = 1, softWrap = false)
                }
                Icon(MpeiIcons.ChevronRight, null, Modifier.size(ControlsChevronSize).rotate(chevronRotation), palette.contentVariant)
            }
            if (expanded) {
                HorizontalDivider(thickness = ControlsBorderWidth, color = palette.outline)
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    rating.items.forEachIndexed { index, item ->
                        if (index > 0) HorizontalDivider(thickness = ControlsBorderWidth, color = palette.outline)
                        Row(
                            modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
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
                            Text(item.raw, style = valueStyle, color = palette.content, maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun MarksControlsSection(
    showSearch: Boolean,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    filterMode: MarksFilterMode,
    onFilterModeChange: (MarksFilterMode) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(ControlsChipSpacing)) {
        if (showSearch) {
            MarksSearchField(
                query = searchQuery,
                onQueryChange = onSearchQueryChange,
                modifier = Modifier.padding(horizontal = ControlsScreenPadding),
            )
        }
        MarksFilterChipRow(selected = filterMode, onSelect = onFilterModeChange)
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
        shape = RoundedCornerShape(ControlsSearchRadius),
        textStyle = typography.paragraphNormal.copy(color = palette.content),
        placeholder = {
            Text(
                text = stringResource(Res.string.blks_marks_search_placeholder),
                style = typography.paragraphNormal,
                color = palette.contentDisabled,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        leadingIcon = { Icon(MpeiIcons.Search, null, Modifier.size(ControlsSearchIconSize), palette.contentVariant) },
        trailingIcon = if (query.isNotEmpty()) {
            {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier.sizeIn(minWidth = ControlsMinTouch, minHeight = ControlsMinTouch),
                ) {
                    Icon(
                        imageVector = MpeiIcons.Close,
                        contentDescription = stringResource(Res.string.blks_marks_cd_clear_search),
                        modifier = Modifier.size(ControlsSearchIconSize),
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
    val container = if (palette.isOled) palette.surface else palette.surfacePlus1
    return OutlinedTextFieldDefaults.colors(
        focusedTextColor = palette.content,
        unfocusedTextColor = palette.content,
        focusedContainerColor = container,
        unfocusedContainerColor = container,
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
        contentPadding = PaddingValues(horizontal = ControlsScreenPadding),
        horizontalArrangement = Arrangement.spacedBy(ControlsChipSpacing),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items(items = MarksFilterMode.entries, key = { it.name }) { mode ->
            val isSelected = mode == selected
            FilterChip(
                selected = isSelected,
                onClick = { onSelect(mode) },
                label = { Text(text = mode.displayLabel(), style = typography.labelBig, maxLines = 1) },
                shape = RoundedCornerShape(ControlsChipRadius),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = isSelected,
                    borderColor = palette.outline,
                    selectedBorderColor = if (palette.isOled) palette.primary.copy(alpha = ControlsOledChipBorderAlpha) else palette.primaryContainer,
                    borderWidth = ControlsBorderWidth,
                    selectedBorderWidth = ControlsBorderWidth,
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
private fun MarksFilterMode.displayLabel(): String = when (this) {
    MarksFilterMode.ORDER -> stringResource(Res.string.blks_marks_filter_order)
    MarksFilterMode.BY_SCORE -> stringResource(Res.string.blks_marks_filter_score)
    MarksFilterMode.DEBTS -> stringResource(Res.string.blks_marks_filter_debts)
}

@Composable
internal fun MarksEmptyState(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
) {
    MpeiEmptyState(
        title = title,
        subtitle = subtitle,
        modifier = modifier,
        icon = { Icon(MpeiIcons.Bars, null, Modifier.size(ControlsEmptyIconSize), MpeixTheme.palette.contentVariant) },
    )
}

@Composable
internal fun MarksScoreSummaryTile(
    label: String,
    mark: BarsMark?,
    colors: MarksPillColors,
    modifier: Modifier = Modifier,
) {
    val typography = MpeixTheme.typography
    Column(
        modifier = modifier
            .background(color = colors.background, shape = RoundedCornerShape(ControlsChipRadius))
            .padding(10.dp)
            .semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(label, style = typography.labelNormal, color = colors.foreground, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(
            text = formatMark(mark),
            style = typography.numericNormal.copy(fontFeatureSettings = ControlsTabularNumerals),
            color = colors.foreground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
internal fun MarksPill(
    text: String,
    colors: MarksPillColors,
    modifier: Modifier = Modifier,
) {
    val textStyle = MpeixTheme.typography.numericSmall.copy(fontFeatureSettings = ControlsTabularNumerals)
    Box(
        modifier = modifier
            .widthIn(max = ControlsPillMaxWidth)
            .background(color = colors.background, shape = RoundedCornerShape(ControlsChipRadius))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = textStyle, color = colors.foreground, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
internal fun MarksStatusChip(kind: MarksStatusKind) {
    val palette = MpeixTheme.palette
    val foreground = if (kind.isDanger) palette.redMarkColor else palette.yellowMarkColor
    val background = if (kind.isDanger) palette.redBgMarkColor else palette.yellowBgMarkColor
    val label = when (kind) {
        MarksStatusKind.ND -> stringResource(Res.string.blks_badge_nd)
        MarksStatusKind.DEBT -> stringResource(Res.string.blks_badge_debt)
        MarksStatusKind.RETAKE -> stringResource(Res.string.blks_badge_retake)
    }
    Surface(
        modifier = Modifier.padding(top = 2.dp),
        shape = RoundedCornerShape(ControlsBadgeRadius),
        color = background,
        border = BorderStroke(ControlsBorderWidth, foreground.copy(alpha = ControlsBadgeBorderAlpha)),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Text(
            text = label,
            style = MpeixTheme.typography.labelMini,
            color = foreground,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
}

@Composable
internal fun DisciplineActionChipsRow(
    teacherName: String?,
    disciplineName: String?,
    onOpenTeacherSchedule: (String) -> Unit,
    onOpenDisciplineNotes: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (teacherName == null && disciplineName == null) return
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(ControlsChipSpacing),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (teacherName != null) {
            DisciplineActionChip(
                label = stringResource(Res.string.blks_action_schedule),
                icon = MpeiIcons.Calendar,
                onClick = { onOpenTeacherSchedule(teacherName) },
                modifier = Modifier.weight(1f),
            )
        }
        if (disciplineName != null) {
            DisciplineActionChip(
                label = stringResource(Res.string.blks_action_notes),
                icon = MpeiIcons.Note,
                onClick = { onOpenDisciplineNotes(disciplineName) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun DisciplineActionChip(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography
    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = ControlsMinTouch),
        shape = RoundedCornerShape(ControlsChipRadius),
        color = if (palette.isOled) palette.surface else palette.surfacePlus1,
        contentColor = palette.content,
        border = BorderStroke(ControlsBorderWidth, palette.outline),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, null, Modifier.size(ControlsActionIconSize), palette.primary)
            Text(label, style = typography.labelBig, color = palette.content, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
internal fun TargetGradeCard(
    forecast: DisciplineTargetForecast,
    modifier: Modifier = Modifier,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography
    val numericStyle = typography.labelNormal.copy(fontFeatureSettings = ControlsTabularNumerals)
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(ControlsChipRadius),
        color = if (palette.isOled) palette.surface else palette.surfacePlus1,
        border = BorderStroke(ControlsBorderWidth, cardOutlineColor(palette)),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(ControlsForecastPadding),
            verticalArrangement = Arrangement.spacedBy(ControlsChipSpacing),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ControlsChipSpacing),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(Res.string.blks_forecast_title),
                    style = typography.labelBig,
                    color = palette.content,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = stringResource(
                        Res.string.blks_forecast_summary,
                        formatScore(forecast.weightedCurrentScore),
                        "${forecast.remainingWeightPercent}%",
                    ),
                    style = numericStyle,
                    color = palette.contentVariant,
                    maxLines = 1,
                    softWrap = false,
                )
            }
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ControlsChipSpacing),
                verticalArrangement = Arrangement.spacedBy(ControlsChipSpacing),
            ) {
                forecast.estimates.forEach { estimate -> TargetEstimateChip(estimate = estimate) }
            }
        }
    }
}

@Composable
private fun TargetEstimateChip(estimate: TargetGradeEstimate) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography
    val (foreground, background, borderColor) = when (estimate.outcome) {
        TargetGradeOutcome.Achieved -> Triple(palette.greenMarkColor, palette.greenBgMarkColor, palette.greenMarkColor.copy(alpha = ControlsBadgeBorderAlpha))
        is TargetGradeOutcome.Reachable -> Triple(palette.content, palette.surfacePlus2, palette.outline)
        is TargetGradeOutcome.Unreachable -> if (estimate.targetScore <= ControlsPassTargetThreshold) {
            Triple(palette.redMarkColor, palette.redBgMarkColor, palette.redMarkColor.copy(alpha = ControlsBadgeBorderAlpha))
        } else {
            Triple(palette.contentVariant, palette.surfacePlus1, palette.outline)
        }
    }
    val outcomeText = when (val outcome = estimate.outcome) {
        TargetGradeOutcome.Achieved -> stringResource(Res.string.blks_forecast_achieved)
        is TargetGradeOutcome.Reachable -> "≥ ${formatScore(outcome.requiredAverage)}"
        is TargetGradeOutcome.Unreachable -> stringResource(Res.string.blks_forecast_max, formatScore(outcome.maxPossible))
    }
    Surface(
        shape = RoundedCornerShape(ControlsChipRadius),
        color = background,
        border = BorderStroke(ControlsBorderWidth, borderColor),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = Modifier.semantics(mergeDescendants = true) {},
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = estimate.label,
                style = typography.numericSmall.copy(fontFeatureSettings = ControlsTabularNumerals),
                color = foreground,
                maxLines = 1,
                softWrap = false,
            )
            Text(
                text = outcomeText,
                style = typography.labelNormal.copy(fontFeatureSettings = ControlsTabularNumerals),
                color = foreground,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}
