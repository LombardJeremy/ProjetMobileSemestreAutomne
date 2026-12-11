package com.grman.geofencing.screens.map

import android.graphics.Color
import android.graphics.PointF
import com.grman.geofencing.data.zone.ZoneData
import com.grman.geofencing.data.zone.createZoneIcon
import com.grman.geofencing.data.zone.defaultZoneTypeStyle
import com.grman.geofencing.data.zone.iconName
import com.grman.geofencing.data.zone.zoneTypeStyles
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.FillLayer
import org.maplibre.android.style.layers.PropertyFactory.*
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.Point

// Tout ce qui concerne le dessin des zones sur la carte
// Source -> données, calques -> comment les dessiner
object ZoneLayers {

    private const val SOURCE_ZONES = "zones" // données : un cercle par zone
    private const val SOURCE_CENTERS = "zone-centers" // données : un point par zone (porte l'icône)
    private const val LAYER_FILL = "zones-fill" // dessin : remplissage du cercle
    private const val LAYER_ICONS = "zones-icons" // dessin : icône au centre

    private val GRAY = Color.parseColor("#9ca3af") // zones pas encore découvertes

    // Point d'entrée : crée les calques si besoin, puis met à jour les données
    fun update(style: Style, zones: List<ZoneData>, visitedIds: Set<String>) {
        install(style)

        // Chaque Feature porte des propriétés lues par les expressions du style
        fun feature(zone: ZoneData, geometry: org.maplibre.geojson.Geometry) =
            Feature.fromGeometry(geometry).apply {
                addStringProperty("id", zone.id) // pour savoir quelle zone est touchée au clic
                addStringProperty("type", zone.type) // pour la couleur et l'icône
                addNumberProperty("visited", if (zone.id in visitedIds) 1 else 0) // 1/0 plutôt qu'un booléen : MapLibre gère mal les booléens dans les expressions
            }

        val circles = zones.map { feature(it, circlePolygon(it.latitude, it.longitude, it.radius)) }
        val centers = zones.map { feature(it, Point.fromLngLat(it.longitude, it.latitude)) }

        style.getSourceAs<GeoJsonSource>(SOURCE_ZONES)?.setGeoJson(FeatureCollection.fromFeatures(circles))
        style.getSourceAs<GeoJsonSource>(SOURCE_CENTERS)?.setGeoJson(FeatureCollection.fromFeatures(centers))
    }

    // Crée images, sources et calques une seule fois
    private fun install(style: Style) {
        if (style.getSource(SOURCE_ZONES) != null)
            return

        // Une image d'icône par type (le calque choisit "zone-icon-<type>")
        zoneTypeStyles.forEach { style.addImage(iconName(it.type), createZoneIcon(it)) }

        style.addSource(GeoJsonSource(SOURCE_ZONES))
        style.addSource(GeoJsonSource(SOURCE_CENTERS))

        // Check si la zone est déjà visitée
        val isVisited = Expression.eq(Expression.get("visited"), Expression.literal(1))

        // Couleur selon le type de zone
        val typeColor = Expression.match(
            Expression.get("type"),
            Expression.color(defaultZoneTypeStyle.color),
            *zoneTypeStyles.map { Expression.stop(it.type, Expression.color(it.color)) }.toTypedArray()
        )

        // Cercle : visitée = couleur du type et plus opaque, sinon gris
        style.addLayer(
            FillLayer(LAYER_FILL, SOURCE_ZONES).withProperties(
                fillColor(Expression.switchCase(isVisited, typeColor, Expression.color(GRAY))),
                fillOpacity(Expression.switchCase(isVisited, Expression.literal(0.4f), Expression.literal(0.25f)))
            )
        )

        // Icône au centre : visitée = pleine, sinon à moitié transparente
        style.addLayer(
            SymbolLayer(LAYER_ICONS, SOURCE_CENTERS).withProperties(
                iconImage(Expression.concat(Expression.literal("zone-icon-"), Expression.get("type"))),
                iconSize(0.6f),
                iconAllowOverlap(true), // affichée même si elle en chevauche une autre
                iconIgnorePlacement(true),  // pas cachée par les libellés de la carte
                iconOpacity(Expression.switchCase(isVisited, Expression.literal(1f), Expression.literal(0.5f)))
            )
        )
    }

    // Id de la zone sous ce point (icône ou cercle), ou null si rien n'est touché
    fun zoneIdAt(map: MapLibreMap, latLng: LatLng): String? {
        val point: PointF = map.projection.toScreenLocation(latLng) // le clic est en lat/lng, la requête en pixels
        return map.queryRenderedFeatures(point, LAYER_ICONS, LAYER_FILL)
            .firstOrNull()
            ?.getStringProperty("id")
    }
}

// Raccourci utilisé par MapScreen
fun MapLibreMap.zoneIdAt(latLng: LatLng): String? = ZoneLayers.zoneIdAt(this, latLng)