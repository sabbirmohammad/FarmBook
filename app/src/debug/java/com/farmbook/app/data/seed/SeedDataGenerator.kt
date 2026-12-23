package com.farmbook.app.data.seed

import com.farmbook.app.core.common.units.AreaUnit
import com.farmbook.app.core.common.units.WeightUnit
import com.farmbook.app.core.designsystem.theme.ProjectModuleType
import com.farmbook.app.data.local.db.FarmBookDatabase
import com.farmbook.app.data.local.entity.toEntity
import com.farmbook.app.domain.formulas.FarmFormulas
import com.farmbook.app.domain.model.Animal
import com.farmbook.app.domain.model.AnimalMode
import com.farmbook.app.domain.model.AnimalSex
import com.farmbook.app.domain.model.AnimalSource
import com.farmbook.app.domain.model.AnimalWeight
import com.farmbook.app.domain.model.Attendance
import com.farmbook.app.domain.model.AttendanceStatus
import com.farmbook.app.domain.model.BreedingEvent
import com.farmbook.app.domain.model.BreedingEventType
import com.farmbook.app.domain.model.CapitalAsset
import com.farmbook.app.domain.model.Farm
import com.farmbook.app.domain.model.FeedLog
import com.farmbook.app.domain.model.HealthEvent
import com.farmbook.app.domain.model.HealthEventType
import com.farmbook.app.domain.model.InventoryCategory
import com.farmbook.app.domain.model.InventoryItem
import com.farmbook.app.domain.model.LedgerEntry
import com.farmbook.app.domain.model.LedgerKind
import com.farmbook.app.domain.model.MilkRecord
import com.farmbook.app.domain.model.PayType
import com.farmbook.app.domain.model.Project
import com.farmbook.app.domain.model.StockMovement
import com.farmbook.app.domain.model.StockReason
import com.farmbook.app.domain.model.TargetCurve
import com.farmbook.app.domain.model.TaskItem
import com.farmbook.app.domain.model.TaskSource
import com.farmbook.app.domain.model.UnitType
import com.farmbook.app.domain.model.WeightMethod
import com.farmbook.app.domain.model.Worker
import com.farmbook.app.domain.repository.DemoSeedProvider
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt

/**
 * Debug-only generator creating a full realistic farm:
 * 1 farm, 4 projects (Cow, Poultry, Fish, Crop), 20 cows with 12 months of weight/milk history,
 * ledger entries, capital asset, labour, inventory, and tasks.
 */
@Singleton
class SeedDataGenerator @Inject constructor(private val db: FarmBookDatabase) : DemoSeedProvider {

    override suspend fun seedDemoData(): String {
        val existingFarm = db.farmDao().getPrimaryFarm()
        if (existingFarm != null) return existingFarm.id

        val today = LocalDate.now()
        val farm = Farm(
            id = "seed-farm-1",
            name = "Green Meadow Farm",
            ownerName = "Demo Farmer",
            currency = "BDT",
            defaultAreaUnit = AreaUnit.DECIMAL,
            defaultWeightUnit = WeightUnit.KG
        )
        db.farmDao().upsertFarm(farm.toEntity())

        val cowProject = Project(
            id = "seed-proj-cow",
            farmId = farm.id,
            type = ProjectModuleType.COW,
            name = "Dairy & Fattening Barn",
            startDate = today.minusMonths(14),
            budgetTotalMinor = 45_000_000L
        )
        val poultryProject = Project(
            id = "seed-proj-poultry",
            farmId = farm.id,
            type = ProjectModuleType.POULTRY,
            name = "Broiler & Layer House",
            startDate = today.minusMonths(8),
            budgetTotalMinor = 25_000_000L
        )
        val fishProject = Project(
            id = "seed-proj-fish",
            farmId = farm.id,
            type = ProjectModuleType.FISH,
            name = "North Pond Aquaculture",
            startDate = today.minusMonths(6),
            budgetTotalMinor = 30_000_000L
        )
        val cropProject = Project(
            id = "seed-proj-crop",
            farmId = farm.id,
            type = ProjectModuleType.CROP,
            name = "South Paddy & Maize",
            startDate = today.minusMonths(6),
            budgetTotalMinor = 18_000_000L
        )
        listOf(cowProject, poultryProject, fishProject, cropProject).forEach {
            db.farmDao().upsertProject(it.toEntity())
        }

        seedCowHerdAndHistory(cowProject.id, today)
        seedFinanceLabourInventory(farm.id, listOf(cowProject, poultryProject, fishProject, cropProject), today)
        return farm.id
    }

    private suspend fun seedCowHerdAndHistory(projectId: String, today: LocalDate) {
        val animals = mutableListOf<Animal>()
        val weights = mutableListOf<AnimalWeight>()
        val milkRecords = mutableListOf<MilkRecord>()

        val breeds = listOf("Holstein Friesian", "Sahiwal", "Jersey Cross", "Local Red")
        val cowNames = listOf(
            "Kali", "Bela", "Rani", "Tara", "Maya", "Shanti", "Nila", "Gouri", "Moti", "Lali",
            "Raja", "Shuvo", "Babu", "Hero", "Sultan", "Heifer-1", "Heifer-2", "Calf-1", "Calf-2", "Calf-3"
        )

        for (index in 0 until 20) {
            val mode = when {
                index < 10 -> AnimalMode.DAIRY
                index < 15 -> AnimalMode.BEEF
                index < 17 -> AnimalMode.BREEDING
                else -> AnimalMode.CALF
            }
            val sex = if (mode == AnimalMode.BEEF) AnimalSex.MALE else AnimalSex.FEMALE
            val animalId = "seed-cow-${index + 1}"
            val animal = Animal(
                id = animalId,
                projectId = projectId,
                tag = "C-%03d".format(101 + index),
                name = cowNames[index],
                breed = breeds[index % breeds.size],
                sex = sex,
                dob = today.minusMonths(if (mode == AnimalMode.CALF) 5L else 24L + (index % 18)),
                mode = mode,
                source = if (index % 2 == 0) AnimalSource.BORN else AnimalSource.PURCHASED,
                purchaseDate = if (index % 2 == 1) today.minusMonths(13) else null,
                purchasePriceMinor = if (index % 2 == 1) 8_500_000L + index * 250_000L else null,
                groupName = if (mode == AnimalMode.DAIRY) "Milking Shed A" else "Fattening Pen",
                targetWeightKg = when (mode) {
                    AnimalMode.BEEF -> 420.0
                    AnimalMode.DAIRY -> 500.0
                    else -> 280.0
                }
            )
            animals += animal

            // 13 monthly points spanning full 12 months
            val baseWeight = when (mode) {
                AnimalMode.CALF -> 65.0
                AnimalMode.BEEF -> 210.0 + index * 4.0
                else -> 320.0 + index * 3.0
            }
            val monthlyGain = when (mode) {
                AnimalMode.CALF -> 12.0
                AnimalMode.BEEF -> 18.5 + (index % 3) * 1.5
                else -> 8.0 + (index % 4)
            }
            for (monthOffset in 12 downTo 0) {
                val date = today.minusMonths(monthOffset.toLong())
                val stepIndex = 12 - monthOffset
                val wKg = ((baseWeight + stepIndex * monthlyGain) * 10.0).roundToInt() / 10.0
                val useTape = stepIndex % 3 == 1
                val hgCm = if (useTape) 140.0 + stepIndex * 2.2 else null
                val blCm = if (useTape) 128.0 + stepIndex * 1.8 else null
                val est = if (hgCm != null && blCm != null) FarmFormulas.tapeWeightKg(hgCm, blCm) else null

                weights += AnimalWeight(
                    id = "seed-wt-$animalId-$stepIndex",
                    animalId = animalId,
                    date = date,
                    recordedAtMillis = date.toEpochDay() * 86_400_000L,
                    method = if (useTape) WeightMethod.TAPE else WeightMethod.SCALE,
                    weightKg = wKg,
                    heartGirthCm = hgCm,
                    bodyLengthCm = blCm,
                    bcs = 3.0 + (stepIndex % 3) * 0.25,
                    estimatedWeightKg = est
                )
            }

            if (mode == AnimalMode.DAIRY) {
                // 12 months of milk samples (weekly + recent 14 days daily)
                for (week in 52 downTo 2) {
                    val date = today.minusWeeks(week.toLong())
                    val am = 6.5 + (index % 4) * 0.8
                    val pm = 5.2 + (index % 3) * 0.6
                    milkRecords += MilkRecord(
                        id = "seed-milk-$animalId-w$week",
                        animalId = animalId,
                        date = date,
                        amLitres = am,
                        pmLitres = pm,
                        fatPct = 4.1,
                        snfPct = 8.6,
                        lactationNumber = 1 + (index % 3)
                    )
                }
                for (day in 13 downTo 0) {
                    val date = today.minusDays(day.toLong())
                    milkRecords += MilkRecord(
                        id = "seed-milk-$animalId-d$day",
                        animalId = animalId,
                        date = date,
                        amLitres = 7.0 + (index % 4) * 0.7,
                        pmLitres = 5.5 + (index % 3) * 0.5,
                        fatPct = 4.2,
                        snfPct = 8.7,
                        lactationNumber = 1 + (index % 3)
                    )
                }
            }
        }

        db.animalDao().upsertAnimals(animals.map { it.toEntity() })
        db.weightMilkDao().upsertWeights(weights.map { it.toEntity() })
        db.weightMilkDao().upsertMilkRecords(milkRecords.map { it.toEntity() })

        // Breeding, health, feed logs & default target curves
        val serviceDate = today.minusDays(210)
        db.cowEventDao().upsertBreedingEvent(
            BreedingEvent(
                id = "seed-breed-1",
                animalId = "seed-cow-1",
                date = serviceDate,
                type = BreedingEventType.AI,
                bullOrSemenId = "HF-902",
                expectedCalvingDate = FarmFormulas.expectedCalving(serviceDate)
            ).toEntity()
        )
        db.cowEventDao().upsertHealthEvent(
            HealthEvent(
                id = "seed-health-1",
                animalId = "seed-cow-2",
                date = today.minusDays(2),
                type = HealthEventType.TREATMENT,
                name = "Mastitis course",
                dose = "10 ml",
                vet = "Dr. Karim",
                costMinor = 180_000L,
                nextDueDate = today.plusDays(12),
                withdrawalMilkDays = 5,
                withdrawalMeatDays = 14
            ).toEntity()
        )
        db.cowEventDao().upsertFeedLog(
            FeedLog(
                id = "seed-feed-1",
                projectId = projectId,
                groupName = "Milking Shed A",
                date = today,
                feedName = "Dairy concentrate + Napier",
                qtyKg = 145.0,
                costMinor = 520_000L
            ).toEntity()
        )

        val defaultCurves = listOf(3, 6, 9, 12, 18, 24).flatMapIndexed { idx, ageMonths ->
            listOf(
                TargetCurve(
                    id = "seed-curve-dairy-$idx",
                    projectId = projectId,
                    breedOrMode = AnimalMode.DAIRY.name,
                    ageMonths = ageMonths,
                    targetKg = 90.0 + ageMonths * 18.0
                ),
                TargetCurve(
                    id = "seed-curve-beef-$idx",
                    projectId = projectId,
                    breedOrMode = AnimalMode.BEEF.name,
                    ageMonths = ageMonths,
                    targetKg = 100.0 + ageMonths * 22.0
                )
            )
        }
        db.cowEventDao().upsertTargetCurves(defaultCurves.map { it.toEntity() })
    }

    private suspend fun seedFinanceLabourInventory(farmId: String, projects: List<Project>, today: LocalDate) {
        val entries = mutableListOf<LedgerEntry>()
        projects.forEachIndexed { idx, project ->
            for (m in 5 downTo 0) {
                val date = today.minusMonths(m.toLong()).withDayOfMonth(10)
                entries += LedgerEntry(
                    id = "seed-inc-${project.id}-$m",
                    projectId = project.id,
                    unitType = if (project.type == ProjectModuleType.COW) UnitType.ANIMAL else null,
                    unitId = if (project.type == ProjectModuleType.COW) "seed-cow-1" else null,
                    kind = LedgerKind.INCOME,
                    category = when (project.type) {
                        ProjectModuleType.COW -> "Milk sale"
                        ProjectModuleType.POULTRY -> "Broiler / egg sale"
                        ProjectModuleType.FISH -> "Fish harvest"
                        ProjectModuleType.CROP -> "Grain sale"
                    },
                    amountMinor = 7_500_000L + (5 - m) * 600_000L - idx * 500_000L,
                    date = date
                )
                entries += LedgerEntry(
                    id = "seed-exp-${project.id}-$m",
                    projectId = project.id,
                    kind = LedgerKind.EXPENSE,
                    category = if (project.type == ProjectModuleType.CROP) "Fertilizer" else "Feed",
                    amountMinor = 4_200_000L + idx * 350_000L,
                    date = date.minusDays(3)
                )
            }
        }
        db.ledgerDao().upsertEntries(entries.map { it.toEntity() })

        db.ledgerDao().upsertCapitalAsset(
            CapitalAsset(
                id = "seed-asset-1",
                projectId = "seed-proj-cow",
                name = "Milking parlour & shed",
                costMinor = 28_000_000L,
                purchaseDate = today.minusMonths(12),
                salvageValueMinor = 3_000_000L,
                lifeMonths = 60,
                assetClass = "Construction"
            ).toEntity()
        )

        val worker = Worker(
            id = "seed-worker-1",
            farmId = farmId,
            name = "Rafiq Islam",
            phone = "+8801700000000",
            payType = PayType.DAILY,
            rateMinor = 65_000L
        )
        db.labourInventoryDao().upsertWorker(worker.toEntity())
        db.labourInventoryDao().upsertAttendance(
            Attendance(
                id = "seed-att-1",
                workerId = worker.id,
                projectId = "seed-proj-cow",
                date = today,
                status = AttendanceStatus.PRESENT,
                hours = 8.0
            ).toEntity()
        )

        val cowFeed = InventoryItem(
            id = "seed-inv-1",
            farmId = farmId,
            name = "Dairy Concentrate 18%",
            category = InventoryCategory.FEED,
            unit = "kg",
            minStock = 100.0,
            projectId = "seed-proj-cow"
        )
        val poultryFeed = InventoryItem(
            id = "seed-inv-poultry",
            farmId = farmId,
            name = "Broiler Grower Mash",
            category = InventoryCategory.FEED,
            unit = "kg",
            minStock = 80.0,
            projectId = "seed-proj-poultry"
        )
        val fishFeed = InventoryItem(
            id = "seed-inv-fish",
            farmId = farmId,
            name = "Floating Pelleted Feed 28%",
            category = InventoryCategory.FEED,
            unit = "kg",
            minStock = 60.0,
            projectId = "seed-proj-fish"
        )
        val cropUrea = InventoryItem(
            id = "seed-inv-crop",
            farmId = farmId,
            name = "Urea Fertilizer",
            category = InventoryCategory.FERTILIZER,
            unit = "kg",
            minStock = 50.0,
            projectId = "seed-proj-crop"
        )
        listOf(cowFeed, poultryFeed, fishFeed, cropUrea).forEach {
            db.labourInventoryDao().upsertInventoryItem(it.toEntity())
        }
        listOf(
            StockMovement(
                id = "seed-mov-1",
                itemId = cowFeed.id,
                projectId = "seed-proj-cow",
                qtyDelta = 85.0,
                unitCostMinor = 5_800L,
                date = today.minusDays(2),
                reason = StockReason.PURCHASE
            ),
            StockMovement(
                id = "seed-mov-poultry",
                itemId = poultryFeed.id,
                projectId = "seed-proj-poultry",
                qtyDelta = 240.0,
                unitCostMinor = 6_400L,
                date = today.minusDays(1),
                reason = StockReason.PURCHASE
            ),
            StockMovement(
                id = "seed-mov-fish",
                itemId = fishFeed.id,
                projectId = "seed-proj-fish",
                qtyDelta = 150.0,
                unitCostMinor = 7_200L,
                date = today.minusDays(1),
                reason = StockReason.PURCHASE
            ),
            StockMovement(
                id = "seed-mov-crop",
                itemId = cropUrea.id,
                projectId = "seed-proj-crop",
                qtyDelta = 120.0,
                unitCostMinor = 2_700L,
                date = today.minusDays(4),
                reason = StockReason.PURCHASE
            )
        ).forEach { db.labourInventoryDao().upsertStockMovement(it.toEntity()) }

        db.taskNoteDao().upsertTasks(
            listOf(
                TaskItem(
                    id = "seed-task-1",
                    projectId = "seed-proj-cow",
                    unitType = UnitType.ANIMAL,
                    unitId = "seed-cow-2",
                    title = "FMD booster due · C-102 Bela",
                    dueAt = today,
                    source = TaskSource.AUTO,
                    ruleKey = "cow_vaccine"
                ).toEntity(),
                TaskItem(
                    id = "seed-task-2",
                    projectId = "seed-proj-fish",
                    title = "Morning water quality check",
                    dueAt = today,
                    source = TaskSource.AUTO,
                    ruleKey = "fish_water"
                ).toEntity()
            )
        )
    }
}
