package kekmech.ru.ui_kit_lists

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kekmech.ru.ui_theme.theme.MpeixTheme
import kekmech.ru.ui_theme.theme.MpeixThemeStyle
import org.jetbrains.compose.ui.tooling.preview.Preview

private val SectionCardShape = RoundedCornerShape(14.dp)

/**
 * Grouped list container with adaptive surface fill and a crisp `1.dp` outline border
 * so card boundaries stay clear across Light, Soft Dark, and pure-black OLED themes.
 *
 * @param modifier [Modifier] applied to the outer container (header + card).
 * @param header optional clean section label displayed above the card.
 * @param content rows rendered vertically inside the card; separate them with [MpeiListDivider].
 */
@Composable
public fun MpeiSectionCard(
    modifier: Modifier = Modifier,
    header: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val palette = MpeixTheme.palette
    Column(modifier = modifier.fillMaxWidth()) {
        if (!header.isNullOrBlank()) {
            Text(
                text = header,
                style = MpeixTheme.typography.labelNormal,
                color = palette.contentVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 4.dp, end = 4.dp, top = 8.dp, bottom = 6.dp),
            )
        }
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = SectionCardShape,
            color = palette.surface,
            contentColor = palette.content,
            border = BorderStroke(1.dp, palette.outline),
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(SectionCardShape),
                content = content,
            )
        }
    }
}

/**
 * Consistent horizontal divider for rows placed inside [MpeiSectionCard].
 */
@Composable
public fun MpeiListDivider(
    modifier: Modifier = Modifier,
    startIndent: Dp = 16.dp,
    endIndent: Dp = 16.dp,
) {
    HorizontalDivider(
        modifier = modifier.padding(start = startIndent, end = endIndent),
        thickness = 1.dp,
        color = MpeixTheme.palette.outline,
    )
}

@Preview
@Composable
private fun MpeiSectionCardLightPreview() {
    MpeixTheme(themeStyle = MpeixThemeStyle.LIGHT) {
        SectionCardPreviewContent()
    }
}

@Preview
@Composable
private fun MpeiSectionCardDarkPreview() {
    MpeixTheme(themeStyle = MpeixThemeStyle.DARK) {
        SectionCardPreviewContent()
    }
}

@Preview
@Composable
private fun MpeiSectionCardOledPreview() {
    MpeixTheme(themeStyle = MpeixThemeStyle.OLED) {
        SectionCardPreviewContent()
    }
}

@Composable
private fun SectionCardPreviewContent() {
    Column(
        modifier = Modifier
            .background(MpeixTheme.palette.background)
            .padding(16.dp),
    ) {
        MpeiSectionCard(header = "Schedule") {
            ListItem(
                headlineText = "Favorite schedules",
                supportingText = "Quick switch between groups",
                leadingContent = {
                    Icon(Icons.Outlined.DateRange)
                },
            )
            MpeiListDivider(startIndent = 56.dp)
            ListItem(
                headlineText = "Language",
                trailingContent = {
                    SupportingText(text = "English")
                },
            )
        }
    }
}
