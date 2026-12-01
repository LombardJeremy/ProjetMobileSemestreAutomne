package com.grman.geofencing.viewmodels.zone

import androidx.lifecycle.ViewModel
import com.grman.geofencing.data.zone.SupabaseZoneRepository
import com.grman.geofencing.data.zone.ZoneRepository

class ZoneDetailsViewModel(
    private val zoneRepository: ZoneRepository = SupabaseZoneRepository()
) : ViewModel() {

}