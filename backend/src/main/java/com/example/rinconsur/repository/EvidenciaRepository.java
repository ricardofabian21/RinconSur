package com.example.rinconsur.repository;

import com.example.rinconsur.model.Evidencia;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface EvidenciaRepository extends JpaRepository<Evidencia, Long> {

    List<Evidencia> findByIdProbadorOrderByFechaDesc(Integer idProbador);

    List<Evidencia> findAllByOrderByFechaDesc();

    void deleteByIdProbador(Integer idProbador);
}