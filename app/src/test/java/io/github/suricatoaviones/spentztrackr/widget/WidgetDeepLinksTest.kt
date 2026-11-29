package io.github.suricatoaviones.spentztrackr.widget

import io.github.suricatoaviones.spentztrackr.navigation.Routes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Deep links de widgets → rutas de navegación (docs/12). */
class WidgetDeepLinksTest {
    @Test
    fun `mapea formularios y tabs`() {
        assertEquals(Routes.expenseForm(), WidgetDeepLinks.destination(WidgetDeepLinks.EXPENSE_NEW)?.route)
        assertEquals(Routes.incomeForm(), WidgetDeepLinks.destination(WidgetDeepLinks.INCOME_NEW)?.route)
        assertEquals(Routes.RATES, WidgetDeepLinks.destination(WidgetDeepLinks.RATES)?.route)
        assertTrue(WidgetDeepLinks.destination(WidgetDeepLinks.HOME)?.isTab == true)
        assertTrue(WidgetDeepLinks.destination(WidgetDeepLinks.SETTINGS)?.isTab == true)
    }

    @Test
    fun `mapea detalles y descarta ids invalidos`() {
        assertEquals(Routes.expenseDetail(42), WidgetDeepLinks.destination("spentz://expense/42")?.route)
        assertEquals(Routes.incomeDetail(7), WidgetDeepLinks.destination("spentz://income/7")?.route)
        assertNull(WidgetDeepLinks.destination("spentz://expense/abc"))
        assertNull(WidgetDeepLinks.destination("https://example.com"))
    }
}
