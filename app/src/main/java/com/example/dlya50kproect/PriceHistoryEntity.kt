package com.example.dlya50kproect

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "price_history")
data class PriceHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0, // Уникальный ID записи
    val cryptoId: String, // ID криптовалюты
    val price: String, // Цена на момент записи
    val timestamp: Long = System.currentTimeMillis() // Когда записано
)