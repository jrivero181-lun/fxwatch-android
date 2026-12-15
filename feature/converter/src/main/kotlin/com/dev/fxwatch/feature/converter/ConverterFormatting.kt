package com.dev.fxwatch.feature.converter

import android.content.res.Resources
import com.dev.fxwatch.core.domain.result.DomainError
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.util.Locale

internal fun BigDecimal.formatAmount(locale: Locale): String = NumberFormat.getNumberInstance(locale).apply {
    minimumFractionDigits = 2
    maximumFractionDigits = 2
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
