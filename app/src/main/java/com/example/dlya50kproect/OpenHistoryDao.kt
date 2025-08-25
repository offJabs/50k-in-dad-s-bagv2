package com.example.dlya50kproect

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface OpenHistoryDao {
    @Insert
    suspend fun insert(openHistory: OpenHistoryEntity)

    @Query("SELECT * FROM open_history WHERE cryptoId = :cryptoId ORDER BY timestamp DESC")
    fun getOpenHistory(cryptoId: String): Flow<List<OpenHistoryEntity>>

    @Query("DELETE FROM open_history WHERE timestamp < :oldestTimestamp")
    suspend fun cleanupOldRecords(oldestTimestamp: Long)

    @Query("DELETE FROM open_history")
    suspend fun clearAll()
}