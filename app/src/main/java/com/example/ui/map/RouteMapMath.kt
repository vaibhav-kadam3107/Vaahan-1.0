package com.example.ui.map

import com.example.data.RidePointEntity
import kotlin.math.*

data class MapViewport(
    val centerLat: Double,
    val centerLon: Double,
    val zoom: Double
)

object RouteMapMath {
    const val TILE_SIZE = 256.0
    const val MIN_ZOOM = 3.0
    const val MAX_ZOOM = 18.0

    /** Converts (lat, lon) to global Web Mercator pixel coordinates at [zoom]. */
    fun latLonToWorldPx(lat: Double, lon: Double, zoom: Double): Pair<Double, Double> {
        val clampedLat = lat.coerceIn(-85.05112878, 85.05112878)
        val scale = TILE_SIZE * 2.0.pow(zoom)
        val x = (lon + 180.0) / 360.0 * scale
        val latRad = Math.toRadians(clampedLat)
        val y = (1.0 - ln(tan(latRad) + 1.0 / cos(latRad)) / PI) / 2.0 * scale
        return x to y
    }

    /** Converts global Web Mercator pixel coordinates back to (lat, lon) at [zoom]. */
    fun worldPxToLatLon(worldX: Double, worldY: Double, zoom: Double): Pair<Double, Double> {
        val scale = TILE_SIZE * 2.0.pow(zoom)
        val lon = (worldX / scale) * 360.0 - 180.0
        val n = PI - 2.0 * PI * worldY / scale
        val lat = Math.toDegrees(atan(0.5 * (exp(n) - exp(-n))))
        return lat.coerceIn(-85.05112878, 85.05112878) to lon
    }

    /** Computes a center + zoom that fits all [points] inside [widthPx] x [heightPx]. */
    fun computeFitViewport(
        points: List<RidePointEntity>,
        widthPx: Float,
        heightPx: Float,
        paddingFraction: Double = 0.20
    ): MapViewport {
        if (points.isEmpty()) return MapViewport(18.5204, 73.8567, 13.0)
        if (points.size == 1 || widthPx <= 0f || heightPx <= 0f) {
            return MapViewport(points.first().lat, points.first().lon, 16.0)
        }

        val minLat = points.minOf { it.lat }
        val maxLat = points.maxOf { it.lat }
        val minLon = points.minOf { it.lon }
        val maxLon = points.maxOf { it.lon }

        val centerLat = (minLat + maxLat) / 2.0
        val centerLon = (minLon + maxLon) / 2.0

        val (x1, y1) = latLonToWorldPx(maxLat, minLon, 0.0)
        val (x2, y2) = latLonToWorldPx(minLat, maxLon, 0.0)

        val spanX = abs(x2 - x1).coerceAtLeast(1e-6)
        val spanY = abs(y2 - y1).coerceAtLeast(1e-6)

        val usableW = widthPx * (1.0 - paddingFraction * 2.0).coerceAtLeast(0.2)
        val usableH = heightPx * (1.0 - paddingFraction * 2.0).coerceAtLeast(0.2)

        val zoomX = log2(usableW / spanX)
        val zoomY = log2(usableH / spanY)
        val fitZoom = min(zoomX, zoomY).coerceIn(MIN_ZOOM, 17.0)

        return MapViewport(centerLat, centerLon, fitZoom)
    }
}
