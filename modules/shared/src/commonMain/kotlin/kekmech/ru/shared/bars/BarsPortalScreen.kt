package kekmech.ru.shared.bars

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kekmech.ru.lib_bars_client.BarsCookie
import kekmech.ru.lib_bars_client.BarsPortalRouter
import kekmech.ru.ui_icons.MpeiIcons
import kekmech.ru.ui_kit_topappbar.TopAppBar
import kekmech.ru.ui_shimmer.MpeiErrorState
import kekmech.ru.ui_theme.theme.MpeixTheme

private val HairlineThickness = 1.dp
private val ProgressBarHeight = 2.dp
private val MinTouchTarget = 48.dp
private val ActionIconSize = 20.dp
private val ErrorIconSize = 32.dp
private val BannerOuterHorizontalPadding = 12.dp
private val BannerOuterVerticalPadding = 8.dp
private val BannerCornerRadius = 12.dp
private val BannerContentStartPadding = 14.dp
private val BannerContentEndPadding = 4.dp
private val BannerContentVerticalPadding = 4.dp
private val BannerElementSpacing = 10.dp
private val BannerIconSize = 18.dp
private val ToggleCornerRadius = 8.dp
private val ToggleVisualMinHeight = 36.dp
private val ToggleHorizontalPadding = 10.dp
private val ToggleVerticalPadding = 6.dp
private val TopActionEndPadding = 4.dp
private val BottomBarHorizontalPadding = 8.dp
private val BottomBarVerticalPadding = 4.dp
private val BottomActionSpacing = 4.dp
private val BottomLabelIconSpacing = 6.dp
private val BottomButtonHorizontalPadding = 10.dp
private const val BannerBorderAlpha = 0.35f
private const val OledBannerBorderAlpha = 0.6f
private const val OledSelectedBorderAlpha = 0.5f
private const val DisabledContentAlpha = 0.38f
private const val MinActiveProgress = 1
private const val MaxActiveProgress = 99
private const val ProgressPercentScale = 100f

private const val PORTAL_HOST_SUBTITLE = "bars.mpei.ru"
private const val PORTAL_FALLBACK_TITLE = "Портал БАРС"
private const val INVALID_URL_TITLE = "Недопустимый адрес портала"
private const val INVALID_URL_MESSAGE = "Открывать можно только защищённые страницы bars.mpei.ru."
private const val BLOCKED_NAVIGATION_MESSAGE = "Внешний переход заблокирован для безопасности"
private const val SESSION_EXPIRED_TITLE = "Сессия БАРС истекла"
private const val SESSION_EXPIRED_MESSAGE = "Для продолжения работы выполните повторный вход в аккаунт."
private const val RELOGIN_LABEL = "Войти заново"
private const val KEYPAD_LABEL = "Клавиатура"
private const val KEYPAD_OPEN_STATE = "Открыта"
private const val KEYPAD_CLOSED_STATE = "Скрыта"
private const val BACK_LABEL = "Назад"
private const val HISTORY_BACK_DESCRIPTION = "Назад по истории страницы"
private const val RELOAD_LABEL = "Обновить"
private const val DISMISS_WARNING_LABEL = "Скрыть предупреждение"

/**
 * Host screen wrapping [BarsPortalWebView] with strict allowlist URL validation,
 * adaptive top/bottom navigation chrome, progress indicator, security banners,
 * and collapsible [BarsMobileKeypad].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
public fun BarsPortalScreen(
    url: String,
    title: String,
    cookies: List<BarsCookie>,
    darkMode: Boolean,
    oledMode: Boolean,
    onSessionExpired: () -> Unit,
    onBack: () -> Unit,
) {
    val palette = MpeixTheme.palette
    val resolvedTitle = title.trim().ifEmpty { PORTAL_FALLBACK_TITLE }
    val safeUrl = remember(url) { BarsPortalRouter.resolveSafeUrl(url) }

    if (safeUrl == null) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.background),
        ) {
            TopAppBar(
                title = resolvedTitle,
                subtitle = PORTAL_HOST_SUBTITLE,
                navigationIcon = {
                    PortalIconButton(
                        onClick = onBack,
                        contentDescription = BACK_LABEL,
                        icon = MpeiIcons.Back,
                    )
                },
                windowInsets = WindowInsets(0, 0, 0, 0),
                showDivider = true,
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                MpeiErrorState(
                    title = INVALID_URL_TITLE,
                    message = INVALID_URL_MESSAGE,
                    retryLabel = BACK_LABEL,
                    onRetry = onBack,
                    icon = {
                        Icon(
                            imageVector = MpeiIcons.Error,
                            contentDescription = null,
                            modifier = Modifier.size(ErrorIconSize),
                            tint = palette.error,
                        )
                    },
                )
            }
        }
        return
    }

    var pendingCommand by remember(safeUrl) { mutableStateOf<PortalWebCommand?>(null) }
    var progress by remember(safeUrl) { mutableIntStateOf(0) }
    var keypadVisible by remember(safeUrl) { mutableStateOf(false) }
    var blockedNavigationVisible by remember(safeUrl) { mutableStateOf(false) }
    var sessionExpired by remember(safeUrl) { mutableStateOf(false) }

    val isLoading = !sessionExpired && progress in MinActiveProgress..MaxActiveProgress

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background),
    ) {
        TopAppBar(
            title = resolvedTitle,
            subtitle = PORTAL_HOST_SUBTITLE,
            navigationIcon = {
                PortalIconButton(
                    onClick = onBack,
                    contentDescription = BACK_LABEL,
                    icon = MpeiIcons.Back,
                )
            },
            actions = {
                PortalIconButton(
                    onClick = { pendingCommand = PortalWebCommand.Reload },
                    contentDescription = RELOAD_LABEL,
                    icon = MpeiIcons.Refresh,
                    enabled = !sessionExpired,
                )
                KeypadToggleButton(
                    active = keypadVisible,
                    enabled = !sessionExpired,
                    onClick = { keypadVisible = !keypadVisible },
                    modifier = Modifier.padding(end = TopActionEndPadding),
                )
            },
            windowInsets = WindowInsets(0, 0, 0, 0),
            showDivider = !isLoading,
        )

        if (isLoading) {
            LinearProgressIndicator(
                progress = { progress / ProgressPercentScale },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(ProgressBarHeight),
                color = palette.primary,
                trackColor = palette.surfacePlus2,
                strokeCap = StrokeCap.Butt,
                gapSize = 0.dp,
                drawStopIndicator = {},
            )
        }

        AnimatedVisibility(
            visible = blockedNavigationVisible && !sessionExpired,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            BlockedNavigationBanner(
                onDismiss = { blockedNavigationVisible = false },
                modifier = Modifier.padding(
                    horizontal = BannerOuterHorizontalPadding,
                    vertical = BannerOuterVerticalPadding,
                ),
            )
        }

        if (sessionExpired) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                MpeiErrorState(
                    title = SESSION_EXPIRED_TITLE,
                    message = SESSION_EXPIRED_MESSAGE,
                    retryLabel = RELOGIN_LABEL,
                    onRetry = onSessionExpired,
                    icon = {
                        Icon(
                            imageVector = MpeiIcons.Warning,
                            contentDescription = null,
                            modifier = Modifier.size(ErrorIconSize),
                            tint = palette.error,
                        )
                    },
                )
            }
        } else {
            BarsPortalWebView(
                url = safeUrl,
                cookies = cookies,
                darkMode = darkMode,
                oledMode = oledMode,
                command = pendingCommand,
                onCommandConsumed = { pendingCommand = null },
                onProgressChange = { value ->
                    progress = value.coerceIn(0, 100)
                },
                onUrlChange = { _ -> },
                onSessionExpired = {
                    sessionExpired = true
                    pendingCommand = null
                    keypadVisible = false
                    blockedNavigationVisible = false
                    progress = 0
                },
                onBlockedNavigation = { _ ->
                    blockedNavigationVisible = true
                },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            )
        }

        AnimatedVisibility(
            visible = keypadVisible && !sessionExpired,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            BarsMobileKeypad(
                onCommand = { command -> pendingCommand = command },
                modifier = Modifier.fillMaxWidth(),
            )
        }

        PortalBottomToolbar(
            keypadVisible = keypadVisible,
            controlsEnabled = !sessionExpired,
            onHistoryBack = { pendingCommand = PortalWebCommand.Back },
            onReload = { pendingCommand = PortalWebCommand.Reload },
            onToggleKeypad = { keypadVisible = !keypadVisible },
        )
    }
}

@Composable
private fun PortalIconButton(
    onClick: () -> Unit,
    contentDescription: String,
    icon: ImageVector,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val palette = MpeixTheme.palette
    val tint = if (enabled) palette.content else palette.content.copy(alpha = DisabledContentAlpha)

    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.sizeIn(minWidth = MinTouchTarget, minHeight = MinTouchTarget),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(ActionIconSize),
        )
    }
}

@Composable
private fun KeypadToggleButton(
    active: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = MpeixTheme.palette
    val containerColor = if (active && enabled) palette.primaryContainer else Color.Transparent
    val contentColor = when {
        !enabled -> palette.contentDisabled
        active -> palette.onPrimaryContainer
        else -> palette.primary
    }
    val borderColor = when {
        !enabled -> palette.outline.copy(alpha = BannerBorderAlpha)
        active && palette.isOled -> palette.primary.copy(alpha = OledSelectedBorderAlpha)
        active -> palette.primaryContainer
        else -> palette.outline
    }

    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(ToggleCornerRadius),
        color = containerColor,
        contentColor = contentColor,
        border = BorderStroke(HairlineThickness, borderColor),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = modifier
            .heightIn(min = ToggleVisualMinHeight)
            .semantics {
                stateDescription = if (active) KEYPAD_OPEN_STATE else KEYPAD_CLOSED_STATE
            },
    ) {
        Box(
            modifier = Modifier.padding(
                horizontal = ToggleHorizontalPadding,
                vertical = ToggleVerticalPadding,
            ),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = KEYPAD_LABEL,
                style = MpeixTheme.typography.labelBig,
                color = contentColor,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun BlockedNavigationBanner(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography
    val borderAlpha = if (palette.isOled) OledBannerBorderAlpha else BannerBorderAlpha

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite },
        shape = RoundedCornerShape(BannerCornerRadius),
        color = palette.yellowBgMarkColor,
        contentColor = palette.yellowMarkColor,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        border = BorderStroke(HairlineThickness, palette.yellowMarkColor.copy(alpha = borderAlpha)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = BannerContentStartPadding,
                    end = BannerContentEndPadding,
                    top = BannerContentVerticalPadding,
                    bottom = BannerContentVerticalPadding,
                ),
            horizontalArrangement = Arrangement.spacedBy(BannerElementSpacing),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = MpeiIcons.Warning,
                contentDescription = null,
                tint = palette.yellowMarkColor,
                modifier = Modifier.size(BannerIconSize),
            )
            Text(
                text = BLOCKED_NAVIGATION_MESSAGE,
                style = typography.labelBig,
                color = palette.yellowMarkColor,
                modifier = Modifier.weight(1f),
            )
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.sizeIn(minWidth = MinTouchTarget, minHeight = MinTouchTarget),
            ) {
                Icon(
                    imageVector = MpeiIcons.Close,
                    contentDescription = DISMISS_WARNING_LABEL,
                    tint = palette.yellowMarkColor,
                    modifier = Modifier.size(BannerIconSize),
                )
            }
        }
    }
}

@Composable
private fun PortalBottomToolbar(
    keypadVisible: Boolean,
    controlsEnabled: Boolean,
    onHistoryBack: () -> Unit,
    onReload: () -> Unit,
    onToggleKeypad: () -> Unit,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = palette.surface,
        contentColor = palette.content,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(thickness = HairlineThickness, color = palette.outline)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = BottomBarHorizontalPadding,
                        vertical = BottomBarVerticalPadding,
                    ),
                horizontalArrangement = Arrangement.spacedBy(BottomActionSpacing),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(
                    onClick = onHistoryBack,
                    enabled = controlsEnabled,
                    modifier = Modifier
                        .heightIn(min = MinTouchTarget)
                        .semantics { contentDescription = HISTORY_BACK_DESCRIPTION },
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = palette.content,
                        disabledContentColor = palette.contentDisabled,
                    ),
                    contentPadding = PaddingValues(horizontal = BottomButtonHorizontalPadding),
                ) {
                    Icon(
                        imageVector = MpeiIcons.Back,
                        contentDescription = null,
                        modifier = Modifier.size(ActionIconSize),
                    )
                    Spacer(modifier = Modifier.width(BottomLabelIconSpacing))
                    Text(
                        text = BACK_LABEL,
                        style = typography.labelBig,
                        maxLines = 1,
                        softWrap = false,
                    )
                }

                PortalIconButton(
                    onClick = onReload,
                    contentDescription = RELOAD_LABEL,
                    icon = MpeiIcons.Refresh,
                    enabled = controlsEnabled,
                )

                Spacer(modifier = Modifier.weight(1f))

                KeypadToggleButton(
                    active = keypadVisible,
                    enabled = controlsEnabled,
                    onClick = onToggleKeypad,
                )
            }
        }
    }
}
