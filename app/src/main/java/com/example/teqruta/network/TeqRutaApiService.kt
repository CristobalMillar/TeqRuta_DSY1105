package com.example.teqruta.network

import retrofit2.Response
import retrofit2.http.*

interface TeqRutaApiService {
    @GET("api/viajes")
    suspend fun obtenerViajesRemotos(): List<ViajeRemotoDto>

    @POST("api/viajes")
    suspend fun crearViajeRemoto(@Body viaje: ViajeRemotoDto): ViajeRemotoDto

    @PUT("api/viajes/{id}")
    suspend fun actualizarViajeRemoto(
        @Path("id") id: Long,
        @Body viaje: ViajeRemotoDto
    ): ViajeRemotoDto

    @DELETE("api/viajes/{id}")
    suspend fun eliminarViajeRemoto(@Path("id") id: Long): Response<Unit>
}