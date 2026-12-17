package com.dev.fxwatch.core.domain.model

import java.math.BigDecimal
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RateHistoryTest {

    private fun history(vararg rates: String) = RateHistory(
        base = "EUR",
        quote = "USD",
        points = rates.mapIndexed { index, rate ->
            RatePoint(LocalDate.of(2026, 12, 1).plusDays(index.toLong()), BigDecimal(rate))
        }
    )

    private fun assertChange(expected: String, history: RateHistory) {
        assertEquals(BigDecimal(expected), history.changePercent?.stripTrailingZeros()?.setScale(0))
    }

    @Test
    fun `change is positive when the rate goes up`() {
        assertChange("10", history("1.00", "1.10"))
    }

    @Test
    fun `change is negative when the rate goes down`() {
        assertChange("-10", history("1.10", "0.99"))
    }

    @Test
    fun `change is zero when the rate ends where it started`() {
        assertChange("0", history("1.10", "1.25", "1.10"))
    }

    @Test
    fun `change only compares the first and last points`() {
        assertChange("10", history("1.00", "3.00", "1.10"))
    }

    @Test
    fun `change is not rounded`() {
        assertEquals(BigDecimal("33.33333333333333"), history("3", "4").changePercent)
    }

    @Test
    fun `there is no change with fewer than two points`() {
        assertNull(history().changePercent)
        assertNull(history("1.10").changePercent)
    }

    @Test
    fun `there is no change when the first rate is zero`() {
        assertNull(history("0.00", "1.10").changePercent)
    }
}
