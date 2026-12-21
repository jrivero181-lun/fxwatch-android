package com.dev.fxwatch.feature.rates.list

import app.cash.turbine.test
import com.dev.fxwatch.core.domain.repository.FavoritesRepository
import com.dev.fxwatch.core.domain.result.DomainError
import com.dev.fxwatch.core.domain.result.DomainResult
import com.dev.fxwatch.core.domain.usecase.GetCurrenciesUseCase
import com.dev.fxwatch.core.domain.usecase.GetLatestRatesUseCase
import com.dev.fxwatch.core.domain.usecase.MatchesCurrencyQueryUseCase
import com.dev.fxwatch.core.domain.usecase.ObserveFavoritesUseCase
import com.dev.fxwatch.core.domain.usecase.ToggleFavoriteUseCase
import com.dev.fxwatch.core.testing.MainDispatcherRule
import com.dev.fxwatch.core.testing.repository.FakeFavoritesRepository
import com.dev.fxwatch.core.testing.repository.FakeRatesRepository
import com.dev.fxwatch.feature.rates.DelayedRatesRepository
import com.dev.fxwatch.feature.rates.currency
import com.dev.fxwatch.feature.rates.rate
import java.io.IOException
import java.math.BigDecimal
import java.util.Locale
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RatesViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(StandardTestDispatcher())

    private class UnreadableFavoritesRepository(val fake: FakeFavoritesRepository) : FavoritesRepository by fake {
        var readFails = false
        var writeLatency = 0L

        override fun observeFavorites(): Flow<Set<String>> = flow {
            if (readFails) throw IOException()
            emitAll(fake.observeFavorites())
        }

        override suspend fun addFavorite(code: String): DomainResult<Unit> {
            delay(writeLatency)
            return fake.addFavorite(code)
        }
    }

    private val fakeRates = FakeRatesRepository().apply {
        currencies = listOf(currency("USD"), currency("GBP"), currency("JPY"), currency("MXN"))
        latestRates = mapOf("USD" to listOf(rate("GBP", "0.85"), rate("JPY", "160"), rate("MXN", "1.1")))
    }
    private val rates = DelayedRatesRepository(fakeRates)
    private val fakeFavorites = FakeFavoritesRepository()
    private val favorites = UnreadableFavoritesRepository(fakeFavorites)

    private fun viewModel() = RatesViewModel(
        getCurrencies = GetCurrenciesUseCase(rates) { Locale.US },
        getLatestRates = GetLatestRatesUseCase(rates),
        toggleFavorite = ToggleFavoriteUseCase(favorites),
        observeFavorites = ObserveFavoritesUseCase(favorites),
        matchesQuery = MatchesCurrencyQueryUseCase()
    )

    private fun TestScope.loadedViewModel() = viewModel().also { viewModel ->
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.state.collect {} }
        advanceUntilIdle()
    }

    private fun RatesViewModel.codes() = state.value.rates.map { it.code }

    private fun RatesViewModel.favoriteCodes() = state.value.rates.filter { it.isFavorite }.map { it.code }

    @Test
    fun `starts loading and then holds the rates with their names`() = runTest {
        viewModel().state.test {
            assertEquals(RatesUiState(isLoading = true), awaitItem())

            val loaded = awaitItem()
            assertFalse(loaded.isLoading)
            assertEquals(RateItem("GBP", "GBP name", BigDecimal("0.85"), isFavorite = false), loaded.rates.first())
            assertEquals(listOf("GBP", "JPY", "MXN"), loaded.rates.map { it.code })
        }
    }

    @Test
    fun `a rate without a known currency is left out`() = runTest {
        fakeRates.currencies = listOf(currency("GBP"), currency("MXN"))

        assertEquals(listOf("GBP", "MXN"), loadedViewModel().codes())
    }

    @Test
    fun `favorites go first`() = runTest {
        fakeFavorites.addFavorite("MXN")

        assertEquals(listOf("MXN", "GBP", "JPY"), loadedViewModel().codes())
    }

    @Test
    fun `toggling a favorite moves it to the top and back`() = runTest {
        val viewModel = loadedViewModel()

        viewModel.onToggleFavorite("MXN")
        advanceUntilIdle()
        assertEquals(listOf("MXN", "GBP", "JPY"), viewModel.codes())
        assertEquals(listOf("MXN"), viewModel.favoriteCodes())

        viewModel.onToggleFavorite("MXN")
        advanceUntilIdle()
        assertEquals(listOf("GBP", "JPY", "MXN"), viewModel.codes())
        assertEquals(emptyList<String>(), viewModel.favoriteCodes())
    }

    @Test
    fun `two quick toggles leave the favorite as it was`() = runTest {
        val viewModel = loadedViewModel()

        favorites.writeLatency = 100
        viewModel.onToggleFavorite("MXN")
        viewModel.onToggleFavorite("MXN")
        advanceUntilIdle()

        assertEquals(emptyList<String>(), viewModel.favoriteCodes())
    }

    @Test
    fun `refreshing clears the error of a failed toggle`() = runTest {
        val viewModel = loadedViewModel()
        fakeFavorites.error = DomainError.Storage
        viewModel.onToggleFavorite("MXN")
        advanceUntilIdle()
        assertEquals(DomainError.Storage, viewModel.state.value.favoriteError)

        viewModel.onRefresh()
        advanceUntilIdle()

        assertNull(viewModel.state.value.favoriteError)
    }

    @Test
    fun `a failed write sets favoriteError until the next successful toggle`() = runTest {
        val viewModel = loadedViewModel()
        val before = viewModel.state.value

        fakeFavorites.error = DomainError.Storage
        viewModel.onToggleFavorite("MXN")
        advanceUntilIdle()
        assertEquals(before.copy(favoriteError = DomainError.Storage), viewModel.state.value)

        fakeFavorites.error = null
        viewModel.onToggleFavorite("MXN")
        advanceUntilIdle()
        assertNull(viewModel.state.value.favoriteError)
        assertEquals(listOf("MXN"), viewModel.favoriteCodes())
    }

    @Test
    fun `a failed read sets favoriteError and keeps the rates visible`() = runTest {
        favorites.readFails = true

        val state = loadedViewModel().state.value

        assertEquals(DomainError.Storage, state.favoriteError)
        assertEquals(listOf("GBP", "JPY", "MXN"), state.rates.map { it.code })
    }

    @Test
    fun `toggling while favorites can't be read sets favoriteError`() = runTest {
        val viewModel = loadedViewModel()

        favorites.readFails = true
        viewModel.onToggleFavorite("MXN")
        advanceUntilIdle()

        assertEquals(DomainError.Storage, viewModel.state.value.favoriteError)
    }

    @Test
    fun `refreshing observes the favorites again after a failed read`() = runTest {
        fakeFavorites.addFavorite("MXN")
        favorites.readFails = true
        val viewModel = loadedViewModel()

        favorites.readFails = false
        viewModel.onRefresh()
        advanceUntilIdle()

        assertNull(viewModel.state.value.favoriteError)
        assertEquals(listOf("MXN"), viewModel.favoriteCodes())
    }

    @Test
    fun `toggling after a failed read only observes the favorites again`() = runTest {
        fakeFavorites.addFavorite("MXN")
        favorites.readFails = true
        val viewModel = loadedViewModel()

        favorites.readFails = false
        viewModel.onToggleFavorite("MXN")
        advanceUntilIdle()

        assertNull(viewModel.state.value.favoriteError)
        assertEquals(listOf("MXN"), viewModel.favoriteCodes())
    }

    @Test
    fun `refreshing keeps the list visible and ends with the new rates`() = runTest {
        val viewModel = loadedViewModel()
        val before = viewModel.state.value

        rates.latency = 100
        fakeRates.latestRates = mapOf("USD" to listOf(rate("MXN", "1.2")))
        viewModel.onRefresh()
        runCurrent()
        assertEquals(before.copy(isRefreshing = true), viewModel.state.value)

        advanceUntilIdle()
        assertFalse(viewModel.state.value.isRefreshing)
        assertEquals(listOf(BigDecimal("1.2")), viewModel.state.value.rates.map { it.rate })
    }

    @Test
    fun `a load in progress ignores new ones`() = runTest {
        val viewModel = loadedViewModel()

        rates.latency = 100
        viewModel.onRefresh()
        runCurrent()
        viewModel.onRefresh()
        viewModel.onRetry()
        advanceUntilIdle()

        assertEquals(2, rates.latestRatesCalls)
        assertFalse(viewModel.state.value.isLoading)
    }

    @Test
    fun `refreshError stays next to the rates until a successful refresh`() = runTest {
        fakeRates.refreshError = DomainError.Network
        val viewModel = loadedViewModel()
        assertEquals(DomainError.Network, viewModel.state.value.refreshError)
        assertEquals(listOf("GBP", "JPY", "MXN"), viewModel.codes())

        fakeRates.refreshError = null
        viewModel.onRefresh()
        advanceUntilIdle()

        assertNull(viewModel.state.value.refreshError)
    }

    @Test
    fun `fresh rates with cached currencies have no refreshError`() = runTest {
        rates.currenciesRefreshError = DomainError.Server(500)

        val state = loadedViewModel().state.value

        assertNull(state.refreshError)
        assertEquals(listOf("GBP", "JPY", "MXN"), state.rates.map { it.code })
    }

    @Test
    fun `a failed refresh keeps the loaded rates and sets refreshError`() = runTest {
        val viewModel = loadedViewModel()
        val before = viewModel.state.value

        fakeRates.error = DomainError.Storage
        viewModel.onRefresh()
        advanceUntilIdle()

        assertEquals(before.copy(refreshError = DomainError.Storage), viewModel.state.value)
    }

    @Test
    fun `retrying loads the rates once the load error is gone`() = runTest {
        fakeRates.error = DomainError.Server(503)
        val viewModel = loadedViewModel()
        assertEquals(DomainError.Server(503), viewModel.state.value.loadError)
        assertFalse(viewModel.state.value.isLoading)

        fakeRates.error = null
        rates.latency = 100
        viewModel.onRetry()
        runCurrent()
        assertTrue(viewModel.state.value.isLoading)

        advanceUntilIdle()
        assertNull(viewModel.state.value.loadError)
        assertEquals(listOf("GBP", "JPY", "MXN"), viewModel.codes())
    }

    private fun useSpanishNames() {
        fakeRates.currencies = listOf(
            currency("GBP", "Libra esterlina"),
            currency("JPY", "Yen japonés"),
            currency("MXN", "Peso mexicano")
        )
    }

    @Test
    fun `the favorites filter shows only favorites and drops one when it is removed`() = runTest {
        fakeFavorites.addFavorite("JPY")
        fakeFavorites.addFavorite("MXN")
        val viewModel = loadedViewModel()

        viewModel.onFilterSelected(RatesFilter.FAVORITES)
        advanceUntilIdle()
        assertEquals(RatesFilter.FAVORITES, viewModel.state.value.filter)
        assertEquals(listOf("JPY", "MXN"), viewModel.codes())

        viewModel.onToggleFavorite("MXN")
        advanceUntilIdle()
        assertEquals(listOf("JPY"), viewModel.codes())
    }

    @Test
    fun `the search matches codes and names and updates the query at once`() = runTest {
        useSpanishNames()
        val viewModel = loadedViewModel()

        viewModel.onQueryChange("japones")
        assertEquals("japones", viewModel.query)
        advanceUntilIdle()
        assertEquals("japones", viewModel.state.value.query)
        assertEquals(listOf("JPY"), viewModel.codes())

        viewModel.onQueryChange("gbp")
        advanceUntilIdle()
        assertEquals(listOf("GBP"), viewModel.codes())
    }

    @Test
    fun `the search and the filter apply together`() = runTest {
        useSpanishNames()
        fakeFavorites.addFavorite("GBP")
        fakeFavorites.addFavorite("MXN")
        val viewModel = loadedViewModel()

        viewModel.onQueryChange("o")
        advanceUntilIdle()
        assertEquals(listOf("MXN", "JPY"), viewModel.codes())

        viewModel.onFilterSelected(RatesFilter.FAVORITES)
        advanceUntilIdle()
        assertEquals(listOf("MXN"), viewModel.codes())
    }

    @Test
    fun `refreshing and retrying keep the filter and the search`() = runTest {
        useSpanishNames()
        fakeFavorites.addFavorite("MXN")
        val viewModel = loadedViewModel()
        viewModel.onFilterSelected(RatesFilter.FAVORITES)
        viewModel.onQueryChange("peso")

        viewModel.onRefresh()
        advanceUntilIdle()
        viewModel.onRetry()
        advanceUntilIdle()

        assertEquals(RatesFilter.FAVORITES, viewModel.state.value.filter)
        assertEquals("peso", viewModel.query)
        assertEquals(listOf("MXN"), viewModel.codes())
    }

    @Test
    fun `a failed refresh with no search results sets refreshError and keeps loadError null`() = runTest {
        val viewModel = loadedViewModel()
        viewModel.onQueryChange("zzz")
        advanceUntilIdle()
        assertTrue(viewModel.state.value.rates.isEmpty())

        fakeRates.error = DomainError.Storage
        viewModel.onRefresh()
        advanceUntilIdle()

        assertEquals(DomainError.Storage, viewModel.state.value.refreshError)
        assertNull(viewModel.state.value.loadError)
    }
}
