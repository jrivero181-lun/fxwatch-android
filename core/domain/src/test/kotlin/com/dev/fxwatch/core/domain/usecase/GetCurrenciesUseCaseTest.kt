package com.dev.fxwatch.core.domain.usecase

import com.dev.fxwatch.core.domain.model.Cached
import com.dev.fxwatch.core.domain.model.Currency
import com.dev.fxwatch.core.domain.model.CurrencyType
import com.dev.fxwatch.core.domain.result.DomainError
import com.dev.fxwatch.core.domain.result.DomainResult
import com.dev.fxwatch.core.testing.repository.FakeRatesRepository
import java.util.Locale
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class GetCurrenciesUseCaseTest {

    private val repository = FakeRatesRepository()
    private var locale: Locale = Locale.forLanguageTag("es-ES")
    private val useCase = GetCurrenciesUseCase(repository) { locale }

    private fun currency(code: String, name: String = "$code name", type: CurrencyType = CurrencyType.FIAT) =
        Currency(code = code, name = name, symbol = null, type = type)

    private suspend fun names() = (useCase() as DomainResult.Success).data.data.map { it.name }

    @Test
    fun `names fiat currencies in the locale language with a capital first letter`() = runTest {
        repository.currencies = listOf(currency("COP", name = "Colombian Peso"))

        assertEquals(listOf("Peso colombiano"), names())
    }

    @Test
    fun `reads the locale on every call`() = runTest {
        repository.currencies = listOf(currency("COP"))
        useCase()
        locale = Locale.US

        assertEquals(listOf("Colombian Peso"), names())
    }

    @Test
    fun `keeps the API name of crypto currencies and other assets`() = runTest {
        repository.currencies = listOf(
            currency("BTC", type = CurrencyType.CRYPTO),
            currency("XAU", type = CurrencyType.OTHER)
        )

        assertEquals(listOf("BTC name", "XAU name"), names())
    }

    @Test
    fun `keeps the API name of codes Java does not know`() = runTest {
        repository.currencies = listOf(currency("ZZZ"))

        assertEquals(listOf("ZZZ name"), names())
    }

    @Test
    fun `keeps the order, the other fields and the refresh error`() = runTest {
        val crypto = currency("AAVE", type = CurrencyType.CRYPTO)
        val peso = currency("COP").copy(symbol = "$", isoNumeric = 170)
        repository.currencies = listOf(crypto, peso)
        repository.refreshError = DomainError.Network

        val expected = Cached(listOf(crypto, peso.copy(name = "Peso colombiano")), refreshError = DomainError.Network)
        assertEquals(DomainResult.Success(expected), useCase())
    }

    @Test
    fun `propagates repository failures`() = runTest {
        repository.error = DomainError.Network

        assertEquals(DomainResult.Failure(DomainError.Network), useCase())
    }
}
