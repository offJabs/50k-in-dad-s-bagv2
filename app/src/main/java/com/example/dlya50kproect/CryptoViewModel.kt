package com.example.dlya50kproect

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.collect

class CryptoViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = CryptoRepository(application.applicationContext)

    private val _cryptoData = MutableStateFlow(emptyList<CryptoCurrency>())
    val cryptoData: StateFlow<List<CryptoCurrency>> = _cryptoData

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage

    private val _favorites = MutableStateFlow<Set<String>>(emptySet())
    val favorites: StateFlow<Set<String>> = _favorites

    // Flow из базы данных для автоматического обновления UI
    val cryptoFlow = repository.getCryptoFlow()

    init {
        loadFavorites()
        startPeriodicPriceUpdates()
    }

    private fun startPeriodicPriceUpdates() {
        viewModelScope.launch {
            // Ждем первую загрузку данных
            while (cryptoData.value.isEmpty()) {
                delay(1000L)
            }

            // Теперь запускаем периодическое обновление
            while (true) {
                delay(3 * 60 * 1000L) // 3 минуты = 3 * 60 * 1000 миллисекунд
                if (cryptoData.value.isNotEmpty()) {
                    // Записываем историю КАЖДЫЕ 3 минуты независимо от изменения цены
                    cryptoData.value.forEach { crypto ->
                        repository.recordPriceHistory(crypto.name, crypto.price)
                    }
                    println("📊 История цен записана: ${java.util.Date()}")
                }
            }
        }
    }

    fun recordOpenHistory(cryptoId: String) {
        viewModelScope.launch {
            repository.recordOpenHistory(cryptoId)
        }
    }

    fun loadData() {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            try {
                // ТОЛЬКО загружаем данные, НЕ записываем историю здесь!
                val data = repository.loadAndCacheCryptoData()
                _cryptoData.value = data
            } catch (e: Exception) {
                _errorMessage.value = "Ошибка загрузки: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun toggleFavorite(cryptoId: String, isFavorite: Boolean) {
        viewModelScope.launch {
            try {
                repository.toggleFavorite(cryptoId, isFavorite)
                // Обновляем локальное состояние
                val currentFavorites = _favorites.value.toMutableSet()
                if (isFavorite) {
                    currentFavorites.add(cryptoId)
                } else {
                    currentFavorites.remove(cryptoId)
                }
                _favorites.value = currentFavorites

                // Если добавляем в избранное - записываем текущую цену в историю
                if (isFavorite) {
                    val crypto = _cryptoData.value.find { it.name == cryptoId }
                    crypto?.let {
                        repository.recordPriceHistory(cryptoId, it.price)
                    }
                }
            } catch (e: Exception) {
                _errorMessage.value = "Ошибка при изменении избранного: ${e.message}"
            }
        }
    }

    fun getPriceHistory(cryptoId: String) = repository.getPriceHistory(cryptoId)

    fun getOpenHistory(cryptoId: String) = repository.getOpenHistory(cryptoId)

    fun clearCache() {
        viewModelScope.launch {
            repository.clearCache()
            _cryptoData.value = emptyList()
            _favorites.value = emptySet()
        }
    }

    private fun loadFavorites() {
        viewModelScope.launch {
            try {
                repository.getFavorites().collect { favoritesList ->
                    _favorites.value = favoritesList.map { it.cryptoId }.toSet()
                }
            } catch (e: Exception) {
                _errorMessage.value = "Ошибка загрузки избранного: ${e.message}"
            }
        }
    }

    fun cleanupOldHistoryRecords(daysToKeep: Int = 30) {
        viewModelScope.launch {
            try {
                val oldestTimestamp = System.currentTimeMillis() - (daysToKeep * 24 * 60 * 60 * 1000L)
                repository.cleanupOldHistoryRecords(oldestTimestamp)
            } catch (e: Exception) {
                _errorMessage.value = "Ошибка очистки истории: ${e.message}"
            }
        }
    }
}