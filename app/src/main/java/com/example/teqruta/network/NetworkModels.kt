package com.example.teqruta.network

import com.google.gson.annotations.SerializedName

data class ViajeRemotoDto(
    val id: Long? = null,
    val fecha: String,
    val odometro: Double,
    val latitud: Double,
    val longitud: Double,
    val costoEstimado: Int,
    val climaRuta: String,
    val estado: String = "REGISTRADO"
)

data class OpenMeteoResponse(
    @SerializedName("current_weather")
    val currentWeather: CurrentWeather?
)

data class CurrentWeather(
    val temperature: Double,
    val windspeed: Double,
    val weathercode: Int
)