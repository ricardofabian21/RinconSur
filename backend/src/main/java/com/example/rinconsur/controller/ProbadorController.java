package com.example.rinconsur.controller;

import com.example.rinconsur.dto.CambioEstadoRequest;
import com.example.rinconsur.dto.ReporteProbadorDTO;
import com.example.rinconsur.model.Evidencia;
import com.example.rinconsur.model.HistorialEstado;
import com.example.rinconsur.model.Probador;
import com.example.rinconsur.service.ProbadorService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/probadores")
@CrossOrigin(origins = "*")
@RequiredArgsConstructor
public class ProbadorController {

    private final ProbadorService probadorService;

    @GetMapping
    public ResponseEntity<List<Probador>> listarProbadores() {
        return ResponseEntity.ok(probadorService.obtenerTodos());
    }

    @PostMapping
    public ResponseEntity<Probador> crearProbador() {
        Probador creado = probadorService.crearProbador();
        return ResponseEntity.status(HttpStatus.CREATED).body(creado);
    }

    @PutMapping("/{id}/estado")
    public ResponseEntity<?> cambiarEstado(
            @PathVariable Integer id,
            @RequestBody CambioEstadoRequest request
    ) {
        try {
            Probador actualizado = probadorService.cambiarEstado(id, request.getEstado());
            return ResponseEntity.ok(actualizado);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/{id}/historial")
    public ResponseEntity<List<HistorialEstado>> obtenerHistorial(@PathVariable Integer id) {
        return ResponseEntity.ok(probadorService.obtenerHistorialPorProbador(id));
    }

    @PostMapping(value = "/{id}/evidencia", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> subirEvidencia(
            @PathVariable Integer id,
            @RequestPart("imagen") MultipartFile imagen
    ) {
        if (imagen.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("error", "El archivo de imagen está vacío"));
        }
        try {
            Probador actualizado = probadorService.guardarEvidencia(id, imagen);
            return ResponseEntity.ok(actualizado);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", e.getMessage()));
        } catch (IOException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", "Error al guardar la imagen en el servidor"));
        }
    }

    @GetMapping("/evidencias")
    public ResponseEntity<List<Evidencia>> listarEvidencias() {
        return ResponseEntity.ok(probadorService.obtenerTodasLasEvidencias());
    }

    // DELETE - Eliminar evidencia fotográfica
@DeleteMapping("/evidencias/{id}")
public ResponseEntity<?> eliminarEvidencia(
        @PathVariable Long id) {

    try {
        probadorService.eliminarEvidencia(id);

        return ResponseEntity.noContent().build();

    } catch (IllegalArgumentException e) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(Map.of("error", e.getMessage()));

    } catch (IOException e) {
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Map.of("error", "Error al eliminar la imagen"));
    }
}

    @DeleteMapping("/{id}")
    public ResponseEntity<?> eliminarProbador(@PathVariable Integer id) {
        try {
            probadorService.eliminarProbador(id);
            return ResponseEntity.noContent().build();
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/reportes")
    public ResponseEntity<List<ReporteProbadorDTO>> obtenerReportes() {
        return ResponseEntity.ok(probadorService.generarReportes());
    }
}
