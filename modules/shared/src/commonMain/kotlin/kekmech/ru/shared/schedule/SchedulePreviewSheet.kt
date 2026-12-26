@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalTime::class)

package kekmech.ru.shared.schedule

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kekmech.ru.ext_datetime.moscowDate
import kekmech.ru.feature_schedule_shared.FavoriteSchedules
import kekmech.ru.feature_schedule_shared.LoadedWeek
import kekmech.ru.feature_schedule_shared.ScheduleType
import kekmech.ru.feature_schedule_shared.SelectedSchedule
import kekmech.ru.feature_schedule_shared.Week
import kekmech.ru.feature_schedule_shared.WeekLoader
import kekmech.ru.feature_schedule_shared.WeekOfSemester
import kekmech.ru.res_strings_cmp.Res
import kekmech.ru.res_strings_cmp.cdet_preview_add_favorite
import kekmech.ru.res_strings_cmp.cdet_preview_cd_close
import kekmech.ru.res_strings_cmp.cdet_preview_cd_next_week
import kekmech.ru.res_strings_cmp.cdet_preview_cd_prev_week
import kekmech.ru.res_strings_cmp.cdet_preview_empty_day_subtitle
import kekmech.ru.res_strings_cmp.cdet_preview_empty_day_title
import kekmech.ru.res_strings_cmp.cdet_preview_empty_week_subtitle
import kekmech.ru.res_strings_cmp.cdet_preview_empty_week_title
import kekmech.ru.res_strings_cmp.cdet_preview_error_generic
import kekmech.ru.res_strings_cmp.cdet_preview_error_not_found
import kekmech.ru.res_strings_cmp.cdet_preview_error_title
import kekmech.ru.res_strings_cmp.cdet_preview_in_favorites
import kekmech.ru.res_strings_cmp.cdet_preview_offline_banner
import kekmech.ru.res_strings_cmp.cdet_preview_retry
import kekmech.ru.res_strings_cmp.cdet_preview_set_primary
import kekmech.ru.res_strings_cmp.cdet_preview_week_current
import kekmech.ru.res_strings_cmp.cdet_preview_week_non_studying
import kekmech.ru.res_strings_cmp.cdet_preview_week_offset
import kekmech.ru.res_strings_cmp.cdet_preview_week_plus
import kekmech.ru.res_strings_cmp.cdet_preview_week_studying
import kekmech.ru.res_strings_cmp.cdet_section_group_single
import kekmech.ru.res_strings_cmp.cdet_section_lecturer_single
import kekmech.ru.shared.ClassCard
import kekmech.ru.ui_icons.MpeiIcons
import kekmech.ru.ui_kit_buttons.MpeiPrimaryButton
import kekmech.ru.ui_kit_buttons.MpeiSecondaryButton
import kekmech.ru.ui_kit_topappbar.TopAppBar
import kekmech.ru.ui_shimmer.MpeiEmptyState
import kekmech.ru.ui_shimmer.MpeiErrorState
import kekmech.ru.ui_shimmer.MpeiSkeletonCard
import kekmech.ru.ui_theme.theme.MpeixTheme
import kotlinx.coroutines.CancellationException
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource
import kotlin.time.ExperimentalTime

private val SheetCornerRadius = 20.dp
private val ScreenHorizontalPadding = 16.dp
private val HeaderVerticalPadding = 12.dp
private val FooterVerticalPadding = 12.dp
private val ActionButtonSpacing = 8.dp
private val CardSpacing = 8.dp
private val ListVerticalPadding = 12.dp
private val SkeletonCount = 3
private val SkeletonLines = 3
private val BorderWidth = 1.dp
private val BadgeSize = 36.dp
private val BadgeCornerRadius = 8.dp
private val BadgeIconSize = 20.dp
private val BannerCornerRadius = 10.dp
private val BannerIconSize = 18.dp
private val StateIconSize = 28.dp
private val TouchTargetSize = 48.dp
private val ActionIconSize = 20.dp
private const val FlipRotationDegrees = 180f
private const val OfflineBorderAlpha = 0.35f

@Immutable
private sealed interface PreviewLoadState {
    data object Loading : PreviewLoadState
    data class Ready(val loaded: LoadedWeek) : PreviewLoadState
    data class Error(val message: String?) : PreviewLoadState
}

/**
 * Non-destructive modal bottom sheet preview for a group or teacher schedule.
 *
 * Only reads weeks via [weekLoader] and never overwrites the active schedule in cache.
 * Favorite toggling is delegated to [onToggleFavorite] (to avoid double-toggling), after which
 * the sheet re-reads [favorites] to reflect the updated membership.
 */
@Composable
public fun SchedulePreviewSheet(
    selected: SelectedSchedule,
    weekLoader: WeekLoader,
    favorites: FavoriteSchedules,
    onSetPrimary: (SelectedSchedule) -> Unit,
    onToggleFavorite: (SelectedSchedule) -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = MpeixTheme.palette
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var isFavorite by remember(selected, favorites) {
        mutableStateOf(favorites.contains(selected))
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = SheetCornerRadius, topEnd = SheetCornerRadius),
        containerColor = palette.surface,
        contentColor = palette.content,
        tonalElevation = 0.dp,
        scrimColor = BottomSheetDefaults.ScrimColor,
        dragHandle = { BottomSheetDefaults.DragHandle(color = palette.outline) },
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding(),
        ) {
            PreviewSheetHeader(
                selected = selected,
                onDismiss = onDismiss,
            )
            HorizontalDivider(thickness = BorderWidth, color = palette.outline)
            PreviewWeekContent(
                selected = selected,
                weekLoader = weekLoader,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false),
            )
            PreviewActionFooter(
                isFavorite = isFavorite,
                backgroundColor = palette.surface,
                onSetPrimary = { onSetPrimary(selected) },
                onToggleFavorite = {
                    onToggleFavorite(selected)
                    isFavorite = favorites.contains(selected)
                },
            )
        }
    }
}

/**
 * Non-destructive full-screen route preview for a group or teacher schedule.
 *
 * Only reads weeks via [weekLoader] and never overwrites the active schedule in cache.
 * Favorite toggling updates [favorites] directly via [FavoriteSchedules.toggle].
 */
@Composable
public fun SchedulePreviewRouteScreen(
    selected: SelectedSchedule,
    weekLoader: WeekLoader,
    favorites: FavoriteSchedules,
    onSetPrimary: (SelectedSchedule) -> Unit,
    onBack: () -> Unit,
) {
    val palette = MpeixTheme.palette
    var isFavorite by remember(selected, favorites) {
        mutableStateOf(favorites.contains(selected))
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .safeDrawingPadding(),
        containerColor = palette.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = selected.name,
                subtitle = scheduleTypeLabel(selected.type),
                navigationIcon = { BackIconButton(onBack) },
                windowInsets = WindowInsets(0, 0, 0, 0),
                showDivider = true,
            )
        },
        bottomBar = {
            PreviewActionFooter(
                isFavorite = isFavorite,
                backgroundColor = palette.background,
                onSetPrimary = { onSetPrimary(selected) },
                onToggleFavorite = {
                    isFavorite = favorites.toggle(selected)
                },
            )
        },
    ) { innerPadding ->
        PreviewWeekContent(
            selected = selected,
            weekLoader = weekLoader,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        )
    }
}

@Composable
private fun PreviewSheetHeader(
    selected: SelectedSchedule,
    onDismiss: () -> Unit,
) {
    val palette = MpeixTheme.palette
    val typeIcon = when (selected.type) {
        ScheduleType.GROUP -> MpeiIcons.Group
        ScheduleType.PERSON -> MpeiIcons.Person
    }
    val typeLabel = scheduleTypeLabel(selected.type)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = ScreenHorizontalPadding,
                end = 4.dp,
                top = 4.dp,
                bottom = HeaderVerticalPadding,
            ),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(BadgeSize)
                .clip(RoundedCornerShape(BadgeCornerRadius))
                .background(palette.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = typeIcon,
                contentDescription = typeLabel,
                tint = palette.onPrimaryContainer,
                modifier = Modifier.size(BadgeIconSize),
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = selected.name,
                style = MpeixTheme.typography.header4,
                color = palette.content,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = typeLabel,
                style = MpeixTheme.typography.labelNormal,
                color = palette.contentVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        IconButton(
            onClick = onDismiss,
            modifier = Modifier.size(TouchTargetSize),
        ) {
            Icon(
                imageVector = MpeiIcons.Close,
                contentDescription = stringResource(Res.string.cdet_preview_cd_close),
                tint = palette.contentVariant,
                modifier = Modifier.size(ActionIconSize),
            )
        }
    }
}

@Composable
private fun PreviewWeekContent(
    selected: SelectedSchedule,
    weekLoader: WeekLoader,
    modifier: Modifier = Modifier,
) {
    var weekOffset by remember(selected) { mutableIntStateOf(0) }
    var reloadTrigger by remember(selected) { mutableIntStateOf(0) }
    var loadState by remember(selected) { mutableStateOf<PreviewLoadState>(PreviewLoadState.Loading) }
    val today = remember { moscowDate() }

    LaunchedEffect(selected, weekLoader, weekOffset, reloadTrigger) {
        loadState = PreviewLoadState.Loading
        loadState = try {
            PreviewLoadState.Ready(weekLoader.load(selected, weekOffset))
        } catch (e: CancellationException) {
            throw e
        } catch (@Suppress("TooGenericExceptionCaught") e: Exception) {
            PreviewLoadState.Error(e.message)
        }
    }

    val loadedWeek = (loadState as? PreviewLoadState.Ready)?.loaded
    val activeWeek = loadedWeek?.schedule?.weeks?.firstOrNull()

    Column(modifier = modifier) {
        WeekNavigationRow(
            label = weekLabel(week = activeWeek, weekOffset = weekOffset),
            onPrevious = { weekOffset -= 1 },
            onNext = { weekOffset += 1 },
        )
        if (loadedWeek?.offline == true) {
            OfflineNoticeBanner(
                modifier = Modifier.padding(
                    horizontal = ScreenHorizontalPadding,
                    vertical = 4.dp,
                ),
            )
        }
        when (val current = loadState) {
            PreviewLoadState.Loading -> PreviewLoadingContent()
            is PreviewLoadState.Error -> PreviewErrorContent(
                message = current.message,
                onRetry = { reloadTrigger += 1 },
            )
            is PreviewLoadState.Ready -> PreviewReadyWeekContent(
                week = activeWeek,
                today = today,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false),
            )
        }
    }
}

@Composable
private fun WeekNavigationRow(
    label: String,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
) {
    val palette = MpeixTheme.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        IconButton(
            onClick = onPrevious,
            modifier = Modifier.size(TouchTargetSize),
        ) {
            Icon(
                imageVector = MpeiIcons.ChevronRight,
                contentDescription = stringResource(Res.string.cdet_preview_cd_prev_week),
                tint = palette.content,
                modifier = Modifier
                    .size(ActionIconSize)
                    .rotate(FlipRotationDegrees),
            )
        }
        Text(
            text = label,
            style = MpeixTheme.typography.paragraphNormalAccent,
            color = palette.content,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 8.dp),
        )
        IconButton(
            onClick = onNext,
            modifier = Modifier.size(TouchTargetSize),
        ) {
            Icon(
                imageVector = MpeiIcons.ChevronRight,
                contentDescription = stringResource(Res.string.cdet_preview_cd_next_week),
                tint = palette.content,
                modifier = Modifier.size(ActionIconSize),
            )
        }
    }
}

@Composable
private fun OfflineNoticeBanner(modifier: Modifier = Modifier) {
    val palette = MpeixTheme.palette
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(BannerCornerRadius),
        color = palette.yellowBgMarkColor,
        contentColor = palette.content,
        border = BorderStroke(BorderWidth, palette.yellowMarkColor.copy(alpha = OfflineBorderAlpha)),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = MpeiIcons.WifiOff,
                contentDescription = null,
                tint = palette.yellowMarkColor,
                modifier = Modifier.size(BannerIconSize),
            )
            Text(
                text = stringResource(Res.string.cdet_preview_offline_banner),
                style = MpeixTheme.typography.labelNormal,
                color = palette.content,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun PreviewLoadingContent() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                horizontal = ScreenHorizontalPadding,
                vertical = ListVerticalPadding,
            ),
        verticalArrangement = Arrangement.spacedBy(CardSpacing),
    ) {
        repeat(SkeletonCount) {
            MpeiSkeletonCard(lines = SkeletonLines)
        }
    }
}

@Composable
private fun PreviewErrorContent(
    message: String?,
    onRetry: () -> Unit,
) {
    val palette = MpeixTheme.palette
    MpeiErrorState(
        title = stringResource(Res.string.cdet_preview_error_title),
        message = formatPreviewErrorMessage(message),
        retryLabel = stringResource(Res.string.cdet_preview_retry),
        onRetry = onRetry,
        icon = {
            Icon(
                imageVector = MpeiIcons.Error,
                contentDescription = null,
                tint = palette.error,
                modifier = Modifier.size(StateIconSize),
            )
        },
    )
}

@Composable
private fun PreviewReadyWeekContent(
    week: Week?,
    today: LocalDate,
    modifier: Modifier = Modifier,
) {
    val palette = MpeixTheme.palette
    if (week == null || week.days.isEmpty()) {
        MpeiEmptyState(
            title = stringResource(Res.string.cdet_preview_empty_week_title),
            subtitle = stringResource(Res.string.cdet_preview_empty_week_subtitle),
            icon = {
                Icon(
                    imageVector = MpeiIcons.Calendar,
                    contentDescription = null,
                    tint = palette.contentVariant,
                    modifier = Modifier.size(StateIconSize),
                )
            },
            modifier = modifier,
        )
        return
    }

    var selectedDayIndex by remember(week.firstDayOfWeek) {
        mutableIntStateOf(initialDayIndex(week, today))
    }
    val day = week.days.getOrNull(selectedDayIndex) ?: week.days.first()

    Column(modifier = modifier) {
        DaySelector(
            week = week,
            today = today,
            selected = selectedDayIndex,
            onSelect = { selectedDayIndex = it },
        )
        Spacer(modifier = Modifier.height(4.dp))
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false),
            contentPadding = PaddingValues(
                start = ScreenHorizontalPadding,
                end = ScreenHorizontalPadding,
                top = 8.dp,
                bottom = ListVerticalPadding,
            ),
            verticalArrangement = Arrangement.spacedBy(CardSpacing),
        ) {
            item(key = "day_title_${day.date}") {
                Text(
                    text = dayTitle(day.date),
                    style = MpeixTheme.typography.paragraphBigAccent,
                    color = palette.content,
                )
            }
            if (day.classes.isEmpty()) {
                item(key = "empty_day_${day.date}") {
                    MpeiEmptyState(
                        title = stringResource(Res.string.cdet_preview_empty_day_title),
                        subtitle = stringResource(Res.string.cdet_preview_empty_day_subtitle),
                        icon = {
                            Icon(
                                imageVector = MpeiIcons.Calendar,
                                contentDescription = null,
                                tint = palette.contentVariant,
                                modifier = Modifier.size(StateIconSize),
                            )
                        },
                    )
                }
            } else {
                items(day.classes) { classes ->
                    ClassCard(
                        classes = classes,
                        note = null,
                        highlighted = false,
                        onClick = null,
                    )
                }
            }
        }
    }
}

@Composable
private fun PreviewActionFooter(
    isFavorite: Boolean,
    backgroundColor: Color,
    onSetPrimary: () -> Unit,
    onToggleFavorite: () -> Unit,
) {
    val palette = MpeixTheme.palette
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(backgroundColor),
    ) {
        HorizontalDivider(thickness = BorderWidth, color = palette.outline)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = ScreenHorizontalPadding,
                    vertical = FooterVerticalPadding,
                ),
            verticalArrangement = Arrangement.spacedBy(ActionButtonSpacing),
        ) {
            MpeiPrimaryButton(
                text = stringResource(Res.string.cdet_preview_set_primary),
                onClick = onSetPrimary,
                modifier = Modifier.fillMaxWidth(),
                leadingIcon = {
                    Icon(
                        imageVector = MpeiIcons.Check,
                        contentDescription = null,
                    )
                },
            )
            MpeiSecondaryButton(
                text = stringResource(
                    if (isFavorite) Res.string.cdet_preview_in_favorites else Res.string.cdet_preview_add_favorite,
                ),
                onClick = onToggleFavorite,
                modifier = Modifier.fillMaxWidth(),
                leadingIcon = {
                    Icon(
                        imageVector = if (isFavorite) MpeiIcons.Check else MpeiIcons.Bookmark,
                        contentDescription = null,
                        tint = if (isFavorite) palette.primary else palette.content,
                    )
                },
            )
        }
    }
}

@Composable
private fun scheduleTypeLabel(type: ScheduleType): String = when (type) {
    ScheduleType.GROUP -> stringResource(Res.string.cdet_section_group_single)
    ScheduleType.PERSON -> stringResource(Res.string.cdet_section_lecturer_single)
}

@Composable
private fun formatPreviewErrorMessage(rawMessage: String?): String {
    val normalized = rawMessage?.trim().orEmpty()
    return if (normalized.contains("not found", ignoreCase = true)) {
        stringResource(Res.string.cdet_preview_error_not_found)
    } else {
        stringResource(Res.string.cdet_preview_error_generic)
    }
}

@Composable
private fun weekLabel(week: Week?, weekOffset: Int): String {
    if (week == null) {
        return when {
            weekOffset == 0 -> stringResource(Res.string.cdet_preview_week_current)
            weekOffset > 0 -> stringResource(Res.string.cdet_preview_week_plus, weekOffset)
            else -> stringResource(Res.string.cdet_preview_week_offset, weekOffset)
        }
    }
    return when (val number = week.weekOfSemester) {
        is WeekOfSemester.Studying -> stringResource(Res.string.cdet_preview_week_studying, number.num)
        WeekOfSemester.NonStudying -> stringResource(Res.string.cdet_preview_week_non_studying)
    }
}
