package kekmech.ru.ui_shimmer

import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State

/**
 * Lightweight alpha-pulse shimmer animation.
 *
 * Driven purely through [rememberInfiniteTransition] and applied via
 * `CompositingStrategy.ModulateAlpha` so skeleton placeholders never allocate
 * offscreen GPU buffers or perform blend-mode masking passes.
 */
internal object ShimmerEffect {

    @Composable
    fun rememberAlpha(): State<Float> {
        val transition = rememberInfiniteTransition(label = TRANSITION_LABEL)
        return transition.animateFloat(
            initialValue = ShimmerTokens.MaxAlpha,
            targetValue = ShimmerTokens.MinAlpha,
            animationSpec = ShimmerTokens.AnimationSpec,
            label = ALPHA_LABEL,
        )
    }

    private const val TRANSITION_LABEL = "mpei_shimmer_pulse"
    private const val ALPHA_LABEL = "mpei_shimmer_alpha"
}
