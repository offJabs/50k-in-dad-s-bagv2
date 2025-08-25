package com.example.dlya50kproect

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface FavoritesDao {
    @Insert
    suspend fun addToFavorites(favorite: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE cryptoId = :cryptoId")
    suspend fun removeFromFavorites(cryptoId: String)

    @Query("SELECT * FROM favorites")
    fun getFavorites(): Flow<List<FavoriteEntity>>

    @Query("SELECT EXISTS(SELECT * FROM favorites WHERE cryptoId = :cryptoId)")
    fun isFavorite(cryptoId: String): Flow<Boolean>

    @Query("DELETE FROM favorites")
    suspend fun clearAll()

}