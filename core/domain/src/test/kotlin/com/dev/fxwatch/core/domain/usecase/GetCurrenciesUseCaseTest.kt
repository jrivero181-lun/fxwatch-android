package com.dev.fxwatch.core.domain.usecase

import com.dev.fxwatch.core.domain.model.Cached
import com.dev.fxwatch.core.domain.model.Currency
import com.dev.fxwatch.core.domain.model.CurrencyType
import com.dev.fxwatch.core.domain.result.DomainError
import com.dev.fxwatch.core.domain.result.DomainResult
import com.dev.fxwatch.core.testing.repository.FakeRatesRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class GetCurrenciesUseCaseTest {

    private val repository = FakeRatesRepository()
    private val useCase = GetCurrenciesUseCase(repository)

    private fun currency(code: String, type: CurrencyType = CurrencyType.FIAT) =
        Currency(code = code, name = "$code name", symbol = null, type = type)

    @Test
    fun `returns the repository currencies unchanged`() = runTest {
        val currencies = listOf(currency("USD"), currency("AAVE", CurrencyType.CRYPTO), currency("EUR"))
        repository.currencies = currencies

        assertEquals(DomainResult.Success(Cached(currencies)), useCase())
    }

    @Test
    fun `keeps the refresh error of cached currencies`() = runTest {
        val currencies = listOf(currency("EUR"), currency("USD"))
        repository.currencies = currencies
        repository.refreshError = DomainError.Network

        assertEquals(DomainResult.Success(Cached(currencies, refreshError = DomainError.Network)), useCase())
    }

    @Test
    fun `propagates repository failures`() = runTest {
        repository.error = DomainError.Network

        assertEquals(DomainResult.Failure(DomainError.Network), useCase())
    }
}
