package com.farmbook.app.data.repository

import com.farmbook.app.domain.repository.CareRoutineRepository
import com.farmbook.app.domain.repository.CowCareRepository
import com.farmbook.app.domain.repository.CowRepository
import com.farmbook.app.domain.repository.CropCareRepository
import com.farmbook.app.domain.repository.CropRepository
import com.farmbook.app.domain.repository.FarmRepository
import com.farmbook.app.domain.repository.FinanceRepository
import com.farmbook.app.domain.repository.FishCareRepository
import com.farmbook.app.domain.repository.FishRepository
import com.farmbook.app.domain.repository.LabourInventoryRepository
import com.farmbook.app.domain.repository.PoultryCareRepository
import com.farmbook.app.domain.repository.PoultryRepository
import com.farmbook.app.domain.repository.UserPreferencesRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds
    @Singleton
    abstract fun bindFarmRepository(impl: RoomFarmRepository): FarmRepository

    @Binds
    @Singleton
    abstract fun bindFinanceRepository(impl: RoomFinanceRepository): FinanceRepository

    @Binds
    @Singleton
    abstract fun bindLabourInventoryRepository(impl: RoomLabourInventoryRepository): LabourInventoryRepository

    @Binds
    @Singleton
    abstract fun bindCowRepository(impl: RoomCowRepository): CowRepository

    @Binds
    @Singleton
    abstract fun bindCowCareRepository(impl: RoomCowCareRepository): CowCareRepository

    @Binds
    @Singleton
    abstract fun bindPoultryRepository(impl: RoomPoultryRepository): PoultryRepository

    @Binds
    @Singleton
    abstract fun bindPoultryCareRepository(impl: RoomPoultryCareRepository): PoultryCareRepository

    @Binds
    @Singleton
    abstract fun bindFishRepository(impl: RoomFishRepository): FishRepository

    @Binds
    @Singleton
    abstract fun bindFishCareRepository(impl: RoomFishCareRepository): FishCareRepository

    @Binds
    @Singleton
    abstract fun bindCropRepository(impl: RoomCropRepository): CropRepository

    @Binds
    @Singleton
    abstract fun bindCropCareRepository(impl: RoomCropCareRepository): CropCareRepository

    @Binds
    @Singleton
    abstract fun bindUserPreferencesRepository(impl: DataStoreUserPreferencesRepository): UserPreferencesRepository

    @Binds
    @Singleton
    abstract fun bindCareRoutineRepository(impl: RoomCareRoutineRepository): CareRoutineRepository
}
