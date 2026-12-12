package com.example.rinconsur.api

import com.example.rinconsur.model.Probador
import com.example.rinconsur.model.HistorialEstadoProbador
import com.example.rinconsur.model.Evidencia
import com.example.rinconsur.model.ReporteProbador
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.DELETE
import retrofit2.http.Path
import retrofit2.http.Body
import retrofit2.http.Multipart
import retrofit2.http.Part
import okhttp3.MultipartBody

interface ApiService {

    // Obtener probadores
    @GET("api/probadores")
    suspend fun obtenerProbadores(): List<Probador>


    // Agregar probador
    @POST("api/probadores")
    suspend fun agregarProbador(): Probador


    // Cambiar estado
    @PUT("api/probadores/{id}/estado")
    suspend fun cambiarEstado(
        @Path("id") id: Int,
        @Body estado: CambioEstadoRequest
    ): Probador


    // Eliminar probador
    @DELETE("api/probadores/{id}")
    suspend fun eliminarProbador(
        @Path("id") id: Int
    ): Response<Unit>


    // Obtener historial
    @GET("api/probadores/{id}/historial")
    suspend fun obtenerHistorial(
        @Path("id") id: Int
    ): List<HistorialEstadoProbador>


    // Guardar evidencia fotográfica
    @Multipart
    @POST("api/probadores/{id}/evidencia")
    suspend fun guardarEvidencia(
        @Path("id") id: Int,
        @Part imagen: MultipartBody.Part
    ): Probador


    // Obtener evidencias
    @GET("api/probadores/evidencias")
    suspend fun obtenerEvidencias(): List<Evidencia>

    // DELETE - Eliminar evidencia
    @DELETE("api/probadores/evidencias/{id}")
    suspend fun eliminarEvidencia(
        @Path("id") id: Long
    ): Response<Unit>


    // Iniciar sesión
    @POST("api/auth/login")
    suspend fun login(
        @Body datos: LoginRequest
    ): Response<UsuarioResponse>


    // Obtener usuarios
    @GET("api/auth/usuarios")
    suspend fun obtenerUsuarios(): List<UsuarioResponse>

    // Registrar usuario
    @POST("api/auth/registro")
    suspend fun registrarUsuario(
        @Body datos: RegistroRequest
    ): Response<UsuarioResponse>

    // PUT - Actualizar usuario
    @PUT("api/auth/usuarios/{id}")
    suspend fun actualizarUsuario(
        @Path("id") id: Int,
        @Body datos: RegistroRequest
    ): Response<UsuarioResponse>


    // DELETE - Eliminar usuario
    @DELETE("api/auth/usuarios/{id}")
    suspend fun eliminarUsuario(
        @Path("id") id: Int
    ): Response<Unit>

    @GET("api/probadores/reportes")
    suspend fun obtenerReportes(): List<ReporteProbador>

}