package com.example.worker

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.repository.ForexRepository
import java.util.concurrent.TimeUnit

/**
 * Background Worker (Android's native equivalent of a PWA Service Worker)
 * Periodically polls live exchange rates even when OmniRate Global is closed,
 * evaluates active user price alerts in Room, and dispatches system push notifications.
 */
class RateAlertWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val repository = ForexRepository(applicationContext)
        return try {
            repository.initialize()
            val outcome = repository.syncLiveRates(notifyOnAlert = true)
            if (outcome.isOffline) {
                // Still evaluate against cached baseline if needed, then retry later
                repository.evaluateAlertsAgainstCached(notifyOnAlert = true)
                Result.retry()
            } else {
                Result.success()
            }
        } catch (_: Exception) {
            Result.retry()
        }
    }

    companion object {
        private const val PERIODIC_WORK_NAME = "omnirate_background_alert_sync"
        private const val IMMEDIATE_WORK_NAME = "omnirate_immediate_alert_check"

        fun schedulePeriodicAlerts(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val request = PeriodicWorkRequestBuilder<RateAlertWorker>(
                15, TimeUnit.MINUTES
            )
                .setConstraints(constraints)
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                PERIODIC_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }

        fun triggerImmediateCheck(context: Context) {
            val request = OneTimeWorkRequestBuilder<RateAlertWorker>().build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                IMMEDIATE_WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                request
            )
        }
    }
}
