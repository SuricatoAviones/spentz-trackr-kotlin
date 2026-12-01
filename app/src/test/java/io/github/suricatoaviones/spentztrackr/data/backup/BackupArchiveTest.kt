package io.github.suricatoaviones.spentztrackr.data.backup

import kotlinx.datetime.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** ZIP, hash y CSV del backup local; sin Android ni Room. */
class BackupArchiveTest {
    private val data =
        BackupData(
            prefs =
                BackupPrefs(
                    defaultDisplayCurrency = "usd",
                    trackingType = "both",
                    monthlyBudget = "100.00",
                    minCommission = "14.00",
                    commissionRate = "0.30",
                    appearance = "system",
                ),
            categories =
                listOf(
                    BackupCategory(
                        id = 1,
                        name = "Alimentación",
                        icon = "coffee",
                        color = "#F59E0B",
                        type = "expense",
                        isSystem = true,
                        createdAt = 1,
                        updatedAt = 1,
                    ),
                ),
            sources =
                listOf(
                    BackupSource(
                        id = 1,
                        name = "Efectivo",
                        icon = "wallet",
                        color = "#10B981",
                        isSystem = true,
                        createdAt = 1,
                        updatedAt = 1,
                    ),
                ),
            expenses =
                listOf(
                    BackupExpense(
                        id = 10,
                        categoryId = 1,
                        paymentSourceId = 1,
                        currency = "ves",
                        amount = "280.00",
                        exchangeRate = "28.0000",
                        usdAmount = "10.00",
                        usdtAmount = "10.00",
                        description = "Almuerzo",
                        spentAt = "2026-11-30",
                        receiptPath = "receipt.jpg",
                        createdAt = 1,
                        updatedAt = 1,
                    ),
                ),
            incomes = emptyList(),
        )

    private fun manifest(
        hash: String,
        version: Int = 1,
        format: String = BackupFormat.NAME,
        mode: String = BackupFormat.MODE_LOCAL,
    ) = BackupManifest(
        format = format,
        version = version,
        createdAt = "2026-11-30T12:00:00Z",
        appVersion = "1.6.0",
        appVersionCode = 7,
        mode = mode,
        scope = BackupScope.ALL.value,
        counts = BackupCounts(categories = 1, sources = 1, expenses = 1, receipts = 1),
        dataSha256 = hash,
    )

    private fun zip(
        version: Int = 1,
        format: String = BackupFormat.NAME,
        mode: String = BackupFormat.MODE_LOCAL,
        hash: String = BackupArchive.sha256(BackupArchive.encodeData(data)),
        receipts: Map<String, ByteArray> = mapOf("receipt.jpg" to byteArrayOf(1, 2, 3)),
    ): ByteArray =
        BackupArchive.buildZip(
            manifest = manifest(hash, version, format, mode),
            data = data,
            csv = BackupCsvBuilder.build(data),
            receipts = receipts,
        )

    @Test
    fun `roundtrip conserva datos y comprobantes`() {
        val content = BackupArchive.readZip(zip())

        assertEquals(data, content.data)
        assertEquals(BackupScope.ALL.value, content.manifest.scope)
        assertEquals(
            "Almuerzo",
            content.data.expenses
                .single()
                .description,
        )
        assertTrue(content.receipts["receipt.jpg"]!!.contentEquals(byteArrayOf(1, 2, 3)))
    }

    @Test(expected = BackupException::class)
    fun `rechaza una version futura`() {
        BackupArchive.readZip(zip(version = BackupFormat.VERSION + 1))
    }

    @Test(expected = BackupException::class)
    fun `rechaza un formato ajeno`() {
        BackupArchive.readZip(zip(format = "otro"))
    }

    @Test(expected = BackupException::class)
    fun `rechaza modo remoto`() {
        BackupArchive.readZip(zip(mode = "remote"))
    }

    @Test(expected = BackupException::class)
    fun `rechaza un hash que no cuadra`() {
        BackupArchive.readZip(zip(hash = "0".repeat(64)))
    }

    @Test
    fun `el CSV incluye BOM y movimientos`() {
        val csv = BackupCsvBuilder.build(data)

        assertTrue(csv.startsWith("\uFEFF"))
        assertTrue(csv.contains("Almuerzo"))
        assertTrue(csv.contains("Gasto"))
    }

    @Test
    fun `el manifiesto guarda la fecha del backup`() {
        val content = BackupArchive.readZip(zip())

        assertEquals(
            LocalDate.parse("2026-11-30"),
            LocalDate.parse(
                content.data.expenses
                    .single()
                    .spentAt,
            ),
        )
        assertEquals("1.6.0", content.manifest.appVersion)
    }
}
