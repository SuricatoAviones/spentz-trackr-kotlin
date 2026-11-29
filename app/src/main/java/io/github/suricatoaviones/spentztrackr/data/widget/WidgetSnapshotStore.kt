package io.github.suricatoaviones.spentztrackr.data.widget

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import io.github.suricatoaviones.spentztrackr.core.money.Money
import io.github.suricatoaviones.spentztrackr.core.money.Rate
import io.github.suricatoaviones.spentztrackr.di.WidgetDataStore
import io.github.suricatoaviones.spentztrackr.domain.model.AppMode
import io.github.suricatoaviones.spentztrackr.domain.model.DisplayCurrency
import io.github.suricatoaviones.spentztrackr.domain.model.WidgetSnapshot
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.datetime.YearMonth
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Snapshot serializado de los widgets (docs/12): DataStore aparte para no
 * despertar el flujo de Ajustes en cada refresco. Los montos viajan como texto
 * canónico (`Money`/`Rate` no son serializables directamente).
 */
@Singleton
class WidgetSnapshotStore
    @Inject
    constructor(
        @WidgetDataStore private val dataStore: DataStore<Preferences>,
    ) {
        private val json =
            Json {
                ignoreUnknownKeys = true
                explicitNulls = false
            }

        val snapshot: Flow<WidgetSnapshot?> =
            dataStore.data.map { prefs -> prefs[KEY]?.let(::decode) }

        suspend fun current(): WidgetSnapshot? = snapshot.first()

        suspend fun clear() {
            dataStore.edit { it.remove(KEY) }
        }

        suspend fun write(snapshot: WidgetSnapshot) {
            val raw = json.encodeToString(StoredWidgetSnapshot.from(snapshot))
            dataStore.edit { it[KEY] = raw }
        }

        private fun decode(raw: String): WidgetSnapshot? =
            runCatching { json.decodeFromString<StoredWidgetSnapshot>(raw).toDomain() }.getOrNull()

        private companion object {
            val KEY = stringPreferencesKey("widget_snapshot")
        }
    }

@Serializable
internal data class StoredWidgetSnapshot(
    val mode: String? = null,
    val month: String? = null,
    val displayCurrency: String = "usd",
    val expensesUsd: String = "0.00",
    val expensesUsdt: String = "0.00",
    val incomesUsd: String = "0.00",
    val incomesUsdt: String = "0.00",
    val globalBudget: String? = null,
    val bcv: String? = null,
    val paralelo: String? = null,
    val ratesUpdatedAt: Long? = null,
    val ratesEstimated: Boolean = false,
    val hideAmounts: Boolean = false,
    val updatedAt: Long = 0L,
) {
    fun toDomain(): WidgetSnapshot =
        WidgetSnapshot(
            mode = AppMode.fromValue(mode),
            month = month?.let { runCatching { YearMonth.parse(it) }.getOrNull() },
            displayCurrency = DisplayCurrency.entries.firstOrNull { it.value == displayCurrency } ?: DisplayCurrency.USD,
            expensesUsd = moneyOrZero(expensesUsd),
            expensesUsdt = moneyOrZero(expensesUsdt),
            incomesUsd = moneyOrZero(incomesUsd),
            incomesUsdt = moneyOrZero(incomesUsdt),
            globalBudget = globalBudget?.let(::moneyOrZero),
            bcv = bcv?.let(Rate::parseOrNull),
            paralelo = paralelo?.let(Rate::parseOrNull),
            ratesUpdatedAt = ratesUpdatedAt,
            ratesEstimated = ratesEstimated,
            hideAmounts = hideAmounts,
            updatedAt = updatedAt,
        )

    companion object {
        fun from(snapshot: WidgetSnapshot): StoredWidgetSnapshot =
            StoredWidgetSnapshot(
                mode = snapshot.mode?.value,
                month = snapshot.month?.toString(),
                displayCurrency = snapshot.displayCurrency.value,
                expensesUsd = snapshot.expensesUsd.toCanonicalString(),
                expensesUsdt = snapshot.expensesUsdt.toCanonicalString(),
                incomesUsd = snapshot.incomesUsd.toCanonicalString(),
                incomesUsdt = snapshot.incomesUsdt.toCanonicalString(),
                globalBudget = snapshot.globalBudget?.toCanonicalString(),
                bcv = snapshot.bcv?.toCanonicalString(),
                paralelo = snapshot.paralelo?.toCanonicalString(),
                ratesUpdatedAt = snapshot.ratesUpdatedAt,
                ratesEstimated = snapshot.ratesEstimated,
                hideAmounts = snapshot.hideAmounts,
                updatedAt = snapshot.updatedAt,
            )

        private fun moneyOrZero(raw: String): Money = Money.parseOrNull(raw) ?: Money.ZERO
    }
}
