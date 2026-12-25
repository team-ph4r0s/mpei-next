package kekmech.ru.ui_kit_buttons

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kekmech.ru.ui_theme.theme.MpeixTheme
import kekmech.ru.ui_theme.theme.MpeixThemeStyle
import org.jetbrains.compose.ui.tooling.preview.Preview

private val MpeiButtonShape = RoundedCornerShape(10.dp)
private val MpeiButtonMinHeight = 48.dp
private val MpeiButtonBorderWidth = 1.dp
private val MpeiButtonContentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)
private val MpeiGhostButtonContentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp)
private val MpeiButtonIconSize = 18.dp
private val MpeiButtonIconSpacing = 8.dp
private val MpeiButtonLoadingSize = 18.dp
private val MpeiButtonLoadingStrokeWidth = 2.dp
private const val MpeiDangerBorderAlpha = 0.35f
private const val MpeiDisabledBorderAlpha = 0.5f

/**
 * Primary action button in the "Инженерный минимализм МЭИ" button family.
 * Flat solid surface using [MpeixTheme.palette]'s primary accent pair.
 */
@Composable
public fun MpeiPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    leadingIcon: @Composable (() -> Unit)? = null,
) {
    val palette = MpeixTheme.palette
    MpeiBaseButton(
        text = text,
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(
            containerColor = palette.primary,
            contentColor = palette.contentAccent,
            disabledContainerColor = palette.surfacePlus2,
            disabledContentColor = palette.contentDisabled,
        ),
        indicatorColor = if (enabled) palette.contentAccent else palette.contentDisabled,
        border = null,
        contentPadding = MpeiButtonContentPadding,
        modifier = modifier,
        enabled = enabled,
        isLoading = isLoading,
        leadingIcon = leadingIcon,
    )
}

/**
 * Secondary outlined action button with a 1.dp border on [MpeixTheme.palette]'s surface color.
 */
@Composable
public fun MpeiSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    leadingIcon: @Composable (() -> Unit)? = null,
) {
    val palette = MpeixTheme.palette
    val borderColor = if (enabled) {
        palette.outline
    } else {
        palette.outline.copy(alpha = MpeiDisabledBorderAlpha)
    }
    MpeiBaseButton(
        text = text,
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(
            containerColor = palette.surface,
            contentColor = palette.content,
            disabledContainerColor = palette.surfacePlus2,
            disabledContentColor = palette.contentDisabled,
        ),
        indicatorColor = if (enabled) palette.content else palette.contentDisabled,
        border = BorderStroke(MpeiButtonBorderWidth, borderColor),
        contentPadding = MpeiButtonContentPadding,
        modifier = modifier,
        enabled = enabled,
        isLoading = isLoading,
        leadingIcon = leadingIcon,
    )
}

/**
 * Tonal action button for supporting actions using primary container tokens.
 */
@Composable
public fun MpeiTonalButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    leadingIcon: @Composable (() -> Unit)? = null,
) {
    val palette = MpeixTheme.palette
    MpeiBaseButton(
        text = text,
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(
            containerColor = palette.primaryContainer,
            contentColor = palette.onPrimaryContainer,
            disabledContainerColor = palette.surfacePlus2,
            disabledContentColor = palette.contentDisabled,
        ),
        indicatorColor = if (enabled) palette.onPrimaryContainer else palette.contentDisabled,
        border = null,
        contentPadding = MpeiButtonContentPadding,
        modifier = modifier,
        enabled = enabled,
        isLoading = isLoading,
        leadingIcon = leadingIcon,
    )
}

/**
 * Low-emphasis transparent text button for inline or secondary navigation actions.
 */
@Composable
public fun MpeiGhostButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    leadingIcon: @Composable (() -> Unit)? = null,
) {
    val palette = MpeixTheme.palette
    MpeiBaseButton(
        text = text,
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            contentColor = palette.primary,
            disabledContainerColor = Color.Transparent,
            disabledContentColor = palette.contentDisabled,
        ),
        indicatorColor = if (enabled) palette.primary else palette.contentDisabled,
        border = null,
        contentPadding = MpeiGhostButtonContentPadding,
        modifier = modifier,
        enabled = enabled,
        isLoading = isLoading,
        leadingIcon = leadingIcon,
    )
}

/**
 * Destructive action button using error container fill with a subtle error outline.
 */
@Composable
public fun MpeiDangerButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    leadingIcon: @Composable (() -> Unit)? = null,
) {
    val palette = MpeixTheme.palette
    val borderColor = if (enabled) {
        palette.error.copy(alpha = MpeiDangerBorderAlpha)
    } else {
        palette.outline.copy(alpha = MpeiDisabledBorderAlpha)
    }
    MpeiBaseButton(
        text = text,
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(
            containerColor = palette.errorContainer,
            contentColor = palette.onErrorContainer,
            disabledContainerColor = palette.surfacePlus2,
            disabledContentColor = palette.contentDisabled,
        ),
        indicatorColor = if (enabled) palette.onErrorContainer else palette.contentDisabled,
        border = BorderStroke(MpeiButtonBorderWidth, borderColor),
        contentPadding = MpeiButtonContentPadding,
        modifier = modifier,
        enabled = enabled,
        isLoading = isLoading,
        leadingIcon = leadingIcon,
    )
}

@Composable
private fun MpeiBaseButton(
    text: String,
    onClick: () -> Unit,
    colors: ButtonColors,
    indicatorColor: Color,
    border: BorderStroke?,
    contentPadding: PaddingValues,
    modifier: Modifier,
    enabled: Boolean,
    isLoading: Boolean,
    leadingIcon: @Composable (() -> Unit)?,
) {
    Button(
        onClick = {
            if (enabled && !isLoading) {
                onClick()
            }
        },
        enabled = enabled,
        shape = MpeiButtonShape,
        colors = colors,
        border = border,
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = 0.dp,
            pressedElevation = 0.dp,
            focusedElevation = 0.dp,
            hoveredElevation = 0.dp,
            disabledElevation = 0.dp,
        ),
        contentPadding = contentPadding,
        modifier = modifier.heightIn(min = MpeiButtonMinHeight),
    ) {
        MpeiButtonContent(
            text = text,
            isLoading = isLoading,
            indicatorColor = indicatorColor,
            leadingIcon = leadingIcon,
        )
    }
}

@Composable
private fun MpeiButtonContent(
    text: String,
    isLoading: Boolean,
    indicatorColor: Color,
    leadingIcon: @Composable (() -> Unit)?,
) {
    Box(contentAlignment = Alignment.Center) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.alpha(if (isLoading) 0f else 1f),
        ) {
            if (leadingIcon != null) {
                Box(
                    modifier = Modifier.size(MpeiButtonIconSize),
                    contentAlignment = Alignment.Center,
                ) {
                    leadingIcon()
                }
                Spacer(modifier = Modifier.width(MpeiButtonIconSpacing))
            }
            Text(
                text = text,
                style = MpeixTheme.typography.labelBig,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(MpeiButtonLoadingSize),
                color = indicatorColor,
                strokeWidth = MpeiButtonLoadingStrokeWidth,
            )
        }
    }
}

@Preview
@Composable
private fun MpeiButtonsLightPreview() {
    MpeiButtonsShowcase(themeStyle = MpeixThemeStyle.LIGHT)
}

@Preview
@Composable
private fun MpeiButtonsDarkPreview() {
    MpeiButtonsShowcase(themeStyle = MpeixThemeStyle.DARK)
}

@Preview
@Composable
private fun MpeiButtonsOledPreview() {
    MpeiButtonsShowcase(themeStyle = MpeixThemeStyle.OLED)
}

@Composable
private fun MpeiButtonsShowcase(themeStyle: MpeixThemeStyle) {
    MpeixTheme(themeStyle = themeStyle) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .background(MpeixTheme.palette.background)
                .padding(16.dp),
        ) {
            MpeiPrimaryButton(
                text = "Сохранить изменения",
                onClick = { /* no-op */ },
                modifier = Modifier.fillMaxWidth(),
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Check,
                        contentDescription = null,
                    )
                },
            )
            MpeiPrimaryButton(
                text = "Сохранить изменения",
                onClick = { /* no-op */ },
                modifier = Modifier.fillMaxWidth(),
                isLoading = true,
            )
            MpeiPrimaryButton(
                text = "Недоступно",
                onClick = { /* no-op */ },
                modifier = Modifier.fillMaxWidth(),
                enabled = false,
            )
            MpeiSecondaryButton(
                text = "Отмена",
                onClick = { /* no-op */ },
                modifier = Modifier.fillMaxWidth(),
            )
            MpeiTonalButton(
                text = "Добавить пару",
                onClick = { /* no-op */ },
                modifier = Modifier.fillMaxWidth(),
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = null,
                    )
                },
            )
            MpeiGhostButton(
                text = "Показать все",
                onClick = { /* no-op */ },
                modifier = Modifier.fillMaxWidth(),
            )
            MpeiDangerButton(
                text = "Выйти из аккаунта",
                onClick = { /* no-op */ },
                modifier = Modifier.fillMaxWidth(),
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Delete,
                        contentDescription = null,
                    )
                },
            )
        }
    }
}
