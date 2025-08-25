package com.example.dlya50kproect

import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import android.content.Context

@Database(
    entities = [
        CryptoEntity::class,
        FavoriteEntity::class,
        PriceHistoryEntity::class, // ← ДОБАВЛЯЕМ
        OpenHistoryEntity::class   // ← ДОБАВЛЯЕМ
    ],
    version = 3, // УВЕЛИЧИВАЕМ ВЕРСИЮ!
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun cryptoDao(): CryptoDao
    abstract fun favoritesDao(): FavoritesDao
    abstract fun priceHistoryDao(): PriceHistoryDao // ← ДОБАВЛЯЕМ
    abstract fun openHistoryDao(): OpenHistoryDao   // ← ДОБАВЛЯЕМ

    fun getDatabase(context: Context): AppDatabase {
        return Instance ?: synchronized(this) {
            Room.databaseBuilder(
                context,
                AppDatabase::class.java,
                "crypto_database"
            )
                .fallbackToDestructiveMigration() // Временное решение
                // .addMigrations(MIGRATION_2_3) // Добавить потом нормальную миграцию
                .build()
                .also { Instance = it }
        }
    }

    companion object {
        @Volatile
        private var Instance: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return Instance ?: synchronized(this) {
                Room.databaseBuilder(
                    context,
                    AppDatabase::class.java,
                    "crypto_database"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { Instance = it }
            }
        }
    }
}