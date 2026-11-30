package io.github.suricatoaviones.spentztrackr.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import io.github.suricatoaviones.spentztrackr.core.money.CurrencyCode
import io.github.suricatoaviones.spentztrackr.domain.model.CardBrand

@Entity(
    tableName = "credit_cards",
    foreignKeys = [
        ForeignKey(
            entity = PaymentSourceEntity::class,
            parentColumns = ["id"],
            childColumns = ["payment_source_id"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [Index(value = ["payment_source_id"], unique = true), Index("active")],
)
data class CreditCardEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    @ColumnInfo(name = "payment_source_id") val paymentSourceId: Long? = null,
    val bank: String,
    val name: String,
    @ColumnInfo(name = "last_four") val lastFour: String? = null,
    val brand: CardBrand,
    val currency: CurrencyCode,
    @ColumnInfo(name = "credit_limit") val creditLimit: String,
    @ColumnInfo(name = "cut_day") val cutDay: Int,
    @ColumnInfo(name = "due_day") val dueDay: Int,
    @ColumnInfo(name = "annual_interest_rate") val annualInterestRate: String? = null,
    @ColumnInfo(name = "minimum_payment_rate") val minimumPaymentRate: String? = null,
    val icon: String,
    val color: String,
    val active: Boolean,
    val note: String? = null,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
)

@Entity(
    tableName = "credit_card_statements",
    foreignKeys = [
        ForeignKey(
            entity = CreditCardEntity::class,
            parentColumns = ["id"],
            childColumns = ["credit_card_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["credit_card_id", "cut_date"], unique = true),
        Index(value = ["credit_card_id", "due_date"]),
    ],
)
data class CreditCardStatementEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    @ColumnInfo(name = "credit_card_id") val creditCardId: Long,
    @ColumnInfo(name = "cut_date") val cutDate: String,
    @ColumnInfo(name = "due_date") val dueDate: String,
    @ColumnInfo(name = "closing_balance") val closingBalance: String,
    @ColumnInfo(name = "minimum_payment") val minimumPayment: String? = null,
    val currency: CurrencyCode,
    @ColumnInfo(name = "exchange_rate") val exchangeRate: String? = null,
    @ColumnInfo(name = "usd_amount") val usdAmount: String,
    @ColumnInfo(name = "usdt_amount") val usdtAmount: String,
    @ColumnInfo(name = "paid_at") val paidAt: String? = null,
    val note: String? = null,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
)

@Entity(
    tableName = "credit_card_payments",
    foreignKeys = [
        ForeignKey(
            entity = CreditCardEntity::class,
            parentColumns = ["id"],
            childColumns = ["credit_card_id"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = CreditCardStatementEntity::class,
            parentColumns = ["id"],
            childColumns = ["credit_card_statement_id"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [
        Index(value = ["credit_card_id", "paid_at"]),
        Index("credit_card_statement_id"),
    ],
)
data class CreditCardPaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    @ColumnInfo(name = "credit_card_id") val creditCardId: Long,
    @ColumnInfo(name = "credit_card_statement_id") val statementId: Long? = null,
    val amount: String,
    val currency: CurrencyCode,
    @ColumnInfo(name = "exchange_rate") val exchangeRate: String? = null,
    @ColumnInfo(name = "usd_amount") val usdAmount: String,
    @ColumnInfo(name = "usdt_amount") val usdtAmount: String,
    @ColumnInfo(name = "paid_at") val paidAt: String,
    val note: String? = null,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
)

data class CreditCardWithRelations(
    @Embedded val card: CreditCardEntity,
    @Relation(parentColumn = "id", entityColumn = "credit_card_id")
    val statements: List<CreditCardStatementEntity>,
    @Relation(parentColumn = "id", entityColumn = "credit_card_id")
    val payments: List<CreditCardPaymentEntity>,
)
