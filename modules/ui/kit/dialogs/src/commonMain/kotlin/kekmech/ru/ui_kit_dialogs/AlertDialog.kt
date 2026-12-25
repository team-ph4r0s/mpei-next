package kekmech.ru.ui_kit_dialogs

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import org.jetbrains.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import kekmech.ru.ui_theme.theme.MpeixTheme
import kekmech.ru.ui_theme.theme.MpeixThemeStyle

private val DialogShape = RoundedCornerShape(16.dp)

@Stable
public class AlertDialogState(dialogVisible: Boolean = false) {

    public var dialogVisible: Boolean by mutableStateOf(dialogVisible)
        private set

    public fun showDialog() {
        dialogVisible = true
    }

    public fun hideDialog() {
        dialogVisible = false
    }
}

@Composable
public fun rememberAlertDialogState(dialogVisible: Boolean = false): AlertDialogState =
    remember { AlertDialogState(dialogVisible) }

/**
 * # AlertDialog (Basic)
 *
 * Mapping implementation to [androidx.compose.material3.AlertDialog].
 * Dialogs provide important prompts in a user flow. They can require an action, communicate
 * information, or help users accomplish a task.
 *
 * By default, the displayed dialog has the minimum height and width that the Material Design spec
 * defines. If required, these constraints can be overwritten by providing a `width` or `height`
 * [Modifier]s.
 *
 * Usage:
 *
 * ```kotlin
 * val myAlert = rememberAlertDialogState()
 *
 * Button(
 *     onClick = { myAlert.showDialog() },
 * ) { ... }
 *
 * AlertDialog(
 *     onDismissRequest = { myAlert.hideDialog() },
 *     state = myAlert,
 * ) { ... }
 * ```
 *
 * @param onDismissRequest called when the user tries to dismiss the Dialog by clicking outside
 * or pressing the back button. This is not called when the dismiss button is clicked.
 * @param state the state by which the showing and hiding of the dialog is controlled. See
 * [AlertDialogState.showDialog] and [AlertDialogState.hideDialog]
 * @param modifier the [Modifier] to be applied to this dialog's content.
 * @param properties typically platform specific properties to further configure the dialog.
 * @param content the content of the dialog
 *
 * @see AlertDialogState
 */
@Composable
public fun AlertDialog(
    onDismissRequest: () -> Unit,
    state: AlertDialogState,
    modifier: Modifier = Modifier,
    properties: DialogProperties = DialogProperties(),
    content: @Composable (PaddingValues) -> Unit,
) {
    AnimatedVisibility(
        visible = state.dialogVisible,
        enter = fadeIn(),
        exit = fadeOut(),
        label = "AlertDialogAnimatedVisibility"
    ) {
        androidx.compose.material3.BasicAlertDialog(
            onDismissRequest = onDismissRequest,
            modifier = modifier,
            properties = properties,
        ) {
            val palette = MpeixTheme.palette
            Surface(
                shape = DialogShape,
                color = palette.surface,
                contentColor = palette.content,
                border = if (palette.isOled) BorderStroke(1.dp, palette.outline) else null,
                tonalElevation = 0.dp,
                shadowElevation = 0.dp,
            ) {
                content.invoke(PaddingValues(24.dp))
            }
        }
    }
}

/**
 * # AlertDialog (With layout)
 *
 * Mapping implementation to [androidx.compose.material3.AlertDialog].
 * Dialogs provide important prompts in a user flow. They can require an action, communicate
 * information, or help users accomplish a task.
 *
 * The dialog will position its buttons, typically [TextButton]s, based on the available space.
 * By default it will try to place them horizontally next to each other and fallback to horizontal
 * placement if not enough space is available.
 *
 * Usage:
 *
 * ```kotlin
 * val myAlert = rememberAlertDialogState()
 *
 * Button(
 *     onClick = { myAlert.showDialog() },
 * ) { ... }
 *
 * AlertDialog(
 *     onDismissRequest = { myAlert.hideDialog() },
 *     confirmButton = { ... },
 *     state = myAlert,
 *     ...
 * )
 * ```
 *
 * @param onDismissRequest called when the user tries to dismiss the Dialog by clicking outside
 * or pressing the back button. This is not called when the dismiss button is clicked.
 * @param confirmButton button which is meant to confirm a proposed action, thus resolving what
 * triggered the dialog. The dialog does not set up any events for this button so they need to be
 * set up by the caller.
 * @param state the state by which the showing and hiding of the dialog is controlled. See
 * [AlertDialogState.showDialog] and [AlertDialogState.hideDialog]
 * @param modifier the [Modifier] to be applied to this dialog
 * @param dismissButton button which is meant to dismiss the dialog. The dialog does not set up any
 * events for this button so they need to be set up by the caller.
 * @param icon optional icon that will appear above the [title] or above the [text], in case a
 * title was not provided.
 * @param title title which should specify the purpose of the dialog. The title is not mandatory,
 * because there may be sufficient information inside the [text].
 * @param text text which presents the details regarding the dialog's purpose.
 * @param properties typically platform specific properties to further configure the dialog.
 *
 * @see AlertDialogState
 */
@Composable
public fun AlertDialog(
    onDismissRequest: () -> Unit,
    state: AlertDialogState,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: @Composable (() -> Unit)? = null,
    icon: @Composable (() -> Unit)? = null,
    title: String? = null,
    text: String? = null,
    content: @Composable (() -> Unit)? = null,
    properties: DialogProperties = DialogProperties(),
) {
    AnimatedVisibility(
        visible = state.dialogVisible,
        enter = fadeIn(),
        exit = fadeOut(),
        label = "AlertDialogAnimatedVisibility"
    ) {
        androidx.compose.material3.BasicAlertDialog(
            onDismissRequest = onDismissRequest,
            modifier = modifier,
            properties = properties,
        ) {
            val palette = MpeixTheme.palette
            val hasBody = text != null || content != null
            Surface(
                shape = DialogShape,
                color = palette.surface,
                contentColor = palette.content,
                border = if (palette.isOled) BorderStroke(1.dp, palette.outline) else null,
                tonalElevation = 0.dp,
                shadowElevation = 0.dp,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                ) {
                    if (icon != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CompositionLocalProvider(LocalContentColor provides palette.contentVariant) {
                                icon.invoke()
                            }
                        }
                    }
                    if (title != null) {
                        Text(
                            text = title,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = if (hasBody) 12.dp else 0.dp),
                            style = MpeixTheme.typography.header3,
                            color = palette.content,
                            textAlign = TextAlign.Center,
                        )
                    }
                    if (hasBody) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f, fill = false)
                                .verticalScroll(rememberScrollState()),
                        ) {
                            if (text != null) {
                                Text(
                                    text = text,
                                    style = MpeixTheme.typography.paragraphNormal,
                                    color = palette.contentVariant,
                                    modifier = if (content != null) {
                                        Modifier.padding(bottom = 16.dp)
                                    } else {
                                        Modifier
                                    },
                                )
                            }
                            if (content != null) {
                                if (text != null) {
                                    HorizontalDivider(thickness = 1.dp, color = palette.outline)
                                }
                                content.invoke()
                                if (text != null) {
                                    HorizontalDivider(thickness = 1.dp, color = palette.outline)
                                }
                            }
                        }
                    }
                    CompositionLocalProvider(
                        LocalContentColor provides palette.primary,
                        LocalTextStyle provides MpeixTheme.typography.labelBig,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            dismissButton?.invoke()
                            confirmButton.invoke()
                        }
                    }
                }
            }
        }
    }
}

@Preview
@Composable
private fun BasicAlertDialogPreview() {
    MpeixTheme {
        val alertDialogState = rememberAlertDialogState(dialogVisible = true)
        AlertDialog(
            onDismissRequest = { /* no-op */ },
            state = alertDialogState,
        ) { innerPadding ->
            Column(
                modifier = Modifier.padding(innerPadding),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(text = "Some dialog content1")
                Text(text = "Some dialog content2")
            }
        }
    }
}

@Preview
@Composable
private fun LayoutAlertDialogPreview() {
    MpeixTheme {
        val alertDialogState = rememberAlertDialogState(dialogVisible = true)
        AlertDialog(
            onDismissRequest = { /* no-op */ },
            state = alertDialogState,
            confirmButton = {
                TextButton(
                    onClick = { /* no-op */ },
                ) {
                    Text(text = "Confirm")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { /* no-op */ },
                ) {
                    Text(text = "Cancel")
                }
            },
            icon = {
                Icon(Icons.Outlined.ShoppingCart, contentDescription = null)
            },
            title = "Are you sure?",
            text = "Are you really sure what you do? Just go out and touch the grass:",
            content = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .background(MpeixTheme.palette.surfacePlus1),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(text = "Some grass to be touched")
                }
            }
        )
    }
}

@Preview
@Composable
private fun LayoutAlertDialogOledPreview() {
    MpeixTheme(themeStyle = MpeixThemeStyle.OLED) {
        val alertDialogState = rememberAlertDialogState(dialogVisible = true)
        AlertDialog(
            onDismissRequest = { /* no-op */ },
            state = alertDialogState,
            confirmButton = {
                TextButton(onClick = { /* no-op */ }) {
                    Text(text = "Sign out")
                }
            },
            dismissButton = {
                TextButton(onClick = { /* no-op */ }) {
                    Text(text = "Cancel")
                }
            },
            title = "Sign out of BARS?",
            text = "Saved data on this device will be removed.",
        )
    }
}
