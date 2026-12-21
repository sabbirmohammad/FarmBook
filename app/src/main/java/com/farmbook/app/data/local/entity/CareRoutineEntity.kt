package com.farmbook.app.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.farmbook.app.core.designsystem.theme.ProjectModuleType
import com.farmbook.app.domain.model.CareRoutine
import com.farmbook.app.domain.model.CareRoutineCategory
import com.farmbook.app.domain.model.RoutineIntervalUnit
import com.farmbook.app.domain.model.SyncState
import java.time.LocalDate

@Entity(
    tableName = "care_routines",
    indices = [
        Index("projectId"),
        Index("sector"),
        Index("active"),
        Index("nextDueAtMillis"),
        Index("deletedAt")
    ]
)
data class CareRoutineEntity(
    @PrimaryKey val id: String,
    val projectId: String?,
    val sector: ProjectModuleType,
    val targetUnitId: String?,
    val targetUnitLabel: String?,
    val category: CareRoutineCategory,
    val title: String,
    val doseOrQty: String?,
    val doctorOrAdvisor: String?,
    val startDateEpochDay: Long,
    val intervalAmount: Int,
    val intervalUnit: RoutineIntervalUnit,
    val reminderHour: Int,
    val reminderMinute: Int,
    val extraTimesCsv: String?,
    val nextDueAtMillis: Long,
    val lastCompletedAtMillis: Long?,
    val lastNotifiedAtMillis: Long?,
    val active: Boolean,
    val note: String?,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
    val syncState: SyncState
)

fun CareRoutineEntity.toDomain() = CareRoutine(
    id = id,
    projectId = projectId,
    sector = sector,
    targetUnitId = targetUnitId,
    targetUnitLabel = targetUnitLabel,
    category = category,
    title = title,
    doseOrQty = doseOrQty,
    doctorOrAdvisor = doctorOrAdvisor,
    startDate = LocalDate.ofEpochDay(startDateEpochDay),
    intervalAmount = intervalAmount,
    intervalUnit = intervalUnit,
    reminderHour = reminderHour,
    reminderMinute = reminderMinute,
    extraTimesCsv = extraTimesCsv,
    nextDueAtMillis = nextDueAtMillis,
    lastCompletedAtMillis = lastCompletedAtMillis,
    lastNotifiedAtMillis = lastNotifiedAtMillis,
    active = active,
    note = note,
    createdAt = createdAt,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
    syncState = syncState
)

fun CareRoutine.toEntity() = CareRoutineEntity(
    id = id,
    projectId = projectId,
    sector = sector,
    targetUnitId = targetUnitId,
    targetUnitLabel = targetUnitLabel,
    category = category,
    title = title,
    doseOrQty = doseOrQty,
    doctorOrAdvisor = doctorOrAdvisor,
    startDateEpochDay = startDate.toEpochDay(),
    intervalAmount = intervalAmount,
    intervalUnit = intervalUnit,
    reminderHour = reminderHour,
    reminderMinute = reminderMinute,
    extraTimesCsv = extraTimesCsv,
    nextDueAtMillis = nextDueAtMillis,
    lastCompletedAtMillis = lastCompletedAtMillis,
    lastNotifiedAtMillis = lastNotifiedAtMillis,
    active = active,
    note = note,
    createdAt = createdAt,
    updatedAt = updatedAt,
    deletedAt = deletedAt,
    syncState = syncState
)
