package kekmech.ru.shared.navigation

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlin.math.abs

private val EDGE_SWIPE_WIDTH = 28.dp
private val SWIPE_TRIGGER_DISTANCE = 96.dp
private val FLING_MIN_DISTANCE = 32.dp
private val FLING_VELOCITY_THRESHOLD = 450.dp
private const val MAX_SCRIM_ALPHA = 0.18f

/**
 * Pure Compose Multiplatform container that adds a left-edge swipe-back gesture.
 *
 * When [enabled] is `false` (for example on root tabs or the interactive map tab), no
 * `pointerInput`, scrim drawing, or translation layer is attached so gestures pass through
 * untouched with zero overhead.
 */
@Composable
public fun SwipeBackContainer(
    enabled: Boolean,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    if (!enabled) {
        Box(
            modifier = modifier,
            propagateMinConstraints = true,
        ) {
            content()
        }
        return
    }

    var dragOffsetPx by remember { mutableFloatStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }

    val density = LocalDensity.current
    val edgeWidthPx = with(density) { EDGE_SWIPE_WIDTH.toPx() }
    val triggerDistancePx = with(density) { SWIPE_TRIGGER_DISTANCE.toPx() }
    val flingMinDistancePx = with(density) { FLING_MIN_DISTANCE.toPx() }
    val flingVelocityPxPerSec = with(density) { FLING_VELOCITY_THRESHOLD.toPx() }

    val animatedOffsetPx by animateFloatAsState(
        targetValue = if (isDragging) dragOffsetPx else 0f,
        animationSpec = if (isDragging) {
            snap()
        } else {
            spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow,
            )
        },
        label = "SwipeBackOffset",
    )

    Box(
        modifier = modifier
            .clipToBounds()
            .pointerInput(enabled, onBack) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    if (down.position.x > edgeWidthPx) return@awaitEachGesture

                    val touchSlop = viewConfiguration.touchSlop
                    val initialDrag = awaitRightEdgeDrag(
                        down = down,
                        touchSlop = touchSlop,
                    ) ?: return@awaitEachGesture

                    val velocityTracker = VelocityTracker()
                    velocityTracker.addPosition(down.uptimeMillis, down.position)
                    velocityTracker.addPosition(initialDrag.uptimeMillis, initialDrag.position)

                    val maxOffsetPx = size.width.toFloat()
                    isDragging = true
                    dragOffsetPx = clampOffset(initialDrag.position.x - down.position.x, maxOffsetPx)

                    var shouldTriggerBack = false
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val current = event.changes.firstOrNull { it.id == down.id } ?: break

                            if (!current.pressed) {
                                if (current.changedToUp()) {
                                    dragOffsetPx = clampOffset(
                                        offset = dragOffsetPx + current.positionChange().x,
                                        maxOffsetPx = maxOffsetPx,
                                    )
                                    velocityTracker.addPosition(current.uptimeMillis, current.position)
                                    val velocityX = velocityTracker.calculateVelocity().x
                                    shouldTriggerBack = dragOffsetPx >= triggerDistancePx ||
                                        (velocityX >= flingVelocityPxPerSec && dragOffsetPx >= flingMinDistancePx)
                                }
                                break
                            }

                            if (current.isConsumed) break

                            dragOffsetPx = clampOffset(
                                offset = dragOffsetPx + current.positionChange().x,
                                maxOffsetPx = maxOffsetPx,
                            )
                            velocityTracker.addPosition(current.uptimeMillis, current.position)
                            current.consume()
                        }
                    } finally {
                        isDragging = false
                        dragOffsetPx = 0f
                    }

                    if (shouldTriggerBack) {
                        onBack()
                    }
                }
            }
            .drawBehind {
                val offset = animatedOffsetPx.coerceAtLeast(0f)
                if (offset > 0f && size.width > 0f) {
                    val progress = (offset / size.width).coerceIn(0f, 1f)
                    val alpha = MAX_SCRIM_ALPHA * (1f - progress)
                    drawRect(
                        color = Color.Black.copy(alpha = alpha),
                        size = Size(width = offset, height = size.height),
                    )
                }
            },
        propagateMinConstraints = true,
    ) {
        Box(
            modifier = Modifier.graphicsLayer {
                translationX = animatedOffsetPx.coerceAtLeast(0f)
            },
            propagateMinConstraints = true,
        ) {
            content()
        }
    }
}

private suspend fun AwaitPointerEventScope.awaitRightEdgeDrag(
    down: PointerInputChange,
    touchSlop: Float,
): PointerInputChange? {
    while (true) {
        val event = awaitPointerEvent()
        val current = event.changes.firstOrNull { it.id == down.id } ?: return null
        if (!current.pressed || current.isConsumed) return null

        val totalDx = current.position.x - down.position.x
        val totalDy = current.position.y - down.position.y
        val absDx = abs(totalDx)
        val absDy = abs(totalDy)

        // Yield immediately to vertical scrolling or leftward drags.
        if (absDy > touchSlop && absDy >= absDx) return null
        if (totalDx < -touchSlop && absDx > absDy) return null

        if (totalDx > touchSlop && absDx > absDy) {
            current.consume()
            return current
        }
    }
}

private fun clampOffset(offset: Float, maxOffsetPx: Float): Float =
    if (maxOffsetPx > 0f) {
        offset.coerceIn(0f, maxOffsetPx)
    } else {
        offset.coerceAtLeast(0f)
    }
