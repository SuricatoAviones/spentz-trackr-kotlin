package io.github.suricatoaviones.spentztrackr.data.remote

import retrofit2.HttpException
import java.io.IOException

/**
 * Fallo recuperable: sin red o servidor temporalmente no disponible (5xx).
 * Estos errores van a la cola offline en vez de perderse en el formulario.
 */
fun Throwable.isTransientNetworkFailure(): Boolean = this is IOException || (this is HttpException && code() in 500..599)
