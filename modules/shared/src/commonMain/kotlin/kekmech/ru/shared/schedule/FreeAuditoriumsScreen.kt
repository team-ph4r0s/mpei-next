@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalTime::class)

package kekmech.ru.shared.schedule

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kekmech.ru.ext_datetime.moscowDate
import kekmech.ru.feature_schedule_shared.Building
import kekmech.ru.feature_schedule_shared.FreeAuditoriumsCalculator
import kekmech.ru.feature_schedule_shared.TimeSlot
import kekmech.ru.res_strings_cmp.Res
import kekmech.ru.res_strings_cmp.rooms_action_back
import kekmech.ru.res_strings_cmp.rooms_action_clear_search
import kekmech.ru.res_strings_cmp.rooms_filter_all
import kekmech.ru.res_strings_cmp.rooms_filter_computer
import kekmech.ru.res_strings_cmp.rooms_filter_free
import kekmech.ru.res_strings_cmp.rooms_filter_media
import kekmech.ru.res_strings_cmp.rooms_filter_occupied
import kekmech.ru.res_strings_cmp.rooms_screen_title
import kekmech.ru.res_strings_cmp.rooms_search_placeholder
import kekmech.ru.res_strings_cmp.rooms_today
import kekmech.ru.res_strings_cmp.rooms_tomorrow
import kekmech.ru.ui_icons.MpeiIcons
import kekmech.ru.ui_kit_segmented.SegmentedControl
import kekmech.ru.ui_kit_topappbar.TopAppBar
import kekmech.ru.ui_theme.theme.MpeixTheme
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import org.jetbrains.compose.resources.stringResource
import kotlin.time.ExperimentalTime

private val ScreenHorizontalPadding = 16.dp
private val ControlsTopPadding = 10.dp
private val ControlsSpacing = 6.dp
private val ChipSpacing = 8.dp
private val ChipCornerRadius = 8.dp
private val ChipCheckIconSize = 16.dp
private val CardCornerRadius = 12.dp
private val CardBorderWidth = 1.dp
private val ActionIconSize = 20.dp
private val MinTouchTarget = 48.dp
private const val TabularNumerals = "tnum"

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
                title = stringResource(Res.string.rooms_screen_title),
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.sizeIn(minWidth = MinTouchTarget, minHeight = MinTouchTarget),
                    ) {
                        Icon(
                            imageVector = MpeiIcons.Back,
                            contentDescription = stringResource(Res.string.rooms_action_back),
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
                onSelectOccupancyFilter = controller::selectOccupancyFilter,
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
    onSelectOccupancyFilter: (AuditoriumOccupancyFilter) -> Unit,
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
        val todayLabel = stringResource(Res.string.rooms_today)
        val tomorrowLabel = stringResource(Res.string.rooms_tomorrow)
        SegmentedControl(
            options = listOf(today, tomorrow),
            selected = state.selectedDate,
            onSelect = onSelectDate,
            label = { date -> if (date == today) todayLabel else tomorrowLabel },
            modifier = Modifier.padding(horizontal = ScreenHorizontalPadding),
        )
        SlotPickerRow(
            selectedSlot = state.selectedSlot,
            onSelectSlot = onSelectSlot,
        )
        OccupancyFilterControl(
            selected = state.occupancyFilter,
            freeCount = state.freeCount,
            occupiedCount = state.occupiedCount,
            onSelect = onSelectOccupancyFilter,
            modifier = Modifier.padding(horizontal = ScreenHorizontalPadding),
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
private fun OccupancyFilterControl(
    selected: AuditoriumOccupancyFilter,
    freeCount: Int,
    occupiedCount: Int,
    onSelect: (AuditoriumOccupancyFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    val freeLabel = stringResource(Res.string.rooms_filter_free, freeCount)
    val occupiedLabel = stringResource(Res.string.rooms_filter_occupied, occupiedCount)
    val allLabel = stringResource(Res.string.rooms_filter_all)

    SegmentedControl(
        options = AuditoriumOccupancyFilter.entries,
        selected = selected,
        onSelect = onSelect,
        label = { filter ->
            when (filter) {
                AuditoriumOccupancyFilter.FREE -> freeLabel
                AuditoriumOccupancyFilter.OCCUPIED -> occupiedLabel
                AuditoriumOccupancyFilter.ALL -> allLabel
            }
        },
        modifier = modifier,
    )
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
                text = stringResource(Res.string.rooms_search_placeholder),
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
                        contentDescription = stringResource(Res.string.rooms_action_clear_search),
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
            label = stringResource(Res.string.rooms_filter_computer),
            selected = requireComputer,
            selectedContainerColor = palette.secondaryContainer,
            selectedLabelColor = palette.onSecondaryContainer,
            tabularNumerals = false,
            showCheckIcon = true,
            onClick = onToggleComputer,
        )
        AuditoriumChip(
            label = stringResource(Res.string.rooms_filter_media),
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

private fun slotLabel(slot: TimeSlot): String =
    if (slot.lessonNumber != null) {
        "${slot.lessonNumber} · ${formatTime(slot.start)}"
    } else {
        formatTime(slot.start)
    }
