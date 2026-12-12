package com.grman.geofencing.screens.map

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.viewmodel.compose.viewModel
import com.grman.geofencing.R
import com.grman.geofencing.data.visit.VisitRepository
import com.grman.geofencing.data.zone.NewZoneData
import com.grman.geofencing.data.zone.PhotoData
import com.grman.geofencing.data.zone.ZoneData
import com.grman.geofencing.data.zone.ZoneRepository
import com.grman.geofencing.geofence.GeofenceManager
import com.grman.geofencing.ui.theme.GeoFencingTheme
import com.grman.geofencing.ui.theme.TealAccent
import com.grman.geofencing.viewmodels.map.MapViewModel
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.Style
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.seconds

private const val STYLE_URL = "https://tiles.openfreemap.org/styles/liberty"
private val MONTREAL = LatLng(45.5017, -73.5673) // position initiale avant le GPS

@Composable
fun MapScreen(
    modifier: Modifier = Modifier,
    viewModel: MapViewModel = viewModel(),
    onCreateZoneClick: (Double, Double) -> Unit = { _, _ -> },
    onZoneClick: (String) -> Unit = {}
) {
    val context = LocalContext.current

    // Permissions (localisation, puis notifications, puis arrière-plan)
    val hasLocation = rememberLocationPermission()

    // La vue de carte (cycle de vie géré dans le helper)
    val mapView = rememberMapView(textureMode = true)

    // La carte et son style arrivent plus tard (asynchrone) : null au départ
    var map by remember { mutableStateOf<MapLibreMap?>(null) }
    var style by remember { mutableStateOf<Style?>(null) }

    // ----- Données ----- //

    // Recharge les zones à l'arrivée sur l'écran, puis toutes les 30 s
    LaunchedEffect(Unit) {
        while (true) {
            viewModel.loadZones()
            delay(30.seconds)
        }
    }

    // Enregistre les geofences quand les zones changent
    LaunchedEffect(hasLocation, viewModel.zones) {
        if (hasLocation && viewModel.zones.isNotEmpty())
            GeofenceManager.register(context, viewModel.zones)
    }

    // ----- Données ----- //

    // ----- Dessin ----- //

    // Redessine les zones quand le style est prêt, ou quand zones / visites changent
    LaunchedEffect(style, viewModel.zones, viewModel.visitedIds) {
        val s = style ?: return@LaunchedEffect
        ZoneLayers.update(s, viewModel.zones, viewModel.visitedIds)
    }

    // Point bleu de la position de l'utilisateur
    LaunchedEffect(style, hasLocation) {
        val s = style ?: return@LaunchedEffect
        val m = map ?: return@LaunchedEffect
        if (hasLocation) m.showUserLocation(context, s)
    }

    // Clic sur une zone -> détail
    ZoneClickEffect(map, onZoneClick)

    // ----- Dessin ----- //

    // ----- UI ----- //

    Box(modifier = modifier.fillMaxSize()) {

        // Carte en fond
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = {
                mapView.apply {
                    loadMap(
                        styleUrl = STYLE_URL,
                        onMapReady = { m ->
                            map = m
                            m.cameraPosition = CameraPosition.Builder().target(MONTREAL).zoom(12.0).build()
                        },
                        onStyleReady = { style = it }
                    )
                }
            }
        )

        // Bouton créer une zone
        FloatingActionButton(
            onClick = {
                map?.createZoneTarget()?.let { onCreateZoneClick(it.latitude, it.longitude) }
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 20.dp),
            containerColor = TealAccent,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            shape = MaterialTheme.shapes.large
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = stringResource(R.string.create_zone_title)
            )
        }
    }

    // ----- UI ----- //
}


// Écoute les clics sur la carte et renvoie l'id de la zone touchée
@Composable
private fun ZoneClickEffect(map: MapLibreMap?, onZoneClick: (String) -> Unit) {
    // Garde toujours la dernière lambda sans réinstaller le listener
    val currentOnZoneClick by rememberUpdatedState(onZoneClick)

    DisposableEffect(map) {
        val m = map ?: return@DisposableEffect onDispose {}

        val listener = MapLibreMap.OnMapClickListener { latLng ->
            val id = m.zoneIdAt(latLng) ?: return@OnMapClickListener false // rien touché : la carte réagit normalement
            currentOnZoneClick(id)
            true // clic consommé
        }

        m.addOnMapClickListener(listener)
        onDispose { m.removeOnMapClickListener(listener) } // évite les doublons de listener
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0A171C)
@Composable
fun MapScreenPreview() {
    val fakeRepo = object : ZoneRepository {
        override suspend fun createZone(zone: NewZoneData, photos: List<PhotoData>) {}
        override suspend fun getZones() : List<ZoneData> = TODO()
        override suspend fun getZone(id: String): ZoneData = TODO()
    }

    val fakeRepo2 = object : VisitRepository {
        override suspend fun markVisited(zoneId: String) : Boolean { TODO("Not yet implemented") }
        override suspend fun getVisitedZoneIds(): List<String> { TODO("Not yet implemented") }
    }

    GeoFencingTheme {
        MapScreen(viewModel = MapViewModel(fakeRepo, fakeRepo2))
    }
}