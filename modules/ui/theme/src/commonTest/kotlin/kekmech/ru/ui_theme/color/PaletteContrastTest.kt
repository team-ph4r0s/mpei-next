package kekmech.ru.ui_theme.color

import androidx.compose.ui.graphics.Color
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class PaletteContrastTest {

    private data class ColorPair(
        val name: String,
        val foreground: Color,
        val background: Color,
    )

    private data class NamedPalette(
        val name: String,
        val palette: MpeixPalette,
    )

    private val allPalettes = listOf(
        NamedPalette("LightMpeixPalette", LightMpeixPalette),
        NamedPalette("DarkMpeixPalette", DarkMpeixPalette),
        NamedPalette("OledMpeixPalette", OledMpeixPalette),
    )

    @Test
    fun allPalettesMeetWcagAaNormalTextContrast() {
        val failures = mutableListOf<String>()

        for ((paletteName, palette) in allPalettes) {
            for (pair in normalTextPairs(palette)) {
                val ratio = contrastRatio(pair.foreground, pair.background)
                if (ratio < MIN_NORMAL_TEXT_CONTRAST) {
                    failures += "$paletteName.${pair.name}: ${formatRatio(ratio)}:1 " +
                        "(< $MIN_NORMAL_TEXT_CONTRAST:1, fg=${toHex(pair.foreground)}, bg=${toHex(pair.background)})"
                }
            }
        }

        assertTrue(
            failures.isEmpty(),
            "WCAG 2.1 AA normal text contrast failures:\n${failures.joinToString("\n")}",
        )
    }

    @Test
    fun allPalettesMeetWcagAaNonTextAndAccentContrast() {
        val failures = mutableListOf<String>()

        for ((paletteName, palette) in allPalettes) {
            for (pair in nonTextAccentPairs(palette)) {
                val ratio = contrastRatio(pair.foreground, pair.background)
                if (ratio < MIN_NON_TEXT_CONTRAST) {
                    failures += "$paletteName.${pair.name}: ${formatRatio(ratio)}:1 " +
                        "(< $MIN_NON_TEXT_CONTRAST:1, fg=${toHex(pair.foreground)}, bg=${toHex(pair.background)})"
                }
            }
        }

        assertTrue(
            failures.isEmpty(),
            "WCAG 2.1 AA non-text/accent contrast failures:\n${failures.joinToString("\n")}",
        )
    }

    @Test
    fun darkPaletteMarkColorsAreNotWhite() {
        assertNotEquals(Color.White, DarkMpeixPalette.greenMarkColor)
        assertNotEquals(Color.White, DarkMpeixPalette.yellowMarkColor)
        assertNotEquals(Color.White, DarkMpeixPalette.redMarkColor)
    }

    @Test
    fun oledPaletteMarkColorsAreNotWhite() {
        assertNotEquals(Color.White, OledMpeixPalette.greenMarkColor)
        assertNotEquals(Color.White, OledMpeixPalette.yellowMarkColor)
        assertNotEquals(Color.White, OledMpeixPalette.redMarkColor)
    }

    @Test
    fun oledPaletteUsesPureBlackBackgroundAndOledFlag() {
        assertEquals(Color.Black, OledMpeixPalette.background)
        assertTrue(OledMpeixPalette.isOled)
    }

    @Test
    fun darkPaletteFlagsAndNonBlackBackground() {
        assertNotEquals(Color.Black, DarkMpeixPalette.background)
        assertTrue(DarkMpeixPalette.isDark)
        assertFalse(DarkMpeixPalette.isOled)
    }

    @Test
    fun lightPaletteFlagsAreFalse() {
        assertFalse(LightMpeixPalette.isDark)
        assertFalse(LightMpeixPalette.isOled)
    }

    private fun normalTextPairs(palette: MpeixPalette): List<ColorPair> = listOf(
        ColorPair("content_on_background", palette.content, palette.background),
        ColorPair("content_on_surface", palette.content, palette.surface),
        ColorPair("content_on_surfacePlus1", palette.content, palette.surfacePlus1),
        ColorPair("content_on_surfacePlus2", palette.content, palette.surfacePlus2),
        ColorPair("contentVariant_on_background", palette.contentVariant, palette.background),
        ColorPair("contentVariant_on_surface", palette.contentVariant, palette.surface),
        ColorPair("contentAccent_on_primary", palette.contentAccent, palette.primary),
        ColorPair("onPrimaryContainer_on_primaryContainer", palette.onPrimaryContainer, palette.primaryContainer),
        ColorPair("onSecondaryContainer_on_secondaryContainer", palette.onSecondaryContainer, palette.secondaryContainer),
        ColorPair("greenMarkColor_on_greenBgMarkColor", palette.greenMarkColor, palette.greenBgMarkColor),
        ColorPair("yellowMarkColor_on_yellowBgMarkColor", palette.yellowMarkColor, palette.yellowBgMarkColor),
        ColorPair("redMarkColor_on_redBgMarkColor", palette.redMarkColor, palette.redBgMarkColor),
        ColorPair("onError_on_error", palette.onError, palette.error),
        ColorPair("onErrorContainer_on_errorContainer", palette.onErrorContainer, palette.errorContainer),
        ColorPair("classesTypeLecture_on_classesTypeLectureBg", palette.classesTypeLecture, palette.classesTypeLectureBg),
        ColorPair("classesTypePractice_on_classesTypePracticeBg", palette.classesTypePractice, palette.classesTypePracticeBg),
        ColorPair("classesTypeLab_on_classesTypeLabBg", palette.classesTypeLab, palette.classesTypeLabBg),
    )

    private fun nonTextAccentPairs(palette: MpeixPalette): List<ColorPair> = listOf(
        ColorPair("primary_on_background", palette.primary, palette.background),
        ColorPair("primary_on_surface", palette.primary, palette.surface),
        ColorPair("greenMarkColor_on_surface", palette.greenMarkColor, palette.surface),
        ColorPair("yellowMarkColor_on_surface", palette.yellowMarkColor, palette.surface),
        ColorPair("redMarkColor_on_surface", palette.redMarkColor, palette.surface),
        ColorPair("error_on_surface", palette.error, palette.surface),
    )

    /**
     * W3C WCAG 2.1 relative luminance for an sRGB color in [0f, 1f].
     * Threshold 0.04045 matches the sRGB piecewise definition (identical to 0.03928 for all 8-bit channels).
     */
    private fun relativeLuminance(color: Color): Double {
        val r = linearize(color.red.toDouble())
        val g = linearize(color.green.toDouble())
        val b = linearize(color.blue.toDouble())
        return RED_LUMINANCE_WEIGHT * r + GREEN_LUMINANCE_WEIGHT * g + BLUE_LUMINANCE_WEIGHT * b
    }

    private fun linearize(channel: Double): Double =
        if (channel <= SRGB_LINEAR_THRESHOLD) {
            channel / SRGB_LINEAR_DIVISOR
        } else {
            ((channel + SRGB_GAMMA_OFFSET) / SRGB_GAMMA_SCALE).pow(SRGB_GAMMA_EXPONENT)
        }

    private fun contrastRatio(foreground: Color, background: Color): Double {
        val fgLuminance = relativeLuminance(foreground)
        val bgLuminance = relativeLuminance(background)
        val lighter = max(fgLuminance, bgLuminance)
        val darker = min(fgLuminance, bgLuminance)
        return (lighter + CONTRAST_OFFSET) / (darker + CONTRAST_OFFSET)
    }

    private fun formatRatio(ratio: Double): String {
        val hundredths = (ratio * 100.0).roundToInt()
        val whole = hundredths / 100
        val fraction = (hundredths % 100).toString().padStart(2, '0')
        return "$whole.$fraction"
    }

    private fun toHex(color: Color): String {
        val r = (color.red * 255f).roundToInt().coerceIn(0, 255).toString(16).padStart(2, '0')
        val g = (color.green * 255f).roundToInt().coerceIn(0, 255).toString(16).padStart(2, '0')
        val b = (color.blue * 255f).roundToInt().coerceIn(0, 255).toString(16).padStart(2, '0')
        return "#${r}${g}${b}".uppercase()
    }

    private companion object {
        const val MIN_NORMAL_TEXT_CONTRAST = 4.5
        const val MIN_NON_TEXT_CONTRAST = 3.0

        const val SRGB_LINEAR_THRESHOLD = 0.04045
        const val SRGB_LINEAR_DIVISOR = 12.92
        const val SRGB_GAMMA_OFFSET = 0.055
        const val SRGB_GAMMA_SCALE = 1.055
        const val SRGB_GAMMA_EXPONENT = 2.4

        const val RED_LUMINANCE_WEIGHT = 0.2126
        const val GREEN_LUMINANCE_WEIGHT = 0.7152
        const val BLUE_LUMINANCE_WEIGHT = 0.0722

        const val CONTRAST_OFFSET = 0.05
    }
}
