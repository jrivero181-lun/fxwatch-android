package com.dev.fxwatch.core.database.model

import androidx.room.Entity
import java.math.BigDecimal
import java.time.LocalDate

@Entity(tableName = "rates", primaryKeys = ["base", "quote", "date"])
data class RateEntity(val base: String, val quote: String, val date: LocalDate, val rate: BigDecimal)
