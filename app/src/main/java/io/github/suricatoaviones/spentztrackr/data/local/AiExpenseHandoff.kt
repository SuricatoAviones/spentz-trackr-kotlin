package io.github.suricatoaviones.spentztrackr.data.local

import io.github.suricatoaviones.spentztrackr.domain.model.AiExpensePrefill
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Puente en memoria entre el asistente y el formulario de gasto. Solo vive
 * mientras la app está abierta: no es estado de negocio ni se persiste.
 */
@Singleton
class AiExpenseHandoff
    @Inject
    constructor() {
        private var pending: AiExpensePrefill? = null

        @Synchronized
        fun offer(prefill: AiExpensePrefill) {
            pending = prefill
        }

        @Synchronized
        fun take(): AiExpensePrefill? {
            val value = pending
            pending = null
            return value
        }
    }
