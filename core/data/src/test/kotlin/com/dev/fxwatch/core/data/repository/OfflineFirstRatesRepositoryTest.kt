package com.dev.fxwatch.core.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.dev.fxwatch.core.data.DEFAULT_DATE
import com.dev.fxwatch.core.data.currencyDto
import com.dev.fxwatch.core.data.currencyEntity
import com.dev.fxwatch.core.data.httpException
import com.dev.fxwatch.core.data.mapper.toDomain
import com.dev.fxwatch.core.data.mapper.toRatePoint
import com.dev.fxwatch.core.data.rateDto
import com.dev.fxwatch.core.data.rateEntity
import com.dev.fxwatch.core.database.FxWatchDatabase
import com.dev.fxwatch.core.domain.model.Cached
import com.dev.fxwatch.core.domain.model.RateHistory
import com.dev.fxwatch.core.domain.result.DomainError
import com.dev.fxwatch.core.domain.result.DomainResult
import java.io.IOException
import java.math.BigDecimal
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class OfflineFirstRatesRepositoryTest {
    private val dispatcher = StandardTestDispatcher()
    private val api = FakeFrankfurterApi()
    private lateinit var database: FxWatchDatabase
    private lateinit var repository: OfflineFirstRatesRepository

    private val dec8 = DEFAULT_DATE.minusDays(1)
    private val dec9 = DEFAULT_DATE

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder<FxWatchDatabase>(ApplicationProvider.getApplicationContext())
            .setQueryCoroutineContext(dispatcher)
            .allowMainThreadQueries()
            .build()
        repository = OfflineFirstRatesRepository(
            api = api,
            ratesDao = database.ratesDao(),
            currenciesDao = database.currenciesDao(),
            database = database,
            dispatcher = dispatcher
        )
    }

    @After
    fun tearDown() = database.close()

    @Test
    fun `with network the rates are written to Room and the answer is read back from Room`() = runTest(dispatcher) {
        val cachedGbp = rateEntity(quote = "GBP", date = dec8)
        database.ratesDao().upsert(listOf(cachedGbp))
        api.rates = listOf(rateDto(quote = "USD", date = dec9))

        val result = repository.getLatestRates("EUR")

        val usd = rateEntity(quote = "USD", date = dec9)
        assertEquals(listOf(cachedGbp, usd), database.ratesDao().observeLatest("EUR").first())
        assertEquals(DomainResult.Success(Cached(listOf(cachedGbp.toDomain(), usd.toDomain()))), result)
    }

    @Test
    fun `latest rates return the most recent row of each quote when dates differ between quotes`() =
        runTest(dispatcher) {
            database.ratesDao().upsert(listOf(rateEntity(quote = "USD", date = dec8)))
            val usd = rateDto(quote = "USD", date = dec9, rate = BigDecimal("1.09"))
            val btc = rateDto(quote = "BTC", date = dec8, rate = BigDecimal("0.0000112"))
            api.rates = listOf(usd, btc)

            val result = repository.getLatestRates("EUR")

            val expected =
                listOf(
                    rateEntity(quote = "BTC", date = dec8, rate = BigDecimal("0.0000112")),
                    rateEntity(quote = "USD", date = dec9, rate = BigDecimal("1.09"))
                )
            assertEquals(DomainResult.Success(Cached(expected.map { it.toDomain() })), result)
        }

    @Test
    fun `IOException with cache serves the cache with a Network refresh error`() = runTest(dispatcher) {
        val cached = rateEntity()
        database.ratesDao().upsert(listOf(cached))
        api.failure = IOException("offline")

        val result = repository.getLatestRates("EUR")

        assertEquals(
            DomainResult.Success(Cached(listOf(cached.toDomain()), refreshError = DomainError.Network)),
            result
        )
    }

    @Test
    fun `IOException without cache fails with Network`() = runTest(dispatcher) {
        api.failure = IOException("offline")

        assertEquals(DomainResult.Failure(DomainError.Network), repository.getLatestRates("EUR"))
    }

    @Test
    fun `HTTP 422 without cache fails with UnsupportedCurrency of the base`() = runTest(dispatcher) {
        api.failure = httpException(422)

        assertEquals(DomainResult.Failure(DomainError.UnsupportedCurrency("XYZ")), repository.getLatestRates("XYZ"))
    }

    @Test
    fun `HTTP 500 without cache fails with Server`() = runTest(dispatcher) {
        api.failure = httpException(500)

        assertEquals(DomainResult.Failure(DomainError.Server(500)), repository.getLatestRates("EUR"))
    }

    @Test
    fun `CancellationException from the API propagates`() = runTest(dispatcher) {
        api.failure = CancellationException("cancelled")

        val thrown = try {
            repository.getLatestRates("EUR")
            null
        } catch (e: CancellationException) {
            e
        }

        // Coroutines may rethrow a copy with a recovered stack trace, so compare the message.
        assertEquals("cancelled", thrown?.message)
    }

    @Test
    fun `history requests the pair and range from the API`() = runTest(dispatcher) {
        repository.getRateHistory("EUR", "USD", from = dec8, to = dec9)

        assertEquals(
            listOf(FakeFrankfurterApi.RatesRequest("EUR", "USD", dec8.toString(), dec9.toString())),
            api.ratesRequests
        )
    }

    @Test
    fun `history with network stores the points and returns them from Room`() = runTest(dispatcher) {
        api.rates = listOf(rateDto(date = dec9), rateDto(date = dec8))

        val result = repository.getRateHistory("EUR", "USD", from = dec8, to = dec9)

        val points = listOf(rateEntity(date = dec8), rateEntity(date = dec9)).map { it.toRatePoint() }
        assertEquals(DomainResult.Success(Cached(RateHistory("EUR", "USD", points))), result)
    }

    @Test
    fun `history without network returns only cached points inside the range, sorted`() = runTest(dispatcher) {
        val from = dec9.minusDays(3)
        val inRange = (0L..3L).map { rateEntity(date = from.plusDays(it)) }
        database.ratesDao().upsert(
            inRange.reversed() + rateEntity(date = from.minusDays(1)) + rateEntity(date = dec9.plusDays(1)) +
                rateEntity(quote = "GBP", date = from)
        )
        api.failure = IOException("offline")

        val result = repository.getRateHistory("EUR", "USD", from = from, to = dec9)

        val history = RateHistory("EUR", "USD", inRange.map { it.toRatePoint() })
        assertEquals(DomainResult.Success(Cached(history, refreshError = DomainError.Network)), result)
    }

    @Test
    fun `history without network or cache fails with the refresh error`() = runTest(dispatcher) {
        api.failure = httpException(422)

        assertEquals(
            DomainResult.Failure(DomainError.UnsupportedCurrency("EUR")),
            repository.getRateHistory("EUR", "XYZ", from = dec8, to = dec9)
        )
    }

    @Test
    fun `currencies with network remove from Room the ones that no longer arrive`() = runTest(dispatcher) {
        database.currenciesDao().replaceAll(listOf(currencyEntity(code = "OLD"), currencyEntity(code = "USD")))
        api.currencies =
            listOf(currencyDto(isoCode = "USD"), currencyDto(isoCode = "BTC", type = "crypto", isoNumeric = null))

        val result = repository.getCurrencies()

        val expected =
            listOf(currencyEntity(code = "BTC", type = "crypto", isoNumeric = null), currencyEntity(code = "USD"))
        assertEquals(expected, database.currenciesDao().observeAll().first())
        assertEquals(DomainResult.Success(Cached(expected.map { it.toDomain() })), result)
    }

    @Test
    fun `currencies HTTP 422 is a Server error because there is no currency code`() = runTest(dispatcher) {
        api.failure = httpException(422)

        assertEquals(DomainResult.Failure(DomainError.Server(422)), repository.getCurrencies())
    }

    @Test
    fun `currencies without network serve the cache with the refresh error`() = runTest(dispatcher) {
        val cached = currencyEntity()
        database.currenciesDao().replaceAll(listOf(cached))
        api.failure = IOException("offline")

        assertEquals(
            DomainResult.Success(Cached(listOf(cached.toDomain()), refreshError = DomainError.Network)),
            repository.getCurrencies()
        )
    }
}
