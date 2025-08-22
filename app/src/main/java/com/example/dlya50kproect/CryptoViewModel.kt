package com.example.dlya50kproect

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
class CryptoViewModel : ViewModel() {
    private val repository = CryptoRepository()
    private val _cryptoData = MutableStateFlow(emptyList<CryptoCurrency>())
    val cryptoData: StateFlow<List<CryptoCurrency>> = _cryptoData

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage

    fun loadData() {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            try {
                _cryptoData.value = repository.getCryptoData()
            } catch (e: Exception) {
                _errorMessage.value = "Ошибка загрузки: ${e.message}"
            } finally {
                _isLoading.value = false
            }
        }
    }
}
//class CryptoViewModel(application: Application) : AndroidViewModel(application) {
//    private val repository = CryptoRepository(application.applicationContext)
//
//    private val _cryptoData = MutableStateFlow(emptyList<CryptoCurrency>())
//    val cryptoData: StateFlow<List<CryptoCurrency>> = _cryptoData
//
//    private val _isLoading = MutableStateFlow(false)
//    val isLoading: StateFlow<Boolean> = _isLoading
//
//    private val _errorMessage = MutableStateFlow<String?>(null)
//    val errorMessage: StateFlow<String?> = _errorMessage
//
//    fun loadData() {
//        viewModelScope.launch {
//            _isLoading.value = true
//            _errorMessage.value = null
//            try {
//                _cryptoData.value = repository.getCryptoData()
//            } catch (e: Exception) {
//                _errorMessage.value = "Ошибка загрузки: ${e.message}"
//            } finally {
//                _isLoading.value = false
//            }
//        }
//    }
//}