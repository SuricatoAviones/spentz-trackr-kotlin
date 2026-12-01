package io.github.suricatoaviones.spentztrackr.data.local

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.suricatoaviones.spentztrackr.core.util.ReceiptFiles
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Guarda comprobantes comprimidos en `filesDir/receipts` (F9): decodifica con
 * sample size, corrige orientación EXIF y escribe JPEG ~1600 px. Solo modo
 * local: el backend acepta multipart, pero su API no expone la descarga con
 * token, así que subirlos dejaría un comprobante invisible desde la app.
 */
@Singleton
class ReceiptStore
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) {
        /** @return nombre de archivo guardado, o null si no se pudo leer. */
        suspend fun save(uri: Uri): String? =
            withContext(Dispatchers.IO) {
                runCatching {
                    val name = "receipt_${UUID.randomUUID()}.jpg"
                    val destination = File(ReceiptFiles.directory(context), name)
                    if (!compressTo(uri, destination)) return@runCatching null
                    name
                }.getOrNull()
            }

        /** Comprime una imagen elegida a JPEG en [destination] (IA, F13). */
        suspend fun compressTo(
            uri: Uri,
            destination: File,
        ): Boolean =
            withContext(Dispatchers.IO) {
                runCatching {
                    val bitmap = decode(uri) ?: return@runCatching false
                    destination.outputStream().use { out ->
                        bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
                    }
                    bitmap.recycle()
                    true
                }.getOrDefault(false)
            }

        suspend fun delete(name: String?) {
            if (name == null) return
            withContext(Dispatchers.IO) {
                runCatching { ReceiptFiles.file(context, name).delete() }
            }
        }

        fun fileFor(name: String): File = ReceiptFiles.file(context, name)

        private fun decode(uri: Uri): Bitmap? {
            val resolver = context.contentResolver
            val bounds =
                BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

            var sample = 1
            while (bounds.outWidth / sample > MAX_DIMENSION || bounds.outHeight / sample > MAX_DIMENSION) {
                sample *= 2
            }
            val options = BitmapFactory.Options().apply { inSampleSize = sample }
            val bitmap = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) } ?: return null
            return rotateIfNeeded(uri, bitmap)
        }

        private fun rotateIfNeeded(
            uri: Uri,
            bitmap: Bitmap,
        ): Bitmap {
            val orientation =
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        ExifInterface(input).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
                    }
                }.getOrNull() ?: ExifInterface.ORIENTATION_NORMAL
            val degrees =
                when (orientation) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            if (degrees == 0f) return bitmap
            val rotated =
                Bitmap.createBitmap(
                    bitmap,
                    0,
                    0,
                    bitmap.width,
                    bitmap.height,
                    Matrix().apply { postRotate(degrees) },
                    true,
                )
            if (rotated !== bitmap) bitmap.recycle()
            return rotated
        }

        private companion object {
            const val JPEG_QUALITY = 82
            const val MAX_DIMENSION = 1_600
        }
    }
