package com.farmbook.app.domain.formulas

import com.farmbook.app.domain.model.Animal
import com.farmbook.app.domain.model.AnimalWeight
import com.farmbook.app.domain.model.Batch
import com.farmbook.app.domain.model.BatchHealthEvent
import com.farmbook.app.domain.model.BatchStatus
import com.farmbook.app.domain.model.BreedingEvent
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
    INVENTORY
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
    val cropActivities: List<CropActivity> = emptyList()
)

object ReminderEvaluator {

    fun evaluateReminders(input: ReminderSnapshotInput): List<ReminderNotice> = buildList {
        addCowReminders(input)
        addPoultryAndFishReminders(input)
        addCropStockAndTaskReminders(input)
    }.distinctBy { it.key }

    private fun MutableList<ReminderNotice>.addCowReminders(input: ReminderSnapshotInput) {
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
            val pName = projMap[pId]?.name ?: "Cow farm"
            add(
                ReminderNotice(
                    key = "weigh_overdue_$pId",
                    title = "Weighing due · $pName",
                    body = "$cnt animals overdue for weighing (${input.weighIntervalDays}d interval)",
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
                        title = "Expected calving in ${days}d",
                        body = "Prepare calving pen and monitor cow closely",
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
                        title = "Vaccination / treatment due: ${h.name}",
                        body = "Scheduled on $due",
                        target = ReminderTarget.PROJECT_HUB,
                        projectId = pId
                    )
                )
            }
        }
    }

    private fun MutableList<ReminderNotice>.addPoultryAndFishReminders(input: ReminderSnapshotInput) {
        input.poultryBatches.filter { it.status == BatchStatus.ACTIVE }.forEach { batch ->
            val ageDays = ChronoUnit.DAYS.between(batch.placementDate, input.today).toInt()
            if (ageDays >= 35) {
                add(
                    ReminderNotice(
                        key = "batch_ready_${batch.id}",
                        title = "Batch ${batch.batchCode} ready (${ageDays}d)",
                        body = "Review target weight and market harvest timing",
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
                        title = "Poultry vaccine due: ${h.name}",
                        body = "Scheduled on $due",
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
                            title = "Water alert · ${pond.name}",
                            body = "Check DO, pH, temperature or ammonia immediately",
                            target = ReminderTarget.PROJECT_HUB,
                            projectId = pond.projectId
                        )
                    )
                }
            }
        }
    }

    private fun MutableList<ReminderNotice>.addCropStockAndTaskReminders(input: ReminderSnapshotInput) {
        CropFormulas.activePhiWarnings(input.cropActivities, input.today).forEach { w ->
            if (w.daysRemaining <= 1) {
                add(
                    ReminderNotice(
                        key = "phi_ends_${w.product}_${w.safeHarvestDate}",
                        title = "PHI waiting period ending: ${w.product}",
                        body = "Safe crop harvest date: ${w.safeHarvestDate}",
                        target = ReminderTarget.TODAY
                    )
                )
            }
        }
        input.lowStockItems.forEach { bal ->
            add(
                ReminderNotice(
                    key = "low_stock_${bal.item.id}",
                    title = "Low stock: ${bal.item.name}",
                    body = "Only ${bal.onHandQty} ${bal.item.unit} left",
                    target = ReminderTarget.INVENTORY
                )
            )
        }
        val openDue = input.tasks.count { it.status == TaskStatus.PENDING && !it.dueAt.isAfter(input.today) }
        if (openDue > 0) {
            add(
                ReminderNotice(
                    key = "due_tasks",
                    title = "$openDue farm task(s) due today",
                    body = "Tap to view today's checklist and alerts",
                    target = ReminderTarget.TODAY
                )
            )
        }
    }
}
