package com.example.rinconsur.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.example.rinconsur.model.HistorialEstadoProbador

@Dao
interface HistorialEstadoDao {

    @Insert
    suspend fun insertar(registro: HistorialEstadoProbador)

    // Cierra el último estado que quedó abierto (fechaFin IS NULL) para ese probador
    @Query("""
        UPDATE historial_estados 
        SET fechaFin = :tiempoCierre 
        WHERE idProbador = :idProbador AND fechaFin IS NULL
    """)
    suspend fun cerrarEstadoActivo(idProbador: Int, tiempoCierre: Long)

    // Obtiene el historial de un probador específico ordenado del más reciente al más antiguo
    @Query("""
        SELECT * FROM historial_estados 
        WHERE idProbador = :idProbador 
        ORDER BY fechaInicio DESC
    """)
    suspend fun obtenerPorProbador(idProbador: Int): List<HistorialEstadoProbador>

    // Obtiene todo el historial general
    @Query("SELECT * FROM historial_estados ORDER BY fechaInicio DESC")
    suspend fun obtenerTodo(): List<HistorialEstadoProbador>
}