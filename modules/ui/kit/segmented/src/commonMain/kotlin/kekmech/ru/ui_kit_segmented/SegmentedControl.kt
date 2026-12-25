package kekmech.ru.ui_kit_segmented

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kekmech.ru.ui_theme.theme.MpeixTheme
import kekmech.ru.ui_theme.theme.MpeixThemeStyle
import org.jetbrains.compose.ui.tooling.preview.Preview

private val TrackShape = RoundedCornerShape(12.dp)
private val SegmentShape = RoundedCornerShape(9.dp)
private val MinSegmentHeight = 40.dp
private val MinTouchTargetHeight = 48.dp

/**
 * Row of equally wide options, exactly one of them is selected.
 * Colors come from [MpeixTheme], so it follows Light, Soft Dark, and OLED themes.
 * Supports 2, 3, or 4 options cleanly with single-line ellipsis handling.
 *
 * @param role accessibility role of the options: [Role.Tab] for tabs, [Role.RadioButton] for a setting
 */
// The defaults are overloads, not default arguments: a generic composable with a composable lambda that returns a
// String and with default arguments does not compile for Kotlin/Native (Platform declaration clash of the $default stub)
@Composable
public fun <T> SegmentedControl(
    options: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    label: @Composable (T) -> String,
) {
    SegmentedControl(options, selected, onSelect, label, Modifier, Role.Tab)
}

@Composable
public fun <T> SegmentedControl(
    options: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    label: @Composable (T) -> String,
    modifier: Modifier,
) {
    SegmentedControl(options, selected, onSelect, label, modifier, Role.Tab)
}

@Composable
public fun <T> SegmentedControl(
    options: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    label: @Composable (T) -> String,
    modifier: Modifier,
    role: Role,
) {
    if (options.isEmpty()) return

    val palette = MpeixTheme.palette
    val isCompact = options.size >= 4
    val baseStyle = if (isCompact) {
        MpeixTheme.typography.labelNormal
    } else {
        MpeixTheme.typography.labelBig
    }
    val horizontalPadding = if (isCompact) 4.dp else 8.dp
    val selectedBorderColor = palette.primary.copy(alpha = if (palette.isOled) 0.55f else 0.35f)
    val indication = LocalIndication.current

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(TrackShape)
            .background(color = palette.surfacePlus2, shape = TrackShape)
            .border(width = 1.dp, color = palette.outline, shape = TrackShape)
            .selectableGroup()
            .padding(horizontal = 3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        options.forEach { option ->
            val isSelected = option == selected
            val interactionSource = remember(option) { MutableInteractionSource() }
            val containerColor = if (isSelected) palette.primaryContainer else Color.Transparent
            val textColor = if (isSelected) palette.onPrimaryContainer else palette.contentVariant
            val textStyle = if (isSelected) baseStyle.copy(fontWeight = FontWeight.Bold) else baseStyle

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = MinTouchTargetHeight)
                    .selectable(
                        selected = isSelected,
                        interactionSource = interactionSource,
                        indication = null,
                        role = role,
                        onClick = { onSelect(option) },
                    )
                    .padding(vertical = 4.dp),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = MinSegmentHeight)
                        .clip(SegmentShape)
                        .background(color = containerColor, shape = SegmentShape)
                        .then(
                            if (isSelected) {
                                Modifier.border(width = 1.dp, color = selectedBorderColor, shape = SegmentShape)
                            } else {
                                Modifier
                            },
                        )
                        .indication(interactionSource = interactionSource, indication = indication)
                        .padding(horizontal = horizontalPadding, vertical = 6.dp),
                ) {
                    Text(
                        text = label(option),
                        style = textStyle,
                        color = textColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun SegmentedControlLightPreview() {
    MpeixTheme(themeStyle = MpeixThemeStyle.LIGHT) {
        SegmentedControl(
            options = listOf("Светлая", "Тёмная", "OLED", "Системная"),
            selected = "Светлая",
            onSelect = {},
            label = { it },
            modifier = Modifier
                .background(MpeixTheme.palette.background)
                .padding(16.dp),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SegmentedControlDarkPreview() {
    MpeixTheme(themeStyle = MpeixThemeStyle.DARK) {
        SegmentedControl(
            options = listOf("Светлая", "Тёмная", "Системная"),
            selected = "Тёмная",
            onSelect = {},
            label = { it },
            modifier = Modifier
                .background(MpeixTheme.palette.background)
                .padding(16.dp),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SegmentedControlOledPreview() {
    MpeixTheme(themeStyle = MpeixThemeStyle.OLED) {
        SegmentedControl(
            options = listOf("Светлая", "Тёмная", "OLED", "Системная"),
            selected = "OLED",
            onSelect = {},
            label = { it },
            modifier = Modifier
                .background(MpeixTheme.palette.background)
                .padding(16.dp),
        )
    }
}
