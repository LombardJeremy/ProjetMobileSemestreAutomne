package com.grman.geofencing.viewmodels.zone

import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.grman.geofencing.data.zone.NewZoneData
import com.grman.geofencing.data.zone.PhotoData
import com.grman.geofencing.data.zone.SupabaseZoneRepository
import com.grman.geofencing.data.zone.ZoneRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class CreateZoneViewModel(
    private val zoneRepository: ZoneRepository = SupabaseZoneRepository()
) : ViewModel() {

    // Emplacement
    var locationName by mutableStateOf("Campus de l'UQAC")

    var latitude by mutableStateOf("48.4201")

    var longitude by mutableStateOf("-71.0526")

    var radius by mutableIntStateOf(150)

    // Informations de la zone
    var selectedType by mutableStateOf("Autre")

    var zoneName by mutableStateOf("Campus de l'UQAC")

    var description by mutableStateOf(
        "Un point de rencontre sur le campus de l'UQAC. " +
                "Une nouvelle zone à découvrir à Chicoutimi.")

    var descriptionMaxLength by mutableIntStateOf(500)

    // Photos
    val maxPhotos = 3
    val photoUris = mutableStateListOf<Uri>()
    val remainingPhotos: Int get() = maxPhotos - photoUris.size

    fun addPhotos(uris: List<Uri>) {
        val remaining = maxPhotos - photoUris.size
        val newUris = uris.filter { it !in photoUris } // Pas de doublons

        photoUris.addAll(newUris.take(remaining)) // nbr max photos

        errorMessage = if (newUris.size > remaining) {
            "Maximum $maxPhotos photos : certaines n'ont pas été ajoutées."
        } else null
    }

    fun removePhoto(uri: Uri) {
        photoUris.remove(uri)
    }

    // Autres
    var isLoading by mutableStateOf(false)

    var errorMessage by mutableStateOf<String?>(null)

    // Type
    fun updateType(type: String) {
        selectedType = type
    }

    // Nom
    fun updateName(name: String) {
        zoneName = name
        errorMessage = null
    }

    // Description
    fun updateDescription(value: String) {
        if (value.length <= descriptionMaxLength) {
            description = value
        }
        // todo: else -> error ? à voir
    }

    // Publish
    fun publish(
        readPhoto: (Uri) -> PhotoData, // fonction qui sait lire un Uri en PhotoData
        onSuccess: () -> Unit
    ) {
        if (isLoading) return

        // Check local des données
        if (zoneName.isBlank()) { errorMessage = "Le nom de la zone est obligatoire."; return }
        if (description.isBlank()) { errorMessage = "La description est obligatoire."; return }

        val lat = latitude.toDoubleOrNull()
        val lng = longitude.toDoubleOrNull()
        if (lat == null || lng == null) { errorMessage = "Emplacement invalide."; return }

        isLoading = true
        errorMessage = null

        viewModelScope.launch {
            try {
                val photos = withContext(Dispatchers.IO) { photoUris.map(readPhoto) } // get list de photo data, IO pour pas bloquer

                // Upload photos + insert dans la zones table
                zoneRepository.createZone(
                    NewZoneData(
                        zoneName.trim(),
                        description.trim(),
                        selectedType,
                        lat,
                        lng,
                        radius
                    ),
                    photos
                )
                onSuccess()
            } catch (e: Exception) {
                errorMessage = e.message ?: "Erreur lors de la publication"
            } finally {
                isLoading = false
            }
        }
    }
}