package com.farmbook.app.core.common.money

import java.util.Locale
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class MoneyFormatterTest {

    @Test
    fun missingAmountFormatsAsEmDash() {
        assertEquals("—", MoneyFormatter.format(null, "USD", Locale.US))
    }

    @Test
    fun convertsMajorStringToMinorUnitsAndFormatsSign() {
        assertEquals(12_345L, MoneyFormatter.fromMajorString("123.45", "USD"))
        assertEquals(10_000L, MoneyFormatter.fromMajorString("100", "USD"))
        assertNull(MoneyFormatter.fromMajorString("abc", "USD"))

        assertEquals("+$50", MoneyFormatter.format(5_000L, "USD", Locale.US, showSign = true))
        assertEquals("-$12.50", MoneyFormatter.format(-1_250L, "USD", Locale.US))
    }
}
