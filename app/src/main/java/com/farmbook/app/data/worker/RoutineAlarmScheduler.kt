package com.farmbook.app.data.worker

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import com.farmbook.app.domain.formulas.CareRoutineEvaluator
import com.farmbook.app.domain.model.CareRoutine

object RoutineAlarmScheduler {
    const val ACTION_CARE_ROUTINE_ALARM = "com.farmbook.app.ACTION_CARE_ROUTINE_ALARM"
    private const val ALARM_REQUEST_CODE = 8201

    fun canScheduleExactAlarms(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val am = context.getSystemService(AlarmManager::class.java) ?: return false
        return am.canScheduleExactAlarms()
    }

    fun openExactAlarmSettings(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return false
        return runCatching {
            val intent = Intent(
                Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                Uri.parse("package:${context.packageName}")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun syncNextAlarm(
        context: Context,
        activeRoutines: List<CareRoutine>,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val pi = alarmPendingIntent(context)
        val earliestTrigger = activeRoutines
            .filter { it.active }
            .mapNotNull { CareRoutineEvaluator.computeNextAlarmTriggerAtMillis(it, nowMillis) }
            .minOrNull()

        if (earliestTrigger == null) {
            am.cancel(pi)
            return
        }

        if (canScheduleExactAlarms(context)) {
            runCatching {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, earliestTrigger, pi)
                return
            }
        }
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, earliestTrigger, pi)
    }

    private fun alarmPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, RoutineAlarmReceiver::class.java).apply {
            action = ACTION_CARE_ROUTINE_ALARM
        }
        return PendingIntent.getBroadcast(
            context,
            ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
