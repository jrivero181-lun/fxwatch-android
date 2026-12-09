package com.dev.fxwatch.core.data.repository

import androidx.room.withTransaction
import com.dev.fxwatch.core.data.error.DataOutcome
import com.dev.fxwatch.core.data.error.dataCall
import com.dev.fxwatch.core.data.mapper.toDomain
import com.dev.fxwatch.core.data.mapper.toEntity
import com.dev.fxwatch.core.data.mapper.toRatePoint
import com.dev.fxwatch.core.database.FxWatchDatabase
import com.dev.fxwatch.core.database.dao.CurrenciesDao
import com.dev.fxwatch.core.database.dao.RatesDao
import com.dev.fxwatch.core.domain.di.IoDispatcher
import com.dev.fxwatch.core.domain.model.Cached
import com.dev.fxwatch.core.domain.model.Currency
import com.dev.fxwatch.core.domain.model.ExchangeRate
import com.dev.fxwatch.core.domain.model.RateHistory
import com.dev.fxwatch.core.domain.repository.RatesRepository
import com.dev.fxwatch.core.domain.result.DomainError
import com.dev.fxwatch.core.domain.result.DomainResult
import com.dev.fxwatch.core.domain.result.asFailure
import com.dev.fxwatch.core.domain.result.asSuccess
import com.dev.fxwatch.core.network.FrankfurterApi
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

/** Network first, Room as the source of truth: every answer is read back from Room. */
@Singleton
internal class OfflineFirstRatesRepository @Inject constructor(
    private val api: FrankfurterApi,
    private val ratesDao: RatesDao,
    private val currenciesDao: CurrenciesDao,
    private val database: FxWatchDatabase,
    @param:IoDispatcher private val dispatcher: CoroutineDispatcher
) : RatesRepository {

    override suspend fun getCurrencies(): DomainResult<Cached<List<Currency>>> = offlineFirst(
        unsupportedCode = null,
        fetch = { api.getCurrencies().map { it.toEntity() } },
        store = currenciesDao::replaceAll,
        read = { currenciesDao.observeAll().first().map { it.toDomain() } },
        hasData = { it.isNotEmpty() }
    )

    override suspend fun getLatestRates(base: String): DomainResult<Cached<List<ExchangeRate>>> = offlineFirst(
        unsupportedCode = base,
        fetch = { api.getRates(base = base).map { it.toEntity() } },
        store = ratesDao::upsert,
        read = { ratesDao.observeLatest(base).first().map { it.toDomain() } },
        hasData = { it.isNotEmpty() }
    )

    override suspend fun getRateHistory(
        base: String,
        quote: String,
        from: LocalDate,
        to: LocalDate
    ): DomainResult<Cached<RateHistory>> = offlineFirst(
        unsupportedCode = base,
        fetch = {
            api.getRates(base = base, quotes = quote, from = from.toString(), to = to.toString())
                .map { it.toEntity() }
        },
        store = ratesDao::upsert,
        read = {
            val points = ratesDao.observeHistory(base, quote, from, to).first().map { it.toRatePoint() }
            RateHistory(base = base, quote = quote, points = points)
        },
        hasData = { it.points.isNotEmpty() }
    )

    private suspend fun <E, T> offlineFirst(
        unsupportedCode: String?,
        fetch: suspend () -> E,
        store: suspend (E) -> Unit,
        read: suspend () -> T,
        hasData: (T) -> Boolean
    ): DomainResult<Cached<T>> = withContext(dispatcher) {
        val refreshError = when (val fetched = dataCall(unsupportedCode, fetch)) {
            is DataOutcome.Failure -> fetched.error
            is DataOutcome.Success -> {
                val stored = dataCall(unsupportedCode = null) { database.withTransaction { store(fetched.value) } }
                if (stored is DataOutcome.Failure) return@withContext DomainError.Storage.asFailure()
                null
            }
        }
        when (val local = dataCall(unsupportedCode = null, block = read)) {
            is DataOutcome.Failure -> local.error.asFailure()
            is DataOutcome.Success -> if (refreshError != null && !hasData(local.value)) {
                refreshError.asFailure()
            } else {
                Cached(local.value, refreshError).asSuccess()
            }
        }
    }
}
