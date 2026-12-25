package kekmech.ru.ui_kit_lists

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import org.jetbrains.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kekmech.ru.ui_theme.theme.MpeixTheme
import kekmech.ru.ui_theme.theme.MpeixThemeStyle

/**
 * # ListItem
 *
 * Mapping implementation to [androidx.compose.material3.ListItem].
 * Lists are continuous, vertical indexes of text or images.
 *
 * Usage example:
 * ```kotlin
 * ListItem(
 *     headlineText = "Profile",
 *     leadingContent = {
 *         Icon(MpeixIcons.Person24)
 *     },
 * )
 * ```
 *
 * @param headlineText the headline content of the list item
 * @param modifier [Modifier] to be applied to the list item
 * @param overlineText the content displayed above the headline content
 * @param supportingText the supporting content of the list item
 * @param leadingContent the leading content:
 *   - [ListItemLeadingContentScope.Icon]
 *   - [ListItemLeadingContentScope.Monogram]
 * @param trailingContent the trailing content:
 *   - [ListItemTrailingContentScope.SupportingText]
 *
 * @see androidx.compose.material3.ListItem
 */
@Composable
public fun ListItem(
    headlineText: String,
    modifier: Modifier = Modifier,
    overlineText: String? = null,
    supportingText: String? = null,
    leadingContent: @Composable (ListItemLeadingContentScope.() -> Unit)? = null,
    trailingContent: @Composable (ListItemTrailingContentScope.() -> Unit)? = null,
) {
    val palette = MpeixTheme.palette
    androidx.compose.material3.ListItem(
        headlineContent = {
            Text(
                text = headlineText,
                style = MpeixTheme.typography.paragraphBig,
                color = palette.content,
            )
        },
        modifier = modifier.heightIn(min = ListItemMinHeight),
        overlineContent = when {
            overlineText == null -> null
            overlineText.isEmpty() -> {
                {}
            }

            else -> {
                {
                    Text(
                        text = overlineText,
                        style = MpeixTheme.typography.labelNormal,
                        color = palette.contentVariant,
                    )
                }
            }
        },
        supportingContent = supportingText?.let {
            {
                Text(
                    text = it,
                    style = MpeixTheme.typography.paragraphNormal,
                    color = palette.contentVariant,
                )
            }
        },
        leadingContent = if (leadingContent != null) {
            { leadingContent.invoke(ListItemLeadingContentScope) }
        } else {
            null
        },
        trailingContent = if (trailingContent != null) {
            { trailingContent.invoke(ListItemTrailingContentScope) }
        } else {
            null
        },
        colors = ListItemDefaults.colors(
            containerColor = palette.surface,
            headlineColor = palette.content,
            leadingIconColor = palette.contentVariant,
            overlineColor = palette.contentVariant,
            supportingColor = palette.contentVariant,
            trailingIconColor = palette.contentVariant,
            disabledHeadlineColor = palette.contentDisabled,
            disabledLeadingIconColor = palette.contentDisabled,
            disabledTrailingIconColor = palette.contentDisabled,
        ),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    )
}

private val ListItemMinHeight = 52.dp

public object ListItemLeadingContentScope {

    /**
     * Leading icon for [ListItem]
     */
    @Composable
    public fun Icon(painter: Painter) {
        androidx.compose.material3.Icon(
            painter = painter,
            contentDescription = null,
            modifier = Modifier.size(24.dp),
            tint = MpeixTheme.palette.contentVariant,
        )
    }

    /**
     * Leading icon for [ListItem]
     */
    @Composable
    public fun Icon(imageVector: ImageVector) {
        androidx.compose.material3.Icon(
            imageVector = imageVector,
            contentDescription = null,
            modifier = Modifier.size(24.dp),
            tint = MpeixTheme.palette.contentVariant,
        )
    }

    /**
     * Leading monogram (Avatar placeholder with letter) for [ListItem]
     */
    @Composable
    public fun Monogram(letter: Char) {
        val palette = MpeixTheme.palette
        val backgroundColor = palette.primaryContainer
        Box(
            modifier = Modifier
                .size(40.dp)
                .drawBehind {
                    drawCircle(color = backgroundColor)
                },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "$letter",
                style = MpeixTheme.typography.paragraphBig.copy(fontWeight = FontWeight.Medium),
                color = palette.onPrimaryContainer,
                textAlign = TextAlign.Center,
            )
        }
    }
}

public object ListItemTrailingContentScope {

    /**
     * Small trailing text for [ListItem]
     */
    @Composable
    public fun SupportingText(text: String) {
        Text(
            text = text,
            style = MpeixTheme.typography.labelNormal,
            color = MpeixTheme.palette.contentVariant,
            maxLines = 1,
        )
    }
}

@Suppress("StringLiteralDuplication")
@Preview
@Composable
private fun ListItemPreview() {
    MpeixTheme {
        Column {
            ListItem(
                headlineText = "Headline",
                modifier = Modifier.padding(bottom = 8.dp),
            )
            ListItem(
                headlineText = "Headline Text",
                overlineText = "Overline Text",
                modifier = Modifier.padding(bottom = 8.dp),
            )
            ListItem(
                headlineText = "Headline Text",
                supportingText = "Supporting Text",
                modifier = Modifier.padding(bottom = 8.dp),
            )
            ListItem(
                headlineText = "Headline Text",
                overlineText = "Overline Text",
                supportingText = "Supporting Text",
                modifier = Modifier.padding(bottom = 8.dp),
            )
            ListItem(
                headlineText = "Headline Text",
                overlineText = "",
                supportingText = "Supporting Text\nWith second line",
                modifier = Modifier.padding(bottom = 8.dp),
            )
        }
    }
}

@Suppress("StringLiteralDuplication")
@Preview
@Composable
private fun ListItemWithLeadingIconPreview() {
    MpeixTheme {
        Column {
            ListItem(
                headlineText = "Headline",
                leadingContent = {
                    Icon(Icons.Outlined.DateRange)
                },
                modifier = Modifier.padding(bottom = 8.dp),
            )
            ListItem(
                headlineText = "Headline Text",
                overlineText = "Overline Text",
                supportingText = "Supporting Text",
                leadingContent = {
                    Icon(Icons.Outlined.ShoppingCart)
                },
                modifier = Modifier.padding(bottom = 8.dp),
            )
        }
    }
}

@Suppress("StringLiteralDuplication")
@Preview
@Composable
private fun ListItemWithLeadingMonogramPreview() {
    MpeixTheme {
        Column {
            ListItem(
                headlineText = "Headline",
                leadingContent = {
                    Monogram(letter = 'A')
                },
                modifier = Modifier.padding(bottom = 8.dp),
            )
            ListItem(
                headlineText = "Headline Text",
                overlineText = "Overline Text",
                supportingText = "Supporting Text",
                leadingContent = {
                    Monogram(letter = 'A')
                },
                modifier = Modifier.padding(bottom = 8.dp),
            )
        }
    }
}

@Suppress("StringLiteralDuplication")
@Preview
@Composable
private fun ListItemWithTrailingTextPreview() {
    MpeixTheme {
        Column {
            ListItem(
                headlineText = "Headline",
                leadingContent = {
                    Monogram(letter = 'A')
                },
                trailingContent = {
                    SupportingText(text = "100+")
                },
                modifier = Modifier.padding(bottom = 8.dp),
            )
            ListItem(
                headlineText = "Headline Text",
                overlineText = "Overline Text",
                supportingText = "Supporting Text",
                leadingContent = {
                    Monogram(letter = 'A')
                },
                trailingContent = {
                    SupportingText(text = "400+")
                },
                modifier = Modifier.padding(bottom = 8.dp),
            )
        }
    }
}

@Preview
@Composable
private fun ListItemOledPreview() {
    MpeixTheme(themeStyle = MpeixThemeStyle.OLED) {
        Column(
            modifier = Modifier
                .background(MpeixTheme.palette.background)
                .padding(16.dp),
        ) {
            ListItem(
                headlineText = "Schedule notifications",
                supportingText = "Changes and class reminders",
                leadingContent = {
                    Icon(Icons.Outlined.DateRange)
                },
                trailingContent = {
                    SupportingText(text = "On")
                },
            )
        }
    }
}
