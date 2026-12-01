package com.grman.geofencing.data.zone

interface ZoneRepository {
    suspend fun createZone(zone: NewZoneData, photos: List<PhotoData>)
}