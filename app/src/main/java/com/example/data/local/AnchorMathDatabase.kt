package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.ErrorLogEntity
import com.example.data.model.SourceDocumentEntity
import com.example.data.model.StudyCardEntity

@Database(
    entities = [
        SourceDocumentEntity::class,
        StudyCardEntity::class,
        ErrorLogEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AnchorMathDatabase : RoomDatabase() {
    abstract fun anchorMathDao(): AnchorMathDao

    companion object {
        @Volatile
        private var INSTANCE: AnchorMathDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE study_cards ADD COLUMN subject TEXT NOT NULL DEFAULT 'Toán V-SAT'")
                db.execSQL("ALTER TABLE study_cards ADD COLUMN sourceFileName TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE study_cards ADD COLUMN sourceCropImageUri TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE study_cards ADD COLUMN verbatimFront TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE study_cards ADD COLUMN verbatimBack TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE study_cards ADD COLUMN mathAuditStatus TEXT NOT NULL DEFAULT 'VALID'")
                db.execSQL("ALTER TABLE study_cards ADD COLUMN mathAuditIssue TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE study_cards ADD COLUMN mathAuditCorrection TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE study_cards ADD COLUMN mathAuditNote TEXT NOT NULL DEFAULT ''")
            }
        }

        fun getInstance(context: Context): AnchorMathDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AnchorMathDatabase::class.java,
                    "anchormath_vsat.db"
                ).addMigrations(MIGRATION_1_2)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
