package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.soldier.PrayerMadhab
import com.example.soldier.PrayerTimeEngine
import com.example.soldier.SoldierPosterPdfGenerator
import com.example.soldier.SoldierScheduleStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.nio.charset.StandardCharsets

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SoldierRobolectricTest {

    @Test
    fun `aladhan annual json parser handles 12 months and strips tz offsets`() {
        val monthsJson = (1..12).joinToString(",") { m ->
            """
            "$m": [
              {
                "timings": {
                  "Fajr": "04:45 (+06)",
                  "Sunrise": "06:02 (+06)",
                  "Dhuhr": "12:05 (+06)",
                  "Asr": "16:22 (+06)",
                  "Maghrib": "18:08 (+06)",
                  "Isha": "19:24 (+06)",
                  "Midnight": "00:05 (+06)"
                },
                "date": {
                  "gregorian": {
                    "day": "01",
                    "year": "2026",
                    "month": { "number": $m }
                  }
                },
                "meta": {
                  "latitude": 23.8103,
                  "longitude": 90.4125,
                  "timezone": "Asia/Dhaka"
                }
              }
            ]
            """.trimIndent()
        }
        val payload = """{"code": 200, "status": "OK", "data": {$monthsJson}}"""
        val parsed = PrayerTimeEngine.parseAlAdhanAnnualJson(
            rawJson = payload,
            expectedYear = 2026,
            city = "Dhaka",
            country = "Bangladesh",
            countryCode = "BD",
            latitude = 23.8103,
            longitude = 90.4125,
            fallbackTimezoneId = "Asia/Dhaka",
            methodId = 1,
            madhab = PrayerMadhab.HANAFI
        )
        assertNotNull(parsed)
        assertEquals(12, parsed!!.days.size)
        assertEquals("04:45", parsed.days.getValue("2026-01-01").fajr)
        assertEquals("16:22", parsed.days.getValue("2026-06-01").asr)
        assertEquals("Asia/Dhaka", parsed.timezoneId)
    }

    @Test
    fun `soldier schedule store persists and restores full 365 day schedule`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val original = PrayerTimeEngine.calculateAnnualScheduleOffline(
            year = 2026,
            city = "Dhaka",
            country = "Bangladesh",
            countryCode = "BD",
            latitude = 23.8103,
            longitude = 90.4125,
            timezoneId = "Asia/Dhaka",
            methodId = 1,
            madhab = PrayerMadhab.HANAFI
        )
        SoldierScheduleStore.save(context, original)
        val restored = SoldierScheduleStore.load(context)
        assertNotNull(restored)
        assertEquals(365, restored!!.days.size)
        assertEquals(PrayerMadhab.HANAFI, restored.madhab)
        assertEquals(original.days["2026-06-15"]?.asr, restored.days["2026-06-15"]?.asr)
    }

    @Test
    fun `soldier prayer qr bitmap and country recommendations work offline`() {
        val bitmap = com.example.alarm.WakeUpQrEngine.generateQrBitmap(
            payload = com.example.alarm.WakeUpQrEngine.SOLDIER_PRAYER_QR_PAYLOAD,
            sizePx = 256
        )
        assertTrue(bitmap.width >= 200)
        assertEquals(bitmap.width, bitmap.height)
        assertEquals("Attar_Prohori_Prayer_QR_Poster.pdf", SoldierPosterPdfGenerator.POSTER_FILE_NAME)
        assertEquals(1, PrayerTimeEngine.recommendedMethodForCountry("BD"))
        assertEquals(PrayerMadhab.HANAFI, PrayerTimeEngine.recommendedMadhabForCountry("BD"))
        assertEquals(4, PrayerTimeEngine.recommendedMethodForCountry("SA"))
        assertEquals(PrayerMadhab.HANBALI, PrayerTimeEngine.recommendedMadhabForCountry("SA"))
    }
}
