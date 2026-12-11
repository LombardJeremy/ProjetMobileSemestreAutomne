package com.grman.geofencing.items.zone

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.grman.geofencing.R
import com.grman.geofencing.data.zone.ZoneData
import com.grman.geofencing.items.common.BackButton
import com.grman.geofencing.ui.theme.GrayLabel
import com.grman.geofencing.ui.theme.TealAccent
import java.util.Locale
import kotlin.math.abs
import androidx.compose.ui.res.stringResource

@Composable
fun ZoneDetailsHeader(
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
                text = stringResource(R.string.zone_details_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
        }
    }
}

@Composable
fun ZoneDetailsContent(
    zone: ZoneData,
    isVisited: Boolean,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.verticalScroll(rememberScrollState())) {
        Spacer(Modifier.height(20.dp))

        // Photos
        ZonePhotoPager(photos = zone.photos)

        Spacer(Modifier.height(16.dp))

        // Type + état de visite
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ZoneTypeBadge(zone.type)
            ZoneVisitedBadge(isVisited)
        }

        Spacer(Modifier.height(12.dp))

        // Title
        Text(
            text = zone.name,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground
        )

        Spacer(Modifier.height(12.dp))

        // Description
        Text(
            text = zone.description,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(Modifier.height(20.dp))

        // Coordonnées
        ZoneCoordinatesCard(latitude = zone.latitude, longitude = zone.longitude)

        Spacer(Modifier.height(12.dp))

        // Rayon
        ZoneRadiusText(zone.radius)

        Spacer(Modifier.height(24.dp))
    }
}


// Photos de la zone (swipe) ou placeholder s'il n'y en a pas
@Composable
fun ZonePhotoPager(
    photos: List<String>,
    modifier: Modifier = Modifier
) {
    // aligner image au centre
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = modifier
                .widthIn(max = 650.dp)
                .fillMaxWidth()
                .aspectRatio(1f) // Carré
                .clip(RoundedCornerShape(20.dp))
                .background(MaterialTheme.colorScheme.surface),
            contentAlignment = Alignment.Center
        ) {
            // Icon placeholder de photo si y'en a pas
            if (photos.isEmpty()) {
                Icon(
                    Icons.Filled.Image,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(40.dp)
                )
            } else {
                val pagerState = rememberPagerState { photos.size } // mémorise l'état du carousel + nbr pages

                HorizontalPager( // une page à la fois avec slide au pouce pour changer
                    state = pagerState,
                    modifier = Modifier.fillMaxSize()
                ) { page ->
                    AsyncImage( // async pour download l'image depuis son url supabase
                        model = photos[page],
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // Points d'indication (seulement si plusieurs photos)
                if (photos.size > 1) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Chaque index à son rond, avec opacity ou non en fonction de si current page ou pas
                        repeat(photos.size) { i ->
                            Box(
                                Modifier
                                    .size(7.dp)
                                    .background(
                                        if (i == pagerState.currentPage) Color.White
                                        else Color.White.copy(alpha = 0.4f),
                                        CircleShape
                                    )
                            )
                        }
                    }
                }
            }
        }
    }
}

// Petit badge (type de zone)
@Composable
fun ZoneTypeBadge(type: String) {
    Surface(
        shape = RoundedCornerShape(50),
        color = TealAccent.copy(alpha = 0.15f)
    ) {
        Text(
            text = type,
            style = MaterialTheme.typography.labelMedium,
            color = TealAccent,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
        )
    }
}

// Box avec latitude et longitude
@Composable
fun ZoneCoordinatesCard(
    latitude: Double,
    longitude: Double
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(16.dp))
            .padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        CoordinateColumn(
            label = stringResource(R.string.latitude_title),
            value = formatCoordinate(latitude, positive = "N", negative = "S"),
            modifier = Modifier.weight(1f)
        )
        CoordinateColumn(
            label = stringResource(R.string.longitude_title),
            value = formatCoordinate(longitude, positive = "E", negative = "O"),
            modifier = Modifier.weight(1f)
        )
    }
}

// Colonne simple avec 2 textes
@Composable
private fun CoordinateColumn(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(modifier) {
        // Label (latitude/longitude)
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = GrayLabel
        )

        Spacer(Modifier.height(4.dp))

        // Valeur
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

// 48.4201 -> "48.4201° N", -71.0526 -> "71.0526° O"
fun formatCoordinate(value: Double, positive: String, negative: String): String {
    val letter = if (value >= 0) positive else negative
    return String.format(Locale.US, "%.4f° %s", abs(value), letter)
}

// Texte du rayon
@Composable
fun ZoneRadiusText(radius: Int) {
    Text(
        text = stringResource(R.string.zone_details_radius, radius),
        style = MaterialTheme.typography.labelSmall,
        color = TealAccent
    )
}

// Petit badge : zone découverte ou pas encore
@Composable
fun ZoneVisitedBadge(visited: Boolean) {
    val color = if (visited) TealAccent else MaterialTheme.colorScheme.onSurfaceVariant

    Surface(
        shape = RoundedCornerShape(50),
        color = color.copy(alpha = 0.15f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (visited) Icons.Filled.CheckCircle else Icons.Filled.Lock,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(14.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = stringResource(
                    if (visited) R.string.zone_already_discovered
                    else R.string.zone_not_discovered
                ),
                style = MaterialTheme.typography.labelMedium,
                color = color
            )
        }
    }
}