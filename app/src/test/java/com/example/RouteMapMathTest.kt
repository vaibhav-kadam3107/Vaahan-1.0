package com.example

import com.example.data.RidePointEntity
import com.example.ui.map.RouteMapMath
import org.junit.Assert.*
import org.junit.Test

class RouteMapMathTest {

    @Test
    fun mercatorRoundTripIsAccurate() {
        val lat = 18.5204
        val lon = 73.8567
        val zoom = 14.0
        val (wx, wy) = RouteMapMath.latLonToWorldPx(lat, lon, zoom)
        val (latOut, lonOut) = RouteMapMath.worldPxToLatLon(wx, wy, zoom)
        assertEquals(lat, latOut, 1e-5)
        assertEquals(lon, lonOut, 1e-5)
    }

    @Test
    fun computeFitViewportCentersAndBoundsPoints() {
        val points = listOf(
            RidePointEntity(rideId = 1, time = 1000L, lat = 18.50, lon = 73.80, speedKmh = 30f, accuracy = 5f),
            RidePointEntity(rideId = 1, time = 6000L, lat = 18.54, lon = 73.86, speedKmh = 45f, accuracy = 5f)
        )
        val viewport = RouteMapMath.computeFitViewport(points, widthPx = 800f, heightPx = 600f)
        assertEquals(18.52, viewport.centerLat, 1e-4)
        assertEquals(73.83, viewport.centerLon, 1e-4)
        assertTrue(viewport.zoom in RouteMapMath.MIN_ZOOM..RouteMapMath.MAX_ZOOM)
    }

    @Test
    fun singlePointViewportUsesDetailZoom() {
        val points = listOf(
            RidePointEntity(rideId = 1, time = 1000L, lat = 18.52, lon = 73.85, speedKmh = 0f, accuracy = 5f)
        )
        val viewport = RouteMapMath.computeFitViewport(points, widthPx = 800f, heightPx = 600f)
        assertEquals(18.52, viewport.centerLat, 1e-5)
        assertEquals(73.85, viewport.centerLon, 1e-5)
        assertEquals(16.0, viewport.zoom, 0.01)
    }
}
