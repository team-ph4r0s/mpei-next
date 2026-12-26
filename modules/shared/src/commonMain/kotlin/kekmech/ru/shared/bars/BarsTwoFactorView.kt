package kekmech.ru.shared.bars

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kekmech.ru.feature_bars_shared.BarsUiState
import kekmech.ru.lib_bars_parser.BarsTwoFactorKind
import kekmech.ru.lib_bars_parser.BarsTwoFactorProvider
import kekmech.ru.res_strings_cmp.Res
import kekmech.ru.res_strings_cmp.bauth_2fa_action_back
import kekmech.ru.res_strings_cmp.bauth_2fa_action_submit
import kekmech.ru.res_strings_cmp.bauth_2fa_code_label
import kekmech.ru.res_strings_cmp.bauth_2fa_code_progress
import kekmech.ru.res_strings_cmp.bauth_2fa_digits
import kekmech.ru.res_strings_cmp.bauth_2fa_provider_section
import kekmech.ru.res_strings_cmp.bauth_2fa_resend_action
import kekmech.ru.res_strings_cmp.bauth_2fa_resend_cooldown
import kekmech.ru.res_strings_cmp.bauth_2fa_subtitle_email
import kekmech.ru.res_strings_cmp.bauth_2fa_subtitle_max
import kekmech.ru.res_strings_cmp.bauth_2fa_subtitle_telegram
import kekmech.ru.res_strings_cmp.bauth_2fa_subtitle_totp
import kekmech.ru.res_strings_cmp.bauth_2fa_subtitle_vk
import kekmech.ru.res_strings_cmp.bauth_2fa_title
import kekmech.ru.ui_icons.MpeiIcons
import kekmech.ru.ui_kit_buttons.MpeiGhostButton
import kekmech.ru.ui_kit_buttons.MpeiPrimaryButton
import kekmech.ru.ui_kit_buttons.MpeiSecondaryButton
import kekmech.ru.ui_theme.theme.MpeixTheme
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

private const val RESEND_COOLDOWN_SECONDS = 60
private const val ONE_SECOND_MS = 1000L
private const val INFO_BORDER_ALPHA = 0.25f
private const val ERROR_BORDER_ALPHA = 0.35f
private const val SELECTED_CHIP_BORDER_ALPHA = 0.4f
private const val DISABLED_ALPHA = 0.5f
private const val WIDE_CODE_THRESHOLD = 5
private const val DIGIT_SPACING_SHORT_SP = 10
private const val DIGIT_SPACING_LONG_SP = 6
private const val TABULAR_NUMERALS = "tnum"

private val HorizontalPadding = 16.dp
private val VerticalPadding = 24.dp
private val SectionSpacing = 16.dp
private val CompactSpacing = 8.dp
private val ActionSpacing = 10.dp
private val BorderWidth = 1.dp
private val BannerCornerRadius = 12.dp
private val InputCornerRadius = 12.dp
private val ChipCornerRadius = 8.dp
private val CooldownCornerRadius = 10.dp
private val CooldownMinHeight = 48.dp
private val BannerIconSize = 18.dp
private val CooldownIconSize = 18.dp
private val BannerPadding = 12.dp

/**
 * Two-factor verification view for BARS sign-in built with MPEI.Hub engineering minimalism tokens.
 *
 * Renders the active verification provider details, optional provider selector chips, a digits-only
 * OTP input limited to [BarsTwoFactorProvider.codeLength], a 60-second resend countdown timer with
 * tabular numerals, info/error banners, and primary/back actions.
 */
@Composable
public fun BarsTwoFactorView(
    state: BarsUiState.Code,
    onSubmit: (String) -> Unit,
    onResend: (BarsTwoFactorProvider) -> Unit,
    onBack: () -> Unit,
) {
    val palette = MpeixTheme.palette
    val codeLength = state.provider.codeLength.coerceAtLeast(1)

    var code by remember(state.provider.tid) { mutableStateOf("") }
    var resendCycle by remember { mutableIntStateOf(0) }
    var secondsLeft by remember { mutableIntStateOf(RESEND_COOLDOWN_SECONDS) }

    LaunchedEffect(resendCycle) {
        secondsLeft = RESEND_COOLDOWN_SECONDS
        while (secondsLeft > 0) {
            delay(ONE_SECOND_MS)
            secondsLeft -= 1
        }
    }

    val canSubmit = !state.busy && code.length == codeLength
    val triggerResend: (BarsTwoFactorProvider) -> Unit = { provider ->
        if (!state.busy) {
            onResend(provider)
            resendCycle += 1
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = HorizontalPadding, vertical = VerticalPadding),
        verticalArrangement = Arrangement.spacedBy(SectionSpacing),
    ) {
        Spacer(modifier = Modifier.height(CompactSpacing))

        TwoFactorHeader(
            provider = state.provider,
            codeLength = codeLength,
        )

        state.info?.takeIf(String::isNotBlank)?.let { infoText ->
            StatusBanner(
                text = infoText,
                icon = MpeiIcons.Info,
                containerColor = palette.primaryContainer,
                contentColor = palette.onPrimaryContainer,
                borderColor = palette.primary.copy(alpha = INFO_BORDER_ALPHA),
                liveRegionMode = LiveRegionMode.Polite,
            )
        }

        state.error?.takeIf(String::isNotBlank)?.let { errorText ->
            StatusBanner(
                text = localizedBarsError(errorText),
                icon = MpeiIcons.Error,
                containerColor = palette.errorContainer,
                contentColor = palette.onErrorContainer,
                borderColor = palette.error.copy(alpha = ERROR_BORDER_ALPHA),
                liveRegionMode = LiveRegionMode.Assertive,
            )
        }

        if (state.page.providers.size > 1) {
            ProviderSelectorRow(
                providers = state.page.providers,
                selectedProvider = state.provider,
                enabled = !state.busy,
                onSelectProvider = { provider ->
                    if (provider.tid != state.provider.tid) {
                        triggerResend(provider)
                    }
                },
            )
        }

        OtpCodeField(
            code = code,
            codeLength = codeLength,
            enabled = !state.busy,
            isError = !state.error.isNullOrBlank(),
            onCodeChange = { typed ->
                code = typed.filter(Char::isDigit).take(codeLength)
            },
            onDone = {
                if (canSubmit) {
                    onSubmit(code)
                }
            },
        )

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(ActionSpacing),
        ) {
            MpeiPrimaryButton(
                text = stringResource(Res.string.bauth_2fa_action_submit),
                onClick = { onSubmit(code) },
                enabled = canSubmit,
                isLoading = state.busy,
                modifier = Modifier.fillMaxWidth(),
            )

            ResendActionBlock(
                secondsLeft = secondsLeft,
                busy = state.busy,
                onResend = { triggerResend(state.provider) },
            )

            MpeiGhostButton(
                text = stringResource(Res.string.bauth_2fa_action_back),
                onClick = onBack,
                enabled = !state.busy,
                leadingIcon = {
                    Icon(
                        imageVector = MpeiIcons.Back,
                        contentDescription = null,
                    )
                },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun TwoFactorHeader(
    provider: BarsTwoFactorProvider,
    codeLength: Int,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(CompactSpacing),
    ) {
        Text(
            text = stringResource(Res.string.bauth_2fa_title),
            style = typography.header2,
            color = palette.content,
        )
        Text(
            text = providerSubtitle(provider.kind, codeLength),
            style = typography.paragraphNormal,
            color = palette.contentVariant,
        )
    }
}

@Composable
private fun StatusBanner(
    text: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    borderColor: Color,
    liveRegionMode: LiveRegionMode,
) {
    val typography = MpeixTheme.typography

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .semantics { liveRegion = liveRegionMode },
        shape = RoundedCornerShape(BannerCornerRadius),
        color = containerColor,
        contentColor = contentColor,
        border = BorderStroke(BorderWidth, borderColor),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(BannerPadding),
            horizontalArrangement = Arrangement.spacedBy(ActionSpacing),
            verticalAlignment = Alignment.Top,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(BannerIconSize),
            )
            Text(
                text = text,
                style = typography.paragraphNormal,
                color = contentColor,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun ProviderSelectorRow(
    providers: List<BarsTwoFactorProvider>,
    selectedProvider: BarsTwoFactorProvider,
    enabled: Boolean,
    onSelectProvider: (BarsTwoFactorProvider) -> Unit,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(CompactSpacing),
    ) {
        Text(
            text = stringResource(Res.string.bauth_2fa_provider_section),
            style = typography.labelNormal,
            color = palette.contentVariant,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(CompactSpacing),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            providers.forEach { provider ->
                val selected = provider.tid == selectedProvider.tid
                FilterChip(
                    selected = selected,
                    onClick = { onSelectProvider(provider) },
                    enabled = enabled,
                    label = {
                        Text(
                            text = providerChipLabel(provider.kind),
                            style = typography.labelBig,
                            maxLines = 1,
                        )
                    },
                    shape = RoundedCornerShape(ChipCornerRadius),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = enabled,
                        selected = selected,
                        borderColor = palette.outline,
                        selectedBorderColor = palette.primary.copy(alpha = SELECTED_CHIP_BORDER_ALPHA),
                        disabledBorderColor = palette.outline.copy(alpha = DISABLED_ALPHA),
                        disabledSelectedBorderColor = palette.primary.copy(alpha = DISABLED_ALPHA),
                        borderWidth = BorderWidth,
                        selectedBorderWidth = BorderWidth,
                    ),
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = palette.surface,
                        labelColor = palette.contentVariant,
                        selectedContainerColor = palette.primaryContainer,
                        selectedLabelColor = palette.onPrimaryContainer,
                        disabledContainerColor = palette.surfacePlus2,
                        disabledLabelColor = palette.contentDisabled,
                        disabledSelectedContainerColor = palette.primaryContainer.copy(alpha = DISABLED_ALPHA),
                    ),
                )
            }
        }
    }
}

@Composable
private fun OtpCodeField(
    code: String,
    codeLength: Int,
    enabled: Boolean,
    isError: Boolean,
    onCodeChange: (String) -> Unit,
    onDone: () -> Unit,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography
    val letterSpacing = if (codeLength > WIDE_CODE_THRESHOLD) {
        DIGIT_SPACING_LONG_SP.sp
    } else {
        DIGIT_SPACING_SHORT_SP.sp
    }
    val codeTextStyle = typography.numericBig.copy(
        textAlign = TextAlign.Center,
        letterSpacing = letterSpacing,
        fontFeatureSettings = TABULAR_NUMERALS,
    )

    OutlinedTextField(
        value = code,
        onValueChange = onCodeChange,
        modifier = Modifier.fillMaxWidth(),
        enabled = enabled,
        isError = isError,
        singleLine = true,
        shape = RoundedCornerShape(InputCornerRadius),
        textStyle = codeTextStyle,
        label = {
            Text(
                text = stringResource(Res.string.bauth_2fa_code_label),
                style = typography.labelBig,
            )
        },
        placeholder = {
            Text(
                text = "0".repeat(codeLength),
                style = codeTextStyle,
                color = palette.contentDisabled,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        supportingText = {
            Text(
                text = stringResource(Res.string.bauth_2fa_code_progress, code.length, codeLength),
                style = typography.numericSmall.copy(fontFeatureSettings = TABULAR_NUMERALS),
                textAlign = TextAlign.End,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Number,
            imeAction = ImeAction.Done,
        ),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = palette.content,
            unfocusedTextColor = palette.content,
            disabledTextColor = palette.contentDisabled,
            errorTextColor = palette.content,
            focusedContainerColor = palette.surface,
            unfocusedContainerColor = palette.surface,
            disabledContainerColor = palette.surfacePlus2,
            errorContainerColor = palette.surface,
            cursorColor = palette.primary,
            errorCursorColor = palette.error,
            focusedBorderColor = palette.primary,
            unfocusedBorderColor = palette.outline,
            disabledBorderColor = palette.outline.copy(alpha = DISABLED_ALPHA),
            errorBorderColor = palette.error,
            focusedLabelColor = palette.primary,
            unfocusedLabelColor = palette.contentVariant,
            disabledLabelColor = palette.contentDisabled,
            errorLabelColor = palette.error,
            focusedSupportingTextColor = palette.contentVariant,
            unfocusedSupportingTextColor = palette.contentVariant,
            disabledSupportingTextColor = palette.contentDisabled,
            errorSupportingTextColor = palette.error,
        ),
    )
}

@Composable
private fun ResendActionBlock(
    secondsLeft: Int,
    busy: Boolean,
    onResend: () -> Unit,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography

    if (secondsLeft > 0) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = CooldownMinHeight),
            shape = RoundedCornerShape(CooldownCornerRadius),
            color = palette.surfacePlus2,
            border = BorderStroke(BorderWidth, palette.outline.copy(alpha = DISABLED_ALPHA)),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = HorizontalPadding, vertical = BannerPadding),
                horizontalArrangement = Arrangement.spacedBy(CompactSpacing, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = MpeiIcons.Clock,
                    contentDescription = null,
                    tint = palette.contentVariant,
                    modifier = Modifier.size(CooldownIconSize),
                )
                Text(
                    text = stringResource(Res.string.bauth_2fa_resend_cooldown, secondsLeft),
                    style = typography.labelBig.copy(fontFeatureSettings = TABULAR_NUMERALS),
                    color = palette.contentVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    } else {
        MpeiSecondaryButton(
            text = stringResource(Res.string.bauth_2fa_resend_action),
            onClick = onResend,
            enabled = !busy,
            leadingIcon = {
                Icon(
                    imageVector = MpeiIcons.Refresh,
                    contentDescription = null,
                )
            },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

private fun providerChipLabel(kind: BarsTwoFactorKind): String =
    when (kind) {
        BarsTwoFactorKind.MAX -> "MAX"
        BarsTwoFactorKind.EMAIL -> "Email"
        BarsTwoFactorKind.TOTP -> "TOTP"
        BarsTwoFactorKind.TELEGRAM -> "Telegram"
        BarsTwoFactorKind.VK -> "VK"
    }

@Composable
private fun providerSubtitle(kind: BarsTwoFactorKind, codeLength: Int): String {
    val digits = pluralStringResource(Res.plurals.bauth_2fa_digits, codeLength, codeLength)
    return when (kind) {
        BarsTwoFactorKind.MAX -> stringResource(Res.string.bauth_2fa_subtitle_max, digits)
        BarsTwoFactorKind.EMAIL -> stringResource(Res.string.bauth_2fa_subtitle_email, digits)
        BarsTwoFactorKind.TOTP -> stringResource(Res.string.bauth_2fa_subtitle_totp, digits)
        BarsTwoFactorKind.TELEGRAM -> stringResource(Res.string.bauth_2fa_subtitle_telegram, digits)
        BarsTwoFactorKind.VK -> stringResource(Res.string.bauth_2fa_subtitle_vk, digits)
    }
}
