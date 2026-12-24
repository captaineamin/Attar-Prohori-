package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface MathAlarmDao {
    @Query("SELECT * FROM math_alarms ORDER BY hour ASC, minute ASC")
    fun observeAlarms(): Flow<List<MathAlarmEntity>>

    @Query("SELECT * FROM math_alarms WHERE isEnabled = 1")
    suspend fun getEnabledAlarms(): List<MathAlarmEntity>

    @Query("SELECT * FROM math_alarms WHERE id = :id")
    suspend fun getAlarmById(id: Int): MathAlarmEntity?

    @Query("SELECT COUNT(*) FROM math_alarms")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAlarm(alarm: MathAlarmEntity): Long

    @Update
    suspend fun updateAlarm(alarm: MathAlarmEntity)

    @Delete
    suspend fun deleteAlarm(alarm: MathAlarmEntity)
}

@Dao
interface QuranAyahDao {
    @Query("SELECT * FROM quran_ayahs")
    fun observeAllAyahs(): Flow<List<QuranAyahEntity>>

    @Query("SELECT * FROM quran_ayahs")
    suspend fun getAllAyahs(): List<QuranAyahEntity>

    @Query("SELECT COUNT(*) FROM quran_ayahs")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(ayahs: List<QuranAyahEntity>)
}

@Dao
interface FiveHourLockDao {
    @Query("SELECT * FROM five_hour_locks ORDER BY unlockAtMillis DESC")
    fun observeAllLocks(): Flow<List<FiveHourLockEntity>>

    @Query("SELECT * FROM five_hour_locks WHERE unlockAtMillis > :nowMillis ORDER BY unlockAtMillis DESC")
    fun observeActiveLocks(nowMillis: Long): Flow<List<FiveHourLockEntity>>

    @Query("SELECT * FROM five_hour_locks WHERE packageName = :pkg AND unlockAtMillis > :nowMillis LIMIT 1")
    suspend fun getActiveLockForPackage(pkg: String, nowMillis: Long): FiveHourLockEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLock(lock: FiveHourLockEntity)

    @Query("DELETE FROM five_hour_locks WHERE unlockAtMillis <= :nowMillis")
    suspend fun pruneExpired(nowMillis: Long)

    @Query("DELETE FROM five_hour_locks WHERE packageName = :pkg")
    suspend fun deleteLockByPackage(pkg: String)
}

@Dao
interface ProtectionEventDao {
    @Query("SELECT * FROM protection_events ORDER BY timestampMillis DESC LIMIT 50")
    fun observeRecentEvents(): Flow<List<ProtectionEventEntity>>

    @Insert
    suspend fun insertEvent(event: ProtectionEventEntity)
}

@Dao
interface CustomFilterDao {
    @Query("SELECT * FROM custom_filter_rules ORDER BY createdAtMillis DESC")
    fun observeAllRules(): Flow<List<CustomFilterRuleEntity>>

    @Query("SELECT * FROM custom_filter_rules WHERE isEnabled = 1")
    suspend fun getEnabledRules(): List<CustomFilterRuleEntity>

    @Query("SELECT * FROM custom_filter_rules WHERE pattern = :pattern AND ruleType = :ruleType LIMIT 1")
    suspend fun findByPattern(pattern: String, ruleType: String): CustomFilterRuleEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRule(rule: CustomFilterRuleEntity)

    @Query("UPDATE custom_filter_rules SET isEnabled = :enabled WHERE id = :id")
    suspend fun setEnabled(id: Int, enabled: Boolean)

    @Query("DELETE FROM custom_filter_rules WHERE id = :id")
    suspend fun deleteById(id: Int)
}

@Dao
interface BlockedAppDao {
    @Query("SELECT * FROM blocked_apps ORDER BY appName ASC")
    fun observeAllBlockedRules(): Flow<List<BlockedAppEntity>>

    @Query("SELECT * FROM blocked_apps")
    suspend fun getAllRules(): List<BlockedAppEntity>

    @Query("SELECT * FROM blocked_apps WHERE packageName = :pkg LIMIT 1")
    suspend fun getRule(pkg: String): BlockedAppEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRule(rule: BlockedAppEntity)

    @Query("DELETE FROM blocked_apps WHERE packageName = :pkg")
    suspend fun deleteRule(pkg: String)

    @Query("UPDATE blocked_apps SET focusBlockActive = 0")
    suspend fun clearAllFocusBlocks()

    @Query(
        "DELETE FROM blocked_apps WHERE isAlwaysBlocked = 0 AND tempBlockUntilMillis <= :nowMillis AND focusBlockActive = 0 AND dailyLimitMinutes = 0"
    )
    suspend fun pruneEmptyRules(nowMillis: Long)
}

@Dao
interface AppUsageLogDao {
    @Query("SELECT * FROM app_usage_logs WHERE dateKey = :dateKey ORDER BY durationMinutes DESC")
    fun observeLogsForDate(dateKey: String): Flow<List<AppUsageLogEntity>>

    @Query("SELECT * FROM app_usage_logs ORDER BY dateKey DESC, durationMinutes DESC LIMIT 1000")
    fun observeRecentLogs(): Flow<List<AppUsageLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: AppUsageLogEntity)

    @Query("DELETE FROM app_usage_logs WHERE dateKey = :dateKey")
    suspend fun clearDate(dateKey: String)
}

@Dao
interface MathPracticeDao {
    @Query("SELECT * FROM math_practice_records ORDER BY timestampMillis DESC LIMIT 100")
    fun observeRecords(): Flow<List<MathPracticeRecordEntity>>

    @Insert
    suspend fun insertRecord(record: MathPracticeRecordEntity)
}

@Dao
interface ExamCountdownDao {
    @Query("SELECT * FROM exam_countdowns ORDER BY examDateMillis ASC")
    fun observeAllExams(): Flow<List<ExamCountdownEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExam(exam: ExamCountdownEntity): Long

    @Query("DELETE FROM exam_countdowns WHERE id = :id")
    suspend fun deleteExamById(id: Int)

    @Query("SELECT COUNT(*) FROM exam_countdowns")
    suspend fun getExamCount(): Int
}

@Dao
interface BatchedNotificationDao {
    @Query("SELECT * FROM batched_notifications ORDER BY receivedAtMillis DESC LIMIT 150")
    fun observeRecentBatched(): Flow<List<BatchedNotificationEntity>>

    @Insert
    suspend fun insertBatched(item: BatchedNotificationEntity)

    @Query("DELETE FROM batched_notifications")
    suspend fun clearAllBatched()

    @Query("SELECT COUNT(*) FROM batched_notifications")
    suspend fun countBatched(): Int
}

@Dao
interface JournalDao {
    @Query("SELECT * FROM journal_entries ORDER BY createdAtMillis DESC")
    fun observeAll(): Flow<List<JournalEntryEntity>>

    @Query("SELECT * FROM journal_entries ORDER BY createdAtMillis DESC")
    suspend fun getAll(): List<JournalEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: JournalEntryEntity): Long

    @Query("DELETE FROM journal_entries WHERE id = :id")
    suspend fun deleteById(id: Int)
}

@Dao
interface HabitDao {
    @Query("SELECT * FROM habit_items ORDER BY createdAtMillis ASC")
    fun observeAll(): Flow<List<HabitItemEntity>>

    @Query("SELECT * FROM habit_items ORDER BY createdAtMillis ASC")
    suspend fun getAll(): List<HabitItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(habit: HabitItemEntity): Long

    @Query("DELETE FROM habit_items WHERE id = :id")
    suspend fun deleteById(id: Int)
}

@Dao
interface ApicSnapshotDao {
    @Query("SELECT * FROM apic_behavior_snapshots ORDER BY timestampMillis DESC LIMIT 120")
    fun observeRecentSnapshots(): Flow<List<ApicBehaviorSnapshotEntity>>

    @Query("SELECT * FROM apic_behavior_snapshots WHERE dateKey = :dateKey ORDER BY timestampMillis DESC")
    suspend fun getSnapshotsForDate(dateKey: String): List<ApicBehaviorSnapshotEntity>

    @Insert
    suspend fun insertSnapshot(snapshot: ApicBehaviorSnapshotEntity): Long

    @Query("DELETE FROM apic_behavior_snapshots WHERE timestampMillis < :cutoffMillis")
    suspend fun pruneOlderThan(cutoffMillis: Long)

    @Query("DELETE FROM apic_behavior_snapshots")
    suspend fun clearAll()
}

@Dao
interface ApicInterventionDao {
    @Query("SELECT * FROM apic_interventions ORDER BY timestampMillis DESC LIMIT 60")
    fun observeRecentInterventions(): Flow<List<ApicInterventionEntity>>

    @Insert
    suspend fun insertIntervention(intervention: ApicInterventionEntity): Long

    @Query("UPDATE apic_interventions SET complied = :complied, riskAfter = :riskAfter WHERE id = :id")
    suspend fun updateOutcome(id: Long, complied: Boolean, riskAfter: Int)

    @Query("DELETE FROM apic_interventions WHERE timestampMillis < :cutoffMillis")
    suspend fun pruneOlderThan(cutoffMillis: Long)

    @Query("DELETE FROM apic_interventions")
    suspend fun clearAll()
}

@Dao
interface HifEnergySampleDao {
    @Query("SELECT * FROM hif_energy_samples ORDER BY timestampMillis DESC LIMIT 180")
    fun observeRecentSamples(): Flow<List<HifEnergySampleEntity>>

    @Insert
    suspend fun insertSample(sample: HifEnergySampleEntity): Long

    @Query("DELETE FROM hif_energy_samples WHERE timestampMillis < :cutoffMillis")
    suspend fun pruneOlderThan(cutoffMillis: Long)

    @Query("DELETE FROM hif_energy_samples")
    suspend fun clearAll()
}

@Dao
interface HifIntentSessionDao {
    @Query("SELECT * FROM hif_intent_sessions ORDER BY startedAtMillis DESC LIMIT 80")
    fun observeRecentSessions(): Flow<List<HifIntentSessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSession(session: HifIntentSessionEntity)

    @Query("DELETE FROM hif_intent_sessions WHERE startedAtMillis < :cutoffMillis")
    suspend fun pruneOlderThan(cutoffMillis: Long)

    @Query("DELETE FROM hif_intent_sessions")
    suspend fun clearAll()
}

@Dao
interface HifFeedbackEventDao {
    @Query("SELECT * FROM hif_feedback_events ORDER BY timestampMillis DESC LIMIT 120")
    fun observeRecentFeedback(): Flow<List<HifFeedbackEventEntity>>

    @Insert
    suspend fun insertFeedback(event: HifFeedbackEventEntity): Long

    @Query("DELETE FROM hif_feedback_events WHERE timestampMillis < :cutoffMillis")
    suspend fun pruneOlderThan(cutoffMillis: Long)

    @Query("DELETE FROM hif_feedback_events")
    suspend fun clearAll()
}
