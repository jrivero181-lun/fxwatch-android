package com.dev.fxwatch.core.data.di

import com.dev.fxwatch.core.data.repository.OfflineFirstRatesRepository
import com.dev.fxwatch.core.domain.repository.RatesRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
internal abstract class RepositoryModule {
    @Binds
    abstract fun bindRatesRepository(repository: OfflineFirstRatesRepository): RatesRepository
}
