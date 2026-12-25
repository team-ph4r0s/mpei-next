@file:OptIn(ExperimentalForeignApi::class)

package kekmech.ru.ui_map

import kekmech.ru.feature_map_shared.Location
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import platform.CoreLocation.CLLocationCoordinate2DIsValid
import platform.CoreLocation.CLLocationManager
import platform.CoreLocation.kCLAuthorizationStatusAuthorizedAlways
import platform.CoreLocation.kCLAuthorizationStatusAuthorizedWhenInUse

/** iOS implementation of [MapLocationProvider] backed directly by CoreLocation. */
public actual class MapLocationProvider public actual constructor() {

    public actual fun lastKnownLocation(): Location? = runCatching {
        val manager = CLLocationManager()
        val status = manager.authorizationStatus
        val isAuthorized = status == kCLAuthorizationStatusAuthorizedWhenInUse ||
            status == kCLAuthorizationStatusAuthorizedAlways
        if (!isAuthorized) return@runCatching null
        val clLocation = manager.location ?: return@runCatching null
        val coordinate = clLocation.coordinate
        if (!CLLocationCoordinate2DIsValid(coordinate)) return@runCatching null
        coordinate.useContents {
            validatedLocationOrNull(lat = latitude, lng = longitude)
        }
    }.getOrNull()
}
