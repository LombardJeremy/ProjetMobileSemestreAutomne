package com.grman.geofencing.data.visit

import com.grman.geofencing.supabase
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Columns

class SupabaseVisitRepository : VisitRepository {

    override suspend fun markVisited(zoneId : String) {
        try {
            supabase.from("zone_visits").insert(VisitData(zoneId)) // user_id rempli par auth.uid()
        } catch (e : Exception)
        {
            // Doublon de dejà visitée, osef
        }

        VisitEvents.visited.tryEmit(zoneId); // message pour dire qu'elle vient d'etre decouverte et que la map se mette à jour
    }

    override suspend fun getVisitedZoneIds() : List<String> =
        supabase.from("zone_visits")
            .select(Columns.list("zone_id"))
            .decodeList<VisitData>()
            .map { it.zoneId }
}