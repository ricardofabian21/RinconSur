package com.example.rinconsur.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;



@Data
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "historial_estados")
public class HistorialEstado {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "id_probador", nullable = false)
    private Integer idProbador;

    @Column(name = "numero_probador", nullable = false)
    private Integer numeroProbador;

    @Column(nullable = false)
    private String estado;

    @Column(name = "fecha_inicio", nullable = false)
    private Long fechaInicio;

    @Column(name = "fecha_fin")
    private Long fechaFin;
}