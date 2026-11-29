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
