package com.dev.fxwatch.feature.converter

import com.dev.fxwatch.core.domain.model.Currency
import com.dev.fxwatch.core.domain.model.CurrencyType
import com.dev.fxwatch.core.domain.model.ExchangeRate
import com.dev.fxwatch.core.domain.result.DomainError
import java.math.BigDecimal
import java.time.LocalDate

internal val previewCurrencies = listOf(
    "COP" to "Peso colombiano",
    "EUR" to "Euro",
    "GBP" to "Libra esterlina",
    "USD" to "Dólar estadounidense"
).map {
    Currency(code = it.first, name = it.second, symbol = null, type = CurrencyType.FIAT)
}

private val previewRates = listOf("COP" to "3912.5", "EUR" to "0.92", "GBP" to "0.79").map {
    ExchangeRate(LocalDate.of(2026, 12, 15), "USD", it.first, BigDecimal(it.second))
}

internal val previewResultState = ConverterState(
    isLoading = false,
    currencies = previewCurrencies,
    rates = previewRates,
    result = BigDecimal("391250"),
    rate = BigDecimal("3912.5")
)

internal val previewEmptyAmountState = previewResultState.copy(amountInput = "", result = null)

internal val previewConversionErrorState = previewResultState.copy(
    to = "JPY",
    result = null,
    rate = null,
    conversionError = DomainError.RateUnavailable("JPY")
)
