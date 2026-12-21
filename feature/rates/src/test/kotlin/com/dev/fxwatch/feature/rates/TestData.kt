package com.dev.fxwatch.feature.rates

import com.dev.fxwatch.core.domain.model.Cached
import com.dev.fxwatch.core.domain.model.Currency
import com.dev.fxwatch.core.domain.model.CurrencyType
import com.dev.fxwatch.core.domain.model.ExchangeRate
import com.dev.fxwatch.core.domain.model.RateHistory
import com.dev.fxwatch.core.domain.model.RatePoint
import com.dev.fxwatch.core.domain.repository.RatesRepository
import com.dev.fxwatch.core.domain.result.DomainError
import com.dev.fxwatch.core.domain.result.DomainResult
import com.dev.fxwatch.core.domain.result.map
import com.dev.fxwatch.core.testing.repository.FakeRatesRepository
import java.math.BigDecimal
import java.time.LocalDate
import kotlinx.coroutines.delay

internal val today: LocalDate = LocalDate.of(2026, 12, 15)

// OTHER keeps the given name, so tests don't depend on the JDK currency names.
internal fun currency(code: String = "COP", name: String = "$code name") =
    Currency(code = code, name = name, symbol = null, type = CurrencyType.OTHER)

internal fun rate(quote: String = "COP", value: String = "1.1") =
    ExchangeRate(date = today, base = "USD", quote = quote, rate = BigDecimal(value))

internal fun ratePoint(daysAgo: Long = 0, value: String = "1.1") =
    RatePoint(today.minusDays(daysAgo), BigDecimal(value))

internal fun rateHistory(vararg points: RatePoint, quote: String = "COP") =
    RateHistory(base = "USD", quote = quote, points = points.toList())

/** Answers [latency] virtual milliseconds after each call. */
internal class DelayedRatesRepository(private val fake: FakeRatesRepository) : RatesRepository by fake {

    var latency = 0L

    var currenciesRefreshError: DomainError.Data? = null

    var latestRatesCalls = 0
        private set

    override suspend fun getCurrencies(): DomainResult<Cached<List<Currency>>> =
        fake.getCurrencies().map { it.copy(refreshError = currenciesRefreshError ?: it.refreshError) }

    override suspend fun getLatestRates(base: String): DomainResult<Cached<List<ExchangeRate>>> {
        latestRatesCalls++
        delay(latency)
        return fake.getLatestRates(base)
    }

    override suspend fun getRateHistory(
        base: String,
        quote: String,
        from: LocalDate,
        to: LocalDate
    ): DomainResult<Cached<RateHistory>> {
        delay(latency)
        return fake.getRateHistory(base, quote, from, to)
    }
}
