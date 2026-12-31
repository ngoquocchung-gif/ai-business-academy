package com.ngoquocchung.aikinhdoanhbanhang.work

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.ngoquocchung.aikinhdoanhbanhang.AcademyApp
import com.ngoquocchung.aikinhdoanhbanhang.MainActivity
import com.ngoquocchung.aikinhdoanhbanhang.R
import com.ngoquocchung.aikinhdoanhbanhang.core.Habit
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.first

/** Nhắc tối đa một lần mỗi ngày, và bỏ qua nếu hôm đó đã học. */
class ReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val box = (applicationContext as AcademyApp).box
        val today = LocalDate.now().toEpochDay()
        if (!box.prefs.settings.first().reminder || box.dao.dayOf(today)?.let { Habit.active(it.minutes, it.xp) } == true) return Result.success()
        if (!Reminder.allowed(applicationContext)) return Result.success()
        val nm = applicationContext.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel("nhac_hoc", "Nhắc học", NotificationManager.IMPORTANCE_DEFAULT))
        val open = PendingIntent.getActivity(applicationContext, 0, Intent(applicationContext, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        val note = NotificationCompat.Builder(applicationContext, "nhac_hoc").setSmallIcon(R.drawable.ic_shop)
            .setContentTitle("10 phút cho shop hôm nay").setContentText("Học tiếp bài đang dở, hoặc làm một việc nhỏ trong danh sách.")
            .setContentIntent(open).setAutoCancel(true).build()
        if (ContextCompat.checkSelfPermission(applicationContext, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED || Build.VERSION.SDK_INT < 33) {
            NotificationManagerCompat.from(applicationContext).notify(1, note)
        }
        return Result.success()
    }
}

object Reminder {
    fun allowed(c: Context): Boolean = NotificationManagerCompat.from(c).areNotificationsEnabled()

    fun set(c: Context, on: Boolean) {
        val wm = WorkManager.getInstance(c)
        if (!on) { wm.cancelUniqueWork("nhac_hoc"); return }
        val now = LocalDateTime.now()
        var at = now.toLocalDate().atTime(LocalTime.of(20, 30))
        if (!at.isAfter(now)) at = at.plusDays(1)
        val req = PeriodicWorkRequestBuilder<ReminderWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(Duration.between(now, at).toMinutes(), TimeUnit.MINUTES).build()
        wm.enqueueUniquePeriodicWork("nhac_hoc", ExistingPeriodicWorkPolicy.UPDATE, req)
    }
}
