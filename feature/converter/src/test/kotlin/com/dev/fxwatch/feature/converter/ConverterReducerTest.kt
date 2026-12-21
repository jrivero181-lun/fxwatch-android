package com.dev.fxwatch.feature.converter

import com.dev.fxwatch.core.domain.model.Currency
import com.dev.fxwatch.core.domain.model.CurrencyType
import com.dev.fxwatch.core.domain.model.ExchangeRate
import com.dev.fxwatch.core.domain.result.DomainError
import com.dev.fxwatch.core.domain.usecase.ConvertAmountUseCase
import com.dev.fxwatch.feature.converter.ConverterAction.LoadFailed
import com.dev.fxwatch.feature.converter.ConverterAction.LoadStarted
import com.dev.fxwatch.feature.converter.ConverterAction.Loaded
import com.dev.fxwatch.feature.converter.ConverterEffect.HideKeyboard
import com.dev.fxwatch.feature.converter.ConverterEffect.ShowRefreshError
import com.dev.fxwatch.feature.converter.ConverterIntent.AmountChanged
import com.dev.fxwatch.feature.converter.ConverterIntent.Retry
import com.dev.fxwatch.feature.converter.ConverterIntent.SelectFrom
import com.dev.fxwatch.feature.converter.ConverterIntent.SelectTo
import com.dev.fxwatch.feature.converter.ConverterIntent.SwapCurrencies
import java.math.BigDecimal
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ConverterReducerTest {

    private val reducer = ConverterReducer(ConvertAmountUseCase())

    private fun currency(code: String) = Currency(
        code = code,
        name = "$code name",
        symbol = null,
        type = CurrencyType.FIAT
    )

    private fun rate(quote: String, value: String, base: String = "USD") =
        ExchangeRate(LocalDate.of(2026, 12, 15), base, quote, BigDecimal(value))

    private val rates = listOf(rate("EUR", "1.1"), rate("GBP", "0.5"))
    private val currencies = listOf(currency("USD"), currency("GBP"), currency("EUR"))

    private fun loadedState(amountInput: String = "", from: String = "USD", to: String = "EUR") = ConverterState(
        isLoading = false,
        currencies = currencies,
        rates = rates,
        from = from,
        to = to,
        amountInput = amountInput
    )

    /** Compares by value, ignoring scale (`11.55` == `11.550`). */
    private fun assertResult(expected: String, state: ConverterState) {
        val result = checkNotNull(state.result) { "Expected a result but was ${state.conversionError}" }
        assertEquals("Expected $expected but was $result", 0, BigDecimal(expected).compareTo(result))
        assertNull(state.conversionError)
    }

    @Test
    fun `LoadStarted sets loading and clears the load error`() {
        val state = ConverterState(isLoading = false, loadError = DomainError.Network)

        val update = reducer.reduce(state, LoadStarted)

        assertEquals(ConverterUpdate(state.copy(isLoading = true, loadError = null)), update)
    }

    @Test
    fun `Loaded with refreshError stops loading, keeps the rates and emits ShowRefreshError`() {
        val update = reducer.reduce(ConverterState(), Loaded(currencies, rates, DomainError.Network))

        assertFalse(update.state.isLoading)
        assertEquals(rates, update.state.rates)
        assertEquals(listOf(ShowRefreshError(DomainError.Network)), update.effects)
    }

    @Test
    fun `Loaded without refreshError emits no effects`() {
        val update = reducer.reduce(ConverterState(), Loaded(currencies, rates, null))

        assertFalse(update.state.isLoading)
        assertTrue(update.effects.isEmpty())
    }

    @Test
    fun `Loaded keeps only the currencies with a rate, base included`() {
        val all = listOf(currency("USD"), currency("GBP"), currency("JPY"), currency("EUR"))

        val update = reducer.reduce(ConverterState(), Loaded(all, rates, null))

        assertEquals(listOf("USD", "GBP", "EUR"), update.state.currencies.map { it.code })
    }

    @Test
    fun `Loaded recalculates the result of a typed amount`() {
        val state = ConverterState(amountInput = "10", from = "USD", to = "EUR")

        val update = reducer.reduce(state, Loaded(currencies, rates, null))

        assertResult("11", update.state)
    }

    @Test
    fun `LoadFailed stops loading and keeps the error`() {
        val update = reducer.reduce(ConverterState(), LoadFailed(DomainError.Server(503)))

        assertFalse(update.state.isLoading)
        assertEquals(DomainError.Server(503), update.state.loadError)
    }

    @Test
    fun `AmountChanged with a comma decimal converts USD to EUR`() {
        val update = reducer.reduce(loadedState(), AmountChanged("10,5"))

        assertEquals("10,5", update.state.amountInput)
        assertResult("11.55", update.state)
        assertTrue(update.effects.isEmpty())
    }

    @Test
    fun `AmountChanged accepts up to 12 integer digits and 2 decimals`() {
        val update = reducer.reduce(loadedState(), AmountChanged("123456789012.34"))

        assertEquals("123456789012.34", update.state.amountInput)
    }

    @Test
    fun `AmountChanged with a trailing separator keeps the text`() {
        val update = reducer.reduce(loadedState(), AmountChanged("10,"))

        assertEquals("10,", update.state.amountInput)
        assertResult("11", update.state)
    }

    @Test
    fun `AmountChanged with invalid text leaves the state unchanged`() {
        val state = reducer.reduce(loadedState(), AmountChanged("10")).state

        listOf("1.234", "abc", "1234567890123", "1,2.3", "-5").forEach { text ->
            assertEquals("Input $text", ConverterUpdate(state), reducer.reduce(state, AmountChanged(text)))
        }
    }

    @Test
    fun `AmountChanged with empty text clears the result and the error`() {
        val state = reducer.reduce(loadedState(), AmountChanged("10")).state

        val update = reducer.reduce(state, AmountChanged(""))

        assertEquals("", update.state.amountInput)
        assertNull(update.state.result)
        assertNull(update.state.conversionError)
    }

    @Test
    fun `AmountChanged without rates leaves no result`() {
        val update = reducer.reduce(ConverterState(), AmountChanged("10"))

        assertEquals("10", update.state.amountInput)
        assertNull(update.state.result)
        assertNull(update.state.conversionError)
    }

    @Test
    fun `SwapCurrencies swaps from and to, recalculates and emits HideKeyboard`() {
        val update = reducer.reduce(loadedState(amountInput = "11"), SwapCurrencies)

        assertEquals("EUR", update.state.from)
        assertEquals("USD", update.state.to)
        assertResult("10", update.state)
        assertEquals(listOf(HideKeyboard), update.effects)
    }

    @Test
    fun `SelectFrom changes the source currency, recalculates and emits HideKeyboard`() {
        val update = reducer.reduce(loadedState(amountInput = "10"), SelectFrom("GBP"))

        assertEquals("GBP", update.state.from)
        assertResult("22", update.state)
        assertEquals(listOf(HideKeyboard), update.effects)
    }

    @Test
    fun `SelectTo changes the target currency, recalculates and emits HideKeyboard`() {
        val update = reducer.reduce(loadedState(amountInput = "10"), SelectTo("GBP"))

        assertEquals("GBP", update.state.to)
        assertResult("5", update.state)
        assertEquals(listOf(HideKeyboard), update.effects)
    }

    @Test
    fun `a currency without a rate leaves no result and sets RateUnavailable`() {
        val update = reducer.reduce(loadedState(amountInput = "10"), SelectTo("JPY"))

        assertNull(update.state.result)
        assertEquals(DomainError.RateUnavailable("JPY"), update.state.conversionError)
    }

    @Test
    fun `a valid conversion clears a previous conversion error`() {
        val state = reducer.reduce(loadedState(amountInput = "10"), SelectTo("JPY")).state

        val update = reducer.reduce(state, SelectTo("EUR"))

        assertResult("11", update.state)
    }

    @Test
    fun `Retry leaves the state unchanged`() {
        val state = loadedState(amountInput = "10")

        assertEquals(ConverterUpdate(state), reducer.reduce(state, Retry))
    }
}
