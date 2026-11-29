package io.github.suricatoaviones.spentztrackr.data.local

import androidx.room.withTransaction
import io.github.suricatoaviones.spentztrackr.data.local.entity.CategoryEntity
import io.github.suricatoaviones.spentztrackr.data.local.entity.PaymentSourceEntity
import io.github.suricatoaviones.spentztrackr.data.local.entity.UserPrefsEntity
import io.github.suricatoaviones.spentztrackr.domain.model.CategoryType
import io.github.suricatoaviones.spentztrackr.domain.model.LocalSetup
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Inicializa el modo local: set de categorías/orígenes por defecto y
 * preferencias iniciales. **Idempotente por tipo**: si el usuario ya tiene
 * categorías de gasto pero no de ingreso (instalaciones previas a F10b), se
 * añaden solo las de ingreso.
 */
@Singleton
class LocalInitializer
    @Inject
    constructor(
        private val database: SpentzDatabase,
    ) {
        suspend fun initialize(setup: LocalSetup) {
            val now = System.currentTimeMillis()

            database.withTransaction {
                seedCategories(now)
                seedSources(now)
                database.userPrefsDao().upsert(
                    UserPrefsEntity(
                        defaultDisplayCurrency = setup.displayCurrency.value,
                        trackingType = setup.trackingType.value,
                        monthlyBudget = setup.monthlyBudget,
                    ),
                )
            }
        }

        /**
         * Backfill para usuarios existentes: asegura los defaults que falten sin
         * duplicar ni tocar preferencias. Se llama al arrancar en modo local.
         */
        suspend fun ensureDefaultCatalogs() {
            val now = System.currentTimeMillis()
            database.withTransaction {
                seedCategories(now)
                seedSources(now)
            }
        }

        private suspend fun seedCategories(now: Long) {
            val dao = database.categoryDao()
            if (dao.countByType(CategoryType.EXPENSE) == 0) {
                dao.insertAll(
                    DefaultData.categories.map { item ->
                        CategoryEntity(
                            name = item.name,
                            icon = item.icon,
                            color = item.color,
                            type = CategoryType.EXPENSE,
                            isSystem = true,
                            createdAt = now,
                            updatedAt = now,
                        )
                    },
                )
            }
            if (dao.countByType(CategoryType.INCOME) == 0) {
                dao.insertAll(
                    DefaultData.incomeCategories.map { item ->
                        CategoryEntity(
                            name = item.name,
                            icon = item.icon,
                            color = item.color,
                            type = CategoryType.INCOME,
                            isSystem = true,
                            createdAt = now,
                            updatedAt = now,
                        )
                    },
                )
            }
        }

        private suspend fun seedSources(now: Long) {
            val dao = database.paymentSourceDao()
            if (dao.count() == 0) {
                dao.insertAll(
                    DefaultData.paymentSources.map { item ->
                        PaymentSourceEntity(
                            name = item.name,
                            icon = item.icon,
                            color = item.color,
                            isSystem = true,
                            createdAt = now,
                            updatedAt = now,
                        )
                    },
                )
            }
        }
    }
