@file:OptIn(ExperimentalMaterial3Api::class)

package kekmech.ru.shared.search

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kekmech.ru.feature_map_shared.MapMarker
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
import kekmech.ru.res_strings_cmp.search_title
import kekmech.ru.ui_icons.MpeiIcons
import kekmech.ru.ui_kit_topappbar.TopAppBar
import kekmech.ru.ui_shimmer.MpeiEmptyState
import kekmech.ru.ui_shimmer.MpeiErrorState
import kekmech.ru.ui_shimmer.MpeiSkeletonCard
import kekmech.ru.ui_theme.theme.MpeixTheme
import org.jetbrains.compose.resources.stringResource

internal val GlobalSearchScreenHorizontalPadding = 16.dp
internal val GlobalSearchListTopPadding = 8.dp
internal val GlobalSearchItemSpacing = 10.dp
internal val GlobalSearchCardCornerRadius = 12.dp
internal val GlobalSearchCardBorderWidth = 1.dp
internal val GlobalSearchActionIconSize = 20.dp
internal val GlobalSearchMinTouchTarget = 48.dp

private val SearchTopPadding = 12.dp
private val ChipsVerticalSpacing = 8.dp
private val ChipSpacing = 8.dp
private val ChipCornerRadius = 8.dp
private val EmptyIconSize = 32.dp
private const val MinNetworkQueryLength = 2
private const val SkeletonCount = 3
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
                        modifier = Modifier.sizeIn(
                            minWidth = GlobalSearchMinTouchTarget,
                            minHeight = GlobalSearchMinTouchTarget,
                        ),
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
                modifier = Modifier.padding(horizontal = GlobalSearchScreenHorizontalPadding),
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
                        message = localizedGlobalSearchError(state.error),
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
                else -> GlobalSearchResultsList(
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
        shape = RoundedCornerShape(GlobalSearchCardCornerRadius),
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
                modifier = Modifier.size(GlobalSearchActionIconSize),
            )
        },
        trailingIcon = if (query.isNotEmpty()) {
            {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier.size(GlobalSearchMinTouchTarget),
                ) {
                    Icon(
                        imageVector = MpeiIcons.Close,
                        contentDescription = stringResource(Res.string.search_action_clear),
                        tint = palette.contentVariant,
                        modifier = Modifier.size(GlobalSearchActionIconSize),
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
        contentPadding = PaddingValues(horizontal = GlobalSearchScreenHorizontalPadding),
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
                    borderWidth = GlobalSearchCardBorderWidth,
                    selectedBorderWidth = GlobalSearchCardBorderWidth,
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
                horizontal = GlobalSearchScreenHorizontalPadding,
                vertical = GlobalSearchListTopPadding,
            ),
        verticalArrangement = Arrangement.spacedBy(GlobalSearchItemSpacing),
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

@Composable
internal fun localizedGlobalSearchError(rawError: String?): String? = when (rawError) {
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
