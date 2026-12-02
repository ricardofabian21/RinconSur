package com.example.rinconsur.api

data class UsuarioResponse(
    val id: Int,
    val nombre: String,
    val correo: String,
    val rol: String
)