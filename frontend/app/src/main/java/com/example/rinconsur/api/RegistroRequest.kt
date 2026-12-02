package com.example.rinconsur.api

data class RegistroRequest(
    val nombre: String,
    val correo: String,
    val password: String,
    val rol: String
)