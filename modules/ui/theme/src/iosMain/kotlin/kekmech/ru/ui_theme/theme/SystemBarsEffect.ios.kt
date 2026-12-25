package kekmech.ru.ui_theme.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import platform.UIKit.UIApplication
import platform.UIKit.UIUserInterfaceStyle
import platform.UIKit.UIWindow
import platform.UIKit.UIWindowScene

@Composable
internal actual fun SystemBarsEffect(darkTheme: Boolean) {
    val style = if (darkTheme) {
        UIUserInterfaceStyle.UIUserInterfaceStyleDark
    } else {
        UIUserInterfaceStyle.UIUserInterfaceStyleLight
    }
    SideEffect {
        UIApplication.sharedApplication.connectedScenes
            .mapNotNull { it as? UIWindowScene }
            .flatMap { it.windows.mapNotNull { w -> w as? UIWindow } }
            .forEach { window -> window.overrideUserInterfaceStyle = style }
    }
}
