package com.example.rinconsur

import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.Assert.assertEquals

class ProbadorTest {

    @Test
    fun probarProbador() = runBlocking {
        val estado = "Disponible"
        assertEquals("Disponible", estado)
    }
}