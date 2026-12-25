package kekmech.ru.ui_kit_navigationbar

import androidx.compose.foundation.interaction.Interaction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailDefaults
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import kekmech.ru.ui_theme.theme.MpeixTheme
import kekmech.ru.ui_theme.theme.MpeixThemeStyle
import org.jetbrains.compose.ui.tooling.preview.Preview

/**
 * # MpeiNavigationRail
 *
 * Companion to [NavigationBar] for tablet and unfolded foldable widths `>=`
 * [NavigationRailBreakpoint] (`600.dp`).
 *
 * Uses an adaptive surface background (`palette.surface` in light/dark themes, true-black
 * `palette.background` in OLED mode) with a crisp `1.dp` trailing `palette.outline` hairline
 * divider (right edge in LTR, left edge in RTL).
 *
 * @param modifier the [Modifier] to be applied to this navigation rail
 * @param header optional header content displayed above the navigation destinations
 * @param windowInsets window insets applied to the rail content
 * @param content the rail destinations, typically 3-5 [MpeiNavigationRailItem]s
 */
@Composable
public fun MpeiNavigationRail(
    modifier: Modifier = Modifier,
    header: (@Composable ColumnScope.() -> Unit)? = null,
    windowInsets: WindowInsets = NavigationRailDefaults.windowInsets,
    content: @Composable ColumnScope.() -> Unit,
) {
    val containerColor = navigationContainerColor()
    val dividerColor = MpeixTheme.palette.outline
    NavigationRail(
        modifier = modifier.drawWithContent {
            drawContent()
            val strokePx = NavigationHairlineThickness.toPx()
            val x = if (layoutDirection == LayoutDirection.Rtl) {
                strokePx / 2f
            } else {
                size.width - strokePx / 2f
            }
            drawLine(
                color = dividerColor,
                start = Offset(x, 0f),
                end = Offset(x, size.height),
                strokeWidth = strokePx,
            )
        },
        containerColor = containerColor,
        contentColor = MpeixTheme.palette.content,
        header = header,
        windowInsets = windowInsets,
        content = content,
    )
}

/**
 * # MpeiNavigationRailItem
 *
 * Destination item for [MpeiNavigationRail] sharing the exact same icon scope
 * ([NavigationBarItemIconScope]), color tokens, and single-line label policy as
 * [NavigationBarItem].
 *
 * @param selected whether this item is selected
 * @param onClick called when this item is clicked
 * @param icon icon for this item, typically a [NavigationBarItemIconScope.Icon]
 * @param label text label for this item
 * @param modifier the [Modifier] to be applied to this item
 * @param enabled controls the enabled state of this item
 * @param interactionSource the [MutableInteractionSource] representing the stream of [Interaction]s
 * for this item
 *
 * @see NavigationBarItemIconScope.Icon
 */
@Composable
public fun MpeiNavigationRailItem(
    selected: Boolean,
    onClick: () -> Unit,
    icon: @Composable NavigationBarItemIconScope.() -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
) {
    NavigationRailItem(
        selected = selected,
        onClick = onClick,
        icon = {
            CompositionLocalProvider(
                LocalNavigationBarItemSelectedState provides selected,
            ) {
                icon.invoke(NavigationBarItemIconScope)
            }
        },
        modifier = modifier,
        enabled = enabled,
        label = {
            Text(
                text = label,
                style = MpeixTheme.typography.labelNormal,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        },
        alwaysShowLabel = true,
        colors = NavigationRailItemDefaults.colors(
            selectedIconColor = MpeixTheme.palette.onPrimaryContainer,
            selectedTextColor = MpeixTheme.palette.onPrimaryContainer,
            indicatorColor = MpeixTheme.palette.primaryContainer,
            unselectedIconColor = MpeixTheme.palette.contentVariant,
            unselectedTextColor = MpeixTheme.palette.contentVariant,
            disabledIconColor = MpeixTheme.palette.contentDisabled,
            disabledTextColor = MpeixTheme.palette.contentDisabled,
        ),
        interactionSource = interactionSource,
    )
}

@Preview
@Composable
private fun MpeiNavigationRailPreview() {
    MpeixTheme {
        MpeiNavigationRailPreviewContent()
    }
}

@Preview
@Composable
private fun MpeiNavigationRailOledPreview() {
    MpeixTheme(themeStyle = MpeixThemeStyle.OLED) {
        MpeiNavigationRailPreviewContent()
    }
}

@Composable
private fun MpeiNavigationRailPreviewContent() {
    MpeiNavigationRail {
        MpeiNavigationRailItem(
            selected = true,
            onClick = { /* no-op */ },
            icon = {
                Icon(
                    imageVectorSelected = Icons.Filled.Home,
                    imageVectorUnselected = Icons.Outlined.Home,
                )
            },
            label = "Главная",
        )
        MpeiNavigationRailItem(
            selected = false,
            onClick = { /* no-op */ },
            icon = {
                Icon(
                    imageVectorSelected = Icons.Filled.DateRange,
                    imageVectorUnselected = Icons.Outlined.DateRange,
                )
            },
            label = "Расписание",
        )
        MpeiNavigationRailItem(
            selected = false,
            onClick = { /* no-op */ },
            icon = {
                Icon(
                    imageVectorSelected = Icons.Filled.Edit,
                    imageVectorUnselected = Icons.Outlined.Edit,
                )
            },
            label = "Заметки",
        )
        MpeiNavigationRailItem(
            selected = false,
            onClick = { /* no-op */ },
            icon = {
                Icon(
                    imageVectorSelected = Icons.Filled.Place,
                    imageVectorUnselected = Icons.Outlined.Place,
                )
            },
            label = "Карта",
        )
        MpeiNavigationRailItem(
            selected = false,
            onClick = { /* no-op */ },
            icon = {
                Icon(
                    imageVectorSelected = Icons.Filled.Person,
                    imageVectorUnselected = Icons.Outlined.Person,
                )
            },
            label = "БАРС",
        )
    }
}
