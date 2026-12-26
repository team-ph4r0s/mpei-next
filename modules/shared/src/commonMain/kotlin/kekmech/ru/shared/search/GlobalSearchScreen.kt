@file:OptIn(ExperimentalMaterial3Api::class)

package kekmech.ru.shared.search

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kekmech.ru.feature_map_shared.MapMarker
import kekmech.ru.feature_map_shared.MarkerType
import kekmech.ru.feature_notes_shared.Note
import kekmech.ru.feature_notes_shared.NotesController
import kekmech.ru.feature_schedule_shared.ScheduleType
import kekmech.ru.feature_schedule_shared.SearchResult
import kekmech.ru.feature_schedule_shared.SelectedSchedule
import kekmech.ru.res_strings_cmp.Res
import kekmech.ru.res_strings_cmp.search_action_back
import kekmech.ru.res_strings_cmp.search_action_clear
import kekmech.ru.res_strings_cmp.search_action_retry
import kekmech.ru.res_strings_cmp.search_category_all
import kekmech.ru.res_strings_cmp.search_category_campus
import kekmech.ru.res_strings_cmp.search_category_groups
import kekmech.ru.res_strings_cmp.search_category_notes
import kekmech.ru.res_strings_cmp.search_category_teachers
import kekmech.ru.res_strings_cmp.search_empty_campus_subtitle
import kekmech.ru.res_strings_cmp.search_empty_campus_title
import kekmech.ru.res_strings_cmp.search_empty_initial_subtitle
import kekmech.ru.res_strings_cmp.search_empty_initial_title
import kekmech.ru.res_strings_cmp.search_empty_no_results_subtitle
import kekmech.ru.res_strings_cmp.search_empty_no_results_title
import kekmech.ru.res_strings_cmp.search_empty_notes_subtitle
import kekmech.ru.res_strings_cmp.search_empty_notes_title
import kekmech.ru.res_strings_cmp.search_empty_too_short_subtitle
import kekmech.ru.res_strings_cmp.search_empty_too_short_title
import kekmech.ru.res_strings_cmp.search_error_load_failed
import kekmech.ru.res_strings_cmp.search_error_not_found
import kekmech.ru.res_strings_cmp.search_error_title
import kekmech.ru.res_strings_cmp.search_field_placeholder
import kekmech.ru.res_strings_cmp.search_inline_error_title
import kekmech.ru.res_strings_cmp.search_marker_building
import kekmech.ru.res_strings_cmp.search_marker_food
import kekmech.ru.res_strings_cmp.search_marker_hostel
import kekmech.ru.res_strings_cmp.search_marker_structure
import kekmech.ru.res_strings_cmp.search_result_group
import kekmech.ru.res_strings_cmp.search_result_note
import kekmech.ru.res_strings_cmp.search_result_teacher
import kekmech.ru.res_strings_cmp.search_select_schedule_cd
import kekmech.ru.res_strings_cmp.search_title
import kekmech.ru.shared.schedule.dayTitle
import kekmech.ru.shared.schedule.formatTime
import kekmech.ru.ui_icons.MpeiIcons
import kekmech.ru.ui_kit_topappbar.TopAppBar
import kekmech.ru.ui_shimmer.MpeiEmptyState
import kekmech.ru.ui_shimmer.MpeiErrorState
import kekmech.ru.ui_shimmer.MpeiSkeletonCard
import kekmech.ru.ui_theme.theme.MpeixTheme
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private val ScreenHorizontalPadding = 16.dp
private val SearchTopPadding = 12.dp
private val ChipsVerticalSpacing = 8.dp
private val ChipSpacing = 8.dp
private val ChipCornerRadius = 8.dp
private val ListTopPadding = 8.dp
private val ListBottomPadding = 24.dp
private val ItemSpacing = 10.dp
private val SectionTopPadding = 6.dp
private val CardCornerRadius = 12.dp
private val CardBorderWidth = 1.dp
private val CardContentPadding = 12.dp
private val CardInnerSpacing = 12.dp
private val BadgeSize = 36.dp
private val BadgeCornerRadius = 8.dp
private val BadgeIconSize = 20.dp
private val CountBadgeCornerRadius = 8.dp
private val CountBadgeHorizontalPadding = 8.dp
private val CountBadgeVerticalPadding = 2.dp
private val HeaderSpacing = 8.dp
private val ActionIconSize = 20.dp
private val EmptyIconSize = 32.dp
private val MinTouchTarget = 48.dp
private const val MinNetworkQueryLength = 2
private const val SkeletonCount = 3
private const val InlineSkeletonCount = 2
private const val NotePreviewMaxLines = 2
// Domain error messages returned by GlobalSearchController.describeError (kept outside UI copy).
private const val ControllerErrorNotFound = "Расписание не найдено"
private const val ControllerErrorLoadFailed =
    "Не удалось загрузить данные. Проверьте подключение к интернету"

/**
 * Global search across groups, teachers, campus places, and personal notes.
 * Adapts to Light, Soft Dark, and OLED palettes via [MpeixTheme.palette].
 */
@Composable
public fun GlobalSearchScreen(
    controller: GlobalSearchController,
    onSelectSchedule: (SelectedSchedule) -> Unit,
    onPreviewSchedule: (SelectedSchedule) -> Unit,
    onSelectMarker: (MapMarker) -> Unit,
    onOpenNotes: () -> Unit,
    onBack: () -> Unit,
) {
    val state by controller.state.collectAsState()
    val palette = MpeixTheme.palette

    LaunchedEffect(controller) {
        controller.start()
    }

    val trimmedQuery = state.query.trim()
    val isNetworkCategory = state.category == SearchCategory.ALL ||
        state.category == SearchCategory.GROUPS ||
        state.category == SearchCategory.TEACHERS
    val showGroups = (state.category == SearchCategory.ALL || state.category == SearchCategory.GROUPS) &&
        state.groups.isNotEmpty()
    val showTeachers = (state.category == SearchCategory.ALL || state.category == SearchCategory.TEACHERS) &&
        state.teachers.isNotEmpty()
    val showCampus = (state.category == SearchCategory.ALL || state.category == SearchCategory.CAMPUS) &&
        state.campus.isNotEmpty()
    val showNotes = (state.category == SearchCategory.ALL || state.category == SearchCategory.NOTES) &&
        state.notes.isNotEmpty()
    val hasAnyVisible = showGroups || showTeachers || showCampus || showNotes

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .safeDrawingPadding(),
        containerColor = palette.background,
        contentColor = palette.content,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = stringResource(Res.string.search_title),
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.sizeIn(minWidth = MinTouchTarget, minHeight = MinTouchTarget),
                    ) {
                        Icon(
                            imageVector = MpeiIcons.Back,
                            contentDescription = stringResource(Res.string.search_action_back),
                            tint = palette.content,
                        )
                    }
                },
                windowInsets = WindowInsets(0, 0, 0, 0),
                showDivider = true,
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            Spacer(modifier = Modifier.height(SearchTopPadding))
            GlobalSearchField(
                query = state.query,
                onQueryChange = controller::onQueryChange,
                onSubmit = {
                    if (trimmedQuery.length >= MinNetworkQueryLength) {
                        controller.retry()
                    }
                },
                modifier = Modifier.padding(horizontal = ScreenHorizontalPadding),
            )
            Spacer(modifier = Modifier.height(ChipsVerticalSpacing))
            SearchCategoryChips(
                selected = state.category,
                onSelect = controller::onCategoryChange,
            )
            when {
                state.loading && isNetworkCategory && !hasAnyVisible -> SearchSkeletonList()
                state.error != null && isNetworkCategory && !hasAnyVisible -> Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    MpeiErrorState(
                        title = stringResource(Res.string.search_error_title),
                        message = localizedSearchError(state.error),
                        retryLabel = stringResource(Res.string.search_action_retry),
                        onRetry = controller::retry,
                        icon = {
                            Icon(
                                imageVector = MpeiIcons.WifiOff,
                                contentDescription = null,
                                tint = palette.error,
                                modifier = Modifier.size(EmptyIconSize),
                            )
                        },
                    )
                }
                !hasAnyVisible && !state.loading -> SearchEmptyView(
                    category = state.category,
                    trimmedQuery = trimmedQuery,
                    onClearQuery = { controller.onQueryChange("") },
                    onRetry = controller::retry,
                )
                else -> SearchResultsList(
                    state = state,
                    isNetworkCategory = isNetworkCategory,
                    showGroups = showGroups,
                    showTeachers = showTeachers,
                    showCampus = showCampus,
                    showNotes = showNotes,
                    onPreviewSchedule = onPreviewSchedule,
                    onSelectSchedule = onSelectSchedule,
                    onSelectMarker = onSelectMarker,
                    onOpenNotes = onOpenNotes,
                    onRetry = controller::retry,
                )
            }
        }
    }
}

@Composable
private fun GlobalSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    onSubmit: () -> Unit,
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
        shape = RoundedCornerShape(CardCornerRadius),
        textStyle = typography.paragraphNormal.copy(color = palette.content),
        placeholder = {
            Text(
                text = stringResource(Res.string.search_field_placeholder),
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
                tint = palette.contentVariant,
                modifier = Modifier.size(ActionIconSize),
            )
        },
        trailingIcon = if (query.isNotEmpty()) {
            {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier.size(MinTouchTarget),
                ) {
                    Icon(
                        imageVector = MpeiIcons.Close,
                        contentDescription = stringResource(Res.string.search_action_clear),
                        tint = palette.contentVariant,
                        modifier = Modifier.size(ActionIconSize),
                    )
                }
            }
        } else {
            null
        },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(
            onSearch = {
                focusManager.clearFocus()
                onSubmit()
            },
        ),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = palette.content,
            unfocusedTextColor = palette.content,
            focusedContainerColor = palette.surface,
            unfocusedContainerColor = palette.surface,
            cursorColor = palette.primary,
            focusedBorderColor = palette.primary,
            unfocusedBorderColor = palette.outline,
            focusedLeadingIconColor = palette.primary,
            unfocusedLeadingIconColor = palette.contentVariant,
            focusedTrailingIconColor = palette.contentVariant,
            unfocusedTrailingIconColor = palette.contentVariant,
        ),
    )
}

@Composable
private fun SearchCategoryChips(
    selected: SearchCategory,
    onSelect: (SearchCategory) -> Unit,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography

    LazyRow(
        contentPadding = PaddingValues(horizontal = ScreenHorizontalPadding),
        horizontalArrangement = Arrangement.spacedBy(ChipSpacing),
    ) {
        items(SearchCategory.entries) { category ->
            val isSelected = category == selected
            FilterChip(
                selected = isSelected,
                onClick = { onSelect(category) },
                label = {
                    Text(
                        text = category.label(),
                        style = typography.labelBig,
                        maxLines = 1,
                    )
                },
                shape = RoundedCornerShape(ChipCornerRadius),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = isSelected,
                    borderColor = palette.outline,
                    selectedBorderColor = palette.primaryContainer,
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
private fun SearchSkeletonList() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                horizontal = ScreenHorizontalPadding,
                vertical = ListTopPadding,
            ),
        verticalArrangement = Arrangement.spacedBy(ItemSpacing),
    ) {
        repeat(SkeletonCount) {
            MpeiSkeletonCard(lines = 2)
        }
    }
}

@Composable
private fun SearchEmptyView(
    category: SearchCategory,
    trimmedQuery: String,
    onClearQuery: () -> Unit,
    onRetry: () -> Unit,
) {
    val palette = MpeixTheme.palette

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        when {
            trimmedQuery.isEmpty() && category == SearchCategory.NOTES -> MpeiEmptyState(
                title = stringResource(Res.string.search_empty_notes_title),
                subtitle = stringResource(Res.string.search_empty_notes_subtitle),
                icon = {
                    Icon(
                        imageVector = MpeiIcons.Note,
                        contentDescription = null,
                        tint = palette.contentVariant,
                        modifier = Modifier.size(EmptyIconSize),
                    )
                },
            )
            trimmedQuery.isEmpty() && category == SearchCategory.CAMPUS -> MpeiEmptyState(
                title = stringResource(Res.string.search_empty_campus_title),
                subtitle = stringResource(Res.string.search_empty_campus_subtitle),
                actionLabel = stringResource(Res.string.search_action_retry),
                onAction = onRetry,
                icon = {
                    Icon(
                        imageVector = MpeiIcons.Location,
                        contentDescription = null,
                        tint = palette.contentVariant,
                        modifier = Modifier.size(EmptyIconSize),
                    )
                },
            )
            trimmedQuery.isEmpty() -> MpeiEmptyState(
                title = stringResource(Res.string.search_empty_initial_title),
                subtitle = stringResource(Res.string.search_empty_initial_subtitle, MinNetworkQueryLength),
                icon = {
                    Icon(
                        imageVector = MpeiIcons.Search,
                        contentDescription = null,
                        tint = palette.contentVariant,
                        modifier = Modifier.size(EmptyIconSize),
                    )
                },
            )
            trimmedQuery.length < MinNetworkQueryLength &&
                (category == SearchCategory.GROUPS || category == SearchCategory.TEACHERS) -> MpeiEmptyState(
                title = stringResource(Res.string.search_empty_too_short_title),
                subtitle = stringResource(Res.string.search_empty_too_short_subtitle, MinNetworkQueryLength),
                icon = {
                    Icon(
                        imageVector = MpeiIcons.Search,
                        contentDescription = null,
                        tint = palette.contentVariant,
                        modifier = Modifier.size(EmptyIconSize),
                    )
                },
            )
            else -> MpeiEmptyState(
                title = stringResource(Res.string.search_empty_no_results_title),
                subtitle = stringResource(Res.string.search_empty_no_results_subtitle, trimmedQuery),
                actionLabel = stringResource(Res.string.search_action_clear),
                onAction = onClearQuery,
                icon = {
                    Icon(
                        imageVector = MpeiIcons.Search,
                        contentDescription = null,
                        tint = palette.contentVariant,
                        modifier = Modifier.size(EmptyIconSize),
                    )
                },
            )
        }
    }
}

@Suppress("LongParameterList")
@Composable
private fun SearchResultsList(
    state: GlobalSearchUiState,
    isNetworkCategory: Boolean,
    showGroups: Boolean,
    showTeachers: Boolean,
    showCampus: Boolean,
    showNotes: Boolean,
    onPreviewSchedule: (SelectedSchedule) -> Unit,
    onSelectSchedule: (SelectedSchedule) -> Unit,
    onSelectMarker: (MapMarker) -> Unit,
    onOpenNotes: () -> Unit,
    onRetry: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = ScreenHorizontalPadding,
            end = ScreenHorizontalPadding,
            top = ListTopPadding,
            bottom = ListBottomPadding,
        ),
        verticalArrangement = Arrangement.spacedBy(ItemSpacing),
    ) {
        var hasSectionBefore = false

        if (isNetworkCategory && state.loading) {
            repeat(InlineSkeletonCount) { index ->
                item(key = "inline_skeleton_$index") {
                    MpeiSkeletonCard(lines = 2)
                }
            }
            hasSectionBefore = true
        } else if (isNetworkCategory && state.error != null) {
            item(key = "inline_error") {
                MpeiErrorState(
                    title = stringResource(Res.string.search_inline_error_title),
                    message = localizedSearchError(state.error),
                    retryLabel = stringResource(Res.string.search_action_retry),
                    onRetry = onRetry,
                )
            }
            hasSectionBefore = true
        }

        if (showGroups) {
            scheduleSection(
                sectionKey = "groups",
                titleRes = Res.string.search_category_groups,
                results = state.groups,
                addTopSpacing = hasSectionBefore,
                onPreviewSchedule = onPreviewSchedule,
                onSelectSchedule = onSelectSchedule,
            )
            hasSectionBefore = true
        }
        if (showTeachers) {
            scheduleSection(
                sectionKey = "teachers",
                titleRes = Res.string.search_category_teachers,
                results = state.teachers,
                addTopSpacing = hasSectionBefore,
                onPreviewSchedule = onPreviewSchedule,
                onSelectSchedule = onSelectSchedule,
            )
            hasSectionBefore = true
        }
        if (showCampus) {
            campusSection(
                markers = state.campus,
                addTopSpacing = hasSectionBefore,
                onSelectMarker = onSelectMarker,
            )
            hasSectionBefore = true
        }
        if (showNotes) {
            notesSection(
                notes = state.notes,
                addTopSpacing = hasSectionBefore,
                onOpenNotes = onOpenNotes,
            )
        }
    }
}

private fun LazyListScope.scheduleSection(
    sectionKey: String,
    titleRes: StringResource,
    results: List<SearchResult>,
    addTopSpacing: Boolean,
    onPreviewSchedule: (SelectedSchedule) -> Unit,
    onSelectSchedule: (SelectedSchedule) -> Unit,
) {
    item(key = "header_$sectionKey") {
        SearchSectionHeader(
            title = stringResource(titleRes),
            count = results.size,
            modifier = if (addTopSpacing) Modifier.padding(top = SectionTopPadding) else Modifier,
        )
    }
    itemsIndexed(
        items = results,
        key = { index, item -> "${sectionKey}_${item.type.name}_${item.id}_$index" },
    ) { _, result ->
        val selected = SelectedSchedule(type = result.type, name = result.name)
        ScheduleResultCard(
            result = result,
            onPreview = { onPreviewSchedule(selected) },
            onSelect = { onSelectSchedule(selected) },
        )
    }
}

private fun LazyListScope.campusSection(
    markers: List<MapMarker>,
    addTopSpacing: Boolean,
    onSelectMarker: (MapMarker) -> Unit,
) {
    item(key = "header_campus") {
        SearchSectionHeader(
            title = stringResource(Res.string.search_category_campus),
            count = markers.size,
            modifier = if (addTopSpacing) Modifier.padding(top = SectionTopPadding) else Modifier,
        )
    }
    itemsIndexed(
        items = markers,
        key = { index, marker -> "marker_${marker.uid}_$index" },
    ) { _, marker ->
        CampusMarkerCard(
            marker = marker,
            onClick = { onSelectMarker(marker) },
        )
    }
}

private fun LazyListScope.notesSection(
    notes: List<Note>,
    addTopSpacing: Boolean,
    onOpenNotes: () -> Unit,
) {
    item(key = "header_notes") {
        SearchSectionHeader(
            title = stringResource(Res.string.search_category_notes),
            count = notes.size,
            modifier = if (addTopSpacing) Modifier.padding(top = SectionTopPadding) else Modifier,
        )
    }
    itemsIndexed(
        items = notes,
        key = { index, note -> "note_${note.id ?: "unsaved"}_$index" },
    ) { _, note ->
        NoteResultCard(
            note = note,
            onClick = onOpenNotes,
        )
    }
}

@Composable
private fun SearchSectionHeader(
    title: String,
    count: Int,
    modifier: Modifier = Modifier,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(HeaderSpacing),
    ) {
        Text(
            text = title,
            style = typography.labelNormal,
            color = palette.contentVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(CountBadgeCornerRadius))
                .background(palette.surfacePlus2)
                .border(BorderStroke(CardBorderWidth, palette.outline), RoundedCornerShape(CountBadgeCornerRadius))
                .padding(horizontal = CountBadgeHorizontalPadding, vertical = CountBadgeVerticalPadding),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = count.toString(),
                style = typography.numericSmall,
                color = palette.contentVariant,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun ScheduleResultCard(
    result: SearchResult,
    onPreview: () -> Unit,
    onSelect: () -> Unit,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography
    val isGroup = result.type == ScheduleType.GROUP
    val icon = if (isGroup) MpeiIcons.Group else MpeiIcons.Person
    val fallbackSubtitle = stringResource(
        if (isGroup) Res.string.search_result_group else Res.string.search_result_teacher,
    )
    val subtitle = result.description.ifBlank { fallbackSubtitle }

    SearchResultCardShell(
        icon = icon,
        iconContentDescription = fallbackSubtitle,
        onClick = onPreview,
        endPadding = 4.dp,
        trailing = {
            IconButton(
                onClick = onSelect,
                modifier = Modifier.size(MinTouchTarget),
            ) {
                Icon(
                    imageVector = MpeiIcons.Check,
                    contentDescription = stringResource(Res.string.search_select_schedule_cd, result.name),
                    tint = palette.primary,
                    modifier = Modifier.size(ActionIconSize),
                )
            }
        },
    ) {
        Text(
            text = result.name,
            style = typography.paragraphBigAccent,
            color = palette.content,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = subtitle,
            style = typography.labelNormal,
            color = palette.contentVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun CampusMarkerCard(
    marker: MapMarker,
    onClick: () -> Unit,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography
    val icon = when (marker.type) {
        MarkerType.BUILDING, MarkerType.HOSTEL, MarkerType.STRUCTURE -> MpeiIcons.Building
        MarkerType.FOOD, MarkerType.OTHER, MarkerType.UNDEFINED -> MpeiIcons.Location
    }
    val typeLabel = markerTypeLabel(marker.type)
    val subtitle = listOf(typeLabel, marker.address)
        .filter { it.isNotBlank() }
        .joinToString(" · ")

    SearchResultCardShell(
        icon = icon,
        iconContentDescription = typeLabel,
        onClick = onClick,
    ) {
        Text(
            text = marker.name,
            style = typography.paragraphNormalAccent,
            color = palette.content,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (subtitle.isNotBlank()) {
            Text(
                text = subtitle,
                style = typography.labelNormal,
                color = palette.contentVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun NoteResultCard(
    note: Note,
    onClick: () -> Unit,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography

    SearchResultCardShell(
        icon = MpeiIcons.Note,
        iconContentDescription = stringResource(Res.string.search_result_note),
        onClick = onClick,
    ) {
        Text(
            text = "${dayTitle(note.dateTime.date)} · ${formatTime(note.dateTime.time)}",
            style = typography.numericSmall,
            color = palette.contentVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = note.classesName,
            style = typography.paragraphNormalAccent,
            color = palette.content,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = NotesController.preview(note),
            style = typography.paragraphNormal,
            color = palette.contentVariant,
            maxLines = NotePreviewMaxLines,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SearchResultCardShell(
    icon: ImageVector,
    iconContentDescription: String,
    onClick: () -> Unit,
    endPadding: Dp = CardContentPadding,
    trailing: @Composable () -> Unit = {
        Icon(
            imageVector = MpeiIcons.ChevronRight,
            contentDescription = null,
            tint = MpeixTheme.palette.contentVariant,
            modifier = Modifier.size(ActionIconSize),
        )
    },
    content: @Composable ColumnScope.() -> Unit,
) {
    val palette = MpeixTheme.palette
    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .semantics { role = Role.Button },
        shape = RoundedCornerShape(CardCornerRadius),
        color = palette.surface,
        contentColor = palette.content,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        border = BorderStroke(CardBorderWidth, palette.outline),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = CardContentPadding,
                    top = CardContentPadding,
                    bottom = CardContentPadding,
                    end = endPadding,
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(CardInnerSpacing),
        ) {
            ResultIconBadge(
                icon = icon,
                contentDescription = iconContentDescription,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
                content = content,
            )
            trailing()
        }
    }
}

@Composable
private fun ResultIconBadge(
    icon: ImageVector,
    contentDescription: String,
) {
    val palette = MpeixTheme.palette
    Box(
        modifier = Modifier
            .size(BadgeSize)
            .clip(RoundedCornerShape(BadgeCornerRadius))
            .background(palette.surfacePlus2),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = palette.contentVariant,
            modifier = Modifier.size(BadgeIconSize),
        )
    }
}

@Composable
private fun localizedSearchError(rawError: String?): String? = when (rawError) {
    null -> null
    ControllerErrorNotFound -> stringResource(Res.string.search_error_not_found)
    ControllerErrorLoadFailed -> stringResource(Res.string.search_error_load_failed)
    else -> rawError
}

@Composable
private fun SearchCategory.label(): String = stringResource(
    when (this) {
        SearchCategory.ALL -> Res.string.search_category_all
        SearchCategory.GROUPS -> Res.string.search_category_groups
        SearchCategory.TEACHERS -> Res.string.search_category_teachers
        SearchCategory.CAMPUS -> Res.string.search_category_campus
        SearchCategory.NOTES -> Res.string.search_category_notes
    },
)

@Composable
private fun markerTypeLabel(type: MarkerType): String = stringResource(
    when (type) {
        MarkerType.FOOD -> Res.string.search_marker_food
        MarkerType.BUILDING -> Res.string.search_marker_building
        MarkerType.HOSTEL -> Res.string.search_marker_hostel
        MarkerType.STRUCTURE -> Res.string.search_marker_structure
        MarkerType.OTHER, MarkerType.UNDEFINED -> Res.string.search_category_campus
    },
)
