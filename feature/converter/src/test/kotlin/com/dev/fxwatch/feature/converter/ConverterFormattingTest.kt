package com.dev.fxwatch.feature.converter

import java.math.BigDecimal
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class ConverterFormattingTest {

    private fun input(text: String, locale: Locale = Locale.US) = text.formatAmountInput(locale)

    private fun rate(value: String, locale: Locale = Locale.US) = BigDecimal(value).formatRate(locale)

    @Test
    fun `amounts have 2 decimals and the locale separators`() {
        assertEquals("391,250.00", BigDecimal("391250").formatAmount(Locale.US))
        assertEquals("391.250,00", BigDecimal("391250").formatAmount(Locale.GERMANY))
    }

    @Test
    fun `a typed amount without focus has 2 decimals`() {
        assertEquals("100.00", input("100"))
        assertEquals("10.50", input("10,5"))
        assertEquals("10.00", input("10,"))
        assertEquals("123,456,789,012.34", input("123456789012.34"))
    }

    @Test
    fun `a typed amount without focus uses the locale separators`() {
        assertEquals("1.000,50", input("1000.5", Locale.GERMANY))
    }

    @Test
    fun `an empty amount stays empty`() {
        assertEquals("", input(""))
    }

    @Test
    fun `rates from one up have 4 decimals`() {
        assertEquals("3,912.5000", rate("3912.5"))
        assertEquals("1.0000", rate("1"))
    }

    @Test
    fun `rates below one have 4 significant digits`() {
        assertEquals("0.0002556", rate("0.000255591054313099"))
        assertEquals("0.8500", rate("0.85"))
    }

    @Test
    fun `rates use the locale separators`() {
        assertEquals("3.912,5000", rate("3912.5", Locale.GERMANY))
    }

    @Test
    fun `quick amounts have the locale thousands separator and no decimals`() {
        assertEquals("50", 50.formatQuickAmount(Locale.US))
        assertEquals("1,000", 1000.formatQuickAmount(Locale.US))
        assertEquals("1.000", 1000.formatQuickAmount(Locale.GERMANY))
    }
}
