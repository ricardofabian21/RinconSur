package com.example.rinconsur.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "historial_estados")
data class HistorialEstadoProbador(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val idProbador: Int,
    val numeroProbador: Int,
    val estado: String,
    val fechaInicio: Long,
    val fechaFin: Long? = null
) {
    
    fun obtenerDuracionMs(ahora: Long = System.currentTimeMillis()): Long {
        val fin = fechaFin ?: ahora
        return (fin - fechaInicio).coerceAtLeast(0L)
    }
}