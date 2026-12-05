package com.grman.geofencing.viewmodels.profile

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.grman.geofencing.data.auth.AuthRepository
import com.grman.geofencing.data.auth.SupabaseAuthRepository
import com.grman.geofencing.data.visit.SupabaseVisitRepository
import com.grman.geofencing.data.visit.VisitRepository
import com.grman.geofencing.data.zone.SupabaseZoneRepository
import com.grman.geofencing.data.zone.ZoneRepository
import com.grman.geofencing.data.zone.ZoneTypeStyleData
import com.grman.geofencing.data.zone.defaultZoneTypeStyle
import com.grman.geofencing.data.zone.zoneTypeStyles
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException

// Stat d'une catégorie : découvertes / total
data class CategoryStat(
    val style: ZoneTypeStyleData,
    val discovered: Int,
    val total: Int
)

class ProfileViewModel(
    private val authRepository: AuthRepository = SupabaseAuthRepository(),
    private val zoneRepository: ZoneRepository = SupabaseZoneRepository(),
    private val visitRepository: VisitRepository = SupabaseVisitRepository()
) : ViewModel() {

    val firstName: String = authRepository.currentFirstName().orEmpty()

    var isLoading by mutableStateOf(false)
    var errorMessage by mutableStateOf<String?>(null)

    // Stats
    var discoveredCount by mutableIntStateOf(0)
    var totalCount by mutableIntStateOf(0)
    var categoryStats by mutableStateOf<List<CategoryStat>>(emptyList())
    var statsError by mutableStateOf<String?>(null)

    fun loadStats() {
        viewModelScope.launch {
            try {
                // Get zones et celles visitées par tous
                val zones = zoneRepository.getZones()
                val visited = visitRepository.getVisitedZoneIds().toSet()

                // Un type inconnu est compté dans "Autre", comme sur la carte
                val knownTypes = zoneTypeStyles.map { it.type }.toSet()
                fun categoryOf(type: String) =
                    if (type in knownTypes) type else defaultZoneTypeStyle.type

                // Setup chaque stat de category de zone
                categoryStats = zoneTypeStyles.map { style ->
                    val inCategory = zones.filter { categoryOf(it.type) == style.type }
                    CategoryStat(
                        style = style,
                        discovered = inCategory.count { it.id in visited },
                        total = inCategory.size
                    )
                }
                totalCount = zones.size
                discoveredCount = zones.count { it.id in visited }
                statsError = null
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                statsError = "Impossible de charger les statistiques."
            }
        }
    }

    fun signOut() {
        isLoading = true
        errorMessage = null

        viewModelScope.launch {
            try {
                authRepository.signOut()
            } catch (e: Exception) {
                errorMessage = "Erreur lors de la déconnexion"
            } finally {
                isLoading = false
            }
        }
    }
}