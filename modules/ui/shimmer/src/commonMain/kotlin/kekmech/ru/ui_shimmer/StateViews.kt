package kekmech.ru.ui_shimmer

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kekmech.ru.ui_theme.theme.MpeixTheme

private object StateViewTokens {
    val HorizontalPadding = 24.dp
    val VerticalPadding = 32.dp
    val IconBottomSpacing = 16.dp
    val SubtitleTopSpacing = 8.dp
    val ActionTopSpacing = 20.dp
    val MinTouchTarget = 48.dp
    val ButtonHorizontalPadding = 24.dp
    val ButtonVerticalPadding = 12.dp
    val ButtonCornerRadius = 12.dp

    val ProgressSize = 28.dp
    val ProgressStrokeWidth = 2.5.dp
    val ProgressLabelSpacing = 12.dp

    val CardCornerRadius = 12.dp
    val CardHorizontalPadding = 16.dp
    val CardVerticalPadding = 14.dp
    val CardLineSpacing = 10.dp
    val SkeletonCornerRadius = 6.dp
    val SkeletonTitleHeight = 18.dp
    val SkeletonBodyHeight = 14.dp

    const val OLED_OUTLINE_ALPHA = 1.0f
    const val STANDARD_OUTLINE_ALPHA = 0.6f
    const val SINGLE_LINE_WIDTH = 0.7f
    const val TITLE_LINE_WIDTH = 0.62f
    const val LAST_LINE_WIDTH = 0.48f
    const val FULL_LINE_WIDTH = 1.0f
    const val SECONDARY_LINE_WIDTH = 0.92f
}

/**
 * Shared empty state adapted to Light, Soft Dark, and OLED palettes.
 */
@Composable
public fun MpeiEmptyState(
    title: String,
    subtitle: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    icon: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                horizontal = StateViewTokens.HorizontalPadding,
                vertical = StateViewTokens.VerticalPadding,
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        if (icon != null) {
            CompositionLocalProvider(LocalContentColor provides palette.contentVariant) {
                Box(contentAlignment = Alignment.Center) {
                    icon()
                }
            }
            Spacer(modifier = Modifier.height(StateViewTokens.IconBottomSpacing))
        }
        Text(
            text = title,
            style = typography.header4,
            color = palette.content,
            textAlign = TextAlign.Center,
        )
        if (!subtitle.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(StateViewTokens.SubtitleTopSpacing))
            Text(
                text = subtitle,
                style = typography.paragraphNormal,
                color = palette.contentVariant,
                textAlign = TextAlign.Center,
            )
        }
        if (!actionLabel.isNullOrBlank() && onAction != null) {
            Spacer(modifier = Modifier.height(StateViewTokens.ActionTopSpacing))
            StateActionButton(
                label = actionLabel,
                onClick = onAction,
            )
        }
    }
}

/**
 * Shared error state adapted to Light, Soft Dark, and OLED palettes with an accessible retry action.
 */
@Composable
public fun MpeiErrorState(
    title: String,
    message: String? = null,
    retryLabel: String = "Повторить",
    onRetry: (() -> Unit)? = null,
    icon: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                horizontal = StateViewTokens.HorizontalPadding,
                vertical = StateViewTokens.VerticalPadding,
            )
            .semantics { liveRegion = LiveRegionMode.Polite },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        if (icon != null) {
            CompositionLocalProvider(LocalContentColor provides palette.error) {
                Box(contentAlignment = Alignment.Center) {
                    icon()
                }
            }
            Spacer(modifier = Modifier.height(StateViewTokens.IconBottomSpacing))
        }
        Text(
            text = title,
            style = typography.header4,
            color = palette.content,
            textAlign = TextAlign.Center,
        )
        if (!message.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(StateViewTokens.SubtitleTopSpacing))
            Text(
                text = message,
                style = typography.paragraphNormal,
                color = palette.contentVariant,
                textAlign = TextAlign.Center,
            )
        }
        if (onRetry != null && retryLabel.isNotBlank()) {
            Spacer(modifier = Modifier.height(StateViewTokens.ActionTopSpacing))
            StateActionButton(
                label = retryLabel,
                onClick = onRetry,
            )
        }
    }
}

/**
 * Shared compact loading state adapted to Light, Soft Dark, and OLED palettes.
 */
@Composable
public fun MpeiLoadingState(
    label: String? = null,
    modifier: Modifier = Modifier,
) {
    val palette = MpeixTheme.palette
    val typography = MpeixTheme.typography

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                horizontal = StateViewTokens.HorizontalPadding,
                vertical = StateViewTokens.VerticalPadding,
            )
            .semantics { liveRegion = LiveRegionMode.Polite },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(StateViewTokens.ProgressSize),
            color = palette.primary,
            trackColor = palette.surfacePlus3,
            strokeWidth = StateViewTokens.ProgressStrokeWidth,
        )
        if (!label.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(StateViewTokens.ProgressLabelSpacing))
            Text(
                text = label,
                style = typography.paragraphNormal,
                color = palette.contentVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/**
 * Lightweight skeleton card backed by [Modifier.shimmer] with no offscreen GPU buffers.
 */
@Composable
public fun MpeiSkeletonCard(
    lines: Int = 3,
    modifier: Modifier = Modifier,
) {
    val palette = MpeixTheme.palette
    val lineCount = lines.coerceAtLeast(1)
    val outlineAlpha = if (palette.isOled) {
        StateViewTokens.OLED_OUTLINE_ALPHA
    } else {
        StateViewTokens.STANDARD_OUTLINE_ALPHA
    }
    val lineShape = RoundedCornerShape(StateViewTokens.SkeletonCornerRadius)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(StateViewTokens.CardCornerRadius),
        color = palette.surface,
        border = BorderStroke(1.dp, palette.outline.copy(alpha = outlineAlpha)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = StateViewTokens.CardHorizontalPadding,
                    vertical = StateViewTokens.CardVerticalPadding,
                )
                .shimmer(),
            verticalArrangement = Arrangement.spacedBy(StateViewTokens.CardLineSpacing),
        ) {
            for (index in 0 until lineCount) {
                val height = if (index == 0 && lineCount > 1) {
                    StateViewTokens.SkeletonTitleHeight
                } else {
                    StateViewTokens.SkeletonBodyHeight
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth(skeletonLineWidth(index = index, totalLines = lineCount))
                        .height(height)
                        .background(palette.shimmer, lineShape),
                )
            }
        }
    }
}

@Composable
private fun StateActionButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = MpeixTheme.palette
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(StateViewTokens.ButtonCornerRadius),
        colors = ButtonDefaults.buttonColors(
            containerColor = palette.primary,
            contentColor = palette.contentAccent,
        ),
        contentPadding = PaddingValues(
            horizontal = StateViewTokens.ButtonHorizontalPadding,
            vertical = StateViewTokens.ButtonVerticalPadding,
        ),
        modifier = modifier.heightIn(min = StateViewTokens.MinTouchTarget),
    ) {
        Text(
            text = label,
            style = MpeixTheme.typography.labelBig,
        )
    }
}

private fun skeletonLineWidth(index: Int, totalLines: Int): Float = when {
    totalLines == 1 -> StateViewTokens.SINGLE_LINE_WIDTH
    index == 0 -> StateViewTokens.TITLE_LINE_WIDTH
    index == totalLines - 1 -> StateViewTokens.LAST_LINE_WIDTH
    index % 2 == 1 -> StateViewTokens.FULL_LINE_WIDTH
    else -> StateViewTokens.SECONDARY_LINE_WIDTH
}
