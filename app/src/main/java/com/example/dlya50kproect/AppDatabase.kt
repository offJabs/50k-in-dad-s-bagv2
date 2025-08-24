package com.example.dlya50kproect

import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import android.content.Context

@Database(
    entities = [
        CryptoEntity::class,
        FavoriteEntity::class, // Добавляем избранное
        PriceHistoryEntity::class // Добавляем историю цен
    ],
    version = 2, // Увеличиваем версию!
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun cryptoDao(): CryptoDao
    abstract fun favoritesDao(): FavoritesDao // Новый Dao!
    abstract fun priceHistoryDao(): PriceHistoryDao// Новый Dao!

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