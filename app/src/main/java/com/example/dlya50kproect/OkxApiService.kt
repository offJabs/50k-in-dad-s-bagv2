package com.example.dlya50kproect

import retrofit2.Response
import retrofit2.http.GET

interface OkxApiService {
    @GET("market/tickers?instType=SPOT")
    suspend fun getTickers(): Response<CryptoResponse>
}