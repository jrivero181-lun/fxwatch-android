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
        currencies = listOf(currency("COP"), currency("EUR"), currency("GBP"), currency("USD"))
        latestRates = mapOf("USD" to listOf(rate("COP", "3912.5"), rate("EUR", "0.92"), rate("GBP", "0.79")))
        history = RateHistory(base = "USD", quote = "GBP", points = listOf(point(2, "0.78"), point(0, "0.79")))
    }

    @Provides
    @Singleton
    fun provideFavoritesRepository(): FavoritesRepository = FakeFavoritesRepository()

    private val today: LocalDate = LocalDate.now()

    // OTHER keeps the given name, so tests don't depend on the device currency names.
    private fun currency(code: String, name: String = "$code name") =
        Currency(code = code, name = name, symbol = null, type = CurrencyType.OTHER)

    private fun rate(quote: String, value: String) =
        ExchangeRate(date = today, base = "USD", quote = quote, rate = BigDecimal(value))

    private fun point(daysAgo: Long, value: String) = RatePoint(today.minusDays(daysAgo), BigDecimal(value))
}
