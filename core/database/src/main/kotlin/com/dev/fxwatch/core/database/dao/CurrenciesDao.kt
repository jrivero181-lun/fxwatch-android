package com.dev.fxwatch.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.dev.fxwatch.core.database.model.CurrencyEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CurrenciesDao {
    @Query("SELECT * FROM currencies ORDER BY code")
    fun observeAll(): Flow<List<CurrencyEntity>>

    @Transaction
    suspend fun replaceAll(currencies: List<CurrencyEntity>) {
        deleteAll()
        upsert(currencies)
    }

    @Query("DELETE FROM currencies")
    suspend fun deleteAll()

    @Upsert
    suspend fun upsert(currencies: List<CurrencyEntity>)
}
