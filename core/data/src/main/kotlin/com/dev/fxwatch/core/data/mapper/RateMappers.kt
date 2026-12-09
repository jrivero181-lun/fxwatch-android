package com.dev.fxwatch.core.data.mapper

import com.dev.fxwatch.core.database.model.RateEntity
import com.dev.fxwatch.core.domain.model.ExchangeRate
import com.dev.fxwatch.core.domain.model.RatePoint
import com.dev.fxwatch.core.network.model.RateDto
import java.time.LocalDate

internal fun RateDto.toEntity() = RateEntity(base = base, quote = quote, date = LocalDate.parse(date), rate = rate)

internal fun RateEntity.toDomain() = ExchangeRate(date = date, base = base, quote = quote, rate = rate)

internal fun RateEntity.toRatePoint() = RatePoint(date = date, rate = rate)
