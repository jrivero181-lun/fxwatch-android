package com.dev.fxwatch.core.data.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.util.Locale

/** Unscoped on purpose: each injection picks up the device language in effect at that moment. */
@Module
@InstallIn(SingletonComponent::class)
object LocaleModule {
    @Provides
    fun provideLocale(): Locale = Locale.getDefault()
}
