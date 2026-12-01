package io.github.suricatoaviones.spentztrackr.data.local

import android.content.Context
import android.net.Uri
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.suricatoaviones.spentztrackr.domain.model.AiUpload
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Prepara archivos para `ai/receipts/scan` y `ai/statements/scan`.
 *
 * Las imágenes se reducen a JPEG (mismo decodificado EXIF/1600 px que los
 * comprobantes) y los PDF se copian tal cual. Todo vive en `cacheDir` y se
 * borra al terminar la petición: la IA no deja una copia permanente.
 */
@Singleton
class AiFileStager
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
        private val receipts: ReceiptStore,
    ) {
        suspend fun stage(uri: Uri): AiUpload? =
            withContext(Dispatchers.IO) {
                runCatching {
                    val mime = context.contentResolver.getType(uri).orEmpty()
                    val directory = File(context.cacheDir, "ai-uploads").apply { mkdirs() }

                    when {
                        mime == PDF -> {
                            val destination = File(directory, "statement_${UUID.randomUUID()}.pdf")
                            context.contentResolver.openInputStream(uri)?.use { input ->
                                destination.outputStream().use { output -> input.copyTo(output) }
                            } ?: return@runCatching null

                            if (destination.length() > MAX_BYTES) {
                                destination.delete()
                                return@runCatching null
                            }
                            AiUpload(destination, PDF)
                        }

                        mime.startsWith("image/") || mime.isEmpty() -> {
                            val destination = File(directory, "image_${UUID.randomUUID()}.jpg")
                            if (!receipts.compressTo(uri, destination)) return@runCatching null
                            AiUpload(destination, "image/jpeg")
                        }

                        else -> null
                    }
                }.getOrNull()
            }

        fun cleanup(uploads: List<AiUpload>) {
            uploads.forEach { runCatching { it.file.delete() } }
        }

        private companion object {
            const val PDF = "application/pdf"
            const val MAX_BYTES = 7L * 1024 * 1024
        }
    }
