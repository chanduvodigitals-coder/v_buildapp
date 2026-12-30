package com.homeworkout.clone.sync

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.homeworkout.clone.core.alarm.ReminderScheduler
import com.homeworkout.clone.data.local.OutboxDao
import com.homeworkout.clone.data.local.PreferencesStore
import com.homeworkout.clone.data.local.ReminderDao
import com.homeworkout.clone.data.remote.HomeWorkoutApi
import com.homeworkout.clone.data.remote.SyncMutationDto
import com.homeworkout.clone.data.remote.SyncPushRequest
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

@HiltWorker
class OutboxSyncWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val outboxDao: OutboxDao,
    private val api: HomeWorkoutApi,
    private val prefs: PreferencesStore
) : CoroutineWorker(appContext, workerParams) {

    private val gson = Gson()
    private val mapType = object : TypeToken<Map<String, Any>>() {}.type

    override suspend fun doWork(): Result {
        val pending = outboxDao.pendingBatch()
        if (pending.isEmpty()) return Result.success()

        return try {
            val mutations = pending.map { item ->
                val payloadMap: Map<String, Any> = gson.fromJson(item.payloadJson, mapType)
                SyncMutationDto(item.clientMutationId, item.entityType, payloadMap)
            }
            val resp = api.pushSync(SyncPushRequest(mutations))
            val syncedIds = resp.results
                .filter { it.status == "APPLIED" || it.status == "DUPLICATE" }
                .map { it.clientMutationId }
            if (syncedIds.isNotEmpty()) {
                outboxDao.markSynced(syncedIds)
            }
            prefs.setLastSyncCursor(resp.serverCursor)
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }

    companion object {
        fun enqueue(context: Context) {
            val req = OneTimeWorkRequestBuilder<OutboxSyncWorker>()
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build()
                )
                .build()
            WorkManager.getInstance(context)
                .enqueueUniqueWork("outbox_sync", ExistingWorkPolicy.REPLACE, req)
        }
    }
}

@HiltWorker
class ReminderRescheduleWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val reminderDao: ReminderDao
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        reminderDao.getEnabledReminders().forEach { r ->
            ReminderScheduler.schedule(applicationContext, r.id, r.label, r.timeHhmm, r.daysMask)
        }
        return Result.success()
    }
}

object ReminderRescheduleHelper {
    @JvmStatic
    fun enqueueReschedule(context: Context) {
        val req = OneTimeWorkRequestBuilder<ReminderRescheduleWorker>().build()
        WorkManager.getInstance(context)
            .enqueueUniqueWork("reschedule_reminders", ExistingWorkPolicy.REPLACE, req)
    }
}
