package com.grman.geofencing.data.visit

import android.util.Log
import com.grman.geofencing.supabase
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Columns

class SupabaseVisitRepository : VisitRepository {

    override suspend fun markVisited(zoneId : String) : Boolean {
        val isNew = try {
            supabase.from("zone_visits").insert(VisitData(zoneId)) // user_id rempli par auth.uid()
            true // 1ere visite
        } catch (e : Exception) {
            val duplicate = e.message?.let {
                it.contains("23505") || it.contains("duplicate", ignoreCase = true) // 23505 code erreur de doublon
            } == true

            if (!duplicate) {
                Log.e("VisitRepository", "Échec markVisited", e)
                throw e
            }
            false
        }

        VisitEvents.visited.tryEmit(zoneId); // message pour dire qu'elle vient d'etre decouverte et que la map se mette à jour
        return isNew
    }

    override suspend fun getVisitedZoneIds() : List<String> =
        supabase.from("zone_visits")
            .select(Columns.list("zone_id"))
            .decodeList<VisitData>()
            .map { it.zoneId }
}