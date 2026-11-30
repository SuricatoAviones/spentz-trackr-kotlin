package io.github.suricatoaviones.spentztrackr.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Migraciones reales desde la v1.0.0 publicada (antes el esquema era
 * destructivo). La v3 añade el comprobante local del gasto (F9).
 */
val MIGRATION_2_3 =
    object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE expenses ADD COLUMN receipt_path TEXT")
        }
    }

/** v4 (F11): recurrentes y metas de ahorro con sus aportes. */
val MIGRATION_3_4 =
    object : Migration(3, 4) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `recurring_payments` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `category_id` INTEGER,
                    `name` TEXT NOT NULL,
                    `amount` TEXT NOT NULL,
                    `currency` TEXT NOT NULL,
                    `exchange_rate` TEXT,
                    `usd_amount` TEXT NOT NULL,
                    `usdt_amount` TEXT NOT NULL,
                    `frequency` TEXT NOT NULL,
                    `next_due_date` TEXT NOT NULL,
                    `last_paid_at` TEXT,
                    `icon` TEXT NOT NULL,
                    `color` TEXT NOT NULL,
                    `active` INTEGER NOT NULL,
                    `note` TEXT,
                    `created_at` INTEGER NOT NULL,
                    `updated_at` INTEGER NOT NULL,
                    FOREIGN KEY(`category_id`) REFERENCES `categories`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
                )
                """.trimIndent(),
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_recurring_payments_category_id` ON `recurring_payments` (`category_id`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_recurring_payments_next_due_date` ON `recurring_payments` (`next_due_date`)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `savings_goals` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `name` TEXT NOT NULL,
                    `target_amount` TEXT NOT NULL,
                    `currency` TEXT NOT NULL,
                    `exchange_rate` TEXT,
                    `target_usd_amount` TEXT NOT NULL,
                    `icon` TEXT NOT NULL,
                    `color` TEXT NOT NULL,
                    `deadline` TEXT,
                    `note` TEXT,
                    `created_at` INTEGER NOT NULL,
                    `updated_at` INTEGER NOT NULL
                )
                """.trimIndent(),
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_savings_goals_deadline` ON `savings_goals` (`deadline`)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `savings_contributions` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `savings_goal_id` INTEGER NOT NULL,
                    `income_id` INTEGER,
                    `amount` TEXT NOT NULL,
                    `currency` TEXT NOT NULL,
                    `exchange_rate` TEXT,
                    `usd_amount` TEXT NOT NULL,
                    `usdt_amount` TEXT NOT NULL,
                    `contributed_at` TEXT NOT NULL,
                    `note` TEXT,
                    `created_at` INTEGER NOT NULL,
                    `updated_at` INTEGER NOT NULL,
                    FOREIGN KEY(`savings_goal_id`) REFERENCES `savings_goals`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
                    FOREIGN KEY(`income_id`) REFERENCES `incomes`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
                )
                """.trimIndent(),
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_savings_contributions_savings_goal_id` ON `savings_contributions` (`savings_goal_id`)",
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_savings_contributions_income_id` ON `savings_contributions` (`income_id`)")
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_savings_contributions_contributed_at` ON `savings_contributions` (`contributed_at`)",
            )
        }
    }
