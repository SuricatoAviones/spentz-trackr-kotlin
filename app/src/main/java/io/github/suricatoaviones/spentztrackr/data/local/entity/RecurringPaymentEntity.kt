package io.github.suricatoaviones.spentztrackr.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import io.github.suricatoaviones.spentztrackr.core.money.CurrencyCode
import io.github.suricatoaviones.spentztrackr.domain.model.RecurringFrequency

/** Pago recurrente — espejo de `recurring_payments` (no es un movimiento). */
@Entity(
    tableName = "recurring_payments",
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["category_id"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [Index("category_id"), Index("next_due_date")],
)
data class RecurringPaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    @ColumnInfo(name = "category_id") val categoryId: Long? = null,
    val name: String,
    val amount: String,
    val currency: CurrencyCode,
    @ColumnInfo(name = "exchange_rate") val exchangeRate: String? = null,
    @ColumnInfo(name = "usd_amount") val usdAmount: String,
    @ColumnInfo(name = "usdt_amount") val usdtAmount: String,
    val frequency: RecurringFrequency,
    @ColumnInfo(name = "next_due_date") val nextDueDate: String,
    @ColumnInfo(name = "last_paid_at") val lastPaidAt: String? = null,
    val icon: String,
    val color: String,
    val active: Boolean,
    val note: String? = null,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
)
