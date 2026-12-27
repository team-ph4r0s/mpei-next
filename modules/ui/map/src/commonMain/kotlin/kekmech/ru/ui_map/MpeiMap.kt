package kekmech.ru.ui_map

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculateCentroidSize
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kekmech.ru.feature_map_shared.Location
import kekmech.ru.feature_map_shared.MAX_ZOOM
import kekmech.ru.feature_map_shared.MIN_ZOOM
import kekmech.ru.feature_map_shared.MapCamera
import kekmech.ru.feature_map_shared.MapItem
import kekmech.ru.feature_map_shared.MapMarker
import kekmech.ru.feature_map_shared.MarkerType
import kekmech.ru.feature_map_shared.PlacedTile
import kekmech.ru.feature_map_shared.TileId
import kekmech.ru.feature_map_shared.WebMercator
import kekmech.ru.feature_map_shared.clusterMarkers
import kekmech.ru.feature_map_shared.offsetByMeters
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.roundToInt
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** The camera of a map. The screen changes it with the fingers; the code changes it to show a place. */
@Stable
public class MapState(initial: MapCamera = MapCamera()) {

    public var camera: MapCamera by mutableStateOf(initial)

    /** Zooms the camera by [delta] levels, clamped to `[MIN_ZOOM, MAX_ZOOM]`. */
    public fun zoomBy(delta: Double) {
        camera = camera.copy(zoom = (camera.zoom + delta).coerceIn(MIN_ZOOM, MAX_ZOOM))
    }

    /** Resets the camera to the default campus view. */
    public fun recenterCampus() {
        camera = MapCamera()
    }

    /** Moves the camera to look at [location] with [zoom] (clamped to `[MIN_ZOOM, MAX_ZOOM]`). */
    public fun focusAt(location: Location, zoom: Double = camera.zoom) {
        camera = camera.lookingAt(location, zoom)
    }
}

private class FlingHolder {
    var job: Job? = null

    fun cancel() {
        job?.cancel()
        job = null
    }
}

private data class CalloutColors(
    val background: Color,
    val border: Color,
    val title: Color,
    val subtitle: Color,
)

private const val TAP_RADIUS_DP = 28
private const val CLUSTER_TAP_RADIUS_DP = 28f
private const val CLUSTER_ZOOM_STEP = 1.5
private const val MAX_PARENT_LEVELS = 4
private const val LN_2 = 0.6931471805599453
private const val FLING_FRICTION_MULTIPLIER = 1.0f
private const val MIN_FLING_VELOCITY_DP = 50f
private const val MAX_FLING_VELOCITY_DP = 2400f
private val BACKGROUND = Color(0xFFE5E3DF)
private val DARK_BACKGROUND = Color(0xFF1E1F22)
private val CLUSTER_DARK_PRIMARY = Color(0xFF1A56C4)
private val USER_LOCATION_COLOR = Color(0xFF2B7BFF)

// Callout palette aligned with MpeixPalette (Light, Dark, OLED) without adding a :ui_theme dependency.
private val CALLOUT_LIGHT = CalloutColors(
    background = Color(0xFFFFFFFF),
    border = Color(0xFFD8DEE6),
    title = Color(0xFF141923),
    subtitle = Color(0xFF526075),
)
private val CALLOUT_DARK = CalloutColors(
    background = Color(0xFF1A1E25),
    border = Color(0xFF2C3442),
    title = Color(0xFFF0F3F8),
    subtitle = Color(0xFF9AA6B8),
)
private val CALLOUT_OLED = CalloutColors(
    background = Color(0xFF13171D),
    border = Color(0xFF262C36),
    title = Color(0xFFF5F7FA),
    subtitle = Color(0xFF9BA7B8),
)

// the scheme at night: the colours are inverted and the hue is turned by 180°, so the light streets go dark while the
// water stays blue and the parks stay green; then it is a bit dimmed, so the white of the labels does not glare
private const val DARK_SCALE = 0.82f
private const val DARK_LIFT = 14f
private val DARK_TILES = ColorFilter.colorMatrix(
    ColorMatrix(
        floatArrayOf(
            0.574f * DARK_SCALE, -1.430f * DARK_SCALE, -0.144f * DARK_SCALE, 0f, 255f * DARK_SCALE + DARK_LIFT,
            -0.426f * DARK_SCALE, -0.430f * DARK_SCALE, -0.144f * DARK_SCALE, 0f, 255f * DARK_SCALE + DARK_LIFT,
            -0.426f * DARK_SCALE, -1.430f * DARK_SCALE, 0.856f * DARK_SCALE, 0f, 255f * DARK_SCALE + DARK_LIFT,
            0f, 0f, 0f, 1f, 0f,
        ),
    ),
)

/**
 * The map of the campus: the tiles of [appearance] and the [markers] on them. One finger drags the map with inertia,
 * two fingers zoom it, a double tap zooms it in by one level, a tap on a cluster zooms in on it, and a tap on a marker
 * calls [onMarkerClick] with it (a tap on the empty place calls it with `null`).
 *
 * @param selected the marker that is drawn bigger and with its name
 * @param dark the dark theme: the street scheme is drawn in the night colours (the satellite is left as it is)
 * @param userLocation optional location of the user drawn as a subtle blue dot with a soft outer ring
 */
@Composable
public fun MpeiMap(
    state: MapState,
    markers: List<MapMarker>,
    selected: MapMarker?,
    appearance: MapAppearance,
    tileLoader: TileLoader,
    onMarkerClick: (MapMarker?) -> Unit,
    modifier: Modifier = Modifier,
    dark: Boolean = false,
    userLocation: Location? = null,
) {
    val tileFilter = if (dark && appearance == MapAppearance.SCHEME) DARK_TILES else null
    val colorScheme = MaterialTheme.colorScheme
    val calloutColors = when {
        !dark -> CALLOUT_LIGHT
        colorScheme.background == Color.Black -> CALLOUT_OLED
        else -> CALLOUT_DARK
    }
    val clusterColor = if (dark) CLUSTER_DARK_PRIMARY else colorScheme.primary
    var size by remember { mutableStateOf(IntSize.Zero) }
    val textMeasurer = rememberTextMeasurer()
    val icons = rememberMarkerIcons()
    val scope = rememberCoroutineScope()
    val flingHolder = remember { FlingHolder() }

    LaunchedEffect(state.camera, size, appearance) {
        if (size.width > 0 && size.height > 0) {
            val width = size.width.toFloat()
            val height = size.height.toFloat()
            for (layer in appearance.layers) {
                val center = state.camera.center.offsetByMeters(layer.featuresEastMeters, layer.featuresNorthMeters)
                val ids = computePrefetchTileIds(center, state.camera.zoom, width, height, layer.maxLevel)
                tileLoader.prefetch(layer, ids)
            }
        }
    }

    Box(modifier.clipToBounds().background(if (dark) DARK_BACKGROUND else BACKGROUND).onSizeChanged { size = it }) {
        Canvas(
            Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    val minFlingVelocity = MIN_FLING_VELOCITY_DP * density
                    val maxFlingVelocity = MAX_FLING_VELOCITY_DP * density
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        flingHolder.cancel()

                        val touchSlop = viewConfiguration.touchSlop
                        var pastTouchSlop = false
                        var zoom = 1f
                        var pan = Offset.Zero
                        var didZoom = false
                        val velocityTracker = VelocityTracker()
                        var accumulatedPan = Offset.Zero
                        var canceled = false

                        do {
                            val event = awaitPointerEvent()
                            canceled = event.changes.any { it.isConsumed }
                            if (!canceled) {
                                val zoomChange = event.calculateZoom()
                                val panChange = event.calculatePan()
                                val centroid = event.calculateCentroid(useCurrent = false)
                                val pressedCount = event.changes.count { it.pressed }

                                if (!pastTouchSlop) {
                                    zoom *= zoomChange
                                    pan += panChange
                                    val centroidSize = event.calculateCentroidSize(useCurrent = false)
                                    val zoomMotion = abs(1f - zoom) * centroidSize
                                    val panMotion = pan.getDistance()
                                    if (zoomMotion > touchSlop || panMotion > touchSlop) {
                                        pastTouchSlop = true
                                    }
                                }

                                if (pastTouchSlop) {
                                    if (zoomChange != 1f || pressedCount > 1) {
                                        if (zoomChange != 1f) didZoom = true
                                        velocityTracker.resetTracking()
                                        accumulatedPan = Offset.Zero
                                    } else if (pressedCount == 1 && panChange != Offset.Zero) {
                                        val pressed = event.changes.firstOrNull { it.pressed }
                                        if (pressed != null) {
                                            accumulatedPan += panChange
                                            velocityTracker.addPosition(pressed.uptimeMillis, accumulatedPan)
                                        }
                                    }

                                    if (zoomChange != 1f || panChange != Offset.Zero) {
                                        val width = size.width.toFloat()
                                        val height = size.height.toFloat()
                                        if (width > 0f && height > 0f) {
                                            var camera = state.camera.panned(panChange.x, panChange.y, width, height)
                                            if (zoomChange != 1f && centroid != Offset.Unspecified) {
                                                val newZoom = camera.zoom + ln(zoomChange.toDouble()) / LN_2
                                                camera = camera.zoomedAround(
                                                    newZoom = newZoom,
                                                    focusX = centroid.x,
                                                    focusY = centroid.y,
                                                    widthPx = width,
                                                    heightPx = height,
                                                )
                                            }
                                            state.camera = camera
                                        }
                                    }

                                    event.changes.forEach { change ->
                                        if (change.positionChanged()) {
                                            change.consume()
                                        }
                                    }
                                }
                            }
                        } while (!canceled && event.changes.any { it.pressed })

                        if (pastTouchSlop && !canceled && !didZoom) {
                            val velocity = velocityTracker.calculateVelocity()
                            val speed = hypot(velocity.x, velocity.y)
                            if (size.width > 0 && size.height > 0 && speed > minFlingVelocity) {
                                val startVelocity = Offset(
                                    x = velocity.x.coerceIn(-maxFlingVelocity, maxFlingVelocity),
                                    y = velocity.y.coerceIn(-maxFlingVelocity, maxFlingVelocity),
                                )
                                flingHolder.job = scope.launch {
                                    val animatable = Animatable(Offset.Zero, Offset.VectorConverter)
                                    var previous = Offset.Zero
                                    animatable.animateDecay(
                                        initialVelocity = startVelocity,
                                        animationSpec = exponentialDecay(
                                            frictionMultiplier = FLING_FRICTION_MULTIPLIER,
                                        ),
                                    ) {
                                        val current = value
                                        val dx = current.x - previous.x
                                        val dy = current.y - previous.y
                                        previous = current
                                        val width = size.width.toFloat()
                                        val height = size.height.toFloat()
                                        if (width > 0f && height > 0f && (dx != 0f || dy != 0f)) {
                                            state.camera = state.camera.panned(dx, dy, width, height)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                .pointerInput(markers) {
                    detectTapGestures(
                        onDoubleTap = { point ->
                            flingHolder.cancel()
                            val camera = state.camera
                            state.camera = camera.zoomedAround(
                                newZoom = camera.zoom + 1,
                                focusX = point.x,
                                focusY = point.y,
                                widthPx = size.width.toFloat(),
                                heightPx = size.height.toFloat(),
                            )
                        },
                        onTap = { point ->
                            val camera = state.camera
                            val width = size.width.toFloat()
                            val height = size.height.toFloat()
                            val items = clusterMarkers(markers, camera.zoom)
                            when (val target = findTapTarget(items, point, camera, width, height, density)) {
                                is MapItem.Cluster -> {
                                    flingHolder.cancel()
                                    state.camera = camera.lookingAt(target.location, camera.zoom + CLUSTER_ZOOM_STEP)
                                }
                                is MapItem.Single -> onMarkerClick(target.marker)
                                null -> onMarkerClick(null)
                            }
                        },
                    )
                },
        ) {
            val camera = state.camera
            for (layer in appearance.layers) {
                drawLayer(layer, camera, tileLoader, tileFilter)
            }
            if (userLocation != null) {
                drawUserLocation(userLocation, camera)
            }
            val items = clusterMarkers(markers, camera.zoom)
            drawMapItems(items, selected, camera, icons, textMeasurer, clusterColor, calloutColors)
        }
        Text(
            text = appearance.attribution,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .background((if (dark) Color.Black else Color.White).copy(alpha = 0.6f))
                .padding(horizontal = 4.dp, vertical = 2.dp),
            color = if (dark) Color.White else Color.Black,
        )
    }
}

/**
 * Computes tile IDs to prefetch around the current viewport: unique parent tiles at `level - 1`
 * first (for immediate coarse fallbacks), followed by a 1-tile overscan border around the visible
 * tiles (wrapping `x` across the antimeridian and clamping `y` to `0..maxCoord`). Visible tiles
 * themselves are excluded.
 */
internal fun computePrefetchTileIds(
    center: Location,
    zoom: Double,
    widthPx: Float,
    heightPx: Float,
    maxLevel: Int,
): List<TileId> {
    val hasArea = widthPx > 0f && heightPx > 0f
    val hasValidZoom = zoom.isFinite() && maxLevel >= 0
    if (!hasArea || !hasValidZoom) return emptyList()

    val visible = WebMercator.visibleTiles(center, zoom, widthPx, heightPx, maxLevel)
    if (visible.isEmpty()) return emptyList()

    val level = visible.first().id.z
    val tilesInRow = 1 shl level
    val maxCoord = tilesInRow - 1
    val visibleIds = visible.mapTo(HashSet(visible.size)) { it.id }
    val result = LinkedHashSet<TileId>()

    if (level > 0) {
        for (tile in visible) {
            result += TileId(level - 1, tile.id.x shr 1, tile.id.y shr 1)
        }
    }

    for (tile in visible) {
        val baseX = tile.id.x
        val baseY = tile.id.y
        for (dy in -1..1) {
            val y = (baseY + dy).coerceIn(0, maxCoord)
            for (dx in -1..1) {
                val neighbor = TileId(level, (baseX + dx).mod(tilesInRow), y)
                if (neighbor !in visibleIds) {
                    result += neighbor
                }
            }
        }
    }

    return result.toList()
}

private fun DrawScope.drawLayer(layer: TileLayer, camera: MapCamera, loader: TileLoader, filter: ColorFilter?) {
    // a layer whose features lie aside of the imagery is drawn from the point that is that far from the center: the map
    // moves back, and the markers (they are placed by the imagery) stand on the same buildings as on the satellite
    val center = camera.center.offsetByMeters(layer.featuresEastMeters, layer.featuresNorthMeters)
    val tiles = WebMercator.visibleTiles(center, camera.zoom, size.width, size.height, layer.maxLevel)
    for (tile in tiles) {
        val bitmap = loader.get(layer, tile.id)
        if (bitmap != null) {
            TileRenderer.drawTile(this, bitmap, tile, filter)
        } else {
            TileRenderer.drawCoarserTile(this, layer, tile, loader, filter)
        }
    }
}

private object TileRenderer {
    /** The tile is drawn on whole pixels: the neighbours touch each other and there is no seam between them. */
    fun drawTile(scope: DrawScope, bitmap: ImageBitmap, tile: PlacedTile, filter: ColorFilter?) {
        val left = tile.left.roundToInt()
        val top = tile.top.roundToInt()
        scope.drawImage(
            image = bitmap,
            dstOffset = IntOffset(left, top),
            dstSize = IntSize(
                width = (tile.left + tile.size).roundToInt() - left,
                height = (tile.top + tile.size).roundToInt() - top,
            ),
            colorFilter = filter,
        )
    }

    /** While the tile loads, the part of a tile of a lower level that covers it is drawn, blurry but in its place. */
    fun drawCoarserTile(
        scope: DrawScope,
        layer: TileLayer,
        tile: PlacedTile,
        loader: TileLoader,
        filter: ColorFilter?,
    ) {
        val id = tile.id
        for (levels in 1..MAX_PARENT_LEVELS) {
            if (id.z - levels < 0) return
            val parent = TileId(id.z - levels, id.x shr levels, id.y shr levels)
            val bitmap = loader.peek(layer, parent) ?: continue
            val part = bitmap.width shr levels
            val mask = (1 shl levels) - 1
            val left = tile.left.roundToInt()
            val top = tile.top.roundToInt()
            val side = ceil(tile.size.toDouble()).toInt()
            scope.drawImage(
                image = bitmap,
                srcOffset = IntOffset((id.x and mask) * part, (id.y and mask) * part),
                srcSize = IntSize(part, part),
                dstOffset = IntOffset(left, top),
                dstSize = IntSize(side, side),
                colorFilter = filter,
            )
            return
        }
    }
}

private const val PIN_SIZE_DP = 32f
private const val SELECTED_PIN_SCALE = 1.25f
private const val DECOR_SIZE_DP = 16f
private const val LETTER_SIZE_SP = 12
private const val LABEL_TEXT_SP = 13
private const val LABEL_ADDRESS_SP = 11
private const val CLUSTER_RADIUS_SMALL_DP = 18f
private const val CLUSTER_RADIUS_MEDIUM_DP = 20f
private const val CLUSTER_RADIUS_LARGE_DP = 22f
private const val CLUSTER_HALO_EXTRA_DP = 5f
private const val CLUSTER_BORDER_DP = 2f
private const val CLUSTER_TEXT_SP = 13
private const val USER_DOT_RING_RADIUS_DP = 16f
private const val USER_DOT_BORDER_RADIUS_DP = 7.5f
private const val USER_DOT_RADIUS_DP = 5.5f

private fun findTapTarget(
    items: List<MapItem>,
    tapPoint: Offset,
    camera: MapCamera,
    widthPx: Float,
    heightPx: Float,
    density: Float,
): MapItem? {
    val tapRadiusSq = (TAP_RADIUS_DP * density).let { it * it }
    val clusterRadiusSq = (CLUSTER_TAP_RADIUS_DP * density).let { it * it }
    val pinAdjustedY = tapPoint.y + PIN_SIZE_DP / 2 * density

    var bestItem: MapItem? = null
    var bestDistSq = Float.MAX_VALUE

    for (item in items) {
        when (item) {
            is MapItem.Cluster -> {
                val (cx, cy) = WebMercator.toScreen(item.location, camera.center, camera.zoom, widthPx, heightPx)
                val dx = cx - tapPoint.x
                val dy = cy - tapPoint.y
                val distSq = dx * dx + dy * dy
                if (distSq <= clusterRadiusSq && distSq < bestDistSq) {
                    bestDistSq = distSq
                    bestItem = item
                }
            }
            is MapItem.Single -> {
                val (mx, my) = WebMercator.toScreen(item.marker.location, camera.center, camera.zoom, widthPx, heightPx)
                val dx = mx - tapPoint.x
                val dy = my - pinAdjustedY
                val distSq = dx * dx + dy * dy
                if (distSq <= tapRadiusSq && distSq < bestDistSq) {
                    bestDistSq = distSq
                    bestItem = item
                }
            }
        }
    }
    return bestItem
}

private fun DrawScope.drawUserLocation(location: Location, camera: MapCamera) {
    val (x, y) = WebMercator.toScreen(location, camera.center, camera.zoom, size.width, size.height)
    val margin = USER_DOT_RING_RADIUS_DP * density
    if (x < -margin || x > size.width + margin || y < -margin || y > size.height + margin) return
    val center = Offset(x, y)
    drawCircle(color = USER_LOCATION_COLOR.copy(alpha = 0.18f), radius = margin, center = center)
    drawCircle(color = Color.White, radius = USER_DOT_BORDER_RADIUS_DP * density, center = center)
    drawCircle(color = USER_LOCATION_COLOR, radius = USER_DOT_RADIUS_DP * density, center = center)
}

private fun DrawScope.drawMapItems(
    items: List<MapItem>,
    selected: MapMarker?,
    camera: MapCamera,
    icons: MarkerIcons,
    textMeasurer: TextMeasurer,
    clusterColor: Color,
    calloutColors: CalloutColors,
) {
    val margin = PIN_SIZE_DP * SELECTED_PIN_SCALE * density
    var selectedItem: Pair<MapMarker, Offset>? = null
    // Items lower on the screen are drawn later so they lie over the ones above them.
    val onScreen = items
        .mapNotNull { item ->
            val location = when (item) {
                is MapItem.Single -> item.marker.location
                is MapItem.Cluster -> item.location
            }
            val (x, y) = WebMercator.toScreen(location, camera.center, camera.zoom, size.width, size.height)
            if (item is MapItem.Single && item.marker.uid == selected?.uid) {
                selectedItem = item.marker to Offset(x, y)
                return@mapNotNull null
            }
            if (x > -margin && x < size.width + margin && y > -margin && y < size.height + 2 * margin) {
                item to Offset(x, y)
            } else {
                null
            }
        }
        .sortedBy { (_, point) -> point.y }

    for ((item, point) in onScreen) {
        when (item) {
            is MapItem.Single -> drawPin(item.marker, point, 1f, icons, textMeasurer)
            is MapItem.Cluster -> drawCluster(item.markers.size, point, clusterColor, textMeasurer)
        }
    }
    selectedItem?.let { (marker, point) ->
        drawPin(marker, point, SELECTED_PIN_SCALE, icons, textMeasurer)
        drawLabel(
            marker = marker,
            above = Offset(point.x, point.y - PIN_SIZE_DP * SELECTED_PIN_SCALE * density),
            textMeasurer = textMeasurer,
            colors = calloutColors,
        )
    }
}

/** A crisp filled primary circle with a white border and bold tabular count. */
private fun DrawScope.drawCluster(
    count: Int,
    center: Offset,
    fillColor: Color,
    textMeasurer: TextMeasurer,
) {
    val baseRadiusDp = when {
        count >= 100 -> CLUSTER_RADIUS_LARGE_DP
        count >= 10 -> CLUSTER_RADIUS_MEDIUM_DP
        else -> CLUSTER_RADIUS_SMALL_DP
    }
    val radius = baseRadiusDp * density
    drawCircle(
        color = fillColor.copy(alpha = 0.22f),
        radius = radius + CLUSTER_HALO_EXTRA_DP * density,
        center = center,
    )
    drawCircle(color = fillColor, radius = radius, center = center)
    drawCircle(
        color = Color.White,
        radius = radius,
        center = center,
        style = Stroke(width = CLUSTER_BORDER_DP * density),
    )
    val layout = textMeasurer.measure(
        text = count.toString(),
        style = TextStyle(
            color = Color.White,
            fontSize = CLUSTER_TEXT_SP.sp,
            fontWeight = FontWeight.Bold,
            fontFeatureSettings = "tnum",
        ),
    )
    drawText(
        layout,
        topLeft = Offset(center.x - layout.size.width / 2f, center.y - layout.size.height / 2f),
    )
}

/** The marker is a 32 dp picture whose bottom middle is the place. */
private fun DrawScope.drawPin(
    marker: MapMarker,
    place: Offset,
    scale: Float,
    icons: MarkerIcons,
    textMeasurer: TextMeasurer,
) {
    val side = PIN_SIZE_DP * scale * density
    val left = place.x - side / 2
    val top = place.y - side
    val own = icons.named(marker.icon)
    if (own != null) {
        translate(left, top) { with(own) { draw(Size(side, side)) } }
        return
    }
    val unit = side / PIN_VIEWPORT
    withTransform({
        translate(left, top)
        scale(unit, unit, Offset.Zero)
    }) {
        drawPath(PinPath, marker.type.pinColor())
    }
    val letter = marker.icon.orEmpty()
    val decor = icons.decor(marker.type)
    when {
        marker.type == MarkerType.BUILDING && letter.length == 1 -> {
            val layout = textMeasurer.measure(
                letter,
                TextStyle(color = Color.White, fontSize = (LETTER_SIZE_SP * scale).sp, fontWeight = FontWeight.Medium),
            )
            drawText(
                layout,
                topLeft = Offset(
                    x = place.x - layout.size.width / 2f,
                    y = top + side * 0.5f - layout.size.height / 2f + 2 * density,
                ),
            )
        }
        decor != null -> {
            val decorSide = DECOR_SIZE_DP * scale * density
            translate(place.x - decorSide / 2, top + side * 0.5f - decorSide / 2 - 2 * density) {
                with(decor) { draw(Size(decorSide, decorSide), colorFilter = ColorFilter.tint(Color.White)) }
            }
        }
    }
}

/** The name of the chosen place and its address, above the marker, styled for Light, Dark, and OLED themes. */
private fun DrawScope.drawLabel(
    marker: MapMarker,
    above: Offset,
    textMeasurer: TextMeasurer,
    colors: CalloutColors,
) {
    val name = textMeasurer.measure(
        marker.name,
        TextStyle(color = colors.title, fontSize = LABEL_TEXT_SP.sp, fontWeight = FontWeight.Medium),
    )
    val address = marker.address.takeIf { it.isNotBlank() }?.let {
        textMeasurer.measure(it, TextStyle(color = colors.subtitle, fontSize = LABEL_ADDRESS_SP.sp))
    }
    val padding = 8 * density
    val width = maxOf(name.size.width, address?.size?.width ?: 0) + 2 * padding
    val height = name.size.height + (address?.size?.height ?: 0) + 2 * padding
    val edgeMargin = 4 * density
    val maxLeft = (size.width - width - edgeMargin).coerceAtLeast(edgeMargin)
    val left = (above.x - width / 2).coerceIn(edgeMargin, maxLeft)
    val top = above.y - 4 * density - height
    val corner = CornerRadius(8 * density)
    drawRoundRect(
        color = colors.background,
        topLeft = Offset(left, top),
        size = Size(width, height),
        cornerRadius = corner,
    )
    drawRoundRect(
        color = colors.border,
        topLeft = Offset(left, top),
        size = Size(width, height),
        cornerRadius = corner,
        style = Stroke(width = 1 * density),
    )
    drawText(name, topLeft = Offset(left + padding, top + padding))
    address?.let { drawText(it, topLeft = Offset(left + padding, top + padding + name.size.height)) }
}
