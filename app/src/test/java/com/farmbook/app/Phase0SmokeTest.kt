package com.farmbook.app

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class Phase0SmokeTest {
    @Test
    fun appPackageMatchesSpec() {
        assertEquals("com.farmbook.app", BuildConfig.APPLICATION_ID)
    }
}
