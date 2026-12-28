package com.dev.fxwatch.feature.converter

import com.dev.fxwatch.core.domain.model.Currency
import com.dev.fxwatch.core.domain.model.ExchangeRate
import com.dev.fxwatch.core.domain.result.DomainError
import java.math.BigDecimal

// What the UI sends
sealed interface ConverterIntent : ConverterAction {
    data class AmountChanged(val text: String) : ConverterIntent
    data class SelectFrom(val code: String) : ConverterIntent
    data class SelectTo(val code: String) : ConverterIntent
    data object SwapCurrencies : ConverterIntent
    data class SelectQuickAmount(val amount: Int) : ConverterIntent
    data object Retry : ConverterIntent
}

// Everything the reducer receives: intents and load results
sealed interface ConverterAction {
    data object LoadStarted : ConverterAction
    data class Loaded(
        val currencies: List<Currency>,
        val rates: List<ExchangeRate>,
        val refreshError: DomainError.Data?
    ) : ConverterAction
    data class LoadFailed(val error: DomainError) : ConverterAction
}

data class ConverterState(
    val isLoading: Boolean = true,
    val loadError: DomainError? = null,
    val currencies: List<Currency> = emptyList(),
    val rates: List<ExchangeRate> = emptyList(),
    val from: String = "USD",
    val to: String = "COP",
    val amountInput: String = "100",
    val result: BigDecimal? = null,
    // What one unit of `from` is worth in `to`
    val rate: BigDecimal? = null,
    val conversionError: DomainError.Validation? = null
) {
    val selectedQuickAmount: Int?
        get() {
            val amount = amountInput.replace(',', '.').toBigDecimalOrNull() ?: return null
            return QuickAmounts.firstOrNull { BigDecimal(it).compareTo(amount) == 0 }
        }

    companion object {
        val QuickAmounts = listOf(50, 100, 500, 1000)
    }
}

sealed interface ConverterEffect {
    data class ShowRefreshError(val error: DomainError.Data) : ConverterEffect
    data object HideKeyboard : ConverterEffect
}

data class ConverterUpdate(val state: ConverterState, val effects: List<ConverterEffect> = emptyList())
