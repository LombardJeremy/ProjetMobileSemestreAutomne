package com.grman.geofencing.viewmodels.zone

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.grman.geofencing.data.zone.SupabaseZoneRepository
import com.grman.geofencing.data.zone.ZoneData
import com.grman.geofencing.data.zone.ZoneRepository
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException

class ZoneDetailsViewModel(
    private val zoneRepository: ZoneRepository = SupabaseZoneRepository()
) : ViewModel() {

    var zone by mutableStateOf<ZoneData?>(null)
    var isLoading by mutableStateOf(false)
    var errorMessage by mutableStateOf<String?>(null)

    fun load(zoneId: String) {
        if (zone?.id == zoneId) return // déjà chargée (rotation, retour arrière)

        isLoading = true
        errorMessage = null

        viewModelScope.launch {
            try {
                zone = zoneRepository.getZone(zoneId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                errorMessage = "Impossible de charger cette zone."
            } finally {
                isLoading = false
            }
        }
    }
}