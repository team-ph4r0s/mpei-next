package kekmech.ru.ui_kit_navigationbar

import androidx.compose.foundation.interaction.Interaction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.RowScope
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
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kekmech.ru.ui_theme.theme.MpeixTheme
import kekmech.ru.ui_theme.theme.MpeixThemeStyle
import org.jetbrains.compose.ui.tooling.preview.Preview
import androidx.compose.material3.NavigationBarItem as Material3NavigationBarItem

/**
 * Recommended width breakpoint at which layouts should switch from bottom [NavigationBar]
 * to a side [MpeiNavigationRail] on tablets and unfolded foldables.
 */
public val NavigationRailBreakpoint: Dp = 600.dp

internal val NavigationHairlineThickness: Dp = 1.dp

/**
 * Caps bottom navigation label font scaling so the longest Russian tab label
 * ("Расписание") stays single-line without ellipsizing on compact 360dp screens
 * when the system font scale is raised (e.g. 1.3x).
 */
private const val MAX_NAV_LABEL_FONT_SCALE: Float = 1.05f

@Composable
internal fun navigationContainerColor(): Color =
    if (MpeixTheme.isOled) MpeixTheme.palette.background else MpeixTheme.palette.surface

/**
 * # NavigationBar
 *
 * Mapping implementation to [androidx.compose.material3.NavigationBar].
 * Navigation bars offer a persistent and convenient way to switch between primary destinations in
 * an app.
 *
 * Uses an adaptive surface background (`palette.surface` in light/dark themes, true-black
 * `palette.background` in OLED mode) with a crisp `1.dp` top `palette.outline` hairline divider.
 *
 * [NavigationBar] should contain three to five [NavigationBarItem]s, each representing a singular
 * destination. On widths `>=` [NavigationRailBreakpoint] (`600.dp`), prefer [MpeiNavigationRail].
 *
 * Usage:
 * ```kotlin
 * NavigationBar(
 *     modifier = Modifier.fillMaxWidth(),
 * ) {
 *     NavigationBarItem(
 *         selected = selectedItemIdx == 0,
 *         onClick = { selectedItemIdx = 0 },
 *         icon = {
 *             Icon(
 *                 painterSelected = MpeixIcons.WhatshotBlack24,
 *                 painterUnselected = MpeixIcons.WhatshotOutline24,
 *             )
 *         },
 *         label = "Главная",
 *     )
 *     // more items ...
 * }
 * ```
 *
 * @param modifier the [Modifier] to be applied to this navigation bar
 * @param windowInsets a window insets of the navigation bar.
 * @param content the content of this navigation bar, typically 3-5 [NavigationBarItem]s
 */
@Composable
public fun NavigationBar(
    modifier: Modifier = Modifier,
    windowInsets: WindowInsets = NavigationBarDefaults.windowInsets,
    content: @Composable RowScope.() -> Unit,
) {
    val containerColor = navigationContainerColor()
    val dividerColor = MpeixTheme.palette.outline
    androidx.compose.material3.NavigationBar(
        modifier = modifier.drawWithContent {
            drawContent()
            val strokePx = NavigationHairlineThickness.toPx()
            val y = strokePx / 2f
            drawLine(
                color = dividerColor,
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = strokePx,
            )
        },
        containerColor = containerColor,
        contentColor = MpeixTheme.palette.content,
        tonalElevation = 0.dp,
        windowInsets = windowInsets,
        content = content,
    )
}

/**
 * # NavigationBarItem
 *
 * Mapping implementation to [androidx.compose.material3.NavigationBarItem].
 * Labels are rendered on a single line with zero extra letter spacing, font scale capped at
 * `1.05f`, and [TextOverflow.Ellipsis] so longer Russian destination names stay legible and never
 * wrap or truncate on compact phones at large system font scales.
 *
 * @param selected whether this item is selected
 * @param onClick called when this item is clicked
 * @param icon icon for this item, typically an [NavigationBarItemIconScope.Icon]
 * @param label text label for this item
 * @param modifier the [Modifier] to be applied to this item
 * @param enabled controls the enabled state of this item. When `false`, this component will not
 * respond to user input, and it will appear visually disabled and disabled to accessibility
 * services.
 * @param interactionSource the [MutableInteractionSource] representing the stream of [Interaction]s
 * for this item. You can create and pass in your own `remember`ed instance to observe
 * [Interaction]s and customize the appearance / behavior of this item in different states.
 *
 * @see NavigationBarItemIconScope.Icon
 */
@Composable
public fun RowScope.NavigationBarItem(
    selected: Boolean,
    onClick: () -> Unit,
    icon: @Composable NavigationBarItemIconScope.() -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
) {
    Material3NavigationBarItem(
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
            val density = LocalDensity.current
            val cappedFontScale = density.fontScale.coerceAtMost(MAX_NAV_LABEL_FONT_SCALE)
            val labelDensity = remember(density.density, cappedFontScale) {
                Density(density = density.density, fontScale = cappedFontScale)
            }
            CompositionLocalProvider(LocalDensity provides labelDensity) {
                Text(
                    text = label,
                    style = MpeixTheme.typography.labelNormal.copy(letterSpacing = 0.sp),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        },
        alwaysShowLabel = true,
        colors = NavigationBarItemDefaults.colors(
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

internal val LocalNavigationBarItemSelectedState = compositionLocalOf<Boolean> {
    error("LocalNavigationBarItemSelectedState not provided")
}

public object NavigationBarItemIconScope {

    @Composable
    public fun Icon(
        painterSelected: Painter,
        painterUnselected: Painter,
    ) {
        Icon(
            painter = if (LocalNavigationBarItemSelectedState.current) {
                painterSelected
            } else {
                painterUnselected
            },
            contentDescription = null,
        )
    }

    @Composable
    public fun Icon(
        imageVectorSelected: ImageVector,
        imageVectorUnselected: ImageVector,
    ) {
        Icon(
            imageVector = if (LocalNavigationBarItemSelectedState.current) {
                imageVectorSelected
            } else {
                imageVectorUnselected
            },
            contentDescription = null,
        )
    }
}

@Preview
@Composable
private fun NavigationBarPreview() {
    MpeixTheme {
        NavigationBarPreviewContent()
    }
}

@Preview
@Composable
private fun NavigationBarOledPreview() {
    MpeixTheme(themeStyle = MpeixThemeStyle.OLED) {
        NavigationBarPreviewContent()
    }
}

@Composable
private fun NavigationBarPreviewContent() {
    NavigationBar {
        NavigationBarItem(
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
        NavigationBarItem(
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
        NavigationBarItem(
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
        NavigationBarItem(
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
        NavigationBarItem(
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
