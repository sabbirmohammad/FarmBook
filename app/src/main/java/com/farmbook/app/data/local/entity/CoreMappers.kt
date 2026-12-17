package com.farmbook.app.data.local.entity

import com.farmbook.app.domain.model.CapitalAsset
import com.farmbook.app.domain.model.Category
import com.farmbook.app.domain.model.Farm
import com.farmbook.app.domain.model.LedgerEntry
import com.farmbook.app.domain.model.Project
import java.time.LocalDate

fun FarmEntity.toDomain() = Farm(
    id, name, ownerName, currency, defaultAreaUnit, defaultWeightUnit, logoUri,
    createdAt, updatedAt, deletedAt, syncState
)

fun Farm.toEntity() = FarmEntity(
    id, name, ownerName, currency, defaultAreaUnit, defaultWeightUnit, logoUri,
    createdAt, updatedAt, deletedAt, syncState
)

fun ProjectEntity.toDomain() = Project(
    id, farmId, type, name, status,
    LocalDate.ofEpochDay(startDateEpochDay),
    endDateEpochDay?.let(LocalDate::ofEpochDay),
    colorKey, budgetTotalMinor, notes, createdAt, updatedAt, deletedAt, syncState,
    enteredCurrency, enteredAmountMinor, fxRateUsed
)

fun Project.toEntity() = ProjectEntity(
    id, farmId, type, name, status,
    startDate.toEpochDay(), endDate?.toEpochDay(),
    colorKey, budgetTotalMinor, notes, createdAt, updatedAt, deletedAt, syncState,
    enteredCurrency, enteredAmountMinor, fxRateUsed
)

fun LedgerEntryEntity.toDomain() = LedgerEntry(
    id, projectId, unitType, unitId, kind, category, amountMinor,
    LocalDate.ofEpochDay(dateEpochDay),
    qty, unitName, ratePerUnitMinor, partyName, paidAmountMinor, paymentMethod,
    receiptUri, note, createdAt, updatedAt, deletedAt, syncState,
    enteredCurrency, enteredAmountMinor, fxRateUsed
)

fun LedgerEntry.toEntity() = LedgerEntryEntity(
    id, projectId, unitType, unitId, kind, category, amountMinor,
    date.toEpochDay(),
    qty, unitName, ratePerUnitMinor, partyName, paidAmountMinor, paymentMethod,
    receiptUri, note, createdAt, updatedAt, deletedAt, syncState,
    enteredCurrency, enteredAmountMinor, fxRateUsed
)

fun CategoryEntity.toDomain() = Category(
    id, farmId, kind, name, iconKey, isCustom, createdAt, updatedAt, deletedAt, syncState
)

fun Category.toEntity() = CategoryEntity(
    id, farmId, kind, name, iconKey, isCustom, createdAt, updatedAt, deletedAt, syncState
)

fun CapitalAssetEntity.toDomain() = CapitalAsset(
    id, projectId, name, costMinor, LocalDate.ofEpochDay(purchaseDateEpochDay),
    salvageValueMinor, lifeMonths, assetClass, createdAt, updatedAt, deletedAt, syncState,
    enteredCurrency, enteredAmountMinor, fxRateUsed
)

fun CapitalAsset.toEntity() = CapitalAssetEntity(
    id, projectId, name, costMinor, purchaseDate.toEpochDay(),
    salvageValueMinor, lifeMonths, assetClass, createdAt, updatedAt, deletedAt, syncState,
    enteredCurrency, enteredAmountMinor, fxRateUsed
)
