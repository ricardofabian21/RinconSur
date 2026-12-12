package com.example.rinconsur.model

data class ReporteProbador(
    val probadorId: Int,
    val numeroProbador: Int,
    val estadoActual: String,
    val conteoPorEstado: Map<String, Long>,
    val tiempoTotalOcupadoMinutos: Long,
    val cantidadEvidencias: Long
)