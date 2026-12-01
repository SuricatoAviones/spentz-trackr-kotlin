package io.github.suricatoaviones.spentztrackr.data.backup

import kotlinx.serialization.json.Json
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.security.MessageDigest
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/** Serialización, hash y ZIP del backup local; sin dependencias de Android. */
object BackupArchive {
    const val MANIFEST_ENTRY = "manifest.json"
    const val DATA_ENTRY = "data.json"
    const val CSV_ENTRY = "movimientos.csv"
    const val RECEIPTS_PREFIX = "receipts/"

    private const val MAX_ENTRIES = 10_000
    private const val MAX_DATA_BYTES = 50L * 1024 * 1024
    private const val MAX_RECEIPT_BYTES = 12L * 1024 * 1024
    private const val MAX_TOTAL_BYTES = 250L * 1024 * 1024

    private val json =
        Json {
            prettyPrint = true
            encodeDefaults = true
            explicitNulls = false
            ignoreUnknownKeys = true
        }

    data class Content(
        val manifest: BackupManifest,
        val data: BackupData,
        val receipts: Map<String, ByteArray>,
    )

    fun encodeData(data: BackupData): ByteArray = json.encodeToString(BackupData.serializer(), data).toByteArray()

    fun encodeManifest(manifest: BackupManifest): ByteArray = json.encodeToString(BackupManifest.serializer(), manifest).toByteArray()

    fun sha256(bytes: ByteArray): String =
        MessageDigest
            .getInstance("SHA-256")
            .digest(bytes)
            .joinToString("") { "%02x".format(it) }

    fun buildZip(
        manifest: BackupManifest,
        data: BackupData,
        csv: String,
        receipts: Map<String, ByteArray>,
    ): ByteArray {
        val dataBytes = encodeData(data)
        val manifestBytes = encodeManifest(manifest)
        val output = ByteArrayOutputStream()
        ZipOutputStream(output).use { zip ->
            write(zip, MANIFEST_ENTRY, manifestBytes)
            write(zip, DATA_ENTRY, dataBytes)
            write(zip, CSV_ENTRY, csv.toByteArray(Charsets.UTF_8))
            receipts.forEach { (name, bytes) ->
                write(zip, "$RECEIPTS_PREFIX$name", bytes)
            }
        }
        return output.toByteArray()
    }

    fun readZip(bytes: ByteArray): Content {
        if (bytes.isEmpty()) throw BackupException(BackupError.EMPTY)
        var manifest: BackupManifest? = null
        var data: BackupData? = null
        var dataBytes: ByteArray? = null
        val receipts = mutableMapOf<String, ByteArray>()
        var entries = 0
        var total = 0L

        try {
            ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
                while (true) {
                    val entry = zip.nextEntry ?: break
                    if (++entries > MAX_ENTRIES) throw BackupException(BackupError.TOO_LARGE)
                    if (entry.isDirectory) continue

                    val content = zip.readLimited(MAX_RECEIPT_BYTES, MAX_TOTAL_BYTES - total)
                    total += content.size
                    when {
                        entry.name == MANIFEST_ENTRY -> {
                            if (content.size > MAX_DATA_BYTES) throw BackupException(BackupError.TOO_LARGE)
                            manifest = json.decodeFromString(BackupManifest.serializer(), content.decodeToString())
                        }

                        entry.name == DATA_ENTRY -> {
                            if (content.size > MAX_DATA_BYTES) throw BackupException(BackupError.TOO_LARGE)
                            dataBytes = content
                            data = json.decodeFromString(BackupData.serializer(), content.decodeToString())
                        }

                        entry.name.startsWith(RECEIPTS_PREFIX) -> {
                            val name = entry.name.removePrefix(RECEIPTS_PREFIX)
                            if (name.isNotBlank()) receipts[name] = content
                        }
                    }
                }
            }
        } catch (e: BackupException) {
            throw e
        } catch (t: Throwable) {
            throw BackupException(BackupError.CORRUPTED, t)
        }

        val parsedManifest = manifest ?: throw BackupException(BackupError.INVALID_FORMAT)
        val parsedData = data ?: throw BackupException(BackupError.INVALID_FORMAT)
        if (parsedManifest.format != BackupFormat.NAME) throw BackupException(BackupError.INVALID_FORMAT)
        if (parsedManifest.version > BackupFormat.VERSION) {
            throw BackupException(BackupError.UNSUPPORTED_VERSION)
        }
        if (parsedManifest.version < 1) throw BackupException(BackupError.UNSUPPORTED_VERSION)
        if (parsedManifest.mode != BackupFormat.MODE_LOCAL) throw BackupException(BackupError.WRONG_MODE)
        val actualHash = sha256(dataBytes ?: throw BackupException(BackupError.CORRUPTED))
        if (!actualHash.equals(parsedManifest.dataSha256, ignoreCase = true)) {
            throw BackupException(BackupError.CORRUPTED)
        }
        return Content(parsedManifest, parsedData, receipts)
    }

    private fun write(
        zip: ZipOutputStream,
        name: String,
        bytes: ByteArray,
    ) {
        zip.putNextEntry(ZipEntry(name))
        zip.write(bytes)
        zip.closeEntry()
    }

    private fun ZipInputStream.readLimited(
        maxEntry: Long,
        maxRemaining: Long,
    ): ByteArray {
        if (maxRemaining < 0) throw BackupException(BackupError.TOO_LARGE)
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        var total = 0L
        while (true) {
            val read = read(buffer)
            if (read <= 0) break
            total += read
            if (total > maxEntry || total > maxRemaining) throw BackupException(BackupError.TOO_LARGE)
            output.write(buffer, 0, read)
        }
        return output.toByteArray()
    }
}
