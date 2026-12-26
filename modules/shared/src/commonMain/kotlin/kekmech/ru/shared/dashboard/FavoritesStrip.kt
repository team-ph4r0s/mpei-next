package kekmech.ru.shared.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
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
import kekmech.ru.feature_schedule_shared.ScheduleType
import kekmech.ru.feature_schedule_shared.SelectedSchedule
import kekmech.ru.res_strings_cmp.Res
import kekmech.ru.res_strings_cmp.dash_action_manage
import kekmech.ru.ui_icons.MpeiIcons
import kekmech.ru.ui_theme.theme.MpeixTheme
import org.jetbrains.compose.resources.stringResource

private val ChipSpacing = 8.dp
private val ChipCornerRadius = 10.dp
private val ChipBorderWidth = 1.dp
private val ChipMinHeight = 48.dp
private val ChipHorizontalPadding = 12.dp
private val ChipVerticalPadding = 8.dp
private val ChipContentSpacing = 6.dp
private val ChipIconSize = 18.dp
private const val SelectedBorderAlpha = 0.5f

@Composable
internal fun FavoritesStrip(
    favorites: List<SelectedSchedule>,
    selected: SelectedSchedule,
    onSelect: (SelectedSchedule) -> Unit,
    onManage: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(ChipSpacing),
    ) {
        items(items = favorites) { favorite ->
            val isSelected = favorite.type == selected.type &&
                favorite.name.equals(selected.name, ignoreCase = true)
            val icon = when (favorite.type) {
                ScheduleType.GROUP -> MpeiIcons.Group
                ScheduleType.PERSON -> MpeiIcons.Person
            }
            FavoriteScheduleChip(
                label = favorite.name,
                icon = icon,
                selected = isSelected,
                onClick = { onSelect(favorite) },
            )
        }
        item(key = "favorites_manage") {
            ManageFavoritesChip(onClick = onManage)
        }
    }
}

@Composable
private fun FavoriteScheduleChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = MpeixTheme.palette
    val containerColor = if (selected) palette.primaryContainer else palette.surface
    val contentColor = if (selected) palette.onPrimaryContainer else palette.content
    val iconTint = if (selected) palette.onPrimaryContainer else palette.contentVariant
    val borderColor = if (selected) palette.primary.copy(alpha = SelectedBorderAlpha) else palette.outline

    Surface(
        selected = selected,
        onClick = onClick,
        modifier = modifier.heightIn(min = ChipMinHeight),
        shape = RoundedCornerShape(ChipCornerRadius),
        color = containerColor,
        contentColor = contentColor,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        border = BorderStroke(ChipBorderWidth, borderColor),
    ) {
        StripChipContent(
            label = label,
            icon = icon,
            textColor = contentColor,
            iconTint = iconTint,
        )
    }
}

@Composable
private fun ManageFavoritesChip(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = MpeixTheme.palette
    Surface(
        onClick = onClick,
        modifier = modifier
            .heightIn(min = ChipMinHeight)
            .semantics { role = Role.Button },
        shape = RoundedCornerShape(ChipCornerRadius),
        color = palette.surface,
        contentColor = palette.content,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        border = BorderStroke(ChipBorderWidth, palette.outline),
    ) {
        StripChipContent(
            label = stringResource(Res.string.dash_action_manage),
            icon = MpeiIcons.Settings,
            textColor = palette.content,
            iconTint = palette.contentVariant,
        )
    }
}

@Composable
private fun StripChipContent(
    label: String,
    icon: ImageVector,
    textColor: Color,
    iconTint: Color,
) {
    Row(
        modifier = Modifier.padding(horizontal = ChipHorizontalPadding, vertical = ChipVerticalPadding),
        horizontalArrangement = Arrangement.spacedBy(ChipContentSpacing),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(ChipIconSize),
        )
        Text(
            text = label,
            style = MpeixTheme.typography.labelBig,
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
