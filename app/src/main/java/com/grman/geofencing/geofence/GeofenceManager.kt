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

public const val TAG = "GEOFENCE"
public const val PREFS = "geofence_names"
public const val CHANNEL_ID = "zones"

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
            limited.forEach {
                putString(it.id, it.name)
                putString("${it.id}.lat", it.latitude.toString())
                putString("${it.id}.lng", it.longitude.toString())
                putInt("${it.id}.r", it.radius)
            }
        }.apply()

        val geofences = limited.map { z ->
            Geofence.Builder()
                .setRequestId(z.id)
                .setCircularRegion(z.latitude, z.longitude, z.radius.toFloat().coerceAtLeast(25f))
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