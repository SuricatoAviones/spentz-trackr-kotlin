package io.github.suricatoaviones.spentztrackr.data.backup

import android.content.Context
import android.net.Uri
import android.os.Build
import androidx.room.withTransaction
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.suricatoaviones.spentztrackr.core.util.ReceiptFiles
import io.github.suricatoaviones.spentztrackr.data.local.SpentzDatabase
import io.github.suricatoaviones.spentztrackr.data.settings.SettingsStore
import io.github.suricatoaviones.spentztrackr.domain.model.AppMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Clock

@Singleton
class LocalBackupService
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
        private val database: SpentzDatabase,
        private val settings: SettingsStore,
        private val clock: Clock,
    ) {
        suspend fun export(
            uri: Uri,
            scope: BackupScope,
        ): BackupExportSummary {
            requireLocal()
            val snapshot = database.withTransaction { snapshot(scope) }
            val data = snapshot.toBackupData(scope)
            val receipts = readReceipts(data.expenses)
            val dataBytes = BackupArchive.encodeData(data)
            val packageInfo =
                runCatching { context.packageManager.getPackageInfo(context.packageName, 0) }.getOrNull()
            val versionName = packageInfo?.versionName.orEmpty()
            val versionCode =
                packageInfo?.let {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) it.longVersionCode else it.versionCode.toLong()
                } ?: 0L
            val manifest =
                BackupManifest(
                    createdAt = clock.now().toString(),
                    appVersion = versionName,
                    appVersionCode = versionCode,
                    mode = BackupFormat.MODE_LOCAL,
                    scope = scope.value,
                    counts = data.counts(receipts.size),
                    dataSha256 = BackupArchive.sha256(dataBytes),
                )
            val zip =
                BackupArchive.buildZip(
                    manifest = manifest,
                    data = data,
                    csv = BackupCsvBuilder.build(data),
                    receipts = receipts,
                )
            withContext(Dispatchers.IO) {
                val output =
                    context.contentResolver.openOutputStream(uri, "w")
                        ?: throw BackupException(BackupError.IO)
                output.use { it.write(zip) }
            }
            return BackupExportSummary(
                scope = scope,
                counts = manifest.counts,
                bytes = zip.size.toLong(),
            )
        }

        suspend fun import(uri: Uri): BackupImportSummary {
            requireLocal()
            val bytes =
                withContext(Dispatchers.IO) {
                    val input =
                        context.contentResolver.openInputStream(uri)
                            ?: throw BackupException(BackupError.IO)
                    input.use { stream ->
                        val output = ByteArrayOutputStream()
                        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                        var total = 0L
                        while (true) {
                            val read = stream.read(buffer)
                            if (read <= 0) break
                            total += read
                            if (total > MAX_ARCHIVE_BYTES) throw BackupException(BackupError.TOO_LARGE)
                            output.write(buffer, 0, read)
                        }
                        output.toByteArray()
                    }
                }
            val content = BackupArchive.readZip(bytes)
            val scope = BackupScope.fromValue(content.manifest.scope) ?: BackupScope.ALL
            val receiptFiles = prepareReceipts(content.receipts)
            try {
                database.withTransaction {
                    clearLocalData(keepRates = scope == BackupScope.MOVEMENTS)
                    restore(content.data, receiptFiles.names, scope)
                }
            } catch (t: BackupException) {
                throw t
            } catch (t: Throwable) {
                throw BackupException(BackupError.CORRUPTED, t)
            }
            writeReceipts(receiptFiles.files)
            return BackupImportSummary(
                scope = scope,
                counts = content.manifest.counts.copy(receipts = receiptFiles.files.size),
            )
        }

        private suspend fun snapshot(scope: BackupScope): Snapshot =
            Snapshot(
                prefs = database.userPrefsDao().find(),
                categories = database.categoryDao().all(),
                sources = database.paymentSourceDao().all(),
                expenses = database.expenseDao().allWithItems(),
                incomes = database.incomeDao().all(),
                rates = if (scope == BackupScope.ALL) database.exchangeRateDao().all() else emptyList(),
                recurring = if (scope == BackupScope.ALL) database.recurringPaymentDao().all() else emptyList(),
                savings =
                    if (scope == BackupScope.ALL) {
                        database.savingsGoalDao().allWithContributions()
                    } else {
                        emptyList()
                    },
                cards = if (scope == BackupScope.ALL) database.creditCardDao().allWithRelations() else emptyList(),
            )

        private fun Snapshot.toBackupData(scope: BackupScope): BackupData =
            BackupData(
                prefs = if (scope == BackupScope.ALL) prefs?.toBackup() else null,
                categories = categories.map { it.toBackup() },
                sources = sources.map { it.toBackup() },
                expenses = expenses.map { it.toBackup() },
                incomes = incomes.map { it.toBackup() },
                rates = rates.map { it.toBackup() },
                recurring = recurring.map { it.toBackup() },
                savingsGoals = savings.map { it.toBackup() },
                creditCards = cards.map { it.toBackup() },
            )

        private fun BackupData.counts(receipts: Int): BackupCounts =
            BackupCounts(
                categories = categories.size,
                sources = sources.size,
                expenses = expenses.size,
                incomes = incomes.size,
                rates = rates.size,
                recurring = recurring.size,
                savingsGoals = savingsGoals.size,
                creditCards = creditCards.size,
                receipts = receipts,
            )

        private suspend fun readReceipts(expenses: List<BackupExpense>): Map<String, ByteArray> =
            withContext(Dispatchers.IO) {
                buildMap {
                    expenses.mapNotNull { it.receiptPath }.distinct().forEach { name ->
                        val file = ReceiptFiles.file(context, File(name).name)
                        if (file.isFile) {
                            runCatching { put(File(name).name, file.readBytes()) }
                        }
                    }
                }
            }

        private suspend fun clearLocalData(keepRates: Boolean) {
            database.creditCardDao().deleteAll()
            database.savingsGoalDao().deleteAll()
            database.recurringPaymentDao().deleteAll()
            database.expenseDao().deleteAllItems()
            database.expenseDao().deleteAll()
            database.incomeDao().deleteAll()
            database.paymentSourceDao().deleteAll()
            database.categoryDao().deleteAll()
            if (!keepRates) database.exchangeRateDao().deleteAll()
        }

        private suspend fun restore(
            data: BackupData,
            receiptNames: Map<String, String>,
            scope: BackupScope,
        ) {
            data.prefs?.let { database.userPrefsDao().upsert(it.toEntity()) }
            data.categories.forEach { database.categoryDao().insert(it.toEntity()) }
            data.sources.forEach { database.paymentSourceDao().insert(it.toEntity()) }
            if (scope == BackupScope.ALL) {
                data.rates.forEach { database.exchangeRateDao().upsert(it.toEntity()) }
            }
            data.expenses.forEach { expense ->
                val receipt = expense.receiptPath?.let { receiptNames[File(it).name] }
                database.expenseDao().insert(expense.toEntity(receipt))
                expense.items.forEach { item ->
                    database.expenseDao().insertItems(listOf(item.toEntity(expense.id)))
                }
            }
            data.incomes.forEach { database.incomeDao().insert(it.toEntity()) }
            data.recurring.forEach { database.recurringPaymentDao().insert(it.toEntity()) }
            data.savingsGoals.forEach { goal ->
                database.savingsGoalDao().insert(goal.toEntity())
                goal.contributions.forEach { contribution ->
                    database.savingsGoalDao().insertContribution(contribution.toEntity(goal.id))
                }
            }
            data.creditCards.forEach { card ->
                database.creditCardDao().insert(card.toEntity())
                card.statements.forEach { statement ->
                    database.creditCardDao().insertStatement(statement.toEntity(card.id))
                }
                card.payments.forEach { payment ->
                    database.creditCardDao().insertPayment(payment.toEntity(card.id, payment.statementId))
                }
            }
        }

        private fun prepareReceipts(receipts: Map<String, ByteArray>): PreparedReceipts {
            val names = mutableMapOf<String, String>()
            val files = mutableMapOf<String, ByteArray>()
            receipts.forEach { (original, bytes) ->
                val safe = File(original).name.takeIf { it.isNotBlank() } ?: "receipt"
                var candidate = safe
                var suffix = 1
                while (files.containsKey(candidate)) {
                    candidate = "${safe.substringBeforeLast('.', safe)}-${suffix++}.${safe.substringAfterLast('.', "jpg")}"
                }
                names[File(original).name] = candidate
                files[candidate] = bytes
            }
            return PreparedReceipts(names, files)
        }

        private suspend fun writeReceipts(files: Map<String, ByteArray>) {
            withContext(Dispatchers.IO) {
                runCatching {
                    val directory = ReceiptFiles.directory(context)
                    directory.listFiles()?.forEach { it.delete() }
                    files.forEach { (name, bytes) ->
                        File(directory, name).writeBytes(bytes)
                    }
                }.getOrElse { throw BackupException(BackupError.IO, it) }
            }
        }

        private suspend fun requireLocal() {
            if (settings.snapshot().mode != AppMode.LOCAL) throw BackupException(BackupError.WRONG_MODE)
        }

        private data class Snapshot(
            val prefs: io.github.suricatoaviones.spentztrackr.data.local.entity.UserPrefsEntity?,
            val categories: List<io.github.suricatoaviones.spentztrackr.data.local.entity.CategoryEntity>,
            val sources: List<io.github.suricatoaviones.spentztrackr.data.local.entity.PaymentSourceEntity>,
            val expenses: List<io.github.suricatoaviones.spentztrackr.data.local.entity.ExpenseWithItems>,
            val incomes: List<io.github.suricatoaviones.spentztrackr.data.local.entity.IncomeEntity>,
            val rates: List<io.github.suricatoaviones.spentztrackr.data.local.entity.ExchangeRateEntity>,
            val recurring: List<io.github.suricatoaviones.spentztrackr.data.local.entity.RecurringPaymentEntity>,
            val savings: List<
                io.github.suricatoaviones.spentztrackr.data.local.entity.SavingsGoalWithContributions,
            >,
            val cards: List<
                io.github.suricatoaviones.spentztrackr.data.local.entity.CreditCardWithRelations,
            >,
        )

        private data class PreparedReceipts(
            val names: Map<String, String>,
            val files: Map<String, ByteArray>,
        )

        private companion object {
            const val MAX_ARCHIVE_BYTES = 250L * 1024 * 1024
        }
    }

data class BackupExportSummary(
    val scope: BackupScope,
    val counts: BackupCounts,
    val bytes: Long,
)

data class BackupImportSummary(
    val scope: BackupScope,
    val counts: BackupCounts,
)
