package com.dev.fxwatch.feature.rates.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dev.fxwatch.core.domain.model.Cached
import com.dev.fxwatch.core.domain.model.Currency
import com.dev.fxwatch.core.domain.model.ExchangeRate
import com.dev.fxwatch.core.domain.result.DomainError
import com.dev.fxwatch.core.domain.result.errorOrNull
import com.dev.fxwatch.core.domain.result.fold
import com.dev.fxwatch.core.domain.usecase.GetCurrenciesUseCase
import com.dev.fxwatch.core.domain.usecase.GetLatestRatesUseCase
import com.dev.fxwatch.core.domain.usecase.ObserveFavoritesUseCase
import com.dev.fxwatch.core.domain.usecase.ToggleFavoriteUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class RatesViewModel @Inject constructor(
    private val getCurrencies: GetCurrenciesUseCase,
    private val getLatestRates: GetLatestRatesUseCase,
    private val toggleFavorite: ToggleFavoriteUseCase,
    observeFavorites: ObserveFavoritesUseCase
) : ViewModel() {

    private data class Favorites(val codes: Set<String> = emptySet(), val error: DomainError? = null)

    private val loaded = MutableStateFlow(RatesUiState())
    private val toggleError = MutableStateFlow<DomainError?>(null)

    // A failed read ends the flow: each new value observes the favorites again.
    private val observation = MutableStateFlow(0)

    @OptIn(ExperimentalCoroutinesApi::class)
    private val favorites: Flow<Favorites> = observation.flatMapLatest {
        observeFavorites()
            .map { Favorites(codes = it) }
            .catch { emit(Favorites(error = DomainError.Storage)) }
    }

    val state: StateFlow<RatesUiState> = combine(loaded, favorites, toggleError) { loaded, favorites, toggleError ->
        loaded.copy(
            favoriteError = toggleError ?: favorites.error,
            rates = loaded.rates
                .map { it.copy(isFavorite = it.code in favorites.codes) }
                .sortedWith(compareByDescending<RateItem> { it.isFavorite }.thenBy { it.code })
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), RatesUiState())

    private var loadJob: Job? = null

    init {
        load { it.copy(isLoading = true) }
    }

    fun onRefresh() {
        observeFavoritesAgain()
        load { it.copy(isRefreshing = true) }
    }

    fun onRetry() {
        observeFavoritesAgain()
        load { it.copy(isLoading = true, loadError = null) }
    }

    fun onToggleFavorite(code: String) {
        viewModelScope.launch {
            val error = try {
                toggleFavorite(code).errorOrNull()
            } catch (e: CancellationException) {
                throw e
            } catch (ignored: Exception) {
                DomainError.Storage
            }
            toggleError.value = error
            if (error == null) observeFavoritesAgain()
        }
    }

    private fun observeFavoritesAgain() = observation.update { it + 1 }

    private fun load(start: (RatesUiState) -> RatesUiState) {
        if (loadJob?.isActive == true) return
        loaded.update(start)
        loadJob = viewModelScope.launch {
            val currencies = async { getCurrencies() }
            val rates = async { getLatestRates(RATES_BASE) }
            val cachedCurrencies = currencies.await()
            val cachedRates = rates.await()
            loaded.update { state ->
                cachedCurrencies.fold(
                    onSuccess = { names -> cachedRates.fold({ success(names, it) }, { state.failed(it) }) },
                    onFailure = { state.failed(it) }
                )
            }
        }
    }

    private fun success(currencies: Cached<List<Currency>>, rates: Cached<List<ExchangeRate>>): RatesUiState {
        val names = currencies.data.associate { it.code to it.name }
        return RatesUiState(
            isLoading = false,
            refreshError = currencies.refreshError ?: rates.refreshError,
            rates = rates.data.map { RateItem(it.quote, names[it.quote] ?: it.quote, it.rate, isFavorite = false) }
        )
    }

    private fun RatesUiState.failed(error: DomainError): RatesUiState {
        val finished = copy(isLoading = false, isRefreshing = false)
        return if (rates.isEmpty()) finished.copy(loadError = error) else finished.copy(refreshError = error)
    }

    private companion object {
        const val RATES_BASE = "EUR"
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
