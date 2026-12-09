package com.dev.fxwatch.core.network.model

import java.math.BigDecimal
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

internal fun rateDto(
    date: String = "2026-12-09",
    base: String = "EUR",
    quote: String = "USD",
    rate: BigDecimal = BigDecimal("1.0825")
) = RateDto(date = date, base = base, quote = quote, rate = rate)

internal fun currencyDto(
    isoCode: String = "USD",
    isoNumeric: String? = "840",
    name: String = "United States Dollar",
    symbol: String? = "$",
    type: String = "currency"
) = CurrencyDto(isoCode = isoCode, isoNumeric = isoNumeric, name = name, symbol = symbol, type = type)

/** Wire format of the API, written by hand so the tests don't rely on the serializer under test. */
internal fun RateDto.toJson(): JsonObject = buildJsonObject {
    put("date", date)
    put("base", base)
    put("quote", quote)
    put("rate", rate)
}

internal fun CurrencyDto.toJson(): JsonObject = buildJsonObject {
    put("iso_code", isoCode)
    put("iso_numeric", isoNumeric)
    put("name", name)
    put("symbol", symbol)
    put("type", type)
}

internal fun JsonObject.with(vararg fields: Pair<String, JsonElement>) = JsonObject(this + fields)

internal fun JsonObject.without(vararg keys: String) = JsonObject(this - keys.toSet())

internal fun List<JsonObject>.toBody(): String = JsonArray(this).toString()
