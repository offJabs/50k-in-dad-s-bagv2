package com.example.dlya50kproect

import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object RetrofitInstance {
    private const val BASE_URL = "https://www.okx.com/api/v5/"
    private const val OKX_API_KEY = "32b4780d-1caa-47b0-93e9-3f391aedb862"

    private val okHttpClient = OkHttpClient.Builder()
        .addInterceptor { chain ->
            val request = chain.request().newBuilder()
                .addHeader("OK-ACCESS-KEY", OKX_API_KEY)
                .build()
            chain.proceed(request)
        }
        .build()

    val api: OkxApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(OkxApiService::class.java)
    }
}