package com.example.examos.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "exam_definitions")
data class ExamEntity(
    @PrimaryKey val id: String,
    val title: String,
    val subject: String,
    val className: String,
    val teacherName: String,
    val durationMinutes: Int,
    val totalMarks: Double,
    val negativeMarkPerWrong: Double,
    val displayMode: String,
    val status: String,
    val joinCode: String,
    val examSecretHex: String,
    val expiresAtMillis: Long,
    val createdAtMillis: Long,
    val lockedModeRequired: Boolean,
    val allowRelayForwarding: Boolean
)

@Entity(tableName = "exam_pages")
data class ExamPageEntity(
    @PrimaryKey val id: String,
    val examId: String,
    val pageIndex: Int,
    val imagePath: String,
    val widthPx: Int,
    val heightPx: Int,
    val sourceLabel: String
)

@Entity(tableName = "exam_question_regions")
data class ExamQuestionRegionEntity(
    @PrimaryKey val id: String,
    val examId: String,
    val pageIndex: Int,
    val questionNumber: Int,
    val type: String,
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
    val columnIndex: Int,
    val confidence: Float,
    val source: String,
    val correctAnswer: String,
    val optionsCsv: String,
    val marks: Double,
    val negativeMarks: Double,
    val topic: String
)

@Entity(tableName = "exam_templates")
data class ExamTemplateEntity(
    @PrimaryKey val id: String,
    val name: String,
    val level: String,
    val subject: String,
    val bookOrPublisher: String,
    val columnCount: Int,
    val optionLayout: String,
    val avgRegionHeight: Float,
    val verticalPitch: Float,
    val columnBoundsJson: String,
    val sampleRegionsJson: String,
    val rowInkSignatureJson: String,
    val parentTemplateId: String?,
    val updatedAtMillis: Long
)

@Entity(tableName = "exam_submissions")
data class ExamSubmissionEntity(
    @PrimaryKey val id: String,
    val examId: String,
    val studentId: String,
    val studentName: String,
    val rollNumber: String,
    val answersJson: String,
    val startedAtMillis: Long,
    val submittedAtMillis: Long,
    val autoSubmitted: Boolean,
    val appSwitchCount: Int,
    val deviceToken: String,
    val relayDelivered: Boolean
)

@Entity(tableName = "exam_answers", primaryKeys = ["examId", "studentId", "questionId"])
data class ExamAnswerEntity(
    val examId: String,
    val studentId: String,
    val questionId: String,
    val questionNumber: Int,
    val response: String,
    val updatedAtMillis: Long
)

@Entity(tableName = "exam_audit_logs")
data class ExamAuditLogEntity(
    @PrimaryKey val id: String,
    val examId: String,
    val actorRole: String,
    val eventType: String,
    val detail: String,
    val timestampMillis: Long
)

@Entity(tableName = "exam_relay_queue")
data class ExamRelayQueueEntity(
    @PrimaryKey val messageId: String,
    val examId: String,
    val packetType: String,
    val targetId: String,
    val payload: String,
    val state: String,
    val attempts: Int,
    val nextRetryAtMillis: Long,
    val updatedAtMillis: Long
)

@Dao
interface ExamOsDao {
    @Query("SELECT * FROM exam_definitions ORDER BY createdAtMillis DESC")
    fun observeExams(): Flow<List<ExamEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExam(entity: ExamEntity)

    @Query("DELETE FROM exam_definitions WHERE id = :examId")
    suspend fun deleteExam(examId: String)

    @Query("DELETE FROM exam_pages WHERE examId = :examId")
    suspend fun deletePagesForExam(examId: String)

    @Query("DELETE FROM exam_question_regions WHERE examId = :examId")
    suspend fun deleteRegionsForExam(examId: String)

    @Query("DELETE FROM exam_submissions WHERE examId = :examId")
    suspend fun deleteSubmissionsForExam(examId: String)

    @Query("DELETE FROM exam_answers WHERE examId = :examId")
    suspend fun deleteAnswersForExam(examId: String)

    @Query("DELETE FROM exam_audit_logs WHERE examId = :examId")
    suspend fun deleteAuditLogsForExam(examId: String)

    @Query("DELETE FROM exam_relay_queue WHERE examId = :examId")
    suspend fun deleteRelayItemsForExam(examId: String)

    @Transaction
    suspend fun deleteExamCascade(examId: String) {
        deletePagesForExam(examId)
        deleteRegionsForExam(examId)
        deleteSubmissionsForExam(examId)
        deleteAnswersForExam(examId)
        deleteAuditLogsForExam(examId)
        deleteRelayItemsForExam(examId)
        deleteExam(examId)
    }

    @Query("SELECT * FROM exam_pages WHERE examId = :examId ORDER BY pageIndex ASC")
    fun observePages(examId: String): Flow<List<ExamPageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPages(entities: List<ExamPageEntity>)

    @Query("SELECT * FROM exam_question_regions WHERE examId = :examId ORDER BY pageIndex ASC, questionNumber ASC")
    fun observeRegions(examId: String): Flow<List<ExamQuestionRegionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRegions(entities: List<ExamQuestionRegionEntity>)

    @Query("DELETE FROM exam_question_regions WHERE id = :regionId")
    suspend fun deleteRegion(regionId: String)

    @Query("DELETE FROM exam_question_regions WHERE examId = :examId AND pageIndex = :pageIndex")
    suspend fun clearRegionsForPage(examId: String, pageIndex: Int)

    @Query("SELECT * FROM exam_templates ORDER BY updatedAtMillis DESC")
    fun observeTemplates(): Flow<List<ExamTemplateEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTemplate(entity: ExamTemplateEntity)

    @Query("DELETE FROM exam_templates WHERE id = :templateId")
    suspend fun deleteTemplate(templateId: String)

    @Query("SELECT * FROM exam_submissions WHERE examId = :examId ORDER BY submittedAtMillis ASC")
    fun observeSubmissions(examId: String): Flow<List<ExamSubmissionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSubmission(entity: ExamSubmissionEntity)

    @Query("SELECT * FROM exam_answers WHERE examId = :examId AND studentId = :studentId")
    fun observeStudentAnswers(examId: String, studentId: String): Flow<List<ExamAnswerEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAnswer(entity: ExamAnswerEntity)

    @Query("DELETE FROM exam_answers WHERE examId = :examId AND studentId = :studentId")
    suspend fun clearDraftAnswers(examId: String, studentId: String)

    @Query("SELECT * FROM exam_audit_logs WHERE examId = :examId ORDER BY timestampMillis DESC LIMIT 200")
    fun observeAuditLogs(examId: String): Flow<List<ExamAuditLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAuditLog(entity: ExamAuditLogEntity)

    @Query("SELECT * FROM exam_relay_queue WHERE state != 'DELIVERED' ORDER BY nextRetryAtMillis ASC")
    fun observePendingRelayQueue(): Flow<List<ExamRelayQueueEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRelayItem(entity: ExamRelayQueueEntity)

    @Query("UPDATE exam_relay_queue SET state = 'DELIVERED', updatedAtMillis = :now WHERE messageId = :messageId")
    suspend fun markRelayDelivered(messageId: String, now: Long)
}

@Database(
    entities = [
        ExamEntity::class,
        ExamPageEntity::class,
        ExamQuestionRegionEntity::class,
        ExamTemplateEntity::class,
        ExamSubmissionEntity::class,
        ExamAnswerEntity::class,
        ExamAuditLogEntity::class,
        ExamRelayQueueEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class ExamOsDatabase : RoomDatabase() {
    abstract fun examOsDao(): ExamOsDao

    companion object {
        @Volatile
        private var INSTANCE: ExamOsDatabase? = null

        fun getInstance(context: Context): ExamOsDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ExamOsDatabase::class.java,
                    "soldier_exam_os.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = false)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
