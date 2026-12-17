package com.dev.fxwatch.feature.rates

import com.dev.fxwatch.core.domain.model.RateHistory
import com.dev.fxwatch.core.domain.model.RatePoint
import com.dev.fxwatch.core.domain.result.DomainError
import com.dev.fxwatch.feature.rates.detail.RateDetailUiState
import com.dev.fxwatch.feature.rates.list.RateItem
import com.dev.fxwatch.feature.rates.list.RatesUiState
import java.math.BigDecimal
import java.time.LocalDate

internal val previewRateItem = RateItem("USD", "US Dollar", BigDecimal("1.08423"), isFavorite = true)

internal val previewRatesState = RatesUiState(
    isLoading = false,
    refreshError = DomainError.Network,
    rates = listOf(
        previewRateItem,
        RateItem("BTC", "Bitcoin", BigDecimal("0.000012346"), isFavorite = false),
        RateItem("GBP", "British Pound", BigDecimal("0.85"), isFavorite = false)
    )
)

private val previewValues = listOf("1.0712", "1.0698", "1.0755", "1.0731", "1.0802", "1.08423")

internal val previewPoints = previewValues.mapIndexed { index, rate ->
    RatePoint(LocalDate.of(2026, 11, 20).plusDays(index * 5L), BigDecimal(rate))
}

internal val previewDetailState = RateDetailUiState(
    quote = "USD",
    isLoading = false,
    refreshError = DomainError.Network,
    history = RateHistory(base = "EUR", quote = "USD", points = previewPoints)
)
