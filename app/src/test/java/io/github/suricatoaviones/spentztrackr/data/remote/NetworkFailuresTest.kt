package io.github.suricatoaviones.spentztrackr.data.remote

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

/** Fallos que deben ir a la cola offline en vez de perderse (F15). */
class NetworkFailuresTest {
    private val contentType = "application/json".toMediaType()

    @Test
    fun `io y 5xx son transitorios`() {
        assertTrue(IOException("sin red").isTransientNetworkFailure())
        assertTrue(http(500).isTransientNetworkFailure())
        assertTrue(http(503).isTransientNetworkFailure())
    }

    @Test
    fun `los 4xx no son transitorios`() {
        assertFalse(http(400).isTransientNetworkFailure())
        assertFalse(http(404).isTransientNetworkFailure())
        assertFalse(http(422).isTransientNetworkFailure())
        assertFalse(IllegalStateException("bug").isTransientNetworkFailure())
    }

    private fun http(code: Int): HttpException = HttpException(Response.error<Any>(code, """{"message":"x"}""".toResponseBody(contentType)))
}
