package kekmech.ru.ui_theme.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import kekmech.ru.ui_theme.color.DarkMpeixPalette
import kekmech.ru.ui_theme.color.LightMpeixPalette
import kekmech.ru.ui_theme.color.MpeixPalette
import kekmech.ru.ui_theme.color.OledMpeixPalette
import kekmech.ru.ui_theme.typography.MpeixTypography
import kekmech.ru.ui_theme.typography.rememberRobotoFontFamily

public enum class MpeixThemeStyle {
    LIGHT,
    DARK,
    OLED,
}

private fun MpeixPalette.toColorScheme(): ColorScheme =
    if (isDark) {
        darkColorScheme(
            primary = primary,
            onPrimary = contentAccent,
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            inversePrimary = primary,
            secondary = secondary,
            onSecondary = contentAccent,
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = onSecondaryContainer,
            tertiary = tertiary,
            onTertiary = contentAccent,
            tertiaryContainer = classesTypeLectureBg,
            onTertiaryContainer = classesTypeLecture,
            background = background,
            onBackground = content,
            surface = surface,
            onSurface = content,
            surfaceVariant = surfacePlus3,
            onSurfaceVariant = contentVariant,
            surfaceContainerLowest = background,
            surfaceContainerLow = surface,
            surfaceContainer = surfacePlus1,
            surfaceContainerHigh = surfacePlus2,
            surfaceContainerHighest = surfacePlus3,
            outline = outline,
            outlineVariant = outline.copy(alpha = 0.5f),
            error = error,
            onError = onError,
            errorContainer = errorContainer,
            onErrorContainer = onErrorContainer,
        )
    } else {
        lightColorScheme(
            primary = primary,
            onPrimary = contentAccent,
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            inversePrimary = primary,
            secondary = secondary,
            onSecondary = contentAccent,
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = onSecondaryContainer,
            tertiary = tertiary,
            onTertiary = contentAccent,
            tertiaryContainer = classesTypeLectureBg,
            onTertiaryContainer = classesTypeLecture,
            background = background,
            onBackground = content,
            surface = surface,
            onSurface = content,
            surfaceVariant = surfacePlus3,
            onSurfaceVariant = contentVariant,
            surfaceContainerLowest = background,
            surfaceContainerLow = surface,
            surfaceContainer = surfacePlus1,
            surfaceContainerHigh = surfacePlus2,
            surfaceContainerHighest = surfacePlus3,
            outline = outline,
            outlineVariant = outline.copy(alpha = 0.5f),
            error = error,
            onError = onError,
            errorContainer = errorContainer,
            onErrorContainer = onErrorContainer,
        )
    }

private val LightColorScheme: ColorScheme = LightMpeixPalette.toColorScheme()
private val DarkColorScheme: ColorScheme = DarkMpeixPalette.toColorScheme()
private val OledColorScheme: ColorScheme = OledMpeixPalette.toColorScheme()

@Composable
public fun MpeixTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MpeixTheme(
        themeStyle = if (darkTheme) MpeixThemeStyle.DARK else MpeixThemeStyle.LIGHT,
        content = content,
    )
}

@Composable
public fun MpeixTheme(
    themeStyle: MpeixThemeStyle,
    content: @Composable () -> Unit,
) {
    val palette = when (themeStyle) {
        MpeixThemeStyle.LIGHT -> LightMpeixPalette
        MpeixThemeStyle.DARK -> DarkMpeixPalette
        MpeixThemeStyle.OLED -> OledMpeixPalette
    }
    val colorScheme = when (themeStyle) {
        MpeixThemeStyle.LIGHT -> LightColorScheme
        MpeixThemeStyle.DARK -> DarkColorScheme
        MpeixThemeStyle.OLED -> OledColorScheme
    }
    val fontFamily = rememberRobotoFontFamily()
    val typography = remember(fontFamily) { MpeixTypography(fontFamily) }

    SystemBarsEffect(darkTheme = palette.isDark)

    CompositionLocalProvider(
        LocalMpeixPalette provides palette,
        LocalMpeixTypography provides typography,
        LocalMpeixThemeStyle provides themeStyle,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = remember(typography) {
                Typography(
                    headlineLarge = typography.header1,
                    headlineMedium = typography.header2,
                    headlineSmall = typography.header4,
                    titleLarge = typography.header3,
                    titleMedium = typography.paragraphBigAccent,
                    titleSmall = typography.paragraphNormalAccent,
                    bodyLarge = typography.paragraphBig,
                    bodyMedium = typography.paragraphNormal,
                    bodySmall = typography.labelBig,
                    labelLarge = typography.labelBig,
                    labelMedium = typography.labelNormal,
                    labelSmall = typography.labelMini,
                )
            },
            content = content,
        )
    }
}

public object MpeixTheme {

    public val palette: MpeixPalette
        @Composable
        @ReadOnlyComposable
        get() = LocalMpeixPalette.current

    public val typography: MpeixTypography
        @Composable
        @ReadOnlyComposable
        get() = LocalMpeixTypography.current

    public val themeStyle: MpeixThemeStyle
        @Composable
        @ReadOnlyComposable
        get() = LocalMpeixThemeStyle.current

    public val isOled: Boolean
        @Composable
        @ReadOnlyComposable
        get() = LocalMpeixPalette.current.isOled
}

internal val LocalMpeixPalette = staticCompositionLocalOf<MpeixPalette> {
    error("StaticCompositionLocal LocalMpeixPalette not provided")
}

internal val LocalMpeixTypography = staticCompositionLocalOf<MpeixTypography> {
    error("StaticCompositionLocal LocalMpeixTypography not provided")
}

internal val LocalMpeixThemeStyle = staticCompositionLocalOf<MpeixThemeStyle> {
    error("StaticCompositionLocal LocalMpeixThemeStyle not provided")
}
