package com.dev.fxwatch.feature.converter

import android.content.res.Resources
import com.dev.fxwatch.core.domain.result.DomainError
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import java.text.NumberFormat
import java.util.Locale

// Same rule as the rates list: features can't share code
private val RATE_PRECISION = MathContext(4, RoundingMode.HALF_EVEN)

internal fun BigDecimal.formatAmount(locale: Locale): String = format(locale, decimals = 2)

// The raw `amountInput` as shown without focus; empty stays empty for the placeholder
internal fun String.formatAmountInput(locale: Locale): String =
    if (isEmpty()) "" else BigDecimal(replace(',', '.')).formatAmount(locale)

internal fun BigDecimal.formatRate(locale: Locale): String {
    val significant = round(RATE_PRECISION).stripTrailingZeros()
    val decimals = significant.scale() - significant.precision() + RATE_PRECISION.precision
    return format(locale, decimals.coerceAtLeast(RATE_PRECISION.precision))
}

internal fun Int.formatQuickAmount(locale: Locale): String = NumberFormat.getIntegerInstance(locale).format(this)

private fun BigDecimal.format(locale: Locale, decimals: Int): String = NumberFormat.getNumberInstance(locale).apply {
    minimumFractionDigits = decimals
    maximumFractionDigits = decimals
    roundingMode = RoundingMode.HALF_EVEN
}.format(this)

internal fun DomainError.message(resources: Resources): String = when (this) {
    DomainError.Network -> resources.getString(R.string.converter_error_network)
    is DomainError.Server -> resources.getString(R.string.converter_error_server)
    DomainError.Storage -> resources.getString(R.string.converter_error_storage)
    is DomainError.UnsupportedCurrency -> resources.getString(R.string.converter_error_unsupported_currency, code)
    is DomainError.Unknown -> resources.getString(R.string.converter_error_unknown)
    DomainError.NegativeAmount -> resources.getString(R.string.converter_error_negative_amount)
    is DomainError.SameCurrency -> resources.getString(R.string.converter_error_same_currency)
    is DomainError.RateUnavailable -> resources.getString(R.string.converter_error_rate_unavailable, code)
}
