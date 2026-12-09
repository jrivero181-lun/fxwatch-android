package com.dev.fxwatch.core.data

import com.dev.fxwatch.core.database.model.CurrencyEntity
import com.dev.fxwatch.core.database.model.RateEntity
import com.dev.fxwatch.core.network.model.CurrencyDto
import com.dev.fxwatch.core.network.model.RateDto
import java.math.BigDecimal
import java.time.LocalDate
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.HttpException
import retrofit2.Response

internal val DEFAULT_DATE: LocalDate = LocalDate.of(2026, 12, 9)

internal fun rateDto(
    date: LocalDate = DEFAULT_DATE,
    base: String = "EUR",
    quote: String = "USD",
    rate: BigDecimal = BigDecimal("1.0825")
) = RateDto(date = date.toString(), base = base, quote = quote, rate = rate)

internal fun currencyDto(
    isoCode: String = "USD",
    isoNumeric: String? = "840",
    name: String = "United States Dollar",
    symbol: String? = "$",
    type: String = "currency"
) = CurrencyDto(isoCode = isoCode, isoNumeric = isoNumeric, name = name, symbol = symbol, type = type)

internal fun rateEntity(
    base: String = "EUR",
    quote: String = "USD",
    date: LocalDate = DEFAULT_DATE,
    rate: BigDecimal = BigDecimal("1.0825")
) = RateEntity(base = base, quote = quote, date = date, rate = rate)

internal fun currencyEntity(
    code: String = "USD",
    name: String = "United States Dollar",
    symbol: String? = "$",
    type: String = "currency",
    isoNumeric: Int? = 840
) = CurrencyEntity(code = code, name = name, symbol = symbol, type = type, isoNumeric = isoNumeric)

internal fun httpException(code: Int) = HttpException(Response.error<Unit>(code, "".toResponseBody()))
