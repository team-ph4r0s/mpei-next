package kekmech.ru.shared.bars

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import kekmech.ru.lib_bars_client.BarsCookie

/** Commands dispatched from native portal chrome into the embedded BARS WebView. */
public sealed interface PortalWebCommand {
    public data object Back : PortalWebCommand
    public data object Reload : PortalWebCommand
    public data class InjectGrade(public val value: String) : PortalWebCommand
    public data object MoveNextInput : PortalWebCommand
}

/**
 * Sandboxed web view restricted strictly to `https://bars.mpei.ru` with isolated session cookies
 * and optional dark/OLED stylesheet injection.
 */
@Composable
public expect fun BarsPortalWebView(
    url: String,
    cookies: List<BarsCookie>,
    darkMode: Boolean,
    oledMode: Boolean,
    command: PortalWebCommand?,
    onCommandConsumed: () -> Unit,
    onProgressChange: (Int) -> Unit,
    onUrlChange: (String) -> Unit,
    onSessionExpired: () -> Unit,
    onBlockedNavigation: (String) -> Unit,
    modifier: Modifier = Modifier,
)
