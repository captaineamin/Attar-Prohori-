package com.example

import com.example.campus.EffectiveCampusPolicy
import com.example.campus.ExceptionStatus
import com.example.campus.InstitutionClassDoc
import com.example.campus.InstitutionDoc
import com.example.campus.InstitutionExceptionDoc
import com.example.campus.InstitutionPolicyEngine
import com.example.campus.InstitutionStudentDoc
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class InstitutionPolicyEngineTest {

    private val exempt = setOf(
        "com.google.android.dialer",
        "com.android.mms",
        "com.aistudio.hikmatixguard.hxqmpv"
    )

    @Test
    fun codeGenerationAndValidationWork() {
        val code = InstitutionPolicyEngine.generateCode("SCH", 5)
        assertEquals(8, code.length)
        assertTrue(code.startsWith("SCH"))
        assertTrue(InstitutionPolicyEngine.isValidCode(code))
        assertEquals("SCH12AB", InstitutionPolicyEngine.normalizeCode("  sch-12 ab  "))
        assertFalse(InstitutionPolicyEngine.isValidCode("AB12"))
    }

    @Test
    fun mergeEffectivePolicyCombinesClassOverrideAndStudentState() {
        val inst = InstitutionDoc(
            instId = "inst_1",
            name = "Dhaka Model School",
            protectionLocked = true,
            adultBlockForced = true,
            reelsBlockForced = true,
            examLockActive = false,
            classScheduleEnabled = false,
            blockedDomains = listOf("bad-site.com"),
            blockedAppPackages = listOf("com.zhiliaoapp.musically")
        )
        val cls = InstitutionClassDoc(
            classId = "cls_10",
            instId = "inst_1",
            name = "Class 10 Science",
            overrideExamLockActive = true,
            overrideExamLockUntilMillis = 5000L,
            overrideScheduleEnabled = true,
            overrideStartMinute = 8 * 60,
            overrideEndMinute = 13 * 60,
            overrideBlockedDomains = listOf("https://www.gamehub.com/play")
        )
        val stu = InstitutionStudentDoc(
            studentUid = "stu_1",
            instId = "inst_1",
            classId = "cls_10",
            className = "Class 10 Science",
            individualPaused = false,
            approvedExceptionUntilMillis = 0L
        )
        val eff = InstitutionPolicyEngine.mergeEffectivePolicy(inst, cls, stu)
        assertTrue(eff.examLockActive)
        assertEquals(5000L, eff.examLockUntilMillis)
        assertTrue(eff.scheduleEnabled)
        assertEquals(8 * 60, eff.scheduleStartMinute)
        assertEquals(setOf("bad-site.com", "gamehub.com"), eff.blockedDomains)
        assertEquals(setOf("com.zhiliaoapp.musically"), eff.blockedAppPackages)
    }

    @Test
    fun examLockBlocksSocialButNeverEmergencyDialer() {
        val now = 1_000_000L
        val policy = EffectiveCampusPolicy(
            instId = "inst_1",
            instName = "Govt College",
            examLockActive = true,
            examLockUntilMillis = now + 30 * 60_000L,
            examLockLabel = "Physics Final"
        )
        assertNull(
            InstitutionPolicyEngine.evaluateCampusLockReason(
                pkg = "com.google.android.dialer",
                policy = policy,
                todayNonCommScreenMinutes = 0,
                nowMillis = now,
                dayOfWeek = Calendar.MONDAY,
                minuteOfDay = 10 * 60,
                alwaysExemptPackages = exempt
            )
        )
        val reason = InstitutionPolicyEngine.evaluateCampusLockReason(
            pkg = "com.instagram.android",
            policy = policy,
            todayNonCommScreenMinutes = 0,
            nowMillis = now,
            dayOfWeek = Calendar.MONDAY,
            minuteOfDay = 10 * 60,
            alwaysExemptPackages = exempt
        )
        assertNotNull(reason)
        assertTrue(reason!!.contains("Physics Final"))
    }

    @Test
    fun expiredExamLockAllowsNormalUsage() {
        val now = 5_000_000L
        val policy = EffectiveCampusPolicy(
            instId = "inst_1",
            instName = "Govt College",
            examLockActive = true,
            examLockUntilMillis = now - 1000L
        )
        assertNull(
            InstitutionPolicyEngine.evaluateCampusLockReason(
                pkg = "com.instagram.android",
                policy = policy,
                todayNonCommScreenMinutes = 0,
                nowMillis = now,
                dayOfWeek = Calendar.FRIDAY,
                minuteOfDay = 15 * 60,
                alwaysExemptPackages = exempt
            )
        )
    }

    @Test
    fun classScheduleRespectsWeekdaysAndOvernightWindows() {
        assertTrue(
            InstitutionPolicyEngine.isWithinClassSchedule(
                enabled = true,
                startMinute = 9 * 60,
                endMinute = 14 * 60,
                activeDays = setOf(Calendar.SUNDAY, Calendar.MONDAY),
                dayOfWeek = Calendar.SUNDAY,
                minuteOfDay = 10 * 60
            )
        )
        assertFalse(
            InstitutionPolicyEngine.isWithinClassSchedule(
                enabled = true,
                startMinute = 9 * 60,
                endMinute = 14 * 60,
                activeDays = setOf(Calendar.SUNDAY, Calendar.MONDAY),
                dayOfWeek = Calendar.FRIDAY,
                minuteOfDay = 10 * 60
            )
        )
        // Overnight boarding school/madrasa curfew 22:00..05:00
        assertTrue(
            InstitutionPolicyEngine.isWithinClassSchedule(
                enabled = true,
                startMinute = 22 * 60,
                endMinute = 5 * 60,
                activeDays = setOf(Calendar.TUESDAY),
                dayOfWeek = Calendar.TUESDAY,
                minuteOfDay = 23 * 60
            )
        )
        assertTrue(
            InstitutionPolicyEngine.isWithinClassSchedule(
                enabled = true,
                startMinute = 22 * 60,
                endMinute = 5 * 60,
                activeDays = setOf(Calendar.TUESDAY),
                dayOfWeek = Calendar.TUESDAY,
                minuteOfDay = 3 * 60
            )
        )
    }

    @Test
    fun approvedExceptionTemporarilyBypassesCampusPauseAndLimits() {
        val now = 2_000_000L
        val policy = EffectiveCampusPolicy(
            instId = "inst_1",
            instName = "Model Madrasa",
            individualPaused = true,
            examLockActive = true,
            examLockUntilMillis = now + 60_000L,
            dailyLimitMinutes = 30,
            approvedExceptionUntilMillis = now + 15 * 60_000L
        )
        assertNull(
            InstitutionPolicyEngine.evaluateCampusLockReason(
                pkg = "com.android.chrome",
                policy = policy,
                todayNonCommScreenMinutes = 90,
                nowMillis = now,
                dayOfWeek = Calendar.MONDAY,
                minuteOfDay = 10 * 60,
                alwaysExemptPackages = exempt
            )
        )
    }

    @Test
    fun blockedPackageAndDailyLimitEnforced() {
        val now = 2_000_000L
        val policy = EffectiveCampusPolicy(
            instId = "inst_1",
            instName = "Star Coaching",
            blockedAppPackages = setOf("com.dts.freefireth"),
            dailyLimitMinutes = 120
        )
        assertNotNull(
            InstitutionPolicyEngine.evaluateCampusLockReason(
                pkg = "com.dts.freefireth",
                policy = policy,
                todayNonCommScreenMinutes = 10,
                nowMillis = now,
                dayOfWeek = Calendar.SATURDAY,
                minuteOfDay = 18 * 60,
                alwaysExemptPackages = exempt
            )
        )
        assertNotNull(
            InstitutionPolicyEngine.evaluateCampusLockReason(
                pkg = "com.example.randomgame",
                policy = policy,
                todayNonCommScreenMinutes = 125,
                nowMillis = now,
                dayOfWeek = Calendar.SATURDAY,
                minuteOfDay = 18 * 60,
                alwaysExemptPackages = exempt
            )
        )
    }

    @Test
    fun studentCannotLeaveWhileLockedOrDuringActiveExam() {
        val now = 5_000_000L
        assertFalse(
            InstitutionPolicyEngine.canStudentLeave(
                EffectiveCampusPolicy(instId = "i", protectionLocked = true), now
            )
        )
        assertFalse(
            InstitutionPolicyEngine.canStudentLeave(
                EffectiveCampusPolicy(instId = "i", examLockActive = true, examLockUntilMillis = now + 60_000L), now
            )
        )
        assertTrue(
            InstitutionPolicyEngine.canStudentLeave(
                EffectiveCampusPolicy(instId = "i", protectionLocked = false, examLockActive = true, examLockUntilMillis = now - 10L), now
            )
        )
    }

    @Test
    fun complianceSummaryCalculatesHealthyPercentageAndAverages() {
        val now = 100_000_000L
        val students = listOf(
            InstitutionStudentDoc(studentUid = "s1", accessibilityEnabled = true, todayScreenMinutes = 60, blockedAttempts = 4, lastSyncAtMillis = now - 1000L),
            InstitutionStudentDoc(studentUid = "s2", accessibilityEnabled = false, todayScreenMinutes = 120, blockedAttempts = 6, lastSyncAtMillis = now - 2 * 86_400_000L, individualPaused = true)
        )
        val excs = listOf(
            InstitutionExceptionDoc(exceptionId = "e1", status = ExceptionStatus.PENDING.code),
            InstitutionExceptionDoc(exceptionId = "e2", status = ExceptionStatus.APPROVED.code)
        )
        val s = InstitutionPolicyEngine.computeComplianceSummary(students, excs, now)
        assertEquals(2, s.activeStudents)
        assertEquals(1, s.onlineTodayCount)
        assertEquals(1, s.shieldHealthyCount)
        assertEquals(50, s.shieldHealthyPercent)
        assertEquals(1, s.pausedCount)
        assertEquals(1, s.pendingExceptionsCount)
        assertEquals(10, s.totalBlockedAttempts)
        assertEquals(90, s.averageScreenMinutes)
    }
}
