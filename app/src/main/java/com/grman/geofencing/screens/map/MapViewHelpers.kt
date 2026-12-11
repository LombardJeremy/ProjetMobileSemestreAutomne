package com.grman.geofencing.screens.map

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import org.maplibre.android.MapLibre
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapLibreMapOptions
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style

// Crée un MapView et lui transmet le cycle de vie de l'écran (exigé par MapLibre)
@Composable
fun rememberMapView(textureMode: Boolean = false): MapView {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    // Map view
    val mapView = remember {
        MapLibre.getInstance(context)
        MapView(context, MapLibreMapOptions.createFromAttributes(context).textureMode(textureMode))
    }

    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)

        // Si l'écran est déjà démarré, on a raté ces événements : on les rejoue
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) mapView.onStart()
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) mapView.onResume()

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onPause()
            mapView.onStop()
            mapView.onDestroy()
        }
    }
    return mapView
}

// Charge la carte puis son style
fun MapView.loadMap(
    styleUrl: String,
    onMapReady: (MapLibreMap) -> Unit,
    onStyleReady: (Style) -> Unit
) {
    getMapAsync { map ->
        onMapReady(map) // onMapReady : la carte existe
        map.setStyle(styleUrl) { onStyleReady(it) } // onStyleReady : on peut ajouter sources et calques
    }
}