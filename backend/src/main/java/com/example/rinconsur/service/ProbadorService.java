package com.example.rinconsur.service;

import com.example.rinconsur.dto.ReporteProbadorDTO;
import com.example.rinconsur.model.Evidencia;
import com.example.rinconsur.model.HistorialEstado;
import com.example.rinconsur.model.Probador;
import com.example.rinconsur.repository.EvidenciaRepository;
import com.example.rinconsur.repository.HistorialEstadoRepository;
import com.example.rinconsur.repository.ProbadorRepository;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ProbadorService {

    private final ProbadorRepository probadorRepository;
    private final HistorialEstadoRepository historialEstadoRepository;
    private final EvidenciaRepository evidenciaRepository;

    private final Path directorioUploads = Paths.get("uploads");

    @PostConstruct
    @Transactional
    public void inicializar() {
        try {
            if (!Files.exists(directorioUploads)) {
                Files.createDirectories(directorioUploads);
            }
        } catch (IOException e) {
            throw new RuntimeException("No se pudo crear el directorio uploads", e);
        }

        // Precarga 4 probadores iniciales con su historial si la base de datos está vacía
        if (probadorRepository.count() == 0) {
            long ahora = System.currentTimeMillis();
            for (int i = 1; i <= 4; i++) {
                Probador nuevo = probadorRepository.save(new Probador(null, i, "Disponible", null, null));
                historialEstadoRepository.save(
                        new HistorialEstado(null, nuevo.getId(), nuevo.getNumero(), "Disponible", ahora, null)
                );
            }
        }
    }

    public List<Probador> obtenerTodos() {
        return probadorRepository.findAllByOrderByNumeroAsc();
    }

    @Transactional
    public Probador crearProbador() {
        int siguienteNumero = probadorRepository.findTopByOrderByNumeroDesc()
                .map(p -> p.getNumero() + 1)
                .orElse(1);

        long ahora = System.currentTimeMillis();
        Probador creado = probadorRepository.save(
                new Probador(null, siguienteNumero, "Disponible", null, null)
        );

        historialEstadoRepository.save(
                new HistorialEstado(null, creado.getId(), creado.getNumero(), "Disponible", ahora, null)
        );

        return creado;
    }

    @Transactional
    public Probador cambiarEstado(Integer idProbador, String nuevoEstado) {
        Probador probador = probadorRepository.findById(idProbador)
                .orElseThrow(() -> new IllegalArgumentException("Probador no encontrado con ID: " + idProbador));

        if (probador.getEstado().equals(nuevoEstado)) {
            return probador;
        }

        long ahora = System.currentTimeMillis();
        probador.setEstado(nuevoEstado);
        probador.setInicioOcupacion("Ocupado".equals(nuevoEstado) ? ahora : null);
        Probador actualizado = probadorRepository.save(probador);

        // Cierra el registro activo anterior y abre el nuevo estado en el historial
        historialEstadoRepository.cerrarEstadoActivo(idProbador, ahora);
        historialEstadoRepository.save(
                new HistorialEstado(null, idProbador, probador.getNumero(), nuevoEstado, ahora, null)
        );

        return actualizado;
    }

    @Transactional
    public Probador guardarEvidencia(Integer idProbador, MultipartFile archivo) throws IOException {
        Probador probador = probadorRepository.findById(idProbador)
                .orElseThrow(() -> new IllegalArgumentException("Probador no encontrado con ID: " + idProbador));

        String nombreArchivo = UUID.randomUUID() + "_" + archivo.getOriginalFilename();
        Path destino = directorioUploads.resolve(nombreArchivo);
        Files.copy(archivo.getInputStream(), destino, StandardCopyOption.REPLACE_EXISTING);

        String rutaRelativa = "/uploads/" + nombreArchivo;
        long ahora = System.currentTimeMillis();

        probador.setFotoEvidencia(rutaRelativa);
        Probador actualizado = probadorRepository.save(probador);

        evidenciaRepository.save(
                new Evidencia(null, idProbador, probador.getNumero(), rutaRelativa, ahora)
        );

        return actualizado;
    }

    public List<HistorialEstado> obtenerHistorialPorProbador(Integer idProbador) {
        return historialEstadoRepository.findByIdProbadorOrderByFechaInicioDesc(idProbador);
    }

    public List<Evidencia> obtenerTodasLasEvidencias() {
        return evidenciaRepository.findAllByOrderByFechaDesc();
    }

    // Eliminar evidencia fotográfica
@Transactional(rollbackFor = IOException.class)
public void eliminarEvidencia(Long id) throws IOException {

    Evidencia evidencia = evidenciaRepository.findById(id)
            .orElseThrow(() ->
                    new IllegalArgumentException("Evidencia no encontrada"));

    String ruta = evidencia.getRutaFoto();

    Path carpeta = directorioUploads.toAbsolutePath().normalize();
    Path archivo = carpeta.resolve(
            Paths.get(ruta).getFileName()
    ).normalize();

    if (!ruta.startsWith("/uploads/") || !archivo.startsWith(carpeta)) {
        throw new IllegalArgumentException("Ruta de imagen inválida");
    }

    Probador probador = probadorRepository
            .findById(evidencia.getIdProbador())
            .orElse(null);

    if (probador != null && ruta.equals(probador.getFotoEvidencia())) {
        probador.setFotoEvidencia(null);
        probadorRepository.save(probador);
    }

    evidenciaRepository.delete(evidencia);

    Files.deleteIfExists(archivo);
}

    @Transactional
    public void eliminarProbador(Integer idProbador) {
        if (!probadorRepository.existsById(idProbador)) {
            throw new IllegalArgumentException("Probador no encontrado con ID: " + idProbador);
        }
        historialEstadoRepository.deleteByIdProbador(idProbador);
        evidenciaRepository.deleteByIdProbador(idProbador);
        probadorRepository.deleteById(idProbador);
    }

    public List<ReporteProbadorDTO> generarReportes() {
    List<Probador> probadores = probadorRepository.findAll();
    List<Evidencia> todasLasEvidencias = evidenciaRepository.findAll();
    long ahora = System.currentTimeMillis();

    return probadores.stream().map(probador -> {
        List<HistorialEstado> historial = historialEstadoRepository.findByIdProbadorOrderByFechaInicioDesc(probador.getId());


        Map<String, Long> conteoEstados = historial.stream()
            .filter(h -> h.getEstado() != null && !h.getEstado().equalsIgnoreCase("Disponible"))
            .collect(Collectors.groupingBy(
                HistorialEstado::getEstado,
                Collectors.counting()
            ));


        long milisegundosOcupado = historial.stream()
            .filter(h -> "Ocupado".equalsIgnoreCase(h.getEstado()) && h.getFechaInicio() != null)
            .mapToLong(h -> {
                long fin = (h.getFechaFin() != null) ? h.getFechaFin() : ahora;
                return Math.max(0L, fin - h.getFechaInicio());
            })
            .sum();

        long minutosOcupado = milisegundosOcupado / (1000 * 60);

        // 3. Contar evidencias asociadas a este probador
        long totalEvidencias = todasLasEvidencias.stream()
            .filter(e -> e.getIdProbador() != null && e.getIdProbador().equals(probador.getId()))
            .count();

        return new ReporteProbadorDTO(
            probador.getId(),
            probador.getNumero(),
            probador.getEstado(),
            conteoEstados,
            minutosOcupado,
            totalEvidencias
        );
    }).toList();
}
}