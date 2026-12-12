package com.example.rinconsur.dto;

import java.util.Map;

public record ReporteProbadorDTO(
    Integer probadorId,
    Integer numeroProbador,
    String estadoActual,
    Map<String, Long> conteoPorEstado,
    Long tiempoTotalOcupadoMinutos,
    Long cantidadEvidencias
) {}
