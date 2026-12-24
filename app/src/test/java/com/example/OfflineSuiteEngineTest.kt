package com.example

import com.example.audio.SoundscapeEngine
import com.example.audio.SoundscapePreset
import com.example.data.local.AppReligion
import com.example.data.local.GuardRepository
import com.example.data.local.HabitItemEntity
import com.example.engine.JournalCryptoEngine
import com.example.engine.LocalDnsPacketParser
import com.example.engine.OfflineCalendarEngine
import com.example.engine.QiblaEngine
import com.example.engine.WellbeingDetoxEngine
import com.example.engine.ZakatMirasEngine
import com.example.protection.FaithContentEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.util.Calendar
import java.util.GregorianCalendar
import java.util.TimeZone

class OfflineSuiteEngineTest {

    @Test
    fun offlineCalendar_worksAcross2026To2050() {
        for (yr in listOf(2026, 2035, 2045, 2050)) {
            val summary = OfflineCalendarEngine.analyzeDate(yr, 3, 15, 23.8103, 90.4125)
            assertTrue("Hijri year must advance for $yr", summary.hijri.year >= 1447)
            assertTrue("Tithi in 1..30 for $yr", summary.hindu.tithiNumber in 1..30)
            assertTrue("Brahma Muhurta non-empty for $yr", summary.hindu.brahmaMuhurtaStart.isNotBlank())
            assertTrue("Moon % 0..100 for $yr", summary.buddhist.moonPhasePercent in 0..100)

            val daysToRamadan = OfflineCalendarEngine.daysUntilNextRamadan(yr, 6, 1)
            assertTrue("Days to Ramadan should be bounded for $yr", daysToRamadan in 0..366)

            val keyDates = OfflineCalendarEngine.listKeyDatesForYear(yr)
            assertTrue("Key dates non-empty in $yr", keyDates.size >= 25)
        }
    }

    @Test
    fun qiblaEngine_computesAccurateBearings() {
        val dhaka = QiblaEngine.getQiblaInfo(23.8103, 90.4125)
        assertTrue("Dhaka bearing ~277.6° but was ${dhaka.bearingDegrees}", dhaka.bearingDegrees in 274.0..281.0)
        assertTrue("Dhaka distance ~5170 km", dhaka.distanceKm in 5000..5400)

        val nyc = QiblaEngine.getQiblaInfo(40.7128, -74.0060)
        assertTrue("NYC bearing ~58.5° but was ${nyc.bearingDegrees}", nyc.bearingDegrees in 55.0..62.0)

        assertTrue(QiblaEngine.isAlignedToQibla(277.5, 280.0))
        assertFalse(QiblaEngine.isAlignedToQibla(277.5, 90.0))
    }

    @Test
    fun zakatAndMirasEngine_computesExpectedShares() {
        val zakat = ZakatMirasEngine.calculateZakat(
            ZakatMirasEngine.ZakatInput(
                cashAndBank = 500_000.0,
                silverPricePerGram = 150.0,
                useSilverNisab = true,
                familyMembersForFitr = 4,
                fitrPerPerson = 115.0
            )
        )
        assertTrue(zakat.isZakatDue)
        assertEquals(12_500.0, zakat.zakatPayable, 0.01)
        assertEquals(460.0, zakat.fitrPayable, 0.01)
        assertEquals(12_960.0, zakat.totalCharitableDue, 0.01)

        // Miras 2:1 Son & Daughter + Wife + Mother
        val miras = ZakatMirasEngine.calculateMiras(
            ZakatMirasEngine.MirasInput(
                netEstateValue = 240_000.0,
                spouseState = ZakatMirasEngine.DeceasedSpouse.HUSBAND_DIED_LEAVE_WIFE,
                motherAlive = true,
                sonsCount = 1,
                daughtersCount = 1
            )
        )
        assertEquals(240_000.0, miras.distributedTotal, 0.5)
        val wife = miras.shares.first { it.heirLabel == "Wife" }
        val son = miras.shares.first { it.heirLabel == "Son" }
        val daughter = miras.shares.first { it.heirLabel == "Daughter" }
        assertEquals(30_000.0, wife.totalAmount, 0.5) // 1/8
        assertEquals(son.totalAmount, daughter.totalAmount * 2.0, 0.5) // 2:1 ratio

        // Awl case: Husband (1/2) + 2 Full Sisters (2/3) => sum 7/6 -> normalized
        val awlMiras = ZakatMirasEngine.calculateMiras(
            ZakatMirasEngine.MirasInput(
                netEstateValue = 700_000.0,
                spouseState = ZakatMirasEngine.DeceasedSpouse.WIFE_DIED_LEAVE_HUSBAND,
                fullSistersCount = 2
            )
        )
        assertTrue(awlMiras.awlApplied)
        assertEquals(700_000.0, awlMiras.distributedTotal, 1.0)
    }

    @Test
    fun localDnsPacketParser_parsesAndBlocksGamblingAndAdult() {
        val rawPkt = buildSyntheticDnsQueryPacket("1xbet.com")
        val parsed = LocalDnsPacketParser.parseIpv4UdpDnsQuery(rawPkt)
        assertTrue("DNS packet should parse", parsed != null)
        assertEquals("1xbet.com", parsed!!.queryDomain)

        assertTrue(
            LocalDnsPacketParser.shouldBlockDomain(
                domain = parsed.queryDomain,
                blockAdult = true,
                blockGambling = true,
                customDomains = emptySet(),
                allowlistMode = false,
                allowedWebsites = emptySet()
            )
        )

        val nxResp = LocalDnsPacketParser.buildNxDomainResponsePacket(parsed)
        assertTrue("NXDOMAIN packet length", nxResp.size >= 40)
        // Check QR=1 & RCODE=3 at DNS header bytes (offset 20+8+2 = 30, 31)
        assertEquals(0x80, nxResp[30].toInt() and 0x80)
        assertEquals(3, nxResp[31].toInt() and 0x0F)

        // Safe domain should NOT be blocked when allowlistMode=false
        assertFalse(
            LocalDnsPacketParser.shouldBlockDomain(
                domain = "wikipedia.org",
                blockAdult = true,
                blockGambling = true,
                customDomains = emptySet(),
                allowlistMode = false,
                allowedWebsites = emptySet()
            )
        )
    }

    @Test
    fun journalCryptoAndKhatam_roundTripEncryptionAndPlan() {
        val secretJson = """{"journals":[{"title":"Evening Audit","body":"Stayed focused","mood":"Calm"}]}"""
        val encrypted = JournalCryptoEngine.encryptBackup(secretJson, "MyPass2026")
        val decrypted = JournalCryptoEngine.decryptBackup(encrypted, "MyPass2026")
        assertEquals(secretJson, decrypted)

        try {
            JournalCryptoEngine.decryptBackup(encrypted, "WrongPass")
            fail("Wrong password must fail GCM tag verification")
        } catch (_: Throwable) {
            // Expected AEADBadTagException
        }

        val plan = JournalCryptoEngine.computeKhatamPlan(pagesRead = 304, targetDays = 30)
        assertEquals(300, plan.remainingPages)
        assertEquals(10.0, plan.pagesPerDay, 0.01)
        assertEquals(2.0, plan.pagesPerPrayer, 0.01)
    }

    @Test
    fun wellbeingDetoxAndSoundscape_evaluatePostureBreathSabbathAndBowl() {
        val upright = WellbeingDetoxEngine.evaluatePosture(0f, 8.8f, 4.2f, 0.3f)
        assertEquals(WellbeingDetoxEngine.PostureStatus.UPRIGHT_HEALTHY, upright.status)

        val lying = WellbeingDetoxEngine.evaluatePosture(0.2f, 0.5f, -9.7f, 0.2f)
        assertEquals(WellbeingDetoxEngine.PostureStatus.LYING_DOWN_WARNING, lying.status)

        val walking = WellbeingDetoxEngine.evaluatePosture(0f, 8.5f, 4.0f, 3.1f)
        assertEquals(WellbeingDetoxEngine.PostureStatus.WALKING_SCROLL_WARNING, walking.status)

        assertEquals(WellbeingDetoxEngine.BreathPhase.INHALE, WellbeingDetoxEngine.evaluateBreathCycle(2).phase)
        assertEquals(WellbeingDetoxEngine.BreathPhase.HOLD, WellbeingDetoxEngine.evaluateBreathCycle(6).phase)
        assertEquals(WellbeingDetoxEngine.BreathPhase.EXHALE, WellbeingDetoxEngine.evaluateBreathCycle(14).phase)
        assertEquals(1, WellbeingDetoxEngine.evaluateBreathCycle(19).completedCycles)

        val sundayCal = GregorianCalendar(TimeZone.getTimeZone("UTC")).apply {
            set(2026, Calendar.MARCH, 15, 10, 0, 0) // March 15 2026 is Sunday
        }
        assertTrue(
            WellbeingDetoxEngine.isWithinSabbathWindow(
                enabled = true,
                targetDayOfWeek = Calendar.SUNDAY,
                startMinute = 8 * 60,
                endMinute = 18 * 60,
                nowMillis = sundayCal.timeInMillis,
                timeZone = TimeZone.getTimeZone("UTC")
            )
        )

        val bowlSamples = SoundscapeEngine.generateSingingBowlStrikeSamples(durationSeconds = 0.5f, volume = 0.8f)
        assertTrue(bowlSamples.isNotEmpty())
        assertTrue("Singing bowl PCM has non-zero energy", bowlSamples.any { it.toInt() != 0 })

        val ambientBowl = SoundscapeEngine.generateSamples(SoundscapePreset.SINGING_BOWL, 512, 0L, 0.6f)
        assertEquals(512, ambientBowl.size)
        assertTrue(ambientBowl.any { it.toInt() != 0 })

        val searchResults = FaithContentEngine.searchOfflineWisdom("gaze", AppReligion.ISLAM)
        assertTrue(searchResults.isNotEmpty())
    }

    @Test
    fun zakatAndMirasEngine_handlesNonFiniteInputsRaddAndLargeEstates() {
        val nanZakat = ZakatMirasEngine.calculateZakat(
            ZakatMirasEngine.ZakatInput(
                cashAndBank = Double.NaN,
                goldGrams = Double.POSITIVE_INFINITY,
                silverGrams = -50.0,
                investmentsAndShares = Double.NEGATIVE_INFINITY,
                immediateLiabilities = Double.NaN,
                goldPricePerGram = Double.NaN,
                silverPricePerGram = Double.NaN,
                fitrPerPerson = Double.NaN
            )
        )
        assertEquals(0.0, nanZakat.grossAssets, 0.0)
        assertEquals(0.0, nanZakat.zakatPayable, 0.0)
        assertEquals(0.0, nanZakat.totalCharitableDue, 0.0)
        assertFalse(nanZakat.isZakatDue)

        val nanMiras = ZakatMirasEngine.calculateMiras(
            ZakatMirasEngine.MirasInput(
                netEstateValue = Double.NaN,
                spouseState = ZakatMirasEngine.DeceasedSpouse.HUSBAND_DIED_LEAVE_WIFE,
                motherAlive = true
            )
        )
        assertEquals(0.0, nanMiras.distributedTotal, 0.0)
        assertTrue(nanMiras.shares.all { it.totalAmount.isFinite() && it.totalAmount == 0.0 })

        // Radd: Wife (1/4 fixed, no Radd) + Mother (1/3 fixed -> 3/4 via Radd) + Large estate > Int.MAX_VALUE
        val largeEstate = 10_000_000_000.0
        val raddMiras = ZakatMirasEngine.calculateMiras(
            ZakatMirasEngine.MirasInput(
                netEstateValue = largeEstate,
                spouseState = ZakatMirasEngine.DeceasedSpouse.HUSBAND_DIED_LEAVE_WIFE,
                motherAlive = true
            )
        )
        assertTrue(raddMiras.raddApplied)
        assertEquals(largeEstate, raddMiras.distributedTotal, 1.0)
        val wife = raddMiras.shares.first { it.heirLabel == "Wife" }
        val mother = raddMiras.shares.first { it.heirLabel == "Mother" }
        assertEquals(2_500_000_000.0, wife.totalAmount, 1.0)
        assertEquals(7_500_000_000.0, mother.totalAmount, 1.0)
    }

    @Test
    fun guardRepository_computeToggledHabit_resetsAfterSkippedDayAndPreservesYesterdayOnUntoggle() {
        val today = "2026-06-10"
        val yesterday = "2026-06-09"

        // Skipped days: previous streak of 8 must reset to 1 rather than becoming 9
        val skippedHabit = HabitItemEntity(
            id = 1,
            name = "Morning Walk",
            streakDays = 8,
            lastCompletedDateKey = "2026-06-01"
        )
        val completedAfterGap = GuardRepository.computeToggledHabit(skippedHabit, today, yesterday)
        assertEquals(1, completedAfterGap.streakDays)
        assertEquals(today, completedAfterGap.lastCompletedDateKey)

        // Consecutive day: 8 -> 9, untoggle reverts to 8 & yesterdayKey, re-toggle restores 9
        val streakHabit = HabitItemEntity(
            id = 2,
            name = "Daily Reading",
            streakDays = 8,
            lastCompletedDateKey = yesterday
        )
        val completedToday = GuardRepository.computeToggledHabit(streakHabit, today, yesterday)
        assertEquals(9, completedToday.streakDays)
        assertEquals(today, completedToday.lastCompletedDateKey)

        val untoggledToday = GuardRepository.computeToggledHabit(completedToday, today, yesterday)
        assertEquals(8, untoggledToday.streakDays)
        assertEquals(yesterday, untoggledToday.lastCompletedDateKey)

        val reToggledToday = GuardRepository.computeToggledHabit(untoggledToday, today, yesterday)
        assertEquals(9, reToggledToday.streakDays)
        assertEquals(today, reToggledToday.lastCompletedDateKey)

        // Single-day habit untoggled drops to 0 and clears date key
        val dayOneCompleted = HabitItemEntity(
            id = 3,
            name = "Breathing Reset",
            streakDays = 1,
            lastCompletedDateKey = today
        )
        val dayOneCleared = GuardRepository.computeToggledHabit(dayOneCompleted, today, yesterday)
        assertEquals(0, dayOneCleared.streakDays)
        assertEquals("", dayOneCleared.lastCompletedDateKey)
    }

    private fun buildSyntheticDnsQueryPacket(domain: String): ByteArray {
        val labels = domain.split('.').flatMap { part ->
            listOf(part.length.toByte()) + part.toByteArray(Charsets.US_ASCII).toList()
        } + listOf(0.toByte())
        val dns = ByteArray(12 + labels.size + 4)
        dns[0] = 0x12; dns[1] = 0x34 // TxID
        dns[2] = 0x01; dns[3] = 0x00 // Standard query RD=1
        dns[4] = 0x00; dns[5] = 0x01 // QDCOUNT = 1
        labels.forEachIndexed { idx, b -> dns[12 + idx] = b }
        val qOff = 12 + labels.size
        dns[qOff] = 0x00; dns[qOff + 1] = 0x01 // Type A
        dns[qOff + 2] = 0x00; dns[qOff + 3] = 0x01 // Class IN

        val udpLen = 8 + dns.size
        val totalLen = 20 + udpLen
        val pkt = ByteArray(totalLen)
        pkt[0] = 0x45.toByte()
        pkt[2] = ((totalLen ushr 8) and 0xFF).toByte()
        pkt[3] = (totalLen and 0xFF).toByte()
        pkt[8] = 64
        pkt[9] = 17 // UDP
        pkt[12] = 10; pkt[13] = 8; pkt[14] = 8; pkt[15] = 1
        pkt[16] = 10; pkt[17] = 8; pkt[18] = 8; pkt[19] = 2
        pkt[20] = 0xD4.toByte(); pkt[21] = 0x31 // src port 54321
        pkt[22] = 0x00; pkt[23] = 53 // dst port 53
        pkt[24] = ((udpLen ushr 8) and 0xFF).toByte()
        pkt[25] = (udpLen and 0xFF).toByte()
        System.arraycopy(dns, 0, pkt, 28, dns.size)
        return pkt
    }
}
