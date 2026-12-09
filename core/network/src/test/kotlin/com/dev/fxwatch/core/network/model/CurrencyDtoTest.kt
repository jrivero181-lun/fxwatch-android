package com.dev.fxwatch.core.network.model

import com.dev.fxwatch.core.network.di.NetworkModule
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Test

class CurrencyDtoTest {
    private val json: Json = NetworkModule.provideJson()

    private fun decode(vararg objects: JsonObject): List<CurrencyDto> = json.decodeFromString(objects.toList().toBody())

    @Test
    fun `decodes currencies and ignores unknown fields`() {
        val crypto = currencyDto(isoCode = "AAVE", isoNumeric = null, name = "Aave", symbol = "AAVE", type = "crypto")
        val fiat = currencyDto(isoCode = "ALL", isoNumeric = "008", name = "Albanian Lek", symbol = "L")

        val decoded = decode(
            crypto.toJson().with("start_date" to JsonPrimitive("2020-10-10")),
            fiat.toJson().with("end_date" to JsonPrimitive("2026-12-09"))
        )

        assertEquals(listOf(crypto, fiat), decoded)
    }

    @Test
    fun `optional fields may be missing`() {
        val metal = currencyDto(isoCode = "XAU", isoNumeric = null, name = "Gold", symbol = null, type = "metal")

        val decoded = decode(metal.toJson().without("iso_numeric", "symbol"))

        assertEquals(listOf(metal), decoded)
    }

    @Test(expected = SerializationException::class)
    fun `a missing required field is a serialization error`() {
        decode(currencyDto().toJson().without("name"))
    }
}
