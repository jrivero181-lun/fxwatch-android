package com.dev.fxwatch.core.network.model

import com.dev.fxwatch.core.network.di.NetworkModule
import java.math.BigDecimal
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonArray
import org.junit.Assert.assertEquals
import org.junit.Test

class RateDtoTest {
    private val json: Json = NetworkModule.provideJson()

    private fun decode(vararg objects: JsonObject): List<RateDto> = json.decodeFromString(objects.toList().toBody())

    @Test
    fun `decodes latest rates with a different date per quote`() {
        val expected = listOf(
            rateDto(date = "2026-12-08", quote = "AAVE", rate = BigDecimal("0.012244")),
            rateDto(date = "2026-12-09", quote = "AED", rate = BigDecimal("3.9889"))
        )

        assertEquals(expected, decode(*expected.map { it.toJson() }.toTypedArray()))
    }

    @Test
    fun `decodes a history range`() {
        val expected = listOf(
            rateDto(date = "2026-12-01", rate = BigDecimal("1.0906")),
            rateDto(date = "2026-12-02", rate = BigDecimal("1.0883"))
        )

        assertEquals(expected, decode(*expected.map { it.toJson() }.toTypedArray()))
    }

    @Test
    fun `keeps every digit and the scale of the rate`() {
        val digits = "168.123456789012345678900"

        val rate = decode(rateDto(rate = BigDecimal(digits)).toJson()).single().rate

        assertEquals(digits, rate.toPlainString())
        assertEquals(21, rate.scale())
    }

    @Test
    fun `ignores fields the DTO does not model`() {
        val dto = rateDto()

        val decoded = decode(dto.toJson().with("providers" to buildJsonArray { add("ECB") }))

        assertEquals(listOf(dto), decoded)
    }

    @Test(expected = SerializationException::class)
    fun `a non-numeric rate is a serialization error`() {
        decode(rateDto().toJson().with("rate" to JsonPrimitive("abc")))
    }

    @Test(expected = SerializationException::class)
    fun `a null rate is a serialization error`() {
        decode(rateDto().toJson().with("rate" to JsonNull))
    }

    @Test
    fun `encodes the rate as an unquoted number`() {
        val dto = rateDto(rate = BigDecimal("1.0800"))

        assertEquals(dto.toJson().toString(), json.encodeToString(RateDto.serializer(), dto))
    }
}
