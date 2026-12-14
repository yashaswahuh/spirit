package com.yashaswahuh.spirit.util

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.*
import com.yashaswahuh.spirit.R
import com.yashaswahuh.spirit.data.db.SpiritDatabase
import java.time.LocalDate
import java.util.concurrent.TimeUnit

object ReminderScheduler {
    const val CHANNEL_ID = "spirit_reminders"
    private const val WORK_NAME = "spirit_daily_attendance_check"

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Spirit Academic Reminders",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Alerts for unmarked classes and upcoming exams or assignments"
        }
        manager.createNotificationChannel(channel)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        } else true
    }

    fun sendNotification(context: Context, id: Int, title: String, body: String): Boolean {
        if (!hasNotificationPermission(context)) return false
        ensureChannel(context)
        val notif = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(id, notif)
        return true
    }

    fun scheduleDailyReminderWorker(context: Context) {
        val request = PeriodicWorkRequestBuilder<DailyReminderWorker>(12, TimeUnit.HOURS)
            .setConstraints(Constraints.Builder().setRequiresBatteryNotLow(true).build())
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }
}

class DailyReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val dao = SpiritDatabase.getInstance(applicationContext).spiritDao()
        val today = LocalDate.now().toString()
        val tasks = dao.getAllTasks().filter { it.deletedAt == null && !it.done && it.dueAt != null }
        val dueSoon = tasks.count { it.dueAt!!.take(10) <= LocalDate.now().plusDays(2).toString() }
        val todayLogs = dao.getAllAttendanceRecords().count { it.deletedAt == null && it.date == today }

        if (dueSoon > 0) {
            ReminderScheduler.sendNotification(
                applicationContext,
                1001,
                "Spirit: $dueSoon upcoming deadline${if (dueSoon > 1) "s" else ""}",
                "You have tasks or exams due within 48 hours. Open Spirit to review."
            )
        } else if (todayLogs == 0 && dao.getAllCourses().any { it.deletedAt == null }) {
            ReminderScheduler.sendNotification(
                applicationContext,
                1002,
                "Log Today's Attendance",
                "Keep your attendance stats accurate — mark today's classes in Spirit."
            )
        }
        return Result.success()
    }
}
