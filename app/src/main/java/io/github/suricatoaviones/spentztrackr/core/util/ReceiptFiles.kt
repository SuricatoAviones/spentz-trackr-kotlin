package io.github.suricatoaviones.spentztrackr.core.util

import android.content.Context
import java.io.File

/**
 * Ubicación app-scoped de los comprobantes (F9): `filesDir/receipts`. En la
 * base solo se guarda el nombre del archivo, nunca una ruta absoluta.
 */
object ReceiptFiles {
    private const val DIRECTORY = "receipts"

    fun directory(context: Context): File = File(context.filesDir, DIRECTORY).apply { mkdirs() }

    fun file(
        context: Context,
        name: String,
    ): File = File(directory(context), name)
}
