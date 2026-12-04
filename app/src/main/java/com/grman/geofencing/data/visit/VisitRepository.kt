package com.grman.geofencing.data.visit

import kotlinx.coroutines.flow.MutableSharedFlow

// singleton accessible partout
// prévient la carte (si ouverte) qu'une zone vient d'être découverte
object VisitEvents {
    val visited = MutableSharedFlow<String>(extraBufferCapacity = 8)
}

interface VisitRepository
{
    suspend fun markVisited(zoneId : String) : Boolean // true si c la 1ere visite (utile pour notif)
    suspend fun getVisitedZoneIds() : List<String>
}