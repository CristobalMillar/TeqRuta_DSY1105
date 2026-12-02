package com.example.teqruta

import com.example.teqruta.data.local.ViajeDao
import com.example.teqruta.network.CurrentWeather
import com.example.teqruta.network.OpenMeteoApiService
import com.example.teqruta.network.OpenMeteoResponse
import com.example.teqruta.network.TeqRutaApiService
import com.example.teqruta.network.ViajeRemotoDto
import com.example.teqruta.ui.viewmodel.ViajeViewModel
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ViajeViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var dao: ViajeDao
    private lateinit var backendApi: TeqRutaApiService
    private lateinit var climaApi: OpenMeteoApiService
    private lateinit var viewModel: ViajeViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        dao = mockk(relaxed = true)
        backendApi = mockk(relaxed = true)
        climaApi = mockk(relaxed = true)

        every { dao.obtenerTodosLosViajes() } returns flowOf(emptyList())
        viewModel = ViajeViewModel(dao, backendApi, climaApi)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `1_validacion_odometro_invalido_o_negativo_genera_error`() {
        viewModel.onOdometroChange("")
        assertNotNull(viewModel.state.value.odometroError)

        viewModel.onOdometroChange("-50")
        assertEquals("Debe ser un número mayor a 0", viewModel.state.value.odometroError)

        viewModel.onOdometroChange("1250.5")
        assertNull(viewModel.state.value.odometroError)
    }

    @Test
    fun `2_guardar_viaje_incompleto_bloquea_guardado_y_marca_errores`() = runTest {
        viewModel.guardarViaje()
        advanceUntilIdle()

        val estado = viewModel.state.value
        assertFalse(estado.isGuardadoExitoso)
        assertNotNull(estado.odometroError)
        assertNotNull(estado.fotoError)
        assertNotNull(estado.gpsError)
        coVerify(exactly = 0) { dao.insertarViaje(any()) }
    }

    @Test
    fun `3_capturar_gps_consulta_api_externa_open_meteo_exitosamente`() = runTest {
        coEvery { climaApi.obtenerClimaActual(-33.4489, -70.6693) } returns OpenMeteoResponse(
            currentWeather = CurrentWeather(temperature = 22.5, windspeed = 10.0, weathercode = 1)
        )

        viewModel.onLocationCaptured(-33.4489, -70.6693)
        advanceUntilIdle()

        val estado = viewModel.state.value
        assertEquals(-33.4489, estado.latitud, 0.0001)
        assertEquals("22.5°C | Viento 10.0 km/h", estado.climaActual)
        assertFalse(estado.cargandoClima)
    }

    @Test
    fun `4_fallo_api_externa_activa_modo_offline_sin_bloquear_app`() = runTest {
        coEvery { climaApi.obtenerClimaActual(any(), any()) } throws RuntimeException("Sin internet")

        viewModel.onLocationCaptured(-33.4489, -70.6693)
        advanceUntilIdle()

        assertEquals("Modo offline (sin clima externo)", viewModel.state.value.climaActual)
    }

    @Test
    fun `5_guardar_viaje_valido_persiste_en_room_y_sincroniza_post_spring_boot`() = runTest {
        val dtoMock = ViajeRemotoDto(
            id = 1L, fecha = "01/12/2026", odometro = 100.0,
            latitud = -33.4489, longitud = -70.6693, costoEstimado = 35000, climaRuta = "20°C"
        )
        coEvery { climaApi.obtenerClimaActual(any(), any()) } returns OpenMeteoResponse(
            CurrentWeather(20.0, 5.0, 0)
        )
        coEvery { backendApi.crearViajeRemoto(any()) } returns dtoMock
        coEvery { backendApi.obtenerViajesRemotos() } returns listOf(dtoMock)

        viewModel.onOdometroChange("100")
        viewModel.onLocationCaptured(-33.4489, -70.6693)
        viewModel.onPhotoCaptured("foto_odometro.jpg")
        viewModel.guardarViaje()
        advanceUntilIdle()

        assertTrue(viewModel.state.value.isGuardadoExitoso)
        assertEquals("Guardado local + Sincronizado con Spring Boot", viewModel.state.value.mensajeSync)
        coVerify(exactly = 1) { dao.insertarViaje(any()) }
        coVerify(exactly = 1) { backendApi.crearViajeRemoto(any()) }
    }

    @Test
    fun `6_aprobar_y_eliminar_viaje_ejecuta_put_y_delete_en_microservicio`() = runTest {
        val viaje = ViajeRemotoDto(
            id = 10L, fecha = "01/12/2026", odometro = 50.0,
            latitud = -33.4, longitud = -70.6, costoEstimado = 17500, climaRuta = "19°C", estado = "REGISTRADO"
        )
        coEvery { backendApi.actualizarViajeRemoto(10L, any()) } returns viaje.copy(estado = "APROBADO")
        coEvery { backendApi.obtenerViajesRemotos() } returns emptyList()

        viewModel.aprobarViajeRemoto(viaje)
        advanceUntilIdle()
        coVerify(exactly = 1) { backendApi.actualizarViajeRemoto(10L, match { it.estado == "APROBADO" }) }

        viewModel.eliminarViajeRemoto(10L)
        advanceUntilIdle()
        coVerify(exactly = 1) { backendApi.eliminarViajeRemoto(10L) }
    }
}