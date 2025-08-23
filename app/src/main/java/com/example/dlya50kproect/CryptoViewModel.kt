package com.example.dlya50kproect

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.asLiveData
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class CryptoViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = CryptoRepository(application.applicationContext)

    private val _cryptoData = MutableStateFlow(emptyList<CryptoCurrency>())
    val cryptoData: StateFlow<List<CryptoCurrency>> = _cryptoData

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage

    // Flow из базы данных для автоматического обновления UI
    val cryptoFlow = repository.getCryptoFlow()

    fun loadData() {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            try {
                // Загружаем данные и сохраняем в базу
                val data = repository.loadAndCacheCryptoData()
                _cryptoData.value = data
            } catch (e: Exception) {
                _errorMessage.value = "Ошибка загрузки: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun clearCache() {
        viewModelScope.launch {
            repository.clearCache()
            _cryptoData.value = emptyList()
        }
    }
}