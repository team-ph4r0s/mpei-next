package kekmech.ru.shared.bars

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** Platform camera preview that scans QR codes and emits raw payloads to [onCodeScanned]. */
@Composable
public expect fun QrScannerView(
    onCodeScanned: (String) -> Unit,
    onManualFallbackRequired: () -> Unit,
    modifier: Modifier = Modifier,
)
