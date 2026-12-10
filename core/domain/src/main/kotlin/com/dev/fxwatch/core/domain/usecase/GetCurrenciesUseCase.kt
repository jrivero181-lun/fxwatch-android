package com.dev.fxwatch.core.domain.usecase

import com.dev.fxwatch.core.domain.model.Cached
import com.dev.fxwatch.core.domain.model.Currency
import com.dev.fxwatch.core.domain.repository.RatesRepository
import com.dev.fxwatch.core.domain.result.DomainResult
import javax.inject.Inject

/** Every supported currency, as the repository returns it (sorted by code). */
class GetCurrenciesUseCase @Inject constructor(private val ratesRepository: RatesRepository) {
    suspend operator fun invoke(): DomainResult<Cached<List<Currency>>> = ratesRepository.getCurrencies()
}
