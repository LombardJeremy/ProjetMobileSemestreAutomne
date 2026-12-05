package com.grman.geofencing.data.zone

// Pas besoin de toutes les données parce que recup par supabase (user, time)
data class NewZoneData(
    val name: String,
    val description: String,
    val type: String,
    val latitude: Double,
    val longitude: Double,
    val radius: Int
)