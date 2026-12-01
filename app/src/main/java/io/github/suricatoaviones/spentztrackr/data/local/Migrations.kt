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

/** v5 (F12): tarjetas de crédito, cortes y abonos. */
val MIGRATION_4_5 =
    object : Migration(4, 5) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `credit_cards` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `payment_source_id` INTEGER,
                    `bank` TEXT NOT NULL,
                    `name` TEXT NOT NULL,
                    `last_four` TEXT,
                    `brand` TEXT NOT NULL,
                    `currency` TEXT NOT NULL,
                    `credit_limit` TEXT NOT NULL,
                    `cut_day` INTEGER NOT NULL,
                    `due_day` INTEGER NOT NULL,
                    `annual_interest_rate` TEXT,
                    `minimum_payment_rate` TEXT,
                    `icon` TEXT NOT NULL,
                    `color` TEXT NOT NULL,
                    `active` INTEGER NOT NULL,
                    `note` TEXT,
                    `created_at` INTEGER NOT NULL,
                    `updated_at` INTEGER NOT NULL,
                    FOREIGN KEY(`payment_source_id`) REFERENCES `payment_sources`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
                )
                """.trimIndent(),
            )
            db.execSQL(
                "CREATE UNIQUE INDEX IF NOT EXISTS `index_credit_cards_payment_source_id` ON `credit_cards` (`payment_source_id`)",
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_credit_cards_active` ON `credit_cards` (`active`)")

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `credit_card_statements` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `credit_card_id` INTEGER NOT NULL,
                    `cut_date` TEXT NOT NULL,
                    `due_date` TEXT NOT NULL,
                    `closing_balance` TEXT NOT NULL,
                    `minimum_payment` TEXT,
                    `currency` TEXT NOT NULL,
                    `exchange_rate` TEXT,
                    `usd_amount` TEXT NOT NULL,
                    `usdt_amount` TEXT NOT NULL,
                    `paid_at` TEXT,
                    `note` TEXT,
                    `created_at` INTEGER NOT NULL,
                    `updated_at` INTEGER NOT NULL,
                    FOREIGN KEY(`credit_card_id`) REFERENCES `credit_cards`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent(),
            )
            db.execSQL(
                "CREATE UNIQUE INDEX IF NOT EXISTS `index_credit_card_statements_credit_card_id_cut_date` ON `credit_card_statements` (`credit_card_id`, `cut_date`)",
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_credit_card_statements_credit_card_id_due_date` ON `credit_card_statements` (`credit_card_id`, `due_date`)",
            )

            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `credit_card_payments` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `credit_card_id` INTEGER NOT NULL,
                    `credit_card_statement_id` INTEGER,
                    `amount` TEXT NOT NULL,
                    `currency` TEXT NOT NULL,
                    `exchange_rate` TEXT,
                    `usd_amount` TEXT NOT NULL,
                    `usdt_amount` TEXT NOT NULL,
                    `paid_at` TEXT NOT NULL,
                    `note` TEXT,
                    `created_at` INTEGER NOT NULL,
                    `updated_at` INTEGER NOT NULL,
                    FOREIGN KEY(`credit_card_id`) REFERENCES `credit_cards`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
                    FOREIGN KEY(`credit_card_statement_id`) REFERENCES `credit_card_statements`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
                )
                """.trimIndent(),
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_credit_card_payments_credit_card_id_paid_at` ON `credit_card_payments` (`credit_card_id`, `paid_at`)",
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_credit_card_payments_credit_card_statement_id` ON `credit_card_payments` (`credit_card_statement_id`)",
            )
        }
    }

/** v6 (F14b): cola de operaciones remotas creadas sin red. */
val MIGRATION_5_6 =
    object : Migration(5, 6) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `pending_sync` (
                    `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    `type` TEXT NOT NULL,
                    `temp_id` INTEGER NOT NULL,
                    `payload` TEXT NOT NULL,
                    `created_at` INTEGER NOT NULL,
                    `attempts` INTEGER NOT NULL,
                    `last_error` TEXT
                )
                """.trimIndent(),
            )
        }
    }

/** v7 (F15): las altas pasan a tipos explícitos; añade edición y borrado. */
val MIGRATION_6_7 =
    object : Migration(6, 7) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("UPDATE `pending_sync` SET `type` = 'expense_create' WHERE `type` = 'expense'")
            db.execSQL("UPDATE `pending_sync` SET `type` = 'income_create' WHERE `type` = 'income'")
        }
    }
