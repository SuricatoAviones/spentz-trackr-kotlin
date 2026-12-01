package io.github.suricatoaviones.spentztrackr.data.backup

/** Fallos de copia/restauración con un motivo estable para traducir en UI. */
class BackupException(
    val reason: BackupError,
    cause: Throwable? = null,
) : Exception(reason.name, cause)

enum class BackupError {
    INVALID_FORMAT,
    UNSUPPORTED_VERSION,
    WRONG_MODE,
    CORRUPTED,
    EMPTY,
    TOO_LARGE,
    IO,
}
