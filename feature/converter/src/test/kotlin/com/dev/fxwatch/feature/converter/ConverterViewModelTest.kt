package com.dev.fxwatch.feature.converter

import app.cash.turbine.test
import com.dev.fxwatch.core.domain.model.Currency
import com.dev.fxwatch.core.domain.model.CurrencyType
import com.dev.fxwatch.core.domain.model.ExchangeRate
import com.dev.fxwatch.core.domain.result.DomainError
import com.dev.fxwatch.core.domain.usecase.ConvertAmountUseCase
import com.dev.fxwatch.core.domain.usecase.GetCurrenciesUseCase
import com.dev.fxwatch.core.domain.usecase.GetLatestRatesUseCase
import com.dev.fxwatch.core.testing.MainDispatcherRule
import com.dev.fxwatch.core.testing.repository.FakeRatesRepository
import java.math.BigDecimal
import java.time.LocalDate
import java.util.Locale
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ConverterViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(StandardTestDispatcher())

    private fun currency(code: String) = Currency(
        code = code,
        name = "$code name",
        symbol = null,
        type = CurrencyType.OTHER
    )

    private fun rate(quote: String, value: String) =
        ExchangeRate(LocalDate.of(2026, 12, 15), "USD", quote, BigDecimal(value))

    private val rates = listOf(rate("COP", "3912.5"), rate("EUR", "0.92"), rate("GBP", "0.79"))
    private val currencies = listOf(currency("COP"), currency("EUR"), currency("GBP"), currency("USD"))

    private val repository = FakeRatesRepository().apply {
        currencies = this@ConverterViewModelTest.currencies
        latestRates = mapOf("USD" to rates)
    }

    private fun viewModel(initialTo: String? = null) = ConverterViewModel(
        initialTo = initialTo,
        getCurrencies = GetCurrenciesUseCase(repository) { Locale.US },
        getLatestRates = GetLatestRatesUseCase(repository),
        reducer = ConverterReducer(ConvertAmountUseCase())
    )

    @Test
    fun `starts loading and then holds the rates and currencies`() = runTest {
        viewModel().state.test {
            assertTrue(awaitItem().isLoading)

            val loaded = awaitItem()
            assertFalse(loaded.isLoading)
            assertEquals(rates, loaded.rates)
            assertEquals(currencies, loaded.currencies)
        }
    }

    @Test
    fun `initialTo starts the converter from USD to that currency`() = runTest {
        val state = viewModel(initialTo = "EUR").state.value

        assertEquals("USD", state.from)
        assertEquals("EUR", state.to)
    }

    @Test
    fun `without initialTo the converter starts from USD to COP`() = runTest {
        val state = viewModel(initialTo = null).state.value

        assertEquals("USD", state.from)
        assertEquals("COP", state.to)
    }

    @Test
    fun `once loaded, 100 USD are converted to COP with the rate shown`() = runTest {
        val viewModel = viewModel()
        advanceUntilIdle()

        val state = viewModel.state.value
        assertEquals("100", state.amountInput)
        assertEquals(0, BigDecimal("391250").compareTo(state.result))
        assertEquals(0, BigDecimal("3912.5").compareTo(state.rate))
    }

    @Test
    fun `SelectQuickAmount emits HideKeyboard`() = runTest {
        val viewModel = viewModel()
        advanceUntilIdle()

        viewModel.effects.test {
            viewModel.onIntent(ConverterIntent.SelectQuickAmount(500))

            assertEquals(ConverterEffect.HideKeyboard, awaitItem())
        }
        assertEquals(500, viewModel.state.value.selectedQuickAmount)
    }

    @Test
    fun `a refresh error emits a single ShowRefreshError`() = runTest {
        repository.refreshError = DomainError.Network
        val viewModel = viewModel()

        viewModel.effects.test {
            assertEquals(ConverterEffect.ShowRefreshError(DomainError.Network), awaitItem())
            expectNoEvents()
        }
    }

    @Test
    fun `a load error is kept in the state and Retry loads the data once it is gone`() = runTest {
        repository.error = DomainError.Server(503)
        val viewModel = viewModel()
        advanceUntilIdle()
        assertEquals(DomainError.Server(503), viewModel.state.value.loadError)

        repository.error = null
        viewModel.onIntent(ConverterIntent.Retry)
        advanceUntilIdle()

        val state = viewModel.state.value
        assertNull(state.loadError)
        assertFalse(state.isLoading)
        assertEquals(rates, state.rates)
    }

    @Test
    fun `SwapCurrencies emits HideKeyboard`() = runTest {
        val viewModel = viewModel()
        advanceUntilIdle()

        viewModel.effects.test {
            viewModel.onIntent(ConverterIntent.SwapCurrencies)

            assertEquals(ConverterEffect.HideKeyboard, awaitItem())
        }
    }
}
