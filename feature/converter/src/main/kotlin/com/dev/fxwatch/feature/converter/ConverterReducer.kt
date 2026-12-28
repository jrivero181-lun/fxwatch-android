package com.dev.fxwatch.feature.converter

import com.dev.fxwatch.core.domain.result.DomainError
import com.dev.fxwatch.core.domain.result.DomainResult
import com.dev.fxwatch.core.domain.usecase.ConvertAmountUseCase
import com.dev.fxwatch.feature.converter.ConverterAction.LoadFailed
import com.dev.fxwatch.feature.converter.ConverterAction.LoadStarted
import com.dev.fxwatch.feature.converter.ConverterAction.Loaded
import com.dev.fxwatch.feature.converter.ConverterIntent.AmountChanged
import com.dev.fxwatch.feature.converter.ConverterIntent.Retry
import com.dev.fxwatch.feature.converter.ConverterIntent.SelectFrom
import com.dev.fxwatch.feature.converter.ConverterIntent.SelectQuickAmount
import com.dev.fxwatch.feature.converter.ConverterIntent.SelectTo
import com.dev.fxwatch.feature.converter.ConverterIntent.SwapCurrencies
import java.math.BigDecimal
import javax.inject.Inject

class ConverterReducer @Inject constructor(private val convertAmount: ConvertAmountUseCase) {

    fun reduce(state: ConverterState, action: ConverterAction): ConverterUpdate = when (action) {
        LoadStarted -> ConverterUpdate(state.copy(isLoading = true, loadError = null))
        is Loaded -> reduceLoaded(state, action)
        is LoadFailed -> ConverterUpdate(state.copy(isLoading = false, loadError = action.error))
        is AmountChanged ->
            if (action.text.isEmpty() || ValidAmount.matches(action.text)) {
                ConverterUpdate(state.copy(amountInput = action.text).recalculated())
            } else {
                ConverterUpdate(state)
            }
        is SelectFrom -> hidingKeyboard(state.copy(from = action.code))
        is SelectTo -> hidingKeyboard(state.copy(to = action.code))
        SwapCurrencies -> hidingKeyboard(state.copy(from = state.to, to = state.from))
        is SelectQuickAmount -> ConverterUpdate(
            state.copy(amountInput = action.amount.toString()).recalculated(),
            listOf(ConverterEffect.HideKeyboard)
        )
        Retry -> ConverterUpdate(state)
    }

    private fun reduceLoaded(state: ConverterState, action: Loaded): ConverterUpdate {
        val codesWithRate = action.rates.flatMap { listOf(it.base, it.quote) }.toSet()
        val loaded = state.copy(
            isLoading = false,
            loadError = null,
            rates = action.rates,
            currencies = action.currencies.filter { it.code in codesWithRate }
        )
        val effects = listOfNotNull(action.refreshError?.let(ConverterEffect::ShowRefreshError))
        return ConverterUpdate(loaded.withRate().recalculated(), effects)
    }

    private fun hidingKeyboard(state: ConverterState) =
        ConverterUpdate(state.withRate().recalculated(), listOf(ConverterEffect.HideKeyboard))

    private fun ConverterState.withRate(): ConverterState {
        if (rates.isEmpty()) return copy(rate = null)
        return copy(rate = (convertAmount(BigDecimal.ONE, from, to, rates) as? DomainResult.Success)?.data)
    }

    private fun ConverterState.recalculated(): ConverterState {
        // An empty amount still converts zero, so a pair without a rate shows its error
        val amount = if (amountInput.isEmpty()) BigDecimal.ZERO else BigDecimal(amountInput.replace(',', '.'))
        return when (val converted = convertAmount(amount, from, to, rates)) {
            is DomainResult.Success ->
                copy(result = converted.data.takeIf { amountInput.isNotEmpty() }, conversionError = null)
            is DomainResult.Failure -> copy(result = null, conversionError = converted.error as? DomainError.Validation)
        }
    }

    private companion object {
        // Up to 12 integer digits (at least one), an optional `,` or `.` and up to 2 decimals.
        val ValidAmount = Regex("""\d{1,12}([.,]\d{0,2})?""")
    }
}
