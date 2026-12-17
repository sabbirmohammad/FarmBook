package com.farmbook.app.domain.repository

import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FarmModuleRepositories @Inject constructor(
    val cow: CowRepository,
    val cowCare: CowCareRepository,
    val poultry: PoultryRepository,
    val poultryCare: PoultryCareRepository,
    val fish: FishRepository,
    val fishCare: FishCareRepository,
    val crop: CropRepository,
    val cropCare: CropCareRepository
)
