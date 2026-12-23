package com.rentbox.app.notify

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.rentbox.app.MainActivity
import com.rentbox.app.data.AppDatabase
import java.util.Calendar

class ReminderWorker(context: Context, params: WorkerParameters) :
    CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val cal = Calendar.getInstance()
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val y = cal.get(Calendar.YEAR)
        val m = cal.get(Calendar.MONTH) + 1

        val due = AppDatabase.get(applicationContext).dao().dueStorages(day, y, m)
        if (due.isNotEmpty()) showNotification(due.map { it.name })
        return Result.success()
    }

    private fun showNotification(names: List<String>) {
        val ctx = applicationContext
        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            "reminders", "Напоминания об оплате", NotificationManager.IMPORTANCE_DEFAULT
        )
        nm.createNotificationChannel(channel)

        val text = if (names.size == 1) {
            "Не оплачено за текущий месяц: ${names[0]}"
        } else {
            "Не оплачено за текущий месяц: ${names.take(3).joinToString(", ")}" +
                (if (names.size > 3) " и ещё ${names.size - 3}" else "")
        }

        val intent = Intent(ctx, MainActivity::class.java)
        val pending = PendingIntent.getActivity(
            ctx, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(ctx, "reminders")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("RentBox: напоминание об оплате")
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(pending)
            .setAutoCancel(true)
            .build()

        nm.notify(101, notification)
    }
}
