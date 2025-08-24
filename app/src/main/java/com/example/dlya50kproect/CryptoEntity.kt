package com.example.dlya50kproect

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "crypto_table")
data class CryptoEntity(
    @PrimaryKey val id: String,
    val name: String,
    val price: String,
    val change24h: String,
    val timestamp: Long = System.currentTimeMillis(),
    val isFavorite: Boolean = false // Новое поле!
)