package com.dev.fxwatch.feature.rates.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dev.fxwatch.core.domain.model.HistoryPeriod
import com.dev.fxwatch.core.domain.result.fold
import com.dev.fxwatch.core.domain.usecase.GetRateHistoryUseCase
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel(assistedFactory = RateDetailViewModel.Factory::class)
class RateDetailViewModel @AssistedInject constructor(
    @Assisted private val quote: String,
    private val getRateHistory: GetRateHistoryUseCase
) : ViewModel() {

    private val _state = MutableStateFlow(RateDetailUiState(quote))
    val state: StateFlow<RateDetailUiState> = _state.asStateFlow()

    private var loadJob: Job? = null

    init {
        load(_state.value.period)
    }

    fun onPeriodSelected(period: HistoryPeriod) {
        if (period != _state.value.period) load(period)
    }

    fun onRetry() = load(_state.value.period)

    private fun load(period: HistoryPeriod) {
        loadJob?.cancel()
        _state.value = RateDetailUiState(quote, period)
        loadJob = viewModelScope.launch {
            val result = getRateHistory(RATES_BASE, quote, period)
            _state.update { state ->
                result.fold(
                    onSuccess = {
                        state.copy(isLoading = false, refreshError = it.refreshError, history = it.data)
                    },
                    onFailure = { state.copy(isLoading = false, loadError = it) }
                )
            }
        }
    }

    @AssistedFactory
    interface Factory {
        fun create(quote: String): RateDetailViewModel
    }

    private companion object {
        const val RATES_BASE = "USD"
    }
}
