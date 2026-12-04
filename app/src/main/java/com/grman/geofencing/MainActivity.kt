package com.grman.geofencing

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.grman.geofencing.data.auth.AuthRepository
import com.grman.geofencing.data.auth.AuthState
import com.grman.geofencing.data.zone.SupabaseZoneRepository
import com.grman.geofencing.nav.AppRoot
import com.grman.geofencing.ui.theme.GeoFencingTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.grman.geofencing.data.zone.ZoneData
import com.grman.geofencing.screens.zone.ZoneDetailsScreen
import com.grman.geofencing.ui.theme.AppBackground
import com.grman.geofencing.viewmodels.app.AppViewModel
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.flow.flowOf
import io.github.jan.supabase.storage.Storage


// Supabase
val supabase = createSupabaseClient(
    supabaseUrl = BuildConfig.SUPABASE_URL,
    supabaseKey = BuildConfig.SUPABASE_PUBLISHABLE_KEY
) {
    install(Postgrest)
    install(Auth)
    install(Storage)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            GeoFencingTheme {
                AppRoot()
                //ZonesListTest();
                //ZoneDetailsTest();
            }
        }
    }
}

@Composable
fun ZonesListTest() {
    var zones by remember { mutableStateOf<List<ZoneData>>(listOf()) }
    var error by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            try {
                zones = supabase.from("zones")
                    .select().decodeList<ZoneData>()
            } catch (e: Exception) {
                error = e.message
            }
        }
    }
    if (error != null) {
        Text(
            "Error loading zones: $error",
            modifier = Modifier.padding(8.dp),
        )
        return
    }
    LazyColumn {
        items(
            zones,
            key = { zone -> zone.id },
        ) { zone ->
            Text(
                zone.name,
                modifier = Modifier.padding(8.dp),
            )
        }
    }
}

@Composable
fun ZoneDetailsTest() {
    var firstZoneId by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        try {
            firstZoneId = SupabaseZoneRepository().getZones().firstOrNull()?.id
                ?: run { error = "Aucune zone dans la table"; null }
        } catch (e: Exception) {
            error = e.message
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AppBackground)
    ) {
        when {
            firstZoneId != null -> ZoneDetailsScreen(zoneId = firstZoneId!!)
            error != null -> Text(
                "Erreur : $error",
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(24.dp)
            )
            else -> CircularProgressIndicator(Modifier.align(Alignment.Center))
        }
    }
}


@Preview(showBackground = true, showSystemUi = true)
@Composable
fun MainActivityPreview() {
    val fakeRepo = object : AuthRepository {
        override val authState = flowOf(AuthState.Unauthenticated)
        override fun currentFirstName() = "Billie"

        override suspend fun signIn(email: String, password: String) {}
        override suspend fun signUp(email: String, password: String, firstName: String) {}
        override suspend fun signOut() {}
    }

    GeoFencingTheme {
        AppRoot(viewModel = AppViewModel(fakeRepo))
    }
}