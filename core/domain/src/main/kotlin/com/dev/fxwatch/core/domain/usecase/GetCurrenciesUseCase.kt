package com.dev.fxwatch.core.domain.usecase

import com.dev.fxwatch.core.domain.model.Cached
import com.dev.fxwatch.core.domain.model.Currency
import com.dev.fxwatch.core.domain.model.CurrencyType
import com.dev.fxwatch.core.domain.repository.RatesRepository
import com.dev.fxwatch.core.domain.result.DomainResult
import com.dev.fxwatch.core.domain.result.map
import java.util.Currency as JavaCurrency
import java.util.Locale
import javax.inject.Inject
import javax.inject.Provider

/** Every supported currency sorted by code, with fiat names in the language of [locale]. */
class GetCurrenciesUseCase @Inject constructor(
    private val ratesRepository: RatesRepository,
    private val locale: Provider<Locale>
) {
    suspend operator fun invoke(): DomainResult<Cached<List<Currency>>> {
        val locale = locale.get()
        return ratesRepository.getCurrencies().map { cached ->
            cached.map { currencies -> currencies.map { it.localized(locale) } }
        }
    }

    private fun Currency.localized(locale: Locale): Currency {
        val localName = if (type == CurrencyType.FIAT) javaCurrencyOrNull(code)?.getDisplayName(locale) else null
        return if (localName == null || localName == code) {
            this
        } else {
            copy(name = localName.replaceFirstChar { it.titlecase(locale) })
        }
    }

    private fun javaCurrencyOrNull(code: String): JavaCurrency? = try {
        JavaCurrency.getInstance(code)
    } catch (_: IllegalArgumentException) {
        null
    }
}
