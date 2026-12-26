@file:OptIn(ExperimentalMaterial3Api::class)

package kekmech.ru.shared.schedule

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import kekmech.ru.feature_schedule_shared.Classes
import kekmech.ru.feature_schedule_shared.ClassesType
import kekmech.ru.feature_schedule_shared.Week
import kekmech.ru.res_strings_cmp.Res
import kekmech.ru.res_strings_cmp.sched_filter_all
import kekmech.ru.res_strings_cmp.sched_filter_exam
import kekmech.ru.res_strings_cmp.sched_filter_lab
import kekmech.ru.res_strings_cmp.sched_filter_lab_cd
import kekmech.ru.res_strings_cmp.sched_filter_lecture
import kekmech.ru.res_strings_cmp.sched_filter_online
import kekmech.ru.res_strings_cmp.sched_filter_practice
import kekmech.ru.res_strings_cmp.sched_filter_reset
import kekmech.ru.res_strings_cmp.sched_subgroup_label
import kekmech.ru.ui_icons.MpeiIcons
import kekmech.ru.ui_theme.theme.MpeixTheme
import org.jetbrains.compose.resources.stringResource

private val HorizontalPadding = 16.dp
private val ChipSpacing = 6.dp
private val ChipCornerRadius = 8.dp
private val ChipBorderWidth = 1.dp
private val ResetIconSize = 16.dp
private val DividerWidth = 1.dp
private val DividerHeight = 20.dp
private const val MinVisibleSubGroups = 2
private const val OLED_SELECTED_CHIP_BORDER_ALPHA = 0.5f

/** Filter categories for class cards in the schedule screen. */
public enum class ClassFilterOption {
    ALL,
    LECTURE,
    PRACTICE,
    LAB,
    EXAM,
    ONLINE,
}

/** Active schedule filter state combining a class category and an optional subgroup. */
@Immutable
public data class ScheduleFilter(
    val option: ClassFilterOption = ClassFilterOption.ALL,
    val subGroup: String? = null,
) {
    public val isActive: Boolean
        get() = option != ClassFilterOption.ALL || subGroup != null
}

/**
 * Returns distinct trimmed non-blank [Classes.subGroup] values across all days in [week],
 * deduplicated case-insensitively and sorted naturally.
 */
public fun availableSubGroups(week: Week): List<String> =
    week.days
        .asSequence()
        .flatMap { it.classes.asSequence() }
        .mapNotNull { it.subGroup?.trim()?.takeIf(String::isNotEmpty) }
        .distinctBy { it.lowercase() }
        .sortedWith(::naturalCompare)
        .toList()

/**
 * Filters [classes] according to [filter].
 * When [ScheduleFilter.subGroup] is set, shared classes with a null or blank subgroup are kept
 * alongside classes matching the selected subgroup ignoring case.
 */
public fun filterClasses(classes: List<Classes>, filter: ScheduleFilter): List<Classes> {
    if (!filter.isActive) return classes
    val targetSubGroup = filter.subGroup?.trim()?.takeIf(String::isNotEmpty)
    return classes.filter { item ->
        matchesOption(item, filter.option) && matchesSubGroup(item, targetSubGroup)
    }
}

/**
 * Horizontally scrollable filter bar with class type chips, optional subgroup chips
 * (shown when at least two subgroups exist), and a compact reset chip when [filter] is active.
 */
@Composable
public fun ScheduleFilterBar(
    filter: ScheduleFilter,
    subGroups: List<String>,
    onFilterChange: (ScheduleFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = MpeixTheme.palette
    val visibleSubGroups = remember(subGroups) {
        subGroups
            .map(String::trim)
            .filter(String::isNotEmpty)
            .distinctBy(String::lowercase)
    }
    val showSubGroups = visibleSubGroups.size >= MinVisibleSubGroups

    LazyRow(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = HorizontalPadding),
        horizontalArrangement = Arrangement.spacedBy(ChipSpacing),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (filter.isActive) {
            item(key = "reset") {
                ResetFilterChip(onClick = { onFilterChange(ScheduleFilter()) })
            }
        }

        items(
            items = ClassFilterOption.entries,
            key = { option -> "option_${option.name}" },
        ) { option ->
            val selected = filter.option == option
            ScheduleChip(
                label = option.label(),
                accessibilityLabel = option.accessibilityLabel(),
                selected = selected,
                selectedContainerColor = palette.primaryContainer,
                selectedLabelColor = palette.onPrimaryContainer,
                onClick = {
                    val nextOption = if (selected && option != ClassFilterOption.ALL) {
                        ClassFilterOption.ALL
                    } else {
                        option
                    }
                    onFilterChange(filter.copy(option = nextOption))
                },
            )
        }

        if (showSubGroups) {
            item(key = "subgroup_divider") {
                Box(
                    modifier = Modifier
                        .width(DividerWidth)
                        .height(DividerHeight)
                        .background(palette.outline),
                )
            }
            items(
                items = visibleSubGroups,
                key = { group -> "subgroup_${group.lowercase()}" },
            ) { group ->
                val selected = filter.subGroup?.trim().equals(group, ignoreCase = true)
                ScheduleChip(
                    label = subGroupLabel(group),
                    selected = selected,
                    selectedContainerColor = palette.secondaryContainer,
                    selectedLabelColor = palette.onSecondaryContainer,
                    onClick = {
                        val nextSubGroup = if (selected) null else group
                        onFilterChange(filter.copy(subGroup = nextSubGroup))
                    },
                )
            }
        }
    }
}

@Composable
private fun ScheduleChip(
    label: String,
    selected: Boolean,
    selectedContainerColor: Color,
    selectedLabelColor: Color,
    onClick: () -> Unit,
    accessibilityLabel: String? = null,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography

    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(
                text = label,
                style = typography.labelBig,
                maxLines = 1,
                modifier = if (accessibilityLabel != null) {
                    Modifier.clearAndSetSemantics {
                        contentDescription = accessibilityLabel
                    }
                } else {
                    Modifier
                },
            )
        },
        shape = RoundedCornerShape(ChipCornerRadius),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = palette.outline,
            selectedBorderColor = if (palette.isOled) {
                palette.primary.copy(alpha = OLED_SELECTED_CHIP_BORDER_ALPHA)
            } else {
                selectedContainerColor
            },
            borderWidth = ChipBorderWidth,
            selectedBorderWidth = ChipBorderWidth,
        ),
        colors = FilterChipDefaults.filterChipColors(
            containerColor = palette.surface,
            labelColor = palette.contentVariant,
            selectedContainerColor = selectedContainerColor,
            selectedLabelColor = selectedLabelColor,
        ),
    )
}

@Composable
private fun ResetFilterChip(onClick: () -> Unit) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography

    FilterChip(
        selected = true,
        onClick = onClick,
        leadingIcon = {
            Icon(
                imageVector = MpeiIcons.Close,
                contentDescription = null,
                modifier = Modifier.size(ResetIconSize),
            )
        },
        label = {
            Text(
                text = stringResource(Res.string.sched_filter_reset),
                style = typography.labelBig,
                maxLines = 1,
            )
        },
        shape = RoundedCornerShape(ChipCornerRadius),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = true,
            borderColor = palette.errorContainer,
            selectedBorderColor = palette.errorContainer,
            borderWidth = ChipBorderWidth,
            selectedBorderWidth = ChipBorderWidth,
        ),
        colors = FilterChipDefaults.filterChipColors(
            containerColor = palette.errorContainer,
            labelColor = palette.onErrorContainer,
            iconColor = palette.onErrorContainer,
            selectedContainerColor = palette.errorContainer,
            selectedLabelColor = palette.onErrorContainer,
            selectedLeadingIconColor = palette.onErrorContainer,
        ),
    )
}

private fun matchesOption(item: Classes, option: ClassFilterOption): Boolean =
    when (option) {
        ClassFilterOption.ALL -> true
        ClassFilterOption.LECTURE -> item.type == ClassesType.LECTURE
        ClassFilterOption.PRACTICE -> item.type == ClassesType.PRACTICE
        ClassFilterOption.LAB -> item.type == ClassesType.LAB
        ClassFilterOption.EXAM -> item.type == ClassesType.EXAM
        ClassFilterOption.ONLINE -> !item.url1.isNullOrBlank() || !item.url2.isNullOrBlank()
    }

private fun matchesSubGroup(item: Classes, targetSubGroup: String?): Boolean {
    if (targetSubGroup == null) return true
    val itemSubGroup = item.subGroup?.trim()
    return itemSubGroup.isNullOrEmpty() || itemSubGroup.equals(targetSubGroup, ignoreCase = true)
}

@Composable
private fun ClassFilterOption.label(): String =
    when (this) {
        ClassFilterOption.ALL -> stringResource(Res.string.sched_filter_all)
        ClassFilterOption.LECTURE -> stringResource(Res.string.sched_filter_lecture)
        ClassFilterOption.PRACTICE -> stringResource(Res.string.sched_filter_practice)
        ClassFilterOption.LAB -> stringResource(Res.string.sched_filter_lab)
        ClassFilterOption.EXAM -> stringResource(Res.string.sched_filter_exam)
        ClassFilterOption.ONLINE -> stringResource(Res.string.sched_filter_online)
    }

@Composable
private fun ClassFilterOption.accessibilityLabel(): String? =
    when (this) {
        ClassFilterOption.LAB -> stringResource(Res.string.sched_filter_lab_cd)
        else -> null
    }

@Composable
private fun subGroupLabel(subGroup: String): String {
    val trimmed = subGroup.trim()
    val normalized = trimmed.lowercase()
    return if (normalized.contains("подгр") || normalized.contains("п/г")) {
        trimmed
    } else {
        stringResource(Res.string.sched_subgroup_label, trimmed)
    }
}

private fun naturalCompare(a: String, b: String): Int {
    var i = 0
    var j = 0
    while (i < a.length && j < b.length) {
        if (a[i].isAsciiDigit() && b[j].isAsciiDigit()) {
            val aStart = i
            val bStart = j
            while (i < a.length && a[i].isAsciiDigit()) i++
            while (j < b.length && b[j].isAsciiDigit()) j++
            val aNum = a.substring(aStart, i).trimStart('0')
            val bNum = b.substring(bStart, j).trimStart('0')
            if (aNum.length != bNum.length) return aNum.length - bNum.length
            val cmp = aNum.compareTo(bNum)
            if (cmp != 0) return cmp
            val lenCmp = (i - aStart) - (j - bStart)
            if (lenCmp != 0) return lenCmp
        } else {
            val aChar = a[i].lowercaseChar()
            val bChar = b[j].lowercaseChar()
            if (aChar != bChar) return aChar.compareTo(bChar)
            i++
            j++
        }
    }
    return if (i != a.length || j != b.length) a.length - b.length else a.compareTo(b)
}

private fun Char.isAsciiDigit(): Boolean = this in '0'..'9'
