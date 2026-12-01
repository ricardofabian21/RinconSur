package com.example.rinconsur.viewmodel

import android.app.Application
import android.graphics.Bitmap
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.rinconsur.model.HistorialEstadoProbador
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.withTransaction
import com.example.rinconsur.database.AppDatabase
import com.example.rinconsur.model.Evidencia
import com.example.rinconsur.model.Probador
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

    var historialSeleccionado by mutableStateOf<List<HistorialEstadoProbador>>(emptyList())
        private set

    private var cargando = true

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

            // Asegura que cada probador existente o precargado tenga al menos su estado inicial en historial_estados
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
        // Evita duplicar registros en el historial si se presiona el mismo estado
        if (probadorActual.estado == nuevoEstado) return

        viewModelScope.launch {
            val ahora = System.currentTimeMillis()
            val probadorActualizado = probadorActual.copy(
                estado = nuevoEstado,
                inicioOcupacion = if (nuevoEstado == "Ocupado") ahora else null
            )

            withContext(Dispatchers.IO) {
                // 1. Actualiza el probador en Room usando tu método existente
                probadorDao.guardarProbador(probadorActualizado)

                // 2. Cierra el estado anterior en el historial poniéndole fechaFin
                historialDao.cerrarEstadoActivo(id, ahora)

                // 3. Abre el nuevo estado en el historial
                historialDao.insertar(
                    HistorialEstadoProbador(
                        idProbador = id,
                        numeroProbador = probadorActual.numero,
                        estado = nuevoEstado,
                        fechaInicio = ahora,
                        fechaFin = null
                    )
                )
            }

            // Actualiza la lista observable en la UI (o llama a cargarProbadores())
            val indice = probadores.indexOfFirst { it.id == id }
            if (indice != -1) {
                probadores[indice] = probadorActualizado
            }
        }
    }

    // --- FUNCIÓN FUSIONADA Y PROTEGIDA CONTRA CRASHES ---
    fun guardarEvidencia(id: Int, imagen: Bitmap?) {
        if (cargando) return
        // 1. Protección contra NullPointerException
        if (imagen == null || imagen.isRecycled) return

        val indice = probadores.indexOfFirst { it.id == id }

        if (indice != -1) {
            val probador = probadores[indice]

            viewModelScope.launch(Dispatchers.IO) {
                try {
                    // 2. Guardar foto en disco en hilo IO en segundo plano
                    val ruta = storage.guardarFoto(id, imagen)
                    val fecha = System.currentTimeMillis()

                    val nuevoId = maxOf(
                        fecha,
                        (evidencias.maxOfOrNull { it.id } ?: 0L) + 1L
                    )

                    val evidencia = Evidencia(
                        id = nuevoId,
                        idProbador = probador.id,
                        numeroProbador = probador.numero,
                        rutaFoto = ruta,
                        fecha = fecha
                    )

                    val actualizado = probador.copy(
                        estado = "Pendiente de revisión",
                        inicioOcupacion = null,
                        fotoEvidencia = ruta
                    )

                    // 3. Persistir transaccionalmente en Room
                    database.withTransaction {
                        evidenciaDao.guardarEvidencia(evidencia)
                        probadorDao.guardarProbador(actualizado)
                    }

                    // 4. Actualizar listas de Compose en el Hilo Principal
                    withContext(Dispatchers.Main) {
                        evidencias.add(0, evidencia)
                        probadores[indice] = actualizado
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }
    }

    suspend fun eliminarEvidencia(ruta: String): Boolean {
        if (cargando) return false

        return try {
            withContext(Dispatchers.IO) {
                val evidencia = evidenciaDao.obtenerEvidencias()
                    .find { it.rutaFoto == ruta }
                    ?: return@withContext false

                database.withTransaction {
                    evidenciaDao.eliminarEvidencia(evidencia)

                    val probadoresActuales = probadorDao.obtenerProbadores()

                    probadoresActuales
                        .filter { it.fotoEvidencia == ruta }
                        .forEach { probador ->
                            probadorDao.guardarProbador(
                                probador.copy(fotoEvidencia = null)
                            )
                        }
                }

                val restantes = evidenciaDao.obtenerEvidencias()
                val probadoresActuales = probadorDao.obtenerProbadores()

                val fotoEnUso = restantes.any { it.rutaFoto == ruta } ||
                        probadoresActuales.any { it.fotoEvidencia == ruta }

                if (!fotoEnUso) {
                    storage.eliminarFoto(ruta)
                }

                withContext(Dispatchers.Main) {
                    evidencias.clear()
                    evidencias.addAll(restantes)

                    probadores.clear()
                    probadores.addAll(probadoresActuales)
                }

                true
            }
        } catch (e: Exception) {
            false
        }
    }

    fun obtenerEvidencia(id: Int): Bitmap? {
        val probador = probadores.find { it.id == id }
        val ruta = probador?.fotoEvidencia ?: return null

        return storage.obtenerFoto(ruta)
    }

    fun obtenerFotoHistorial(ruta: String): Bitmap? {
        return storage.obtenerFoto(ruta)
    }

    fun agregarProbador() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                val nuevoNumero = (probadores.maxOfOrNull { it.numero } ?: 0) + 1
                // Aquí mantienes la misma lógica que ya usas para asignar el id
                val nuevoId = (probadores.maxOfOrNull { it.id } ?: 0) + 1

                val nuevoProbador = Probador(
                    id = nuevoId,
                    numero = nuevoNumero,
                    estado = "Disponible"
                )

                probadorDao.guardarProbador(nuevoProbador)

                // Usas directamente nuevoProbador.id
                historialDao.insertar(
                    HistorialEstadoProbador(
                        idProbador = nuevoProbador.id,
                        numeroProbador = nuevoProbador.numero,
                        estado = nuevoProbador.estado,
                        fechaInicio = System.currentTimeMillis(),
                        fechaFin = null
                    )
                )
            }
            cargarDatos()
        }
    }

    fun eliminarProbador(id: Int) {
        if (cargando) return

        val probador = probadores.find {
            it.id == id
        } ?: return

        probadores.remove(probador)

        viewModelScope.launch(Dispatchers.IO) {
            probadorDao.eliminarProbador(probador)
        }
    }

    fun cargarHistorialProbador(idProbador: Int) {
        viewModelScope.launch {
            historialSeleccionado = withContext(Dispatchers.IO) {
                historialDao.obtenerPorProbador(idProbador)
            }
        }
    }
}