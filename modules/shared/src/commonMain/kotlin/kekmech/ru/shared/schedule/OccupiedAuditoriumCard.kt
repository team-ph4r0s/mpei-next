package kekmech.ru.shared.schedule

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kekmech.ru.feature_schedule_shared.Auditorium
import kekmech.ru.feature_schedule_shared.BuildingClassSlot
import kekmech.ru.feature_schedule_shared.OccupiedAuditoriumResult
import kekmech.ru.res_strings_cmp.Res
import kekmech.ru.res_strings_cmp.rooms_badge_computer
import kekmech.ru.res_strings_cmp.rooms_badge_media
import kekmech.ru.res_strings_cmp.rooms_capacity_few
import kekmech.ru.res_strings_cmp.rooms_capacity_many
import kekmech.ru.res_strings_cmp.rooms_capacity_one
import kekmech.ru.res_strings_cmp.rooms_occupied_badge
import kekmech.ru.res_strings_cmp.rooms_occupied_until
import kekmech.ru.res_strings_cmp.rooms_unknown_group
import kekmech.ru.res_strings_cmp.rooms_unknown_lecturer
import kekmech.ru.ui_icons.MpeiIcons
import kekmech.ru.ui_theme.theme.MpeixTheme
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.stringResource

internal val RoomCardCornerRadius = 12.dp
internal val RoomCardBorderWidth = 1.dp
internal val RoomCardContentPadding = 12.dp
internal val RoomCardInnerSpacing = 12.dp
internal val RoomBadgeCornerRadius = 8.dp
internal val RoomBadgeSize = 36.dp
internal val RoomBadgeIconSize = 20.dp
internal val RoomActionIconSize = 20.dp
internal val RoomPillSpacing = 6.dp
internal const val RoomTabularNumerals = "tnum"

private val PillCornerRadius = 6.dp
private val PillHorizontalPadding = 8.dp
private val PillVerticalPadding = 2.dp
private val HeaderTextSpacing = 4.dp
private val SlotVerticalPadding = 10.dp
private val SlotTextSpacing = 4.dp
private val MetadataRowSpacing = 6.dp
private val MetadataIconSize = 14.dp
private val MetadataIconTopPadding = 3.dp
private const val TimeRangeSeparator = "–"
private const val MaxDisciplineLines = 2
private const val MaxMetadataLines = 2
private const val PluralMod100 = 100
private const val PluralMod10 = 10
private const val PluralTeenStart = 11
private const val PluralTeenEnd = 14
private const val PluralFewStart = 2
private const val PluralFewEnd = 4

@Composable
internal fun OccupiedAuditoriumCard(
    result: OccupiedAuditoriumResult,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = MpeixTheme.palette
    val auditorium = result.auditorium

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(RoomCardCornerRadius),
        color = palette.surface,
        border = BorderStroke(RoomCardBorderWidth, palette.outline),
        modifier = modifier
            .fillMaxWidth()
            .semantics { role = Role.Button },
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            OccupiedCardHeader(
                auditorium = auditorium,
                freeAfter = result.freeAfter,
            )
            result.activeSlots.forEach { slot ->
                HorizontalDivider(
                    thickness = RoomCardBorderWidth,
                    color = palette.outline,
                )
                OccupiedSlotItem(slot = slot)
            }
            if (auditorium.hasComputer || auditorium.hasMedia) {
                EquipmentBadgesRow(
                    hasComputer = auditorium.hasComputer,
                    hasMedia = auditorium.hasMedia,
                    modifier = Modifier.padding(
                        start = RoomCardContentPadding,
                        end = RoomCardContentPadding,
                        bottom = RoomCardContentPadding,
                    ),
                )
            }
        }
    }
}

@Composable
internal fun RoomIconBadge(
    containerColor: Color,
    iconTint: Color,
) {
    Box(
        modifier = Modifier
            .size(RoomBadgeSize)
            .background(
                color = containerColor,
                shape = RoundedCornerShape(RoomBadgeCornerRadius),
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = MpeiIcons.Room,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(RoomBadgeIconSize),
        )
    }
}

@Composable
private fun OccupiedCardHeader(
    auditorium: Auditorium,
    freeAfter: LocalTime?,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography
    val title = auditorium.name.ifBlank { auditorium.number }
    val statusText = if (freeAfter != null) {
        stringResource(Res.string.rooms_occupied_until, formatTime(freeAfter))
    } else {
        stringResource(Res.string.rooms_occupied_badge)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(RoomCardContentPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(RoomCardInnerSpacing),
    ) {
        RoomIconBadge(containerColor = palette.yellowBgMarkColor, iconTint = palette.yellowMarkColor)
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(HeaderTextSpacing),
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
            StatusBadge(
                text = statusText,
                containerColor = palette.yellowBgMarkColor,
                contentColor = palette.yellowMarkColor,
                tabularNumerals = true,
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

@Composable
private fun OccupiedSlotItem(slot: BuildingClassSlot) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography
    val typeLabel = slot.rawType?.trim().orEmpty()
    val lecturersText = formatLecturers(slot).ifBlank {
        stringResource(Res.string.rooms_unknown_lecturer)
    }
    val groupsText = formatGroups(slot).ifBlank {
        stringResource(Res.string.rooms_unknown_group)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = RoomCardContentPadding, vertical = SlotVerticalPadding),
        verticalArrangement = Arrangement.spacedBy(SlotTextSpacing),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(RoomPillSpacing),
        ) {
            Text(
                text = "${formatTime(slot.start)}$TimeRangeSeparator${formatTime(slot.end)}",
                style = typography.labelNormal.copy(fontFeatureSettings = RoomTabularNumerals),
                color = palette.contentVariant,
                maxLines = 1,
            )
            if (typeLabel.isNotEmpty()) {
                StatusBadge(
                    text = typeLabel,
                    containerColor = palette.surfacePlus2,
                    contentColor = palette.contentVariant,
                    tabularNumerals = false,
                )
            }
        }
        if (slot.discipline.isNotBlank()) {
            Text(
                text = slot.discipline,
                style = typography.paragraphNormalAccent,
                color = palette.content,
                maxLines = MaxDisciplineLines,
                overflow = TextOverflow.Ellipsis,
            )
        }
        SlotMetadataRow(icon = MpeiIcons.Person, text = lecturersText)
        SlotMetadataRow(icon = MpeiIcons.Group, text = groupsText)
    }
}

@Composable
private fun SlotMetadataRow(
    icon: ImageVector,
    text: String,
) {
    val palette = MpeixTheme.palette

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(MetadataRowSpacing),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = palette.contentVariant,
            modifier = Modifier
                .padding(top = MetadataIconTopPadding)
                .size(MetadataIconSize),
        )
        Text(
            text = text,
            style = MpeixTheme.typography.paragraphNormal,
            color = palette.contentVariant,
            maxLines = MaxMetadataLines,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun EquipmentBadgesRow(
    hasComputer: Boolean,
    hasMedia: Boolean,
    modifier: Modifier = Modifier,
    leading: (@Composable () -> Unit)? = null,
) {
    val palette = MpeixTheme.palette

    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(RoomPillSpacing),
        verticalArrangement = Arrangement.spacedBy(RoomPillSpacing),
    ) {
        leading?.invoke()
        if (hasComputer) {
            StatusBadge(
                text = stringResource(Res.string.rooms_badge_computer),
                containerColor = palette.primaryContainer,
                contentColor = palette.onPrimaryContainer,
                tabularNumerals = false,
            )
        }
        if (hasMedia) {
            StatusBadge(
                text = stringResource(Res.string.rooms_badge_media),
                containerColor = palette.secondaryContainer,
                contentColor = palette.onSecondaryContainer,
                tabularNumerals = false,
            )
        }
    }
}

@Composable
internal fun StatusBadge(
    text: String,
    containerColor: Color,
    contentColor: Color,
    tabularNumerals: Boolean,
) {
    val baseStyle = MpeixTheme.typography.labelNormal
    val textStyle = if (tabularNumerals) {
        baseStyle.copy(fontFeatureSettings = RoomTabularNumerals)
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
internal fun capacityLabel(capacity: Int): String {
    val mod100 = capacity % PluralMod100
    val mod10 = capacity % PluralMod10
    val resource = when {
        mod100 in PluralTeenStart..PluralTeenEnd -> Res.string.rooms_capacity_many
        mod10 == 1 -> Res.string.rooms_capacity_one
        mod10 in PluralFewStart..PluralFewEnd -> Res.string.rooms_capacity_few
        else -> Res.string.rooms_capacity_many
    }
    return stringResource(resource, capacity)
}

private fun formatLecturers(slot: BuildingClassSlot): String =
    buildList {
        val primary = slot.lecturer.trim()
        if (primary.isNotEmpty()) add(primary)
        slot.coLecturers.forEach { coLecturer ->
            val trimmed = coLecturer.trim()
            if (trimmed.isNotEmpty() && none { it.equals(trimmed, ignoreCase = true) }) {
                add(trimmed)
            }
        }
    }.joinToString(", ")

private fun formatGroups(slot: BuildingClassSlot): String =
    slot.groupList
        .map(String::trim)
        .filter(String::isNotEmpty)
        .distinct()
        .joinToString(", ")
        .ifBlank { slot.groups.trim() }
