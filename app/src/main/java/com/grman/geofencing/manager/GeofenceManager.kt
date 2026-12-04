package com.grman.geofencing.manager

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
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
}