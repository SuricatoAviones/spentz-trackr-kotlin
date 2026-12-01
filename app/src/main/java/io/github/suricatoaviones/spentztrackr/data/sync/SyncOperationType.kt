package io.github.suricatoaviones.spentztrackr.data.sync

/** Tipos de operación persistidos en `pending_sync` (F15). */
object SyncOperationType {
    const val EXPENSE_CREATE = "expense_create"
    const val EXPENSE_UPDATE = "expense_update"
    const val EXPENSE_DELETE = "expense_delete"
    const val INCOME_CREATE = "income_create"
    const val INCOME_UPDATE = "income_update"
    const val INCOME_DELETE = "income_delete"

    fun isExpense(type: String): Boolean = type.startsWith("expense_")

    fun isIncome(type: String): Boolean = type.startsWith("income_")
}
