package kekmech.ru.shared.bars

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kekmech.ru.res_strings_cmp.Res
import kekmech.ru.res_strings_cmp.bport_key_absent_short_cd
import kekmech.ru.res_strings_cmp.bport_key_absent_short_label
import kekmech.ru.res_strings_cmp.bport_key_grade_cd
import kekmech.ru.res_strings_cmp.bport_key_illness_cd
import kekmech.ru.res_strings_cmp.bport_key_illness_label
import kekmech.ru.res_strings_cmp.bport_key_next_cd
import kekmech.ru.res_strings_cmp.bport_key_next_label
import kekmech.ru.res_strings_cmp.bport_key_no_show_cd
import kekmech.ru.res_strings_cmp.bport_key_no_show_label
import kekmech.ru.res_strings_cmp.bport_key_pass_cd
import kekmech.ru.res_strings_cmp.bport_key_pass_label
import kekmech.ru.ui_theme.theme.MpeixTheme
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private val KeypadHorizontalPadding = 12.dp
private val KeypadVerticalPadding = 8.dp
private val RowSpacing = 8.dp
private val KeySpacing = 6.dp
private val KeyMinHeight = 48.dp
private val KeyCornerRadius = 10.dp
private val KeyBorderWidth = 1.dp
private val KeyTextHorizontalPadding = 4.dp
private val DividerThickness = 1.dp

private const val TABULAR_NUMERALS = "tnum"

@Immutable
private data class KeypadKey(
    val labelRes: StringResource? = null,
    val staticLabel: String = "",
    val contentDescriptionRes: StringResource,
    val contentDescriptionArg: String? = null,
    val command: PortalWebCommand,
    val isNumeric: Boolean = false,
    val isPrimary: Boolean = false,
)

private val NumericGradeRow: List<KeypadKey> = listOf(
    KeypadKey(
        staticLabel = "5",
        contentDescriptionRes = Res.string.bport_key_grade_cd,
        contentDescriptionArg = "5",
        command = PortalWebCommand.InjectGrade("5"),
        isNumeric = true,
    ),
    KeypadKey(
        staticLabel = "4",
        contentDescriptionRes = Res.string.bport_key_grade_cd,
        contentDescriptionArg = "4",
        command = PortalWebCommand.InjectGrade("4"),
        isNumeric = true,
    ),
    KeypadKey(
        staticLabel = "3",
        contentDescriptionRes = Res.string.bport_key_grade_cd,
        contentDescriptionArg = "3",
        command = PortalWebCommand.InjectGrade("3"),
        isNumeric = true,
    ),
    KeypadKey(
        staticLabel = "2",
        contentDescriptionRes = Res.string.bport_key_grade_cd,
        contentDescriptionArg = "2",
        command = PortalWebCommand.InjectGrade("2"),
        isNumeric = true,
    ),
    KeypadKey(
        staticLabel = "0",
        contentDescriptionRes = Res.string.bport_key_grade_cd,
        contentDescriptionArg = "0",
        command = PortalWebCommand.InjectGrade("0"),
        isNumeric = true,
    ),
)

private val StatusAndActionRow: List<KeypadKey> = listOf(
    KeypadKey(
        labelRes = Res.string.bport_key_absent_short_label,
        contentDescriptionRes = Res.string.bport_key_absent_short_cd,
        command = PortalWebCommand.InjectGrade("н"),
    ),
    KeypadKey(
        labelRes = Res.string.bport_key_pass_label,
        contentDescriptionRes = Res.string.bport_key_pass_cd,
        command = PortalWebCommand.InjectGrade("зч"),
    ),
    KeypadKey(
        labelRes = Res.string.bport_key_no_show_label,
        contentDescriptionRes = Res.string.bport_key_no_show_cd,
        command = PortalWebCommand.InjectGrade("н/я"),
    ),
    KeypadKey(
        labelRes = Res.string.bport_key_illness_label,
        contentDescriptionRes = Res.string.bport_key_illness_cd,
        command = PortalWebCommand.InjectGrade("Б"),
    ),
    KeypadKey(
        labelRes = Res.string.bport_key_next_label,
        contentDescriptionRes = Res.string.bport_key_next_cd,
        command = PortalWebCommand.MoveNextInput,
        isPrimary = true,
    ),
)

/**
 * Compact flat quick-entry keypad overlay for BARS portal grade sheets (Ch. 22).
 *
 * Renders two rows of 48dp minimum-height tactile keys with tabular numerals (`tnum`)
 * styled via [MpeixTheme.palette] for Light, Soft Dark, and OLED themes.
 * Emits [PortalWebCommand.InjectGrade] for numeric/status keys and
 * [PortalWebCommand.MoveNextInput] for the primary advance action.
 */
@Composable
public fun BarsMobileKeypad(
    onCommand: (PortalWebCommand) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = MpeixTheme.palette

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = palette.surface,
        contentColor = palette.content,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(
                thickness = DividerThickness,
                color = palette.outline,
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = KeypadHorizontalPadding,
                        vertical = KeypadVerticalPadding,
                    ),
                verticalArrangement = Arrangement.spacedBy(RowSpacing),
            ) {
                KeypadRow(
                    keys = NumericGradeRow,
                    onCommand = onCommand,
                )
                KeypadRow(
                    keys = StatusAndActionRow,
                    onCommand = onCommand,
                )
            }
        }
    }
}

@Composable
private fun KeypadRow(
    keys: List<KeypadKey>,
    onCommand: (PortalWebCommand) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(KeySpacing),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        keys.forEach { key ->
            KeypadKeyButton(
                key = key,
                onClick = { onCommand(key.command) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun KeypadKeyButton(
    key: KeypadKey,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography
    val label = if (key.labelRes != null) {
        stringResource(key.labelRes)
    } else {
        key.staticLabel
    }
    val description = if (key.contentDescriptionArg != null) {
        stringResource(key.contentDescriptionRes, key.contentDescriptionArg)
    } else {
        stringResource(key.contentDescriptionRes)
    }

    val containerColor = if (key.isPrimary) palette.primary else palette.surfacePlus2
    val contentColor = if (key.isPrimary) palette.contentAccent else palette.content
    val border = if (key.isPrimary) null else BorderStroke(KeyBorderWidth, palette.outline)
    val textStyle = if (key.isNumeric) {
        typography.numericNormal
    } else {
        typography.labelBig.copy(fontFeatureSettings = TABULAR_NUMERALS)
    }

    Surface(
        onClick = onClick,
        modifier = modifier
            .heightIn(min = KeyMinHeight)
            .semantics {
                role = Role.Button
                contentDescription = description
            },
        shape = RoundedCornerShape(KeyCornerRadius),
        color = containerColor,
        contentColor = contentColor,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        border = border,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = KeyTextHorizontalPadding),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = textStyle,
                color = contentColor,
                textAlign = TextAlign.Center,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.clearAndSetSemantics {},
            )
        }
    }
}
