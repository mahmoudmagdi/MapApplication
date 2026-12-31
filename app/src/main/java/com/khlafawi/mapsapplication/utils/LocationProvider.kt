package com.khlafawi.mapsapplication.utils

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.os.Looper
import androidx.core.content.ContextCompat
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.maps.model.LatLng
import kotlin.math.roundToInt

/**
 * Tracks the user's location and publishes the route, the latest position and the distance.
 */
class LocationProvider(context: Context) {

    // The application context, so an activity is never kept alive by a location callback
    private val appContext = context.applicationContext
    private val client by lazy { LocationServices.getFusedLocationProviderClient(appContext) }
    private val route = RouteTracker()

    private val _liveRoute = MutableLiveData<List<LatLng>>()
    val liveRoute: LiveData<List<LatLng>>
        get() = _liveRoute

    private val _liveDistance = MutableLiveData<Int>()
    val liveDistance: LiveData<Int>
        get() = _liveDistance

    private val _liveLocation = MutableLiveData<LatLng>()
    val liveLocation: LiveData<LatLng>
        get() = _liveLocation

    private val locationCallback = object : LocationCallback() {
        override fun onLocationResult(result: LocationResult) {
            result.locations
                .filter { it.isAccurateEnough() }
                .forEach { route.add(LatLng(it.latitude, it.longitude)) }
            publish()
        }
    }

    /**
     * Starts a new route.
     *
     * @return false if the precise location permission is missing, in which case nothing is started
     */
    fun startTracking(): Boolean {
        if (ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return false
        }

        route.reset()
        publish()

        val locationRequest = LocationRequest.create().apply {
            priority = LocationRequest.PRIORITY_HIGH_ACCURACY
            interval = UPDATE_INTERVAL_MS
        }
        client.requestLocationUpdates(locationRequest, locationCallback, Looper.getMainLooper())
        return true
    }

    fun stopTracking() {
        client.removeLocationUpdates(locationCallback)
    }

    private fun publish() {
        val points = route.points
        _liveRoute.value = points
        _liveDistance.value = route.distanceInMeters.roundToInt()
        points.lastOrNull()?.let { _liveLocation.value = it }
    }

    /** Weak GPS fixes jump around and would add distance the user never covered. */
    private fun Location.isAccurateEnough() = !hasAccuracy() || accuracy <= MAX_ACCURACY_METERS

    private companion object {
        const val UPDATE_INTERVAL_MS = 5_000L
        const val MAX_ACCURACY_METERS = 50f
    }
}
