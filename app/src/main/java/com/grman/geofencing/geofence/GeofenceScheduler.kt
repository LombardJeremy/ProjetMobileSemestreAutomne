package com.grman.geofencing.geofence

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import java.util.concurrent.TimeUnit

object GeofenceScheduler {
    private val net = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

    private fun request(force: Boolean) = OneTimeWorkRequestBuilder<GeofenceSyncWorker>()
        .setConstraints(net).setInputData(workDataOf("force" to force)).build()

    fun schedule(context: Context) {
        val wm = WorkManager.getInstance(context)
        wm.enqueueUniquePeriodicWork(
            "geofence-periodic", ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<GeofenceSyncWorker>(6, TimeUnit.HOURS)
                .setConstraints(net).setInputData(workDataOf("force" to true)).build()
        )
        wm.enqueueUniqueWork("geofence-now", ExistingWorkPolicy.KEEP, request(force = false))
    }

    fun forceNow(context: Context) {
        WorkManager.getInstance(context)
            .enqueueUniqueWork("geofence-boot", ExistingWorkPolicy.REPLACE, request(force = true))
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        GeofenceScheduler.forceNow(context.applicationContext)
    }
}