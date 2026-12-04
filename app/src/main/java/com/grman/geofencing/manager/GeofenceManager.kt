package com.grman.geofencing.manager

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingEvent
import com.google.android.gms.location.GeofencingRequest
import com.google.android.gms.location.LocationServices
import com.grman.geofencing.MainActivity
import com.grman.geofencing.data.zone.ZoneData
import com.grman.geofencing.screens.map.GeofenceReceiver

private const val TAG = "GEOFENCE"
private const val PREFS = "geofence_names"
private const val CHANNEL_ID = "zones"

object GeofenceManager {
    private fun pendingIntent(context: Context): PendingIntent =
        PendingIntent.getBroadcast(
            context.applicationContext, 0,
            Intent(context.applicationContext, GeofenceReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        )
    @SuppressLint("MissingPermission")
    fun register(context: Context, zones: List<ZoneData>) {
        if (zones.isEmpty()) return
        val app = context.applicationContext
        val client = LocationServices.getGeofencingClient(app)
        val pi = pendingIntent(app)

        // Limite Android : 100 geofences par app
        val limited = zones.take(100)

        // Le receiver ne reçoit que l'id : on garde id -> nom pour la notification
        app.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().apply {
            clear()
            limited.forEach { putString(it.id, it.name) }
        }.apply()

        val geofences = limited.map { z ->
            Geofence.Builder()
                .setRequestId(z.id)
                .setCircularRegion(z.latitude, z.longitude, z.radius.toFloat().coerceAtLeast(100f))
                .setExpirationDuration(Geofence.NEVER_EXPIRE)
                .setTransitionTypes(Geofence.GEOFENCE_TRANSITION_ENTER)
                .build()
        }
        val request = GeofencingRequest.Builder()
            .setInitialTrigger(GeofencingRequest.INITIAL_TRIGGER_ENTER) // notifie aussi si on est déjà dedans
            .addGeofences(geofences)
            .build()

        // On retire les anciens puis on réenregistre la liste à jour
        client.removeGeofences(pi).addOnCompleteListener {
            client.addGeofences(request, pi)
                .addOnSuccessListener { Log.d(TAG, "${geofences.size} zone(s) enregistrée(s)") }
                .addOnFailureListener { Log.e(TAG, "Échec addGeofences", it) }
        }
    }
}

class GeofenceReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val event = GeofencingEvent.fromIntent(intent) ?: return
        if (event.hasError()) {
            Log.e(TAG, "Erreur geofence code=${event.errorCode}")
            return
        }
        if (event.geofenceTransition != Geofence.GEOFENCE_TRANSITION_ENTER) return

        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        event.triggeringGeofences?.forEach { g ->
            val name = prefs.getString(g.requestId, "Zone") ?: "Zone"
            Log.d(TAG, "ENTRÉE dans $name")
            showNotification(context, g.requestId.hashCode(), name)
        }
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