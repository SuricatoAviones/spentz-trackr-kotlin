package io.github.suricatoaviones.spentztrackr.data.remote

import org.junit.Assert.assertEquals
import org.junit.Test

/** Composición del prefijo `/api/v1` sobre la URL raíz guardada (F13 fix). */
class ApiPathTest {
    @Test
    fun `añade el prefijo de la API a una ruta normal`() {
        assertEquals("/api/v1/auth/login", apiV1Path("/auth/login"))
        assertEquals("/api/v1/ai/settings", apiV1Path("/ai/settings"))
    }

    @Test
    fun `no duplica el prefijo si ya viene incluido`() {
        assertEquals("/api/v1/ai/settings", apiV1Path("/api/v1/ai/settings"))
    }

    @Test
    fun `conserva la raíz`() {
        assertEquals("/api/v1/", apiV1Path("/"))
    }
}
