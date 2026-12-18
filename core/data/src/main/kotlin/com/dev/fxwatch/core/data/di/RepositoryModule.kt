package com.dev.fxwatch.core.data.di

import com.dev.fxwatch.core.data.repository.OfflineFirstRatesRepository
import com.dev.fxwatch.core.data.repository.RoomFavoritesRepository
import com.dev.fxwatch.core.domain.repository.FavoritesRepository
import com.dev.fxwatch.core.domain.repository.RatesRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
// Public so instrumented tests can replace it with @TestInstallIn.
abstract class RepositoryModule {
    @Binds
    internal abstract fun bindRatesRepository(repository: OfflineFirstRatesRepository): RatesRepository

    @Binds
    internal abstract fun bindFavoritesRepository(repository: RoomFavoritesRepository): FavoritesRepository
}
