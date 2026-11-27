package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        CustomerEntity::class,
        LedgerTransactionEntity::class,
        AuditLogEntity::class,
        CalculatorHistoryEntity::class,
        CustomUnitEntity::class,
        SmsLogEntity::class,
        ScheduledReminderEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class HisabDatabase : RoomDatabase() {
    abstract fun customerDao(): CustomerDao
    abstract fun ledgerTransactionDao(): LedgerTransactionDao
    abstract fun auditLogDao(): AuditLogDao
    abstract fun calculatorHistoryDao(): CalculatorHistoryDao
    abstract fun customUnitDao(): CustomUnitDao
    abstract fun smsLogDao(): SmsLogDao
    abstract fun scheduledReminderDao(): ScheduledReminderDao

    companion object {
        const val DATABASE_NAME = "custom_hisab_database.db"

        /**
         * Preserved migration path for future schema upgrades without destructive data loss.
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Schema v1 -> v2 upgrade hook
            }
        }

        val BUILT_IN_UNITS: List<CustomUnitEntity> = listOf(
            // Mass units (Base = KG)
            CustomUnitEntity(
                name = "Kilogram",
                symbol = "KG",
                category = UnitCategory.MASS.id,
                factorToBase = 1.0,
                isBuiltIn = true,
                createdAt = 1L
            ),
            CustomUnitEntity(
                name = "Gram",
                symbol = "GM",
                category = UnitCategory.MASS.id,
                factorToBase = 0.001,
                isBuiltIn = true,
                createdAt = 2L
            ),
            CustomUnitEntity(
                name = "Milligram",
                symbol = "MG",
                category = UnitCategory.MASS.id,
                factorToBase = 0.000001,
                isBuiltIn = true,
                createdAt = 3L
            ),
            CustomUnitEntity(
                name = "Metric Ton",
                symbol = "TON",
                category = UnitCategory.MASS.id,
                factorToBase = 1000.0,
                isBuiltIn = true,
                createdAt = 4L
            ),
            // Volume units (Base = LITRE) — strictly separate from Mass
            CustomUnitEntity(
                name = "Litre",
                symbol = "L",
                category = UnitCategory.VOLUME.id,
                factorToBase = 1.0,
                isBuiltIn = true,
                createdAt = 5L
            ),
            CustomUnitEntity(
                name = "Millilitre",
                symbol = "ML",
                category = UnitCategory.VOLUME.id,
                factorToBase = 0.001,
                isBuiltIn = true,
                createdAt = 6L
            ),
            CustomUnitEntity(
                name = "Kilolitre",
                symbol = "KL",
                category = UnitCategory.VOLUME.id,
                factorToBase = 1000.0,
                isBuiltIn = true,
                createdAt = 7L
            )
        )

        @Volatile
        private var INSTANCE: HisabDatabase? = null

        fun getInstance(context: Context): HisabDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    HisabDatabase::class.java,
                    DATABASE_NAME
                )
                    .addMigrations(MIGRATION_1_2)
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            CoroutineScope(Dispatchers.IO).launch {
                                ensureBuiltInUnits(getInstance(context))
                            }
                        }
                    })
                    .build()
                INSTANCE = instance
                instance
            }
        }

        suspend fun ensureBuiltInUnits(db: HisabDatabase) {
            val dao = db.customUnitDao()
            if (dao.getUnitCount() == 0) {
                dao.insertUnits(BUILT_IN_UNITS)
            }
        }
    }
}
