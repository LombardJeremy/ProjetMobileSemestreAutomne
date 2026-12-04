package com.grman.geofencing.data.zone

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.grman.geofencing.data.visit.VisitData
import com.grman.geofencing.supabase
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.storage.storage
import io.ktor.http.ContentType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.UUID

class SupabaseZoneRepository : ZoneRepository {

    override suspend fun createZone(zone: NewZoneData, photos: List<PhotoData>) {

        val userId = supabase.auth.currentUserOrNull()?.id ?: error("Non connecté") // get user connecté
        val zoneId = UUID.randomUUID().toString() // random id de la zone
        val bucket = supabase.storage.from("photo") // genre storage (ou mettre les photos)

        // Upload des photos au storage
        val urls = photos.mapIndexed { i, photo ->
            val ext = when (photo.mimeType) { // soit png, webp, ou jpg pour le type
                "image/png" -> "png"
                "image/webp" -> "webp"
                else -> "jpg"
            }
            val path = "$userId/$zoneId/$i.$ext" // path custom pour la retrouver dans le storage apres
            bucket.upload(path, photo.bytes) { // upload des photos dans le storage
                upsert = false // echoue si déjà present dans le stockage
                contentType = ContentType.parse(photo.mimeType) // indique à supabase le type de fichier
            }
            bucket.publicUrl(path) // calcule l'URL d'accès direct au fichier
        }

        // Insert dans la table zones des données
        supabase.from("zones").insert(
            ZoneData(
                id = zoneId,
                name = zone.name,
                description = zone.description,
                type = zone.type,
                latitude = zone.latitude,
                longitude = zone.longitude,
                radius = zone.radius,
                photos = urls, // recup plus haut
                createdBy = userId
            )
        )

        // Zone crée par l'user donc déjà visitée par lui
        supabase.from("zone_visits").insert(VisitData(zoneId))
    }

    override suspend fun getZones(): List<ZoneData> {
        return supabase.from("zones").select().decodeList<ZoneData>();
    }

    override suspend fun getZone(id: String): ZoneData {
        return supabase.from("zones")
            .select { filter { eq("id", id) } }
            .decodeSingle<ZoneData>()
    }
}