@file:OptIn(ExperimentalMaterial3Api::class)

package kekmech.ru.shared.bars

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kekmech.ru.lib_bars_client.QrAttendanceParser
import kekmech.ru.lib_bars_client.QrParseResult
import kekmech.ru.res_strings_cmp.Res
import kekmech.ru.res_strings_cmp.bpub_cd_back
import kekmech.ru.res_strings_cmp.bpub_qr_scan_again
import kekmech.ru.res_strings_cmp.bpub_qr_scan_cd_clear
import kekmech.ru.res_strings_cmp.bpub_qr_scan_cd_dismiss_error
import kekmech.ru.res_strings_cmp.bpub_qr_scan_fallback_message
import kekmech.ru.res_strings_cmp.bpub_qr_scan_fallback_title
import kekmech.ru.res_strings_cmp.bpub_qr_scan_manual_title
import kekmech.ru.res_strings_cmp.bpub_qr_scan_open_button
import kekmech.ru.res_strings_cmp.bpub_qr_scan_portal_opened
import kekmech.ru.res_strings_cmp.bpub_qr_scan_preview_caption
import kekmech.ru.res_strings_cmp.bpub_qr_scan_security_hint
import kekmech.ru.res_strings_cmp.bpub_qr_scan_title
import kekmech.ru.ui_icons.MpeiIcons
import kekmech.ru.ui_kit_buttons.MpeiPrimaryButton
import kekmech.ru.ui_kit_buttons.MpeiSecondaryButton
import kekmech.ru.ui_kit_topappbar.TopAppBar
import kekmech.ru.ui_theme.theme.MpeixTheme
import org.jetbrains.compose.resources.stringResource

private val MaxContentWidth = 520.dp
private val ScreenHorizontalPadding = 16.dp
private val ScreenVerticalPadding = 16.dp
private val SectionSpacing = 16.dp
private val CardCornerRadius = 12.dp
private val CardBorderWidth = 1.dp
private val CardPadding = 16.dp
private val CardContentSpacing = 12.dp
private val PreviewHeight = 280.dp
private val PreviewFooterPaddingHorizontal = 14.dp
private val PreviewFooterPaddingVertical = 12.dp
private val PreviewFooterSpacing = 10.dp
private val FallbackIconTileSize = 48.dp
private val FallbackIconTileRadius = 12.dp
private val FallbackIconSize = 24.dp
private val FallbackPadding = 24.dp
private val FallbackSpacing = 12.dp
private val BracketStrokeWidth = 2.5.dp
private val BracketArmLength = 28.dp
private val FieldCornerRadius = 10.dp
private val BannerCornerRadius = 10.dp
private val BannerStartPadding = 12.dp
private val BannerEndPadding = 4.dp
private val BannerVerticalPadding = 6.dp
private val BannerSpacing = 10.dp
private val HintSpacing = 8.dp
private val HintIconSize = 16.dp
private val ActionIconSize = 20.dp
private val InlineIconSize = 18.dp
private val MinTouchTarget = 48.dp

private const val VIEWFINDER_FRACTION = 0.62f
private const val ERROR_BORDER_ALPHA = 0.35f
private const val OLED_ERROR_BORDER_ALPHA = 0.6f
private const val SUCCESS_BORDER_ALPHA = 0.35f
private const val OLED_SUCCESS_BORDER_ALPHA = 0.6f
private const val DISABLED_BORDER_ALPHA = 0.5f

private const val URL_PLACEHOLDER = "https://bars.mpei.ru/..."

/**
 * QR attendance scanner screen with live camera preview, engineering corner viewfinder brackets,
 * graceful manual URL fallback, and strict [QrAttendanceParser] validation.
 */
@Composable
public fun QrScannerScreen(
    onOpenPortal: (url: String, title: String) -> Unit,
    onBack: () -> Unit,
) {
    val palette = MpeixTheme.palette
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    var manualFallbackRequired by remember { mutableStateOf(false) }
    var manualUrl by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }
    var portalOpened by remember { mutableStateOf(false) }

    val handlePayload: (String) -> Unit = { raw ->
        if (!portalOpened) {
            when (val result = QrAttendanceParser.parse(raw)) {
                is QrParseResult.ValidPortalUrl -> {
                    portalOpened = true
                    validationError = null
                    focusManager.clearFocus()
                    keyboardController?.hide()
                    onOpenPortal(result.url, result.title)
                }
                is QrParseResult.Invalid -> {
                    validationError = result.reason
                }
            }
        }
    }

    val submitManual: () -> Unit = {
        if (!portalOpened && manualUrl.isNotBlank()) {
            handlePayload(manualUrl)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .imePadding(),
    ) {
        TopAppBar(
            title = stringResource(Res.string.bpub_qr_scan_title),
            navigationIcon = {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.sizeIn(minWidth = MinTouchTarget, minHeight = MinTouchTarget),
                ) {
                    Icon(
                        imageVector = MpeiIcons.Back,
                        contentDescription = stringResource(Res.string.bpub_cd_back),
                        tint = palette.content,
                        modifier = Modifier.size(ActionIconSize),
                    )
                }
            },
            windowInsets = WindowInsets(0, 0, 0, 0),
            showDivider = true,
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = MaxContentWidth)
                    .padding(
                        horizontal = ScreenHorizontalPadding,
                        vertical = ScreenVerticalPadding,
                    ),
                verticalArrangement = Arrangement.spacedBy(SectionSpacing),
            ) {
                if (manualFallbackRequired) {
                    CameraFallbackCard()
                } else {
                    CameraPreviewCard(
                        onCodeScanned = handlePayload,
                        onManualFallbackRequired = { manualFallbackRequired = true },
                    )
                }

                AnimatedVisibility(
                    visible = validationError != null,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut(),
                ) {
                    validationError?.let { reason ->
                        ValidationErrorBanner(
                            reason = reason,
                            onDismiss = { validationError = null },
                        )
                    }
                }

                AnimatedVisibility(
                    visible = portalOpened,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut(),
                ) {
                    PortalOpenedCard(
                        onScanAgain = {
                            portalOpened = false
                            validationError = null
                        },
                    )
                }

                ManualEntryCard(
                    value = manualUrl,
                    isError = validationError != null,
                    submitEnabled = manualUrl.isNotBlank() && !portalOpened,
                    onValueChange = { updated ->
                        if (updated != manualUrl) {
                            manualUrl = updated
                            portalOpened = false
                        }
                        if (validationError != null) {
                            validationError = null
                        }
                    },
                    onClear = {
                        manualUrl = ""
                        validationError = null
                        portalOpened = false
                    },
                    onSubmit = submitManual,
                )

                SecurityHintRow()
            }
        }
    }
}

@Composable
private fun CameraPreviewCard(
    onCodeScanned: (String) -> Unit,
    onManualFallbackRequired: () -> Unit,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(CardCornerRadius),
        color = palette.surface,
        border = BorderStroke(CardBorderWidth, palette.outline),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(PreviewHeight)
                    .clip(RoundedCornerShape(topStart = CardCornerRadius, topEnd = CardCornerRadius))
                    .background(palette.surfacePlus2),
            ) {
                QrScannerView(
                    onCodeScanned = onCodeScanned,
                    onManualFallbackRequired = onManualFallbackRequired,
                    modifier = Modifier.fillMaxSize(),
                )
                ViewfinderBrackets(
                    color = palette.primary,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            HorizontalDivider(thickness = CardBorderWidth, color = palette.outline)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = PreviewFooterPaddingHorizontal,
                        vertical = PreviewFooterPaddingVertical,
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(PreviewFooterSpacing),
            ) {
                Icon(
                    imageVector = MpeiIcons.QrCode,
                    contentDescription = null,
                    tint = palette.primary,
                    modifier = Modifier.size(InlineIconSize),
                )
                Text(
                    text = stringResource(Res.string.bpub_qr_scan_preview_caption),
                    style = typography.labelBig,
                    color = palette.contentVariant,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun ViewfinderBrackets(
    color: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val frameSide = minOf(size.width, size.height) * VIEWFINDER_FRACTION
        val left = (size.width - frameSide) / 2f
        val top = (size.height - frameSide) / 2f
        val right = left + frameSide
        val bottom = top + frameSide
        val strokePx = BracketStrokeWidth.toPx()
        val armPx = minOf(BracketArmLength.toPx(), frameSide / 3f)

        // Top-left
        drawLine(color, Offset(left, top), Offset(left + armPx, top), strokePx, StrokeCap.Square)
        drawLine(color, Offset(left, top), Offset(left, top + armPx), strokePx, StrokeCap.Square)
        // Top-right
        drawLine(color, Offset(right - armPx, top), Offset(right, top), strokePx, StrokeCap.Square)
        drawLine(color, Offset(right, top), Offset(right, top + armPx), strokePx, StrokeCap.Square)
        // Bottom-left
        drawLine(color, Offset(left, bottom - armPx), Offset(left, bottom), strokePx, StrokeCap.Square)
        drawLine(color, Offset(left, bottom), Offset(left + armPx, bottom), strokePx, StrokeCap.Square)
        // Bottom-right
        drawLine(color, Offset(right - armPx, bottom), Offset(right, bottom), strokePx, StrokeCap.Square)
        drawLine(color, Offset(right, bottom - armPx), Offset(right, bottom), strokePx, StrokeCap.Square)
    }
}

@Composable
private fun CameraFallbackCard() {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite },
        shape = RoundedCornerShape(CardCornerRadius),
        color = palette.surface,
        border = BorderStroke(CardBorderWidth, palette.outline),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(FallbackPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(FallbackSpacing),
        ) {
            Box(
                modifier = Modifier
                    .size(FallbackIconTileSize)
                    .background(
                        color = palette.surfacePlus2,
                        shape = RoundedCornerShape(FallbackIconTileRadius),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = MpeiIcons.Info,
                    contentDescription = null,
                    tint = palette.primary,
                    modifier = Modifier.size(FallbackIconSize),
                )
            }
            Text(
                text = stringResource(Res.string.bpub_qr_scan_fallback_title),
                style = typography.paragraphBigAccent,
                color = palette.content,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(Res.string.bpub_qr_scan_fallback_message),
                style = typography.paragraphNormal,
                color = palette.contentVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun ValidationErrorBanner(
    reason: String,
    onDismiss: () -> Unit,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography
    val borderAlpha = if (palette.isOled) OLED_ERROR_BORDER_ALPHA else ERROR_BORDER_ALPHA

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite },
        shape = RoundedCornerShape(BannerCornerRadius),
        color = palette.errorContainer,
        contentColor = palette.onErrorContainer,
        border = BorderStroke(CardBorderWidth, palette.error.copy(alpha = borderAlpha)),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = BannerStartPadding,
                    end = BannerEndPadding,
                    top = BannerVerticalPadding,
                    bottom = BannerVerticalPadding,
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(BannerSpacing),
        ) {
            Icon(
                imageVector = MpeiIcons.Error,
                contentDescription = null,
                tint = palette.onErrorContainer,
                modifier = Modifier.size(InlineIconSize),
            )
            Text(
                text = reason,
                style = typography.paragraphNormal,
                color = palette.onErrorContainer,
                modifier = Modifier.weight(1f),
            )
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.sizeIn(minWidth = MinTouchTarget, minHeight = MinTouchTarget),
            ) {
                Icon(
                    imageVector = MpeiIcons.Close,
                    contentDescription = stringResource(Res.string.bpub_qr_scan_cd_dismiss_error),
                    tint = palette.onErrorContainer,
                    modifier = Modifier.size(InlineIconSize),
                )
            }
        }
    }
}

@Composable
private fun PortalOpenedCard(
    onScanAgain: () -> Unit,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography
    val borderAlpha = if (palette.isOled) OLED_SUCCESS_BORDER_ALPHA else SUCCESS_BORDER_ALPHA

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite },
        shape = RoundedCornerShape(CardCornerRadius),
        color = palette.greenBgMarkColor,
        contentColor = palette.greenMarkColor,
        border = BorderStroke(CardBorderWidth, palette.greenMarkColor.copy(alpha = borderAlpha)),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(CardPadding),
            verticalArrangement = Arrangement.spacedBy(CardContentSpacing),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(BannerSpacing),
            ) {
                Icon(
                    imageVector = MpeiIcons.Check,
                    contentDescription = null,
                    tint = palette.greenMarkColor,
                    modifier = Modifier.size(InlineIconSize),
                )
                Text(
                    text = stringResource(Res.string.bpub_qr_scan_portal_opened),
                    style = typography.paragraphNormalAccent,
                    color = palette.greenMarkColor,
                    modifier = Modifier.weight(1f),
                )
            }
            MpeiSecondaryButton(
                text = stringResource(Res.string.bpub_qr_scan_again),
                onClick = onScanAgain,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun ManualEntryCard(
    value: String,
    isError: Boolean,
    submitEnabled: Boolean,
    onValueChange: (String) -> Unit,
    onClear: () -> Unit,
    onSubmit: () -> Unit,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(CardCornerRadius),
        color = palette.surface,
        border = BorderStroke(CardBorderWidth, palette.outline),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(CardPadding),
            verticalArrangement = Arrangement.spacedBy(CardContentSpacing),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(HintSpacing),
            ) {
                Icon(
                    imageVector = MpeiIcons.QrCode,
                    contentDescription = null,
                    tint = palette.contentVariant,
                    modifier = Modifier.size(InlineIconSize),
                )
                Text(
                    text = stringResource(Res.string.bpub_qr_scan_manual_title),
                    style = typography.paragraphNormalAccent,
                    color = palette.content,
                )
            }

            OutlinedTextField(
                value = value,
                onValueChange = onValueChange,
                placeholder = {
                    Text(
                        text = URL_PLACEHOLDER,
                        style = typography.paragraphNormal,
                        color = palette.contentVariant,
                    )
                },
                singleLine = true,
                isError = isError,
                shape = RoundedCornerShape(FieldCornerRadius),
                trailingIcon = if (value.isNotEmpty()) {
                    {
                        IconButton(
                            onClick = onClear,
                            modifier = Modifier.sizeIn(
                                minWidth = MinTouchTarget,
                                minHeight = MinTouchTarget,
                            ),
                        ) {
                            Icon(
                                imageVector = MpeiIcons.Close,
                                contentDescription = stringResource(Res.string.bpub_qr_scan_cd_clear),
                                tint = palette.contentVariant,
                                modifier = Modifier.size(InlineIconSize),
                            )
                        }
                    }
                } else {
                    null
                },
                keyboardOptions = KeyboardOptions(
                    autoCorrectEnabled = false,
                    keyboardType = KeyboardType.Uri,
                    imeAction = ImeAction.Go,
                ),
                keyboardActions = KeyboardActions(
                    onGo = { onSubmit() },
                ),
                colors = qrUrlFieldColors(),
                modifier = Modifier.fillMaxWidth(),
            )

            MpeiPrimaryButton(
                text = stringResource(Res.string.bpub_qr_scan_open_button),
                onClick = onSubmit,
                enabled = submitEnabled,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun SecurityHintRow() {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(HintSpacing),
    ) {
        Icon(
            imageVector = MpeiIcons.Info,
            contentDescription = null,
            tint = palette.contentVariant,
            modifier = Modifier.size(HintIconSize),
        )
        Text(
            text = stringResource(Res.string.bpub_qr_scan_security_hint),
            style = typography.labelNormal,
            color = palette.contentVariant,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun qrUrlFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = MpeixTheme.palette.content,
    unfocusedTextColor = MpeixTheme.palette.content,
    errorTextColor = MpeixTheme.palette.content,
    disabledTextColor = MpeixTheme.palette.contentDisabled,
    focusedContainerColor = MpeixTheme.palette.surfacePlus1,
    unfocusedContainerColor = MpeixTheme.palette.surfacePlus1,
    errorContainerColor = MpeixTheme.palette.surfacePlus1,
    disabledContainerColor = MpeixTheme.palette.surfacePlus2,
    cursorColor = MpeixTheme.palette.primary,
    errorCursorColor = MpeixTheme.palette.error,
    focusedBorderColor = MpeixTheme.palette.primary,
    unfocusedBorderColor = MpeixTheme.palette.outline,
    errorBorderColor = MpeixTheme.palette.error,
    disabledBorderColor = MpeixTheme.palette.outline.copy(alpha = DISABLED_BORDER_ALPHA),
    focusedPlaceholderColor = MpeixTheme.palette.contentVariant,
    unfocusedPlaceholderColor = MpeixTheme.palette.contentVariant,
    focusedTrailingIconColor = MpeixTheme.palette.contentVariant,
    unfocusedTrailingIconColor = MpeixTheme.palette.contentVariant,
    errorTrailingIconColor = MpeixTheme.palette.error,
)
