package com.farmbook.app.data.local.entity

import com.farmbook.app.domain.model.Attachment
import com.farmbook.app.domain.model.Attendance
import com.farmbook.app.domain.model.InventoryItem
import com.farmbook.app.domain.model.Note
import com.farmbook.app.domain.model.StockMovement
import com.farmbook.app.domain.model.TaskItem
import com.farmbook.app.domain.model.WagePayment
import com.farmbook.app.domain.model.Worker
import java.time.LocalDate

fun WorkerEntity.toDomain() = Worker(
    id, farmId, name, phone, payType, rateMinor, photoUri, active,
    createdAt, updatedAt, deletedAt, syncState,
    enteredCurrency, enteredAmountMinor, fxRateUsed
)

fun Worker.toEntity() = WorkerEntity(
    id, farmId, name, phone, payType, rateMinor, photoUri, active,
    createdAt, updatedAt, deletedAt, syncState,
    enteredCurrency, enteredAmountMinor, fxRateUsed
)

fun AttendanceEntity.toDomain() = Attendance(
    id, workerId, projectId, LocalDate.ofEpochDay(dateEpochDay),
    status, hours, overtimeHours, createdAt, updatedAt, deletedAt, syncState
)

fun Attendance.toEntity() = AttendanceEntity(
    id, workerId, projectId, date.toEpochDay(),
    status, hours, overtimeHours, createdAt, updatedAt, deletedAt, syncState
)

fun WagePaymentEntity.toDomain() = WagePayment(
    id, workerId, projectId, amountMinor, LocalDate.ofEpochDay(dateEpochDay),
    type, note, createdAt, updatedAt, deletedAt, syncState,
    enteredCurrency, enteredAmountMinor, fxRateUsed
)

fun WagePayment.toEntity() = WagePaymentEntity(
    id, workerId, projectId, amountMinor, date.toEpochDay(),
    type, note, createdAt, updatedAt, deletedAt, syncState,
    enteredCurrency, enteredAmountMinor, fxRateUsed
)

fun InventoryItemEntity.toDomain() = InventoryItem(
    id, farmId, name, category, unit, minStock, createdAt, updatedAt, deletedAt, syncState, projectId
)

fun InventoryItem.toEntity() = InventoryItemEntity(
    id, farmId, name, category, unit, minStock, createdAt, updatedAt, deletedAt, syncState, projectId
)

fun StockMovementEntity.toDomain() = StockMovement(
    id, itemId, projectId, qtyDelta, unitCostMinor, LocalDate.ofEpochDay(dateEpochDay),
    reason, linkedLogId, createdAt, updatedAt, deletedAt, syncState,
    enteredCurrency, enteredAmountMinor, fxRateUsed
)

fun StockMovement.toEntity() = StockMovementEntity(
    id, itemId, projectId, qtyDelta, unitCostMinor, date.toEpochDay(),
    reason, linkedLogId, createdAt, updatedAt, deletedAt, syncState,
    enteredCurrency, enteredAmountMinor, fxRateUsed
)

fun TaskEntity.toDomain() = TaskItem(
    id, projectId, unitType, unitId, title, LocalDate.ofEpochDay(dueAtEpochDay),
    repeatRule, status, source, ruleKey, createdAt, updatedAt, deletedAt, syncState
)

fun TaskItem.toEntity() = TaskEntity(
    id, projectId, unitType, unitId, title, dueAt.toEpochDay(),
    repeatRule, status, source, ruleKey, createdAt, updatedAt, deletedAt, syncState
)

fun AttachmentEntity.toDomain() = Attachment(
    id, ownerType, ownerId, uri, kind, caption, createdAt, updatedAt, deletedAt, syncState
)

fun Attachment.toEntity() = AttachmentEntity(
    id, ownerType, ownerId, uri, kind, caption, createdAt, updatedAt, deletedAt, syncState
)

fun NoteEntity.toDomain() = Note(
    id, ownerType, ownerId, text, LocalDate.ofEpochDay(dateEpochDay),
    createdAt, updatedAt, deletedAt, syncState
)

fun Note.toEntity() = NoteEntity(
    id, ownerType, ownerId, text, date.toEpochDay(),
    createdAt, updatedAt, deletedAt, syncState
)
