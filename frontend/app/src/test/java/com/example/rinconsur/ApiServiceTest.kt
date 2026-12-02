package com.example.rinconsur

import com.example.rinconsur.api.ApiService
import com.example.rinconsur.api.CambioEstadoRequest
import com.example.rinconsur.api.LoginRequest
import com.example.rinconsur.api.RegistroRequest
import com.example.rinconsur.api.UsuarioResponse
import com.example.rinconsur.model.Evidencia
import com.example.rinconsur.model.HistorialEstadoProbador
import com.example.rinconsur.model.Probador
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType
import okhttp3.MultipartBody
import okhttp3.ResponseBody
import okio.Buffer
import okio.BufferedSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Response

class ApiServiceTest {

    private lateinit var apiFake: ApiService

    // Simular un ResponseBody vacío
    private fun emptyResponseBody(): ResponseBody = object : ResponseBody() {
        override fun contentType(): MediaType? = null
        override fun contentLength(): Long = 0L
        override fun source(): BufferedSource = Buffer()
    }

    private class FakeApiService(private val emptyBody: ResponseBody) : ApiService {

        private val probadores = mutableListOf(
            Probador(
                id = 1,
                numero = 1,
                estado = "Disponible",
                inicioOcupacion = null,
                fotoEvidencia = null
            )
        )

        override suspend fun login(datos: LoginRequest): Response<UsuarioResponse> {
            return if (datos.correo == "admin@rinconsur.cl" && datos.password == "1234") {
                Response.success(
                    UsuarioResponse(
                        id = 1,
                        nombre = "Administrador",
                        correo = datos.correo,
                        rol = "ADMIN"
                    )
                )
            } else {
                Response.error(401, emptyBody)
            }
        }

        override suspend fun cambiarEstado(id: Int, estado: CambioEstadoRequest): Probador {
            val index = probadores.indexOfFirst { it.id == id }
            if (index == -1) {
                throw IllegalArgumentException("Probador no encontrado")
            }

            val actualizado = probadores[index].copy(
                estado = estado.estado,
                inicioOcupacion = if (estado.estado == "Ocupado") 1700000000L else null
            )
            probadores[index] = actualizado
            return actualizado
        }

        // Métodos restantes de la interfaz requeridos por compilación
        override suspend fun obtenerProbadores(): List<Probador> = probadores
        override suspend fun agregarProbador(): Probador = TODO("No usado en este test")
        override suspend fun eliminarProbador(id: Int): Response<Unit> = TODO("No usado en este test")
        override suspend fun obtenerHistorial(id: Int): List<HistorialEstadoProbador> = TODO("No usado en este test")
        override suspend fun guardarEvidencia(id: Int, imagen: MultipartBody.Part): Probador = TODO("No usado en este test")
        override suspend fun obtenerEvidencias(): List<Evidencia> = TODO("No usado en este test")
        override suspend fun eliminarEvidencia(id: Long): Response<Unit> = TODO("No usado en este test")
        override suspend fun obtenerUsuarios(): List<UsuarioResponse> = TODO("No usado en este test")
        override suspend fun registrarUsuario(datos: RegistroRequest): Response<UsuarioResponse> = TODO("No usado en este test")
        override suspend fun actualizarUsuario(id: Int, datos: RegistroRequest): Response<UsuarioResponse> = TODO("No usado en este test")
        override suspend fun eliminarUsuario(id: Int): Response<Unit> = TODO("No usado en este test")
    }

    @Before
    fun setup() {
        apiFake = FakeApiService(emptyResponseBody())
    }



    // PRUEBAS DE LOGIN

    @Test
    fun login_credencialesValidas_devuelveExito() = runTest {
        val response = apiFake.login(LoginRequest("admin@rinconsur.cl", "1234"))

        assertTrue("El login debe ser exitoso", response.isSuccessful)
        assertNotNull("El usuario no debe ser nulo", response.body())
        assertEquals("ADMIN", response.body()?.rol)
    }

    @Test
    fun login_claveIncorrecta_devuelveError401() = runTest {
        val response = apiFake.login(LoginRequest("admin@rinconsur.cl", "clave_mal"))

        assertFalse("El login debe fallar", response.isSuccessful)
        assertEquals("Debe retornar código 401", 401, response.code())
    }



    // PRUEBAS DE CAMBIO DE ESTADO

    @Test
    fun cambiarEstado_probadorExistente_actualizaAEstadoOcupado() = runTest {
        val resultado = apiFake.cambiarEstado(1, CambioEstadoRequest("Ocupado"))

        assertEquals(1, resultado.id)
        assertEquals("Ocupado", resultado.estado)
        assertNotNull("Debe asignar timestamp de ocupación", resultado.inicioOcupacion)
    }

    @Test
    fun cambiarEstado_probadorInexistente_lanzaExcepcion() {
        val excepcion = assertThrows(IllegalArgumentException::class.java) {
            kotlinx.coroutines.runBlocking {
                apiFake.cambiarEstado(999, CambioEstadoRequest("Ocupado"))
            }
        }

        assertEquals("Probador no encontrado", excepcion.message)
    }
}