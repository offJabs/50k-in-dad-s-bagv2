package com.example.dlya50kproect

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface CryptoDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(cryptos: List<CryptoEntity>)

    @Query("SELECT * FROM crypto_table ORDER BY timestamp DESC")
    fun getAllCryptos(): Flow<List<CryptoEntity>>

    @Query("DELETE FROM crypto_table")
    suspend fun clearAll()
}
