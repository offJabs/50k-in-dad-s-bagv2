package com.example.dlya50kproect

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PriceHistoryDao {
    @Insert
    suspend fun insertPriceRecord(record: PriceHistoryEntity)

    @Query("SELECT * FROM price_history WHERE cryptoId = :cryptoId ORDER BY timestamp DESC")
    fun getPriceHistory(cryptoId: String): Flow<List<PriceHistoryEntity>>

    @Query("DELETE FROM price_history WHERE timestamp < :oldestTimestamp")
    suspend fun cleanupOldRecords(oldestTimestamp: Long)

    @Query("DELETE FROM favorites")
    suspend fun clearAll()
}