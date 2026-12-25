package kekmech.ru.feature_map_shared

import kotlin.math.floor

/** An item displayed on the map: either a standalone [Single] marker or a grouped [Cluster]. */
public sealed interface MapItem {
    public data class Single(public val marker: MapMarker) : MapItem
    public data class Cluster(public val location: Location, public val markers: List<MapMarker>) : MapItem
}

/** Zoom level at or above which markers are never clustered. */
public const val DEFAULT_CLUSTER_THRESHOLD_ZOOM: Double = 15.5

private const val DEFAULT_CELL_SIZE_PIXELS: Double = 64.0

private data class GridCell(val x: Long, val y: Long) : Comparable<GridCell> {
    override fun compareTo(other: GridCell): Int =
        compareValuesBy(this, other, GridCell::x, GridCell::y)
}

/**
 * Groups [markers] into screen-space grid buckets at [zoom].
 *
 * When [zoom] is at or above [clusterThresholdZoom], or when fewer than two markers are supplied,
 * every marker is returned as a [MapItem.Single]. Otherwise each marker is projected with
 * [WebMercator.project] and bucketed by `(floor(x / cellSizePixels), floor(y / cellSizePixels))`.
 * Buckets with one marker become [MapItem.Single]; buckets with two or more markers become a
 * [MapItem.Cluster] at the arithmetic centroid of their members. Both the returned items and each
 * cluster's member list follow a deterministic sorted order.
 */
public fun clusterMarkers(
    markers: List<MapMarker>,
    zoom: Double,
    clusterThresholdZoom: Double = DEFAULT_CLUSTER_THRESHOLD_ZOOM,
    cellSizePixels: Double = DEFAULT_CELL_SIZE_PIXELS,
): List<MapItem> {
    require(cellSizePixels > 0.0 && cellSizePixels.isFinite()) {
        "cellSizePixels must be positive and finite"
    }
    if (zoom >= clusterThresholdZoom || markers.size <= 1) {
        return markers.map(MapItem::Single)
    }

    val buckets = markers.groupBy { marker ->
        val point = WebMercator.project(marker.location, zoom)
        GridCell(
            x = floor(point.x / cellSizePixels).toLong(),
            y = floor(point.y / cellSizePixels).toLong(),
        )
    }

    return buckets.entries
        .sortedBy { it.key }
        .map { (_, bucket) ->
            if (bucket.size == 1) {
                MapItem.Single(bucket.single())
            } else {
                val sorted = bucket.sortedBy { it.uid }
                val avgLat = sorted.sumOf { it.location.lat } / sorted.size
                val avgLng = sorted.sumOf { it.location.lng } / sorted.size
                MapItem.Cluster(
                    location = Location(lat = avgLat, lng = avgLng),
                    markers = sorted,
                )
            }
        }
}
