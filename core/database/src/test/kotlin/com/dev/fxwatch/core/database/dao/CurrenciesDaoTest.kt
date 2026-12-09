package com.dev.fxwatch.core.database.dao

import com.dev.fxwatch.core.database.FxWatchDatabase
import com.dev.fxwatch.core.database.currencyEntity
import com.dev.fxwatch.core.database.inMemoryDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class CurrenciesDaoTest {
    private lateinit var database: FxWatchDatabase
    private lateinit var dao: CurrenciesDao

    @Before
    fun setUp() {
        database = inMemoryDatabase()
        dao = database.currenciesDao()
    }

    @After
    fun tearDown() = database.close()

    @Test
    fun `observeAll is empty at first`() = runTest {
        assertEquals(emptyList<Any>(), dao.observeAll().first())
    }

    @Test
    fun `replaceAll removes currencies missing from the new list and orders by code`() = runTest {
        dao.replaceAll(listOf(currencyEntity(code = "USD"), currencyEntity(code = "OLD")))
        val usd = currencyEntity(code = "USD", name = "US Dollar")
        val btc = currencyEntity(code = "BTC", name = "Bitcoin", type = "crypto", isoNumeric = null)

        dao.replaceAll(listOf(usd, btc))

        assertEquals(listOf(btc, usd), dao.observeAll().first())
    }
}
