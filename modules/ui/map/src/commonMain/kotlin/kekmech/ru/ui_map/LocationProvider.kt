package kekmech.ru.ui_map

import kekmech.ru.feature_map_shared.Location

/**
 * Optional, privacy-respecting accessor for the device's last known geographic location.
 *
 * Implementations only read cached platform coordinates when location permission has already
 * been granted. They never prompt for permissions, trigger active GPS fixes, or throw.
 */
public expect class MapLocationProvider() {
    /**
     * Returns the device's last known location if permission is already granted, otherwise `null`.
     * Never prompts or throws.
     */
    public fun lastKnownLocation(): Location?
}

private const val MIN_LATITUDE: Double = -90.0
private const val MAX_LATITUDE: Double = 90.0
private const val MIN_LONGITUDE: Double = -180.0
private const val MAX_LONGITUDE: Double = 180.0

internal fun validatedLocationOrNull(lat: Double, lng: Double): Location? {
    if (!lat.isFinite() || !lng.isFinite()) return null
    if (lat !in MIN_LATITUDE..MAX_LATITUDE || lng !in MIN_LONGITUDE..MAX_LONGITUDE) return null
    return Location(lat = lat, lng = lng)
}
