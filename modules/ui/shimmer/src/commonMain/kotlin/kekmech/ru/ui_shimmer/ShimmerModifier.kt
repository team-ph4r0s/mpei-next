package kekmech.ru.ui_shimmer

import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.debugInspectorInfo

/**
 * Applies a lightweight pulsing shimmer (`0.55f..1.0f`, `1100ms`, [androidx.compose.animation.core.LinearOutSlowInEasing])
 * without offscreen GPU buffers or blend-mode masking.
 *
 * The animated alpha state is read exclusively inside the [graphicsLayer] lambda so frames skip
 * recomposition and preserve transparent gaps and rounded corners across both single boxes and
 * skeleton container layouts.
 */
public fun Modifier.shimmer(): Modifier = composed(
    factory = {
        val alphaState = ShimmerEffect.rememberAlpha()
        graphicsLayer {
            alpha = alphaState.value
            compositingStrategy = CompositingStrategy.ModulateAlpha
        }
    },
    inspectorInfo = debugInspectorInfo {
        name = "shimmer"
    },
)
