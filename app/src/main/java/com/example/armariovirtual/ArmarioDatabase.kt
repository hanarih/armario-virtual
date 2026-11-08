
package com.example.armariovirtual

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [Roupa::class, Look::class],
    version = 3,
    exportSchema = false
)
abstract class ArmarioDatabase : RoomDatabase() {

    abstract fun roupaDao(): RoupaDao

    abstract fun lookDao(): LookDao

    companion object {

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS looks (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        nome TEXT NOT NULL,
                        roupas TEXT NOT NULL,
                        analise TEXT NOT NULL,
                        dataCriacao TEXT NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE looks ADD COLUMN favorito INTEGER NOT NULL DEFAULT 0"
                )
            }
        }
    }
}
