package com.grman.geofencing.geofence

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingEvent
import java.util.concurrent.TimeUnit

// Appelé par Android quand l'utilisateur entre dans un geofence
class GeofenceReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val event = GeofencingEvent.fromIntent(intent)
        Log.d(TAG, "onReceive event=$event error=${event?.errorCode} transition=${event?.geofenceTransition} ids=${event?.triggeringGeofences?.map { it.requestId }}")
        event ?: return

        if (event.hasError()) {
            Log.e(TAG, "Erreur geofence code=${event.errorCode}")
            return
        }

        if (event.geofenceTransition != Geofence.GEOFENCE_TRANSITION_ENTER)
            return

        val app = context.applicationContext
        val names = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val notified = app.getSharedPreferences(NOTIFIED_PREFS, Context.MODE_PRIVATE)

        event.triggeringGeofences.orEmpty().forEach { geofence ->
            Log.d(TAG, "ENTER ${geofence.requestId}")
            enqueueVisit(context.applicationContext, geofence.requestId)
        }
    }

    // Envoie la visite à Supabase dès que le réseau est là (réessai automatique)
    private fun enqueueVisit(context: Context, zoneId: String) {
        val request = OneTimeWorkRequestBuilder<MarkVisitedWorker>()
            .setInputData(workDataOf("zoneId" to zoneId))
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .build()

        // KEEP : si une tâche pour cette zone existe déjà, on n'en crée pas une deuxième
        WorkManager.getInstance(context).enqueueUniqueWork("visit-$zoneId", ExistingWorkPolicy.KEEP, request)
    }
}