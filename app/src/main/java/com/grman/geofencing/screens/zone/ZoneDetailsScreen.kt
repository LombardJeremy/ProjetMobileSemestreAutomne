package com.grman.geofencing.screens.zone

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.grman.geofencing.data.zone.NewZoneData
import com.grman.geofencing.data.zone.PhotoData
import com.grman.geofencing.data.zone.ZoneData
import com.grman.geofencing.data.zone.ZoneRepository
import com.grman.geofencing.items.zone.ZoneDetailsContent
import com.grman.geofencing.items.zone.ZoneDetailsHeader
import com.grman.geofencing.items.zone.ZoneErrorMessage
import com.grman.geofencing.ui.theme.GeoFencingTheme
import com.grman.geofencing.viewmodels.zone.ZoneDetailsViewModel
import java.time.temporal.TemporalQueries.zone

@Composable
fun ZoneDetailsScreen(
    zoneId: String,
    modifier: Modifier = Modifier,
    onBackClick: () -> Unit = {},
    viewModel: ZoneDetailsViewModel = viewModel()
    ){

    // Load zone id data from supabase & store dans le viewModel
    LaunchedEffect(zoneId) {
        viewModel.load(zoneId)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .systemBarsPadding()
            .padding(horizontal = 24.dp)
    ) {
        Spacer(Modifier.height(16.dp))

        // Header
        ZoneDetailsHeader(
            onBackClick = onBackClick
        )

        val zone = viewModel.zone

        when {
            viewModel.isLoading -> Box(
                modifier = Modifier.weight(1f).fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }

            zone != null -> ZoneDetailsContent(
                zone = zone,
                isVisited = viewModel.isVisited,
                modifier = Modifier.weight(1f)
            )

            viewModel.errorMessage != null -> {
                Spacer(Modifier.height(24.dp))
                ZoneErrorMessage(viewModel.errorMessage!!)
            }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0A171C)
@Composable
fun ZoneDetailsScreenPreview() {
    val fakeZone = ZoneData(
        id = "1",
        name = "Campus de l'UQAC",
        description = "Un point de rencontre sur le campus de l'UQAC. Une nouvelle zone à découvrir à Chicoutimi.",
        type = "Autre",
        latitude = 48.4201,
        longitude = -71.0526,
        radius = 150,
        photos = emptyList()
    )

    GeoFencingTheme {
        Column(Modifier.systemBarsPadding().padding(horizontal = 24.dp)) {
            ZoneDetailsContent(zone = fakeZone, isVisited = true)
        }
    }
}