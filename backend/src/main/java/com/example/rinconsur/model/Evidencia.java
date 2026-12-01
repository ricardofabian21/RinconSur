package com.example.rinconsur.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;


@Data
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "evidencias")
public class Evidencia {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "id_probador", nullable = false)
    private Integer idProbador;

    @Column(name = "numero_probador", nullable = false)
    private Integer numeroProbador;

    @Column(name = "ruta_foto", nullable = false)
    private String rutaFoto;

    @Column(nullable = false)
    private Long fecha;
}
