package com.example.teqruta.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.teqruta.data.local.ViajeDao
import com.example.teqruta.data.local.ViajeEntity
import com.example.teqruta.network.OpenMeteoApiService
import com.example.teqruta.network.RetrofitClient
import com.example.teqruta.network.TeqRutaApiService
import com.example.teqruta.network.ViajeRemotoDto
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ViajeFormState(
    val odometro: String = "",
    val odometroError: String? = null,
    val latitud: Double = 0.0,
    val longitud: Double = 0.0,
    val fotoRuta: String = "",
    val fotoError: String? = null,
    val gpsError: String? = null,
    val climaActual: String? = null,
    val cargandoClima: Boolean = false,
    val mensajeSync: String? = null,
    val isGuardadoExitoso: Boolean = false
)

//Correr ViajeViewModel para pruebas
class ViajeViewModel(
    private val dao: ViajeDao,
    private val backendApi: TeqRutaApiService = RetrofitClient.backendApi,
    private val climaApi: OpenMeteoApiService = RetrofitClient.climaApi
) : ViewModel() {

    private val _state = MutableStateFlow(ViajeFormState())
    val state: StateFlow<ViajeFormState> = _state.asStateFlow()

    // Historial local (Room - Offline First)
    val viajesList = dao.obtenerTodosLosViajes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Historial remoto (Spring Boot CRUD)
    private val _viajesRemotos = MutableStateFlow<List<ViajeRemotoDto>>(emptyList())
    val viajesRemotos: StateFlow<List<ViajeRemotoDto>> = _viajesRemotos.asStateFlow()

    private val _cargandoRemoto = MutableStateFlow(false)
    val cargandoRemoto: StateFlow<Boolean> = _cargandoRemoto.asStateFlow()

    fun onOdometroChange(newValue: String) {
        val error = if (newValue.isBlank()) "El odómetro es obligatorio"
        else if (newValue.toDoubleOrNull() == null || newValue.toDouble() <= 0.0) "Debe ser un número mayor a 0"
        else null
        _state.update { it.copy(odometro = newValue, odometroError = error) }
    }

    fun onLocationCaptured(lat: Double, lon: Double) {
        _state.update { it.copy(latitud = lat, longitud = lon, gpsError = null) }
        consultarClimaEnRuta(lat, lon)
    }

    // API Externa: Open-Meteo
    fun consultarClimaEnRuta(lat: Double, lon: Double) {
        viewModelScope.launch {
            _state.update { it.copy(cargandoClima = true) }
            try {
                val respuesta = climaApi.obtenerClimaActual(lat, lon)
                val clima = respuesta.currentWeather
                val textoClima = if (clima != null) {
                    "${clima.temperature}°C | Viento ${clima.windspeed} km/h"
                } else {
                    "Clima no disponible"
                }
                _state.update { it.copy(climaActual = textoClima, cargandoClima = false) }
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        climaActual = "Modo offline (sin clima externo)",
                        cargandoClima = false
                    )
                }
            }
        }
    }

    fun onPhotoCaptured(uri: String) {
        _state.update { it.copy(fotoRuta = uri, fotoError = null) }
    }

    fun guardarViaje() {
        val currentState = _state.value

        val km = currentState.odometro.toDoubleOrNull()
        val hasOdometroError = currentState.odometro.isBlank() || km == null || km <= 0.0
        val hasFotoError = currentState.fotoRuta.isBlank()
        val hasGpsError = currentState.latitud == 0.0 && currentState.longitud == 0.0

        if (hasOdometroError || hasFotoError || hasGpsError) {
            _state.update {
                it.copy(
                    odometroError = if (hasOdometroError) "Ingrese un valor válido" else null,
                    fotoError = if (hasFotoError) "Debe capturar una foto" else null,
                    gpsError = if (hasGpsError) "Debe capturar la ubicación" else null
                )
            }
            return
        }

        viewModelScope.launch {
            val fechaActual = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date())
            val costo = (km!! * 350).toInt()
            val climaTexto = currentState.climaActual ?: "No consultado"

            // 1. Guardar en Room local
            val nuevoViajeLocal = ViajeEntity(
                fecha = fechaActual,
                odometro = km,
                latitud = currentState.latitud,
                longitud = currentState.longitud,
                fotoRuta = currentState.fotoRuta
            )
            dao.insertarViaje(nuevoViajeLocal)

            // 2. Sincronizar POST con Microservicio Spring Boot
            var estadoSync = "Guardado local + Sincronizado con Spring Boot"
            try {
                val dto = ViajeRemotoDto(
                    fecha = fechaActual,
                    odometro = km,
                    latitud = currentState.latitud,
                    longitud = currentState.longitud,
                    costoEstimado = costo,
                    climaRuta = climaTexto,
                    estado = "REGISTRADO"
                )
                backendApi.crearViajeRemoto(dto)
                cargarViajesRemotos()
            } catch (e: Exception) {
                estadoSync = "Guardado en Room (Backend sin conexión)"
            }

            _state.value = ViajeFormState(
                isGuardadoExitoso = true,
                mensajeSync = estadoSync
            )
        }
    }

    // READ (GET): Obtener lista desde Spring Boot
    fun cargarViajesRemotos() {
        viewModelScope.launch {
            _cargandoRemoto.value = true
            try {
                _viajesRemotos.value = backendApi.obtenerViajesRemotos()
            } catch (_: Exception) {
                // Mantiene lista actual si no hay red
            } finally {
                _cargandoRemoto.value = false
            }
        }
    }

    // UPDATE (PUT): Aprobar/actualizar estado en Spring Boot
    fun aprobarViajeRemoto(viaje: ViajeRemotoDto) {
        val id = viaje.id ?: return
        viewModelScope.launch {
            try {
                val actualizado = viaje.copy(estado = "APROBADO")
                backendApi.actualizarViajeRemoto(id, actualizado)
                cargarViajesRemotos()
            } catch (_: Exception) {
            }
        }
    }

    // DELETE: Eliminar registro en Spring Boot
    fun eliminarViajeRemoto(id: Long?) {
        if (id == null) return
        viewModelScope.launch {
            try {
                backendApi.eliminarViajeRemoto(id)
                cargarViajesRemotos()
            } catch (_: Exception) {
            }
        }
    }

    fun resetGuardado() {
        _state.update { it.copy(isGuardadoExitoso = false, mensajeSync = null) }
    }
}