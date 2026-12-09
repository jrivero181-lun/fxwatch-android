package com.dev.fxwatch.core.network.model

import java.math.BigDecimal
import kotlinx.serialization.Serializable

@Serializable
data class RateDto(
    val date: String,
    val base: String,
    val quote: String,
    @Serializable(BigDecimalSerializer::class) val rate: BigDecimal
)
