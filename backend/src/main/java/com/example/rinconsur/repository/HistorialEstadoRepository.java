package com.example.rinconsur.repository;

import com.example.rinconsur.model.HistorialEstado;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface HistorialEstadoRepository extends JpaRepository<HistorialEstado, Long> {

    List<HistorialEstado> findByIdProbadorOrderByFechaInicioDesc(Integer idProbador);

    List<HistorialEstado> findAllByOrderByFechaInicioDesc();

    @Modifying
    @Query("UPDATE HistorialEstado h SET h.fechaFin = :tiempoCierre WHERE h.idProbador = :idProbador AND h.fechaFin IS NULL")
    void cerrarEstadoActivo(@Param("idProbador") Integer idProbador, @Param("tiempoCierre") Long tiempoCierre);

    void deleteByIdProbador(Integer idProbador);
}