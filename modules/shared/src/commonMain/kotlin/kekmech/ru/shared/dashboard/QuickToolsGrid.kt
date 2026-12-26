package kekmech.ru.shared.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kekmech.ru.res_strings_cmp.Res
import kekmech.ru.res_strings_cmp.dash_tool_employee_schedules
import kekmech.ru.res_strings_cmp.dash_tool_free_rooms
import kekmech.ru.res_strings_cmp.dash_tool_notes
import kekmech.ru.res_strings_cmp.dash_tool_qr
import kekmech.ru.ui_icons.MpeiIcons
import kekmech.ru.ui_theme.theme.MpeixTheme
import org.jetbrains.compose.resources.stringResource

private val WideLayoutBreakpoint = 600.dp
private val GridSpacing = 8.dp
private val TileCornerRadius = 12.dp
private val TileBorderWidth = 1.dp
private val TileMinHeight = 76.dp
private val TilePadding = 12.dp
private val TileContentSpacing = 10.dp
private val BadgeSize = 32.dp
private val BadgeCornerRadius = 8.dp
private val BadgeIconSize = 18.dp
private const val TitleMaxLines = 2
private const val CompactColumns = 2

@Immutable
private data class QuickToolItem(
    val title: String,
    val icon: ImageVector,
    val onClick: () -> Unit,
)

@Composable
internal fun QuickToolsGrid(
    onOpenFreeRooms: () -> Unit,
    onOpenEmployeeSchedules: () -> Unit,
    onOpenQr: () -> Unit,
    onOpenNotes: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val items = listOf(
        QuickToolItem(
            title = stringResource(Res.string.dash_tool_free_rooms),
            icon = MpeiIcons.Room,
            onClick = onOpenFreeRooms,
        ),
        QuickToolItem(
            title = stringResource(Res.string.dash_tool_employee_schedules),
            icon = MpeiIcons.Calendar,
            onClick = onOpenEmployeeSchedules,
        ),
        QuickToolItem(
            title = stringResource(Res.string.dash_tool_qr),
            icon = MpeiIcons.QrCode,
            onClick = onOpenQr,
        ),
        QuickToolItem(
            title = stringResource(Res.string.dash_tool_notes),
            icon = MpeiIcons.Note,
            onClick = onOpenNotes,
        ),
    )

    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val isWide = maxWidth >= WideLayoutBreakpoint
        if (isWide) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(GridSpacing),
            ) {
                items.forEach { item ->
                    QuickToolTile(
                        item = item,
                        stacked = true,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(GridSpacing),
            ) {
                items.chunked(CompactColumns).forEach { rowItems ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Max),
                        horizontalArrangement = Arrangement.spacedBy(GridSpacing),
                    ) {
                        rowItems.forEach { item ->
                            QuickToolTile(
                                item = item,
                                stacked = false,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickToolTile(
    item: QuickToolItem,
    stacked: Boolean,
    modifier: Modifier = Modifier,
) {
    val palette = MpeixTheme.palette
    val tileShape = RoundedCornerShape(TileCornerRadius)

    Surface(
        onClick = item.onClick,
        modifier = modifier
            .heightIn(min = TileMinHeight)
            .semantics { role = Role.Button },
        shape = tileShape,
        color = palette.surface,
        contentColor = palette.content,
        border = BorderStroke(TileBorderWidth, palette.outline),
    ) {
        if (stacked) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(TilePadding),
                verticalArrangement = Arrangement.spacedBy(GridSpacing),
                horizontalAlignment = Alignment.Start,
            ) {
                ToolIconBadge(icon = item.icon)
                ToolTitle(title = item.title)
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(TilePadding),
                horizontalArrangement = Arrangement.spacedBy(TileContentSpacing),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ToolIconBadge(icon = item.icon)
                ToolTitle(
                    title = item.title,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun ToolIconBadge(
    icon: ImageVector,
    modifier: Modifier = Modifier,
) {
    val palette = MpeixTheme.palette
    Box(
        modifier = modifier
            .size(BadgeSize)
            .clip(RoundedCornerShape(BadgeCornerRadius))
            .background(palette.primaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = palette.onPrimaryContainer,
            modifier = Modifier.size(BadgeIconSize),
        )
    }
}

@Composable
private fun ToolTitle(
    title: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = title,
        style = MpeixTheme.typography.labelBig,
        color = MpeixTheme.palette.content,
        maxLines = TitleMaxLines,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}
