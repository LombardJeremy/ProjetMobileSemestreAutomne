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

const val VISITED_PREFS = "visited_local"
class GeofenceReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val event = GeofencingEvent.fromIntent(intent) ?: return

        if (event.hasError()) {
            Log.e(TAG, "Erreur geofence code=${event.errorCode}")
            return
        }

        if (event.geofenceTransition != Geofence.GEOFENCE_TRANSITION_ENTER) return


        val app = context.applicationContext
        val names = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val visited = app.getSharedPreferences(VISITED_PREFS, Context.MODE_PRIVATE)
        val wm = WorkManager.getInstance(app)

        event.triggeringGeofences.orEmpty().forEach { g ->
            val id = g.requestId
            Log.d(TAG, "ENTER $id")

            // Visite envoyée à Supabase des que le réseau est la (retry automatique)
            wm.enqueueUniqueWork(
                "visit-$id", ExistingWorkPolicy.KEEP,
                OneTimeWorkRequestBuilder<MarkVisitedWorker>()
                    .setInputData(workDataOf("zoneId" to id))
                    .setConstraints(
                        Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED).build())
                    .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
                    .build()
            )

            // notif hors réseau
            if (!visited.getBoolean(id, false)) {
                visited.edit().putBoolean(id, true).apply()
                showNotification(app, id.hashCode(), names.getString(id, "Zone") ?: "Zone")
            }
        }
    }

    private fun showNotification(context: Context, id: Int, zoneName: String) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) { Log.w(TAG, "POST_NOTIFICATIONS refusée"); return }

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