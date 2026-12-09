package com.dev.fxwatch.core.data.mapper

import com.dev.fxwatch.core.data.rateDto
import com.dev.fxwatch.core.data.rateEntity
import com.dev.fxwatch.core.domain.model.ExchangeRate
import com.dev.fxwatch.core.domain.model.RatePoint
import java.math.BigDecimal
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class RateMappersTest {
    private val date = LocalDate.of(2026, 12, 8)
    private val rate = BigDecimal("0.012244")

    @Test
    fun `dto to entity parses the date and keeps the exact rate`() {
        val entity = rateDto(date = date, quote = "AAVE", rate = rate).toEntity()

        assertEquals(rateEntity(quote = "AAVE", date = date, rate = rate), entity)
    }

    @Test
    fun `entity to domain keeps every field`() {
        val exchangeRate = rateEntity(quote = "AAVE", date = date, rate = rate).toDomain()

        assertEquals(ExchangeRate(date = date, base = "EUR", quote = "AAVE", rate = rate), exchangeRate)
    }

    @Test
    fun `entity to rate point keeps date and rate`() {
        assertEquals(RatePoint(date = date, rate = rate), rateEntity(date = date, rate = rate).toRatePoint())
    }
}
