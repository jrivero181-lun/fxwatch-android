package com.dev.fxwatch.feature.rates

import com.dev.fxwatch.core.domain.model.RateHistory
import com.dev.fxwatch.core.domain.model.RatePoint
import com.dev.fxwatch.core.domain.result.DomainError
import com.dev.fxwatch.feature.rates.detail.RateDetailUiState
import com.dev.fxwatch.feature.rates.list.RateItem
import com.dev.fxwatch.feature.rates.list.RatesUiState
import java.math.BigDecimal
import java.time.LocalDate

internal val previewRateItem = RateItem("EUR", "Euro", BigDecimal("0.92231"), isFavorite = true)

internal val previewRatesState = RatesUiState(
    isLoading = false,
    refreshError = DomainError.Network,
    rates = listOf(
        previewRateItem,
        RateItem("BTC", "Bitcoin", BigDecimal("0.000010532"), isFavorite = false),
        RateItem("GBP", "Libra esterlina", BigDecimal("0.7891"), isFavorite = false)
    )
)

private val previewValues = listOf("3950.2", "3934.75", "3961.1", "3925.4", "3918.05", "3912.5")

internal val previewPoints = previewValues.mapIndexed { index, rate ->
    RatePoint(LocalDate.of(2026, 11, 20).plusDays(index * 5L), BigDecimal(rate))
}

internal val previewDetailState = RateDetailUiState(
    quote = "COP",
    isLoading = false,
    refreshError = DomainError.Network,
    history = RateHistory(base = "USD", quote = "COP", points = previewPoints)
)
