package io.github.suricatoaviones.spentztrackr.domain.service

import io.github.suricatoaviones.spentztrackr.core.money.Money
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Umbrales de aviso de presupuesto (F10b). */
class BudgetAlertPolicyTest {
    @Test
    fun `sin presupuesto o presupuesto cero no hay nivel`() {
        assertNull(BudgetAlertPolicy.level(Money.parse("10.00"), null))
        assertNull(BudgetAlertPolicy.level(Money.parse("10.00"), Money.ZERO))
    }

    @Test
    fun `calcula 80 y 100 por ciento`() {
        val budget = Money.parse("500.00")

        assertEquals(0, BudgetAlertPolicy.level(Money.parse("100.00"), budget))
        assertEquals(0, BudgetAlertPolicy.level(Money.parse("399.99"), budget))
        assertEquals(80, BudgetAlertPolicy.level(Money.parse("400.00"), budget))
        assertEquals(80, BudgetAlertPolicy.level(Money.parse("499.99"), budget))
        assertEquals(100, BudgetAlertPolicy.level(Money.parse("500.00"), budget))
        assertEquals(100, BudgetAlertPolicy.level(Money.parse("550.00"), budget))
    }

    @Test
    fun `solo avisa al cruzar un umbral superior`() {
        assertTrue(BudgetAlertPolicy.shouldNotify(80, 0))
        assertTrue(BudgetAlertPolicy.shouldNotify(100, 80))
        assertFalse(BudgetAlertPolicy.shouldNotify(80, 80))
        assertFalse(BudgetAlertPolicy.shouldNotify(80, 100))
    }
}
