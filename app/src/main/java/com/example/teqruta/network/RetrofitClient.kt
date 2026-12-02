package com.example.teqruta.network

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query

interface OpenMeteoApiService {
    @GET("v1/forecast")
    suspend fun obtenerClimaActual(
        @Query("latitude") lat: Double,
        @Query("longitude") lon: Double,
        @Query("current_weather") currentWeather: Boolean = true
    ): OpenMeteoResponse
}

object RetrofitClient {
    private const val BASE_URL_BACKEND = "http://10.0.2.2:8081/"
    private const val BASE_URL_CLIMA = "https://api.open-meteo.com/"

    val backendApi: TeqRutaApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL_BACKEND)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(TeqRutaApiService::class.java)
    }

    val climaApi: OpenMeteoApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL_CLIMA)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(OpenMeteoApiService::class.java)
    }
}