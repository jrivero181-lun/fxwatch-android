package com.dev.fxwatch.core.data.mapper

import com.dev.fxwatch.core.data.currencyDto
import com.dev.fxwatch.core.data.currencyEntity
import com.dev.fxwatch.core.domain.model.Currency
import com.dev.fxwatch.core.domain.model.CurrencyType
import org.junit.Assert.assertEquals
import org.junit.Test

class CurrencyMappersTest {
    @Test
    fun `dto to entity uses the iso code and parses iso numeric`() {
        assertEquals(currencyEntity(code = "USD", isoNumeric = 840), currencyDto(isoNumeric = "840").toEntity())
    }

    @Test
    fun `iso numeric with leading zeros is parsed`() {
        assertEquals(8, currencyDto(isoNumeric = "008").toEntity().isoNumeric)
    }

    @Test
    fun `null iso numeric stays null`() {
        assertEquals(null, currencyDto(isoNumeric = null).toEntity().isoNumeric)
    }

    @Test
    fun `non-numeric iso numeric is stored as null`() {
        assertEquals(null, currencyDto(isoNumeric = "N/A").toEntity().isoNumeric)
    }

    @Test
    fun `entity to domain keeps every field`() {
        val entity = currencyEntity(code = "ALL", name = "Albanian Lek", symbol = "L", isoNumeric = 8)

        assertEquals(
            Currency(code = "ALL", name = "Albanian Lek", symbol = "L", type = CurrencyType.FIAT, isoNumeric = 8),
            entity.toDomain()
        )
    }

    @Test
    fun `type currency maps to FIAT`() {
        assertEquals(CurrencyType.FIAT, currencyEntity(type = "currency").toDomain().type)
    }

    @Test
    fun `type crypto maps to CRYPTO`() {
        assertEquals(CurrencyType.CRYPTO, currencyEntity(type = "crypto").toDomain().type)
    }

    @Test
    fun `type metal maps to OTHER`() {
        assertEquals(CurrencyType.OTHER, currencyEntity(type = "metal").toDomain().type)
    }

    @Test
    fun `unknown type maps to OTHER`() {
        assertEquals(CurrencyType.OTHER, currencyEntity(type = "commodity").toDomain().type)
    }
}
