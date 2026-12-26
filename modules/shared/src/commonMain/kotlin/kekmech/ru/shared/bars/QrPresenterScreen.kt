@file:OptIn(ExperimentalMaterial3Api::class)

package kekmech.ru.shared.bars

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kekmech.ru.feature_bars_shared.QrMatrix
import kekmech.ru.feature_bars_shared.QrMatrixEncoder
import kekmech.ru.lib_bars_client.QrAttendanceParser
import kekmech.ru.lib_bars_client.QrParseResult
import kekmech.ru.res_strings_cmp.Res
import kekmech.ru.res_strings_cmp.bpub_cd_back
import kekmech.ru.res_strings_cmp.bpub_qr_pres_cd_clear
import kekmech.ru.res_strings_cmp.bpub_qr_pres_cd_code
import kekmech.ru.res_strings_cmp.bpub_qr_pres_copied
import kekmech.ru.res_strings_cmp.bpub_qr_pres_copy
import kekmech.ru.res_strings_cmp.bpub_qr_pres_empty_message
import kekmech.ru.res_strings_cmp.bpub_qr_pres_light_card_hint
import kekmech.ru.res_strings_cmp.bpub_qr_pres_share
import kekmech.ru.res_strings_cmp.bpub_qr_pres_show_students
import kekmech.ru.res_strings_cmp.bpub_qr_pres_title
import kekmech.ru.res_strings_cmp.bpub_qr_pres_too_long
import kekmech.ru.res_strings_cmp.bpub_qr_pres_url_hint
import kekmech.ru.res_strings_cmp.bpub_qr_pres_url_label
import kekmech.ru.res_strings_cmp.bpub_qr_pres_version_caption
import kekmech.ru.ui_icons.MpeiIcons
import kekmech.ru.ui_kit_topappbar.TopAppBar
import kekmech.ru.ui_theme.theme.MpeixTheme
import kotlin.math.floor
import kotlin.math.min
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource

private val ScreenPadding = 16.dp
private val SectionSpacing = 16.dp
private val CardCornerRadius = 12.dp
private val QrCardCornerRadius = 16.dp
private val QrCardPadding = 20.dp
private val QrCanvasMaxSize = 320.dp
private val InputCornerRadius = 12.dp
private val ButtonCornerRadius = 10.dp
private val CardBorderWidth = 1.dp
private val MinTouchTarget = 48.dp
private val ActionIconSize = 20.dp
private val ButtonIconSize = 18.dp
private val ButtonIconSpacing = 6.dp
private val ButtonHorizontalPadding = 12.dp
private val ButtonVerticalPadding = 12.dp
private val ActionRowSpacing = 12.dp
private val CaptionSpacing = 6.dp
private val EmptyCardPadding = 20.dp
private val EmptyCardSpacing = 12.dp
private val EmptyIconContainerSize = 48.dp
private val EmptyIconContainerRadius = 12.dp
private val BannerPaddingHorizontal = 14.dp
private val BannerPaddingVertical = 12.dp
private val BannerIconSpacing = 10.dp
private val HintIconSize = 16.dp
private val HintIconSpacing = 8.dp
private val HintTopOffset = 2.dp

private const val QUIET_ZONE_MODULES = 4
private const val INPUT_MIN_LINES = 1
private const val INPUT_MAX_LINES = 3
private const val COPY_FEEDBACK_DURATION_MS = 2_000L
private const val TABULAR_NUMS = "tnum"
private const val ERROR_BORDER_ALPHA = 0.35f
private const val OLED_ERROR_BORDER_ALPHA = 0.6f

private const val URL_PLACEHOLDER = "https://bars.mpei.ru/..."

private sealed interface QrPresenterState {
    data object Empty : QrPresenterState

    data class Invalid(val reason: String) : QrPresenterState

    data object TooLong : QrPresenterState

    data class Ready(
        val url: String,
        val title: String,
        val matrix: QrMatrix,
    ) : QrPresenterState
}

/**
 * Presenter screen that validates a `bars.mpei.ru` attendance link and renders it
 * as a crisp high-contrast QR code suitable for projection or showing to students.
 *
 * The QR card always uses a pure white background with black modules and a mandatory
 * 4-module quiet zone regardless of Light, Soft Dark, or OLED True Black theme.
 */
@Composable
public fun QrPresenterScreen(
    initialUrl: String = "",
    onShareUrl: (String) -> Unit = {},
    onBack: () -> Unit,
) {
    val palette = MpeixTheme.palette
    var inputUrl by remember(initialUrl) { mutableStateOf(initialUrl) }
    var copiedUrl by remember { mutableStateOf<String?>(null) }

    val presenterState = remember(inputUrl) { resolvePresenterState(inputUrl) }

    LaunchedEffect(copiedUrl) {
        if (copiedUrl != null) {
            delay(COPY_FEEDBACK_DURATION_MS)
            copiedUrl = null
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .imePadding(),
    ) {
        QrPresenterTopBar(onBack = onBack)
        QrPresenterBody(
            inputUrl = inputUrl,
            state = presenterState,
            copiedUrl = copiedUrl,
            onInputChange = { updated ->
                inputUrl = updated
                if (copiedUrl != null) {
                    copiedUrl = null
                }
            },
            onCopied = { url -> copiedUrl = url },
            onShareUrl = onShareUrl,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        )
    }
}

private fun resolvePresenterState(rawInput: String): QrPresenterState {
    if (rawInput.isBlank()) return QrPresenterState.Empty
    return when (val parsed = QrAttendanceParser.parse(rawInput)) {
        is QrParseResult.Invalid -> QrPresenterState.Invalid(parsed.reason)
        is QrParseResult.ValidPortalUrl -> {
            val matrix = QrMatrixEncoder.encode(parsed.url)
            if (matrix == null) {
                QrPresenterState.TooLong
            } else {
                QrPresenterState.Ready(
                    url = parsed.url,
                    title = parsed.title,
                    matrix = matrix,
                )
            }
        }
    }
}

@Composable
private fun QrPresenterTopBar(onBack: () -> Unit) {
    val palette = MpeixTheme.palette
    TopAppBar(
        title = stringResource(Res.string.bpub_qr_pres_title),
        navigationIcon = {
            IconButton(
                onClick = onBack,
                modifier = Modifier.sizeIn(minWidth = MinTouchTarget, minHeight = MinTouchTarget),
            ) {
                Icon(
                    imageVector = MpeiIcons.Back,
                    contentDescription = stringResource(Res.string.bpub_cd_back),
                    modifier = Modifier.size(ActionIconSize),
                    tint = palette.content,
                )
            }
        },
        windowInsets = WindowInsets(0, 0, 0, 0),
        showDivider = true,
    )
}

@Suppress("DEPRECATION")
@Composable
private fun QrPresenterBody(
    inputUrl: String,
    state: QrPresenterState,
    copiedUrl: String?,
    onInputChange: (String) -> Unit,
    onCopied: (String) -> Unit,
    onShareUrl: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val clipboardManager = LocalClipboardManager.current
    val isError = state is QrPresenterState.Invalid || state is QrPresenterState.TooLong

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(SectionSpacing),
    ) {
        QrUrlInputField(
            value = inputUrl,
            isError = isError,
            onValueChange = onInputChange,
        )
        when (state) {
            QrPresenterState.Empty -> QrEmptyCard()
            is QrPresenterState.Invalid -> QrErrorCard(message = state.reason)
            QrPresenterState.TooLong -> QrErrorCard(message = stringResource(Res.string.bpub_qr_pres_too_long))
            is QrPresenterState.Ready -> QrReadySection(
                state = state,
                isCopied = copiedUrl == state.url,
                onCopy = {
                    clipboardManager.setText(AnnotatedString(state.url))
                    onCopied(state.url)
                },
                onShare = { onShareUrl(state.url) },
            )
        }
    }
}

@Composable
private fun QrUrlInputField(
    value: String,
    isError: Boolean,
    onValueChange: (String) -> Unit,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography
    val focusManager = LocalFocusManager.current

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth(),
        isError = isError,
        minLines = INPUT_MIN_LINES,
        maxLines = INPUT_MAX_LINES,
        shape = RoundedCornerShape(InputCornerRadius),
        textStyle = typography.paragraphNormal.copy(color = palette.content),
        label = {
            Text(
                text = stringResource(Res.string.bpub_qr_pres_url_label),
                style = typography.labelNormal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        placeholder = {
            Text(
                text = URL_PLACEHOLDER,
                style = typography.paragraphNormal,
                color = palette.contentDisabled,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        supportingText = {
            Text(
                text = stringResource(Res.string.bpub_qr_pres_url_hint),
                style = typography.labelNormal,
                color = palette.contentVariant,
            )
        },
        leadingIcon = {
            Icon(
                imageVector = MpeiIcons.QrCode,
                contentDescription = null,
                modifier = Modifier.size(ActionIconSize),
                tint = if (isError) palette.error else palette.contentVariant,
            )
        },
        trailingIcon = if (value.isNotEmpty()) {
            {
                IconButton(
                    onClick = { onValueChange("") },
                    modifier = Modifier.sizeIn(minWidth = MinTouchTarget, minHeight = MinTouchTarget),
                ) {
                    Icon(
                        imageVector = MpeiIcons.Close,
                        contentDescription = stringResource(Res.string.bpub_qr_pres_cd_clear),
                        modifier = Modifier.size(ActionIconSize),
                        tint = palette.contentVariant,
                    )
                }
            }
        } else {
            null
        },
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Uri,
            imeAction = ImeAction.Done,
        ),
        keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
        colors = qrTextFieldColors(),
    )
}

@Composable
private fun qrTextFieldColors(): TextFieldColors {
    val palette = MpeixTheme.palette
    return OutlinedTextFieldDefaults.colors(
        focusedTextColor = palette.content,
        unfocusedTextColor = palette.content,
        errorTextColor = palette.content,
        focusedContainerColor = palette.surfacePlus1,
        unfocusedContainerColor = palette.surfacePlus1,
        errorContainerColor = palette.surfacePlus1,
        cursorColor = palette.primary,
        errorCursorColor = palette.error,
        focusedBorderColor = palette.primary,
        unfocusedBorderColor = palette.outline,
        errorBorderColor = palette.error,
        focusedLabelColor = palette.primary,
        unfocusedLabelColor = palette.contentVariant,
        errorLabelColor = palette.error,
        focusedLeadingIconColor = palette.primary,
        unfocusedLeadingIconColor = palette.contentVariant,
        errorLeadingIconColor = palette.error,
        focusedTrailingIconColor = palette.contentVariant,
        unfocusedTrailingIconColor = palette.contentVariant,
        errorTrailingIconColor = palette.contentVariant,
    )
}

@Composable
private fun QrReadySection(
    state: QrPresenterState.Ready,
    isCopied: Boolean,
    onCopy: () -> Unit,
    onShare: () -> Unit,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(SectionSpacing),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        QrWhiteCard(
            matrix = state.matrix,
            title = state.title,
        )
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(CaptionSpacing),
        ) {
            Text(
                text = stringResource(
                    Res.string.bpub_qr_pres_version_caption,
                    state.matrix.version,
                    state.matrix.size,
                    state.matrix.size,
                ),
                style = typography.numericSmall.copy(fontFeatureSettings = TABULAR_NUMS),
                color = palette.contentVariant,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(Res.string.bpub_qr_pres_show_students),
                style = typography.paragraphNormal,
                color = palette.content,
                textAlign = TextAlign.Center,
            )
        }
        QrActionRow(
            isCopied = isCopied,
            onCopy = onCopy,
            onShare = onShare,
        )
        QrContrastHint()
    }
}

@Composable
private fun QrWhiteCard(
    matrix: QrMatrix,
    title: String,
) {
    val palette = MpeixTheme.palette
    // Intentionally pure white in Light, Soft Dark, and OLED True Black for reliable camera scanning.
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(QrCardCornerRadius),
        color = Color.White,
        border = BorderStroke(CardBorderWidth, palette.outline),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(QrCardPadding),
            contentAlignment = Alignment.Center,
        ) {
            QrMatrixCanvas(
                matrix = matrix,
                contentDescription = stringResource(
                    Res.string.bpub_qr_pres_cd_code,
                    title,
                    matrix.version,
                    matrix.size,
                    matrix.size,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = QrCanvasMaxSize)
                    .aspectRatio(1f),
            )
        }
    }
}

@Composable
private fun QrMatrixCanvas(
    matrix: QrMatrix,
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    Canvas(
        modifier = modifier.semantics { this.contentDescription = contentDescription },
    ) {
        val totalModules = matrix.size + QUIET_ZONE_MODULES * 2
        val canvasPx = min(size.width, size.height)
        val modulePx = floor(canvasPx / totalModules)
        if (modulePx <= 0f) return@Canvas

        val drawnSize = modulePx * totalModules
        val originX = floor((size.width - drawnSize) / 2f)
        val originY = floor((size.height - drawnSize) / 2f)

        drawRect(
            color = Color.White,
            topLeft = Offset(originX, originY),
            size = Size(drawnSize, drawnSize),
        )
        for (row in 0 until matrix.size) {
            drawDarkModuleRow(
                matrix = matrix,
                row = row,
                originX = originX,
                originY = originY,
                modulePx = modulePx,
            )
        }
    }
}

private fun DrawScope.drawDarkModuleRow(
    matrix: QrMatrix,
    row: Int,
    originX: Float,
    originY: Float,
    modulePx: Float,
) {
    val top = originY + (row + QUIET_ZONE_MODULES) * modulePx
    var x = 0
    while (x < matrix.size) {
        if (!matrix.get(x, row)) {
            x++
            continue
        }
        val runStart = x
        while (x < matrix.size && matrix.get(x, row)) {
            x++
        }
        val left = originX + (runStart + QUIET_ZONE_MODULES) * modulePx
        val width = (x - runStart) * modulePx
        drawRect(
            color = Color.Black,
            topLeft = Offset(left, top),
            size = Size(width, modulePx),
        )
    }
}

@Composable
private fun QrActionRow(
    isCopied: Boolean,
    onCopy: () -> Unit,
    onShare: () -> Unit,
) {
    val palette = MpeixTheme.palette
    val buttonShape = RoundedCornerShape(ButtonCornerRadius)
    val contentPadding = PaddingValues(
        horizontal = ButtonHorizontalPadding,
        vertical = ButtonVerticalPadding,
    )
    val zeroElevation = ButtonDefaults.buttonElevation(
        defaultElevation = 0.dp,
        pressedElevation = 0.dp,
        focusedElevation = 0.dp,
        hoveredElevation = 0.dp,
        disabledElevation = 0.dp,
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(ActionRowSpacing),
    ) {
        OutlinedButton(
            onClick = onCopy,
            shape = buttonShape,
            border = BorderStroke(CardBorderWidth, palette.outline),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = palette.surface,
                contentColor = palette.content,
            ),
            elevation = zeroElevation,
            contentPadding = contentPadding,
            modifier = Modifier
                .weight(1f)
                .heightIn(min = MinTouchTarget),
        ) {
            ActionButtonLabel(
                icon = if (isCopied) MpeiIcons.Check else MpeiIcons.Copy,
                text = if (isCopied) {
                    stringResource(Res.string.bpub_qr_pres_copied)
                } else {
                    stringResource(Res.string.bpub_qr_pres_copy)
                },
            )
        }
        Button(
            onClick = onShare,
            shape = buttonShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = palette.primary,
                contentColor = palette.contentAccent,
            ),
            elevation = zeroElevation,
            contentPadding = contentPadding,
            modifier = Modifier
                .weight(1f)
                .heightIn(min = MinTouchTarget),
        ) {
            ActionButtonLabel(
                icon = MpeiIcons.Share,
                text = stringResource(Res.string.bpub_qr_pres_share),
            )
        }
    }
}

@Composable
private fun ActionButtonLabel(
    icon: ImageVector,
    text: String,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(ButtonIconSize),
        )
        Spacer(modifier = Modifier.width(ButtonIconSpacing))
        Text(
            text = text,
            style = MpeixTheme.typography.labelBig,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun QrEmptyCard() {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(CardCornerRadius),
        color = palette.surface,
        border = BorderStroke(CardBorderWidth, palette.outline),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(EmptyCardPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(EmptyCardSpacing),
        ) {
            Box(
                modifier = Modifier
                    .size(EmptyIconContainerSize)
                    .background(
                        color = palette.surfacePlus2,
                        shape = RoundedCornerShape(EmptyIconContainerRadius),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = MpeiIcons.QrCode,
                    contentDescription = null,
                    modifier = Modifier.size(ActionIconSize),
                    tint = palette.contentVariant,
                )
            }
            Text(
                text = stringResource(Res.string.bpub_qr_pres_empty_message),
                style = typography.paragraphNormal,
                color = palette.contentVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun QrErrorCard(message: String) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography
    val borderAlpha = if (palette.isOled) OLED_ERROR_BORDER_ALPHA else ERROR_BORDER_ALPHA

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite },
        shape = RoundedCornerShape(CardCornerRadius),
        color = palette.errorContainer,
        border = BorderStroke(CardBorderWidth, palette.error.copy(alpha = borderAlpha)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = BannerPaddingHorizontal, vertical = BannerPaddingVertical),
            horizontalArrangement = Arrangement.spacedBy(BannerIconSpacing),
            verticalAlignment = Alignment.Top,
        ) {
            Icon(
                imageVector = MpeiIcons.Error,
                contentDescription = null,
                modifier = Modifier
                    .padding(top = HintTopOffset)
                    .size(ActionIconSize),
                tint = palette.onErrorContainer,
            )
            Text(
                text = message,
                style = typography.paragraphNormal,
                color = palette.onErrorContainer,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun QrContrastHint() {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(HintIconSpacing),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(
            imageVector = MpeiIcons.Info,
            contentDescription = null,
            modifier = Modifier
                .padding(top = HintTopOffset)
                .size(HintIconSize),
            tint = palette.contentVariant,
        )
        Text(
            text = stringResource(Res.string.bpub_qr_pres_light_card_hint),
            style = typography.labelNormal,
            color = palette.contentVariant,
            modifier = Modifier.weight(1f),
        )
    }
}
