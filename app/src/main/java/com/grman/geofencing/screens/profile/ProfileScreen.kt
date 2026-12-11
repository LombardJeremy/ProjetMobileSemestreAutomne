package com.grman.geofencing.screens.profile

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.grman.geofencing.R
import com.grman.geofencing.data.auth.AuthRepository
import com.grman.geofencing.data.auth.AuthState
import com.grman.geofencing.data.visit.VisitRepository
import com.grman.geofencing.data.zone.NewZoneData
import com.grman.geofencing.data.zone.PhotoData
import com.grman.geofencing.data.zone.ZoneData
import com.grman.geofencing.data.zone.ZoneRepository
import com.grman.geofencing.items.auth.ErrorMessage
import com.grman.geofencing.items.common.AppButton
import com.grman.geofencing.items.profile.CategoryStatsCard
import com.grman.geofencing.items.profile.DiscoveredZonesCard
import com.grman.geofencing.items.profile.ProfileHeader
import com.grman.geofencing.ui.theme.GeoFencingTheme
import com.grman.geofencing.viewmodels.profile.ProfileViewModel
import kotlinx.coroutines.flow.flowOf

@Composable
fun ProfileScreen(
    modifier: Modifier = Modifier,
    viewModel: ProfileViewModel = viewModel()
) {

    // Recharge les stats à chaque arrivée sur l'onglet
    LaunchedEffect(Unit) {
        viewModel.loadStats()
    }

    Column(
        Modifier.fillMaxSize().padding(horizontal = 24.dp)
    ) {
        Spacer(Modifier.height(24.dp))

        ProfileHeader(firstName = viewModel.firstName)

        Spacer(Modifier.height(24.dp))

        DiscoveredZonesCard(
            discovered = viewModel.discoveredCount,
            total = viewModel.totalCount
        )

        Spacer(Modifier.height(16.dp))

        CategoryStatsCard(stats = viewModel.categoryStats)

        viewModel.statsError?.let {
            Spacer(Modifier.height(12.dp))
            Text(
                text = it,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }

        Spacer(Modifier.height(32.dp))

        AppButton(
            text = stringResource(R.string.log_out),
            onClick = { viewModel.signOut() },
            enabled = !viewModel.isLoading,
            loading = viewModel.isLoading
        )

        Spacer(Modifier.height(10.dp))

        ErrorMessage(viewModel.errorMessage)
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0A171C)
@Composable
fun ProfileScreenPreview() {
    val fakeAuth = object : AuthRepository {
        override val authState = flowOf(AuthState.Unauthenticated)
        override fun currentFirstName() = "Billie"
        override suspend fun signIn(email: String, password: String) {}
        override suspend fun signUp(email: String, password: String, firstName: String) {}
        override suspend fun signOut() {}
    }
    val fakeZones = object : ZoneRepository {
        override suspend fun createZone(zone: NewZoneData, photos: List<PhotoData>) {}
        override suspend fun getZones(): List<ZoneData> = emptyList()
        override suspend fun getZone(id: String): ZoneData = TODO()
    }
    val fakeVisits = object : VisitRepository {
        override suspend fun markVisited(zoneId: String): Boolean = false
        override suspend fun getVisitedZoneIds(): List<String> = emptyList()
    }

    GeoFencingTheme {
        ProfileScreen(viewModel = ProfileViewModel(fakeAuth, fakeZones, fakeVisits))
    }
}