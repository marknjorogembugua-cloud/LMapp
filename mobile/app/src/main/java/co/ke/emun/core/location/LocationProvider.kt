package co.ke.emun.core.location

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

data class LatLng(val lat: Double, val lng: Double)

/**
 * Thin wrapper over the Fused Location Provider. Every caller (home, search,
 * map, booking) treats a null/failed result as "no location" and degrades
 * gracefully — e.g. `search_workers`'s p_lat/p_lng are nullable and it just
 * skips distance filtering/sort — rather than blocking on a permission
 * prompt anywhere in this class. Permission requesting is the caller's
 * (Composable/Activity) responsibility, not this class's.
 */
@Singleton
class LocationProvider @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    fun hasLocationPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

    suspend fun getLastKnownLocation(): LatLng? {
        if (!hasLocationPermission()) return null
        return runCatching {
            val client = LocationServices.getFusedLocationProviderClient(context)
            val location = client.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, null).await()
            location?.let { LatLng(it.latitude, it.longitude) }
        }.getOrNull()
    }
}
