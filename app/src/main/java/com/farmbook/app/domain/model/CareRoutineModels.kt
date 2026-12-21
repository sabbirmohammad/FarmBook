package com.farmbook.app.domain.model

import com.farmbook.app.core.designsystem.theme.ProjectModuleType
import java.time.LocalDate
import java.util.UUID

enum class CareRoutineCategory {
    VACCINE,
    MEDICINE,
    VET_PRESCRIPTION,
    DEWORMING,
    FEEDING,
    CROP_MEDICINE,
    FERTILIZER_SPRAY
}

enum class RoutineIntervalUnit {
    HOURS,
    DAYS,
    WEEKS,
    MONTHS
}

data class CareRoutine(
    val id: String = UUID.randomUUID().toString(),
    val projectId: String? = null,
    val sector: ProjectModuleType,
    val targetUnitId: String? = null,
    val targetUnitLabel: String? = null,
    val category: CareRoutineCategory,
    val title: String,
    val doseOrQty: String? = null,
    val doctorOrAdvisor: String? = null,
    val startDate: LocalDate = LocalDate.now(),
    val intervalAmount: Int = 1,
    val intervalUnit: RoutineIntervalUnit = RoutineIntervalUnit.DAYS,
    val reminderHour: Int = 8,
    val reminderMinute: Int = 0,
    val extraTimesCsv: String? = null,
    val nextDueAtMillis: Long,
    val lastCompletedAtMillis: Long? = null,
    val lastNotifiedAtMillis: Long? = null,
    val active: Boolean = true,
    val note: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = createdAt,
    val deletedAt: Long? = null,
    val syncState: SyncState = SyncState.LOCAL
)
