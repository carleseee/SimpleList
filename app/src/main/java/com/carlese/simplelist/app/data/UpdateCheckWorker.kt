package com.carlese.simplelist.app.data

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.carlese.simplelist.app.R
import java.util.concurrent.TimeUnit

class UpdateCheckWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val enabled = AppearanceRepository.getInstance(applicationContext)
            .settings.value.autoCheckUpdates
        if (!enabled) return Result.success()
        return try {
            AppUpdateManager.checkAndNotifyIfAvailable(
                context = applicationContext,
                title = applicationContext.getString(R.string.update_notification_title),
                channelName = applicationContext.getString(R.string.update_notification_channel)
            )
            Result.success()
        } catch (_: Throwable) {
            Result.retry()
        }
    }
}

object UpdateCheckScheduler {
    private const val UNIQUE_WORK = "simplelist_update_check"

    fun sync(context: Context, enabled: Boolean) {
        val workManager = WorkManager.getInstance(context.applicationContext)
        if (!enabled) {
            workManager.cancelUniqueWork(UNIQUE_WORK)
            return
        }
        val request = PeriodicWorkRequestBuilder<UpdateCheckWorker>(1, TimeUnit.DAYS)
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()
            )
            .build()
        workManager.enqueueUniquePeriodicWork(
            UNIQUE_WORK,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }
}
