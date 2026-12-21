package com.dev.fxwatch.feature.rates.list

import com.dev.fxwatch.core.domain.result.DomainError
import java.math.BigDecimal

data class RatesUiState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val loadError: DomainError? = null,
    val refreshError: DomainError? = null,
    val favoriteError: DomainError? = null,
    val rates: List<RateItem> = emptyList(),
    val filter: RatesFilter = RatesFilter.ALL,
    // The search already applied to rates; the text field reads RatesViewModel.query instead.
    val query: String = ""
)

enum class RatesFilter { ALL, FAVORITES }

data class RateItem(val code: String, val name: String, val rate: BigDecimal, val isFavorite: Boolean)
