package com.example.engine

import java.util.Calendar
import java.util.GregorianCalendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Pure-Kotlin 100% Offline Astronomical & Faith Calendar Engine (2026–2050+).
 * Computes Julian Day, Solar/Lunar ecliptic longitudes, Sunrise/Brahma Muhurta,
 * Hijri Calendar + Islamic observances, Hindu Panchanga Tithi (Ekadashi/Purnima/Amavasya),
 * Buddhist Uposatha lunar observance days, and Christian Lectio Divina / Sabbath schedules.
 */
object OfflineCalendarEngine {

    data class HijriDate(
        val year: Int,
        val month: Int,
        val day: Int,
        val monthName: String,
        val isRamadan: Boolean,
        val isAyyamulBidh: Boolean,
        val specialObservance: String?
    )

    data class HinduPanchanga(
        val tithiNumber: Int, // 1..30
        val paksha: String,   // "Shukla Paksha" or "Krishna Paksha"
        val pakshaDay: Int,   // 1..15
        val tithiName: String,
        val isEkadashi: Boolean,
        val isPurnima: Boolean,
        val isAmavasya: Boolean,
        val brahmaMuhurtaStart: String,
        val brahmaMuhurtaEnd: String,
        val sunriseLabel: String,
        val sunsetLabel: String
    )

    data class BuddhistUposatha(
        val moonPhasePercent: Int,
        val phaseLabel: String,
        val isUposathaDay: Boolean,
        val uposathaType: String?
    )

    data class LectioDivinaStep(
        val stepNumber: Int,
        val latinTitle: String,
        val title: String,
        val instruction: String
    )

    data class DayObservanceSummary(
        val dateKey: String,
        val dayOfWeekName: String,
        val isMondayOrThursday: Boolean,
        val isSunday: Boolean,
        val hijri: HijriDate,
        val hindu: HinduPanchanga,
        val buddhist: BuddhistUposatha
    )

    private val hijriMonths = listOf(
        "Muharram", "Safar", "Rabi' al-Awwal", "Rabi' al-Thani",
        "Jumada al-Ula", "Jumada al-Akhirah", "Rajab", "Sha'ban",
        "Ramadan", "Shawwal", "Dhul Qi'dah", "Dhul Hijjah"
    )

    private val tithiNames = listOf(
        "Pratipada", "Dwitiya", "Tritiya", "Chaturthi", "Panchami",
        "Shashthi", "Saptami", "Ashtami", "Navami", "Dashami",
        "Ekadashi", "Dwadashi", "Trayodashi", "Chaturdashi", "Purnima",
        "Pratipada", "Dwitiya", "Tritiya", "Chaturthi", "Panchami",
        "Shashthi", "Saptami", "Ashtami", "Navami", "Dashami",
        "Ekadashi", "Dwadashi", "Trayodashi", "Chaturdashi", "Amavasya"
    )

    val lectioDivinaSteps: List<LectioDivinaStep> = listOf(
        LectioDivinaStep(
            1, "Lectio", "Read Slowly",
            "Read today's short scripture passage slowly twice, noticing a word or phrase that gently stands out."
        ),
        LectioDivinaStep(
            2, "Meditatio", "Reflect Quietly",
            "Hold that phrase in stillness for 2–3 minutes. Ask: What truth or encouragement speaks to my present day?"
        ),
        LectioDivinaStep(
            3, "Oratio", "Respond in Prayer",
            "Offer an honest, unhurried prayer of gratitude, confession, or strength for self-control."
        ),
        LectioDivinaStep(
            4, "Contemplatio", "Rest in Peace",
            "Set aside busy thoughts and rest quietly in silent attention for 2 minutes before resuming your day."
        )
    )

    fun gregorianToJulianDay(year: Int, month: Int, day: Int, hourUtc: Double = 12.0): Double {
        var y = year
        var m = month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = y / 100
        val b = 2 - a + (a / 4)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + hourUtc / 24.0 + b - 1524.5
    }

    /**
     * Kuwaity/Tabular-Astronomical Hijri date valid cleanly past 2050+.
     */
    fun toHijriDate(year: Int, month: Int, day: Int): HijriDate {
        val jd = floor(gregorianToJulianDay(year, month, day, 12.0) + 0.5).toLong()
        val l0 = jd - 1948440L + 10632L
        val n = (l0 - 1L) / 10631L
        val l1 = l0 - 10631L * n + 354L
        val j = ((10985L - l1) / 5316L) * ((50L * l1) / 17719L) +
            (l1 / 5670L) * ((43L * l1) / 15238L)
        val l2 = l1 - ((30L - j) / 15L) * ((17719L * j) / 50L) -
            (j / 16L) * ((15238L * j) / 43L) + 29L
        val hMonth = ((24L * l2) / 709L).toInt().coerceIn(1, 12)
        val hDay = (l2 - (709L * hMonth) / 24L).toInt().coerceIn(1, 30)
        val hYear = (30L * n + j - 30L).toInt()

        val special = when {
            hMonth == 1 && hDay == 1 -> "Islamic New Year (1 Muharram)"
            hMonth == 1 && hDay == 10 -> "Day of Ashura (10 Muharram)"
            hMonth == 3 && hDay == 12 -> "Rabi' al-Awwal 12"
            hMonth == 7 && hDay == 27 -> "Rajab 27"
            hMonth == 8 && hDay == 15 -> "Mid-Sha'ban (15 Sha'ban)"
            hMonth == 9 && hDay == 1 -> "First Day of Ramadan"
            hMonth == 9 && hDay in 21..30 && hDay % 2 == 1 -> "Odd Night of Last 10 Days (Ramadan)"
            hMonth == 10 && hDay == 1 -> "Eid al-Fitr (1 Shawwal)"
            hMonth == 12 && hDay == 9 -> "Day of Arafah (9 Dhul Hijjah)"
            hMonth == 12 && hDay == 10 -> "Eid al-Adha (10 Dhul Hijjah)"
            hDay in 13..15 -> "Ayyamul Bidh (White Fasting Day)"
            else -> null
        }

        return HijriDate(
            year = hYear,
            month = hMonth,
            day = hDay,
            monthName = hijriMonths[hMonth - 1],
            isRamadan = hMonth == 9,
            isAyyamulBidh = hDay in 13..15,
            specialObservance = special
        )
    }

    /**
     * Solar ecliptic longitude in degrees [0, 360) for Julian Day.
     */
    fun solarLongitudeDeg(jd: Double): Double {
        val n = jd - 2451545.0
        val l = normDeg(280.460 + 0.9856474 * n)
        val g = degToRad(normDeg(357.528 + 0.9856003 * n))
        return normDeg(l + 1.915 * sin(g) + 0.020 * sin(2.0 * g))
    }

    /**
     * Lunar ecliptic longitude in degrees [0, 360) for Julian Day (Meeus truncated theory, ~0.05 deg accuracy 2000–2060).
     */
    fun lunarLongitudeDeg(jd: Double): Double {
        val t = (jd - 2451545.0) / 36525.0
        val lPrime = normDeg(218.3164477 + 481267.88123421 * t)
        val d = degToRad(normDeg(297.8501921 + 445267.1114034 * t))
        val m = degToRad(normDeg(357.5291092 + 35999.0502909 * t))
        val mPrime = degToRad(normDeg(134.9633964 + 477198.8675055 * t))
        val f = degToRad(normDeg(93.2720950 + 483202.0175233 * t))

        val correction = 6.288774 * sin(mPrime) +
            1.274027 * sin(2.0 * d - mPrime) +
            0.658314 * sin(2.0 * d) +
            0.213618 * sin(2.0 * mPrime) -
            0.185116 * sin(m) -
            0.114332 * sin(2.0 * f) +
            0.058793 * sin(2.0 * d - 2.0 * mPrime) +
            0.057066 * sin(2.0 * d - m - mPrime) +
            0.053322 * sin(2.0 * d + mPrime)

        return normDeg(lPrime + correction)
    }

    fun calculateHinduPanchanga(
        year: Int,
        month: Int,
        day: Int,
        latitude: Double = 23.8103,
        longitude: Double = 90.4125,
        timeZone: TimeZone = TimeZone.getDefault()
    ): HinduPanchanga {
        val cal = GregorianCalendar(timeZone, Locale.US).apply {
            set(year, month - 1, day, 6, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val offsetHours = timeZone.getOffset(cal.timeInMillis) / 3_600_000.0
        val sunriseUtHours = 6.0 - offsetHours
        val jdSunrise = gregorianToJulianDay(year, month, day, sunriseUtHours)

        val sunLon = solarLongitudeDeg(jdSunrise)
        val moonLon = lunarLongitudeDeg(jdSunrise)
        val diff = normDeg(moonLon - sunLon)
        val tithiNum = (floor(diff / 12.0).toInt() + 1).coerceIn(1, 30)
        val paksha = if (tithiNum <= 15) "Shukla Paksha" else "Krishna Paksha"
        val pakshaDay = if (tithiNum <= 15) tithiNum else tithiNum - 15
        val tithiName = tithiNames[tithiNum - 1]

        val (sunriseH, sunsetH) = computeSunriseSunsetHours(year, month, day, latitude, longitude, timeZone)
        val brahmaStartH = sunriseH - (96.0 / 60.0)
        val brahmaEndH = sunriseH - (48.0 / 60.0)

        return HinduPanchanga(
            tithiNumber = tithiNum,
            paksha = paksha,
            pakshaDay = pakshaDay,
            tithiName = tithiName,
            isEkadashi = pakshaDay == 11,
            isPurnima = tithiNum == 15,
            isAmavasya = tithiNum == 30,
            brahmaMuhurtaStart = formatHours12(brahmaStartH),
            brahmaMuhurtaEnd = formatHours12(brahmaEndH),
            sunriseLabel = formatHours12(sunriseH),
            sunsetLabel = formatHours12(sunsetH)
        )
    }

    fun calculateBuddhistUposatha(year: Int, month: Int, day: Int): BuddhistUposatha {
        val jd = gregorianToJulianDay(year, month, day, 12.0)
        val diff = normDeg(lunarLongitudeDeg(jd) - solarLongitudeDeg(jd))
        val illum = ((1.0 - cos(degToRad(diff))) * 50.0).roundToInt().coerceIn(0, 100)
        val tithi = (floor(diff / 12.0).toInt() + 1).coerceIn(1, 30)
        val uposathaType = when (tithi) {
            15 -> "Full Moon Uposatha (Purnima)"
            30 -> "New Moon Uposatha (Amavasya)"
            8 -> "Waxing Half-Moon Uposatha"
            23 -> "Waning Half-Moon Uposatha"
            else -> null
        }
        val phaseLabel = when {
            diff < 12.0 || diff >= 348.0 -> "New Moon"
            diff < 84.0 -> "Waxing Crescent"
            diff < 96.0 -> "First Quarter"
            diff < 168.0 -> "Waxing Gibbous"
            diff < 192.0 -> "Full Moon"
            diff < 264.0 -> "Waning Gibbous"
            diff < 276.0 -> "Last Quarter"
            else -> "Waning Crescent"
        }
        return BuddhistUposatha(
            moonPhasePercent = illum,
            phaseLabel = phaseLabel,
            isUposathaDay = uposathaType != null,
            uposathaType = uposathaType
        )
    }

    fun analyzeDate(
        year: Int,
        month: Int,
        day: Int,
        latitude: Double = 23.8103,
        longitude: Double = 90.4125,
        timeZone: TimeZone = TimeZone.getDefault()
    ): DayObservanceSummary {
        val cal = GregorianCalendar(timeZone, Locale.US).apply {
            set(year, month - 1, day, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val dow = cal.get(Calendar.DAY_OF_WEEK)
        val dayName = cal.getDisplayName(Calendar.DAY_OF_WEEK, Calendar.LONG, Locale.ENGLISH) ?: ""
        return DayObservanceSummary(
            dateKey = String.format(Locale.US, "%04d-%02d-%02d", year, month, day),
            dayOfWeekName = dayName,
            isMondayOrThursday = dow == Calendar.MONDAY || dow == Calendar.THURSDAY,
            isSunday = dow == Calendar.SUNDAY,
            hijri = toHijriDate(year, month, day),
            hindu = calculateHinduPanchanga(year, month, day, latitude, longitude, timeZone),
            buddhist = calculateBuddhistUposatha(year, month, day)
        )
    }

    /**
     * Counts calendar days from given date until the next 1 Ramadan (checks up to 370 days ahead).
     */
    fun daysUntilNextRamadan(year: Int, month: Int, day: Int): Int {
        val cal = GregorianCalendar(TimeZone.getTimeZone("UTC"), Locale.US).apply {
            set(year, month - 1, day, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val currentHijri = toHijriDate(year, month, day)
        if (currentHijri.isRamadan) return 0
        for (offset in 1..370) {
            cal.add(Calendar.DAY_OF_MONTH, 1)
            val h = toHijriDate(
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH) + 1,
                cal.get(Calendar.DAY_OF_MONTH)
            )
            if (h.month == 9 && h.day == 1) return offset
        }
        return 354
    }

    /**
     * Returns upcoming key dates across a given year (2026..2050+) for a selected faith.
     */
    fun listKeyDatesForYear(year: Int, latitude: Double = 23.8103, longitude: Double = 90.4125): List<DayObservanceSummary> {
        val clampedYear = year.coerceIn(2020, 2100)
        val cal = GregorianCalendar(TimeZone.getDefault(), Locale.US).apply {
            set(clampedYear, Calendar.JANUARY, 1, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val out = ArrayList<DayObservanceSummary>(64)
        while (cal.get(Calendar.YEAR) == clampedYear) {
            val m = cal.get(Calendar.MONTH) + 1
            val d = cal.get(Calendar.DAY_OF_MONTH)
            val summary = analyzeDate(clampedYear, m, d, latitude, longitude)
            if (summary.hijri.specialObservance != null ||
                summary.hindu.isEkadashi ||
                summary.hindu.isPurnima ||
                summary.hindu.isAmavasya ||
                summary.buddhist.isUposathaDay
            ) {
                out.add(summary)
            }
            cal.add(Calendar.DAY_OF_MONTH, 1)
        }
        return out
    }

    private fun computeSunriseSunsetHours(
        year: Int,
        month: Int,
        day: Int,
        latitude: Double,
        longitude: Double,
        timeZone: TimeZone
    ): Pair<Double, Double> {
        val cal = GregorianCalendar(timeZone, Locale.US).apply {
            set(year, month - 1, day, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val tzHours = timeZone.getOffset(cal.timeInMillis) / 3_600_000.0
        val jd = gregorianToJulianDay(year, month, day, 0.0) - longitude / (15.0 * 24.0)
        val d = jd - 2451545.0
        val g = degToRad(normDeg(357.529 + 0.98560028 * d))
        val q = normDeg(280.459 + 0.98564736 * d)
        val l = degToRad(normDeg(q + 1.915 * sin(g) + 0.020 * sin(2.0 * g)))
        val e = degToRad(23.439 - 0.00000036 * d)
        val decl = asin(sin(e) * sin(l))
        val ra = atan2(cos(e) * sin(l), cos(l)) * 180.0 / PI / 15.0
        val eqTime = q / 15.0 - fixHour(ra)
        val dhuhr = 12.0 + tzHours - longitude / 15.0 - eqTime

        val latRad = degToRad(latitude.coerceIn(-65.0, 65.0))
        val num = -sin(degToRad(0.833)) - sin(latRad) * sin(decl)
        val den = cos(latRad) * cos(decl)
        val ratio = (num / den).coerceIn(-0.999, 0.999)
        val hourAngleDeg = kotlin.math.acos(ratio) * 180.0 / PI
        val delta = hourAngleDeg / 15.0
        return (dhuhr - delta) to (dhuhr + delta)
    }

    private fun formatHours12(hoursRaw: Double): String {
        val norm = ((hoursRaw % 24.0) + 24.0) % 24.0
        val totalMin = (norm * 60.0).roundToInt() % 1440
        val h24 = totalMin / 60
        val m = totalMin % 60
        val amPm = if (h24 < 12) "AM" else "PM"
        val h12 = when {
            h24 == 0 -> 12
            h24 > 12 -> h24 - 12
            else -> h24
        }
        return String.format(Locale.US, "%d:%02d %s", h12, m, amPm)
    }

    private fun fixHour(a: Double): Double = a - 24.0 * floor(a / 24.0)
    private fun normDeg(deg: Double): Double = ((deg % 360.0) + 360.0) % 360.0
    private fun degToRad(deg: Double): Double = deg * PI / 180.0
}
