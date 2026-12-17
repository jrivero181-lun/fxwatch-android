package com.dev.fxwatch.feature.rates.detail

import com.dev.fxwatch.core.domain.model.HistoryPeriod
import com.dev.fxwatch.core.domain.model.RateHistory
import com.dev.fxwatch.core.domain.result.DomainError

data class RateDetailUiState(
    val quote: String,
    val period: HistoryPeriod = HistoryPeriod.MONTH,
    val isLoading: Boolean = true,
    val loadError: DomainError? = null,
    val refreshError: DomainError.Data? = null,
    val history: RateHistory? = null
)
