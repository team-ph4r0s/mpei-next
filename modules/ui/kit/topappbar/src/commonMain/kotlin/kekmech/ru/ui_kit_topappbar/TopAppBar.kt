package kekmech.ru.ui_kit_topappbar

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kekmech.ru.ui_theme.theme.MpeixTheme
import kekmech.ru.ui_theme.theme.MpeixThemeStyle
import org.jetbrains.compose.ui.tooling.preview.Preview

private val TopAppBarHairlineThickness = 1.dp
private val MinTouchTargetSize = 48.dp

/**
 * # TopAppBar
 *
 * Mapping implementation to [androidx.compose.material3.TopAppBar].
 * Top app bars display information and actions at the top of a screen.
 *
 * Uses adaptive `palette.background` / `palette.surface` container colors with an optional crisp
 * `1.dp` bottom `palette.outline` hairline divider. Enforces single-line ellipsis truncation on
 * title and subtitle and `48.dp` minimum touch targets on navigation and action controls.
 *
 * Usage example:
 *
 * ```kotlin
 * TopAppBar(
 *     title = "Расписание",
 *     subtitle = "А-01-23",
 *     navigationIcon = {
 *         BackIconButton {
 *             navigator.back()
 *         }
 *     },
 *     showDivider = true,
 * )
 * ```
 *
 * @param title the title to be displayed in the top app bar
 * @param modifier the [Modifier] to be applied to this top app bar
 * @param navigationIcon the navigation icon displayed at the start of the top app bar. This should
 * typically be one of:
 *   - [TopAppBarNavigationIconScope.BackIconButton]
 *   - [TopAppBarNavigationIconScope.CloseIconButton]
 * @param actions the actions displayed at the end of the top app bar. This should typically be
 * [IconButton]s. The default layout here is a [Row], so icons inside will be placed horizontally.
 * @param windowInsets a window insets that app bar will respect.
 * @param scrollBehavior a [TopAppBarScrollBehavior] which holds various offset values that will be
 * applied by this top app bar to set up its height and colors. A scroll behavior is designed to
 * work in conjunction with a scrolled content to change the top app bar appearance as the content
 * scrolls. See [TopAppBarScrollBehavior.nestedScrollConnection].
 * @param subtitle optional single-line subtitle displayed under [title]
 * @param showDivider when `true`, draws a `1.dp` bottom `palette.outline` hairline divider
 *
 * @see androidx.compose.material3.TopAppBar
 */
@Composable
public fun TopAppBar(
    title: String,
    modifier: Modifier = Modifier,
    navigationIcon: @Composable TopAppBarNavigationIconScope.() -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    windowInsets: WindowInsets = TopAppBarDefaults.windowInsets,
    scrollBehavior: TopAppBarScrollBehavior? = null,
    subtitle: String? = null,
    showDivider: Boolean = false,
) {
    val dividerColor = MpeixTheme.palette.outline
    androidx.compose.material3.TopAppBar(
        title = {
            TopAppBarTitleBlock(
                title = title,
                subtitle = subtitle,
                titleStyle = if (subtitle.isNullOrBlank()) {
                    MpeixTheme.typography.header3
                } else {
                    MpeixTheme.typography.header4
                },
            )
        },
        modifier = modifier.bottomHairline(enabled = showDivider, color = dividerColor),
        navigationIcon = {
            CompositionLocalProvider(
                LocalMinimumInteractiveComponentSize provides MinTouchTargetSize,
            ) {
                navigationIcon.invoke(TopAppBarNavigationIconScope)
            }
        },
        actions = {
            CompositionLocalProvider(
                LocalMinimumInteractiveComponentSize provides MinTouchTargetSize,
            ) {
                actions()
            }
        },
        windowInsets = windowInsets,
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MpeixTheme.palette.background,
            scrolledContainerColor = MpeixTheme.palette.surface,
            navigationIconContentColor = MpeixTheme.palette.content,
            titleContentColor = MpeixTheme.palette.content,
            actionIconContentColor = MpeixTheme.palette.content,
        ),
        scrollBehavior = scrollBehavior,
    )
}

/**
 * # LargeTopAppBar
 *
 * Mapping implementation to [androidx.compose.material3.LargeTopAppBar].
 * Top app bars display information and actions at the top of a screen.
 *
 * This LargeTopAppBar has slots for a title, optional subtitle, navigation icon, and actions.
 * In its expanded state, the title smoothly interpolates from `MpeixTheme.typography.header2` to
 * `MpeixTheme.typography.header3` as the bar collapses.
 *
 * Usage example:
 *
 * ```kotlin
 * LargeTopAppBar(
 *     title = "Настройки",
 *     navigationIcon = {
 *         BackIconButton {
 *             navigator.back()
 *         }
 *     },
 * )
 * ```
 *
 * @param title the title to be displayed in the top app bar. This title will be used in the app
 * bar's expanded and collapsed states, although in its collapsed state it will be composed with a
 * smaller sized [TextStyle]
 * @param modifier the [Modifier] to be applied to this top app bar
 * @param navigationIcon the navigation icon displayed at the start of the top app bar. This should
 * typically be one of:
 *   - [TopAppBarNavigationIconScope.BackIconButton]
 *   - [TopAppBarNavigationIconScope.CloseIconButton]
 * @param actions the actions displayed at the end of the top app bar. This should typically be
 * [IconButton]s. The default layout here is a [Row], so icons inside will be placed horizontally.
 * @param windowInsets a window insets that app bar will respect.
 * @param scrollBehavior a [TopAppBarScrollBehavior] which holds various offset values that will be
 * applied by this top app bar to set up its height and colors. A scroll behavior is designed to
 * work in conjunction with a scrolled content to change the top app bar appearance as the content
 * scrolls. See [TopAppBarScrollBehavior.nestedScrollConnection].
 * @param subtitle optional single-line subtitle displayed under [title]
 * @param showDivider when `true`, draws a `1.dp` bottom `palette.outline` hairline divider
 */
@Composable
public fun LargeTopAppBar(
    title: String,
    modifier: Modifier = Modifier,
    navigationIcon: @Composable TopAppBarNavigationIconScope.() -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    windowInsets: WindowInsets = TopAppBarDefaults.windowInsets,
    scrollBehavior: TopAppBarScrollBehavior? = null,
    subtitle: String? = null,
    showDivider: Boolean = false,
) {
    val dividerColor = MpeixTheme.palette.outline
    androidx.compose.material3.LargeTopAppBar(
        title = {
            TopAppBarTitleBlock(
                title = title,
                subtitle = subtitle,
                titleStyle = null,
            )
        },
        modifier = modifier.bottomHairline(enabled = showDivider, color = dividerColor),
        navigationIcon = {
            CompositionLocalProvider(
                LocalMinimumInteractiveComponentSize provides MinTouchTargetSize,
            ) {
                navigationIcon.invoke(TopAppBarNavigationIconScope)
            }
        },
        actions = {
            CompositionLocalProvider(
                LocalMinimumInteractiveComponentSize provides MinTouchTargetSize,
            ) {
                actions()
            }
        },
        windowInsets = windowInsets,
        colors = TopAppBarDefaults.largeTopAppBarColors(
            containerColor = MpeixTheme.palette.background,
            scrolledContainerColor = MpeixTheme.palette.surface,
            navigationIconContentColor = MpeixTheme.palette.content,
            titleContentColor = MpeixTheme.palette.content,
            actionIconContentColor = MpeixTheme.palette.content,
        ),
        scrollBehavior = scrollBehavior,
    )
}

@Composable
private fun TopAppBarTitleBlock(
    title: String,
    subtitle: String?,
    titleStyle: TextStyle?,
) {
    if (subtitle.isNullOrBlank()) {
        TopAppBarTitleText(title = title, style = titleStyle)
    } else {
        Column(verticalArrangement = Arrangement.Center) {
            TopAppBarTitleText(title = title, style = titleStyle)
            Text(
                text = subtitle,
                style = MpeixTheme.typography.labelNormal,
                color = MpeixTheme.palette.contentVariant,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun TopAppBarTitleText(
    title: String,
    style: TextStyle?,
) {
    if (style != null) {
        Text(
            text = title,
            style = style,
            color = LocalContentColor.current,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    } else {
        Text(
            text = title,
            color = LocalContentColor.current,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private fun Modifier.bottomHairline(
    enabled: Boolean,
    color: Color,
): Modifier = if (!enabled) {
    this
} else {
    drawWithContent {
        drawContent()
        val strokePx = TopAppBarHairlineThickness.toPx()
        val y = size.height - strokePx / 2f
        drawLine(
            color = color,
            start = Offset(0f, y),
            end = Offset(size.width, y),
            strokeWidth = strokePx,
        )
    }
}

public object TopAppBarNavigationIconScope {

    @Composable
    public fun BackIconButton(onClick: () -> Unit) {
        IconButton(
            onClick = onClick,
            modifier = Modifier.sizeIn(
                minWidth = MinTouchTargetSize,
                minHeight = MinTouchTargetSize,
            ),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                contentDescription = "Назад",
            )
        }
    }

    @Composable
    public fun CloseIconButton(onClick: () -> Unit) {
        IconButton(
            onClick = onClick,
            modifier = Modifier.sizeIn(
                minWidth = MinTouchTargetSize,
                minHeight = MinTouchTargetSize,
            ),
        ) {
            Icon(
                imageVector = Icons.Outlined.Close,
                contentDescription = "Закрыть",
            )
        }
    }
}

@Suppress("StringLiteralDuplication")
@Preview
@Composable
public fun TopAppBarPreview() {
    MpeixTheme {
        Column {
            TopAppBar(title = "Расписание")
            Spacer(modifier = Modifier.height(16.dp))
            TopAppBar(
                title = "Расписание",
                subtitle = "А-01-23 · Чётная неделя",
                navigationIcon = { BackIconButton { /* no-op */ } },
                showDivider = true,
            )
            Spacer(modifier = Modifier.height(16.dp))
            TopAppBar(
                title = "Очень длинное название экрана с обрезанием по ширине",
                subtitle = "Очень длинный подзаголовок с обрезанием по ширине экрана",
                navigationIcon = { CloseIconButton { /* no-op */ } },
                showDivider = true,
            )
        }
    }
}

@Preview
@Composable
public fun LargeTopAppBarPreview() {
    MpeixTheme {
        Column {
            LargeTopAppBar(title = "Настройки")
            Spacer(modifier = Modifier.height(16.dp))
            LargeTopAppBar(
                title = "Очень длинное название экрана с обрезанием",
                subtitle = "Внешний вид и уведомления",
                navigationIcon = { BackIconButton { /* no-op */ } },
                showDivider = true,
            )
        }
    }
}

@Preview
@Composable
private fun TopAppBarOledPreview() {
    MpeixTheme(themeStyle = MpeixThemeStyle.OLED) {
        TopAppBar(
            title = "Расписание",
            subtitle = "А-01-23 · Нечётная неделя",
            navigationIcon = { BackIconButton { /* no-op */ } },
            showDivider = true,
        )
    }
}
