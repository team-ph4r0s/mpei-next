package kekmech.ru.shared.bars

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kekmech.ru.res_strings_cmp.Res
import kekmech.ru.res_strings_cmp.bauth_email_copy_label
import kekmech.ru.res_strings_cmp.bauth_email_open_mail
import kekmech.ru.ui_icons.MpeiIcons
import kekmech.ru.ui_theme.theme.MpeixTheme
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource

private val CompactCornerRadius = 8.dp
private val FullWidthCornerRadius = 10.dp
private val SnackbarCornerRadius = 10.dp
private val HairlineWidth = 1.dp
private val ChipHorizontalPadding = 12.dp
private val ChipVerticalPadding = 8.dp
private val IconSpacing = 8.dp
private val TrailingIconSize = 16.dp
private val MailIconSize = 18.dp
private val DividerHeight = 20.dp
private val MinTouchTarget = 48.dp

private const val MAX_EMAIL_LENGTH = 254
private const val COPIED_RESET_DELAY_MS = 1500L
private const val EMAIL_MAX_LINES = 1

// Compatibility fallback kept for BarsDirectoryScreen and EmployeeSchedulesScreen (outside Wave 7.1 scope).
internal const val EMAIL_COPIED_MESSAGE = "Почта скопирована"

private val ValidEmailRegex = Regex("""^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$""")

internal fun validateSafeEmail(rawEmail: String?): String? {
    val trimmed = rawEmail?.trim()?.takeIf { it.isNotEmpty() && it.length <= MAX_EMAIL_LENGTH }
        ?: return null
    return trimmed.takeIf(ValidEmailRegex::matches)
}

@Composable
internal fun EmailCopyChip(
    email: String,
    modifier: Modifier = Modifier,
    onCopied: (String) -> Unit = {},
    onOpenMailto: ((String) -> Unit)? = null,
    fullWidth: Boolean = false,
) {
    val safeEmail = remember(email) { validateSafeEmail(email) } ?: return
    val palette = MpeixTheme.palette
    val clipboardManager = LocalClipboardManager.current
    var copied by remember(safeEmail) { mutableStateOf(false) }
    var copyNonce by remember(safeEmail) { mutableIntStateOf(0) }

    LaunchedEffect(copyNonce) {
        if (copyNonce > 0) {
            delay(COPIED_RESET_DELAY_MS)
            copied = false
        }
    }

    val copyAction: () -> Unit = {
        clipboardManager.setText(AnnotatedString(safeEmail))
        copied = true
        copyNonce += 1
        onCopied(safeEmail)
    }

    val shape = RoundedCornerShape(if (fullWidth) FullWidthCornerRadius else CompactCornerRadius)
    val containerColor = if (fullWidth) palette.surfacePlus2 else palette.surfacePlus1
    val surfaceModifier = (if (fullWidth) modifier.fillMaxWidth() else modifier)
        .heightIn(min = MinTouchTarget)

    Surface(
        modifier = surfaceModifier,
        shape = shape,
        color = containerColor,
        contentColor = palette.content,
        border = BorderStroke(HairlineWidth, palette.outline),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Row(
            modifier = if (fullWidth) Modifier.fillMaxWidth() else Modifier,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            EmailCopyBody(
                email = safeEmail,
                copied = copied,
                fullWidth = fullWidth,
                onCopy = copyAction,
                onLongClick = onOpenMailto?.let { handler -> { handler(safeEmail) } },
                modifier = if (fullWidth) Modifier.weight(1f) else Modifier.weight(1f, fill = false),
            )
            if (onOpenMailto != null) {
                Box(
                    modifier = Modifier
                        .width(HairlineWidth)
                        .height(DividerHeight)
                        .background(palette.outline),
                )
                EmailMailtoButton(onClick = { onOpenMailto(safeEmail) })
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun EmailCopyBody(
    email: String,
    copied: Boolean,
    fullWidth: Boolean,
    onCopy: () -> Unit,
    onLongClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val palette = MpeixTheme.palette
    val copyActionLabel = stringResource(Res.string.bauth_email_copy_label)
    val openMailDescription = stringResource(Res.string.bauth_email_open_mail)
    val clickModifier = if (onLongClick != null) {
        Modifier.combinedClickable(
            role = Role.Button,
            onClickLabel = copyActionLabel,
            onLongClickLabel = openMailDescription,
            onClick = onCopy,
            onLongClick = onLongClick,
        )
    } else {
        Modifier.clickable(
            role = Role.Button,
            onClickLabel = copyActionLabel,
            onClick = onCopy,
        )
    }

    Row(
        modifier = modifier
            .heightIn(min = MinTouchTarget)
            .then(clickModifier)
            .padding(horizontal = ChipHorizontalPadding, vertical = ChipVerticalPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(IconSpacing),
    ) {
        Text(
            text = email,
            style = MpeixTheme.typography.labelBig,
            color = palette.content,
            maxLines = EMAIL_MAX_LINES,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = fullWidth),
        )
        Icon(
            imageVector = if (copied) MpeiIcons.Check else MpeiIcons.Copy,
            contentDescription = null,
            tint = if (copied) palette.primary else palette.contentVariant,
            modifier = Modifier.size(TrailingIconSize),
        )
    }
}

@Composable
private fun EmailMailtoButton(onClick: () -> Unit) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.sizeIn(minWidth = MinTouchTarget, minHeight = MinTouchTarget),
    ) {
        Icon(
            imageVector = MpeiIcons.Mail,
            contentDescription = stringResource(Res.string.bauth_email_open_mail),
            tint = MpeixTheme.palette.primary,
            modifier = Modifier.size(MailIconSize),
        )
    }
}

@Composable
internal fun EmailCopiedSnackbar(data: SnackbarData) {
    val palette = MpeixTheme.palette
    val shape = RoundedCornerShape(SnackbarCornerRadius)
    Snackbar(
        snackbarData = data,
        modifier = Modifier.border(BorderStroke(HairlineWidth, palette.outline), shape),
        shape = shape,
        containerColor = palette.surfacePlus2,
        contentColor = palette.content,
        actionColor = palette.primary,
    )
}
