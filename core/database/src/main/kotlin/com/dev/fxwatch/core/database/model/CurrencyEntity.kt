package com.dev.fxwatch.core.database.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "currencies")
data class CurrencyEntity(
    @PrimaryKey val code: String,
    val name: String,
    val symbol: String?,
    val type: String,
    val isoNumeric: Int?
)
