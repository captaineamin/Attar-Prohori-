package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        MathAlarmEntity::class,
        QuranAyahEntity::class,
        FiveHourLockEntity::class,
        ProtectionEventEntity::class,
        CustomFilterRuleEntity::class,
        BlockedAppEntity::class,
        AppUsageLogEntity::class,
        MathPracticeRecordEntity::class,
        ExamCountdownEntity::class,
        BatchedNotificationEntity::class,
        JournalEntryEntity::class,
        HabitItemEntity::class,
        ApicBehaviorSnapshotEntity::class,
        ApicInterventionEntity::class,
        HifEnergySampleEntity::class,
        HifIntentSessionEntity::class,
        HifFeedbackEventEntity::class
    ],
    version = 9,
    exportSchema = false
)
abstract class HikmatixDatabase : RoomDatabase() {
    abstract fun mathAlarmDao(): MathAlarmDao
    abstract fun quranAyahDao(): QuranAyahDao
    abstract fun fiveHourLockDao(): FiveHourLockDao
    abstract fun protectionEventDao(): ProtectionEventDao
    abstract fun customFilterDao(): CustomFilterDao
    abstract fun blockedAppDao(): BlockedAppDao
    abstract fun appUsageLogDao(): AppUsageLogDao
    abstract fun mathPracticeDao(): MathPracticeDao
    abstract fun examCountdownDao(): ExamCountdownDao
    abstract fun batchedNotificationDao(): BatchedNotificationDao
    abstract fun journalDao(): JournalDao
    abstract fun habitDao(): HabitDao
    abstract fun apicSnapshotDao(): ApicSnapshotDao
    abstract fun apicInterventionDao(): ApicInterventionDao
    abstract fun hifEnergySampleDao(): HifEnergySampleDao
    abstract fun hifIntentSessionDao(): HifIntentSessionDao
    abstract fun hifFeedbackEventDao(): HifFeedbackEventDao

    companion object {
        @Volatile
        private var INSTANCE: HikmatixDatabase? = null

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE math_alarms ADD COLUMN customAudioUri TEXT")
                db.execSQL("ALTER TABLE math_alarms ADD COLUMN customAudioName TEXT")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `exam_countdowns` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `title` TEXT NOT NULL,
                        `subject` TEXT NOT NULL,
                        `examDateMillis` INTEGER NOT NULL,
                        `createdAtMillis` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `batched_notifications` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `packageName` TEXT NOT NULL,
                        `appName` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `textPreview` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `receivedAtMillis` INTEGER NOT NULL,
                        `sessionLabel` TEXT NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `journal_entries` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `title` TEXT NOT NULL,
                        `body` TEXT NOT NULL,
                        `mood` TEXT NOT NULL,
                        `createdAtMillis` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `habit_items` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `streakDays` INTEGER NOT NULL,
                        `lastCompletedDateKey` TEXT NOT NULL,
                        `createdAtMillis` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `apic_behavior_snapshots` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `dateKey` TEXT NOT NULL,
                        `timestampMillis` INTEGER NOT NULL,
                        `digitalCompulsionIndex` INTEGER NOT NULL,
                        `adaptiveRiskScore` INTEGER NOT NULL,
                        `controlLevel` INTEGER NOT NULL,
                        `unlockFrequencyScore` REAL NOT NULL,
                        `repetitiveUsageScore` REAL NOT NULL,
                        `sessionDurationScore` REAL NOT NULL,
                        `focusInterruptionScore` REAL NOT NULL,
                        `notificationFatigueScore` REAL NOT NULL,
                        `habitImprovementScore` REAL NOT NULL,
                        `confidence` REAL NOT NULL,
                        `primarySignalCode` TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_apic_behavior_snapshots_timestampMillis` ON `apic_behavior_snapshots` (`timestampMillis`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_apic_behavior_snapshots_dateKey` ON `apic_behavior_snapshots` (`dateKey`)"
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `apic_interventions` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `timestampMillis` INTEGER NOT NULL,
                        `packageName` TEXT NOT NULL,
                        `appName` TEXT NOT NULL,
                        `controlLevel` INTEGER NOT NULL,
                        `primarySignalCode` TEXT NOT NULL,
                        `recommendedAction` TEXT NOT NULL,
                        `reasonEn` TEXT NOT NULL,
                        `reasonBn` TEXT NOT NULL,
                        `riskBefore` INTEGER NOT NULL,
                        `riskAfter` INTEGER NOT NULL,
                        `complied` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_apic_interventions_timestampMillis` ON `apic_interventions` (`timestampMillis`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_apic_interventions_packageName` ON `apic_interventions` (`packageName`)"
                )
            }
        }

        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE math_alarms ADD COLUMN requireMath INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE math_alarms ADD COLUMN requireQrScan INTEGER NOT NULL DEFAULT 1")
            }
        }

        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `hif_energy_samples` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `dateKey` TEXT NOT NULL,
                        `timestampMillis` INTEGER NOT NULL,
                        `aeScore` INTEGER NOT NULL,
                        `rawScore` REAL NOT NULL,
                        `recoveryBonus` REAL NOT NULL,
                        `stateCode` TEXT NOT NULL,
                        `rawStateCode` TEXT NOT NULL,
                        `factorU` REAL NOT NULL,
                        `factorS` REAL NOT NULL,
                        `factorF` REAL NOT NULL,
                        `factorD` REAL NOT NULL,
                        `confidence` REAL NOT NULL,
                        `selfReportedFocus` INTEGER
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_hif_energy_samples_timestampMillis` ON `hif_energy_samples` (`timestampMillis`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_hif_energy_samples_dateKey` ON `hif_energy_samples` (`dateKey`)"
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `hif_intent_sessions` (
                        `sessionId` TEXT NOT NULL,
                        `categoryCode` TEXT NOT NULL,
                        `purposeNote` TEXT NOT NULL,
                        `startedAtMillis` INTEGER NOT NULL,
                        `expiresAtMillis` INTEGER NOT NULL,
                        `overrideUntilMillis` INTEGER NOT NULL,
                        `completed` INTEGER NOT NULL,
                        `finalDriftScore` INTEGER NOT NULL,
                        `finalStateCode` TEXT NOT NULL,
                        PRIMARY KEY(`sessionId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_hif_intent_sessions_startedAtMillis` ON `hif_intent_sessions` (`startedAtMillis`)"
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `hif_feedback_events` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `timestampMillis` INTEGER NOT NULL,
                        `engine` TEXT NOT NULL,
                        `feedbackType` TEXT NOT NULL,
                        `note` TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_hif_feedback_events_timestampMillis` ON `hif_feedback_events` (`timestampMillis`)"
                )
            }
        }

        fun getInstance(context: Context): HikmatixDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    HikmatixDatabase::class.java,
                    "hikmatix_guard.db"
                )
                    .addMigrations(MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9)
                    .fallbackToDestructiveMigrationOnDowngrade(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
