package com.example

import com.example.alarm.AlarmSoundEngine
import com.example.data.local.MathDifficulty
import com.example.engine.AdultFilterEngine
import com.example.engine.OfflineMathEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HikmatixEngineTest {

    @Test
    fun `offline math solver handles all spec examples accurately`() {
        assertEquals("60", OfflineMathEngine.solve("25+35").finalAnswer)
        assertEquals("55", OfflineMathEngine.solve("100-45").finalAnswer)
        assertEquals("400", OfflineMathEngine.solve("25*16").finalAnswer)
        assertEquals("12", OfflineMathEngine.solve("144/12").finalAnswer)
        assertEquals("12", OfflineMathEngine.solve("sqrt(144)").finalAnswer)
        assertEquals("1024", OfflineMathEngine.solve("2^10").finalAnswer)
        assertTrue(OfflineMathEngine.solve("(3/4)+(5/8)").finalAnswer.startsWith("11/8"))
        assertEquals("x = 10", OfflineMathEngine.solve("2*x+10=30").finalAnswer)
        assertEquals("144.5", OfflineMathEngine.solve("850*17/100").finalAnswer)
        assertEquals("0.5", OfflineMathEngine.solve("sin(30)").finalAnswer)
        assertEquals("2", OfflineMathEngine.solve("log(100)").finalAnswer)
    }

    @Test
    fun `offline math solver handles extended formulas and equations`() {
        assertEquals("x = 5", OfflineMathEngine.solve("5x-4=2x+11").finalAnswer)
        assertEquals("144.5", OfflineMathEngine.solve("17% of 850").finalAnswer)
        assertEquals("12", OfflineMathEngine.solve("gcd(24,36)").finalAnswer)
        assertEquals("36", OfflineMathEngine.solve("lcm(12,18)").finalAnswer)
        assertEquals("120", OfflineMathEngine.solve("5!").finalAnswer)
        assertEquals("8", OfflineMathEngine.solve("2sqrt(16)").finalAnswer)
        assertTrue(OfflineMathEngine.solve("mean(12,18,24,30)").finalAnswer.contains("21"))
        assertEquals("20", OfflineMathEngine.solve("median(10,30,20)").finalAnswer)
        assertEquals("6x + 5", OfflineMathEngine.solve("d/dx(3x^2+5x-2)").finalAnswer)
        assertEquals("x = 3, 2", OfflineMathEngine.solve("x^2-5x+6=0").finalAnswer)
    }

    @Test
    fun `unlimited math generator avoids repeats across batches and consecutive calls`() {
        OfflineMathEngine.clearHistory()
        val batch = OfflineMathEngine.generateBatch(25, MathDifficulty.MEDIUM)
        assertEquals(25, batch.size)
        val distinctExpressions = batch.map { it.expression }.toSet()
        assertEquals(25, distinctExpressions.size)

        var previousExpr: String? = null
        repeat(20) {
            val q = OfflineMathEngine.generateQuestion(MathDifficulty.HARD)
            assertNotEquals(previousExpr, q.expression)
            previousExpr = q.expression
        }
    }

    @Test
    fun `alarm sound synthesizer produces audible pcm loops for all custom tones`() {
        val customToneIds = listOf(
            AlarmSoundEngine.TONE_DAWN_CHIME,
            AlarmSoundEngine.TONE_CLASSIC_PULSE,
            AlarmSoundEngine.TONE_CRYSTAL_BELL,
            AlarmSoundEngine.TONE_HARP_RISE,
            AlarmSoundEngine.TONE_DEEP_GONG,
            AlarmSoundEngine.TONE_TACTICAL_SIREN
        )
        for (toneId in customToneIds) {
            val pcm = AlarmSoundEngine.synthesizeToneLoopPcm(toneId)
            assertTrue("Expected non-empty PCM for $toneId", pcm.isNotEmpty())
            assertTrue("Expected audible waveform for $toneId", pcm.any { it != 0.toShort() })
        }
    }

    @Test
    fun `adult filter detects explicit keywords and allows clean terms`() {
        assertTrue(AdultFilterEngine.analyzeText("pornhub.com").isAdultDetected)
        assertTrue(AdultFilterEngine.analyzeText("search xxx video").isAdultDetected)
        assertFalse(AdultFilterEngine.analyzeText("mathematics algebra tutorial").isAdultDetected)
        assertFalse(AdultFilterEngine.analyzeText("quran recitation surah al isra").isAdultDetected)
    }

    @Test
    fun `custom domain normalization and custom website or keyword filter work accurately`() {
        assertEquals(
            "facebook.com",
            AdultFilterEngine.normalizeDomainInput("https://www.Facebook.com/reels/?id=10")
        )
        assertEquals(
            "youtube.com",
            AdultFilterEngine.normalizeDomainInput("http://m.youtube.com/watch?v=abc")
        )

        val domainMatch = AdultFilterEngine.evaluate(
            rawText = "https://m.youtube.com/watch?v=123",
            customDomains = listOf("youtube.com"),
            customKeywords = emptyList()
        )
        assertEquals(AdultFilterEngine.MatchCategory.CUSTOM_DOMAIN, domainMatch.category)
        assertTrue(domainMatch.isBlocked)
        assertEquals("youtube.com", domainMatch.matchedTerm)

        val keywordMatch = AdultFilterEngine.evaluate(
            rawText = "online casino betting site",
            customDomains = emptyList(),
            customKeywords = listOf("betting")
        )
        assertEquals(AdultFilterEngine.MatchCategory.CUSTOM_KEYWORD, keywordMatch.category)
        assertTrue(keywordMatch.isBlocked)

        val bengaliKeywordMatch = AdultFilterEngine.evaluate(
            rawText = "আজকে বাজি ধরা সাইট",
            customDomains = emptyList(),
            customKeywords = listOf("বাজি ধরা")
        )
        assertEquals(AdultFilterEngine.MatchCategory.CUSTOM_KEYWORD, bengaliKeywordMatch.category)
        assertTrue(bengaliKeywordMatch.isBlocked)

        val cleanResult = AdultFilterEngine.evaluate(
            rawText = "khan academy calculus derivatives",
            customDomains = listOf("facebook.com", "youtube.com"),
            customKeywords = listOf("betting")
        )
        assertEquals(AdultFilterEngine.MatchCategory.NONE, cleanResult.category)
        assertFalse(cleanResult.isBlocked)
    }

    @Test
    fun `protection covers major stock and oem browsers`() {
        assertTrue(AdultFilterEngine.isProtectedTargetApp("com.android.chrome"))
        assertTrue(AdultFilterEngine.isProtectedTargetApp("com.mi.globalbrowser"))
        assertTrue(AdultFilterEngine.isProtectedTargetApp("com.heytap.browser"))
        assertTrue(AdultFilterEngine.isProtectedTargetApp("com.vivo.browser"))
        assertFalse(AdultFilterEngine.isProtectedTargetApp("com.example.calculator"))
    }

    @Test
    fun `dns sinkhole and url filter block all porn domains, subdomains, adult tlds, and bangla phrases`() {
        assertTrue(AdultFilterEngine.isPornDomain("m.pornhub.com"))
        assertTrue(AdultFilterEngine.isPornDomain("cdn77.xvideos.com"))
        assertTrue(AdultFilterEngine.isPornDomain("videos.xnxx.tv"))
        assertTrue(AdultFilterEngine.isPornDomain("anything.xxx"))
        assertTrue(AdultFilterEngine.isPornDomain("site.porn"))
        assertTrue(AdultFilterEngine.isPornDomain("reels.instagram.com", listOf("instagram.com")))
        assertFalse(AdultFilterEngine.isPornDomain("khanacademy.org"))
        assertFalse(AdultFilterEngine.isPornDomain("google.com"))

        assertTrue(AdultFilterEngine.analyzeText("xhamster19.com").isAdultDetected)
        assertTrue(AdultFilterEngine.analyzeText("অশ্লীল ভিডিও").isAdultDetected)
        assertFalse(AdultFilterEngine.analyzeText("essex university").isAdultDetected)
        assertFalse(AdultFilterEngine.analyzeText("sixteen algebra equations").isAdultDetected)
        assertTrue(AdultFilterEngine.isDohBypassDomain("dns.google"))
        assertTrue(AdultFilterEngine.isDohBypassDomain("mozilla.cloudflare-dns.com"))
        assertFalse(AdultFilterEngine.isDohBypassDomain("wikipedia.org"))
    }

    @Test
    fun `smart alarm generates only mentally solvable add subtract and multiply without repeats`() {
        OfflineMathEngine.clearHistory()
        for (diff in listOf(MathDifficulty.EASY, MathDifficulty.MEDIUM, MathDifficulty.HARD, MathDifficulty.ADVANCED)) {
            val alarmQuestions = OfflineMathEngine.generateAlarmBatch(12, diff)
            assertEquals(12, alarmQuestions.size)
            assertEquals(12, alarmQuestions.map { it.expression }.toSet().size)
            for (q in alarmQuestions) {
                assertFalse("Unexpected complex equation in alarm: ${q.expression}", q.expression.contains("="))
                assertFalse("Unexpected log in alarm: ${q.expression}", q.expression.contains("log"))
                assertFalse("Unexpected calculus in alarm: ${q.expression}", q.expression.contains("d/dx"))
                assertFalse("Unexpected trig in alarm: ${q.expression}", q.expression.contains("sin"))
                assertTrue(
                    "Expected only +, -, or × in alarm: ${q.expression}",
                    q.expression.contains("+") || q.expression.contains("-") || q.expression.contains("×")
                )
            }
        }
    }

    @Test
    fun `smart alarm defaults math and qr to enabled while supporting optional dismissal modes`() {
        val defaultAlarm = com.example.data.local.MathAlarmEntity(hour = 6, minute = 30)
        assertTrue(defaultAlarm.requireMath)
        assertTrue(defaultAlarm.requireQrScan)

        val simpleAlarm = defaultAlarm.copy(requireMath = false, requireQrScan = false)
        assertFalse(simpleAlarm.requireMath)
        assertFalse(simpleAlarm.requireQrScan)

        val mathOnlyAlarm = defaultAlarm.copy(requireMath = true, requireQrScan = false)
        assertTrue(mathOnlyAlarm.requireMath)
        assertFalse(mathOnlyAlarm.requireQrScan)

        val qrOnlyAlarm = defaultAlarm.copy(requireMath = false, requireQrScan = true)
        assertFalse(qrOnlyAlarm.requireMath)
        assertTrue(qrOnlyAlarm.requireQrScan)

        val simpleState = com.example.data.local.GuardSettingsState(
            pendingWakeUpStage = com.example.data.local.GuardSettingsState.WAKEUP_STAGE_SIMPLE
        )
        assertTrue(simpleState.isWakeUpVerificationActive())
        val clearedState = com.example.data.local.GuardSettingsState(
            pendingWakeUpStage = com.example.data.local.GuardSettingsState.WAKEUP_STAGE_NONE
        )
        assertFalse(clearedState.isWakeUpVerificationActive())
    }

    @Test
    fun `visual content detector flags contiguous exposed flesh-tone frames and ignores clean app ui`() {
        val w = 72
        val h = 108

        // Clean pure-white & emerald/blue UI screen
        val cleanPixels = IntArray(w * h) { idx ->
            val y = idx / w
            when {
                y < 20 -> 0xFF1D4ED8.toInt() // header blue
                y < 40 -> 0xFF059669.toInt() // green banner
                else -> 0xFFFFFFFF.toInt()   // white content
            }
        }
        val cleanRes = com.example.engine.VisualContentDetector.analyzeSampledPixels(cleanPixels, w, h)
        assertFalse(cleanRes.isSuspicious)
        assertFalse(cleanRes.isHighConfidence)

        // Large contiguous central warm skin-tone media region
        val skinColor = 0xFFE0A382.toInt()
        val mediaPixels = IntArray(w * h) { idx ->
            val y = idx / w
            val x = idx % w
            if (y in 16..95 && x in 8..64) skinColor else 0xFF18181B.toInt()
        }
        val mediaRes = com.example.engine.VisualContentDetector.analyzeSampledPixels(mediaPixels, w, h)
        assertTrue(mediaRes.isSuspicious)
        assertTrue(mediaRes.isHighConfidence)
        assertTrue(mediaRes.centralSkinRatio > 0.7f)
    }

    @Test
    fun `custom alarm audio tone naming and fast domain set work properly`() {
        assertEquals(
            "fajr_nasheed.mp3",
            AlarmSoundEngine.getToneName(AlarmSoundEngine.TONE_CUSTOM_AUDIO, "en", "fajr_nasheed.mp3")
        )
        assertEquals(
            "Device Audio",
            AlarmSoundEngine.getToneName(AlarmSoundEngine.TONE_CUSTOM_AUDIO, "bn", null)
        )
        assertTrue(AdultFilterEngine.isPornDomainFast("sub.blockedsite.com", setOf("blockedsite.com")))
        assertFalse(AdultFilterEngine.isPornDomainFast("docs.android.com", setOf("blockedsite.com")))
        assertEquals("05:30", com.example.protection.GuardOverlayManager.formatMediaDuration(330_000L))
    }

    @Test
    fun `pro subscription gating enforces paid status, expiry, lifetime, and suspension`() {
        val now = 1_700_000_000_000L
        val freeUser = com.example.data.local.GuardSettingsState()
        assertFalse(freeUser.hasActivePro(now))

        val activeMonthly = freeUser.copy(
            isPremium = true,
            subscriptionTier = "MONTHLY",
            subscriptionExpiresAtMillis = now + 86_400_000L
        )
        assertTrue(activeMonthly.hasActivePro(now))

        val expiredMonthly = activeMonthly.copy(subscriptionExpiresAtMillis = now - 1000L)
        assertFalse(expiredMonthly.hasActivePro(now))

        val lifetime = freeUser.copy(
            isPremium = true,
            subscriptionTier = "LIFETIME",
            subscriptionExpiresAtMillis = 0L
        )
        assertTrue(lifetime.hasActivePro(now))

        val suspendedLifetime = lifetime.copy(accountSuspended = true)
        assertFalse(suspendedLifetime.hasActivePro(now))
    }

    @Test
    fun `keyboard exemption and social blur vs browser file-manager block classification work accurately`() {
        // Keyboards (including Redmi/Xiaomi/Gboard/SwiftKey/Ridmik) must NEVER be blocked
        assertTrue(AdultFilterEngine.isKeyboardPackage("com.google.android.inputmethod.latin"))
        assertTrue(AdultFilterEngine.isKeyboardPackage("com.miui.inputmethod"))
        assertTrue(AdultFilterEngine.isKeyboardPackage("com.sohu.inputmethod.sogou.xiaomi"))
        assertTrue(AdultFilterEngine.isKeyboardPackage("com.touchtype.swiftkey"))
        assertTrue(AdultFilterEngine.isKeyboardPackage("ridmik.keyboard"))
        assertFalse(AdultFilterEngine.isKeyboardPackage("com.android.chrome"))
        assertFalse(AdultFilterEngine.isKeyboardPackage("com.google.android.youtube"))

        // YouTube and social media should trigger Blur-only instead of full 5h lock
        assertTrue(AdultFilterEngine.isSocialOrYouTubeApp("com.google.android.youtube"))
        assertTrue(AdultFilterEngine.isSocialOrYouTubeApp("com.facebook.katana"))
        assertTrue(AdultFilterEngine.isSocialOrYouTubeApp("com.instagram.android"))
        assertFalse(AdultFilterEngine.isSocialOrYouTubeApp("com.android.chrome"))
        assertFalse(AdultFilterEngine.isSocialOrYouTubeApp("com.mi.android.globalFileexplorer"))

        // Browsers, file managers, and local video players should trigger Full Block
        assertTrue(AdultFilterEngine.isBrowserOrFileOrVideoApp("com.android.chrome"))
        assertTrue(AdultFilterEngine.isBrowserOrFileOrVideoApp("com.mi.globalbrowser"))
        assertTrue(AdultFilterEngine.isBrowserOrFileOrVideoApp("com.mi.android.globalFileexplorer"))
        assertTrue(AdultFilterEngine.isBrowserOrFileOrVideoApp("com.mxtech.videoplayer.ad"))
        assertFalse(AdultFilterEngine.isBrowserOrFileOrVideoApp("com.google.android.youtube"))

        // Default communication apps stay open during Smart Study Lock
        assertTrue(AdultFilterEngine.isDefaultCommunicationApp("com.whatsapp"))
        assertTrue(AdultFilterEngine.isDefaultCommunicationApp("com.android.dialer"))
        assertTrue(AdultFilterEngine.isDefaultCommunicationApp("org.telegram.messenger"))
        assertFalse(AdultFilterEngine.isDefaultCommunicationApp("com.google.android.youtube"))
    }

    @Test
    fun `universal wake-up qr payload validation, matrix generation, and stage state work offline`() {
        val payload = com.example.alarm.WakeUpQrEngine.UNIVERSAL_QR_PAYLOAD
        assertTrue(com.example.alarm.WakeUpQrEngine.isValidWakeUpQr(payload))
        assertTrue(com.example.alarm.WakeUpQrEngine.isValidWakeUpQr("  $payload  "))
        assertFalse(com.example.alarm.WakeUpQrEngine.isValidWakeUpQr(null))
        assertFalse(com.example.alarm.WakeUpQrEngine.isValidWakeUpQr(""))
        assertFalse(com.example.alarm.WakeUpQrEngine.isValidWakeUpQr("SOME_OTHER_QR_CODE"))

        val matrix = com.example.alarm.WakeUpQrEngine.generateQrBitMatrix()
        assertTrue(matrix.width >= 21)
        assertEquals(matrix.width, matrix.height)

        val idle = com.example.data.local.GuardSettingsState()
        assertFalse(idle.isWakeUpVerificationActive())
        assertTrue(
            idle.copy(pendingWakeUpStage = com.example.data.local.GuardSettingsState.WAKEUP_STAGE_MATH)
                .isWakeUpVerificationActive()
        )
        assertTrue(
            idle.copy(pendingWakeUpStage = com.example.data.local.GuardSettingsState.WAKEUP_STAGE_QR)
                .isWakeUpVerificationActive()
        )
    }

    @Test
    fun `soldier calculates full 1-year schedule offline and differentiates hanafi vs shafi asr`() {
        val hanafi2025 = com.example.soldier.PrayerTimeEngine.calculateAnnualScheduleOffline(
            year = 2025,
            city = "Dhaka",
            country = "Bangladesh",
            countryCode = "BD",
            latitude = 23.8103,
            longitude = 90.4125,
            timezoneId = "Asia/Dhaka",
            methodId = 1,
            madhab = com.example.soldier.PrayerMadhab.HANAFI
        )
        assertEquals(365, hanafi2025.days.size)

        val shafiLeap2024 = com.example.soldier.PrayerTimeEngine.calculateAnnualScheduleOffline(
            year = 2024,
            city = "Dhaka",
            country = "Bangladesh",
            countryCode = "BD",
            latitude = 23.8103,
            longitude = 90.4125,
            timezoneId = "Asia/Dhaka",
            methodId = 1,
            madhab = com.example.soldier.PrayerMadhab.SHAFI
        )
        assertEquals(366, shafiLeap2024.days.size)

        val shafi2025 = com.example.soldier.PrayerTimeEngine.calculateAnnualScheduleOffline(
            year = 2025,
            city = "Dhaka",
            country = "Bangladesh",
            countryCode = "BD",
            latitude = 23.8103,
            longitude = 90.4125,
            timezoneId = "Asia/Dhaka",
            methodId = 1,
            madhab = com.example.soldier.PrayerMadhab.SHAFI
        )
        fun toMin(hhmm: String): Int {
            val parts = hhmm.split(":")
            return parts[0].toInt() * 60 + parts[1].toInt()
        }
        val hanafiAsrMin = toMin(hanafi2025.days.getValue("2025-06-15").asr)
        val shafiAsrMin = toMin(shafi2025.days.getValue("2025-06-15").asr)
        assertTrue(
            "Expected Hanafi Asr ($hanafiAsrMin) strictly later than Shafi Asr ($shafiAsrMin)",
            hanafiAsrMin - shafiAsrMin >= 35
        )
    }

    @Test
    fun `soldier state machine enforces grace, missed lock, prayer-to-prayer recovery, and mid-day activation`() {
        val tz = java.util.TimeZone.getTimeZone("Asia/Dhaka")
        val dayKey = "2026-03-15"
        val prevKey = "2026-03-14"
        val nextKey = "2026-03-16"
        fun day(k: String, m: Int, d: Int) = com.example.soldier.DayPrayerTimes(
            dateKey = k,
            month = m,
            day = d,
            fajr = "05:00",
            sunrise = "06:00",
            dhuhr = "12:00",
            asr = "15:30",
            maghrib = "18:00",
            isha = "19:30",
            midnight = "23:45"
        )
        val schedule = com.example.soldier.AnnualPrayerSchedule(
            year = 2026,
            city = "Dhaka",
            country = "Bangladesh",
            countryCode = "BD",
            latitude = 23.8103,
            longitude = 90.4125,
            timezoneId = "Asia/Dhaka",
            methodId = 1,
            madhab = com.example.soldier.PrayerMadhab.HANAFI,
            source = com.example.soldier.PrayerTimeEngine.SOURCE_OFFLINE_CALC,
            days = mapOf(
                prevKey to day(prevKey, 3, 14),
                dayKey to day(dayKey, 3, 15),
                nextKey to day(nextKey, 3, 16)
            )
        )
        fun at(time: String, k: String = dayKey) =
            com.example.soldier.PrayerTimeEngine.timeToEpochMillis(tz, k, time)

        // 1. Mid-day activation at 07:00 should NOT retroactively punish missed Fajr (ended 06:00)
        val midDayEval = com.example.soldier.PrayerTimeEngine.evaluateSoldierState(
            nowMillis = at("07:05"),
            schedule = schedule,
            soldierEnabled = true,
            soldierActivatedAtMillis = at("07:00"),
            completedDateKey = "",
            completedPrayersRaw = emptySet(),
            prevDateKey = "",
            prevIshaCompleted = false
        )
        assertFalse(midDayEval.isLocked)
        assertEquals(com.example.soldier.SoldierPhase.STANDBY_UNLOCKED, midDayEval.phase)

        // 2. Active from 04:30 -> at 05:30 during Fajr: GRACE_ACTIVE, unlocked
        val activatedEarly = at("04:30")
        val fajrGrace = com.example.soldier.PrayerTimeEngine.evaluateSoldierState(
            nowMillis = at("05:30"),
            schedule = schedule,
            soldierEnabled = true,
            soldierActivatedAtMillis = activatedEarly,
            completedDateKey = "",
            completedPrayersRaw = emptySet(),
            prevDateKey = "",
            prevIshaCompleted = false
        )
        assertFalse(fajrGrace.isLocked)
        assertEquals(com.example.soldier.SoldierPhase.GRACE_ACTIVE, fajrGrace.phase)
        assertEquals(com.example.soldier.PrayerWaqt.FAJR, fajrGrace.targetWaqtToScan)

        // 3. Verified Fajr -> unlocked through Sunrise until Dhuhr
        val fajrVerifiedMorning = com.example.soldier.PrayerTimeEngine.evaluateSoldierState(
            nowMillis = at("09:00"),
            schedule = schedule,
            soldierEnabled = true,
            soldierActivatedAtMillis = activatedEarly,
            completedDateKey = dayKey,
            completedPrayersRaw = setOf(com.example.soldier.PrayerWaqt.FAJR.name),
            prevDateKey = "",
            prevIshaCompleted = false
        )
        assertFalse(fajrVerifiedMorning.isLocked)
        assertEquals(com.example.soldier.SoldierPhase.VERIFIED_UNLOCKED, fajrVerifiedMorning.phase)

        // 4. Missed Fajr -> locked after Sunrise AND stays locked into Dhuhr until Dhuhr QR scanned
        val missedFajrAtDhuhr = com.example.soldier.PrayerTimeEngine.evaluateSoldierState(
            nowMillis = at("12:15"),
            schedule = schedule,
            soldierEnabled = true,
            soldierActivatedAtMillis = activatedEarly,
            completedDateKey = "",
            completedPrayersRaw = emptySet(),
            prevDateKey = "",
            prevIshaCompleted = false
        )
        assertTrue(missedFajrAtDhuhr.isLocked)
        assertEquals(com.example.soldier.SoldierPhase.LOCKED_MISSED, missedFajrAtDhuhr.phase)
        assertEquals(com.example.soldier.PrayerWaqt.FAJR, missedFajrAtDhuhr.missedWaqt)
        assertEquals(com.example.soldier.PrayerWaqt.DHUHR, missedFajrAtDhuhr.targetWaqtToScan)

        // 5. Scanning Dhuhr recovers lock and unlocks until Asr
        val recoveredAtDhuhr = com.example.soldier.PrayerTimeEngine.evaluateSoldierState(
            nowMillis = at("12:30"),
            schedule = schedule,
            soldierEnabled = true,
            soldierActivatedAtMillis = activatedEarly,
            completedDateKey = dayKey,
            completedPrayersRaw = setOf(com.example.soldier.PrayerWaqt.DHUHR.name),
            prevDateKey = "",
            prevIshaCompleted = false
        )
        assertFalse(recoveredAtDhuhr.isLocked)
        assertEquals(com.example.soldier.SoldierPhase.VERIFIED_UNLOCKED, recoveredAtDhuhr.phase)

        // 6. Yesterday Isha missed -> locked before Fajr next morning (02:00)
        val missedPrevIsha = com.example.soldier.PrayerTimeEngine.evaluateSoldierState(
            nowMillis = at("02:00"),
            schedule = schedule,
            soldierEnabled = true,
            soldierActivatedAtMillis = at("18:00", prevKey),
            completedDateKey = "",
            completedPrayersRaw = emptySet(),
            prevDateKey = prevKey,
            prevIshaCompleted = false
        )
        assertTrue(missedPrevIsha.isLocked)
        assertEquals(com.example.soldier.PrayerWaqt.ISHA, missedPrevIsha.missedWaqt)
    }

    @Test
    fun `soldier allowlist keeps only communication, photos, camera open and locks social, youtube, browsers, games`() {
        assertTrue(AdultFilterEngine.isSoldierAllowedPackage("com.whatsapp"))
        assertTrue(AdultFilterEngine.isSoldierAllowedPackage("com.android.dialer"))
        assertTrue(AdultFilterEngine.isSoldierAllowedPackage("com.google.android.apps.photos"))
        assertTrue(AdultFilterEngine.isSoldierAllowedPackage("com.miui.gallery"))
        assertTrue(AdultFilterEngine.isSoldierAllowedPackage("com.android.camera"))
        assertTrue(AdultFilterEngine.isSoldierAllowedPackage("com.google.android.inputmethod.latin"))

        assertFalse(AdultFilterEngine.isSoldierAllowedPackage("com.instagram.android"))
        assertFalse(AdultFilterEngine.isSoldierAllowedPackage("com.facebook.katana"))
        assertFalse(AdultFilterEngine.isSoldierAllowedPackage("com.google.android.youtube"))
        assertFalse(AdultFilterEngine.isSoldierAllowedPackage("com.android.chrome"))
        assertFalse(AdultFilterEngine.isSoldierAllowedPackage("com.mxtech.videoplayer.ad"))
        assertFalse(AdultFilterEngine.isSoldierAllowedPackage("com.supercell.clashofclans"))
    }

    @Test
    fun `soldier prayer qr payload is strictly separated from wake-up qr payload`() {
        val prayerQr = com.example.alarm.WakeUpQrEngine.SOLDIER_PRAYER_QR_PAYLOAD
        val wakeQr = com.example.alarm.WakeUpQrEngine.UNIVERSAL_QR_PAYLOAD
        assertNotEquals(prayerQr, wakeQr)
        assertTrue(com.example.alarm.WakeUpQrEngine.isValidSoldierPrayerQr(prayerQr))
        assertFalse(com.example.alarm.WakeUpQrEngine.isValidSoldierPrayerQr(wakeQr))
        assertFalse(com.example.alarm.WakeUpQrEngine.isValidWakeUpQr(prayerQr))
    }
}
