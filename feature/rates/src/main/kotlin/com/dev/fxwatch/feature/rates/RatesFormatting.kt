package com.dev.fxwatch.feature.rates

import android.content.res.Resources
import com.dev.fxwatch.core.domain.result.DomainError
import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

private val RATE_PRECISION = MathContext(4, RoundingMode.HALF_EVEN)

internal fun BigDecimal.formatRate(locale: Locale): String {
    val significant = round(RATE_PRECISION).stripTrailingZeros()
    val decimals = significant.scale() - significant.precision() + RATE_PRECISION.precision
    return format(locale, decimals.coerceAtLeast(RATE_PRECISION.precision))
}

internal fun BigDecimal.formatChange(locale: Locale): String {
    val rounded = roundChange()
    val sign = if (rounded.signum() > 0) "+" else ""
    return "$sign${rounded.format(locale, decimals = 2)}%"
}

internal fun BigDecimal.roundChange(): BigDecimal = setScale(2, RoundingMode.HALF_EVEN)

internal fun LocalDate.formatDate(locale: Locale): String =
    DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale).format(this)

private fun BigDecimal.format(locale: Locale, decimals: Int): String = NumberFormat.getNumberInstance(locale).apply {
    minimumFractionDigits = decimals
    maximumFractionDigits = decimals
    roundingMode = RoundingMode.HALF_EVEN
}.format(this)

internal fun DomainError.message(resources: Resources): String = when (this) {
    DomainError.Network -> resources.getString(R.string.rates_error_network)
    is DomainError.Server -> resources.getString(R.string.rates_error_server)
    DomainError.Storage -> resources.getString(R.string.rates_error_storage)
    is DomainError.UnsupportedCurrency -> resources.getString(R.string.rates_error_unsupported_currency, code)
    is DomainError.Unknown -> resources.getString(R.string.rates_error_unknown)
    DomainError.NegativeAmount -> resources.getString(R.string.rates_error_negative_amount)
    is DomainError.SameCurrency -> resources.getString(R.string.rates_error_same_currency)
    is DomainError.RateUnavailable -> resources.getString(R.string.rates_error_rate_unavailable, code)
}
