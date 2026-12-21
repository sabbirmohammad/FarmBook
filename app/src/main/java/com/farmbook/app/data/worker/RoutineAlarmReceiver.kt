package com.farmbook.app.data.worker

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.farmbook.app.R
import com.farmbook.app.core.common.format.AppFormatter
import com.farmbook.app.core.common.format.FormatConfig
import com.farmbook.app.core.designsystem.theme.ProjectModuleType
import com.farmbook.app.domain.formulas.CareRoutineEvaluator
import com.farmbook.app.domain.formulas.ReminderTarget
import com.farmbook.app.domain.model.CareRoutine
import com.farmbook.app.domain.model.CareRoutineCategory
import com.farmbook.app.domain.repository.CareRoutineRepository
import com.farmbook.app.domain.repository.UserPreferencesRepository
import dagger.hilt.android.AndroidEntryPoint
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@AndroidEntryPoint
class RoutineAlarmReceiver : BroadcastReceiver() {

    @Inject lateinit var careRoutineRepository: CareRoutineRepository

    @Inject lateinit var preferencesRepository: UserPreferencesRepository

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val isRescheduleOnly = action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_TIME_CHANGED ||
            action == Intent.ACTION_TIMEZONE_CHANGED
        if (!isRescheduleOnly && action != RoutineAlarmScheduler.ACTION_CARE_ROUTINE_ALARM) return

        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                handleAlarmEvent(context, isRescheduleOnly)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private suspend fun handleAlarmEvent(context: Context, isRescheduleOnly: Boolean) {
        val now = System.currentTimeMillis()
        val prefs = preferencesRepository.preferences.first()
        val active = careRoutineRepository.getActiveOnce()

        if (!isRescheduleOnly && prefs.notificationsEnabled) {
            val isBangla = context.resources.configuration.locales[0]?.language == "bn"
            val cfg = prefs.toFormatConfig(isBangla)
            active.forEach { routine ->
                maybeNotifyRoutine(context, routine, now, cfg)
            }
        }

        val refreshed = careRoutineRepository.getActiveOnce()
        RoutineAlarmScheduler.syncNextAlarm(context, refreshed, System.currentTimeMillis())
    }

    private suspend fun maybeNotifyRoutine(context: Context, routine: CareRoutine, nowMillis: Long, cfg: FormatConfig) {
        val triggerAt = CareRoutineEvaluator.computeNextAlarmTriggerAtMillis(routine, nowMillis - DUE_WINDOW_MS)
            ?: return
        val dueRightNow = triggerAt <= nowMillis + DUE_WINDOW_MS ||
            CareRoutineEvaluator.isDueOrOverdue(routine, nowMillis + DUE_WINDOW_MS)
        val recentlyNotified = routine.lastNotifiedAtMillis?.let { nowMillis - it < MIN_RENOTIFY_MS } ?: false
        if (!dueRightNow || recentlyNotified) return

        val title = context.getString(
            R.string.routine_notif_title_fmt,
            localizedSectorName(context, routine.sector),
            routine.title
        )
        val body = buildNotificationBody(context, routine, cfg)
        FarmNotificationHelper.postNotification(
            context = context,
            channelId = FarmNotificationHelper.CHANNEL_ROUTINES,
            notificationId = BASE_NOTIF_ID + (routine.id.hashCode() and NOTIF_ID_MASK),
            title = title,
            body = body,
            target = ReminderTarget.ROUTINES,
            projectId = routine.projectId
        )
        careRoutineRepository.markNotified(routine.id, nowMillis)
    }

    private fun buildNotificationBody(context: Context, routine: CareRoutine, cfg: FormatConfig): String {
        val zdt = Instant.ofEpochMilli(routine.nextDueAtMillis).atZone(ZoneId.systemDefault())
        val timeText = AppFormatter.formatTime(zdt.hour, zdt.minute, cfg)
        val parts = buildList {
            add(timeText)
            routine.doseOrQty?.takeIf { it.isNotBlank() }?.let { add(it) }
            routine.targetUnitLabel?.takeIf { it.isNotBlank() }?.let { add(it) }
            routine.doctorOrAdvisor?.takeIf { it.isNotBlank() }?.let {
                add(context.getString(R.string.routine_advisor_short_fmt, it))
            }
            if (isEmpty() && routine.category == CareRoutineCategory.FEEDING) {
                add(context.getString(R.string.routine_cat_feeding))
            }
        }
        return parts.joinToString(" · ")
    }

    private fun localizedSectorName(context: Context, sector: ProjectModuleType): String = when (sector) {
        ProjectModuleType.COW -> context.getString(R.string.onboarding_cow_title)
        ProjectModuleType.POULTRY -> context.getString(R.string.onboarding_poultry_title)
        ProjectModuleType.FISH -> context.getString(R.string.onboarding_fish_title)
        ProjectModuleType.CROP -> context.getString(R.string.onboarding_crop_title)
    }

    private companion object {
        const val DUE_WINDOW_MS = 120_000L
        const val MIN_RENOTIFY_MS = 45 * 60_000L
        const val BASE_NOTIF_ID = 5_000
        const val NOTIF_ID_MASK = 0x0FFF
    }
}
