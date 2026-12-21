package com.dev.fxwatch.feature.converter

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dev.fxwatch.core.domain.result.fold
import com.dev.fxwatch.core.domain.usecase.GetCurrenciesUseCase
import com.dev.fxwatch.core.domain.usecase.GetLatestRatesUseCase
import com.dev.fxwatch.feature.converter.ConverterAction.LoadFailed
import com.dev.fxwatch.feature.converter.ConverterAction.LoadStarted
import com.dev.fxwatch.feature.converter.ConverterAction.Loaded
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel(assistedFactory = ConverterViewModel.Factory::class)
class ConverterViewModel @AssistedInject constructor(
    @Assisted initialTo: String?,
    private val getCurrencies: GetCurrenciesUseCase,
    private val getLatestRates: GetLatestRatesUseCase,
    private val reducer: ConverterReducer
) : ViewModel() {

    private val _state = MutableStateFlow(
        ConverterState().let { state -> if (initialTo != null) state.copy(to = initialTo) else state }
    )
    val state: StateFlow<ConverterState> = _state.asStateFlow()

    private val _effects = Channel<ConverterEffect>(Channel.BUFFERED)
    val effects: Flow<ConverterEffect> = _effects.receiveAsFlow()

    init {
        load()
    }

    fun onIntent(intent: ConverterIntent) {
        dispatch(intent)
        if (intent == ConverterIntent.Retry) load()
    }

    private fun load() {
        viewModelScope.launch {
            dispatch(LoadStarted)
            val currencies = async { getCurrencies() }
            val rates = async { getLatestRates(RATES_BASE) }
            val result = currencies.await().fold(
                onSuccess = { cachedCurrencies ->
                    rates.await().fold(
                        onSuccess = { cachedRates ->
                            Loaded(
                                currencies = cachedCurrencies.data,
                                rates = cachedRates.data,
                                refreshError = cachedCurrencies.refreshError ?: cachedRates.refreshError
                            )
                        },
                        onFailure = ::LoadFailed
                    )
                },
                onFailure = ::LoadFailed
            )
            dispatch(result)
        }
    }

    private fun dispatch(action: ConverterAction) {
        var effects = emptyList<ConverterEffect>()
        _state.update { state -> reducer.reduce(state, action).also { effects = it.effects }.state }
        effects.forEach { _effects.trySend(it) }
    }

    @AssistedFactory
    interface Factory {
        fun create(initialTo: String?): ConverterViewModel
    }

    private companion object {
        // One USD-based load serves every pair through cross rates.
        const val RATES_BASE = "USD"
    }
}
