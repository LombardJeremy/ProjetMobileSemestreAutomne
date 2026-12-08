package com.grman.geofencing.screens.map

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.grman.geofencing.data.visit.VisitRepository
import com.grman.geofencing.data.zone.NewZoneData
import com.grman.geofencing.data.zone.PhotoData
import com.grman.geofencing.data.zone.ZoneData
import com.grman.geofencing.data.zone.ZoneRepository
import com.grman.geofencing.data.zone.createZoneIcon
import com.grman.geofencing.data.zone.defaultZoneTypeStyle
import com.grman.geofencing.data.zone.iconName
import com.grman.geofencing.data.zone.zoneTypeStyles
import com.grman.geofencing.geofence.GeofenceManager
import com.grman.geofencing.ui.theme.GeoFencingTheme
import com.grman.geofencing.ui.theme.TealAccent
import com.grman.geofencing.viewmodels.map.MapViewModel
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.location.LocationComponentActivationOptions
import org.maplibre.android.location.LocationComponentOptions
import org.maplibre.android.location.modes.CameraMode
import org.maplibre.android.location.modes.RenderMode
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.FillLayer
import org.maplibre.android.style.layers.PropertyFactory.fillColor
import org.maplibre.android.style.layers.PropertyFactory.fillOpacity
import org.maplibre.android.style.layers.PropertyFactory.iconAllowOverlap
import org.maplibre.android.style.layers.PropertyFactory.iconIgnorePlacement
import org.maplibre.android.style.layers.PropertyFactory.iconImage
import org.maplibre.android.style.layers.PropertyFactory.iconOpacity
import org.maplibre.android.style.layers.PropertyFactory.iconSize
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.Point
import org.maplibre.geojson.Polygon
import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.seconds
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

private const val STYLE_URL = "https://tiles.openfreemap.org/styles/liberty"


// Constantes pour les dessins des zones différentes
private const val SOURCE_ZONES = "zones"
private const val SOURCE_CENTERS = "zone-centers"
private const val LAYER_ZONES = "zones-fill"
private const val LAYER_ICONS = "zones-icons"

@Composable
fun MapScreen(
    modifier: Modifier = Modifier,
    viewModel: MapViewModel = viewModel(),
    onCreateZoneClick: (Double, Double) -> Unit = { _, _ -> },
    onZoneClick: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    //Perms
    var hasLocation by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
                    == PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { hasLocation = it[Manifest.permission.ACCESS_FINE_LOCATION] == true }

    LaunchedEffect(Unit) {
        if (!hasLocation) {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    // GeoFencing

    // Arriere plan (trouvé sur internet aucune idée de si ca marche)
    val bgLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* if false, le geofencing marchera seulement app ouverte */ }

    // fct pour les notif et l'arriere plan de l'app
    fun requestBackground() {
        if (Build.VERSION.SDK_INT >= 29 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_BACKGROUND_LOCATION)
            != PackageManager.PERMISSION_GRANTED
        ) bgLauncher.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
    }

    // Notifications, puis arrière-plan rien de deconnant
    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { requestBackground() }

    // test de notif pour quand tu rentres dans une zone
    LaunchedEffect(hasLocation) {
        if (!hasLocation) return@LaunchedEffect
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        else requestBackground()
    }

    // register zones
    LaunchedEffect(hasLocation, viewModel.zones) {
        if (hasLocation) GeofenceManager.register(context, viewModel.zones)
    }

    // recharge lorsqu'on revient sur la page + avec delai si y'a des nouvelles zones
    LaunchedEffect(Unit) {
        while (true) {
            viewModel.loadZones()
            delay(30.seconds)
        }
    }



    /* old version
    val client = LocationServices.getGeofencingClient(context)

    val geofence = Geofence.Builder()
        .setRequestId("zone_1")
        .setCircularRegion(48.4282, -71.0622, 150f) // lat, lng, rayon en mètres
        .setExpirationDuration(Geofence.NEVER_EXPIRE)
        .setTransitionTypes(Geofence.GEOFENCE_TRANSITION_ENTER)
        .build()

    val request = GeofencingRequest.Builder()
        .setInitialTrigger(GeofencingRequest.INITIAL_TRIGGER_ENTER)
        .addGeofence(geofence)
        .build()

    val pendingIntent = PendingIntent.getBroadcast(
        context, 0, Intent(context, GeofenceReceiver::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE // MUTABLE obligatoire
    )
    client.addGeofences(request, pendingIntent)
    */

    // Map
    val mapView = remember {
        MapLibre.getInstance(context)
        MapView(context)
    }
    var map by remember { mutableStateOf<MapLibreMap?>(null) }
    var style by remember { mutableStateOf<Style?>(null) }

    // Centrage pos utilisateur
    var cameraInitialized by remember { mutableStateOf(false) }

    LaunchedEffect(map, hasLocation) {
        val m = map ?: return@LaunchedEffect

        if (cameraInitialized) return@LaunchedEffect

        if (hasLocation) {
            val locationClient =
                LocationServices.getFusedLocationProviderClient(context)

            val location = withTimeoutOrNull(10_000) {
                locationClient.getCurrentLocation(
                    Priority.PRIORITY_HIGH_ACCURACY,
                    null
                ).await()
            }

            if (location != null) {
                m.animateCamera(
                    CameraUpdateFactory.newLatLngZoom(
                        LatLng(location.latitude, location.longitude),
                        15.0
                    )
                )
                cameraInitialized = true
            }
        }

        if (!cameraInitialized) {
            m.animateCamera(
                CameraUpdateFactory.newLatLngZoom(
                    LatLng(45.5017, -73.5673), // Montréal
                    12.0
                )
            )
            cameraInitialized = true
        }
    }

    // Vérifie la position toutes les 3 s tant que la carte est ouverte
    LaunchedEffect(map, hasLocation) {
        val m = map ?: return@LaunchedEffect
        if (!hasLocation) return@LaunchedEffect
        while (true) {
            val loc = m.locationComponent
                .takeIf { it.isLocationComponentActivated }?.lastKnownLocation
            if (loc != null) viewModel.checkLocation(loc.latitude, loc.longitude, loc.accuracy)
            delay(3.seconds)
        }
    }

    // Dessin des zones
    LaunchedEffect(style, viewModel.zones, viewModel.visitedIds) {
        val s = style ?: return@LaunchedEffect

        // Propriétés communes : id, type, visited (1/0)
        // lues par les expressions plus bas (get("type"), get("visited")...)
        fun Feature.withProps(z: ZoneData): Feature = apply {
            addStringProperty("id", z.id)
            addStringProperty("type", z.type)
            // MapLibre gère mal les booléens dans les expressions, donc 1 = visitée, 0 = non
            addNumberProperty("visited", if (z.id in viewModel.visitedIds) 1 else 0)
        }

        // Données des cercles : un polygone par zone (le disque dessiné sur la carte)
        val circles = FeatureCollection.fromFeatures(viewModel.zones.map { z ->
            Feature.fromGeometry(circlePolygon(z.latitude, z.longitude, z.radius)).withProps(z)
        })

        // Données des centres : un simple point par zone, qui portera l'icône
        val centers = FeatureCollection.fromFeatures(viewModel.zones.map { z ->
            Feature.fromGeometry(Point.fromLngLat(z.longitude, z.latitude)).withProps(z)
        })

        val circlesSource = s.getSourceAs<GeoJsonSource>(SOURCE_ZONES)
        if (circlesSource == null) {
            // Une image d'icône par type, ajoutée une seule fois
            zoneTypeStyles.forEach { s.addImage(iconName(it.type), createZoneIcon(it)) }

            // Les sources contiennent les données, les calques disent comment les dessiner
            s.addSource(GeoJsonSource(SOURCE_ZONES, circles))
            s.addSource(GeoJsonSource(SOURCE_CENTERS, centers))

            val isVisited = Expression.eq(Expression.get("visited"), Expression.literal(1))

            // Couleur selon le type
            val typeColor = Expression.match(
                Expression.get("type"),
                Expression.color(defaultZoneTypeStyle.color),
                *zoneTypeStyles.map { Expression.stop(it.type, Expression.color(it.color)) }.toTypedArray()
            )

            // Gris pour les non visitées
            val gray = Expression.color(android.graphics.Color.parseColor("#9ca3af"))

            // Calque de remplissage des cercles
            s.addLayer(
                FillLayer(LAYER_ZONES, SOURCE_ZONES).withProperties(
                    // visitée = couleur du type, sinon gris
                    fillColor(Expression.switchCase(isVisited, typeColor, gray)),
                    fillOpacity(
                        Expression.switchCase(isVisited, Expression.literal(0.4f), Expression.literal(0.25f))
                    )
                )
            )

            // Calque d'icônes au centre de chaque zone
            s.addLayer(
                SymbolLayer(LAYER_ICONS, SOURCE_CENTERS).withProperties(
                    iconImage(Expression.concat(Expression.literal("zone-icon-"), Expression.get("type"))),
                    iconSize(0.6f),
                    iconAllowOverlap(true),
                    iconIgnorePlacement(true),
                    iconOpacity(
                        Expression.switchCase(isVisited, Expression.literal(1f), Expression.literal(0.5f))
                    )
                )
            )
        } else {
            // Pas la premiere fois donc on met juste à jour les données
            circlesSource.setGeoJson(circles)
            s.getSourceAs<GeoJsonSource>(SOURCE_CENTERS)?.setGeoJson(centers)
        }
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
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) mapView.onStart()
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) mapView.onResume()
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onPause()
            mapView.onStop()
            mapView.onDestroy()
        }
    }

    // point bleu
    LaunchedEffect(style, hasLocation) {
        val s = style ?: return@LaunchedEffect
        val m = map ?: return@LaunchedEffect
        if (hasLocation) enableLocation(context, m, s)
    }

    // Listener de clic pour savoir si c sur une zone -> ouvrir zone details
    val currentOnZoneClick by rememberUpdatedState(onZoneClick)

    DisposableEffect(map) {
        val m = map ?: return@DisposableEffect onDispose {}

        // Appelé à chaque clic sur la carte, doit retourner true (clic géré) ou false (ignoré)
        val listener = MapLibreMap.OnMapClickListener { latLng ->
            val point = m.projection.toScreenLocation(latLng) // point d'écran du clic

            // icône ou cercle : les deux sont cliquables
            val feature = m.queryRenderedFeatures(point, LAYER_ICONS, LAYER_ZONES)
                .firstOrNull()
                ?: return@OnMapClickListener false

            // on zone click avec zone id ?
            feature.getStringProperty("id")?.let { currentOnZoneClick(it) }
            true
        }

        m.addOnMapClickListener(listener)
        onDispose { m.removeOnMapClickListener(listener) }
    }

    Box(modifier = modifier.fillMaxSize()) {

        // Caarte en fond
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = {
                mapView.apply {
                    getMapAsync { mapLibreMap ->
                        map = mapLibreMap
                        /*
                        mapLibreMap.cameraPosition = CameraPosition.Builder()
                            .target(LatLng(45.5017, -73.5673)) // Montréal
                            .zoom(12.0)
                            .build()

                         */
                        mapLibreMap.setStyle(STYLE_URL) { style = it }
                    }
                }
            }
        )

        // Bouton "creer une zone"
        FloatingActionButton(
            onClick = {
                val loc = map?.locationComponent?.takeIf { it.isLocationComponentActivated }?.lastKnownLocation
                if (loc != null) {
                    onCreateZoneClick(loc.latitude, loc.longitude)
                } else {
                    // no gps = center of map
                    map?.cameraPosition?.target?.let { onCreateZoneClick(it.latitude, it.longitude) }
                }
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
                contentDescription = "Creer une zone"
            )
        }
    }
}

@SuppressLint("MissingPermission")
private fun enableLocation(context: Context, map: MapLibreMap, style: Style) {

    val locationOptions = LocationComponentOptions.builder(context)
        .accuracyAlpha(0f) // cache le cercle de précision gris pas beau
        .build()


    val options = LocationComponentActivationOptions.builder(context, style)
        .locationComponentOptions(locationOptions)
        .useDefaultLocationEngine(true)
        .build()

    map.locationComponent.apply {
        activateLocationComponent(options)
        isLocationComponentEnabled = true
        renderMode = RenderMode.NORMAL
        cameraMode = CameraMode.TRACKING
        zoomWhileTracking(15.0)

        // auto center
        /* Centrage géré par launched effect en haut
        lastKnownLocation?.let { loc ->
            map.moveCamera(
                CameraUpdateFactory.newLatLngZoom(LatLng(loc.latitude, loc.longitude), 15.0)
            )
        }
        */
    }
}

fun circlePolygon(lat: Double, lng: Double, radiusMeters: Int, steps: Int = 64): Polygon {
    val d = radiusMeters / 6371008.8
    val lat1 = Math.toRadians(lat)
    val lng1 = Math.toRadians(lng)
    val ring = (0..steps).map { i ->
        val b = 2 * PI * i / steps
        val lat2 = asin(sin(lat1) * cos(d) + cos(lat1) * sin(d) * cos(b))
        val lng2 = lng1 + atan2(sin(b) * sin(d) * cos(lat1), cos(d) - sin(lat1) * sin(lat2))
        Point.fromLngLat(Math.toDegrees(lng2), Math.toDegrees(lat2))
    }
    return Polygon.fromLngLats(listOf(ring))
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