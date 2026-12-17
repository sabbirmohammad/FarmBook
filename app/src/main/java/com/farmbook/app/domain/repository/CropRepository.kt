package com.farmbook.app.domain.repository

import com.farmbook.app.domain.model.CropActivity
import com.farmbook.app.domain.model.CropCycle
import com.farmbook.app.domain.model.Plot
import kotlinx.coroutines.flow.Flow

interface CropRepository {
    fun observePlots(projectId: String): Flow<List<Plot>>
    fun observePlotById(plotId: String): Flow<Plot?>
    suspend fun savePlot(plot: Plot)
    suspend fun softDeletePlot(plotId: String, now: Long = System.currentTimeMillis())

    fun observeProjectCycles(projectId: String): Flow<List<CropCycle>>
    fun observeCyclesForPlot(plotId: String): Flow<List<CropCycle>>
    suspend fun saveCycle(cycle: CropCycle)

    fun observeProjectActivities(projectId: String): Flow<List<CropActivity>>
    fun observeCycleActivities(cycleId: String): Flow<List<CropActivity>>
    suspend fun saveActivity(activity: CropActivity)
}
