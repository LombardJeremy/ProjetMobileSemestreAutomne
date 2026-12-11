package com.grman.geofencing.items.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.grman.geofencing.ui.theme.GrayLabel
import com.grman.geofencing.ui.theme.TealAccent
import com.grman.geofencing.viewmodels.profile.CategoryStat
import androidx.compose.ui.res.stringResource
import com.grman.geofencing.R

// Avatar (initiale du prénom) + prénom
@Composable
fun ProfileHeader(firstName: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .background(TealAccent.copy(alpha = 0.18f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = firstName.firstOrNull()?.uppercase() ?: "?",
                style = MaterialTheme.typography.headlineSmall,
                color = TealAccent
            )
        }

        Spacer(Modifier.width(16.dp))

        Column {
            Text(
                text = firstName.ifBlank {
                    stringResource(R.string.profile_explorer)
                },
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
        }
    }
}

// Grande carte : nombre de zones découvertes sur le total + barre de progression
@Composable
fun DiscoveredZonesCard(discovered: Int, total: Int) {
    val progress = if (total > 0) discovered.toFloat() / total else 0f

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(18.dp))
            .padding(16.dp)
    ) {
        Text(
            text = stringResource(R.string.profile_zones_discovered),
            style = MaterialTheme.typography.labelSmall,
            color = GrayLabel
        )
        Spacer(Modifier.height(6.dp))

        // Text X/X
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = "$discovered",
                style = MaterialTheme.typography.displaySmall,
                color = TealAccent
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = "/ $total",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 4.dp)
            )
        }

        Spacer(Modifier.height(12.dp))

        // Slider
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(50)),
            color = TealAccent,
            trackColor = MaterialTheme.colorScheme.surfaceVariant
        )
    }
}

// Une ligne par catégorie : emoji, nom, compteur et barre à la couleur du type
@Composable
fun CategoryStatsCard(stats: List<CategoryStat>) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(18.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = stringResource(R.string.profile_by_category),
            style = MaterialTheme.typography.labelSmall,
            color = GrayLabel
        )

        stats.forEach { stat ->
            val color = Color(stat.style.color) // Int Android -> Color Compose
            val progress = if (stat.total > 0) stat.discovered.toFloat() / stat.total else 0f

            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Emoji
                    Text(text = stat.style.emoji, style = MaterialTheme.typography.titleMedium)

                    Spacer(Modifier.width(8.dp))

                    // Type de stat
                    Text(
                        text = stringResource(stat.style.typeResId),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )

                    // X/X (couleur du type)
                    Text(
                        text = "${stat.discovered} / ${stat.total}",
                        style = MaterialTheme.typography.labelMedium,
                        color = color
                    )
                }

                Spacer(Modifier.height(8.dp))

                // Slider (couleur du type)
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(50)),
                    color = color,
                    trackColor = color.copy(alpha = 0.15f)
                )
            }
        }
    }
}