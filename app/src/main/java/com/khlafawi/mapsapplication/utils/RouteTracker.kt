package com.khlafawi.mapsapplication.utils

import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.SphericalUtil

/**
 * Keeps the points of the current route and the distance covered so far.
 *
 * It has no Android dependencies beyond [LatLng], so it can be covered by plain unit tests.
 */
class RouteTracker {

    private val _points = mutableListOf<LatLng>()

    /** A snapshot of the route, oldest point first. */
    val points: List<LatLng>
        get() = _points.toList()

    /** Kept as a double: rounding every segment would add up to a visible error on long routes. */
    var distanceInMeters = 0.0
        private set

    fun add(point: LatLng) {
        _points.lastOrNull()?.let { previous ->
            distanceInMeters += SphericalUtil.computeDistanceBetween(previous, point)
        }
        _points.add(point)
    }

    fun reset() {
        _points.clear()
        distanceInMeters = 0.0
    }
}
