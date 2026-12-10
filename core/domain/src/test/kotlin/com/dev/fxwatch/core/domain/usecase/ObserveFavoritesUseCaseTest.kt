package com.dev.fxwatch.core.domain.usecase

import app.cash.turbine.test
import com.dev.fxwatch.core.testing.repository.FakeFavoritesRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class ObserveFavoritesUseCaseTest {

    private val repository = FakeFavoritesRepository(setOf("GBP"))
    private val useCase = ObserveFavoritesUseCase(repository)

    @Test
    fun `emits the initial favorites and every change`() = runTest {
        useCase().test {
            assertEquals(setOf("GBP"), awaitItem())

            repository.addFavorite("USD")
            assertEquals(setOf("GBP", "USD"), awaitItem())

            repository.removeFavorite("GBP")
            assertEquals(setOf("USD"), awaitItem())
        }
    }
}
