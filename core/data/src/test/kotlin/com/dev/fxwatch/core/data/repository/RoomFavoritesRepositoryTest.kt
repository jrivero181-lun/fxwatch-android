package com.dev.fxwatch.core.data.repository

import android.database.sqlite.SQLiteException
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import app.cash.turbine.test
import com.dev.fxwatch.core.database.FxWatchDatabase
import com.dev.fxwatch.core.database.dao.FavoritesDao
import com.dev.fxwatch.core.database.model.FavoriteEntity
import com.dev.fxwatch.core.domain.result.DomainError
import com.dev.fxwatch.core.domain.result.DomainResult
import com.dev.fxwatch.core.domain.usecase.ToggleFavoriteUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class RoomFavoritesRepositoryTest {
    private val dispatcher = StandardTestDispatcher()
    private lateinit var database: FxWatchDatabase
    private lateinit var repository: RoomFavoritesRepository

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder<FxWatchDatabase>(ApplicationProvider.getApplicationContext())
            .setQueryCoroutineContext(dispatcher)
            .allowMainThreadQueries()
            .build()
        repository = RoomFavoritesRepository(favoritesDao = database.favoritesDao(), dispatcher = dispatcher)
    }

    @After
    fun tearDown() = database.close()

    @Test
    fun `added favorite is emitted`() = runTest(dispatcher) {
        assertEquals(DomainResult.Success(Unit), repository.addFavorite("USD"))

        assertEquals(setOf("USD"), repository.observeFavorites().first())
    }

    @Test
    fun `adding the same code twice succeeds and keeps a single entry`() = runTest(dispatcher) {
        assertEquals(DomainResult.Success(Unit), repository.addFavorite("USD"))
        assertEquals(DomainResult.Success(Unit), repository.addFavorite("USD"))

        assertEquals(listOf(FavoriteEntity("USD")), database.favoritesDao().observeAll().first())
    }

    @Test
    fun `removing a favorite removes only that code`() = runTest(dispatcher) {
        repository.addFavorite("GBP")
        repository.addFavorite("USD")

        assertEquals(DomainResult.Success(Unit), repository.removeFavorite("USD"))

        assertEquals(setOf("GBP"), repository.observeFavorites().first())
    }

    @Test
    fun `removing an absent code succeeds`() = runTest(dispatcher) {
        repository.addFavorite("GBP")

        assertEquals(DomainResult.Success(Unit), repository.removeFavorite("USD"))

        assertEquals(setOf("GBP"), repository.observeFavorites().first())
    }

    @Test
    fun `observe emits the empty set first and a new value after each real change`() = runTest(dispatcher) {
        repository.observeFavorites().test {
            assertEquals(emptySet<String>(), awaitItem())

            repository.addFavorite("USD")
            assertEquals(setOf("USD"), awaitItem())

            repository.addFavorite("GBP")
            assertEquals(setOf("GBP", "USD"), awaitItem())

            repository.removeFavorite("USD")
            assertEquals(setOf("GBP"), awaitItem())
        }
    }

    @Test
    fun `adding an existing code does not repeat the emission`() = runTest(dispatcher) {
        repository.addFavorite("USD")

        repository.observeFavorites().test {
            assertEquals(setOf("USD"), awaitItem())

            repository.addFavorite("USD")
            repository.addFavorite("GBP")

            assertEquals(setOf("GBP", "USD"), awaitItem())
        }
    }

    @Test
    fun `toggle favorite adds and then removes a code`() = runTest(dispatcher) {
        val toggle = ToggleFavoriteUseCase(repository)

        assertEquals(DomainResult.Success(true), toggle("USD"))
        assertEquals(setOf("USD"), repository.observeFavorites().first())

        assertEquals(DomainResult.Success(false), toggle("USD"))
        assertEquals(emptySet<String>(), repository.observeFavorites().first())
    }

    @Test
    fun `write failure returns Storage`() = runTest(dispatcher) {
        // Closing the database cancels Room's scope instead of failing the write.
        val repository = RoomFavoritesRepository(favoritesDao = FailingFavoritesDao(), dispatcher = dispatcher)

        assertEquals(DomainResult.Failure(DomainError.Storage), repository.addFavorite("USD"))
        assertEquals(DomainResult.Failure(DomainError.Storage), repository.removeFavorite("USD"))
    }
}

private class FailingFavoritesDao : FavoritesDao {
    override fun observeAll(): Flow<List<FavoriteEntity>> = emptyFlow()

    override suspend fun insert(favorite: FavoriteEntity) = throw SQLiteException("disk I/O error")

    override suspend fun delete(code: String) = throw SQLiteException("disk I/O error")
}
