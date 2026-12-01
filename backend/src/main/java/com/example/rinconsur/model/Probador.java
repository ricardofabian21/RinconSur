package com.example.rinconsur.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;



@Data
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "probadores")
public class Probador {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @Column(nullable = false, unique = true)
    private Integer numero;

    @Column(nullable = false)
    private String estado;

    @Column(name = "inicio_ocupacion")
    private Long inicioOcupacion;

    @Column(name = "foto_evidencia")
    private String fotoEvidencia;
}
