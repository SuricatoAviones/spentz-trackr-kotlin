package io.github.suricatoaviones.spentztrackr.data.remote

import io.github.suricatoaviones.spentztrackr.domain.model.AiException
import retrofit2.HttpException
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AiErrors
    @Inject
    constructor() {
        fun map(throwable: Throwable): AiException {
            if (throwable is IOException) {
                return AiException(reason = "network", serverMessage = null, cause = throwable)
            }
            if (throwable is HttpException) {
                val body =
                    throwable
                        .response()
                        ?.errorBody()
                        ?.string()
                        .orEmpty()
                val reason =
                    stringField(body, "reason") ?: when (throwable.code()) {
                        401 -> "unauthorized"
                        403 -> "forbidden"
                        429 -> "rate_limited"
                        503 -> "disabled"
                        else -> null
                    }
                return AiException(
                    reason = reason,
                    serverMessage = stringField(body, "message"),
                    status = throwable.code(),
                    cause = throwable,
                )
            }
            return AiException(reason = null, serverMessage = throwable.message, cause = throwable)
        }

        private fun stringField(
            body: String,
            name: String,
        ): String? {
            val key = body.indexOf("\"$name\"")
            if (key < 0) return null
            val colon = body.indexOf(':', key)
            if (colon < 0) return null
            val start = body.indexOf('"', colon)
            if (start < 0) return null
            val end = body.indexOf('"', start + 1)
            if (end < 0) return null
            return body.substring(start + 1, end).takeIf { it.isNotBlank() }
        }
    }
