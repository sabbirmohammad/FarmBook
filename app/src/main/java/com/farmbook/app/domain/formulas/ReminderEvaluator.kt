package com.farmbook.app.domain.formulas

import com.farmbook.app.core.common.format.AppFormatter
import com.farmbook.app.core.common.format.DateStyle
import com.farmbook.app.core.common.format.FormatConfig
import com.farmbook.app.domain.model.Animal
import com.farmbook.app.domain.model.AnimalWeight
import com.farmbook.app.domain.model.Batch
import com.farmbook.app.domain.model.BatchHealthEvent
import com.farmbook.app.domain.model.BatchStatus
import com.farmbook.app.domain.model.BreedingEvent
import com.farmbook.app.domain.model.CareRoutine
import com.farmbook.app.domain.model.CropActivity
import com.farmbook.app.domain.model.HealthEvent
import com.farmbook.app.domain.model.InventoryBalance
import com.farmbook.app.domain.model.Pond
import com.farmbook.app.domain.model.Project
import com.farmbook.app.domain.model.TaskItem
import com.farmbook.app.domain.model.TaskStatus
import com.farmbook.app.domain.model.WaterQuality
import java.time.LocalDate
import java.time.temporal.ChronoUnit

enum class ReminderTarget {
    TODAY,
    PROJECT_HUB,
    INVENTORY,
    APP_UPDATE,
    ROUTINES
}

data class ReminderNotice(
    val key: String,
    val title: String,
    val body: String,
    val target: ReminderTarget,
    val projectId: String? = null
)

data class ReminderSnapshotInput(
    val today: LocalDate,
    val weighIntervalDays: Int,
    val projects: List<Project> = emptyList(),
    val tasks: List<TaskItem> = emptyList(),
    val lowStockItems: List<InventoryBalance> = emptyList(),
    val cowAnimals: List<Animal> = emptyList(),
    val cowWeights: List<AnimalWeight> = emptyList(),
    val cowBreeding: List<BreedingEvent> = emptyList(),
    val cowHealth: List<HealthEvent> = emptyList(),
    val poultryBatches: List<Batch> = emptyList(),
    val poultryHealth: List<BatchHealthEvent> = emptyList(),
    val fishPonds: List<Pond> = emptyList(),
    val fishWaters: List<WaterQuality> = emptyList(),
    val cropActivities: List<CropActivity> = emptyList(),
    val careRoutines: List<CareRoutine> = emptyList(),
    val nowMillis: Long = System.currentTimeMillis()
)

@Suppress("LongParameterList")
data class ReminderLabels(
    val defaultCowFarmName: String = "Cow farm",
    val weighTitle: (String) -> String = { "Weighing due · $it" },
    val weighBody: (String, String) -> String = { count, days ->
        "$count animals overdue for weighing (${days}d interval)"
    },
    val calvingTitle: (String) -> String = { "Expected calving in ${it}d" },
    val calvingBody: String = "Prepare calving pen and monitor cow closely",
    val cowVacTitle: (String) -> String = { "Vaccination / treatment due: $it" },
    val scheduledOnBody: (String) -> String = { "Scheduled on $it" },
    val batchReadyTitle: (String, String) -> String = { code, days -> "Batch $code ready (${days}d)" },
    val batchReadyBody: String = "Review target weight and market harvest timing",
    val poultryVacTitle: (String) -> String = { "Poultry vaccine due: $it" },
    val waterAlertTitle: (String) -> String = { "Water alert · $it" },
    val waterAlertBody: String = "Check DO, pH, temperature or ammonia immediately",
    val phiTitle: (String) -> String = { "PHI waiting period ending: $it" },
    val phiBody: (String) -> String = { "Safe crop harvest date: $it" },
    val lowStockTitle: (String) -> String = { "Low stock: $it" },
    val lowStockBody: (String, String) -> String = { qty, unit -> "Only $qty $unit left" },
    val dueTasksTitle: (Int, String) -> String = { _, countStr -> "$countStr farm task(s) due today" },
    val dueTasksBody: String = "Tap to view today's checklist and alerts",
    val routineDueTitle: (String) -> String = { "Routine due: $it" }
)

object ReminderEvaluator {

    fun evaluateReminders(
        input: ReminderSnapshotInput,
        formatConfig: FormatConfig = FormatConfig(),
        labels: ReminderLabels = ReminderLabels()
    ): List<ReminderNotice> = buildList {
        addCowReminders(input, formatConfig, labels)
        addPoultryAndFishReminders(input, formatConfig, labels)
        addCropStockAndTaskReminders(input, formatConfig, labels)
    }.distinctBy { it.key }

    private fun MutableList<ReminderNotice>.addCowReminders(
        input: ReminderSnapshotInput,
        cfg: FormatConfig,
        labels: ReminderLabels
    ) {
        val projMap = input.projects.associateBy { it.id }
        val weightsByAnimal = input.cowWeights.groupBy { it.animalId }
        val overdueByProj = input.cowAnimals.groupBy { it.projectId }.mapNotNull { (pId, list) ->
            val overdue = list.count { a ->
                val latest = weightsByAnimal[a.id].orEmpty().maxByOrNull { it.date }
                latest == null || ChronoUnit.DAYS.between(latest.date, input.today) >= input.weighIntervalDays
            }
            if (overdue > 0) pId to overdue else null
        }
        overdueByProj.forEach { (pId, cnt) ->
            val pName = projMap[pId]?.name ?: labels.defaultCowFarmName
            add(
                ReminderNotice(
                    key = "weigh_overdue_$pId",
                    title = labels.weighTitle(pName),
                    body = labels.weighBody(
                        AppFormatter.formatNumber(cnt, decimals = 0, config = cfg),
                        AppFormatter.formatNumber(input.weighIntervalDays, decimals = 0, config = cfg)
                    ),
                    target = ReminderTarget.PROJECT_HUB,
                    projectId = pId
                )
            )
        }
        input.cowBreeding.forEach { ev ->
            val calveDate = ev.expectedCalvingDate ?: return@forEach
            val days = ChronoUnit.DAYS.between(input.today, calveDate)
            if (days in 0..7 && ev.calfAnimalId == null) {
                val pId = input.cowAnimals.firstOrNull { it.id == ev.animalId }?.projectId
                add(
                    ReminderNotice(
                        key = "calving_${ev.id}",
                        title = labels.calvingTitle(AppFormatter.formatNumber(days, decimals = 0, config = cfg)),
                        body = labels.calvingBody,
                        target = ReminderTarget.PROJECT_HUB,
                        projectId = pId
                    )
                )
            }
        }
        input.cowHealth.forEach { h ->
            val due = h.nextDueDate
            if (due != null && !due.isAfter(input.today.plusDays(3)) && !due.isBefore(input.today)) {
                val pId = input.cowAnimals.firstOrNull { it.id == h.animalId }?.projectId
                add(
                    ReminderNotice(
                        key = "cow_vac_${h.id}",
                        title = labels.cowVacTitle(h.name),
                        body = labels.scheduledOnBody(AppFormatter.formatDate(due, cfg, DateStyle.MEDIUM)),
                        target = ReminderTarget.PROJECT_HUB,
                        projectId = pId
                    )
                )
            }
        }
    }

    private fun MutableList<ReminderNotice>.addPoultryAndFishReminders(
        input: ReminderSnapshotInput,
        cfg: FormatConfig,
        labels: ReminderLabels
    ) {
        input.poultryBatches.filter { it.status == BatchStatus.ACTIVE }.forEach { batch ->
            val ageDays = ChronoUnit.DAYS.between(batch.placementDate, input.today).toInt()
            if (ageDays >= 35) {
                add(
                    ReminderNotice(
                        key = "batch_ready_${batch.id}",
                        title = labels.batchReadyTitle(
                            batch.batchCode,
                            AppFormatter.formatNumber(ageDays, decimals = 0, config = cfg)
                        ),
                        body = labels.batchReadyBody,
                        target = ReminderTarget.PROJECT_HUB,
                        projectId = batch.projectId
                    )
                )
            }
        }
        input.poultryHealth.filter { !it.done }.forEach { h ->
            val due = h.nextDueDate
            if (due != null && !due.isAfter(input.today.plusDays(2))) {
                add(
                    ReminderNotice(
                        key = "poultry_health_${h.id}",
                        title = labels.poultryVacTitle(h.name),
                        body = labels.scheduledOnBody(AppFormatter.formatDate(due, cfg, DateStyle.MEDIUM)),
                        target = ReminderTarget.TODAY
                    )
                )
            }
        }
        val waterByPond = input.fishWaters.groupBy { it.pondId }
        input.fishPonds.forEach { pond ->
            val latest = waterByPond[pond.id].orEmpty().maxByOrNull { it.dateTimeMillis }
            if (latest != null) {
                val vitals = FishFormulas.evaluateWaterVitals(latest)
                if (FishFormulas.hasCriticalOrWarningWaterAlert(vitals)) {
                    add(
                        ReminderNotice(
                            key = "water_alert_${pond.id}",
                            title = labels.waterAlertTitle(pond.name),
                            body = labels.waterAlertBody,
                            target = ReminderTarget.PROJECT_HUB,
                            projectId = pond.projectId
                        )
                    )
                }
            }
        }
    }

    private fun MutableList<ReminderNotice>.addCropStockAndTaskReminders(
        input: ReminderSnapshotInput,
        cfg: FormatConfig,
        labels: ReminderLabels
    ) {
        CropFormulas.activePhiWarnings(input.cropActivities, input.today).forEach { w ->
            if (w.daysRemaining <= 1) {
                add(
                    ReminderNotice(
                        key = "phi_ends_${w.product}_${w.safeHarvestDate}",
                        title = labels.phiTitle(w.product),
                        body = labels.phiBody(AppFormatter.formatDate(w.safeHarvestDate, cfg, DateStyle.MEDIUM)),
                        target = ReminderTarget.TODAY
                    )
                )
            }
        }
        input.lowStockItems.forEach { bal ->
            val qtyStr = AppFormatter.formatNumber(
                bal.onHandQty,
                decimals = 1,
                config = cfg,
                trimTrailingZeros = true
            )
            add(
                ReminderNotice(
                    key = "low_stock_${bal.item.id}",
                    title = labels.lowStockTitle(bal.item.name),
                    body = labels.lowStockBody(qtyStr, bal.item.unit),
                    target = ReminderTarget.INVENTORY,
                    projectId = bal.item.projectId
                )
            )
        }
        val openDue = input.tasks.count { it.status == TaskStatus.PENDING && !it.dueAt.isAfter(input.today) }
        if (openDue > 0) {
            val countStr = AppFormatter.formatNumber(openDue, decimals = 0, config = cfg)
            add(
                ReminderNotice(
                    key = "due_tasks",
                    title = labels.dueTasksTitle(openDue, countStr),
                    body = labels.dueTasksBody,
                    target = ReminderTarget.TODAY
                )
            )
        }
        input.careRoutines.filter { CareRoutineEvaluator.isDueOrOverdue(it, input.nowMillis) }.forEach { routine ->
            add(
                ReminderNotice(
                    key = "care_routine_${routine.id}",
                    title = labels.routineDueTitle(routine.title),
                    body = labels.scheduledOnBody(
                        AppFormatter.formatDateMillis(
                            routine.nextDueAtMillis,
                            cfg,
                            DateStyle.SHORT,
                            includeTime = true
                        )
                    ),
                    target = ReminderTarget.ROUTINES,
                    projectId = routine.projectId
                )
            )
        }
    }
}
