package kekmech.ru.shared.schedule

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kekmech.ru.feature_schedule_shared.FreeAuditoriumResult
import kekmech.ru.feature_schedule_shared.OccupiedAuditoriumResult
import kekmech.ru.res_strings_cmp.Res
import kekmech.ru.res_strings_cmp.rooms_action_reset_filters
import kekmech.ru.res_strings_cmp.rooms_action_retry
import kekmech.ru.res_strings_cmp.rooms_all_count
import kekmech.ru.res_strings_cmp.rooms_empty_buildings_subtitle
import kekmech.ru.res_strings_cmp.rooms_empty_buildings_title
import kekmech.ru.res_strings_cmp.rooms_empty_filtered_subtitle
import kekmech.ru.res_strings_cmp.rooms_empty_filtered_title
import kekmech.ru.res_strings_cmp.rooms_empty_no_free_subtitle
import kekmech.ru.res_strings_cmp.rooms_empty_no_free_title
import kekmech.ru.res_strings_cmp.rooms_empty_no_occupied_subtitle
import kekmech.ru.res_strings_cmp.rooms_empty_no_occupied_title
import kekmech.ru.res_strings_cmp.rooms_empty_select_building_subtitle
import kekmech.ru.res_strings_cmp.rooms_empty_select_building_title
import kekmech.ru.res_strings_cmp.rooms_error_load_failed
import kekmech.ru.res_strings_cmp.rooms_error_title
import kekmech.ru.res_strings_cmp.rooms_free_all_day
import kekmech.ru.res_strings_cmp.rooms_free_count
import kekmech.ru.res_strings_cmp.rooms_free_until
import kekmech.ru.res_strings_cmp.rooms_occupied_count
import kekmech.ru.res_strings_cmp.rooms_section_free
import kekmech.ru.res_strings_cmp.rooms_section_occupied
import kekmech.ru.ui_icons.MpeiIcons
import kekmech.ru.ui_shimmer.MpeiEmptyState
import kekmech.ru.ui_shimmer.MpeiErrorState
import kekmech.ru.ui_shimmer.MpeiSkeletonCard
import kekmech.ru.ui_theme.theme.MpeixTheme
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.stringResource

private val ListHorizontalPadding = 16.dp
private val ListTopPadding = 8.dp
private val ListBottomPadding = 24.dp
private val CardSpacing = 10.dp
private val SectionTopSpacing = 6.dp
private val BannerCornerRadius = 10.dp
private val BannerHorizontalPadding = 12.dp
private val BannerVerticalPadding = 8.dp
private val StateIconSize = 32.dp
private val CardTextSpacing = 4.dp
private val BadgesTopSpacer = 2.dp
private const val SkeletonCount = 4
private const val SkeletonLines = 2
private const val ErrorBorderAlpha = 0.35f
private const val KeyErrorBanner = "error_banner"
private const val KeyResultsCount = "results_count"
private const val KeySectionFree = "section_free"
private const val KeySectionOccupied = "section_occupied"
private const val ContentTypeSectionHeader = "section_header"
private const val ContentTypeFreeCard = "free_card"
private const val ContentTypeOccupiedCard = "occupied_card"
// Domain error message returned by FreeAuditoriumsController.describeError (kept outside UI copy).
private const val ControllerErrorLoadFailed =
    "Не удалось загрузить данные. Проверьте подключение к интернету"

@Composable
internal fun FreeAuditoriumsContent(
    state: FreeAuditoriumsUiState,
    onOpenAuditorium: (auditoriumOid: Long, name: String) -> Unit,
    onRetry: () -> Unit,
    onResetFilters: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = MpeixTheme.palette
    val hasActiveFilters = state.query.isNotBlank() || state.requireComputer || state.requireMedia
    val isLoading = state.loadingBuildings ||
        (state.loadingSlots && state.results.isEmpty() && state.occupiedResults.isEmpty())
    val hasVisibleResults = when (state.occupancyFilter) {
        AuditoriumOccupancyFilter.FREE -> state.results.isNotEmpty()
        AuditoriumOccupancyFilter.OCCUPIED -> state.occupiedResults.isNotEmpty()
        AuditoriumOccupancyFilter.ALL -> state.results.isNotEmpty() || state.occupiedResults.isNotEmpty()
    }

    when {
        isLoading -> FreeAuditoriumsSkeleton(modifier = modifier)
        state.error != null && !hasVisibleResults -> Box(
            modifier = modifier,
            contentAlignment = Alignment.Center,
        ) {
            MpeiErrorState(
                title = stringResource(Res.string.rooms_error_title),
                message = localizedRoomsError(state.error),
                retryLabel = stringResource(Res.string.rooms_action_retry),
                onRetry = onRetry,
                icon = {
                    Icon(
                        imageVector = MpeiIcons.WifiOff,
                        contentDescription = null,
                        tint = palette.error,
                        modifier = Modifier.size(StateIconSize),
                    )
                },
            )
        }
        state.buildings.isEmpty() -> Box(
            modifier = modifier,
            contentAlignment = Alignment.Center,
        ) {
            MpeiEmptyState(
                title = stringResource(Res.string.rooms_empty_buildings_title),
                subtitle = stringResource(Res.string.rooms_empty_buildings_subtitle),
                actionLabel = stringResource(Res.string.rooms_action_retry),
                onAction = onRetry,
                icon = {
                    Icon(
                        imageVector = MpeiIcons.Building,
                        contentDescription = null,
                        tint = palette.contentVariant,
                        modifier = Modifier.size(StateIconSize),
                    )
                },
            )
        }
        state.selectedBuilding == null -> Box(
            modifier = modifier,
            contentAlignment = Alignment.Center,
        ) {
            MpeiEmptyState(
                title = stringResource(Res.string.rooms_empty_select_building_title),
                subtitle = stringResource(Res.string.rooms_empty_select_building_subtitle),
                icon = {
                    Icon(
                        imageVector = MpeiIcons.Building,
                        contentDescription = null,
                        tint = palette.contentVariant,
                        modifier = Modifier.size(StateIconSize),
                    )
                },
            )
        }
        !hasVisibleResults -> AuditoriumsEmptyState(
            occupancyFilter = state.occupancyFilter,
            hasActiveFilters = hasActiveFilters,
            onResetFilters = onResetFilters,
            modifier = modifier,
        )
        else -> FreeAuditoriumsList(
            state = state,
            onRetry = onRetry,
            onOpenAuditorium = onOpenAuditorium,
            modifier = modifier,
        )
    }
}

@Composable
private fun AuditoriumsEmptyState(
    occupancyFilter: AuditoriumOccupancyFilter,
    hasActiveFilters: Boolean,
    onResetFilters: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = MpeixTheme.palette
    val (titleRes, subtitleRes, iconVector) = when {
        hasActiveFilters -> Triple(
            Res.string.rooms_empty_filtered_title,
            Res.string.rooms_empty_filtered_subtitle,
            MpeiIcons.Search,
        )
        occupancyFilter == AuditoriumOccupancyFilter.OCCUPIED -> Triple(
            Res.string.rooms_empty_no_occupied_title,
            Res.string.rooms_empty_no_occupied_subtitle,
            MpeiIcons.Room,
        )
        occupancyFilter == AuditoriumOccupancyFilter.FREE -> Triple(
            Res.string.rooms_empty_no_free_title,
            Res.string.rooms_empty_no_free_subtitle,
            MpeiIcons.Room,
        )
        else -> Triple(
            Res.string.rooms_empty_filtered_title,
            Res.string.rooms_empty_filtered_subtitle,
            MpeiIcons.Room,
        )
    }

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        MpeiEmptyState(
            title = stringResource(titleRes),
            subtitle = stringResource(subtitleRes),
            actionLabel = if (hasActiveFilters) stringResource(Res.string.rooms_action_reset_filters) else null,
            onAction = if (hasActiveFilters) onResetFilters else null,
            icon = {
                Icon(
                    imageVector = iconVector,
                    contentDescription = null,
                    tint = palette.contentVariant,
                    modifier = Modifier.size(StateIconSize),
                )
            },
        )
    }
}

@Composable
private fun FreeAuditoriumsSkeleton(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(
            horizontal = ListHorizontalPadding,
            vertical = ListTopPadding,
        ),
        verticalArrangement = Arrangement.spacedBy(CardSpacing),
    ) {
        repeat(SkeletonCount) {
            MpeiSkeletonCard(lines = SkeletonLines)
        }
    }
}

@Composable
private fun FreeAuditoriumsList(
    state: FreeAuditoriumsUiState,
    onRetry: () -> Unit,
    onOpenAuditorium: (auditoriumOid: Long, name: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography
    val countText = when (state.occupancyFilter) {
        AuditoriumOccupancyFilter.FREE -> stringResource(Res.string.rooms_free_count, state.results.size)
        AuditoriumOccupancyFilter.OCCUPIED ->
            stringResource(Res.string.rooms_occupied_count, state.occupiedResults.size)
        AuditoriumOccupancyFilter.ALL ->
            stringResource(Res.string.rooms_all_count, state.freeCount, state.occupiedCount)
    }
    val freeSectionTitle = stringResource(Res.string.rooms_section_free)
    val occupiedSectionTitle = stringResource(Res.string.rooms_section_occupied)
    val errorMessage = localizedRoomsError(state.error)

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(
            start = ListHorizontalPadding,
            end = ListHorizontalPadding,
            top = ListTopPadding,
            bottom = ListBottomPadding,
        ),
        verticalArrangement = Arrangement.spacedBy(CardSpacing),
    ) {
        if (errorMessage != null) {
            item(key = KeyErrorBanner) {
                InlineErrorBanner(message = errorMessage, onRetry = onRetry)
            }
        }
        item(key = KeyResultsCount) {
            Text(
                text = countText,
                style = typography.labelNormal.copy(fontFeatureSettings = RoomTabularNumerals),
                color = palette.contentVariant,
            )
        }
        when (state.occupancyFilter) {
            AuditoriumOccupancyFilter.FREE -> freeAuditoriumItems(state.results, onOpenAuditorium)
            AuditoriumOccupancyFilter.OCCUPIED -> occupiedAuditoriumItems(state.occupiedResults, onOpenAuditorium)
            AuditoriumOccupancyFilter.ALL -> {
                if (state.results.isNotEmpty()) {
                    item(key = KeySectionFree, contentType = ContentTypeSectionHeader) {
                        Text(
                            text = freeSectionTitle,
                            style = typography.labelBig,
                            color = palette.contentVariant,
                        )
                    }
                    freeAuditoriumItems(state.results, onOpenAuditorium)
                }
                if (state.occupiedResults.isNotEmpty()) {
                    item(key = KeySectionOccupied, contentType = ContentTypeSectionHeader) {
                        Text(
                            text = occupiedSectionTitle,
                            style = typography.labelBig,
                            color = palette.contentVariant,
                            modifier = if (state.results.isNotEmpty()) {
                                Modifier.padding(top = SectionTopSpacing)
                            } else {
                                Modifier
                            },
                        )
                    }
                    occupiedAuditoriumItems(state.occupiedResults, onOpenAuditorium)
                }
            }
        }
    }
}

private fun LazyListScope.freeAuditoriumItems(
    results: List<FreeAuditoriumResult>,
    onOpenAuditorium: (auditoriumOid: Long, name: String) -> Unit,
) {
    items(
        items = results,
        key = { result -> "free_${result.auditorium.oid}" },
        contentType = { ContentTypeFreeCard },
    ) { result ->
        FreeAuditoriumCard(
            result = result,
            onClick = { onOpenAuditorium(result.auditorium.oid, result.auditorium.name) },
        )
    }
}

private fun LazyListScope.occupiedAuditoriumItems(
    results: List<OccupiedAuditoriumResult>,
    onOpenAuditorium: (auditoriumOid: Long, name: String) -> Unit,
) {
    items(
        items = results,
        key = { result -> "occupied_${result.auditorium.oid}" },
        contentType = { ContentTypeOccupiedCard },
    ) { result ->
        OccupiedAuditoriumCard(
            result = result,
            onClick = { onOpenAuditorium(result.auditorium.oid, result.auditorium.name) },
        )
    }
}

@Composable
private fun InlineErrorBanner(
    message: String,
    onRetry: () -> Unit,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography

    Surface(
        onClick = onRetry,
        shape = RoundedCornerShape(BannerCornerRadius),
        color = palette.errorContainer,
        border = BorderStroke(RoomCardBorderWidth, palette.error.copy(alpha = ErrorBorderAlpha)),
        modifier = Modifier
            .fillMaxWidth()
            .semantics { role = Role.Button },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = BannerHorizontalPadding, vertical = BannerVerticalPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(CardSpacing),
        ) {
            Text(
                text = message,
                style = typography.labelNormal,
                color = palette.onErrorContainer,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = stringResource(Res.string.rooms_action_retry),
                style = typography.labelBig,
                color = palette.onErrorContainer,
            )
        }
    }
}

@Composable
private fun FreeAuditoriumCard(
    result: FreeAuditoriumResult,
    onClick: () -> Unit,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography
    val auditorium = result.auditorium
    val title = auditorium.name.ifBlank { auditorium.number }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(RoomCardCornerRadius),
        color = palette.surface,
        border = BorderStroke(RoomCardBorderWidth, palette.outline),
        modifier = Modifier
            .fillMaxWidth()
            .semantics { role = Role.Button },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(RoomCardContentPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(RoomCardInnerSpacing),
        ) {
            RoomIconBadge(containerColor = palette.surfacePlus2, iconTint = palette.primary)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(CardTextSpacing),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(RoomPillSpacing),
                ) {
                    Text(
                        text = title,
                        style = typography.paragraphBigAccent,
                        color = palette.content,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (auditorium.capacity > 0) {
                        StatusBadge(
                            text = capacityLabel(auditorium.capacity),
                            containerColor = palette.surfacePlus2,
                            contentColor = palette.contentVariant,
                            tabularNumerals = true,
                        )
                    }
                }
                if (auditorium.type.isNotBlank()) {
                    Text(
                        text = auditorium.type,
                        style = typography.paragraphNormal,
                        color = palette.contentVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(modifier = Modifier.height(BadgesTopSpacer))
                EquipmentBadgesRow(
                    hasComputer = auditorium.hasComputer,
                    hasMedia = auditorium.hasMedia,
                    leading = {
                        StatusBadge(
                            text = freeUntilLabel(result.freeUntil),
                            containerColor = palette.greenBgMarkColor,
                            contentColor = palette.greenMarkColor,
                            tabularNumerals = true,
                        )
                    },
                )
            }
            Icon(
                imageVector = MpeiIcons.ChevronRight,
                contentDescription = null,
                tint = palette.contentDisabled,
                modifier = Modifier.size(RoomActionIconSize),
            )
        }
    }
}

@Composable
private fun localizedRoomsError(rawError: String?): String? = when (rawError) {
    null -> null
    ControllerErrorLoadFailed -> stringResource(Res.string.rooms_error_load_failed)
    else -> rawError
}

@Composable
private fun freeUntilLabel(freeUntil: LocalTime?): String =
    if (freeUntil != null) {
        stringResource(Res.string.rooms_free_until, formatTime(freeUntil))
    } else {
        stringResource(Res.string.rooms_free_all_day)
    }
