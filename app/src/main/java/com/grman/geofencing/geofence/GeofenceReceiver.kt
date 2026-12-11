package com.grman.geofencing.geofence

import android.Manifest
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
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingEvent
import com.grman.geofencing.MainActivity
import com.grman.geofencing.data.visit.SupabaseVisitRepository
import com.grman.geofencing.supabase
import io.github.jan.supabase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

// Appelé par Android quand l'utilisateur entre dans un geofence
class GeofenceReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val event = GeofencingEvent.fromIntent(intent) ?: return

        if (event.hasError()) {
            Log.e(TAG, "Erreur geofence code=${event.errorCode}")
            return
        }

        if (event.geofenceTransition != Geofence.GEOFENCE_TRANSITION_ENTER)
            return

        val app = context.applicationContext
        val names = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val notified = app.getSharedPreferences(VISITED_PREFS, Context.MODE_PRIVATE)

        event.triggeringGeofences.orEmpty().forEach { geofence ->
            val zoneId = geofence.requestId
            Log.d(TAG, "ENTER $zoneId")

            enqueueVisit(app, zoneId)

            // Notification immédiate (même hors ligne), une seule fois par zone
            if (!notified.getBoolean(zoneId, false)) {
                notified.edit().putBoolean(zoneId, true).apply()
                GeofenceNotifier.show(app, zoneId.hashCode(), names.getString(zoneId, "Zone") ?: "Zone")
            }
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