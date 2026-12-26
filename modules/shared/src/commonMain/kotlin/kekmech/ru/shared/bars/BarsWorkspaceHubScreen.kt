@file:OptIn(ExperimentalMaterial3Api::class)

package kekmech.ru.shared.bars

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kekmech.ru.lib_bars_client.BarsPortalCategory
import kekmech.ru.lib_bars_client.BarsPortalEntry
import kekmech.ru.lib_bars_client.BarsPortalRouter
import kekmech.ru.lib_bars_parser.BarsRole
import kekmech.ru.res_strings_cmp.Res
import kekmech.ru.res_strings_cmp.action_cancel
import kekmech.ru.res_strings_cmp.bars_logout_confirm_body
import kekmech.ru.res_strings_cmp.bars_logout_confirm_title
import kekmech.ru.res_strings_cmp.bport_hub_cheatsheet_subtitle
import kekmech.ru.res_strings_cmp.bport_hub_cheatsheet_title
import kekmech.ru.res_strings_cmp.bport_hub_footer_note
import kekmech.ru.res_strings_cmp.bport_hub_role_desc_curator
import kekmech.ru.res_strings_cmp.bport_hub_role_desc_department_head
import kekmech.ru.res_strings_cmp.bport_hub_role_desc_gek
import kekmech.ru.res_strings_cmp.bport_hub_role_desc_student
import kekmech.ru.res_strings_cmp.bport_hub_role_desc_teacher
import kekmech.ru.res_strings_cmp.bport_hub_section_common
import kekmech.ru.res_strings_cmp.bport_hub_section_portal_title
import kekmech.ru.res_strings_cmp.bport_hub_section_shortcuts
import kekmech.ru.res_strings_cmp.bport_hub_shortcut_directory
import kekmech.ru.res_strings_cmp.bport_hub_shortcut_qr_presenter
import kekmech.ru.res_strings_cmp.bport_hub_shortcut_qr_scanner
import kekmech.ru.res_strings_cmp.bport_hub_shortcut_schedules
import kekmech.ru.res_strings_cmp.bport_hub_sign_out
import kekmech.ru.ui_icons.MpeiIcons
import kekmech.ru.ui_kit_buttons.MpeiDangerButton
import kekmech.ru.ui_kit_buttons.MpeiGhostButton
import kekmech.ru.ui_theme.theme.MpeixTheme
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private val ScreenHorizontalPadding = 16.dp
private val ScreenVerticalPadding = 16.dp
private val ItemSpacing = 12.dp
private val SectionTopSpacing = 4.dp
private val GridSpacing = 12.dp
private val CardCornerRadius = 12.dp
private val CardBorderWidth = 1.dp
private val CardPadding = 14.dp
private val CardCompactPadding = 12.dp
private val CardHeaderSpacing = 4.dp
private val CardRowSpacing = 12.dp
private val ShortcutIconSpacing = 8.dp
private val MinTouchTarget = 48.dp
private val ShortcutMinHeight = 76.dp
private val LeadingIconSize = 20.dp
private val TrailingIconSize = 18.dp
private val SignOutIconSize = 20.dp
private val DialogCornerRadius = 16.dp
private val DialogIconSize = 20.dp
private val DialogTitleSpacing = 10.dp
private val FooterTopPadding = 4.dp
private val FooterBottomPadding = 8.dp

private const val TABULAR_NUMS = "tnum"
private const val SHORTCUT_LABEL_MAX_LINES = 2
private const val ENTRY_TITLE_MAX_LINES = 2
private const val ENTRY_SUBTITLE_MAX_LINES = 2
private const val OLED_HIGHLIGHTED_BORDER_ALPHA = 0.5f

/** Maps a BARS portal [role] to its primary [BarsPortalCategory] section catalog. */
public fun portalCategoryForRole(role: BarsRole): BarsPortalCategory =
    when (role) {
        BarsRole.STUDENT -> BarsPortalCategory.LKS
        BarsRole.TEACHER -> BarsPortalCategory.LKP
        BarsRole.CURATOR -> BarsPortalCategory.LKG
        BarsRole.DEPARTMENT_HEAD -> BarsPortalCategory.LKPOD
        BarsRole.GEK -> BarsPortalCategory.GEK
    }

/**
 * Native workspace hub for authenticated BARS roles.
 *
 * Displays the active role identity card, quick native app tools, role-specific portal links,
 * and shared BARS portal services opened in the restricted in-app viewer.
 */
@Suppress("LongParameterList")
@Composable
public fun BarsWorkspaceHubScreen(
    activeRole: BarsRole,
    userName: String? = null,
    onOpenPortal: (url: String, title: String) -> Unit,
    onOpenEmployeeSchedules: () -> Unit,
    onOpenDirectory: () -> Unit,
    onOpenQrPresenter: () -> Unit,
    onOpenQrScanner: () -> Unit,
    onOpenCheatsheet: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = MpeixTheme.palette
    var showSignOutDialog by remember { mutableStateOf(false) }

    val roleEntries = remember(activeRole) {
        BarsPortalRouter.entriesFor(portalCategoryForRole(activeRole))
    }
    val commonEntries = remember {
        BarsPortalRouter.entriesFor(BarsPortalCategory.COMMON)
    }
    val highlightQrPresenter = activeRole == BarsRole.TEACHER || activeRole == BarsRole.CURATOR

    if (showSignOutDialog) {
        WorkspaceSignOutDialog(
            onConfirm = {
                showSignOutDialog = false
                onSignOut()
            },
            onDismiss = { showSignOutDialog = false },
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background),
        contentPadding = PaddingValues(
            horizontal = ScreenHorizontalPadding,
            vertical = ScreenVerticalPadding,
        ),
        verticalArrangement = Arrangement.spacedBy(ItemSpacing),
    ) {
        item(key = "role_header") {
            RoleIdentityHeaderCard(
                activeRole = activeRole,
                userName = userName,
                onRequestSignOut = { showSignOutDialog = true },
            )
        }

        item(key = "shortcuts_header") {
            SectionHeader(
                title = stringResource(Res.string.bport_hub_section_shortcuts),
                modifier = Modifier.padding(top = SectionTopSpacing),
            )
        }

        item(key = "shortcuts_grid") {
            WorkspaceShortcutsGrid(
                highlightQrPresenter = highlightQrPresenter,
                onOpenQrPresenter = onOpenQrPresenter,
                onOpenQrScanner = onOpenQrScanner,
                onOpenEmployeeSchedules = onOpenEmployeeSchedules,
                onOpenDirectory = onOpenDirectory,
                onOpenCheatsheet = onOpenCheatsheet,
            )
        }

        item(key = "role_portal_header") {
            SectionHeader(
                title = stringResource(
                    Res.string.bport_hub_section_portal_title,
                    barsRoleTitle(activeRole),
                ),
                modifier = Modifier.padding(top = SectionTopSpacing),
            )
        }

        items(
            items = roleEntries,
            key = { entry -> entry.id },
        ) { entry ->
            PortalEntryCard(
                entry = entry,
                onClick = { onOpenPortal(entry.url, entry.title) },
            )
        }

        item(key = "common_portal_header") {
            SectionHeader(
                title = stringResource(Res.string.bport_hub_section_common),
                modifier = Modifier.padding(top = SectionTopSpacing),
            )
        }

        items(
            items = commonEntries,
            key = { entry -> entry.id },
        ) { entry ->
            PortalEntryCard(
                entry = entry,
                onClick = { onOpenPortal(entry.url, entry.title) },
            )
        }

        item(key = "footer_note") {
            WorkspaceFooterNote()
        }
    }
}

private fun roleDescriptionRes(role: BarsRole): StringResource =
    when (role) {
        BarsRole.STUDENT -> Res.string.bport_hub_role_desc_student
        BarsRole.TEACHER -> Res.string.bport_hub_role_desc_teacher
        BarsRole.CURATOR -> Res.string.bport_hub_role_desc_curator
        BarsRole.DEPARTMENT_HEAD -> Res.string.bport_hub_role_desc_department_head
        BarsRole.GEK -> Res.string.bport_hub_role_desc_gek
    }

@Composable
private fun RoleIdentityHeaderCard(
    activeRole: BarsRole,
    userName: String?,
    onRequestSignOut: () -> Unit,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography
    val cleanUserName = userName?.trim()?.takeIf(String::isNotEmpty)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(CardCornerRadius),
        color = palette.surface,
        border = BorderStroke(CardBorderWidth, palette.outline),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = CardPadding, top = CardPadding, bottom = CardPadding, end = CardHeaderSpacing),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(CardRowSpacing),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(CardHeaderSpacing),
            ) {
                Text(
                    text = barsRoleTitle(activeRole),
                    style = typography.header3.copy(fontWeight = FontWeight.Bold),
                    color = palette.content,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (cleanUserName != null) {
                    Text(
                        text = cleanUserName,
                        style = typography.labelBig,
                        color = palette.primary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = stringResource(roleDescriptionRes(activeRole)),
                    style = typography.paragraphNormal,
                    color = palette.contentVariant,
                )
            }

            IconButton(
                onClick = onRequestSignOut,
                modifier = Modifier.sizeIn(minWidth = MinTouchTarget, minHeight = MinTouchTarget),
            ) {
                Icon(
                    imageVector = MpeiIcons.Logout,
                    contentDescription = stringResource(Res.string.bport_hub_sign_out),
                    tint = palette.contentVariant,
                    modifier = Modifier.size(SignOutIconSize),
                )
            }
        }
    }
}

@Composable
private fun WorkspaceShortcutsGrid(
    highlightQrPresenter: Boolean,
    onOpenQrPresenter: () -> Unit,
    onOpenQrScanner: () -> Unit,
    onOpenEmployeeSchedules: () -> Unit,
    onOpenDirectory: () -> Unit,
    onOpenCheatsheet: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(GridSpacing),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(GridSpacing),
        ) {
            ShortcutGridCard(
                title = stringResource(Res.string.bport_hub_shortcut_qr_presenter),
                icon = MpeiIcons.QrCode,
                highlighted = highlightQrPresenter,
                onClick = onOpenQrPresenter,
                modifier = Modifier.weight(1f),
            )
            ShortcutGridCard(
                title = stringResource(Res.string.bport_hub_shortcut_qr_scanner),
                icon = MpeiIcons.QrCode,
                highlighted = false,
                onClick = onOpenQrScanner,
                modifier = Modifier.weight(1f),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(GridSpacing),
        ) {
            ShortcutGridCard(
                title = stringResource(Res.string.bport_hub_shortcut_schedules),
                icon = MpeiIcons.Calendar,
                highlighted = false,
                onClick = onOpenEmployeeSchedules,
                modifier = Modifier.weight(1f),
            )
            ShortcutGridCard(
                title = stringResource(Res.string.bport_hub_shortcut_directory),
                icon = MpeiIcons.Group,
                highlighted = false,
                onClick = onOpenDirectory,
                modifier = Modifier.weight(1f),
            )
        }
        CheatsheetRowCard(onClick = onOpenCheatsheet)
    }
}

@Composable
private fun ShortcutGridCard(
    title: String,
    icon: ImageVector,
    highlighted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography
    val containerColor = if (highlighted) palette.primaryContainer else palette.surface
    val borderColor = when {
        highlighted && palette.isOled -> palette.primary.copy(alpha = OLED_HIGHLIGHTED_BORDER_ALPHA)
        highlighted -> palette.primary
        else -> palette.outline
    }
    val contentColor = if (highlighted) palette.onPrimaryContainer else palette.content
    val iconColor = if (highlighted) palette.onPrimaryContainer else palette.primary

    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = ShortcutMinHeight),
        shape = RoundedCornerShape(CardCornerRadius),
        color = containerColor,
        contentColor = contentColor,
        border = BorderStroke(CardBorderWidth, borderColor),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(CardCompactPadding),
            verticalArrangement = Arrangement.spacedBy(ShortcutIconSpacing),
            horizontalAlignment = Alignment.Start,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconColor,
                modifier = Modifier.size(LeadingIconSize),
            )
            Text(
                text = title,
                style = typography.labelBig,
                color = contentColor,
                maxLines = SHORTCUT_LABEL_MAX_LINES,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun CheatsheetRowCard(onClick: () -> Unit) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography

    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = MinTouchTarget),
        shape = RoundedCornerShape(CardCornerRadius),
        color = palette.surface,
        contentColor = palette.content,
        border = BorderStroke(CardBorderWidth, palette.outline),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(CardPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(CardRowSpacing),
        ) {
            Icon(
                imageVector = MpeiIcons.Info,
                contentDescription = null,
                tint = palette.primary,
                modifier = Modifier.size(LeadingIconSize),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(CardHeaderSpacing),
            ) {
                Text(
                    text = stringResource(Res.string.bport_hub_cheatsheet_title),
                    style = typography.labelBig,
                    color = palette.content,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(Res.string.bport_hub_cheatsheet_subtitle),
                    style = typography.labelNormal.copy(fontFeatureSettings = TABULAR_NUMS),
                    color = palette.contentVariant,
                    maxLines = ENTRY_SUBTITLE_MAX_LINES,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                imageVector = MpeiIcons.ChevronRight,
                contentDescription = null,
                tint = palette.contentVariant,
                modifier = Modifier.size(TrailingIconSize),
            )
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography

    Text(
        text = title,
        style = typography.header4,
        color = palette.content,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier.fillMaxWidth(),
    )
}

@Composable
private fun PortalEntryCard(
    entry: BarsPortalEntry,
    onClick: () -> Unit,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography

    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = MinTouchTarget),
        shape = RoundedCornerShape(CardCornerRadius),
        color = palette.surface,
        contentColor = palette.content,
        border = BorderStroke(CardBorderWidth, palette.outline),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(CardPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(CardRowSpacing),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(CardHeaderSpacing),
            ) {
                Text(
                    text = entry.title,
                    style = typography.labelBig,
                    color = palette.content,
                    maxLines = ENTRY_TITLE_MAX_LINES,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = entry.subtitle,
                    style = typography.labelNormal,
                    color = palette.contentVariant,
                    maxLines = ENTRY_SUBTITLE_MAX_LINES,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                imageVector = MpeiIcons.ExternalLink,
                contentDescription = null,
                tint = palette.contentVariant,
                modifier = Modifier.size(TrailingIconSize),
            )
        }
    }
}

@Composable
private fun WorkspaceFooterNote() {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography

    Text(
        text = stringResource(Res.string.bport_hub_footer_note),
        style = typography.labelNormal,
        color = palette.contentVariant,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = FooterTopPadding, bottom = FooterBottomPadding),
    )
}

@Composable
private fun WorkspaceSignOutDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography
    val dialogShape = RoundedCornerShape(DialogCornerRadius)

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = if (palette.isOled) {
            Modifier.border(CardBorderWidth, palette.outline, dialogShape)
        } else {
            Modifier
        },
        shape = dialogShape,
        containerColor = palette.surface,
        titleContentColor = palette.content,
        textContentColor = palette.content,
        tonalElevation = 0.dp,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(DialogTitleSpacing),
            ) {
                Icon(
                    imageVector = MpeiIcons.Logout,
                    contentDescription = null,
                    tint = palette.error,
                    modifier = Modifier.size(DialogIconSize),
                )
                Text(
                    text = stringResource(Res.string.bars_logout_confirm_title),
                    style = typography.header4,
                    color = palette.content,
                )
            }
        },
        text = {
            Text(
                text = stringResource(Res.string.bars_logout_confirm_body),
                style = typography.paragraphNormal,
                color = palette.contentVariant,
            )
        },
        confirmButton = {
            MpeiDangerButton(
                text = stringResource(Res.string.bport_hub_sign_out),
                onClick = onConfirm,
            )
        },
        dismissButton = {
            MpeiGhostButton(
                text = stringResource(Res.string.action_cancel),
                onClick = onDismiss,
            )
        },
    )
}
