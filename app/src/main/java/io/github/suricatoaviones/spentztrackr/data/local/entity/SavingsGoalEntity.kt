package io.github.suricatoaviones.spentztrackr.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import io.github.suricatoaviones.spentztrackr.core.money.CurrencyCode

/** Meta de ahorro — espejo de `savings_goals`. */
@Entity(
    tableName = "savings_goals",
    indices = [Index("deadline")],
)
data class SavingsGoalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    @ColumnInfo(name = "target_amount") val targetAmount: String,
    val currency: CurrencyCode,
    @ColumnInfo(name = "exchange_rate") val exchangeRate: String? = null,
    @ColumnInfo(name = "target_usd_amount") val targetUsdAmount: String,
    val icon: String,
    val color: String,
    val deadline: String? = null,
    val note: String? = null,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
)

/** Aporte a una meta — espejo de `savings_contributions`. */
@Entity(
    tableName = "savings_contributions",
    foreignKeys = [
        ForeignKey(
            entity = SavingsGoalEntity::class,
            parentColumns = ["id"],
            childColumns = ["savings_goal_id"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = IncomeEntity::class,
            parentColumns = ["id"],
            childColumns = ["income_id"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [Index("savings_goal_id"), Index("income_id"), Index("contributed_at")],
)
data class SavingsContributionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    @ColumnInfo(name = "savings_goal_id") val savingsGoalId: Long,
    @ColumnInfo(name = "income_id") val incomeId: Long? = null,
    val amount: String,
    val currency: CurrencyCode,
    @ColumnInfo(name = "exchange_rate") val exchangeRate: String? = null,
    @ColumnInfo(name = "usd_amount") val usdAmount: String,
    @ColumnInfo(name = "usdt_amount") val usdtAmount: String,
    @ColumnInfo(name = "contributed_at") val contributedAt: String,
    val note: String? = null,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
)

/** Meta + aportes para el listado/detalle. */
data class SavingsGoalWithContributions(
    @Embedded val goal: SavingsGoalEntity,
    @Relation(parentColumn = "id", entityColumn = "savings_goal_id")
    val contributions: List<SavingsContributionEntity>,
)
