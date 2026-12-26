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
import kekmech.ru.res_strings_cmp.Res
import kekmech.ru.res_strings_cmp.bport_back_label
import kekmech.ru.res_strings_cmp.bport_blocked_navigation_message
import kekmech.ru.res_strings_cmp.bport_dismiss_warning_cd
import kekmech.ru.res_strings_cmp.bport_fallback_title
import kekmech.ru.res_strings_cmp.bport_history_back_cd
import kekmech.ru.res_strings_cmp.bport_invalid_url_message
import kekmech.ru.res_strings_cmp.bport_invalid_url_title
import kekmech.ru.res_strings_cmp.bport_keypad_closed_state
import kekmech.ru.res_strings_cmp.bport_keypad_label
import kekmech.ru.res_strings_cmp.bport_keypad_open_state
import kekmech.ru.res_strings_cmp.bport_relogin_label
import kekmech.ru.res_strings_cmp.bport_reload_label
import kekmech.ru.res_strings_cmp.bport_session_expired_message
import kekmech.ru.res_strings_cmp.bport_session_expired_title
import kekmech.ru.ui_icons.MpeiIcons
import kekmech.ru.ui_kit_topappbar.TopAppBar
import kekmech.ru.ui_shimmer.MpeiErrorState
import kekmech.ru.ui_theme.theme.MpeixTheme
import org.jetbrains.compose.resources.stringResource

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
    val fallbackTitle = stringResource(Res.string.bport_fallback_title)
    val backLabel = stringResource(Res.string.bport_back_label)
    val reloadLabel = stringResource(Res.string.bport_reload_label)
    val resolvedTitle = title.trim().ifEmpty { fallbackTitle }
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
                        contentDescription = backLabel,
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
                    title = stringResource(Res.string.bport_invalid_url_title),
                    message = stringResource(Res.string.bport_invalid_url_message),
                    retryLabel = backLabel,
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
                    contentDescription = backLabel,
                    icon = MpeiIcons.Back,
                )
            },
            actions = {
                PortalIconButton(
                    onClick = { pendingCommand = PortalWebCommand.Reload },
                    contentDescription = reloadLabel,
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
                    title = stringResource(Res.string.bport_session_expired_title),
                    message = stringResource(Res.string.bport_session_expired_message),
                    retryLabel = stringResource(Res.string.bport_relogin_label),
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
    val keypadStateDescription = if (active) {
        stringResource(Res.string.bport_keypad_open_state)
    } else {
        stringResource(Res.string.bport_keypad_closed_state)
    }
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
                stateDescription = keypadStateDescription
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
                text = stringResource(Res.string.bport_keypad_label),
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
                text = stringResource(Res.string.bport_blocked_navigation_message),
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
                    contentDescription = stringResource(Res.string.bport_dismiss_warning_cd),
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
    val historyBackDescription = stringResource(Res.string.bport_history_back_cd)
    val backLabel = stringResource(Res.string.bport_back_label)
    val reloadLabel = stringResource(Res.string.bport_reload_label)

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
                        .semantics { contentDescription = historyBackDescription },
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
                        text = backLabel,
                        style = typography.labelBig,
                        maxLines = 1,
                        softWrap = false,
                    )
                }

                PortalIconButton(
                    onClick = onReload,
                    contentDescription = reloadLabel,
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
