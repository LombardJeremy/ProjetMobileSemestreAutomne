package com.grman.geofencing.geofence

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingEvent
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.grman.geofencing.MainActivity
import com.grman.geofencing.data.visit.SupabaseVisitRepository
import com.grman.geofencing.supabase
import io.github.jan.supabase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

class GeofenceReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val event = GeofencingEvent.fromIntent(intent) ?: return

        if (event.hasError()) {
            Log.e(TAG, "Erreur geofence code=${event.errorCode}")
            return
        }

        if (event.geofenceTransition != Geofence.GEOFENCE_TRANSITION_ENTER) return

        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val zones = event.triggeringGeofences.orEmpty()

        // Enregistrer les visites (sans que le systeme tue le receiver -> async)
        val pending = goAsync()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                supabase.auth.awaitInitialization() // session chargée depuis le stockage (surtout si app pas lancée)
                val repo = SupabaseVisitRepository()
                val here = currentLocation(context)   // position fraîche et précise

                zones.forEach { g ->
                    val lat = prefs.getString("${g.requestId}.lat", null)?.toDoubleOrNull()
                    val lng = prefs.getString("${g.requestId}.lng", null)?.toDoubleOrNull()
                    val radius = prefs.getInt("${g.requestId}.r", 0)

                    // Position inconnue ou pas vraiment dans la zone -> on ignore
                    if (here == null || lat == null || lng == null) return@forEach
                    val d = FloatArray(1)
                    Location.distanceBetween(here.latitude, here.longitude, lat, lng, d)
                    if (d[0] > radius) {
                        Log.d(TAG, "Faux positif : ${d[0]} m > $radius m")
                        return@forEach
                    }

                    val isNew = repo.markVisited(g.requestId) // marquer zone comme visitée dans supabase
                    if (isNew) {
                        val name = prefs.getString(g.requestId, "Zone") ?: "Zone"
                        showNotification(context, g.requestId.hashCode(), name) // Notif si 1ere visite seulement
                    }
                }
            } finally {
                pending.finish()
            }
        }

        // Limite de la coroutine : hors-ligne -> on peut pas recup le isNew de mark visited donc pas de notif
        // visite enregistrée et notifiée à la prochaine entrée avec du réseau
    }

    private fun showNotification(context: Context, id: Int, zoneName: String) {
        val nm = context.getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "Zones", NotificationManager.IMPORTANCE_HIGH)
            )
        }
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) return

        val open = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val notif = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_map)
            .setContentTitle("Zone à proximité")
            .setContentText("Tu viens d'entrer dans « $zoneName »")
            .setContentIntent(open)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
        NotificationManagerCompat.from(context).notify(id, notif)
    }
}

@SuppressLint("MissingPermission")
private suspend fun currentLocation(context: Context): Location? =
    withTimeoutOrNull(6_000) {
        LocationServices.getFusedLocationProviderClient(context)
            .getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
            .await()
    }