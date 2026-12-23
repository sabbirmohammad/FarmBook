package com.farmbook.app.core.navigation

import kotlinx.serialization.Serializable

/**
 * Type-safe navigation destinations across FarmBook.
 */
sealed interface FarmBookRoute {
    @Serializable
    data object Onboarding : FarmBookRoute

    @Serializable
    data object Today : FarmBookRoute

    @Serializable
    data object Projects : FarmBookRoute

    @Serializable
    data class ProjectHub(val projectId: String, val initialTabKey: String? = null) : FarmBookRoute

    @Serializable
    data class AnimalDetail(val projectId: String, val animalId: String) : FarmBookRoute

    @Serializable
    data class BatchDetail(val projectId: String, val batchId: String) : FarmBookRoute

    @Serializable
    data class PondDetail(val projectId: String, val pondId: String) : FarmBookRoute

    @Serializable
    data class PlotDetail(val projectId: String, val plotId: String) : FarmBookRoute

    @Serializable
    data class Money(val initialTab: Int = 0) : FarmBookRoute

    @Serializable
    data object More : FarmBookRoute

    @Serializable
    data object Reports : FarmBookRoute

    @Serializable
    data object Settings : FarmBookRoute

    @Serializable
    data object Backup : FarmBookRoute

    @Serializable
    data object DesignGallery : FarmBookRoute

    @Serializable
    data class Routines(val sectorName: String? = null, val projectId: String? = null) : FarmBookRoute
}
