package com.dev.fxwatch.core.network

import com.dev.fxwatch.core.network.model.CurrencyDto
import com.dev.fxwatch.core.network.model.RateDto
import retrofit2.http.GET
import retrofit2.http.Query

interface FrankfurterApi {
    @GET("v2/currencies")
    suspend fun getCurrencies(): List<CurrencyDto>

    /** Without [from] and [to], returns the latest rate of each quote. Dates are `yyyy-MM-dd`. */
    @GET("v2/rates")
    suspend fun getRates(
        @Query("base") base: String,
        @Query("quotes") quotes: String? = null,
        @Query("from") from: String? = null,
        @Query("to") to: String? = null
    ): List<RateDto>
}
