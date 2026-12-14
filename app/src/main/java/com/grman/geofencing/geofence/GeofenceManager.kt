package com.grman.geofencing.geofence

import android.Manifest
import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingRequest
import com.google.android.gms.location.LocationServices
import com.grman.geofencing.data.zone.ZoneData

object GeofenceManager {
    private const val STATE_PREFS = "geofence_state"
    private const val SIG_VERSION = 2
    private const val MIN_RADIUS = 100f

    private fun pendingIntent(context: Context): PendingIntent =
        PendingIntent.getBroadcast(
            context.applicationContext, 0,
            Intent(context.applicationContext, GeofenceReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        )

    @SuppressLint("MissingPermission")
    fun register(context: Context, zones: List<ZoneData>, force: Boolean = false) {
        val app = context.applicationContext

        if (ContextCompat.checkSelfPermission(app, Manifest.permission.ACCESS_FINE_LOCATION)
            != PackageManager.PERMISSION_GRANTED) return

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
            ContextCompat.checkSelfPermission(
                app,
                Manifest.permission.ACCESS_BACKGROUND_LOCATION
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            Log.w(TAG, "Permission localisation arrière-plan refusée")
            return
        }

        val client = LocationServices.getGeofencingClient(app)
        val pi = pendingIntent(app)
        val state = app.getSharedPreferences(STATE_PREFS, Context.MODE_PRIVATE)

        // Limite Android : 100 geofences par app
        val limited = zones.sortedBy { it.id }.take(100)

        if (limited.isEmpty()) { // toutes les zones supprimées
            client.removeGeofences(pi)
            state.edit().remove("sig").apply()
            return
        }

        app.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().apply {
            clear()
            limited.forEach { putString(it.id, it.name) }
        }.apply()

        // Signature basée sur le rayon réellement utilisé + une version de la logique
        val sig = limited.joinToString("|") {
            "${it.id},${it.latitude},${it.longitude},${it.radius.toFloat().coerceAtLeast(MIN_RADIUS)}"
        }.plus("|v$SIG_VERSION").hashCode().toString()

        if (!force && state.getString("sig", null) == sig) return

        val geofences = limited.map { z ->
            Geofence.Builder()
                .setRequestId(z.id)
                .setCircularRegion(z.latitude, z.longitude, z.radius.toFloat().coerceAtLeast(MIN_RADIUS))
                .setExpirationDuration(Geofence.NEVER_EXPIRE)
                .setTransitionTypes(Geofence.GEOFENCE_TRANSITION_ENTER)
                .build()
        }
        val request = GeofencingRequest.Builder()
            .setInitialTrigger(GeofencingRequest.INITIAL_TRIGGER_ENTER)
            .addGeofences(geofences)
            .build()

        client.removeGeofences(pi).addOnCompleteListener {
            client.addGeofences(request, pi)
                .addOnSuccessListener {
                    state.edit().putString("sig", sig).apply()
                    Log.d(TAG, "${geofences.size} zone(s) enregistrée(s)")
                }
                .addOnFailureListener {
                    state.edit().remove("sig").apply()
                    Log.e(TAG, "Échec addGeofences", it)
                }
        }
    }
}