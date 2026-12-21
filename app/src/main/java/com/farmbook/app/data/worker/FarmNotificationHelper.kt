package com.farmbook.app.data.worker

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
import com.farmbook.app.MainActivity
import com.farmbook.app.R
import com.farmbook.app.domain.formulas.ReminderTarget

object FarmNotificationHelper {
    const val CHANNEL_REMINDERS = "farmbook_reminders"
    const val CHANNEL_BACKUP = "farmbook_backup"
    const val CHANNEL_UPDATES = "farmbook_updates"
    const val CHANNEL_ROUTINES = "farmbook_routines"
    const val EXTRA_REMINDER_TARGET = "farmbook_reminder_target"
    const val EXTRA_PROJECT_ID = "farmbook_reminder_project_id"

    fun ensureChannels(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val reminderChannel = NotificationChannel(
            CHANNEL_REMINDERS,
            context.getString(R.string.notif_channel_reminders_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = context.getString(R.string.notif_channel_reminders_desc)
        }
        val backupChannel = NotificationChannel(
            CHANNEL_BACKUP,
            context.getString(R.string.notif_channel_backup_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = context.getString(R.string.notif_channel_backup_desc)
        }
        val updatesChannel = NotificationChannel(
            CHANNEL_UPDATES,
            context.getString(R.string.notif_channel_updates_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = context.getString(R.string.notif_channel_updates_desc)
        }
        val routinesChannel = NotificationChannel(
            CHANNEL_ROUTINES,
            context.getString(R.string.notif_channel_routines_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.notif_channel_routines_desc)
        }
        manager.createNotificationChannel(reminderChannel)
        manager.createNotificationChannel(backupChannel)
        manager.createNotificationChannel(updatesChannel)
        manager.createNotificationChannel(routinesChannel)
    }

    fun hasNotificationPermission(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

    fun postNotification(
        context: Context,
        channelId: String,
        notificationId: Int,
        title: String,
        body: String,
        target: ReminderTarget,
        projectId: String? = null
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        ensureChannels(context)
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_REMINDER_TARGET, target.name)
            if (projectId != null) putExtra(EXTRA_PROJECT_ID, projectId)
        }
        val pending = PendingIntent.getActivity(
            context,
            notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .setContentIntent(pending)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        } catch (_: SecurityException) {
            // Permission revoked concurrently
        }
    }
}
