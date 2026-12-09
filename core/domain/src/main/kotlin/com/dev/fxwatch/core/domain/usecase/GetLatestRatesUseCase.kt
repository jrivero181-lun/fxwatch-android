package com.dev.fxwatch.core.domain.usecase

import com.dev.fxwatch.core.domain.model.Cached
import com.dev.fxwatch.core.domain.model.ExchangeRate
import com.dev.fxwatch.core.domain.repository.RatesRepository
import com.dev.fxwatch.core.domain.result.DomainResult
import com.dev.fxwatch.core.domain.result.map
import javax.inject.Inject

/** Latest rates of [base] against every other currency, without the trivial `base/base` rate, sorted by quote. */
class GetLatestRatesUseCase @Inject constructor(private val ratesRepository: RatesRepository) {
    suspend operator fun invoke(base: String): DomainResult<Cached<List<ExchangeRate>>> =
        ratesRepository.getLatestRates(base).map { cached ->
            cached.map { rates -> rates.filter { it.quote != base }.sortedBy { it.quote } }
        }
}
