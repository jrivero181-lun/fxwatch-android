package com.dev.fxwatch

import com.dev.fxwatch.core.data.di.RepositoryModule
import com.dev.fxwatch.core.domain.model.Currency
import com.dev.fxwatch.core.domain.model.CurrencyType
import com.dev.fxwatch.core.domain.model.ExchangeRate
import com.dev.fxwatch.core.domain.model.RateHistory
import com.dev.fxwatch.core.domain.model.RatePoint
import com.dev.fxwatch.core.domain.repository.FavoritesRepository
import com.dev.fxwatch.core.domain.repository.RatesRepository
import com.dev.fxwatch.core.testing.repository.FakeFavoritesRepository
import com.dev.fxwatch.core.testing.repository.FakeRatesRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.components.SingletonComponent
import dagger.hilt.testing.TestInstallIn
import java.math.BigDecimal
import java.time.LocalDate
import javax.inject.Singleton

@Module
@TestInstallIn(components = [SingletonComponent::class], replaces = [RepositoryModule::class])
object FakeRepositoryModule {

    @Provides
    @Singleton
    fun provideRatesRepository(): RatesRepository = FakeRatesRepository().apply {
        currencies = listOf(currency("EUR"), currency("GBP"), currency("USD"))
        latestRates = mapOf("EUR" to listOf(rate("GBP", "0.85"), rate("USD", "1.08")))
        history = RateHistory(base = "EUR", quote = "GBP", points = listOf(point(2, "0.84"), point(0, "0.85")))
    }

    @Provides
    @Singleton
    fun provideFavoritesRepository(): FavoritesRepository = FakeFavoritesRepository()

    private val today: LocalDate = LocalDate.now()

    private fun currency(code: String, name: String = "$code name") =
        Currency(code = code, name = name, symbol = null, type = CurrencyType.FIAT)

    private fun rate(quote: String, value: String) =
        ExchangeRate(date = today, base = "EUR", quote = quote, rate = BigDecimal(value))

    private fun point(daysAgo: Long, value: String) = RatePoint(today.minusDays(daysAgo), BigDecimal(value))
}
