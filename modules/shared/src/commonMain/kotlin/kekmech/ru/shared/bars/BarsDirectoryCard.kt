package kekmech.ru.shared.bars

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kekmech.ru.lib_bars_parser.BarsDirectoryContact
import kekmech.ru.res_strings_cmp.Res
import kekmech.ru.res_strings_cmp.bpub_dir_count
import kekmech.ru.res_strings_cmp.bpub_dir_count_filtered
import kekmech.ru.res_strings_cmp.bpub_dir_empty_dynamic_body
import kekmech.ru.res_strings_cmp.bpub_dir_empty_dynamic_title
import kekmech.ru.res_strings_cmp.bpub_open_portal
import kekmech.ru.res_strings_cmp.bpub_retry
import kekmech.ru.ui_icons.MpeiIcons
import kekmech.ru.ui_kit_buttons.MpeiGhostButton
import kekmech.ru.ui_kit_buttons.MpeiPrimaryButton
import kekmech.ru.ui_theme.theme.MpeixTheme
import org.jetbrains.compose.resources.stringResource

private val CardCornerRadius = 12.dp
private val CardBorderWidth = 1.dp
private val CardPadding = 14.dp
private val CardContentSpacing = 8.dp
private val HeaderInnerSpacing = 4.dp
private val MetaRowSpacing = 8.dp
private val MetaIconTopOffset = 2.dp
private val BadgeCornerRadius = 6.dp
private val BadgeHorizontalPadding = 8.dp
private val BadgeVerticalPadding = 3.dp
private val ChipCornerRadius = 10.dp
private val ChipHorizontalPadding = 12.dp
private val ChipVerticalPadding = 10.dp
private val ChipIconSpacing = 8.dp
private val BannerCornerRadius = 12.dp
private val BannerHorizontalPadding = 12.dp
private val BannerVerticalPadding = 10.dp
private val BannerIconSpacing = 10.dp
private val EmptyCardPadding = 20.dp
private val EmptyCardSpacing = 12.dp
private val EmptyIconContainerSize = 48.dp
private val EmptyIconContainerRadius = 12.dp
private val ActionIconSize = 20.dp
private val InlineIconSize = 16.dp
private val ButtonIconSize = 18.dp
private val MinTouchTarget = 48.dp

private const val TABULAR_NUMS = "tnum"
private const val BANNER_BORDER_ALPHA = 0.35f
private const val OLED_BANNER_BORDER_ALPHA = 0.6f
private const val MAX_PHONE_LENGTH = 40
private const val MIN_PHONE_DIGITS = 3
private const val MAX_PHONE_DIGITS = 15
private const val MAX_NAME_LINES = 2
private const val MAX_DEPARTMENT_LINES = 3
private const val MAX_NOTE_LINES = 3
private const val MAX_BADGE_LINES = 2

private const val MAILTO_SCHEME = "mailto:"
private const val TEL_SCHEME = "tel:"

private val SAFE_PHONE_CHARS_REGEX = Regex("^[0-9+()\\s-]+$")
private val SAFE_DIALABLE_REGEX = Regex("^\\+?[0-9]{$MIN_PHONE_DIGITS,$MAX_PHONE_DIGITS}$")

@Composable
internal fun OfflineCacheBanner(message: String) {
    val palette = MpeixTheme.palette
    val borderAlpha = if (palette.isOled) OLED_BANNER_BORDER_ALPHA else BANNER_BORDER_ALPHA
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite },
        shape = RoundedCornerShape(BannerCornerRadius),
        color = palette.yellowBgMarkColor,
        border = BorderStroke(CardBorderWidth, palette.yellowMarkColor.copy(alpha = borderAlpha)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = BannerHorizontalPadding, vertical = BannerVerticalPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(BannerIconSpacing),
        ) {
            Icon(
                imageVector = MpeiIcons.WifiOff,
                contentDescription = null,
                modifier = Modifier.size(ButtonIconSize),
                tint = palette.yellowMarkColor,
            )
            Text(
                text = message,
                style = MpeixTheme.typography.labelNormal,
                color = palette.yellowMarkColor,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
internal fun DirectoryCountRow(
    filteredCount: Int,
    totalCount: Int,
    isFiltered: Boolean,
) {
    val palette = MpeixTheme.palette
    val label = if (isFiltered) {
        stringResource(Res.string.bpub_dir_count_filtered, filteredCount, totalCount)
    } else {
        stringResource(Res.string.bpub_dir_count, totalCount)
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(MetaRowSpacing),
    ) {
        Icon(
            imageVector = MpeiIcons.Group,
            contentDescription = null,
            modifier = Modifier.size(InlineIconSize),
            tint = palette.contentVariant,
        )
        Text(
            text = label,
            style = MpeixTheme.typography.labelNormal.copy(fontFeatureSettings = TABULAR_NUMS),
            color = palette.contentVariant,
        )
    }
}

@Composable
internal fun DynamicReportEmptyCard(
    kindTitle: String,
    onOpenPortal: () -> Unit,
    onRetry: () -> Unit,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(CardCornerRadius),
        color = palette.surface,
        border = BorderStroke(CardBorderWidth, palette.outline),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(EmptyCardPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(EmptyCardSpacing),
        ) {
            Box(
                modifier = Modifier
                    .size(EmptyIconContainerSize)
                    .background(
                        color = palette.primaryContainer,
                        shape = RoundedCornerShape(EmptyIconContainerRadius),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = MpeiIcons.Info,
                    contentDescription = null,
                    modifier = Modifier.size(ActionIconSize),
                    tint = palette.onPrimaryContainer,
                )
            }
            Text(
                text = kindTitle,
                style = typography.labelNormal,
                color = palette.primary,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(Res.string.bpub_dir_empty_dynamic_title),
                style = typography.header4,
                color = palette.content,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(Res.string.bpub_dir_empty_dynamic_body),
                style = typography.paragraphNormal,
                color = palette.contentVariant,
                textAlign = TextAlign.Center,
            )
            MpeiPrimaryButton(
                text = stringResource(Res.string.bpub_open_portal),
                onClick = onOpenPortal,
                modifier = Modifier.fillMaxWidth(),
                leadingIcon = {
                    Icon(
                        imageVector = MpeiIcons.ExternalLink,
                        contentDescription = null,
                        modifier = Modifier.size(ButtonIconSize),
                    )
                },
            )
            MpeiGhostButton(
                text = stringResource(Res.string.bpub_retry),
                onClick = onRetry,
            )
        }
    }
}

@Composable
internal fun DirectoryContactCard(
    contact: BarsDirectoryContact,
    onEmailCopied: (String) -> Unit,
) {
    val palette = MpeixTheme.palette
    val uriHandler = LocalUriHandler.current
    val safeEmail = remember(contact.email) { validateSafeEmail(contact.email) }
    val safeTelUri = remember(contact.phone) { extractSafeTelUri(contact.phone) }
    val rawPhone = contact.phone?.trim()?.takeIf { it.isNotEmpty() }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(CardCornerRadius),
        color = palette.surface,
        border = BorderStroke(CardBorderWidth, palette.outline),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(CardPadding),
            verticalArrangement = Arrangement.spacedBy(CardContentSpacing),
        ) {
            ContactHeader(name = contact.name, role = contact.role)
            if (contact.department.isNotBlank()) {
                ContactMetaRow(
                    icon = MpeiIcons.Building,
                    text = contact.department,
                    maxLines = MAX_DEPARTMENT_LINES,
                )
            }
            val note = contact.note?.trim().orEmpty()
            if (note.isNotEmpty()) {
                ContactMetaRow(
                    icon = MpeiIcons.Info,
                    text = note,
                    maxLines = MAX_NOTE_LINES,
                )
            }
            ContactActionsBlock(
                safeEmail = safeEmail,
                rawPhone = rawPhone,
                safeTelUri = safeTelUri,
                onEmailCopied = onEmailCopied,
                onOpenUri = { uri -> runCatching { uriHandler.openUri(uri) } },
            )
        }
    }
}

@Composable
private fun ContactHeader(name: String, role: String) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography
    Column(verticalArrangement = Arrangement.spacedBy(HeaderInnerSpacing)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(MetaRowSpacing),
        ) {
            Icon(
                imageVector = MpeiIcons.Person,
                contentDescription = null,
                modifier = Modifier
                    .padding(top = MetaIconTopOffset)
                    .size(InlineIconSize),
                tint = palette.primary,
            )
            Text(
                text = name,
                style = typography.paragraphBigAccent,
                color = palette.content,
                maxLines = MAX_NAME_LINES,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }
        if (role.isNotBlank()) {
            RoleBadge(role = role)
        }
    }
}

@Composable
private fun RoleBadge(role: String) {
    val palette = MpeixTheme.palette
    Surface(
        shape = RoundedCornerShape(BadgeCornerRadius),
        color = palette.primaryContainer,
    ) {
        Text(
            text = role,
            style = MpeixTheme.typography.labelNormal,
            color = palette.onPrimaryContainer,
            maxLines = MAX_BADGE_LINES,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(
                horizontal = BadgeHorizontalPadding,
                vertical = BadgeVerticalPadding,
            ),
        )
    }
}

@Composable
private fun ContactMetaRow(
    icon: ImageVector,
    text: String,
    maxLines: Int,
) {
    val palette = MpeixTheme.palette
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(MetaRowSpacing),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier
                .padding(top = MetaIconTopOffset)
                .size(InlineIconSize),
            tint = palette.contentVariant,
        )
        Text(
            text = text,
            style = MpeixTheme.typography.paragraphNormal,
            color = palette.contentVariant,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun ContactActionsBlock(
    safeEmail: String?,
    rawPhone: String?,
    safeTelUri: String?,
    onEmailCopied: (String) -> Unit,
    onOpenUri: (String) -> Unit,
) {
    if (safeEmail == null && rawPhone == null) return
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(CardContentSpacing),
    ) {
        if (safeEmail != null) {
            EmailCopyChip(
                email = safeEmail,
                onCopied = onEmailCopied,
                onOpenMailto = { validated -> onOpenUri("$MAILTO_SCHEME$validated") },
                fullWidth = true,
            )
        }
        if (rawPhone != null && safeTelUri != null) {
            ContactActionChip(
                label = rawPhone,
                tabularNums = true,
                onClick = { onOpenUri(safeTelUri) },
            )
        } else if (rawPhone != null) {
            Text(
                text = rawPhone,
                style = MpeixTheme.typography.paragraphNormal.copy(fontFeatureSettings = TABULAR_NUMS),
                color = MpeixTheme.palette.contentVariant,
            )
        }
    }
}

@Composable
private fun ContactActionChip(
    label: String,
    tabularNums: Boolean,
    onClick: () -> Unit,
) {
    val palette = MpeixTheme.palette
    val textStyle = if (tabularNums) {
        MpeixTheme.typography.labelBig.copy(fontFeatureSettings = TABULAR_NUMS)
    } else {
        MpeixTheme.typography.labelBig
    }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = MinTouchTarget)
            .clickable(role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(ChipCornerRadius),
        color = palette.surfacePlus2,
        border = BorderStroke(CardBorderWidth, palette.outline),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = ChipHorizontalPadding, vertical = ChipVerticalPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(ChipIconSpacing),
        ) {
            Text(
                text = label,
                style = textStyle,
                color = palette.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Icon(
                imageVector = MpeiIcons.ExternalLink,
                contentDescription = null,
                modifier = Modifier.size(InlineIconSize),
                tint = palette.primary,
            )
        }
    }
}

internal fun filterDirectoryContacts(
    contacts: List<BarsDirectoryContact>,
    query: String,
): List<BarsDirectoryContact> {
    val normalized = query.trim().lowercase()
    if (normalized.isEmpty()) return contacts
    return contacts.filter { contact ->
        contact.name.lowercase().contains(normalized) ||
            contact.department.lowercase().contains(normalized) ||
            contact.role.lowercase().contains(normalized) ||
            contact.email?.lowercase()?.contains(normalized) == true ||
            contact.phone?.lowercase()?.contains(normalized) == true ||
            contact.note?.lowercase()?.contains(normalized) == true
    }
}

private fun extractSafeTelUri(raw: String?): String? {
    val candidate = raw?.trim()?.takeIf { it.isNotEmpty() && it.length <= MAX_PHONE_LENGTH }
        ?: return null
    if (!SAFE_PHONE_CHARS_REGEX.matches(candidate)) return null
    val dialable = StringBuilder()
    for (ch in candidate) {
        when {
            ch == '+' && dialable.isEmpty() -> dialable.append(ch)
            ch == '+' -> return null
            ch in '0'..'9' -> dialable.append(ch)
        }
    }
    val normalized = dialable.toString()
    return if (SAFE_DIALABLE_REGEX.matches(normalized)) "$TEL_SCHEME$normalized" else null
}
