package com.grman.geofencing.screens.zone

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.grman.geofencing.data.zone.NewZoneData
import com.grman.geofencing.data.zone.PhotoData
import com.grman.geofencing.data.zone.ZoneData
import com.grman.geofencing.data.zone.ZoneRepository
import com.grman.geofencing.items.zone.ZoneDetailsHeader
import com.grman.geofencing.ui.theme.GeoFencingTheme
import com.grman.geofencing.viewmodels.zone.ZoneDetailsViewModel

@Composable
fun ZoneDetailsScreen(
    modifier: Modifier = Modifier,
    onBackClick: () -> Unit = {},
    viewModel: ZoneDetailsViewModel = viewModel()
    ){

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

        // photos

        // row avec type

        // titre

        // description

        // box avec latitude et longitude

        // texte avec marqué rayon

    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0A171C)
@Composable
fun ZoneDetailsScreenPreview() {
    val fakeRepo = object : ZoneRepository {
        override suspend fun createZone(zone: NewZoneData, photos: List<PhotoData>) {}
        override suspend fun getZones() : List<ZoneData> {
            return TODO("Provide the return value")
        }
    }


    GeoFencingTheme {
        ZoneDetailsScreen(viewModel = ZoneDetailsViewModel(fakeRepo))
    }
}