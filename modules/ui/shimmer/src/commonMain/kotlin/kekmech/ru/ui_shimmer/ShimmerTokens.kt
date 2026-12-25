package kekmech.ru.ui_shimmer

import androidx.compose.animation.core.InfiniteRepeatableSpec
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

internal object ShimmerTokens {

    const val Rotation: Float = 15f // deg
    const val MinAlpha: Float = 0.55f
    const val MaxAlpha: Float = 1.0f
    const val PulseDurationMillis: Int = 1100
    val Width: Dp = 400.dp
    val AnimationSpec: InfiniteRepeatableSpec<Float> = infiniteRepeatable(
        animation = tween(
            durationMillis = PulseDurationMillis,
            easing = LinearOutSlowInEasing,
        ),
        repeatMode = RepeatMode.Reverse,
    )
}
