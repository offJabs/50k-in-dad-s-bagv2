package com.example.dlya50kproect

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "open_history")
data class OpenHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val cryptoId: String,       // ID криптовалюты
    val timestamp: Long = System.currentTimeMillis() // Время открытия
)