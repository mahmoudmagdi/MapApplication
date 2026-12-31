package com.khlafawi.mapsapplication.utils

import com.google.android.gms.maps.model.LatLng
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RouteTrackerTest {

    private val tracker = RouteTracker()

    @Test
    fun `a single point covers no distance`() {
        tracker.add(LatLng(30.0, 31.0))

        assertEquals(1, tracker.points.size)
        assertEquals(0.0, tracker.distanceInMeters, 0.0)
    }

    @Test
    fun `distance is the sum of all segments`() {
        // One degree of latitude is about 111.2 km, there and back
        tracker.add(LatLng(30.0, 31.0))
        tracker.add(LatLng(31.0, 31.0))
        tracker.add(LatLng(30.0, 31.0))

        assertEquals(222_390.0, tracker.distanceInMeters, 100.0)
    }

    @Test
    fun `short segments are not lost to rounding`() {
        // 1,000 steps of about 0.33 m: rounding each one would give 0 m
        repeat(1_001) { tracker.add(LatLng(30.0 + it * 0.000003, 31.0)) }

        assertEquals(333.6, tracker.distanceInMeters, 1.0)
    }

    @Test
    fun `points are a snapshot`() {
        tracker.add(LatLng(30.0, 31.0))
        val before = tracker.points
        tracker.add(LatLng(30.1, 31.0))

        assertEquals(1, before.size)
        assertEquals(2, tracker.points.size)
    }

    @Test
    fun `reset starts a new route`() {
        tracker.add(LatLng(30.0, 31.0))
        tracker.add(LatLng(30.1, 31.0))
        tracker.reset()

        assertTrue(tracker.points.isEmpty())
        assertEquals(0.0, tracker.distanceInMeters, 0.0)
    }
}
