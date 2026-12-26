@file:OptIn(ExperimentalMaterial3Api::class)

package kekmech.ru.shared.bars

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kekmech.ru.lib_bars_parser.BarsRole
import kekmech.ru.res_strings_cmp.Res
import kekmech.ru.res_strings_cmp.action_retry
import kekmech.ru.res_strings_cmp.bauth_offline_banner
import kekmech.ru.res_strings_cmp.bauth_role_curator
import kekmech.ru.res_strings_cmp.bauth_role_department
import kekmech.ru.res_strings_cmp.bauth_role_gek
import kekmech.ru.res_strings_cmp.bauth_role_student
import kekmech.ru.res_strings_cmp.bauth_role_teacher
import kekmech.ru.ui_icons.MpeiIcons
import kekmech.ru.ui_theme.theme.MpeixTheme
import org.jetbrains.compose.resources.stringResource

private val HorizontalPadding = 16.dp
private val ChipSpacing = 8.dp
private val ChipCornerRadius = 8.dp
private val ChipBorderWidth = 1.dp
private val BannerCornerRadius = 12.dp
private val BannerBorderWidth = 1.dp
private val BannerHorizontalPadding = 14.dp
private val BannerVerticalPadding = 10.dp
private val BannerEndPaddingCompact = 6.dp
private val BannerErrorVerticalPadding = 4.dp
private val BannerElementSpacing = 10.dp
private val BannerIconSize = 18.dp
private val RetryHorizontalPadding = 10.dp
private val RetryVerticalPadding = 6.dp
private val MinTouchTarget = 48.dp
private const val BorderAlpha = 0.35f
private const val ErrorMaxLines = 3

/** Returns the localized label for a BARS portal [role]. */
@Composable
public fun barsRoleTitle(role: BarsRole): String =
    when (role) {
        BarsRole.STUDENT -> stringResource(Res.string.bauth_role_student)
        BarsRole.TEACHER -> stringResource(Res.string.bauth_role_teacher)
        BarsRole.CURATOR -> stringResource(Res.string.bauth_role_curator)
        BarsRole.DEPARTMENT_HEAD -> stringResource(Res.string.bauth_role_department)
        BarsRole.GEK -> stringResource(Res.string.bauth_role_gek)
    }

/**
 * Horizontally scrollable row of role chips styled with [MpeixTheme.palette].
 * Renders nothing when fewer than two roles are available so single-role users see no clutter.
 */
@Composable
public fun BarsRoleSwitcher(
    activeRole: BarsRole,
    availableRoles: Set<BarsRole>,
    onSelectRole: (BarsRole) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (availableRoles.size <= 1) return

    val orderedRoles = remember(availableRoles) {
        BarsRole.entries.filter { it in availableRoles }
    }
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography

    LazyRow(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = HorizontalPadding),
        horizontalArrangement = Arrangement.spacedBy(ChipSpacing),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items(
            items = orderedRoles,
            key = { role -> role.name },
        ) { role ->
            val selected = role == activeRole
            FilterChip(
                selected = selected,
                onClick = {
                    if (!selected) {
                        onSelectRole(role)
                    }
                },
                label = {
                    Text(
                        text = barsRoleTitle(role),
                        style = typography.labelBig,
                        maxLines = 1,
                    )
                },
                shape = RoundedCornerShape(ChipCornerRadius),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = selected,
                    borderColor = palette.outline,
                    selectedBorderColor = palette.primaryContainer,
                    borderWidth = ChipBorderWidth,
                    selectedBorderWidth = ChipBorderWidth,
                ),
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = palette.surface,
                    labelColor = palette.contentVariant,
                    selectedContainerColor = palette.primaryContainer,
                    selectedLabelColor = palette.onPrimaryContainer,
                ),
            )
        }
    }
}

/**
 * Compact session status banner for the BARS screen.
 * Shows an offline cache notice when [offline] is true, or an error message with a retry action
 * when [error] is non-blank. Renders nothing when the session is online and error-free.
 */
@Composable
public fun BarsSessionBanner(
    offline: Boolean,
    error: String?,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val trimmedError = error?.trim()?.takeIf(String::isNotEmpty)
    when {
        offline -> OfflineSessionBanner(modifier = modifier)
        trimmedError != null -> ErrorSessionBanner(
            message = trimmedError,
            onRetry = onRetry,
            modifier = modifier,
        )
    }
}

@Composable
private fun OfflineSessionBanner(modifier: Modifier = Modifier) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(BannerCornerRadius),
        color = palette.yellowBgMarkColor,
        contentColor = palette.yellowMarkColor,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        border = BorderStroke(BannerBorderWidth, palette.yellowMarkColor.copy(alpha = BorderAlpha)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = BannerHorizontalPadding, vertical = BannerVerticalPadding),
            horizontalArrangement = Arrangement.spacedBy(BannerElementSpacing),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = MpeiIcons.WifiOff,
                contentDescription = null,
                tint = palette.yellowMarkColor,
                modifier = Modifier.size(BannerIconSize),
            )
            Text(
                text = stringResource(Res.string.bauth_offline_banner),
                style = typography.labelBig,
                color = palette.yellowMarkColor,
            )
        }
    }
}

@Composable
private fun ErrorSessionBanner(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(BannerCornerRadius),
        color = palette.errorContainer,
        contentColor = palette.onErrorContainer,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        border = BorderStroke(BannerBorderWidth, palette.error.copy(alpha = BorderAlpha)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = BannerHorizontalPadding,
                    end = BannerEndPaddingCompact,
                    top = BannerErrorVerticalPadding,
                    bottom = BannerErrorVerticalPadding,
                ),
            horizontalArrangement = Arrangement.spacedBy(BannerElementSpacing),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = MpeiIcons.Error,
                contentDescription = null,
                tint = palette.error,
                modifier = Modifier.size(BannerIconSize),
            )
            Text(
                text = message,
                style = typography.labelBig,
                color = palette.onErrorContainer,
                maxLines = ErrorMaxLines,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            TextButton(
                onClick = onRetry,
                modifier = Modifier.heightIn(min = MinTouchTarget),
                colors = ButtonDefaults.textButtonColors(contentColor = palette.error),
                contentPadding = PaddingValues(
                    horizontal = RetryHorizontalPadding,
                    vertical = RetryVerticalPadding,
                ),
            ) {
                Text(
                    text = stringResource(Res.string.action_retry),
                    style = typography.labelBig,
                    maxLines = 1,
                )
            }
        }
    }
}
