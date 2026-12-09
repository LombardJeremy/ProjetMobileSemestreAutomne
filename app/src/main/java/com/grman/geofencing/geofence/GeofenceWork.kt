package com.grman.geofencing.geofence

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.grman.geofencing.data.visit.SupabaseVisitRepository
import com.grman.geofencing.data.zone.SupabaseZoneRepository
import com.grman.geofencing.supabase
import io.github.jan.supabase.auth.auth
import java.util.concurrent.TimeUnit

class MarkVisitedWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        val id = inputData.getString("zoneId") ?: return Result.failure()
        return try {
            runCatching { supabase.auth.awaitInitialization() }
            if (supabase.auth.currentSessionOrNull() == null) return Result.failure() // pas connecté
            SupabaseVisitRepository().markVisited(id)
            applicationContext.getSharedPreferences(VISITED_PREFS, Context.MODE_PRIVATE)
                .edit().putBoolean(id, true).apply()
            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }
}

class GeofenceSyncWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        return try {
            runCatching { supabase.auth.awaitInitialization() }
            if (supabase.auth.currentSessionOrNull() == null) return Result.success()

            val visitedIds = SupabaseVisitRepository().getVisitedZoneIds()
            applicationContext.getSharedPreferences(VISITED_PREFS, Context.MODE_PRIVATE).edit().apply {
                visitedIds.forEach { putBoolean(it, true) }
            }.apply()

            val zones = SupabaseZoneRepository().getZones()
            GeofenceManager.register(
                applicationContext,
                zones,
                force = inputData.getBoolean("force", false)
            )
            Result.success()
        } catch (e: Exception) {
            Log.e(TAG, "Sync échouée", e)
            Result.retry()
        }
    }
}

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