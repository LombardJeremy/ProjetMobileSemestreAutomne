package com.grman.geofencing

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import com.grman.geofencing.geofence.CHANNEL_ID
import com.grman.geofencing.geofence.GeofenceScheduler

class GeoFencingApp : Application() {
    override fun onCreate() {
        super.onCreate()
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "Zones", NotificationManager.IMPORTANCE_HIGH)
        )
        GeofenceScheduler.schedule(this)
    }
}