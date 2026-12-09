package com.dev.fxwatch.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.dev.fxwatch.core.database.model.RateEntity
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

@Dao
interface RatesDao {
    /** Latest row of each quote: the API merges providers, so quotes of one base can have different dates. */
    @Query(
        """
        SELECT r.* FROM rates r
        INNER JOIN (
            SELECT quote, MAX(date) AS date FROM rates WHERE base = :base GROUP BY quote
        ) latest ON r.quote = latest.quote AND r.date = latest.date
        WHERE r.base = :base
        ORDER BY r.quote
        """
    )
    fun observeLatest(base: String): Flow<List<RateEntity>>

    @Query(
        """
        SELECT * FROM rates
        WHERE base = :base AND quote = :quote AND date BETWEEN :from AND :to
        ORDER BY date
        """
    )
    fun observeHistory(base: String, quote: String, from: LocalDate, to: LocalDate): Flow<List<RateEntity>>

    @Upsert
    suspend fun upsert(rates: List<RateEntity>)
}
