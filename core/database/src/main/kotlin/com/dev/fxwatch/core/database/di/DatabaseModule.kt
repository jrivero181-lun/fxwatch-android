package com.dev.fxwatch.core.database.di

import android.content.Context
import androidx.room.Room
import com.dev.fxwatch.core.database.FxWatchDatabase
import com.dev.fxwatch.core.database.dao.CurrenciesDao
import com.dev.fxwatch.core.database.dao.FavoritesDao
import com.dev.fxwatch.core.database.dao.RatesDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    private const val DATABASE_NAME = "fxwatch.db"

    // No fallbackToDestructiveMigration: favorites are user data.
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): FxWatchDatabase =
        Room.databaseBuilder<FxWatchDatabase>(context, DATABASE_NAME).build()

    // Unscoped: the database already returns the same DAO instance on every call.
    @Provides
    fun provideRatesDao(database: FxWatchDatabase): RatesDao = database.ratesDao()

    @Provides
    fun provideCurrenciesDao(database: FxWatchDatabase): CurrenciesDao = database.currenciesDao()

    @Provides
    fun provideFavoritesDao(database: FxWatchDatabase): FavoritesDao = database.favoritesDao()
}
