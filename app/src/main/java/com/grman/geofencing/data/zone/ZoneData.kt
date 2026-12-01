package com.grman.geofencing.data.zone

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ZoneData(
    val id: String,
    val name: String,
    val description: String,
    val type: String,
    val latitude: Double,
    val longitude: Double,
    val radius: Int,
    val photos: List<String>,
    @SerialName("created_by") val createdBy: String? = null
)