package kekmech.ru.ui_map

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location as AndroidLocation
import android.location.LocationManager
import kekmech.ru.feature_map_shared.Location

@Volatile
private var androidLocationContext: Context? = null

private val LOCATION_PROVIDERS: List<String> = listOf(
    LocationManager.GPS_PROVIDER,
    LocationManager.NETWORK_PROVIDER,
    LocationManager.PASSIVE_PROVIDER,
)

/**
 * Configures the application [Context] used by [MapLocationProvider] on Android.
 * Only `context.applicationContext` is retained to avoid leaking Activity references.
 */
public fun initAndroidLocationProvider(context: Context) {
    androidLocationContext = context.applicationContext
}

/** Android implementation of [MapLocationProvider] backed directly by [LocationManager]. */
public actual class MapLocationProvider public actual constructor() {

    public actual fun lastKnownLocation(): Location? = runCatching {
        val context = androidLocationContext ?: return@runCatching null
        if (!hasLocationPermission(context)) return@runCatching null
        val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return@runCatching null
        LOCATION_PROVIDERS
            .mapNotNull { provider ->
                val raw = getLastKnownLocationOrNull(locationManager, provider) ?: return@mapNotNull null
                val location = validatedLocationOrNull(lat = raw.latitude, lng = raw.longitude)
                    ?: return@mapNotNull null
                raw.time to location
            }
            .maxByOrNull { (time, _) -> time }
            ?.second
    }.getOrNull()
}

private fun hasLocationPermission(context: Context): Boolean =
    context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED ||
        context.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED

@SuppressLint("MissingPermission")
private fun getLastKnownLocationOrNull(
    locationManager: LocationManager,
    provider: String,
): AndroidLocation? = runCatching {
    locationManager.getLastKnownLocation(provider)
}.getOrNull()
