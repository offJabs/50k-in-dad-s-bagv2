package com.example.dlya50kproect

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
class CryptoRepository {
    suspend fun getCryptoData(): List<CryptoCurrency> {
        return try {
            val response = RetrofitInstance.api.getTickers()
            if (response.isSuccessful) {
                response.body()?.data?.map { cryptoData ->
                    CryptoCurrency(
                        name = cryptoData.instId,
                        price = cryptoData.last,
                        change24h = cryptoData.change24h ?: "N/A"
                    )
                }?.take(10) ?: emptyList()
            } else {
                emptyList()
            }
        } catch (e: Exception) {
            emptyList()
        }
    }
}
//class CryptoRepository(context: Context) {
//    private val database = AppDatabase.getDatabase(context)
//    private val cryptoDao = database.cryptoDao()
//
//    suspend fun getCryptoData(): List<CryptoCurrency> = withContext(Dispatchers.IO) {
//        // Пробуем получить из базы
//        val cachedData = cryptoDao.getAll()
//        if (cachedData.isNotEmpty()) {
//            return@withContext cachedData.map {
//                CryptoCurrency(it.name, it.price, it.change24h)
//            }
//        }
//
//        // Если в базе нет - грузим из API
//        try {
//            val response = RetrofitInstance.api.getTickers()
//            if (response.isSuccessful) {
//                val cryptoList = response.body()?.data?.map { cryptoData ->
//                    CryptoCurrency(
//                        name = cryptoData.instId,
//                        price = cryptoData.last,
//                        change24h = cryptoData.change24h ?: "N/A"
//                    )
//                }?.take(10) ?: emptyList()
//
//                // Сохраняем в базу
//                val entities = cryptoList.map { crypto ->
//                    CryptoEntity(
//                        id = crypto.name,
//                        name = crypto.name,
//                        price = crypto.price,
//                        change24h = crypto.change24h
//                    )
//                }
//                cryptoDao.insertAll(entities)
//
//                cryptoList
//            } else {
//                emptyList()
//            }
//        } catch (e: Exception) {
//            emptyList()
//        }
//    }
//}