package io.github.suricatoaviones.spentztrackr.data.backup

import kotlinx.serialization.Serializable

/** Formato propio de la copia local; no es el JSON del backend. */
object BackupFormat {
    const val NAME = "spentz-backup"
    const val VERSION = 1
    const val MODE_LOCAL = "local"
}

@Serializable
enum class BackupScope(
    val value: String,
) {
    ALL("all"),
    MOVEMENTS("movements"),
    ;

    companion object {
        fun fromValue(value: String?): BackupScope? = entries.firstOrNull { it.value == value }
    }
}

@Serializable
data class BackupManifest(
    val format: String = BackupFormat.NAME,
    val version: Int = BackupFormat.VERSION,
    val createdAt: String,
    val appVersion: String,
    val appVersionCode: Long,
    val mode: String,
    val scope: String,
    val counts: BackupCounts,
    val dataSha256: String,
)

@Serializable
data class BackupCounts(
    val categories: Int = 0,
    val sources: Int = 0,
    val expenses: Int = 0,
    val incomes: Int = 0,
    val rates: Int = 0,
    val recurring: Int = 0,
    val savingsGoals: Int = 0,
    val creditCards: Int = 0,
    val receipts: Int = 0,
)

@Serializable
data class BackupData(
    val prefs: BackupPrefs? = null,
    val categories: List<BackupCategory> = emptyList(),
    val sources: List<BackupSource> = emptyList(),
    val expenses: List<BackupExpense> = emptyList(),
    val incomes: List<BackupIncome> = emptyList(),
    val rates: List<BackupRate> = emptyList(),
    val recurring: List<BackupRecurring> = emptyList(),
    val savingsGoals: List<BackupSavingsGoal> = emptyList(),
    val creditCards: List<BackupCreditCard> = emptyList(),
)

@Serializable
data class BackupPrefs(
    val defaultDisplayCurrency: String,
    val trackingType: String,
    val monthlyBudget: String? = null,
    val minCommission: String,
    val commissionRate: String,
    val locale: String? = null,
    val appearance: String,
)

@Serializable
data class BackupCategory(
    val id: Long,
    val name: String,
    val icon: String,
    val color: String,
    val type: String,
    val budget: String? = null,
    val isSystem: Boolean,
    val createdAt: Long,
    val updatedAt: Long,
)

@Serializable
data class BackupSource(
    val id: Long,
    val name: String,
    val icon: String,
    val color: String,
    val isSystem: Boolean,
    val createdAt: Long,
    val updatedAt: Long,
)

@Serializable
data class BackupExpense(
    val id: Long,
    val categoryId: Long,
    val paymentSourceId: Long,
    val currency: String,
    val paymentMethod: String? = null,
    val commission: String? = null,
    val amount: String,
    val exchangeRate: String? = null,
    val rateProvider: String? = null,
    val usdAmount: String,
    val usdtAmount: String,
    val description: String,
    val note: String? = null,
    val spentAt: String,
    val receiptPath: String? = null,
    val createdAt: Long,
    val updatedAt: Long,
    val items: List<BackupExpenseItem> = emptyList(),
)

@Serializable
data class BackupExpenseItem(
    val id: Long,
    val currency: String,
    val amount: String,
    val exchangeRate: String? = null,
    val usdAmount: String,
    val usdtAmount: String,
    val createdAt: Long,
    val updatedAt: Long,
)

@Serializable
data class BackupIncome(
    val id: Long,
    val categoryId: Long,
    val currency: String,
    val amount: String,
    val exchangeRate: String? = null,
    val rateProvider: String? = null,
    val usdAmount: String,
    val usdtAmount: String,
    val description: String,
    val note: String? = null,
    val receivedAt: String,
    val createdAt: Long,
    val updatedAt: Long,
)

@Serializable
data class BackupRate(
    val id: Long,
    val source: String,
    val provider: String,
    val rate: String,
    val rateDate: String,
    val createdAt: Long,
    val updatedAt: Long,
)

@Serializable
data class BackupRecurring(
    val id: Long,
    val categoryId: Long? = null,
    val name: String,
    val amount: String,
    val currency: String,
    val exchangeRate: String? = null,
    val usdAmount: String,
    val usdtAmount: String,
    val frequency: String,
    val nextDueDate: String,
    val lastPaidAt: String? = null,
    val icon: String,
    val color: String,
    val active: Boolean,
    val note: String? = null,
    val createdAt: Long,
    val updatedAt: Long,
)

@Serializable
data class BackupSavingsGoal(
    val id: Long,
    val name: String,
    val targetAmount: String,
    val currency: String,
    val exchangeRate: String? = null,
    val targetUsdAmount: String,
    val icon: String,
    val color: String,
    val deadline: String? = null,
    val note: String? = null,
    val createdAt: Long,
    val updatedAt: Long,
    val contributions: List<BackupContribution> = emptyList(),
)

@Serializable
data class BackupContribution(
    val id: Long,
    val incomeId: Long? = null,
    val amount: String,
    val currency: String,
    val exchangeRate: String? = null,
    val usdAmount: String,
    val usdtAmount: String,
    val contributedAt: String,
    val note: String? = null,
    val createdAt: Long,
    val updatedAt: Long,
)

@Serializable
data class BackupCreditCard(
    val id: Long,
    val paymentSourceId: Long? = null,
    val bank: String,
    val name: String,
    val lastFour: String? = null,
    val brand: String,
    val currency: String,
    val creditLimit: String,
    val cutDay: Int,
    val dueDay: Int,
    val annualInterestRate: String? = null,
    val minimumPaymentRate: String? = null,
    val icon: String,
    val color: String,
    val active: Boolean,
    val note: String? = null,
    val createdAt: Long,
    val updatedAt: Long,
    val statements: List<BackupStatement> = emptyList(),
    val payments: List<BackupPayment> = emptyList(),
)

@Serializable
data class BackupStatement(
    val id: Long,
    val cutDate: String,
    val dueDate: String,
    val closingBalance: String,
    val minimumPayment: String? = null,
    val currency: String,
    val exchangeRate: String? = null,
    val usdAmount: String,
    val usdtAmount: String,
    val paidAt: String? = null,
    val note: String? = null,
    val createdAt: Long,
    val updatedAt: Long,
)

@Serializable
data class BackupPayment(
    val id: Long,
    val statementId: Long? = null,
    val amount: String,
    val currency: String,
    val exchangeRate: String? = null,
    val usdAmount: String,
    val usdtAmount: String,
    val paidAt: String,
    val note: String? = null,
    val createdAt: Long,
    val updatedAt: Long,
)
