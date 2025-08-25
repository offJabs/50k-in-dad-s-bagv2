package com.example.dlya50kproect

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class CryptoRepository(context: Context) {
    private val cryptoDao = AppDatabase.getDatabase(context).cryptoDao()
    private val favoritesDao = AppDatabase.getDatabase(context).favoritesDao()
    private val priceHistoryDao = AppDatabase.getDatabase(context).priceHistoryDao()
    private val openHistoryDao = AppDatabase.getDatabase(context).openHistoryDao()

    // Для получения данных с Flow (автообновление)
    fun getCryptoFlow(): Flow<List<CryptoCurrency>> {
        return cryptoDao.getAllCryptos().map { entities ->
            entities.map { it.toCryptoCurrency() }
        }
    }

    // Для загрузки и кэширования данных
    suspend fun loadAndCacheCryptoData(): List<CryptoCurrency> = withContext(Dispatchers.IO) {
        try {
            val response = RetrofitInstance.api.getTickers()
            if (response.isSuccessful) {
                val cryptoList = response.body()?.data?.map { cryptoData ->
                    CryptoCurrency(
                        name = cryptoData.instId,
                        price = cryptoData.last,
                        change24h = cryptoData.change24h ?: "N/A"
                    )
                }?.take(10) ?: emptyList()

                // Сохраняем в базу
                val entities = cryptoList.map { crypto ->
                    CryptoEntity(
                        id = crypto.name,
                        name = crypto.name,
                        price = crypto.price,
                        change24h = crypto.change24h
                    )
                }
                cryptoDao.insertAll(entities)

                cryptoList
            } else {
                emptyList()
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    // МЕТОДЫ ДЛЯ ИЗБРАННОГО
    suspend fun toggleFavorite(cryptoId: String, isFavorite: Boolean) {
        if (isFavorite) {
            favoritesDao.addToFavorites(FavoriteEntity(cryptoId))
        } else {
            favoritesDao.removeFromFavorites(cryptoId)
        }
    }

    fun getFavorites(): Flow<List<FavoriteEntity>> {
        return favoritesDao.getFavorites()
    }

    // МЕТОДЫ ДЛЯ ИСТОРИИ ЦЕН
    suspend fun recordPriceHistory(cryptoId: String, price: String) {
        priceHistoryDao.insert(PriceHistoryEntity(cryptoId = cryptoId, price = price))
    }

    fun getPriceHistory(cryptoId: String): Flow<List<PriceHistoryEntity>> {
        return priceHistoryDao.getPriceHistory(cryptoId)
    }

    // МЕТОДЫ ДЛЯ ИСТОРИИ ОТКРЫТИЙ
    suspend fun recordOpenHistory(cryptoId: String) {
        openHistoryDao.insert(OpenHistoryEntity(cryptoId = cryptoId))
    }

    fun getOpenHistory(cryptoId: String): Flow<List<OpenHistoryEntity>> {
        return openHistoryDao.getOpenHistory(cryptoId)
    }

    // ОЧИСТКА КЭША
    suspend fun clearCache() = withContext(Dispatchers.IO) {
        cryptoDao.clearAll()
        favoritesDao.clearAll()
        priceHistoryDao.clearAll()
        openHistoryDao.clearAll()
    }

    suspend fun cleanupOldHistoryRecords(oldestTimestamp: Long) {
        priceHistoryDao.cleanupOldRecords(oldestTimestamp)
        openHistoryDao.cleanupOldRecords(oldestTimestamp)
    }
}

// Extension функция для конвертации
private fun CryptoEntity.toCryptoCurrency(): CryptoCurrency {
    return CryptoCurrency(
        name = this.name,
        price = this.price,
        change24h = this.change24h
    )
}