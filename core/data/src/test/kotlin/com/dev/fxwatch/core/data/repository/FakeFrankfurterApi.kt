package com.dev.fxwatch.core.data.repository

import com.dev.fxwatch.core.network.FrankfurterApi
import com.dev.fxwatch.core.network.model.CurrencyDto
import com.dev.fxwatch.core.network.model.RateDto

/** Answers with the seeded lists, or throws [failure] when it's set. */
internal class FakeFrankfurterApi : FrankfurterApi {
    var currencies: List<CurrencyDto> = emptyList()
    var rates: List<RateDto> = emptyList()
    var failure: Exception? = null

    val ratesRequests = mutableListOf<RatesRequest>()

    override suspend fun getCurrencies(): List<CurrencyDto> = respond { currencies }

    override suspend fun getRates(base: String, quotes: String?, from: String?, to: String?): List<RateDto> {
        ratesRequests += RatesRequest(base, quotes, from, to)
        return respond { rates }
    }

    private inline fun <T> respond(data: () -> T): T = failure?.let { throw it } ?: data()

    data class RatesRequest(val base: String, val quotes: String?, val from: String?, val to: String?)
}
