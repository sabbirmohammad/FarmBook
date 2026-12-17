package com.farmbook.app.core.navigation

import kotlinx.serialization.Serializable

/**
 * Type-safe navigation destinations for FarmBook.
 */
sealed interface FarmBookRoute {
    @Serializable
    data object Today : FarmBookRoute

    @Serializable
    data object DesignGallery : FarmBookRoute
}
