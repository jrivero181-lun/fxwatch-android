package com.dev.fxwatch.feature.rates

import com.dev.fxwatch.core.domain.result.DomainError
import com.dev.fxwatch.feature.rates.list.RateItem
import com.dev.fxwatch.feature.rates.list.RatesUiState
import java.math.BigDecimal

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
