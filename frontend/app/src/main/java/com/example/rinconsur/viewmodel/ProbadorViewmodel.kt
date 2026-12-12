package com.example.rinconsur.viewmodel

import com.example.rinconsur.api.RetrofitClient
import com.example.rinconsur.api.CambioEstadoRequest
import okhttp3.MultipartBody
import okhttp3.MediaType
import okhttp3.RequestBody
import android.util.Log
import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.runtime.mutableStateMapOf
import java.net.URL
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.rinconsur.model.HistorialEstadoProbador
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.withTransaction
import com.example.rinconsur.api.ApiService
import com.example.rinconsur.database.AppDatabase
import com.example.rinconsur.model.Evidencia
import com.example.rinconsur.model.Probador
import com.example.rinconsur.model.ReporteProbador
import com.example.rinconsur.storage.ProbadorStorage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.File


class ProbadorViewModel(
    application: Application,
    private val database: AppDatabase
) : AndroidViewModel(application) {

    private val storage = ProbadorStorage(application)
    private val probadorDao = database.probadorDao()
    private val evidenciaDao = database.evidenciaDao()

    private val historialDao = database.historialEstadoDao()

    val probadores = mutableStateListOf<Probador>()
    val evidencias = mutableStateListOf<Evidencia>()

    private val fotos = mutableStateMapOf<String, Bitmap>()
    private val fotosDescargando = mutableSetOf<String>()

    var reportes by mutableStateOf<List<ReporteProbador>>(emptyList())
        private set

    var cargandoReportes by mutableStateOf(false)
        private set

    var errorReportes by mutableStateOf<String?>(null)
        private set

    var historialSeleccionado by mutableStateOf<List<HistorialEstadoProbador>>(emptyList())
        private set

    private var cargando = false

    init {
        viewModelScope.launch {
            cargarDatos()
        }
    }

    private suspend fun cargarDatos() {
        withContext(Dispatchers.IO) {
            if (!storage.migracionRoomCompletada()) {
                val antiguos = obtenerProbadoresAntiguos()
                val historial = storage.obtenerHistorial().toMutableList()

                if (historial.isEmpty()) {
                    antiguos.forEach { probador ->
                        val ruta = probador.fotoEvidencia

                        if (ruta != null && File(ruta).exists()) {
                            val fecha = System.currentTimeMillis()
                            val nuevoId = maxOf(
                                fecha,
                                (historial.maxOfOrNull { it.id } ?: 0L) + 1L
                            )

                            historial.add(
                                Evidencia(
                                    id = nuevoId,
                                    idProbador = probador.id,
                                    numeroProbador = probador.numero,
                                    rutaFoto = ruta,
                                    fecha = fecha
                                )
                            )
                        }
                    }
                }

                database.withTransaction {
                    val existentes = probadorDao.obtenerProbadores()
                    val evidenciasExistentes = evidenciaDao.obtenerEvidencias()

                    if (existentes.isEmpty()) {
                        val iniciales = if (antiguos.isNotEmpty()) {
                            antiguos
                        } else {
                            crearProbadoresIniciales()
                        }

                        probadorDao.guardarProbadores(iniciales)
                    }

                    if (evidenciasExistentes.isEmpty() && historial.isNotEmpty()) {
                        evidenciaDao.guardarEvidencias(historial)
                    }
                }

                storage.marcarMigracionRoomCompletada()
            }

            val listaProbadores = probadorDao.obtenerProbadores()
            val listaEvidencias = evidenciaDao.obtenerEvidencias()

            val ahora = System.currentTimeMillis()
            listaProbadores.forEach { probador ->
                if (historialDao.obtenerPorProbador(probador.id).isEmpty()) {
                    historialDao.insertar(
                        HistorialEstadoProbador(
                            idProbador = probador.id,
                            numeroProbador = probador.numero,
                            estado = probador.estado,
                            fechaInicio = probador.inicioOcupacion ?: ahora,
                            fechaFin = null
                        )
                    )
                }
            }

            withContext(Dispatchers.Main) {
                probadores.clear()
                probadores.addAll(listaProbadores)

                evidencias.clear()
                evidencias.addAll(listaEvidencias)

                cargando = false
            }
        }
    }

    private fun obtenerProbadoresAntiguos(): List<Probador> {
        val datos = storage.obtener()

        if (datos.isEmpty()) {
            return emptyList()
        }

        val lista = JSONArray(datos)
        val resultado = mutableListOf<Probador>()

        for (i in 0 until lista.length()) {
            val item = lista.getJSONObject(i)

            resultado.add(
                Probador(
                    id = item.getInt("id"),
                    numero = item.getInt("numero"),
                    estado = item.getString("estado"),
                    inicioOcupacion = if (item.isNull("inicio")) {
                        null
                    } else {
                        item.getLong("inicio")
                    },
                    fotoEvidencia = if (item.isNull("foto")) {
                        null
                    } else {
                        item.getString("foto")
                    }
                )
            )
        }

        return resultado
    }

    private fun crearProbadoresIniciales(): List<Probador> {
        return listOf(
            Probador(1, 1, "Disponible"),
            Probador(2, 2, "Disponible"),
            Probador(
                3,
                3,
                "Ocupado",
                System.currentTimeMillis()
            ),
            Probador(4, 4, "Pendiente de revisión"),
            Probador(5, 5, "En mantención")
        )
    }


    fun cambiarEstado(id: Int, nuevoEstado: String) {

        val probadorActual = probadores.find { it.id == id } ?: return

        if (probadorActual.estado == nuevoEstado) return

        viewModelScope.launch {
            try {
                val actualizado = RetrofitClient.api.cambiarEstado(
                    id,
                    CambioEstadoRequest(nuevoEstado)
                )

                val indice = probadores.indexOfFirst { it.id == id }

                if (indice != -1) {
                    probadores[indice] = actualizado
                }

                Log.d("RETROFIT", "Estado actualizado: $actualizado")

            } catch (e: Exception) {
                Log.e("RETROFIT", "Error al cambiar estado", e)
            }
        }
    }


    fun guardarEvidencia(id: Int, imagen: Bitmap?) {

        if (imagen == null || imagen.isRecycled) return

        viewModelScope.launch {
            try {
                val archivo = withContext(Dispatchers.IO) {
                    val ruta = storage.guardarFoto(id, imagen)
                    File(ruta)
                }

                val cuerpo = RequestBody.create(
                    MediaType.parse("image/jpeg"),
                    archivo
                )

                val parte = MultipartBody.Part.createFormData(
                    "imagen",
                    archivo.name,
                    cuerpo
                )

                RetrofitClient.api.guardarEvidencia(id, parte)

                val actualizado = RetrofitClient.api.cambiarEstado(
                    id,
                    CambioEstadoRequest("Pendiente de revisión")
                )

                val indice = probadores.indexOfFirst { it.id == id }

                if (indice != -1) {
                    probadores[indice] = actualizado
                }

                val listaEvidencias =
                    RetrofitClient.api.obtenerEvidencias()

                evidencias.clear()
                evidencias.addAll(listaEvidencias)

                Log.d("RETROFIT", "Evidencia guardada correctamente")

            } catch (e: Exception) {
                Log.e("RETROFIT", "Error al guardar evidencia", e)
            }
        }
    }

    suspend fun eliminarEvidencia(ruta: String): Boolean {

        val evidencia = evidencias.find {
            it.rutaFoto == ruta
        } ?: return false

        return try {

            val respuesta = RetrofitClient.api.eliminarEvidencia(
                evidencia.id
            )

            if (respuesta.isSuccessful) {

                evidencias.removeAll { it.id == evidencia.id }

                fotos.remove(ruta)

                probarRetrofit()

                Log.d("RETROFIT", "Evidencia eliminada: ${evidencia.id}")

                true

            } else {
                Log.e("RETROFIT", "Error HTTP: ${respuesta.code()}")
                false
            }

        } catch (e: Exception) {
            Log.e("RETROFIT", "Error al eliminar evidencia", e)
            false
        }
    }

    fun obtenerEvidencia(id: Int): Bitmap? {
        val probador = probadores.find { it.id == id }
        val ruta = probador?.fotoEvidencia ?: return null

        return obtenerFotoHistorial(ruta)
    }

    fun obtenerFotoHistorial(ruta: String): Bitmap? {

        fotos[ruta]?.let { return it }

        if (!ruta.startsWith("/uploads/")) {
            return storage.obtenerFoto(ruta)
        }

        if (fotosDescargando.add(ruta)) {
            viewModelScope.launch {
                try {
                    val imagen = withContext(Dispatchers.IO) {

                        val direccion =
                            RetrofitClient.BASE_URL.trimEnd('/') + ruta

                        val conexion = URL(direccion).openConnection()

                        conexion.connectTimeout = 10000
                        conexion.readTimeout = 10000

                        conexion.getInputStream().use {
                            BitmapFactory.decodeStream(it)
                        }
                    }

                    if (imagen != null) {
                        fotos[ruta] = imagen
                    }

                } catch (e: Exception) {
                    Log.e("RETROFIT", "Error al descargar foto", e)
                } finally {
                    fotosDescargando.remove(ruta)
                }
            }
        }

        return null
    }


    fun agregarProbador() {
        viewModelScope.launch {
            try {
                val nuevoProbador = RetrofitClient.api.agregarProbador()

                probadores.add(nuevoProbador)

                Log.d("RETROFIT", "Probador agregado: $nuevoProbador")

            } catch (e: Exception) {
                Log.e("RETROFIT", "Error al agregar probador", e)
            }
        }
    }


    fun eliminarProbador(id: Int) {
        viewModelScope.launch {
            try {
                val respuesta = RetrofitClient.api.eliminarProbador(id)

                if (respuesta.isSuccessful) {
                    probadores.removeAll { it.id == id }

                    Log.d("RETROFIT", "Probador eliminado: $id")
                } else {
                    Log.e("RETROFIT", "Error HTTP: ${respuesta.code()}")
                }

            } catch (e: Exception) {
                Log.e("RETROFIT", "Error al eliminar probador", e)
            }
        }
    }


    fun cargarHistorialProbador(idProbador: Int) {
        viewModelScope.launch {
            historialSeleccionado = emptyList()

            try {
                historialSeleccionado = RetrofitClient.api.obtenerHistorial(
                    idProbador
                )

                Log.d("RETROFIT", "Historial: $historialSeleccionado")

            } catch (e: Exception) {
                Log.e("RETROFIT", "Error al obtener historial", e)
            }
        }
    }

    fun probarRetrofit() {
        viewModelScope.launch {
            try {
                val resultado = RetrofitClient.api.obtenerProbadores()

                probadores.clear()
                probadores.addAll(resultado)

                val listaEvidencias =
                    RetrofitClient.api.obtenerEvidencias()

                evidencias.clear()
                evidencias.addAll(listaEvidencias)

                Log.d("RETROFIT", "Probadores recibidos: $resultado")
                Log.d("RETROFIT", "Evidencias: $listaEvidencias")

            } catch (e: Exception) {
                Log.e("RETROFIT", "Error de conexión", e)
            }
        }
    }

    fun cargarReportes() {
        viewModelScope.launch {
            cargandoReportes = true
            errorReportes = null
            try {
                reportes = RetrofitClient.api.obtenerReportes()
            } catch (e: Exception) {
                errorReportes = "Error al cargar reportes: ${e.message}"
                e.printStackTrace()
            } finally {
                cargandoReportes = false
            }
        }
    }

}

