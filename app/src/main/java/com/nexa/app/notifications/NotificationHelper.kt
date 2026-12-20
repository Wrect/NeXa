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
    const val CHANNEL_ID = "nexa_unchecked_review_channel"
    const val NOTIFICATION_ID_REVIEW = 1001
    const val NOTIFICATION_ID_TEST = 1002
    const val EXTRA_OPEN_REVIEW_POPUP = "open_review_popup"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Nexa Unchecked Review Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Daily review notifications for unchecked scheduled tasks and goals (excludes Unscheduled items)."
            }
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(channel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        } else true
    }

    fun showUncheckedReviewNotification(
        context: Context,
        taskCount: Int,
        goalCount: Int,
        logicalDate: String,
        isTest: Boolean = false
    ): Boolean {
        ensureChannel(context)
        if (!hasNotificationPermission(context)) return false

        val total = taskCount + goalCount
        val title = if (isTest) {
            "Nexa Test Notification"
        } else {
            "Nexa Review — $total unchecked item${if (total == 1) "" else "s"}"
        }
        val body = if (isTest) {
            if (total == 0) {
                "Alerts are working! No unchecked scheduled items for $logicalDate (Unscheduled items excluded)."
            } else {
                "Alerts are working! $taskCount task(s) and $goalCount goal(s) remain for $logicalDate. Tap to review."
            }
        } else {
            "$taskCount scheduled task(s) and $goalCount goal(s) remain for $logicalDate before the 08:00 AM lock. Tap to review."
        }

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_REVIEW_POPUP, true)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            if (isTest) 2002 else 2001,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_nexa)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        return try {
            NotificationManagerCompat.from(context).notify(
                if (isTest) NOTIFICATION_ID_TEST else NOTIFICATION_ID_REVIEW,
                notification
            )
            true
        } catch (_: SecurityException) {
            false
        }
    }
}
