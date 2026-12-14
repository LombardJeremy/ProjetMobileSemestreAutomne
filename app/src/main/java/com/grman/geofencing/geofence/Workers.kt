package com.grman.geofencing.geofence

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.grman.geofencing.data.visit.SupabaseVisitRepository
import com.grman.geofencing.data.zone.SupabaseZoneRepository
import com.grman.geofencing.supabase
import io.github.jan.supabase.auth.auth

class MarkVisitedWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        val id = inputData.getString("zoneId") ?: return Result.failure()
        return try {
            runCatching { supabase.auth.awaitInitialization() }
            if (supabase.auth.currentSessionOrNull() == null) return Result.failure()

            val isNew = SupabaseVisitRepository().markVisited(id)

            if (isNew) {
                val name = applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                    .getString(id, null) ?: "Zone"
                GeofenceNotifier.show(applicationContext, id.hashCode(), name)
            }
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