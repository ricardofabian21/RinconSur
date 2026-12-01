package com.example.rinconsur.repository;

import com.example.rinconsur.model.Probador;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ProbadorRepository extends JpaRepository<Probador, Integer> {

    List<Probador> findAllByOrderByNumeroAsc();

    Optional<Probador> findTopByOrderByNumeroDesc();
}
