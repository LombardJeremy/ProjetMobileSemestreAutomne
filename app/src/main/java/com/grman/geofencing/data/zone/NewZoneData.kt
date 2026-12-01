package com.grman.geofencing.data.zone

data class NewZoneData(
    val name: String,
    val description: String,
    val type: String,
    val latitude: Double,
    val longitude: Double,
    val radius: Int
)