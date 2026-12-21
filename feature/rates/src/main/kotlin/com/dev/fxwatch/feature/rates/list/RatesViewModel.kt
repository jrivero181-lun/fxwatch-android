package com.dev.fxwatch.feature.rates.list

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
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
import com.dev.fxwatch.core.domain.usecase.MatchesCurrencyQueryUseCase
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
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@HiltViewModel
class RatesViewModel @Inject constructor(
    private val getCurrencies: GetCurrenciesUseCase,
    private val getLatestRates: GetLatestRatesUseCase,
    private val toggleFavorite: ToggleFavoriteUseCase,
    observeFavorites: ObserveFavoritesUseCase,
    private val matchesQuery: MatchesCurrencyQueryUseCase
) : ViewModel() {

    private data class Favorites(val codes: Set<String> = emptySet(), val error: DomainError? = null)

    private val loaded = MutableStateFlow(RatesUiState())
    private val filter = MutableStateFlow(RatesFilter.ALL)
    private val appliedQuery = MutableStateFlow("")

    // Snapshot state, so the search field gets each character in the same frame.
    var query by mutableStateOf("")
        private set
    private val toggleError = MutableStateFlow<DomainError?>(null)

    // A failed read ends the flow: each new value observes the favorites again.
    private val observation = MutableStateFlow(0)

    // After a failed read the stars are not reliable, so a toggle would flip a value the user can't see.
    private var favoritesUnreadable = false

    @OptIn(ExperimentalCoroutinesApi::class)
    private val favorites: Flow<Favorites> = observation.flatMapLatest {
        observeFavorites()
            .map { Favorites(codes = it) }
            .catch { emit(Favorites(error = DomainError.Storage)) }
            .onEach { favoritesUnreadable = it.error != null }
    }

    val state: StateFlow<RatesUiState> = combine(
        loaded,
        favorites,
        toggleError,
        filter,
        appliedQuery
    ) { loaded, favorites, toggleError, filter, query ->
        loaded.copy(
            favoriteError = toggleError ?: favorites.error,
            filter = filter,
            query = query,
            rates = loaded.rates
                .map { it.copy(isFavorite = it.code in favorites.codes) }
                .filter { filter == RatesFilter.ALL || it.isFavorite }
                .filter { matchesQuery(query, it.code, it.name) }
                .sortedWith(compareByDescending<RateItem> { it.isFavorite }.thenBy { it.code })
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), RatesUiState())

    private val toggleMutex = Mutex()
    private var loadJob: Job? = null

    init {
        load { it.copy(isLoading = true) }
    }

    fun onQueryChange(query: String) {
        this.query = query
        appliedQuery.value = query
    }

    fun onFilterSelected(filter: RatesFilter) {
        this.filter.value = filter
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
        if (favoritesUnreadable) {
            observeFavoritesAgain()
            return
        }
        viewModelScope.launch {
            val error = try {
                toggleMutex.withLock { toggleFavorite(code) }.errorOrNull()
            } catch (e: CancellationException) {
                throw e
            } catch (ignored: Exception) {
                DomainError.Storage
            }
            if (error == null) observeFavoritesAgain() else toggleError.value = error
        }
    }

    private fun observeFavoritesAgain() {
        toggleError.value = null
        observation.update { it + 1 }
    }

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
            refreshError = rates.refreshError,
            // Room keeps the last rate of currencies that the API no longer offers.
            rates = rates.data.mapNotNull { rate ->
                names[rate.quote]?.let { RateItem(rate.quote, it, rate.rate, isFavorite = false) }
            }
        )
    }

    private fun RatesUiState.failed(error: DomainError): RatesUiState {
        val finished = copy(isLoading = false, isRefreshing = false)
        return if (rates.isEmpty()) finished.copy(loadError = error) else finished.copy(refreshError = error)
    }

    private companion object {
        const val RATES_BASE = "USD"
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
