package com.nexa.app.notifications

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
import com.nexa.app.MainActivity
import com.nexa.app.R

object NotificationHelper {
    const val CHANNEL_ID = "nexa_unchecked_alerts"
    const val NOTIFICATION_ID = 1001
    const val EXTRA_OPEN_REVIEW_POPUP = "extra_open_review_popup"

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Unchecked Items Reminder",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Daily offline reminder for unchecked scheduled tasks and goals"
        }
        manager.createNotificationChannel(channel)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun showUncheckedReminder(
        context: Context,
        taskCount: Int,
        goalCount: Int,
        isTest: Boolean = false
    ) {
        if (!hasNotificationPermission(context)) return
        ensureChannel(context)

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_OPEN_REVIEW_POPUP, true)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            2001,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val total = taskCount + goalCount
        val title = if (isTest && total == 0) {
            "Nexa Test Alert · All Clear"
        } else {
            "Nexa Daily Review · $total unchecked"
        }
        val body = if (total == 0) {
            "Zero unchecked scheduled tasks or goals right now. Tap to open review."
        } else {
            "$taskCount scheduled task(s) and $goalCount goal(s) still open before 08:00 AM."
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_nexa)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        } catch (_: SecurityException) {
        }
    }
}
