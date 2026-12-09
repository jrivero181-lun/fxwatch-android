package com.dev.fxwatch.core.database.dao

import com.dev.fxwatch.core.database.FxWatchDatabase
import com.dev.fxwatch.core.database.inMemoryDatabase
import com.dev.fxwatch.core.database.rateEntity
import java.math.BigDecimal
import java.time.LocalDate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class RatesDaoTest {
    private lateinit var database: FxWatchDatabase
    private lateinit var dao: RatesDao

    private val dec8: LocalDate = LocalDate.of(2026, 12, 8)
    private val dec9: LocalDate = LocalDate.of(2026, 12, 9)

    @Before
    fun setUp() {
        database = inMemoryDatabase()
        dao = database.ratesDao()
    }

    @After
    fun tearDown() = database.close()

    @Test
    fun `latest returns the most recent row of each quote when dates differ between quotes`() = runTest {
        val usdNew = rateEntity(quote = "USD", date = dec9)
        val btcNew = rateEntity(quote = "BTC", date = dec8, rate = BigDecimal("0.0000112"))
        dao.upsert(
            listOf(
                rateEntity(quote = "USD", date = dec8),
                usdNew,
                rateEntity(quote = "BTC", date = dec8.minusDays(1)),
                btcNew
            )
        )

        assertEquals(listOf(btcNew, usdNew), dao.observeLatest("EUR").first())
    }

    @Test
    fun `latest ignores other bases`() = runTest {
        val eur = rateEntity(base = "EUR")
        dao.upsert(listOf(eur, rateEntity(base = "USD", quote = "EUR", date = dec9.plusDays(1))))

        assertEquals(listOf(eur), dao.observeLatest("EUR").first())
    }

    @Test
    fun `latest is empty without rows for the base`() = runTest {
        assertEquals(emptyList<Any>(), dao.observeLatest("EUR").first())
    }

    @Test
    fun `history returns the pair inside the inclusive range in ascending order`() = runTest {
        val from = LocalDate.of(2026, 12, 2)
        val to = LocalDate.of(2026, 12, 4)
        val inRange = (2..4).map { rateEntity(date = LocalDate.of(2026, 12, it)) }
        dao.upsert(
            inRange.reversed() + listOf(
                rateEntity(date = from.minusDays(1)),
                rateEntity(date = to.plusDays(1)),
                rateEntity(quote = "GBP", date = from),
                rateEntity(base = "USD", date = from)
            )
        )

        assertEquals(inRange, dao.observeHistory("EUR", "USD", from, to).first())
    }

    @Test
    fun `upsert replaces the row with the same base, quote and date`() = runTest {
        val updated = rateEntity(rate = BigDecimal("1.0900"))
        dao.upsert(listOf(rateEntity(rate = BigDecimal("1.0800"))))

        dao.upsert(listOf(updated))

        assertEquals(listOf(updated), dao.observeLatest("EUR").first())
    }

    @Test
    fun `rate is stored as text and keeps its scale and precision`() = runTest {
        val digits = "168.123456789012345678900"
        dao.upsert(listOf(rateEntity(rate = BigDecimal(digits))))

        val stored = database.openHelper.readableDatabase.query("SELECT typeof(rate), rate FROM rates").use {
            it.moveToFirst()
            it.getString(0) to it.getString(1)
        }
        val read = dao.observeLatest("EUR").first().single().rate

        assertEquals("text" to digits, stored)
        assertEquals(digits, read.toPlainString())
        assertEquals(21, read.scale())
    }
}
