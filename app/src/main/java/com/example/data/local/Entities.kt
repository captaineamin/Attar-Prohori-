package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class MathDifficulty(val labelEn: String, val labelBn: String, val descEn: String, val descBn: String) {
    EASY("Easy", "সহজ", "Addition & Subtraction", "সাধারণ যোগ, বিয়োগ"),
    MEDIUM("Medium", "মাঝারি", "Multiply, Divide & Fractions", "গুণ, ভাগ, ভগ্নাংশ"),
    HARD("Hard", "কঠিন", "Percentage, Ratio & Algebra", "শতকরা, অনুপাত, বীজগণিত"),
    ADVANCED("Advanced", "উন্নত", "Equations, Powers & Logs", "জটিল সমীকরণ, ঘাত, লগ"),
    EXTREME("Extreme", "চরম", "Multi-step Complex Problems", "কঠিন ও একাধিক ধাপের সমস্যা")
}

enum class FilterRuleType {
    DOMAIN,
    KEYWORD
}

@Entity(tableName = "math_alarms")
data class MathAlarmEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val hour: Int,
    val minute: Int,
    val label: String = "Morning Discipline",
    val isEnabled: Boolean = true,
    val difficulty: String = MathDifficulty.MEDIUM.name,
    val questionCount: Int = 2,
    val repeatDaysMask: Int = 127,
    val gradualVolume: Boolean = true,
    val snoozeLimit: Int = 0,
    val soundId: String = "dawn_chime",
    val customAudioUri: String? = null,
    val customAudioName: String? = null,
    val requireMath: Boolean = true,
    val requireQrScan: Boolean = true
)

@Entity(tableName = "quran_ayahs")
data class QuranAyahEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val arabicText: String,
    val banglaTranslation: String,
    val englishTranslation: String,
    val surahRefBangla: String,
    val surahRefEnglish: String,
    val category: String
)

@Entity(tableName = "five_hour_locks")
data class FiveHourLockEntity(
    @PrimaryKey val packageName: String,
    val appName: String,
    val lockedAtMillis: Long,
    val unlockAtMillis: Long,
    val triggerKeyword: String,
    val ayahId: Int
)

@Entity(tableName = "protection_events")
data class ProtectionEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val packageName: String,
    val appName: String,
    val matchedTerm: String,
    val ayahRef: String,
    val timestampMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "custom_filter_rules")
data class CustomFilterRuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val pattern: String,
    val ruleType: String, // FilterRuleType.DOMAIN.name or FilterRuleType.KEYWORD.name
    val isEnabled: Boolean = true,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "blocked_apps")
data class BlockedAppEntity(
    @PrimaryKey val packageName: String,
    val appName: String,
    val isAlwaysBlocked: Boolean = false,
    val tempBlockUntilMillis: Long = 0L,
    val focusBlockActive: Boolean = false,
    val dailyLimitMinutes: Int = 0,
    val scheduleStartDateMillis: Long = 0L,
    val scheduleEndDateMillis: Long = 0L
)

@Entity(tableName = "app_usage_logs")
data class AppUsageLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val dateKey: String,
    val packageName: String,
    val appName: String,
    val durationMinutes: Int,
    val launchCount: Int
)

@Entity(tableName = "math_practice_records")
data class MathPracticeRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val topic: String,
    val difficulty: String,
    val totalQuestions: Int,
    val correctCount: Int,
    val durationSeconds: Int,
    val isDailyChallenge: Boolean = false,
    val timestampMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "exam_countdowns")
data class ExamCountdownEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val subject: String,
    val examDateMillis: Long,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "batched_notifications")
data class BatchedNotificationEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val packageName: String,
    val appName: String,
    val title: String,
    val textPreview: String,
    val category: String,
    val receivedAtMillis: Long = System.currentTimeMillis(),
    val sessionLabel: String = ""
)

@Entity(tableName = "journal_entries")
data class JournalEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val body: String,
    val mood: String = "Calm",
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "habit_items")
data class HabitItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val category: String = "Discipline",
    val streakDays: Int = 0,
    val lastCompletedDateKey: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "apic_behavior_snapshots",
    indices = [
        androidx.room.Index(value = ["timestampMillis"]),
        androidx.room.Index(value = ["dateKey"])
    ]
)
data class ApicBehaviorSnapshotEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val dateKey: String,
    val timestampMillis: Long = System.currentTimeMillis(),
    val digitalCompulsionIndex: Int,
    val adaptiveRiskScore: Int,
    val controlLevel: Int,
    val unlockFrequencyScore: Float,
    val repetitiveUsageScore: Float,
    val sessionDurationScore: Float,
    val focusInterruptionScore: Float,
    val notificationFatigueScore: Float,
    val habitImprovementScore: Float,
    val confidence: Float,
    val primarySignalCode: String
)

@Entity(
    tableName = "apic_interventions",
    indices = [
        androidx.room.Index(value = ["timestampMillis"]),
        androidx.room.Index(value = ["packageName"])
    ]
)
data class ApicInterventionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val timestampMillis: Long = System.currentTimeMillis(),
    val packageName: String,
    val appName: String,
    val controlLevel: Int,
    val primarySignalCode: String,
    val recommendedAction: String,
    val reasonEn: String,
    val reasonBn: String,
    val riskBefore: Int,
    val riskAfter: Int = 0,
    val complied: Boolean = false
)

@Entity(
    tableName = "hif_energy_samples",
    indices = [
        androidx.room.Index(value = ["timestampMillis"]),
        androidx.room.Index(value = ["dateKey"])
    ]
)
data class HifEnergySampleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val dateKey: String,
    val timestampMillis: Long = System.currentTimeMillis(),
    val aeScore: Int,
    val rawScore: Double,
    val recoveryBonus: Double,
    val stateCode: String,
    val rawStateCode: String,
    val factorU: Double,
    val factorS: Double,
    val factorF: Double,
    val factorD: Double,
    val confidence: Double,
    val selfReportedFocus: Int? = null
)

@Entity(
    tableName = "hif_intent_sessions",
    indices = [
        androidx.room.Index(value = ["startedAtMillis"])
    ]
)
data class HifIntentSessionEntity(
    @PrimaryKey val sessionId: String,
    val categoryCode: String,
    val purposeNote: String,
    val startedAtMillis: Long,
    val expiresAtMillis: Long,
    val overrideUntilMillis: Long = 0L,
    val completed: Boolean = false,
    val finalDriftScore: Int = 0,
    val finalStateCode: String = "DECLARED"
)

@Entity(
    tableName = "hif_feedback_events",
    indices = [
        androidx.room.Index(value = ["timestampMillis"])
    ]
)
data class HifFeedbackEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val timestampMillis: Long = System.currentTimeMillis(),
    val engine: String,
    val feedbackType: String,
    val note: String = ""
)
