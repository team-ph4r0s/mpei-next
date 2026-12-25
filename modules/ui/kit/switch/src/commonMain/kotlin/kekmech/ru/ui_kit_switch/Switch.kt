package kekmech.ru.ui_kit_switch

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.Interaction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.NonRestartableComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import org.jetbrains.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kekmech.ru.ui_theme.theme.MpeixTheme
import kekmech.ru.ui_theme.theme.MpeixThemeStyle

/**
 * # Switch
 *
 * Mapping implementation to [androidx.compose.material3.Switch].
 * Switches toggle the state of a single item on or off.
 *
 * @param checked whether or not this switch is checked
 * @param onCheckedChange called when this switch is clicked. If `null`, then this switch will not
 * be interactable, unless something else handles its input events and updates its state.
 * @param modifier the [Modifier] to be applied to this switch
 * @param enabled controls the enabled state of this switch. When `false`, this component will not
 * respond to user input, and it will appear visually disabled and disabled to accessibility
 * services.
 * @param interactionSource the [MutableInteractionSource] representing the stream of [Interaction]s
 * for this switch. You can create and pass in your own `remember`ed instance to observe
 * [Interaction]s and customize the appearance / behavior of this switch in different states.
 */
@Composable
@NonRestartableComposable
public fun Switch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
) {
    val palette = MpeixTheme.palette
    androidx.compose.material3.Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        thumbContent = null,
        enabled = enabled,
        colors = SwitchDefaults.colors(
            checkedThumbColor = palette.contentAccent,
            checkedTrackColor = palette.primary,
            checkedBorderColor = palette.primary,
            checkedIconColor = palette.primary,
            uncheckedThumbColor = palette.contentVariant,
            uncheckedTrackColor = palette.surfacePlus1,
            uncheckedBorderColor = palette.contentVariant,
            uncheckedIconColor = palette.surfacePlus1,
            disabledCheckedThumbColor = palette.surface,
            disabledCheckedTrackColor = palette.content.copy(alpha = 0.20f),
            disabledCheckedBorderColor = Color.Transparent,
            disabledCheckedIconColor = palette.content.copy(alpha = 0.30f),
            disabledUncheckedThumbColor = palette.content.copy(alpha = 0.38f),
            disabledUncheckedTrackColor = palette.surfacePlus1,
            disabledUncheckedBorderColor = palette.content.copy(alpha = 0.24f),
            disabledUncheckedIconColor = palette.surface.copy(alpha = 0.30f),
        ),
        interactionSource = interactionSource,
    )
}

/**
 * Full-row accessible switch item with minimum height of `52.dp`.
 * The entire row uses `Modifier.toggleable(..., role = Role.Switch)` so assistive
 * technologies announce a single switch target.
 */
@Composable
public fun MpeiSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    enabled: Boolean = true,
) {
    val palette = MpeixTheme.palette
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                onValueChange = onCheckedChange,
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MpeixTheme.typography.paragraphBig,
                color = if (enabled) palette.content else palette.contentDisabled,
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MpeixTheme.typography.paragraphNormal,
                    color = if (enabled) palette.contentVariant else palette.contentDisabled,
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = null,
            enabled = enabled,
        )
    }
}

@Preview
@Composable
private fun SwitchPreviewLight() {
    MpeixTheme(darkTheme = false) {
        Column(
            modifier = Modifier
                .background(MpeixTheme.palette.background)
                .padding(16.dp),
        ) {
            Row {
                Switch(
                    checked = false,
                    onCheckedChange = { /* no-op */ },
                    modifier = Modifier.padding(end = 16.dp),
                )
                Switch(
                    checked = true,
                    onCheckedChange = { /* no-op */ },
                    modifier = Modifier.padding(end = 16.dp),
                )
                Switch(
                    checked = false,
                    onCheckedChange = { /* no-op */ },
                    modifier = Modifier.padding(end = 16.dp),
                    enabled = false,
                )
                Switch(
                    checked = true,
                    onCheckedChange = { /* no-op */ },
                    enabled = false,
                )
            }
        }
    }
}

@Preview
@Composable
private fun SwitchPreviewDark() {
    MpeixTheme(darkTheme = true) {
        Column(
            modifier = Modifier
                .background(MpeixTheme.palette.background)
                .padding(16.dp),
        ) {
            Row {
                Switch(
                    checked = false,
                    onCheckedChange = { /* no-op */ },
                    modifier = Modifier.padding(end = 16.dp),
                )
                Switch(
                    checked = true,
                    onCheckedChange = { /* no-op */ },
                    modifier = Modifier.padding(end = 16.dp),
                )
                Switch(
                    checked = false,
                    onCheckedChange = { /* no-op */ },
                    modifier = Modifier.padding(end = 16.dp),
                    enabled = false,
                )
                Switch(
                    checked = true,
                    onCheckedChange = { /* no-op */ },
                    enabled = false,
                )
            }
        }
    }
}

@Preview
@Composable
private fun SwitchRowPreviewOled() {
    MpeixTheme(themeStyle = MpeixThemeStyle.OLED) {
        Column(
            modifier = Modifier
                .background(MpeixTheme.palette.surface),
        ) {
            MpeiSwitchRow(
                title = "Schedule change alerts",
                subtitle = "Notify when a class is moved or canceled",
                checked = true,
                onCheckedChange = { /* no-op */ },
            )
            MpeiSwitchRow(
                title = "Night quiet hours",
                checked = false,
                onCheckedChange = { /* no-op */ },
            )
            MpeiSwitchRow(
                title = "Disabled option",
                checked = true,
                enabled = false,
                onCheckedChange = { /* no-op */ },
            )
        }
    }
}
