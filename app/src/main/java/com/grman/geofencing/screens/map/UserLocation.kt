package com.grman.geofencing.screens.map

import android.annotation.SuppressLint
import android.content.Context
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.location.LocationComponentActivationOptions
import org.maplibre.android.location.LocationComponentOptions
import org.maplibre.android.location.modes.CameraMode
import org.maplibre.android.location.modes.RenderMode
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.Style

// Affiche le point bleu, suit l'utilisateur et centre la carte sur lui
@SuppressLint("MissingPermission") // la permission est vérifiée avant l'appel
fun MapLibreMap.showUserLocation(context: Context, style: Style) {
    val options = LocationComponentActivationOptions.builder(context, style)
        .locationComponentOptions(
            LocationComponentOptions.builder(context)
                .accuracyAlpha(0f) // cache le grand cercle de précision GPS
                .build()
        )
        .useDefaultLocationEngine(true)
        .build()

    locationComponent.apply {
        activateLocationComponent(options)
        isLocationComponentEnabled = true
        renderMode = RenderMode.NORMAL
        cameraMode = CameraMode.TRACKING
        zoomWhileTracking(15.0)

        lastKnownLocation?.let {
            moveCamera(CameraUpdateFactory.newLatLngZoom(LatLng(it.latitude, it.longitude), 15.0))
        }
    }
}

// Position de la nouvelle zone : GPS si disponible, sinon centre de la carte
fun MapLibreMap.createZoneTarget(): LatLng? {
    val gps = locationComponent
        .takeIf { it.isLocationComponentActivated }
        ?.lastKnownLocation
    return if (gps != null) LatLng(gps.latitude, gps.longitude) else cameraPosition.target
}