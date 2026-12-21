package com.farmbook.app.core.common.format

import com.farmbook.app.core.common.units.AreaUnit
import com.farmbook.app.core.common.units.EggUnit
import com.farmbook.app.core.common.units.FeedUnit
import com.farmbook.app.core.common.units.WeightUnit
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class AppFormatterTest {

    private val enAscii =
        FormatConfig(isBangla = false, useBengaliDigits = false, displayCurrency = DisplayCurrency.BDT)
    private val enBengali =
        FormatConfig(isBangla = false, useBengaliDigits = true, displayCurrency = DisplayCurrency.BDT)
    private val bnBengali =
        FormatConfig(isBangla = true, useBengaliDigits = true, displayCurrency = DisplayCurrency.BDT)
    private val bnAscii = FormatConfig(isBangla = true, useBengaliDigits = false, displayCurrency = DisplayCurrency.BDT)

    @Test
    fun missingOrNonFiniteValuesReturnEmDash() {
        assertEquals("—", AppFormatter.formatMoney(null as Money?, enAscii))
        assertEquals("—", AppFormatter.formatMoneyCompact(null as Long?, bnBengali))
        assertEquals("—", AppFormatter.formatNumber(Double.NaN, 1, enAscii))
        assertEquals("—", AppFormatter.formatNumber(Double.POSITIVE_INFINITY, 1, bnBengali))
        assertEquals("—", AppFormatter.formatWeight(null, WeightUnit.KG, enAscii))
        assertEquals("—", AppFormatter.formatArea(Double.NaN, AreaUnit.BIGHA, bnBengali))
        assertEquals("—", AppFormatter.formatDate(null, bnBengali))
    }

    @Test
    fun takaUsesLakhCroreGroupingInAllFourLanguageDigitCombos() {
        val sample = Money.ofTaka(1_234_567L)
        assertEquals("৳12,34,567", AppFormatter.formatMoney(sample, enAscii))
        assertEquals("৳১২,৩৪,৫৬৭", AppFormatter.formatMoney(sample, enBengali))
        assertEquals("৳১২,৩৪,৫৬৭", AppFormatter.formatMoney(sample, bnBengali))
        assertEquals("৳12,34,567", AppFormatter.formatMoney(sample, bnAscii))

        val negativeTwelveK = Money.ofTaka(-12_000L)
        assertEquals("−৳১২,০০০", AppFormatter.formatMoney(negativeTwelveK, bnBengali))
        assertEquals("−৳12,000", AppFormatter.formatMoney(negativeTwelveK, enAscii))
        assertEquals("+৳12,500.50", AppFormatter.formatMoney(Money.ofPoisha(1_250_050L), enAscii, showSign = true))
    }

    @Test
    fun dollarFormattingAndExchangeRateConversionWorkAndPreserveOriginalTaka() {
        val usdCfgEn = enAscii.copy(displayCurrency = DisplayCurrency.USD, usdToBdtRate = 120.0)
        val usdCfgBn = bnBengali.copy(displayCurrency = DisplayCurrency.USD, usdToBdtRate = 120.0)
        val usdNoRate = enAscii.copy(displayCurrency = DisplayCurrency.USD, usdToBdtRate = null)

        assertEquals("—", AppFormatter.formatMoney(Money.ofTaka(12_000L), usdNoRate))

        // 1,234,567.00 USD * 120 BDT/USD
        val bigTaka = Money.ofTaka(1_234_567L * 120L)
        assertEquals("$1,234,567.00", AppFormatter.formatMoney(bigTaka, usdCfgEn))
        assertEquals("$১,২৩৪,৫৬৭.০০", AppFormatter.formatMoney(bigTaka, usdCfgBn))

        // Switch BDT -> USD -> BDT retains exact original poisha
        val original = Money.ofPoisha(12_345_678L)
        assertEquals("৳1,23,456.78", AppFormatter.formatMoney(original, enAscii))
        assertEquals("$1,028.81", AppFormatter.formatMoney(original, usdCfgEn))
        assertEquals("৳1,23,456.78", AppFormatter.formatMoney(original, enAscii))
    }

    @Test
    fun compactMoneyFormatsLakhCroreAndThousandsMillions() {
        assertEquals("৳1.25 lakh", AppFormatter.formatMoneyCompact(Money.ofTaka(125_000L), enAscii))
        assertEquals("৳১.২৫ লাখ", AppFormatter.formatMoneyCompact(Money.ofTaka(125_000L), bnBengali))
        assertEquals("৳2.5 crore", AppFormatter.formatMoneyCompact(Money.ofTaka(25_000_000L), enAscii))
        assertEquals("৳২.৫ কোটি", AppFormatter.formatMoneyCompact(Money.ofTaka(25_000_000L), bnBengali))

        val usdCfg = enAscii.copy(displayCurrency = DisplayCurrency.USD, usdToBdtRate = 120.0)
        assertEquals("$1.2K", AppFormatter.formatMoneyCompact(Money.ofTaka(144_000L), usdCfg))
        assertEquals("$2.5M", AppFormatter.formatMoneyCompact(Money.ofTaka(300_000_000L), usdCfg))
        assertEquals("−$1.2K", AppFormatter.formatMoneyCompact(Money.ofTaka(-144_000L), usdCfg))
    }

    @Test
    fun halfEvenRoundingAndBengaliDigitParsingAreAccurate() {
        assertEquals("2.24", AppFormatter.formatNumber(2.245, decimals = 2, config = enAscii))
        assertEquals("2.26", AppFormatter.formatNumber(2.255, decimals = 2, config = enAscii))

        assertEquals(12345.5, AppFormatter.parseNumber("১২,৩৪৫.৫০")!!, 1e-6)
        assertEquals(-420.0, AppFormatter.parseNumber("−৪২০")!!, 1e-6)
        assertNull(AppFormatter.parseNumber("abc"))
        assertNull(AppFormatter.parseNumber(""))

        val usdCfg = enAscii.copy(displayCurrency = DisplayCurrency.USD, usdToBdtRate = 120.0)
        val parsed = AppFormatter.parseMoneyToPoisha("১০.৫০", usdCfg)
        assertNotNull(parsed)
        assertEquals(126_000L, parsed!!.first.poisha)
        assertEquals("USD", parsed.second.enteredCurrency)
        assertEquals(1_050L, parsed.second.enteredAmountMinor)
        assertEquals(120.0, parsed.second.fxRateUsed, 1e-6)
    }

    @Test
    fun banglaGregorianMonthsAndLocalUnitsFormatCorrectly() {
        val dec17 = LocalDate.of(2026, 12, 17)
        assertEquals("১৭ ডিসেম্বর ২০২৬", AppFormatter.formatDate(dec17, bnBengali, DateStyle.MEDIUM))
        assertEquals("17 ডিসেম্বর 2026", AppFormatter.formatDate(dec17, bnAscii, DateStyle.MEDIUM))
        assertEquals("বৃহঃ, ১৭ ডিসেম্বর", AppFormatter.formatDate(dec17, bnBengali, DateStyle.WEEKDAY_SHORT))
        assertEquals("17 Dec 2026", AppFormatter.formatDate(dec17, enAscii, DateStyle.MEDIUM))

        val customCfg = bnBengali.copy(maundKg = 40.0, bighaDecimals = 33.0, eggTrayCount = 30, feedBagKg = 50.0)
        assertEquals("২.০ মণ", AppFormatter.formatWeight(80.0, WeightUnit.MAUND, customCfg))
        assertEquals("১.০ বিঘা", AppFormatter.formatArea(33.0 * 40.468564224, AreaUnit.BIGHA, customCfg))
        assertEquals("২ ট্রে", AppFormatter.formatEggs(60, EggUnit.TRAY, customCfg))
        assertEquals("১.৫ বস্তা", AppFormatter.formatFeed(75.0, FeedUnit.BAG, customCfg))
    }

    @Test
    fun timeAndDateTimeMillisFormatInEnglishAndBangla() {
        assertEquals("8:05 AM", AppFormatter.formatTime(8, 5, enAscii))
        assertEquals("সকাল ৮:০৫", AppFormatter.formatTime(8, 5, bnBengali))
        assertEquals("সকাল 8:05", AppFormatter.formatTime(8, 5, bnAscii))
        assertEquals("1:30 PM", AppFormatter.formatTime(13, 30, enAscii))
        assertEquals("দুপুর ১:৩০", AppFormatter.formatTime(13, 30, bnBengali))

        val millis = LocalDateTime.of(2026, 12, 17, 7, 30)
            .atZone(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()
        assertEquals(
            "17 Dec · 7:30 AM",
            AppFormatter.formatDateMillis(millis, enAscii, DateStyle.SHORT, includeTime = true)
        )
        assertEquals(
            "১৭ ডিসেম্বর · সকাল ৭:৩০",
            AppFormatter.formatDateMillis(millis, bnBengali, DateStyle.SHORT, includeTime = true)
        )
        assertEquals("—", AppFormatter.formatDateMillis(null, bnBengali, DateStyle.SHORT, includeTime = true))
    }
}
