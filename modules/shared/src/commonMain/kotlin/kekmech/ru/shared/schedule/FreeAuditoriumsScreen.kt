@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalTime::class)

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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kekmech.ru.ext_datetime.moscowDate
import kekmech.ru.feature_schedule_shared.Building
import kekmech.ru.feature_schedule_shared.FreeAuditoriumResult
import kekmech.ru.feature_schedule_shared.FreeAuditoriumsCalculator
import kekmech.ru.feature_schedule_shared.TimeSlot
import kekmech.ru.ui_icons.MpeiIcons
import kekmech.ru.ui_kit_segmented.SegmentedControl
import kekmech.ru.ui_kit_topappbar.TopAppBar
import kekmech.ru.ui_shimmer.MpeiEmptyState
import kekmech.ru.ui_shimmer.MpeiErrorState
import kekmech.ru.ui_shimmer.MpeiSkeletonCard
import kekmech.ru.ui_theme.theme.MpeixTheme
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.plus
import kotlin.time.ExperimentalTime

private val ScreenHorizontalPadding = 16.dp
private val ControlsTopPadding = 10.dp
private val ControlsSpacing = 6.dp
private val ChipSpacing = 8.dp
private val ChipCornerRadius = 8.dp
private val ChipCheckIconSize = 16.dp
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
private val MinTouchTarget = 48.dp
private const val SkeletonCount = 4
private const val SkeletonLines = 2
private const val TabularNumerals = "tnum"
private const val ErrorBorderAlpha = 0.35f
private const val ScreenTitle = "Свободные аудитории"
private const val TodayLabel = "Сегодня"
private const val TomorrowLabel = "Завтра"
private const val SearchPlaceholder = "Номер или тип аудитории"
private const val ComputerFilterLabel = "Компьютеры"
private const val MediaFilterLabel = "Проектор/медиа"
private const val ComputerBadgeLabel = "ПК"
private const val MediaBadgeLabel = "Медиа"

/**
 * Finder screen displaying free MPEI auditoriums for a selected building, date, and lesson slot,
 * with instant search and equipment filters.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalTime::class)
@Composable
public fun FreeAuditoriumsScreen(
    controller: FreeAuditoriumsController,
    onOpenAuditorium: (auditoriumOid: Long, name: String) -> Unit,
    onBack: () -> Unit,
) {
    val state by controller.state.collectAsState()
    val palette = MpeixTheme.palette
    val today = remember { moscowDate() }
    val tomorrow = remember(today) { today.plus(1, DateTimeUnit.DAY) }

    LaunchedEffect(controller) {
        controller.start()
    }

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
                title = ScreenTitle,
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.sizeIn(minWidth = MinTouchTarget, minHeight = MinTouchTarget),
                    ) {
                        Icon(
                            imageVector = MpeiIcons.Back,
                            contentDescription = "Назад",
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
            FreeAuditoriumsControls(
                state = state,
                today = today,
                tomorrow = tomorrow,
                onSelectBuilding = controller::selectBuilding,
                onSelectDate = controller::selectDate,
                onSelectSlot = controller::selectSlot,
                onQueryChange = controller::onQueryChange,
                onToggleComputer = controller::toggleComputerFilter,
                onToggleMedia = controller::toggleMediaFilter,
            )
            FreeAuditoriumsContent(
                state = state,
                onOpenAuditorium = onOpenAuditorium,
                onRetry = controller::retry,
                onResetFilters = {
                    if (state.query.isNotEmpty()) controller.onQueryChange("")
                    if (state.requireComputer) controller.toggleComputerFilter()
                    if (state.requireMedia) controller.toggleMediaFilter()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            )
        }
    }
}

@Composable
private fun FreeAuditoriumsControls(
    state: FreeAuditoriumsUiState,
    today: LocalDate,
    tomorrow: LocalDate,
    onSelectBuilding: (Building) -> Unit,
    onSelectDate: (LocalDate) -> Unit,
    onSelectSlot: (TimeSlot) -> Unit,
    onQueryChange: (String) -> Unit,
    onToggleComputer: () -> Unit,
    onToggleMedia: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = ControlsTopPadding),
        verticalArrangement = Arrangement.spacedBy(ControlsSpacing),
    ) {
        if (state.buildings.isNotEmpty()) {
            BuildingPickerRow(
                buildings = state.buildings,
                selectedBuildingOid = state.selectedBuilding?.oid,
                onSelectBuilding = onSelectBuilding,
            )
        }
        SegmentedControl(
            options = listOf(today, tomorrow),
            selected = state.selectedDate,
            onSelect = onSelectDate,
            label = { date -> if (date == today) TodayLabel else TomorrowLabel },
            modifier = Modifier.padding(horizontal = ScreenHorizontalPadding),
        )
        SlotPickerRow(
            selectedSlot = state.selectedSlot,
            onSelectSlot = onSelectSlot,
        )
        AuditoriumSearchField(
            query = state.query,
            onQueryChange = onQueryChange,
            modifier = Modifier.padding(horizontal = ScreenHorizontalPadding),
        )
        EquipmentFilterRow(
            requireComputer = state.requireComputer,
            requireMedia = state.requireMedia,
            onToggleComputer = onToggleComputer,
            onToggleMedia = onToggleMedia,
        )
    }
}

@Composable
private fun BuildingPickerRow(
    buildings: List<Building>,
    selectedBuildingOid: Long?,
    onSelectBuilding: (Building) -> Unit,
) {
    val palette = MpeixTheme.palette

    LazyRow(
        contentPadding = PaddingValues(horizontal = ScreenHorizontalPadding),
        horizontalArrangement = Arrangement.spacedBy(ChipSpacing),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items(
            items = buildings,
            key = { building -> building.oid },
        ) { building ->
            val selected = building.oid == selectedBuildingOid
            AuditoriumChip(
                label = building.abbr.ifBlank { building.name },
                selected = selected,
                selectedContainerColor = palette.primaryContainer,
                selectedLabelColor = palette.onPrimaryContainer,
                tabularNumerals = false,
                showCheckIcon = false,
                onClick = { onSelectBuilding(building) },
            )
        }
    }
}

@Composable
private fun SlotPickerRow(
    selectedSlot: TimeSlot,
    onSelectSlot: (TimeSlot) -> Unit,
) {
    val palette = MpeixTheme.palette

    LazyRow(
        contentPadding = PaddingValues(horizontal = ScreenHorizontalPadding),
        horizontalArrangement = Arrangement.spacedBy(ChipSpacing),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items(
            items = FreeAuditoriumsCalculator.STANDARD_SLOTS,
            key = { slot -> slot.lessonNumber ?: slot.label },
        ) { slot ->
            val selected = slot == selectedSlot
            AuditoriumChip(
                label = slotLabel(slot),
                selected = selected,
                selectedContainerColor = palette.primaryContainer,
                selectedLabelColor = palette.onPrimaryContainer,
                tabularNumerals = true,
                showCheckIcon = false,
                onClick = { onSelectSlot(slot) },
            )
        }
    }
}

@Composable
private fun AuditoriumSearchField(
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
        shape = RoundedCornerShape(CardCornerRadius),
        textStyle = typography.paragraphNormal.copy(color = palette.content),
        placeholder = {
            Text(
                text = SearchPlaceholder,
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
                        contentDescription = "Очистить поиск",
                        tint = palette.contentVariant,
                        modifier = Modifier.size(ActionIconSize),
                    )
                }
            }
        } else {
            null
        },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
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
private fun EquipmentFilterRow(
    requireComputer: Boolean,
    requireMedia: Boolean,
    onToggleComputer: () -> Unit,
    onToggleMedia: () -> Unit,
) {
    val palette = MpeixTheme.palette

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = ScreenHorizontalPadding),
        horizontalArrangement = Arrangement.spacedBy(ChipSpacing),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AuditoriumChip(
            label = ComputerFilterLabel,
            selected = requireComputer,
            selectedContainerColor = palette.secondaryContainer,
            selectedLabelColor = palette.onSecondaryContainer,
            tabularNumerals = false,
            showCheckIcon = true,
            onClick = onToggleComputer,
        )
        AuditoriumChip(
            label = MediaFilterLabel,
            selected = requireMedia,
            selectedContainerColor = palette.secondaryContainer,
            selectedLabelColor = palette.onSecondaryContainer,
            tabularNumerals = false,
            showCheckIcon = true,
            onClick = onToggleMedia,
        )
    }
}

@Composable
private fun AuditoriumChip(
    label: String,
    selected: Boolean,
    selectedContainerColor: Color,
    selectedLabelColor: Color,
    tabularNumerals: Boolean,
    showCheckIcon: Boolean,
    onClick: () -> Unit,
) {
    val palette = MpeixTheme.palette
    val baseStyle = MpeixTheme.typography.labelBig
    val textStyle = if (tabularNumerals) {
        baseStyle.copy(fontFeatureSettings = TabularNumerals)
    } else {
        baseStyle
    }

    FilterChip(
        selected = selected,
        onClick = onClick,
        leadingIcon = if (showCheckIcon && selected) {
            {
                Icon(
                    imageVector = MpeiIcons.Check,
                    contentDescription = null,
                    modifier = Modifier.size(ChipCheckIconSize),
                )
            }
        } else {
            null
        },
        label = {
            Text(
                text = label,
                style = textStyle,
                maxLines = 1,
            )
        },
        shape = RoundedCornerShape(ChipCornerRadius),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = palette.outline,
            selectedBorderColor = selectedContainerColor,
            borderWidth = CardBorderWidth,
            selectedBorderWidth = CardBorderWidth,
        ),
        colors = FilterChipDefaults.filterChipColors(
            containerColor = palette.surface,
            labelColor = palette.contentVariant,
            selectedContainerColor = selectedContainerColor,
            selectedLabelColor = selectedLabelColor,
            selectedLeadingIconColor = selectedLabelColor,
        ),
    )
}

@Composable
private fun FreeAuditoriumsContent(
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
                title = "Ошибка загрузки",
                message = state.error,
                retryLabel = "Повторить",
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
                title = "Корпуса не найдены",
                subtitle = "Не удалось получить список корпусов. Попробуйте обновить.",
                actionLabel = "Повторить",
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
                title = "Выберите корпус",
                subtitle = "Нажмите на корпус выше, чтобы посмотреть свободные аудитории.",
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
                    title = "Ничего не найдено",
                    subtitle = "Попробуйте изменить запрос или сбросить фильтры оборудования.",
                    actionLabel = "Сбросить фильтры",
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
                    title = "Нет свободных аудиторий",
                    subtitle = "В выбранное время все аудитории корпуса заняты. Попробуйте другую пару или дату.",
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
            horizontal = ScreenHorizontalPadding,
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
            start = ScreenHorizontalPadding,
            end = ScreenHorizontalPadding,
            top = ListTopPadding,
            bottom = ListBottomPadding,
        ),
        verticalArrangement = Arrangement.spacedBy(CardSpacing),
    ) {
        if (errorBanner != null) {
            item(key = "error_banner") {
                InlineErrorBanner(
                    message = errorBanner,
                    onRetry = onRetry,
                )
            }
        }
        item(key = "results_count") {
            Text(
                text = "Свободно: ${results.size}",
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
                text = "Повторить",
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
                            text = ComputerBadgeLabel,
                            containerColor = palette.primaryContainer,
                            contentColor = palette.onPrimaryContainer,
                            tabularNumerals = false,
                        )
                    }
                    if (auditorium.hasMedia) {
                        StatusBadge(
                            text = MediaBadgeLabel,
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

private fun slotLabel(slot: TimeSlot): String =
    if (slot.lessonNumber != null) {
        "${slot.lessonNumber} · ${formatTime(slot.start)}"
    } else {
        formatTime(slot.start)
    }

private fun freeUntilLabel(freeUntil: LocalTime?): String =
    if (freeUntil != null) {
        "Свободна до ${formatTime(freeUntil)}"
    } else {
        "Свободна до конца дня"
    }

private fun capacityLabel(capacity: Int): String {
    val mod100 = capacity % 100
    val mod10 = capacity % 10
    val word = when {
        mod100 in 11..14 -> "мест"
        mod10 == 1 -> "место"
        mod10 in 2..4 -> "места"
        else -> "мест"
    }
    return "$capacity $word"
}
