package com.project.finapp.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

// Version 1 -> 2: adds the key-value table. Transactions are unchanged.
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `kv_store` (`key` TEXT NOT NULL, `value` TEXT NOT NULL, PRIMARY KEY(`key`))"
        )
    }
}

// Version 2 -> 3: adds the list of deleted single occurrences.
val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `transactions` ADD COLUMN `skipped_dates` TEXT NOT NULL DEFAULT ''")
    }
}

// Version 3 -> 4: adds the end date of recurring entries (used by loan EMIs).
val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `transactions` ADD COLUMN `end_date` INTEGER")
    }
}

// Version 4 -> 5: adds the flag for entries that don't affect the balance.
// Existing entries count as before until their loan is saved again.
val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `transactions` ADD COLUMN `balance_excluded` INTEGER NOT NULL DEFAULT 0")
    }
}