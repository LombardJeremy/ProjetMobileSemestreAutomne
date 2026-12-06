package com.grman.geofencing.items.zone

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.grman.geofencing.items.common.BackButton
import com.grman.geofencing.ui.theme.GrayLabel
import com.grman.geofencing.ui.theme.TealAccent
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.grman.geofencing.data.zone.defaultZoneTypeStyle
import com.grman.geofencing.screens.map.circlePolygon
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.FillLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.PropertyFactory.circleColor
import org.maplibre.android.style.layers.PropertyFactory.circleRadius
import org.maplibre.android.style.layers.PropertyFactory.circleStrokeColor
import org.maplibre.android.style.layers.PropertyFactory.circleStrokeWidth
import org.maplibre.android.style.layers.PropertyFactory.fillColor
import org.maplibre.android.style.layers.PropertyFactory.fillOpacity
import org.maplibre.android.style.layers.PropertyFactory.lineColor
import org.maplibre.android.style.layers.PropertyFactory.lineWidth
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.Point
import java.util.Locale
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.roundToInt

@Composable
fun CreateZoneHeader(
    onBackClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Retour
        BackButton(
            onBackClick = onBackClick
        )

        Spacer(Modifier.width(8.dp))

        // Title
        Column {
            Text(
                text = "Créer une zone", //todo: strings.xml
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )

            /*
            Text(
                text = "2/2 - Informations du lieu", //todo: strings.xml
                style = MaterialTheme.typography.bodySmall,
                color = TealAccent
            )
            */
        }
    }
}

@Composable
fun ZoneLocationCard(
    locationName: String,
    latitude: String,
    longitude: String,
    radius: Int,
    onModifyClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                MaterialTheme.colorScheme.surface,
                RoundedCornerShape(18.dp)
            )
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {

        // Icon location todo: remplacer par la map si possible
        Box(
            modifier = Modifier
                .size(48.dp)
                .background(
                    TealAccent.copy(alpha = 0.12f),
                    RoundedCornerShape(14.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Filled.LocationOn,
                contentDescription = null,
                tint = TealAccent
            )
        }

        Spacer(Modifier.width(12.dp))

        Column(
            modifier = Modifier.weight(1f)
        ) {

            // Location name
            Text(
                text = locationName,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface // todo: color
            )

            Spacer(Modifier.height(4.dp))

            // Latitude N · Longitude O
            Text(
                text = "$latitude N · $longitude O", // todo: strings.xml
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant // todo: color
            )

            Spacer(Modifier.height(4.dp))

            // Radius
            Text(
                text = "Rayon : ${radius} m", // todo: strings.xml
                style = MaterialTheme.typography.labelSmall,
                color = TealAccent
            )
        }

        // Modify btn
        IconButton(onClick = onModifyClick) {
            Icon(
                Icons.Default.Edit,
                contentDescription = "Modifier l'emplacement",
                tint = TealAccent
            )
        }
    }
}

// Titre au-dessus de chaque section
@Composable
fun ZoneSectionLabel(
    text: String
) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = GrayLabel
    )
}

// Row de selection de type de zone
@Composable
fun ZoneTypeSelector(
    selectedType: String,
    onTypeSelected: (String) -> Unit
) {
    val types = listOf( // todo: strings.xml ?
        "Nature",
        "Patrimoine",
        "Insolite",
        "Autre"
    )

    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        types.forEach { type ->

            val selected = selectedType == type

            FilterChip(
                selected = selected,
                onClick = { onTypeSelected(type) },
                label = {
                    Text(
                        text = type,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1
                    )
                },
                shape = RoundedCornerShape(12.dp),
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = TealAccent.copy(alpha = 0.18f),
                    selectedLabelColor = TealAccent,
                    containerColor = MaterialTheme.colorScheme.surface, // todo: color
                    labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = selected,
                    borderColor = MaterialTheme.colorScheme.surface, // todo: color
                    selectedBorderColor = TealAccent
                )
            )
        }
    }
}

// todo: enlever clavier avec clic en dehors
@Composable
fun ZoneFormField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    singleLine: Boolean = true,
    maxLength: Int? = null
) {
    Column(
        modifier = Modifier.fillMaxWidth()
    ) {

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            ZoneSectionLabel(label)

            if (maxLength != null) {
                Text(
                    text = "${value.length}/$maxLength",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant // todo: color
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            placeholder = {
                Text(
                    placeholder,
                    color = MaterialTheme.colorScheme.onSurfaceVariant // todo: color
                )
            },
            singleLine = singleLine,
            minLines = if (singleLine) 1 else 4,
            maxLines = if (singleLine) 1 else 6,
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = TealAccent,
                unfocusedBorderColor = MaterialTheme.colorScheme.surfaceVariant,
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                cursorColor = TealAccent
            ),
            textStyle = MaterialTheme.typography.bodyMedium
        )
    }
}

@Composable
fun ZonePhotosCard(
    photos: List<Uri>,
    maxPhotos: Int = 3,
    onAddClick: () -> Unit,
    onRemoveClick: (Uri) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth()
    ) {

        // Row avec titre + texte avec nbr max
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            ZoneSectionLabel("Photos") // todo: strings.xml

            Text(
                text = "Facultatif · $maxPhotos max.", // todo: strings.xml
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant // todo: color
            )
        }

        Spacer(Modifier.height(10.dp))

        // Miniatures des photos ajoutées en row
        if (photos.isNotEmpty()) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                contentPadding = PaddingValues(end = 24.dp) // décalage pour bouton suppr pas crop
            ) {

                items(photos, key = { it.toString() }) { uri ->
                    Box(modifier = Modifier.size(96.dp)) {

                        // AsyncImage pour pouvoir charger la photo (Image peut pas charger Uri)
                        AsyncImage(
                            model = uri,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(12.dp))
                        )

                        // Supprimer la photo btn
                        IconButton(
                            onClick = { onRemoveClick(uri) },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset(x = 6.dp, y = (-6).dp)
                                .size(24.dp)
                                .background(Color.Black.copy(alpha = 0.7f), CircleShape)
                        ) {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = "Retirer la photo",
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
        }

        // Surface où cliquer pour ajouter les photos
        Surface(
            onClick = onAddClick,
            enabled = photos.size < maxPhotos,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surface, // todo: color
            border = androidx.compose.foundation.BorderStroke(
                1.dp,
                MaterialTheme.colorScheme.outlineVariant // todo: color
            )
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                // Icone d'appreil photo
                Icon(
                    Icons.Default.AddAPhoto,
                    contentDescription = null,
                    tint = TealAccent
                )

                Spacer(Modifier.width(10.dp))

                // Texte à cote de l'icone pour ajouter les photos
                Text(
                    text = if (photos.isEmpty()) {
                        "Ajouter des photos du lieu" // todo: strings.xml
                    } else {
                        "${photos.size} / $maxPhotos photos ajoutées" // todo: strings.xml
                    },
                    color = MaterialTheme.colorScheme.onSurfaceVariant, // todo: color
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

// Simple petit texte d'erreur
@Composable
fun ZoneErrorMessage(
    message: String
) {
    Text(
        text = message,
        modifier = Modifier.fillMaxWidth(),
        color = Color(0xFFFF6B6B), // todo: color
        style = MaterialTheme.typography.bodySmall,
        textAlign = TextAlign.Center
    )
}

// Valeurs pour preview de map libre (pareil que dans MapScreen globalement)
private const val STYLE_URL = "https://tiles.openfreemap.org/styles/liberty"
private val PREVIEW_HEIGHT = 200.dp

private const val SRC_CIRCLE = "preview-circle"
private const val SRC_CENTER = "preview-center"
private const val LAYER_FILL = "preview-fill"
private const val LAYER_LINE = "preview-line"
private const val LAYER_DOT = "preview-dot"

// Zoom pour que le cercle occupe ~70 % de la hauteur de l'aperçu.
// À zoom z : mètres par pixel = 78271.517 * cos(lat) / 2^z  (MapLibre, tuiles 512 px)
private fun zoomForRadius(radiusMeters: Int, lat: Double): Double {
    val targetPx = PREVIEW_HEIGHT.value * 0.35                // rayon voulu en pixels
    val metersPerPx = radiusMeters / targetPx
    val zoom = ln(78271.517 * cos(Math.toRadians(lat)) / metersPerPx) / ln(2.0) // calcule du zoom de la map pour avoir la taille précise
    return zoom.coerceIn(3.0, 19.0)
}

// Aperçu de la carte : zone + rayon, non déplaçable
@Composable
fun ZoneMapPreview(
    latitude: Double,
    longitude: Double,
    radius: Int,
    modifier: Modifier = Modifier,
    color: Int = defaultZoneTypeStyle.color,   // couleur du type choisi
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    // Init maplibre
    val mapView = remember {
        MapLibre.getInstance(context)
        MapView(context)
    }

    var map by remember { mutableStateOf<MapLibreMap?>(null) }
    var style by remember { mutableStateOf<Style?>(null) }

    // Cycle de vie du MapView (obligatoire avec MapLibre)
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

    // Redessine à chaque changement de position, de rayon ou de couleur
    LaunchedEffect(style, latitude, longitude, radius, color) {
        val s = style ?: return@LaunchedEffect
        val m = map ?: return@LaunchedEffect

        // Données à dessiner : cercle et centre
        val circle = Feature.fromGeometry(circlePolygon(latitude, longitude, radius))
        val center = Feature.fromGeometry(Point.fromLngLat(longitude, latitude))

        if (s.getSourceAs<GeoJsonSource>(SRC_CIRCLE) == null) {
            // Première fois : on crée sources et calques
            s.addSource(GeoJsonSource(SRC_CIRCLE, circle))
            s.addSource(GeoJsonSource(SRC_CENTER, center))

            // remplissage du cercle semi-transparent
            s.addLayer(FillLayer(LAYER_FILL, SRC_CIRCLE).withProperties(fillColor(color), fillOpacity(0.3f)))

            // Contour du cercle
            s.addLayer(LineLayer(LAYER_LINE, SRC_CIRCLE).withProperties(lineColor(color), lineWidth(2f)))

            // point central avec contour blanc
            s.addLayer(
                CircleLayer(LAYER_DOT, SRC_CENTER).withProperties(
                    circleRadius(6f), circleColor(color),
                    circleStrokeColor(android.graphics.Color.WHITE), circleStrokeWidth(2f)
                )
            )
        } else {
            // Ensuite : on met seulement les données et la couleur à jour

            // Données
            s.getSourceAs<GeoJsonSource>(SRC_CIRCLE)?.setGeoJson(circle)
            s.getSourceAs<GeoJsonSource>(SRC_CENTER)?.setGeoJson(center)

            // Couleurs
            s.getLayerAs<FillLayer>(LAYER_FILL)?.setProperties(fillColor(color))
            s.getLayerAs<LineLayer>(LAYER_LINE)?.setProperties(lineColor(color))
            s.getLayerAs<CircleLayer>(LAYER_DOT)?.setProperties(circleColor(color))
        }

        // Recadre pour que le cercle reste bien visible quel que soit le rayon
        m.moveCamera(
            CameraUpdateFactory.newLatLngZoom(LatLng(latitude, longitude), zoomForRadius(radius, latitude))
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(PREVIEW_HEIGHT)
            .clip(RoundedCornerShape(18.dp)) // découpe la carte
    ) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = {
                // chargement de la map async
                mapView.apply {
                    getMapAsync { mapLibreMap ->
                        map = mapLibreMap
                        mapLibreMap.uiSettings.setAllGesturesEnabled(false) // aperçu fixe ( pas de déplacement)
                        mapLibreMap.setStyle(STYLE_URL) { style = it }
                    }
                }
            }
        )

        // Calque transparent dessus pour pas qu'elle capte les doigts
        Box(Modifier.matchParentSize().pointerInput(Unit) {})
    }
}

// Slider du rayon : valeurs par pas, affichage en mètres
@Composable
fun ZoneRadiusSlider(
    radius: Int,
    minRadius: Int,
    maxRadius: Int,
    step: Int,
    onRadiusChange: (Int) -> Unit
) {
    Column(Modifier.fillMaxWidth()) {

        // Ligne du haut
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Titre
            ZoneSectionLabel("Rayon de la zone") // todo: strings.xml

            // Rayon en mètres
            Text(
                text = String.format(Locale.US, "%d m", radius), // todo: strings.xml
                style = MaterialTheme.typography.labelMedium,
                color = TealAccent
            )
        }

        // Slider
        Slider(
            value = radius.toFloat(),
            onValueChange = { onRadiusChange(it.roundToInt()) },
            valueRange = minRadius.toFloat()..maxRadius.toFloat(),
            steps = (maxRadius - minRadius) / step - 1,
            colors = SliderDefaults.colors(
                thumbColor = TealAccent, // rond
                activeTrackColor = TealAccent // barre parcourue
            )
        )
    }
}

// Ligne discrète sous l'aperçu : "48.42013° N · 71.05260° O"
@Composable
fun ZoneCoordinatesText(
    latitude: Double,
    longitude: Double,
    modifier: Modifier = Modifier
) {
    Text(
        text = "${formatCoordinate(latitude, "N", "S")} · ${formatCoordinate(longitude, "E", "O")}", // todo: strings.xml
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier
    )
}