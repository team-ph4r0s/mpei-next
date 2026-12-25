package kekmech.ru.shared.bars

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import kekmech.ru.ui_theme.theme.MpeixTheme

/**
 * Android implementation of [QrScannerView] with zero GMS, MLKit, or Firebase dependencies.
 *
 * Immediately triggers [onManualFallbackRequired] so [QrScannerScreen] transitions seamlessly
 * into its built-in manual BARS link entry card across all Android distributions
 * (RuStore, Huawei, GrapheneOS, OnePlus, and standard AOSP builds).
 */
@Composable
public actual fun QrScannerView(
    onCodeScanned: (String) -> Unit,
    onManualFallbackRequired: () -> Unit,
    modifier: Modifier,
) {
    val latestOnManualFallbackRequired by rememberUpdatedState(onManualFallbackRequired)

    LaunchedEffect(Unit) {
        latestOnManualFallbackRequired()
    }

    Box(
        modifier = modifier.background(MpeixTheme.palette.surfacePlus2),
    )
}
