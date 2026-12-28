package com.carlese.simplelist.app.data
import androidx.core.content.edit

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.carlese.simplelist.app.MainActivity
import com.carlese.simplelist.app.R
import com.carlese.simplelist.app.data.model.TodoTask
import com.carlese.simplelist.app.util.ReminderSchedulerLogic
import java.util.concurrent.TimeUnit

class TodoReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val taskId = inputData.getString(KEY_TASK_ID) ?: return Result.success()
        val title = inputData.getString(KEY_TITLE).orEmpty().ifBlank {
            applicationContext.getString(R.string.todos_notification_default_title)
        }
        val notificationId = taskId.hashCode() and 0x7fffffff

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                applicationContext,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
            if (!granted) return Result.success()
        }

        val intent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(TodoReminderScheduler.EXTRA_OPEN_TODOS, true)
        }
        val pendingIntent = PendingIntent.getActivity(
            applicationContext,
            notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(applicationContext, TodoReminderScheduler.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_simplelist)
            .setContentTitle(applicationContext.getString(R.string.todos_notification_title))
            .setContentText(title)
            .setStyle(NotificationCompat.BigTextStyle().bigText(title))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()
        runCatching {
            NotificationManagerCompat.from(applicationContext).notify(notificationId, notification)
        }
        return Result.success()
    }

    companion object {
        const val KEY_TASK_ID = "task_id"
        const val KEY_TITLE = "title"
    }
}

object TodoReminderScheduler {
    const val EXTRA_OPEN_TODOS = "extra_open_todos"
    const val CHANNEL_ID = "simplelist_todo_reminders"
    private const val PREFS = "simplelist_reminders"
    private const val KEY_SCHEDULED_IDS = "scheduled_ids"
    private const val TAG = "todo_reminder"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    context.getString(R.string.todos_notification_channel),
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = context.getString(R.string.todos_notification_channel_desc)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    /**
     * Reconciles local reminders with the current task list. Only future, incomplete
     * tasks are scheduled; reminders for removed/completed tasks are cancelled.
     */
    fun sync(
        context: Context,
        tasks: List<TodoTask>,
        enabled: Boolean,
        defaultHour: Int,
        defaultMinute: Int
    ) {
        val appContext = context.applicationContext
        val workManager = WorkManager.getInstance(appContext)
        val prefs = appContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val previous = prefs.getStringSet(KEY_SCHEDULED_IDS, emptySet()).orEmpty().toSet()

        if (!enabled) {
            previous.forEach { workManager.cancelUniqueWork(workName(it)) }
            prefs.edit { remove(KEY_SCHEDULED_IDS) }
            return
        }

        ensureChannel(appContext)
        val now = System.currentTimeMillis()
        val upcoming = ReminderSchedulerLogic.upcomingTriggers(
            tasks = tasks,
            defaultHour = defaultHour,
            defaultMinute = defaultMinute,
            nowMillis = now
        ).take(200)
        val newIds = upcoming.map { it.first.id }.toSet()

        (previous - newIds).forEach { workManager.cancelUniqueWork(workName(it)) }

        upcoming.forEach { (task, triggerAt) ->
            val delay = (triggerAt - now).coerceAtLeast(0L)
            val data = Data.Builder()
                .putString(TodoReminderWorker.KEY_TASK_ID, task.id)
                .putString(TodoReminderWorker.KEY_TITLE, task.title)
                .build()
            val request = OneTimeWorkRequestBuilder<TodoReminderWorker>()
                .setInitialDelay(delay, TimeUnit.MILLISECONDS)
                .setInputData(data)
                .addTag(TAG)
                .build()
            workManager.enqueueUniqueWork(workName(task.id), ExistingWorkPolicy.REPLACE, request)
        }
        prefs.edit { putStringSet(KEY_SCHEDULED_IDS, newIds) }
    }

    private fun workName(taskId: String): String = "todo_reminder_$taskId"
}
