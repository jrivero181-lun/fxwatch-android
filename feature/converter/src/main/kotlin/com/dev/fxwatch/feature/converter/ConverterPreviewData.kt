package com.dev.fxwatch.feature.converter

import com.dev.fxwatch.core.domain.model.Currency
import com.dev.fxwatch.core.domain.model.CurrencyType
import com.dev.fxwatch.core.domain.model.ExchangeRate
import java.math.BigDecimal
import java.time.LocalDate

private val previewCurrencies = listOf("EUR" to "Euro", "GBP" to "British Pound", "USD" to "US Dollar").map {
    Currency(code = it.first, name = it.second, symbol = null, type = CurrencyType.FIAT)
}

private val previewRates = listOf("GBP" to "0.85", "USD" to "1.1").map {
    ExchangeRate(LocalDate.of(2026, 12, 15), "EUR", it.first, BigDecimal(it.second))
}

internal val previewResultState = ConverterState(
    isLoading = false,
    currencies = previewCurrencies,
    rates = previewRates,
    amountInput = "1250,5",
    result = BigDecimal("1375.55")
)
