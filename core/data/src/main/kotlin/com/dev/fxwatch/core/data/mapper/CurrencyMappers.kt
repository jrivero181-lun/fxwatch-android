package com.dev.fxwatch.core.data.mapper

import com.dev.fxwatch.core.database.model.CurrencyEntity
import com.dev.fxwatch.core.domain.model.Currency
import com.dev.fxwatch.core.domain.model.CurrencyType
import com.dev.fxwatch.core.network.model.CurrencyDto

internal fun CurrencyDto.toEntity() = CurrencyEntity(
    code = isoCode,
    name = name,
    symbol = symbol,
    type = type,
    isoNumeric = isoNumeric?.toIntOrNull()
)

internal fun CurrencyEntity.toDomain() = Currency(
    code = code,
    name = name,
    symbol = symbol,
    type = type.toCurrencyType(),
    isoNumeric = isoNumeric
)

private fun String.toCurrencyType(): CurrencyType = when (this) {
    "currency" -> CurrencyType.FIAT
    "crypto" -> CurrencyType.CRYPTO
    else -> CurrencyType.OTHER
}
