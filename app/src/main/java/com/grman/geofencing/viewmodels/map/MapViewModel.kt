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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MapViewModel(
    private val zoneRepository: ZoneRepository = SupabaseZoneRepository(),
    private val visitRepository: VisitRepository = SupabaseVisitRepository()
) : ViewModel() {

    var zones by mutableStateOf<List<ZoneData>>(emptyList())
        private set

    var visitedIds by mutableStateOf<Set<String>>(emptySet())
        private set

    init {
        loadZones()

        // Découverte en direct pendant que la carte est ouverte
        viewModelScope.launch {
            VisitEvents.visited.collect { visitedIds = visitedIds + it }
        }
    }

    fun loadZones() {
        viewModelScope.launch {

            // Get zones
            try {
                zones = zoneRepository.getZones()
                Log.d("MapViewModel", "Zones chargées : ${zones.size}")
            } catch (e: Exception) {
                Log.e("MapViewModel", "Erreur chargement zones", e)
            }

            // Get visited ids
            try {
                visitedIds = visitRepository.getVisitedZoneIds().toSet()
            } catch (e: Exception) {
                Log.e("MapViewModel", "Erreur chargement visites", e)
            }
        }
    }
}