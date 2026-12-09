package com.dev.fxwatch.core.database

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.dev.fxwatch.core.database.model.CurrencyEntity
import com.dev.fxwatch.core.database.model.RateEntity
import java.math.BigDecimal
import java.time.LocalDate

internal fun inMemoryDatabase(): FxWatchDatabase =
    Room.inMemoryDatabaseBuilder<FxWatchDatabase>(ApplicationProvider.getApplicationContext<Context>()).build()

internal fun rateEntity(
    base: String = "EUR",
    quote: String = "USD",
    date: LocalDate = LocalDate.of(2026, 12, 9),
    rate: BigDecimal = BigDecimal("1.0825")
) = RateEntity(base = base, quote = quote, date = date, rate = rate)

internal fun currencyEntity(
    code: String = "USD",
    name: String = "United States Dollar",
    symbol: String? = "$",
    type: String = "currency",
    isoNumeric: Int? = 840
) = CurrencyEntity(code = code, name = name, symbol = symbol, type = type, isoNumeric = isoNumeric)
