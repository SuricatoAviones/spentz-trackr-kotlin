package io.github.suricatoaviones.spentztrackr.data.remote

import io.github.suricatoaviones.spentztrackr.data.settings.SettingsStore
import kotlinx.coroutines.runBlocking
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Interceptor
import okhttp3.Response
import javax.inject.Inject

/**
 * La URL guardada es la raíz del servidor (docs/04); la API vive bajo
 * `/api/v1` (bootstrap/app.php del backend). Se compone aquí una sola vez para
 * no repetir el prefijo en cada endpoint de `SpentzApi`.
 */
internal fun apiV1Path(path: String): String = if (path.startsWith("/api/v1/")) path else "/api/v1$path"

/**
 * Reescribe scheme/host/puerto de cada request con la URL del servidor que
 * el usuario guardó en settings — la URL es decisión de runtime, no de
 * compilación (docs/05). Corre en hilos de OkHttp: el bloqueo es aceptable.
 */
class DynamicBaseUrlInterceptor
    @Inject
    constructor(
        private val settings: SettingsStore,
    ) : Interceptor {
        override fun intercept(chain: Interceptor.Chain): Response {
            val request = chain.request()
            val configured = runBlocking { settings.snapshot().serverUrl } ?: return chain.proceed(request)
            val baseUrl = configured.toHttpUrlOrNull() ?: return chain.proceed(request)

            val newUrl =
                request.url
                    .newBuilder()
                    .scheme(baseUrl.scheme)
                    .host(baseUrl.host)
                    .port(baseUrl.port)
                    .encodedPath(apiV1Path(request.url.encodedPath))
                    .build()

            return chain.proceed(request.newBuilder().url(newUrl).build())
        }
    }
