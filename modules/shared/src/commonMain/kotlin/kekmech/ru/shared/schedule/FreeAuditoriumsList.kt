package kekmech.ru.shared.schedule

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kekmech.ru.feature_schedule_shared.FreeAuditoriumResult
import kekmech.ru.res_strings_cmp.Res
import kekmech.ru.res_strings_cmp.rooms_action_reset_filters
import kekmech.ru.res_strings_cmp.rooms_action_retry
import kekmech.ru.res_strings_cmp.rooms_badge_computer
import kekmech.ru.res_strings_cmp.rooms_badge_media
import kekmech.ru.res_strings_cmp.rooms_capacity_few
import kekmech.ru.res_strings_cmp.rooms_capacity_many
import kekmech.ru.res_strings_cmp.rooms_capacity_one
import kekmech.ru.res_strings_cmp.rooms_empty_buildings_subtitle
import kekmech.ru.res_strings_cmp.rooms_empty_buildings_title
import kekmech.ru.res_strings_cmp.rooms_empty_filtered_subtitle
import kekmech.ru.res_strings_cmp.rooms_empty_filtered_title
import kekmech.ru.res_strings_cmp.rooms_empty_no_free_subtitle
import kekmech.ru.res_strings_cmp.rooms_empty_no_free_title
import kekmech.ru.res_strings_cmp.rooms_empty_select_building_subtitle
import kekmech.ru.res_strings_cmp.rooms_empty_select_building_title
import kekmech.ru.res_strings_cmp.rooms_error_load_failed
import kekmech.ru.res_strings_cmp.rooms_error_title
import kekmech.ru.res_strings_cmp.rooms_free_all_day
import kekmech.ru.res_strings_cmp.rooms_free_count
import kekmech.ru.res_strings_cmp.rooms_free_until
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
private val CardCornerRadius = 12.dp
private val CardBorderWidth = 1.dp
private val CardContentPadding = 12.dp
private val CardInnerSpacing = 12.dp
private val BadgeCornerRadius = 8.dp
private val BadgeSize = 36.dp
private val BadgeIconSize = 20.dp
private val PillCornerRadius = 6.dp
private val PillHorizontalPadding = 8.dp
private val PillVerticalPadding = 2.dp
private val PillSpacing = 6.dp
private val BannerCornerRadius = 10.dp
private val BannerHorizontalPadding = 12.dp
private val BannerVerticalPadding = 8.dp
private val ActionIconSize = 20.dp
private val StateIconSize = 32.dp
private const val SkeletonCount = 4
private const val SkeletonLines = 2
private const val TabularNumerals = "tnum"
private const val ErrorBorderAlpha = 0.35f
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
    val isLoading = state.loadingBuildings || (state.loadingSlots && state.results.isEmpty())

    when {
        isLoading -> FreeAuditoriumsSkeleton(modifier = modifier)
        state.error != null && state.results.isEmpty() -> Box(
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
        state.results.isEmpty() -> Box(
            modifier = modifier,
            contentAlignment = Alignment.Center,
        ) {
            if (hasActiveFilters) {
                MpeiEmptyState(
                    title = stringResource(Res.string.rooms_empty_filtered_title),
                    subtitle = stringResource(Res.string.rooms_empty_filtered_subtitle),
                    actionLabel = stringResource(Res.string.rooms_action_reset_filters),
                    onAction = onResetFilters,
                    icon = {
                        Icon(
                            imageVector = MpeiIcons.Search,
                            contentDescription = null,
                            tint = palette.contentVariant,
                            modifier = Modifier.size(StateIconSize),
                        )
                    },
                )
            } else {
                MpeiEmptyState(
                    title = stringResource(Res.string.rooms_empty_no_free_title),
                    subtitle = stringResource(Res.string.rooms_empty_no_free_subtitle),
                    icon = {
                        Icon(
                            imageVector = MpeiIcons.Room,
                            contentDescription = null,
                            tint = palette.contentVariant,
                            modifier = Modifier.size(StateIconSize),
                        )
                    },
                )
            }
        }
        else -> FreeAuditoriumsList(
            results = state.results,
            errorBanner = state.error,
            onRetry = onRetry,
            onOpenAuditorium = onOpenAuditorium,
            modifier = modifier,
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
    results: List<FreeAuditoriumResult>,
    errorBanner: String?,
    onRetry: () -> Unit,
    onOpenAuditorium: (auditoriumOid: Long, name: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography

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
        if (errorBanner != null) {
            item(key = "error_banner") {
                InlineErrorBanner(
                    message = localizedRoomsError(errorBanner).orEmpty(),
                    onRetry = onRetry,
                )
            }
        }
        item(key = "results_count") {
            Text(
                text = stringResource(Res.string.rooms_free_count, results.size),
                style = typography.labelNormal.copy(fontFeatureSettings = TabularNumerals),
                color = palette.contentVariant,
            )
        }
        items(
            items = results,
            key = { result -> result.auditorium.oid },
        ) { result ->
            FreeAuditoriumCard(
                result = result,
                onClick = { onOpenAuditorium(result.auditorium.oid, result.auditorium.name) },
            )
        }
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
        border = BorderStroke(CardBorderWidth, palette.error.copy(alpha = ErrorBorderAlpha)),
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

@OptIn(ExperimentalLayoutApi::class)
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
        shape = RoundedCornerShape(CardCornerRadius),
        color = palette.surface,
        border = BorderStroke(CardBorderWidth, palette.outline),
        modifier = Modifier
            .fillMaxWidth()
            .semantics { role = Role.Button },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(CardContentPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(CardInnerSpacing),
        ) {
            Box(
                modifier = Modifier
                    .size(BadgeSize)
                    .background(
                        color = palette.surfacePlus2,
                        shape = RoundedCornerShape(BadgeCornerRadius),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = MpeiIcons.Room,
                    contentDescription = null,
                    tint = palette.primary,
                    modifier = Modifier.size(BadgeIconSize),
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(PillSpacing),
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
                Spacer(modifier = Modifier.height(2.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(PillSpacing),
                    verticalArrangement = Arrangement.spacedBy(PillSpacing),
                ) {
                    StatusBadge(
                        text = freeUntilLabel(result.freeUntil),
                        containerColor = palette.greenBgMarkColor,
                        contentColor = palette.greenMarkColor,
                        tabularNumerals = true,
                    )
                    if (auditorium.hasComputer) {
                        StatusBadge(
                            text = stringResource(Res.string.rooms_badge_computer),
                            containerColor = palette.primaryContainer,
                            contentColor = palette.onPrimaryContainer,
                            tabularNumerals = false,
                        )
                    }
                    if (auditorium.hasMedia) {
                        StatusBadge(
                            text = stringResource(Res.string.rooms_badge_media),
                            containerColor = palette.secondaryContainer,
                            contentColor = palette.onSecondaryContainer,
                            tabularNumerals = false,
                        )
                    }
                }
            }
            Icon(
                imageVector = MpeiIcons.ChevronRight,
                contentDescription = null,
                tint = palette.contentDisabled,
                modifier = Modifier.size(ActionIconSize),
            )
        }
    }
}

@Composable
private fun StatusBadge(
    text: String,
    containerColor: Color,
    contentColor: Color,
    tabularNumerals: Boolean,
) {
    val baseStyle = MpeixTheme.typography.labelNormal
    val textStyle = if (tabularNumerals) {
        baseStyle.copy(fontFeatureSettings = TabularNumerals)
    } else {
        baseStyle
    }

    Box(
        modifier = Modifier
            .background(
                color = containerColor,
                shape = RoundedCornerShape(PillCornerRadius),
            )
            .padding(
                horizontal = PillHorizontalPadding,
                vertical = PillVerticalPadding,
            ),
    ) {
        Text(
            text = text,
            style = textStyle,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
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

@Composable
private fun capacityLabel(capacity: Int): String {
    val mod100 = capacity % 100
    val mod10 = capacity % 10
    val resource = when {
        mod100 in 11..14 -> Res.string.rooms_capacity_many
        mod10 == 1 -> Res.string.rooms_capacity_one
        mod10 in 2..4 -> Res.string.rooms_capacity_few
        else -> Res.string.rooms_capacity_many
    }
    return stringResource(resource, capacity)
}
