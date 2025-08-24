package com.example.dlya50kproect

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "favorites")
data class FavoriteEntity(
    @PrimaryKey val cryptoId: String, // ID криптовалюты
    val timestamp: Long = System.currentTimeMillis() // Когда добавили в избранное
)