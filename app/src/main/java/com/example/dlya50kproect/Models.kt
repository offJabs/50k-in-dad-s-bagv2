package com.example.dlya50kproect

import com.google.gson.annotations.SerializedName

data class CryptoResponse(
    @SerializedName("data") val data: List<CryptoData>
)

data class CryptoData(
    @SerializedName("instId") val instId: String,
    @SerializedName("last") val last: String,
    @SerializedName("change24h") val change24h: String? = "N/A"
)

data class CryptoCurrency(
    val name: String,
    val price: String,
    val change24h: String,
    val isFavorite: Boolean = false
)