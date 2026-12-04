package com.grman.geofencing.data.visit

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class VisitData(
    @SerialName("zone_id") val zoneId: String
)
