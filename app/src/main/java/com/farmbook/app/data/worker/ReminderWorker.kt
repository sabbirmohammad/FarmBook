package com.farmbook.app.data.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.farmbook.app.domain.formulas.ReminderEvaluator
import com.farmbook.app.domain.formulas.ReminderSnapshotInput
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
    private val preferencesRepository: UserPreferencesRepository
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

        val notices = ReminderEvaluator.evaluateReminders(
            ReminderSnapshotInput(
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
                cropActivities = cropActs
            )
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
}
