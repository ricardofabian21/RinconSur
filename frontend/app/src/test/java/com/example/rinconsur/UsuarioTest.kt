package com.example.rinconsur

import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.Assert.assertEquals

class UsuarioTest {

    @Test
    fun probarUsuario() = runBlocking {
        val rol = "Administrador"
        assertEquals("Administrador", rol)
    }
}