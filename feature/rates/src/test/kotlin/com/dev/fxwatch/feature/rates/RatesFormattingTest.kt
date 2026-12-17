package com.dev.fxwatch.feature.rates

import java.math.BigDecimal
import java.time.LocalDate
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class RatesFormattingTest {

    private fun rate(value: String, locale: Locale = Locale.US) = BigDecimal(value).formatRate(locale)

    private fun change(value: String, locale: Locale = Locale.US) = BigDecimal(value).formatChange(locale)

    @Test
    fun `rates from one up have 4 decimals`() {
        assertEquals("1.0842", rate("1.08423"))
        assertEquals("1.0000", rate("1"))
        assertEquals("17,654.3000", rate("17654.3"))
    }

    @Test
    fun `rates below one have 4 significant digits`() {
        assertEquals("0.00001235", rate("0.000012346"))
        assertEquals("0.8512", rate("0.85123"))
        assertEquals("0.8500", rate("0.85"))
    }

    @Test
    fun `rates that round up keep their digits`() {
        assertEquals("1.0000", rate("0.99996"))
        assertEquals("0.0001000", rate("0.000099996"))
    }

    @Test
    fun `rates are rounded half even`() {
        assertEquals("1.0842", rate("1.08425"))
        assertEquals("0.01234", rate("0.012345"))
    }

    @Test
    fun `a zero rate has 4 decimals`() {
        assertEquals("0.0000", rate("0.00000000"))
    }

    @Test
    fun `rates use the locale separators`() {
        assertEquals("17.654,3000", rate("17654.3", Locale.GERMANY))
    }

    @Test
    fun `changes have a sign and 2 decimals`() {
        assertEquals("+10.00%", change("10"))
        assertEquals("-3.46%", change("-3.456"))
    }

    @Test
    fun `changes are rounded half even`() {
        assertEquals("+0.12%", change("0.125"))
        assertEquals("+0.14%", change("0.135"))
    }

    @Test
    fun `changes that round to zero have no sign`() {
        assertEquals("0.00%", change("0"))
        assertEquals("0.00%", change("0.004"))
        assertEquals("0.00%", change("-0.004"))
    }

    @Test
    fun `changes use the locale separators`() {
        assertEquals("+10,50%", change("10.5", Locale.GERMANY))
    }

    @Test
    fun `dates use the locale format`() {
        val date = LocalDate.of(2026, 12, 15)

        assertEquals("Dec 15, 2026", date.formatDate(Locale.US))
        assertEquals("15.12.2026", date.formatDate(Locale.GERMANY))
    }
}
