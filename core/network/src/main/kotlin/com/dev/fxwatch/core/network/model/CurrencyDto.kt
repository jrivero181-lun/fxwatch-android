package com.dev.fxwatch.core.network.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class CurrencyDto(
    @SerialName("iso_code") val isoCode: String,
    @SerialName("iso_numeric") val isoNumeric: String? = null,
    val name: String,
    val symbol: String? = null,
    val type: String
)
