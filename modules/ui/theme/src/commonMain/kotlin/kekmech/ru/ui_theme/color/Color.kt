package kekmech.ru.ui_theme.color

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

@Immutable
public object MpeixColors {

    public val Primary90: Color = Color(0xFFDBE6FA)
    public val Primary60: Color = Color(0xFF4C83E8)
    public val Primary50: Color = Color(0xFF1D62E2)
    public val Secondary90: Color = Color(0xFFD1EDFA)
    public val Secondary60: Color = Color(0xFF4BB7E9)
    public val Secondary30: Color = Color(0xFF105F84)
    public val Tertiary50: Color = Color(0xFF1CE39D)
    public val Neutral100: Color = Color(0xFFFFFFFF)
    public val Neutral98: Color = Color(0xFFF6F7F9)
    public val Neutral97: Color = Color(0xFFF3F5F7)
    public val Neutral95: Color = Color(0xFFF0F2F5)
    public val Neutral93: Color = Color(0xFFE3E7E7)
    public val Neutral90: Color = Color(0xFFE0E4E4)
    public val Neutral85: Color = Color(0xFFD1D7D7)
    public val Neutral80: Color = Color(0xFFC2CACA)
    public val Neutral70: Color = Color(0xFFA3AFAF)
    public val Neutral60: Color = Color(0xFF849494)
    public val Neutral40: Color = Color(0xFF51617B)
    public val Neutral35: Color = Color(0xFF3B4759)
    public val Neutral30: Color = Color(0xFF333D4D)
    public val Neutral25: Color = Color(0xFF2A3340)
    public val Neutral20: Color = Color(0xFF232A35)
    public val Neutral10: Color = Color(0xFF14181F)
    public val ClassesTypeLecture: Color = Color(0xFF16B37C)
    public val ClassesTypePractice: Color = Color(0xFFE8BC4C)
    public val ClassesTypeLab: Color = Color(0xFFE864AB)
}

@Suppress("LongParameterList")
@Immutable
public class MpeixPalette internal constructor(
    public val isDark: Boolean = false,
    public val isOled: Boolean = false,
    public val primary: Color,
    public val secondary: Color,
    public val tertiary: Color,
    public val background: Color,
    public val surface: Color,
    public val surfacePlus1: Color,
    public val surfacePlus2: Color,
    public val surfacePlus3: Color,
    public val shimmer: Color,
    public val primaryContainer: Color,
    public val onPrimaryContainer: Color,
    public val secondaryContainer: Color,
    public val onSecondaryContainer: Color,
    public val content: Color,
    public val contentAccent: Color,
    public val contentVariant: Color,
    public val contentDisabled: Color,
    public val outline: Color,
    public val classesTypeLecture: Color = MpeixColors.ClassesTypeLecture,
    public val classesTypeLectureBg: Color,
    public val classesTypePractice: Color = MpeixColors.ClassesTypePractice,
    public val classesTypePracticeBg: Color,
    public val classesTypeLab: Color = MpeixColors.ClassesTypeLab,
    public val classesTypeLabBg: Color,
    public val greenMarkColor: Color,
    public val greenBgMarkColor: Color,
    public val yellowMarkColor: Color,
    public val yellowBgMarkColor: Color,
    public val redMarkColor: Color,
    public val redBgMarkColor: Color,
    public val error: Color,
    public val onError: Color,
    public val errorContainer: Color,
    public val onErrorContainer: Color,
)

public val LightMpeixPalette: MpeixPalette = MpeixPalette(
    isDark = false,
    isOled = false,
    primary = Color(0xFF1A56C4),
    secondary = Color(0xFF1B6E99),
    tertiary = Color(0xFF166E50),
    background = Color(0xFFF6F7F9),
    surface = Color(0xFFFFFFFF),
    surfacePlus1 = Color(0xFFF6F7F9),
    surfacePlus2 = Color(0xFFEFF2F6),
    surfacePlus3 = Color(0xFFE6EBF2),
    shimmer = Color(0xFFE4E9F0),
    primaryContainer = Color(0xFFE4EEFC),
    onPrimaryContainer = Color(0xFF103A8A),
    secondaryContainer = Color(0xFFE1F2FA),
    onSecondaryContainer = Color(0xFF0D4B6B),
    content = Color(0xFF141923),
    contentAccent = Color(0xFFFFFFFF),
    contentVariant = Color(0xFF526075),
    contentDisabled = Color(0xFF8A96A8),
    outline = Color(0xFFD8DEE6),
    classesTypeLecture = Color(0xFF166E50),
    classesTypeLectureBg = Color(0xFFE3F5EE),
    classesTypePractice = Color(0xFF8A5600),
    classesTypePracticeBg = Color(0xFFFCF0D6),
    classesTypeLab = Color(0xFF9E2A6B),
    classesTypeLabBg = Color(0xFFFAE8F2),
    greenMarkColor = Color(0xFF1C6B3A),
    greenBgMarkColor = Color(0xFFE3F4EA),
    yellowMarkColor = Color(0xFF8A5600),
    yellowBgMarkColor = Color(0xFFFCF0D6),
    redMarkColor = Color(0xFFB42318),
    redBgMarkColor = Color(0xFFFDE8E8),
    error = Color(0xFFB42318),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFDE8E8),
    onErrorContainer = Color(0xFF7A140D),
)

public val DarkMpeixPalette: MpeixPalette = MpeixPalette(
    isDark = true,
    isOled = false,
    primary = Color(0xFF6BA1FF),
    secondary = Color(0xFF65C2ED),
    tertiary = Color(0xFF4CD4A5),
    background = Color(0xFF121418),
    surface = Color(0xFF1A1E25),
    surfacePlus1 = Color(0xFF1F242D),
    surfacePlus2 = Color(0xFF232933),
    surfacePlus3 = Color(0xFF2A313D),
    shimmer = Color(0xFF262D39),
    primaryContainer = Color(0xFF1B2D4F),
    onPrimaryContainer = Color(0xFFD6E4FF),
    secondaryContainer = Color(0xFF133040),
    onSecondaryContainer = Color(0xFFC2E8FA),
    content = Color(0xFFF0F3F8),
    contentAccent = Color(0xFF0B1A33),
    contentVariant = Color(0xFF9AA6B8),
    contentDisabled = Color(0xFF647084),
    outline = Color(0xFF2C3442),
    classesTypeLecture = Color(0xFF4CD4A5),
    classesTypeLectureBg = Color(0xFF133128),
    classesTypePractice = Color(0xFFF2B84B),
    classesTypePracticeBg = Color(0xFF382A11),
    classesTypeLab = Color(0xFFF082BE),
    classesTypeLabBg = Color(0xFF38172B),
    greenMarkColor = Color(0xFF5AD186),
    greenBgMarkColor = Color(0xFF143322),
    yellowMarkColor = Color(0xFFF2B84B),
    yellowBgMarkColor = Color(0xFF382A11),
    redMarkColor = Color(0xFFFF7A70),
    redBgMarkColor = Color(0xFF3D181A),
    error = Color(0xFFFF7A70),
    onError = Color(0xFF3D0B09),
    errorContainer = Color(0xFF3D181A),
    onErrorContainer = Color(0xFFFFDAD6),
)

public val OledMpeixPalette: MpeixPalette = MpeixPalette(
    isDark = true,
    isOled = true,
    primary = Color(0xFF6BA1FF),
    secondary = Color(0xFF65C2ED),
    tertiary = Color(0xFF4CD4A5),
    background = Color(0xFF000000),
    surface = Color(0xFF0E1014),
    surfacePlus1 = Color(0xFF13171D),
    surfacePlus2 = Color(0xFF171B22),
    surfacePlus3 = Color(0xFF1E242E),
    shimmer = Color(0xFF1D222B),
    primaryContainer = Color(0xFF14233F),
    onPrimaryContainer = Color(0xFFD6E4FF),
    secondaryContainer = Color(0xFF0F2533),
    onSecondaryContainer = Color(0xFFC2E8FA),
    content = Color(0xFFF5F7FA),
    contentAccent = Color(0xFF0B1A33),
    contentVariant = Color(0xFF9BA7B8),
    contentDisabled = Color(0xFF647084),
    outline = Color(0xFF262C36),
    classesTypeLecture = Color(0xFF4CD4A5),
    classesTypeLectureBg = Color(0xFF0D241D),
    classesTypePractice = Color(0xFFF2B84B),
    classesTypePracticeBg = Color(0xFF2B200C),
    classesTypeLab = Color(0xFFF082BE),
    classesTypeLabBg = Color(0xFF2B1020),
    greenMarkColor = Color(0xFF5AD186),
    greenBgMarkColor = Color(0xFF0D2618),
    yellowMarkColor = Color(0xFFF2B84B),
    yellowBgMarkColor = Color(0xFF2B200C),
    redMarkColor = Color(0xFFFF7A70),
    redBgMarkColor = Color(0xFF2E1113),
    error = Color(0xFFFF7A70),
    onError = Color(0xFF3D0B09),
    errorContainer = Color(0xFF2E1113),
    onErrorContainer = Color(0xFFFFDAD6),
)
