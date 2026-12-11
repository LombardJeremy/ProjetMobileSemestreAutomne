package com.grman.geofencing.viewmodels.map

import android.net.Uri
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.grman.geofencing.data.visit.SupabaseVisitRepository
import com.grman.geofencing.data.visit.VisitEvents
import com.grman.geofencing.data.visit.VisitRepository
import com.grman.geofencing.data.zone.NewZoneData
import com.grman.geofencing.data.zone.PhotoData
import com.grman.geofencing.data.zone.SupabaseZoneRepository
import com.grman.geofencing.data.zone.ZoneData
import com.grman.geofencing.data.zone.ZoneRepository
import com.grman.geofencing.geofence.TAG
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MapViewModel(
    private val zoneRepository: ZoneRepository = SupabaseZoneRepository(),
    private val visitRepository: VisitRepository = SupabaseVisitRepository()
) : ViewModel() {

    // Toutes les zones (lecture seule depuis l'UI)
    var zones by mutableStateOf<List<ZoneData>>(emptyList())
        private set

    // Ids des zones que l'utilisateur a découvertes
    var visitedIds by mutableStateOf<Set<String>>(emptySet())
        private set

    init {
        loadZones()

        // Découverte en direct : ajoute l'id émis par markVisited
        viewModelScope.launch {
            VisitEvents.visited.collect { visitedIds = visitedIds + it }
        }
    }

    fun loadZones() {
        viewModelScope.launch {

            // utilisation de runCatching pour attraper aussi CancellationException

            // Get zones
            runCatching { zoneRepository.getZones() }
                .onSuccess { zones = it }
                .onFailure { Log.e(TAG, "Erreur chargement zones", it) }

            // Get visited ids
            runCatching { visitRepository.getVisitedZoneIds().toSet() }
                .onSuccess { visitedIds = visitedIds + it } // fusion : n'écrase pas une découverte en direct
                .onFailure { Log.e(TAG, "Erreur chargement visites", it) }
        }
    }
}