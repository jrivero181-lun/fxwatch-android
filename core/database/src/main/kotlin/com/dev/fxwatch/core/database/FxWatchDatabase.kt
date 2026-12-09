package com.dev.fxwatch.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.dev.fxwatch.core.database.dao.CurrenciesDao
import com.dev.fxwatch.core.database.dao.FavoritesDao
import com.dev.fxwatch.core.database.dao.RatesDao
import com.dev.fxwatch.core.database.model.CurrencyEntity
import com.dev.fxwatch.core.database.model.FavoriteEntity
import com.dev.fxwatch.core.database.model.RateEntity

@Database(
    entities = [RateEntity::class, CurrencyEntity::class, FavoriteEntity::class],
    version = 1,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class FxWatchDatabase : RoomDatabase() {
    abstract fun ratesDao(): RatesDao

    abstract fun currenciesDao(): CurrenciesDao

    abstract fun favoritesDao(): FavoritesDao
}
