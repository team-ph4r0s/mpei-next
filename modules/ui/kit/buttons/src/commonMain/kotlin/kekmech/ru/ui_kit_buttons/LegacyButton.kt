package kekmech.ru.ui_kit_buttons

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastForEach
import kekmech.ru.ui_theme.theme.MpeixTheme
import kekmech.ru.ui_theme.theme.MpeixThemeStyle
import kotlinx.coroutines.delay
import org.jetbrains.compose.ui.tooling.preview.Preview

private val LegacyButtonShape = RoundedCornerShape(8.dp)
private val LegacyButtonMinHeight = 48.dp

@Composable
public fun LegacyButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = false,
    loading: Boolean = false,
) {
    val palette = MpeixTheme.palette
    val indicatorColor = if (enabled) palette.contentAccent else palette.contentDisabled

    Button(
        onClick = {
            if (enabled && !loading) {
                onClick.invoke()
            }
        },
        enabled = enabled,
        shape = LegacyButtonShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = palette.primary,
            contentColor = palette.contentAccent,
            disabledContainerColor = palette.surfacePlus2,
            disabledContentColor = palette.contentDisabled,
        ),
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = 0.dp,
            pressedElevation = 0.dp,
            focusedElevation = 0.dp,
            hoveredElevation = 0.dp,
            disabledElevation = 0.dp,
        ),
        modifier = modifier
            .heightIn(min = LegacyButtonMinHeight),
    ) {
        Box(
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = text,
                style = MpeixTheme.typography.labelBig,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.alpha(if (loading) 0f else 1f),
            )
            if (loading) {
                ThreeBounceAnimation(color = indicatorColor)
            }
        }
    }
}

/**
 * Copy-pasted from https://github.com/canopas/compose-animations-examples
 */
@Composable
private fun ThreeBounceAnimation(color: Color) {
    val dots = listOf(
        remember { Animatable(0.0f) },
        remember { Animatable(0.0f) },
        remember { Animatable(0.0f) },
    )

    dots.forEachIndexed { index, animatable ->
        LaunchedEffect(animatable) {
            delay(index * 200L)
            animatable.animateTo(
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(600, easing = FastOutLinearInEasing),
                    repeatMode = RepeatMode.Reverse,
                ),
            )
        }
    }

    val dys = dots.map { it.value }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        dys.fastForEach { dy ->
            Box(
                Modifier
                    .size(8.dp)
                    .alpha(dy)
                    .background(color = color, shape = CircleShape),
            )
        }
    }
}

@Preview
@Composable
private fun LegacyButtonLightPreview() {
    LegacyButtonShowcase(themeStyle = MpeixThemeStyle.LIGHT)
}

@Preview
@Composable
private fun LegacyButtonDarkPreview() {
    LegacyButtonShowcase(themeStyle = MpeixThemeStyle.DARK)
}

@Preview
@Composable
private fun LegacyButtonOledPreview() {
    LegacyButtonShowcase(themeStyle = MpeixThemeStyle.OLED)
}

@Composable
private fun LegacyButtonShowcase(themeStyle: MpeixThemeStyle) {
    MpeixTheme(themeStyle = themeStyle) {
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier
                .background(MpeixTheme.palette.background)
                .padding(16.dp),
        ) {
            LegacyButton(
                text = "Продолжить",
                onClick = { /* no-op */ },
                enabled = true,
            )
            LegacyButton(
                text = "Продолжить",
                onClick = { /* no-op */ },
                enabled = true,
                loading = true,
            )
            LegacyButton(
                text = "Продолжить",
                onClick = { /* no-op */ },
                enabled = false,
            )
        }
    }
}