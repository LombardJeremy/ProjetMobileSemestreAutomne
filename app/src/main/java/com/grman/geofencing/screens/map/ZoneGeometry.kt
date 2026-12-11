package com.grman.geofencing.screens.map

import org.maplibre.geojson.Point
import org.maplibre.geojson.Polygon
import kotlin.math.*

// Polygone approchant un cercle de radiusMeters autour de (lat, lng)
// Formule du point de destination sur une sphère (rayon terrestre en mètres)
fun circlePolygon(lat: Double, lng: Double, radiusMeters: Int, steps: Int = 64): Polygon {
    val angularDistance = radiusMeters / 6371008.8
    val lat1 = Math.toRadians(lat)
    val lng1 = Math.toRadians(lng)

    // steps + 1 points : le dernier referme le polygone sur le premier
    val ring = (0..steps).map { i ->
        val bearing = 2 * PI * i / steps
        val lat2 = asin(sin(lat1) * cos(angularDistance) + cos(lat1) * sin(angularDistance) * cos(bearing))
        val lng2 = lng1 + atan2(
            sin(bearing) * sin(angularDistance) * cos(lat1),
            cos(angularDistance) - sin(lat1) * sin(lat2)
        )
        Point.fromLngLat(Math.toDegrees(lng2), Math.toDegrees(lat2))
    }
    return Polygon.fromLngLats(listOf(ring))
}