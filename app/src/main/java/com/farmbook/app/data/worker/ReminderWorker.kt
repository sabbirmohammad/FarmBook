package com.farmbook.app.data.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.farmbook.app.R
import com.farmbook.app.domain.formulas.ReminderEvaluator
import com.farmbook.app.domain.formulas.ReminderLabels
import com.farmbook.app.domain.formulas.ReminderSnapshotInput
import com.farmbook.app.domain.repository.CareRoutineRepository
import com.farmbook.app.domain.repository.FarmModuleRepositories
import com.farmbook.app.domain.repository.FarmRepository
import com.farmbook.app.domain.repository.LabourInventoryRepository
import com.farmbook.app.domain.repository.UserPreferencesRepository
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.time.LocalDate
import kotlinx.coroutines.flow.first

@HiltWorker
class ReminderWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val farmRepository: FarmRepository,
    private val labourInventoryRepository: LabourInventoryRepository,
    private val modules: FarmModuleRepositories,
    private val preferencesRepository: UserPreferencesRepository,
    private val careRoutineRepository: CareRoutineRepository
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val prefs = preferencesRepository.preferences.first()
        if (!prefs.notificationsEnabled) return Result.success()

        val projects = farmRepository.observeAllProjects().first()
        val tasks = farmRepository.observeAllTasks().first()
        val lowStock = labourInventoryRepository.observeInventoryBalances().first()
            .filter { it.isLowStock }

        val cowAnimals = projects.flatMap { modules.cow.observeAnimals(it.id).first() }
        val cowWeights = projects.flatMap { modules.cow.observeProjectWeights(it.id).first() }
        val cowBreeding = projects.flatMap { modules.cowCare.observeProjectBreedingEvents(it.id).first() }
        val cowHealth = projects.flatMap { modules.cowCare.observeProjectHealthEvents(it.id).first() }
        val poultryBatches = projects.flatMap { modules.poultry.observeBatches(it.id).first() }
        val poultryHealth = projects.flatMap { modules.poultryCare.observeProjectHealthEvents(it.id).first() }
        val fishPonds = projects.flatMap { modules.fish.observePonds(it.id).first() }
        val fishWaters = projects.flatMap { modules.fishCare.observeProjectWaterQualities(it.id).first() }
        val cropActs = projects.flatMap { modules.crop.observeProjectActivities(it.id).first() }
        val careRoutines = careRoutineRepository.getActiveOnce()
        val nowMillis = System.currentTimeMillis()
        RoutineAlarmScheduler.syncNextAlarm(applicationContext, careRoutines, nowMillis)

        val isBangla = applicationContext.resources.configuration.locales[0]?.language == "bn"
        val fmtCfg = prefs.toFormatConfig(isBangla)
        val labels = localizedReminderLabels()

        val notices = ReminderEvaluator.evaluateReminders(
            input = ReminderSnapshotInput(
                today = LocalDate.now(),
                weighIntervalDays = prefs.reminderWeighIntervalDays,
                projects = projects,
                tasks = tasks,
                lowStockItems = lowStock,
                cowAnimals = cowAnimals,
                cowWeights = cowWeights,
                cowBreeding = cowBreeding,
                cowHealth = cowHealth,
                poultryBatches = poultryBatches,
                poultryHealth = poultryHealth,
                fishPonds = fishPonds,
                fishWaters = fishWaters,
                cropActivities = cropActs,
                careRoutines = careRoutines,
                nowMillis = nowMillis
            ),
            formatConfig = fmtCfg,
            labels = labels
        )
        notices.take(5).forEachIndexed { idx, notice ->
            FarmNotificationHelper.postNotification(
                context = applicationContext,
                channelId = FarmNotificationHelper.CHANNEL_REMINDERS,
                notificationId = 1001 + idx,
                title = notice.title,
                body = notice.body,
                target = notice.target,
                projectId = notice.projectId
            )
        }
        return Result.success()
    }

    private fun localizedReminderLabels(): ReminderLabels {
        val ctx = applicationContext
        return ReminderLabels(
            defaultCowFarmName = ctx.getString(R.string.onboarding_cow_title),
            weighTitle = { ctx.getString(R.string.notif_weigh_title_fmt, it) },
            weighBody = { count, days -> ctx.getString(R.string.notif_weigh_body_fmt, count, days) },
            calvingTitle = { ctx.getString(R.string.notif_calving_title_fmt, it) },
            calvingBody = ctx.getString(R.string.notif_calving_body),
            cowVacTitle = { ctx.getString(R.string.notif_cow_vac_title_fmt, it) },
            scheduledOnBody = { ctx.getString(R.string.notif_scheduled_on_fmt, it) },
            batchReadyTitle = { code, days -> ctx.getString(R.string.notif_batch_ready_title_fmt, code, days) },
            batchReadyBody = ctx.getString(R.string.notif_batch_ready_body),
            poultryVacTitle = { ctx.getString(R.string.notif_poultry_vac_title_fmt, it) },
            waterAlertTitle = { ctx.getString(R.string.notif_water_alert_title_fmt, it) },
            waterAlertBody = ctx.getString(R.string.notif_water_alert_body),
            phiTitle = { ctx.getString(R.string.notif_phi_title_fmt, it) },
            phiBody = { ctx.getString(R.string.notif_phi_body_fmt, it) },
            lowStockTitle = { ctx.getString(R.string.notif_low_stock_title_fmt, it) },
            lowStockBody = { qty, unit -> ctx.getString(R.string.notif_low_stock_body_fmt, qty, unit) },
            dueTasksTitle = { count, countStr ->
                ctx.resources.getQuantityString(R.plurals.plural_tasks_due_today, count, countStr)
            },
            dueTasksBody = ctx.getString(R.string.notif_due_tasks_body),
            routineDueTitle = { ctx.getString(R.string.routine_notif_due_title_fmt, it) }
        )
    }
}
