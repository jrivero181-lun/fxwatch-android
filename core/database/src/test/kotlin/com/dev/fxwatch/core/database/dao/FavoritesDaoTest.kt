package com.dev.fxwatch.core.database.dao

import com.dev.fxwatch.core.database.FxWatchDatabase
import com.dev.fxwatch.core.database.inMemoryDatabase
import com.dev.fxwatch.core.database.model.FavoriteEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class FavoritesDaoTest {
    private lateinit var database: FxWatchDatabase
    private lateinit var dao: FavoritesDao

    @Before
    fun setUp() {
        database = inMemoryDatabase()
        dao = database.favoritesDao()
    }

    @After
    fun tearDown() = database.close()

    @Test
    fun `insert keeps one row per code, ordered by code`() = runTest {
        dao.insert(FavoriteEntity("USD"))
        dao.insert(FavoriteEntity("GBP"))
        dao.insert(FavoriteEntity("USD"))

        assertEquals(listOf(FavoriteEntity("GBP"), FavoriteEntity("USD")), dao.observeAll().first())
    }

    @Test
    fun `delete removes only that code`() = runTest {
        dao.insert(FavoriteEntity("USD"))
        dao.insert(FavoriteEntity("GBP"))

        dao.delete("USD")

        assertEquals(listOf(FavoriteEntity("GBP")), dao.observeAll().first())
    }
}
