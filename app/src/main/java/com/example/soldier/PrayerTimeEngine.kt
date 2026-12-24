package com.example.soldier

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.GregorianCalendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.tan

enum class PrayerWaqt(
    val displayName: String,
    val banglaName: String,
    val index: Int
) {
    FAJR("Fajr", "ফজর", 0),
    DHUHR("Dhuhr", "যোহর", 1),
    ASR("Asr", "আসর", 2),
    MAGHRIB("Maghrib", "মাগরিব", 3),
    ISHA("Isha", "এশা", 4);

    fun next(): PrayerWaqt = when (this) {
        FAJR -> DHUHR
        DHUHR -> ASR
        ASR -> MAGHRIB
        MAGHRIB -> ISHA
        ISHA -> FAJR
    }
}

enum class PrayerMadhab(
    val displayName: String,
    val banglaName: String,
    val asrSchool: Int,
    val summaryEn: String,
    val summaryBn: String,
    val fixedMethodOverride: Int? = null
) {
    HANAFI(
        displayName = "Hanafi",
        banglaName = "হানাফী",
        asrSchool = 1,
        summaryEn = "Asr at 2x shadow length",
        summaryBn = "আসর ২ গুণ ছায়ায় (হানাফী)"
    ),
    SHAFI(
        displayName = "Shafi'i",
        banglaName = "শাফেয়ী",
        asrSchool = 0,
        summaryEn = "Asr at 1x shadow length",
        summaryBn = "আসর ১ গুণ ছায়ায় (শাফেয়ী)"
    ),
    MALIKI(
        displayName = "Maliki",
        banglaName = "মালেকী",
        asrSchool = 0,
        summaryEn = "Asr at 1x shadow length",
        summaryBn = "আসর ১ গুণ ছায়ায় (মালেকী)"
    ),
    HANBALI(
        displayName = "Hanbali",
        banglaName = "হাম্বলী",
        asrSchool = 0,
        summaryEn = "Asr at 1x shadow length",
        summaryBn = "আসর ১ গুণ ছায়ায় (হাম্বলী)"
    ),
    JAFARI(
        displayName = "Ja'fari",
        banglaName = "জাফরী",
        asrSchool = 0,
        summaryEn = "Shia Ithna-Ashari method",
        summaryBn = "শিয়া ইসনা-আশারী পদ্ধতি",
        fixedMethodOverride = 0
    );

    companion object {
        fun fromName(raw: String?): PrayerMadhab {
            return entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: HANAFI
        }
    }
}

data class CalculationMethodOption(
    val id: Int,
    val shortName: String,
    val fullName: String,
    val fajrAngle: Double,
    val ishaAngle: Double,
    val ishaFixedMinutesAfterMaghrib: Int? = null,
    val maghribAngle: Double? = null
)

data class WorldCityPreset(
    val city: String,
    val country: String,
    val countryCode: String,
    val latitude: Double,
    val longitude: Double,
    val timezoneId: String,
    val recommendedMethodId: Int,
    val recommendedMadhab: PrayerMadhab
)

data class DayPrayerTimes(
    val dateKey: String,
    val month: Int,
    val day: Int,
    val fajr: String,
    val sunrise: String,
    val dhuhr: String,
    val asr: String,
    val maghrib: String,
    val isha: String,
    val midnight: String
)

data class AnnualPrayerSchedule(
    val year: Int,
    val city: String,
    val country: String,
    val countryCode: String,
    val latitude: Double,
    val longitude: Double,
    val timezoneId: String,
    val methodId: Int,
    val madhab: PrayerMadhab,
    val source: String,
    val days: Map<String, DayPrayerTimes>
) {
    fun resolveTimeZone(): TimeZone {
        val tz = TimeZone.getTimeZone(timezoneId.ifBlank { TimeZone.getDefault().id })
        return tz ?: TimeZone.getDefault()
    }
}

enum class SoldierPhase {
    DISABLED,
    STANDBY_UNLOCKED,
    GRACE_ACTIVE,
    VERIFIED_UNLOCKED,
    LOCKED_MISSED
}

data class WaqtStatusItem(
    val waqt: PrayerWaqt,
    val startTimeLabel: String,
    val endTimeLabel: String,
    val startMillis: Long,
    val endMillis: Long,
    val isCompleted: Boolean,
    val isActiveNow: Boolean,
    val isMissed: Boolean
)

data class SoldierEvaluation(
    val phase: SoldierPhase,
    val isLocked: Boolean,
    val activeWaqt: PrayerWaqt?,
    val targetWaqtToScan: PrayerWaqt,
    val scanTargetDateKey: String,
    val missedWaqt: PrayerWaqt?,
    val nextTransitionMillis: Long,
    val nextWaqtName: String,
    val deadlineLabel: String,
    val todayDateKey: String,
    val todayWaqtItems: List<WaqtStatusItem>
)

object PrayerTimeEngine {

    const val SOURCE_ALADHAN_API = "ALADHAN_API_YEAR"
    const val SOURCE_OFFLINE_CALC = "OFFLINE_ASTRONOMICAL_YEAR"

    val calculationMethods: List<CalculationMethodOption> = listOf(
        CalculationMethodOption(1, "Karachi", "Univ. of Islamic Sciences, Karachi", 18.0, 18.0),
        CalculationMethodOption(3, "MWL", "Muslim World League (Global)", 18.0, 17.0),
        CalculationMethodOption(2, "ISNA", "Islamic Society of North America", 15.0, 15.0),
        CalculationMethodOption(4, "Umm Al-Qura", "Umm Al-Qura Univ., Makkah", 18.5, 18.0, ishaFixedMinutesAfterMaghrib = 90),
        CalculationMethodOption(5, "Egyptian", "Egyptian General Authority", 19.5, 17.5),
        CalculationMethodOption(17, "JAKIM", "JAKIM Malaysia", 20.0, 18.0),
        CalculationMethodOption(20, "Kemenag", "Kemenag Indonesia", 20.0, 18.0),
        CalculationMethodOption(11, "MUIS", "MUIS Singapore", 20.0, 18.0),
        CalculationMethodOption(13, "Diyanet", "Diyanet İşleri Başkanlığı, Turkey", 18.0, 17.0),
        CalculationMethodOption(16, "Dubai", "Dubai (UAE)", 18.2, 18.2),
        CalculationMethodOption(8, "Gulf", "Gulf Region", 19.5, 18.0, ishaFixedMinutesAfterMaghrib = 90),
        CalculationMethodOption(9, "Kuwait", "Kuwait", 18.0, 17.5),
        CalculationMethodOption(10, "Qatar", "Qatar", 18.0, 18.0, ishaFixedMinutesAfterMaghrib = 90),
        CalculationMethodOption(12, "UOIF", "Union des Organisations Islamiques (France)", 12.0, 12.0),
        CalculationMethodOption(14, "Russia", "Spiritual Admin. of Muslims of Russia", 16.0, 15.0),
        CalculationMethodOption(21, "Morocco", "Morocco Ministry of Habous", 19.0, 17.0),
        CalculationMethodOption(23, "Jordan", "Ministry of Awqaf, Jordan", 18.0, 18.0),
        CalculationMethodOption(7, "Tehran", "Institute of Geophysics, Tehran", 17.7, 14.0, maghribAngle = 4.5),
        CalculationMethodOption(0, "Ja'fari", "Shia Ithna-Ashari (Leva, Qum)", 16.0, 14.0, maghribAngle = 4.0)
    )

    val worldCities: List<WorldCityPreset> = listOf(
        WorldCityPreset("Dhaka", "Bangladesh", "BD", 23.8103, 90.4125, "Asia/Dhaka", 1, PrayerMadhab.HANAFI),
        WorldCityPreset("Chattogram", "Bangladesh", "BD", 22.3569, 91.7832, "Asia/Dhaka", 1, PrayerMadhab.HANAFI),
        WorldCityPreset("Sylhet", "Bangladesh", "BD", 24.8949, 91.8687, "Asia/Dhaka", 1, PrayerMadhab.HANAFI),
        WorldCityPreset("Rajshahi", "Bangladesh", "BD", 24.3745, 88.6042, "Asia/Dhaka", 1, PrayerMadhab.HANAFI),
        WorldCityPreset("Khulna", "Bangladesh", "BD", 22.8456, 89.5403, "Asia/Dhaka", 1, PrayerMadhab.HANAFI),
        WorldCityPreset("Makkah", "Saudi Arabia", "SA", 21.4225, 39.8262, "Asia/Riyadh", 4, PrayerMadhab.HANBALI),
        WorldCityPreset("Madinah", "Saudi Arabia", "SA", 24.4672, 39.6111, "Asia/Riyadh", 4, PrayerMadhab.HANBALI),
        WorldCityPreset("Riyadh", "Saudi Arabia", "SA", 24.7136, 46.6753, "Asia/Riyadh", 4, PrayerMadhab.HANBALI),
        WorldCityPreset("Dubai", "United Arab Emirates", "AE", 25.2048, 55.2708, "Asia/Dubai", 16, PrayerMadhab.MALIKI),
        WorldCityPreset("Doha", "Qatar", "QA", 25.2854, 51.5310, "Asia/Qatar", 10, PrayerMadhab.HANBALI),
        WorldCityPreset("Kuwait City", "Kuwait", "KW", 29.3759, 47.9774, "Asia/Kuwait", 9, PrayerMadhab.MALIKI),
        WorldCityPreset("Amman", "Jordan", "JO", 31.9454, 35.9284, "Asia/Amman", 23, PrayerMadhab.SHAFI),
        WorldCityPreset("Cairo", "Egypt", "EG", 30.0444, 31.2357, "Africa/Cairo", 5, PrayerMadhab.SHAFI),
        WorldCityPreset("Istanbul", "Turkey", "TR", 41.0082, 28.9784, "Europe/Istanbul", 13, PrayerMadhab.HANAFI),
        WorldCityPreset("Karachi", "Pakistan", "PK", 24.8607, 67.0011, "Asia/Karachi", 1, PrayerMadhab.HANAFI),
        WorldCityPreset("Lahore", "Pakistan", "PK", 31.5204, 74.3587, "Asia/Karachi", 1, PrayerMadhab.HANAFI),
        WorldCityPreset("Kolkata", "India", "IN", 22.5726, 88.3639, "Asia/Kolkata", 1, PrayerMadhab.HANAFI),
        WorldCityPreset("New Delhi", "India", "IN", 28.6139, 77.2090, "Asia/Kolkata", 1, PrayerMadhab.HANAFI),
        WorldCityPreset("Mumbai", "India", "IN", 19.0760, 72.8777, "Asia/Kolkata", 1, PrayerMadhab.HANAFI),
        WorldCityPreset("Kuala Lumpur", "Malaysia", "MY", 3.1390, 101.6869, "Asia/Kuala_Lumpur", 17, PrayerMadhab.SHAFI),
        WorldCityPreset("Jakarta", "Indonesia", "ID", -6.2088, 106.8456, "Asia/Jakarta", 20, PrayerMadhab.SHAFI),
        WorldCityPreset("Singapore", "Singapore", "SG", 1.3521, 103.8198, "Asia/Singapore", 11, PrayerMadhab.SHAFI),
        WorldCityPreset("London", "United Kingdom", "GB", 51.5072, -0.1276, "Europe/London", 3, PrayerMadhab.HANAFI),
        WorldCityPreset("Paris", "France", "FR", 48.8566, 2.3522, "Europe/Paris", 12, PrayerMadhab.MALIKI),
        WorldCityPreset("Berlin", "Germany", "DE", 52.5200, 13.4050, "Europe/Berlin", 3, PrayerMadhab.HANAFI),
        WorldCityPreset("Casablanca", "Morocco", "MA", 33.5731, -7.5898, "Africa/Casablanca", 21, PrayerMadhab.MALIKI),
        WorldCityPreset("New York", "United States", "US", 40.7128, -74.0060, "America/New_York", 2, PrayerMadhab.SHAFI),
        WorldCityPreset("Chicago", "United States", "US", 41.8781, -87.6298, "America/Chicago", 2, PrayerMadhab.SHAFI),
        WorldCityPreset("Toronto", "Canada", "CA", 43.6532, -79.3832, "America/Toronto", 2, PrayerMadhab.HANAFI),
        WorldCityPreset("Sydney", "Australia", "AU", -33.8688, 151.2093, "Australia/Sydney", 3, PrayerMadhab.SHAFI),
        WorldCityPreset("Tokyo", "Japan", "JP", 35.6762, 139.6503, "Asia/Tokyo", 3, PrayerMadhab.SHAFI),
        WorldCityPreset("Moscow", "Russia", "RU", 55.7558, 37.6173, "Europe/Moscow", 14, PrayerMadhab.HANAFI)
    )

    fun methodOptionById(id: Int): CalculationMethodOption {
        return calculationMethods.firstOrNull { it.id == id } ?: calculationMethods.first()
    }

    fun recommendedMethodForCountry(countryCode: String): Int {
        return when (countryCode.trim().uppercase(Locale.US)) {
            "BD", "PK", "IN", "AF", "NP", "LK" -> 1
            "US", "CA" -> 2
            "SA", "YE" -> 4
            "EG", "SD", "LY", "LB", "SY", "IQ", "ZA", "NG", "KE" -> 5
            "IR" -> 7
            "BH", "OM" -> 8
            "KW" -> 9
            "QA" -> 10
            "SG" -> 11
            "FR" -> 12
            "TR" -> 13
            "RU" -> 14
            "AE" -> 16
            "MY", "BN" -> 17
            "ID" -> 20
            "MA" -> 21
            "JO", "PS" -> 23
            else -> 3
        }
    }

    fun recommendedMadhabForCountry(countryCode: String): PrayerMadhab {
        return when (countryCode.trim().uppercase(Locale.US)) {
            "BD", "PK", "IN", "AF", "TR" -> PrayerMadhab.HANAFI
            "SA", "QA" -> PrayerMadhab.HANBALI
            "MA", "DZ", "TN", "AE", "KW", "LY" -> PrayerMadhab.MALIKI
            "IR" -> PrayerMadhab.JAFARI
            else -> PrayerMadhab.SHAFI
        }
    }

    fun effectiveMethodId(baseMethodId: Int, madhab: PrayerMadhab): Int {
        return madhab.fixedMethodOverride ?: baseMethodId
    }

    fun formatDateKey(cal: Calendar): String {
        return String.format(
            Locale.US,
            "%04d-%02d-%02d",
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun currentYear(tz: TimeZone = TimeZone.getDefault()): Int {
        return Calendar.getInstance(tz).get(Calendar.YEAR)
    }

    /**
     * Downloads a full calendar year (all 12 months, 365/366 days) in ONE free HTTPS request
     * from AlAdhan v1 public API (no API key, $0 server cost), with automatic pure-Kotlin
     * astronomical fallback if offline or blocked.
     */
    fun fetchOrCalculateAnnualSchedule(
        year: Int,
        city: String,
        country: String,
        countryCode: String,
        latitude: Double,
        longitude: Double,
        timezoneId: String,
        methodId: Int,
        madhab: PrayerMadhab
    ): AnnualPrayerSchedule {
        val effMethod = effectiveMethodId(methodId, madhab)
        val hasValidCoords = !(abs(latitude) < 0.0001 && abs(longitude) < 0.0001)
        val urlsToTry = buildList {
            if (hasValidCoords) {
                add(
                    "https://api.aladhan.com/v1/calendar/$year" +
                        "?latitude=$latitude&longitude=$longitude&method=$effMethod&school=${madhab.asrSchool}"
                )
            }
            if (city.isNotBlank() && country.isNotBlank()) {
                val encCity = URLEncoder.encode(city.trim(), "UTF-8")
                val encCountry = URLEncoder.encode(country.trim(), "UTF-8")
                add(
                    "https://api.aladhan.com/v1/calendarByCity/$year" +
                        "?city=$encCity&country=$encCountry&method=$effMethod&school=${madhab.asrSchool}"
                )
            }
        }

        for (endpoint in urlsToTry) {
            try {
                val raw = httpGetString(endpoint)
                if (!raw.isNullOrBlank()) {
                    val parsed = parseAlAdhanAnnualJson(
                        rawJson = raw,
                        expectedYear = year,
                        city = city,
                        country = country,
                        countryCode = countryCode,
                        latitude = latitude,
                        longitude = longitude,
                        fallbackTimezoneId = timezoneId,
                        methodId = effMethod,
                        madhab = madhab
                    )
                    if (parsed != null && parsed.days.size >= 360) {
                        return parsed
                    }
                }
            } catch (_: Exception) {
            }
        }

        return calculateAnnualScheduleOffline(
            year = year,
            city = city,
            country = country,
            countryCode = countryCode,
            latitude = latitude,
            longitude = longitude,
            timezoneId = timezoneId,
            methodId = effMethod,
            madhab = madhab
        )
    }

    private fun httpGetString(urlString: String): String? {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = false
                connectTimeout = 10_000
                readTimeout = 20_000
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", "AttarProhori-Android/4.0")
            }
            if (conn.responseCode !in 200..299) return null
            val maxChars = 4_000_000
            BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { reader ->
                val sb = StringBuilder()
                val buf = CharArray(4096)
                var totalRead = 0
                var read = reader.read(buf)
                while (read != -1 && totalRead < maxChars) {
                    val allowed = minOf(read, maxChars - totalRead)
                    sb.append(buf, 0, allowed)
                    totalRead += allowed
                    read = reader.read(buf)
                }
                sb.toString()
            }
        } catch (_: Exception) {
            null
        } finally {
            runCatching { conn?.disconnect() }
        }
    }

    fun parseAlAdhanAnnualJson(
        rawJson: String,
        expectedYear: Int,
        city: String,
        country: String,
        countryCode: String,
        latitude: Double,
        longitude: Double,
        fallbackTimezoneId: String,
        methodId: Int,
        madhab: PrayerMadhab
    ): AnnualPrayerSchedule? {
        return try {
            val root = JSONObject(rawJson)
            if (root.optInt("code", 200) != 200) return null
            val dataObj = root.optJSONObject("data") ?: return null

            val daysMap = LinkedHashMap<String, DayPrayerTimes>(370)
            var resolvedTz = fallbackTimezoneId.ifBlank { TimeZone.getDefault().id }
            var resolvedLat = latitude
            var resolvedLon = longitude

            for (m in 1..12) {
                val monthArr = dataObj.optJSONArray(m.toString()) ?: continue
                for (i in 0 until monthArr.length()) {
                    val dayObj = monthArr.optJSONObject(i) ?: continue
                    val timings = dayObj.optJSONObject("timings") ?: continue
                    val dateObj = dayObj.optJSONObject("date")
                    val greg = dateObj?.optJSONObject("gregorian")
                    val dayNum = greg?.optString("day")?.toIntOrNull() ?: (i + 1)
                    val monthNum = greg?.optJSONObject("month")?.optInt("number", m) ?: m
                    val yearNum = greg?.optString("year")?.toIntOrNull() ?: expectedYear

                    val meta = dayObj.optJSONObject("meta")
                    if (meta != null) {
                        val tz = meta.optString("timezone", "")
                        if (tz.isNotBlank()) resolvedTz = tz
                        val metaLat = meta.optDouble("latitude", Double.NaN)
                        val metaLon = meta.optDouble("longitude", Double.NaN)
                        if (!metaLat.isNaN() && !metaLon.isNaN()) {
                            resolvedLat = metaLat
                            resolvedLon = metaLon
                        }
                    }

                    val dateKey = String.format(Locale.US, "%04d-%02d-%02d", yearNum, monthNum, dayNum)
                    daysMap[dateKey] = DayPrayerTimes(
                        dateKey = dateKey,
                        month = monthNum,
                        day = dayNum,
                        fajr = cleanApiTime(timings.optString("Fajr")),
                        sunrise = cleanApiTime(timings.optString("Sunrise")),
                        dhuhr = cleanApiTime(timings.optString("Dhuhr")),
                        asr = cleanApiTime(timings.optString("Asr")),
                        maghrib = cleanApiTime(timings.optString("Maghrib")),
                        isha = cleanApiTime(timings.optString("Isha")),
                        midnight = cleanApiTime(timings.optString("Midnight"))
                    )
                }
            }

            if (daysMap.isEmpty()) return null
            AnnualPrayerSchedule(
                year = expectedYear,
                city = city.ifBlank { "Selected Location" },
                country = country,
                countryCode = countryCode,
                latitude = resolvedLat,
                longitude = resolvedLon,
                timezoneId = resolvedTz,
                methodId = methodId,
                madhab = madhab,
                source = SOURCE_ALADHAN_API,
                days = daysMap
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun cleanApiTime(raw: String?): String {
        if (raw.isNullOrBlank()) return "00:00"
        val clean = raw.trim().substringBefore(" ")
        val parts = clean.split(":")
        val h = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: 0
        val m = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0
        return String.format(Locale.US, "%02d:%02d", h, m)
    }

    /**
     * Pure-Kotlin 365/366-day solar/astronomical calculator so every day of the full year
     * computes offline in milliseconds with zero network dependence, respecting DST and Madhab.
     */
    fun calculateAnnualScheduleOffline(
        year: Int,
        city: String,
        country: String,
        countryCode: String,
        latitude: Double,
        longitude: Double,
        timezoneId: String,
        methodId: Int,
        madhab: PrayerMadhab
    ): AnnualPrayerSchedule {
        val effMethod = effectiveMethodId(methodId, madhab)
        val tz = TimeZone.getTimeZone(timezoneId.ifBlank { TimeZone.getDefault().id })
        val daysMap = LinkedHashMap<String, DayPrayerTimes>(370)
        val cal = GregorianCalendar(tz, Locale.US)

        for (month in 1..12) {
            cal.set(year, month - 1, 1, 12, 0, 0)
            cal.set(Calendar.MILLISECOND, 0)
            val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
            for (day in 1..daysInMonth) {
                val dayTimes = calculateSingleDayOffline(
                    year = year,
                    month = month,
                    day = day,
                    latitude = latitude,
                    longitude = longitude,
                    timeZone = tz,
                    methodId = effMethod,
                    madhab = madhab
                )
                daysMap[dayTimes.dateKey] = dayTimes
            }
        }

        return AnnualPrayerSchedule(
            year = year,
            city = city.ifBlank { "Custom Location" },
            country = country,
            countryCode = countryCode,
            latitude = latitude,
            longitude = longitude,
            timezoneId = tz.id,
            methodId = effMethod,
            madhab = madhab,
            source = SOURCE_OFFLINE_CALC,
            days = daysMap
        )
    }

    fun calculateSingleDayOffline(
        year: Int,
        month: Int,
        day: Int,
        latitude: Double,
        longitude: Double,
        timeZone: TimeZone,
        methodId: Int,
        madhab: PrayerMadhab
    ): DayPrayerTimes {
        val method = methodOptionById(effectiveMethodId(methodId, madhab))
        val cal = GregorianCalendar(timeZone, Locale.US).apply {
            set(year, month - 1, day, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val tzHours = timeZone.getOffset(cal.timeInMillis) / 3_600_000.0
        val jd = julianDate(year, month, day) - longitude / (15.0 * 24.0)

        val dhuhrHours = midDay(jd, tzHours, longitude)
        val sunriseHours = dhuhrHours - sunAngleTime(jd, latitude, 0.833, ccw = true)
        val sunsetHours = dhuhrHours + sunAngleTime(jd, latitude, 0.833, ccw = false)
        val nightDuration = (sunriseHours + 24.0) - sunsetHours

        var fajrHours = dhuhrHours - sunAngleTime(jd, latitude, method.fajrAngle, ccw = true)
        if (fajrHours.isNaN() || (sunriseHours - fajrHours) > nightDuration * 0.45) {
            fajrHours = sunriseHours - (method.fajrAngle / 60.0) * nightDuration
        }

        val asrShadowFactor = if (madhab == PrayerMadhab.HANAFI) 2.0 else 1.0
        val decl = sunDeclination(jd)
        val asrAltitude = -radToDeg(atan(1.0 / (asrShadowFactor + tan(degToRad(abs(latitude - decl))))))
        val asrHours = dhuhrHours + sunAngleTime(jd, latitude, asrAltitude, ccw = false)

        val maghribHours = if (method.maghribAngle != null) {
            dhuhrHours + sunAngleTime(jd, latitude, method.maghribAngle, ccw = false)
        } else {
            sunsetHours
        }

        var ishaHours = if (method.ishaFixedMinutesAfterMaghrib != null) {
            maghribHours + method.ishaFixedMinutesAfterMaghrib / 60.0
        } else {
            dhuhrHours + sunAngleTime(jd, latitude, method.ishaAngle, ccw = false)
        }
        if (ishaHours.isNaN() || (ishaHours - sunsetHours) > nightDuration * 0.45) {
            ishaHours = sunsetHours + (method.ishaAngle / 60.0) * nightDuration
        }

        val midnightRaw = sunsetHours + nightDuration / 2.0
        val midnightNormalized = ((midnightRaw % 24.0) + 24.0) % 24.0

        val dateKey = String.format(Locale.US, "%04d-%02d-%02d", year, month, day)
        return DayPrayerTimes(
            dateKey = dateKey,
            month = month,
            day = day,
            fajr = hoursToHHmm(fajrHours),
            sunrise = hoursToHHmm(sunriseHours),
            dhuhr = hoursToHHmm(dhuhrHours + 2.0 / 60.0), // +2m transit safety margin
            asr = hoursToHHmm(asrHours),
            maghrib = hoursToHHmm(maghribHours),
            isha = hoursToHHmm(ishaHours),
            midnight = hoursToHHmm(midnightNormalized)
        )
    }

    private fun julianDate(year: Int, month: Int, day: Int): Double {
        var y = year
        var m = month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = floor(y / 100.0)
        val b = 2 - a + floor(a / 4.0)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
    }

    private fun sunPosition(jd: Double): Pair<Double, Double> {
        val d = jd - 2451545.0
        val g = fixAngle(357.529 + 0.98560028 * d)
        val q = fixAngle(280.459 + 0.98564736 * d)
        val l = fixAngle(q + 1.915 * sin(degToRad(g)) + 0.020 * sin(degToRad(2 * g)))
        val e = 23.439 - 0.00000036 * d
        val ra = radToDeg(atan2(cos(degToRad(e)) * sin(degToRad(l)), cos(degToRad(l)))) / 15.0
        val decl = radToDeg(asin(sin(degToRad(e)) * sin(degToRad(l))))
        val eqt = q / 15.0 - fixHour(ra)
        return decl to eqt
    }

    private fun sunDeclination(jd: Double): Double = sunPosition(jd).first

    private fun midDay(jd: Double, tzHours: Double, longitude: Double): Double {
        val eqt = sunPosition(jd).second
        return fixHour(12.0 - eqt) + tzHours - longitude / 15.0
    }

    private fun sunAngleTime(jd: Double, latitude: Double, angle: Double, ccw: Boolean): Double {
        val decl = sunDeclination(jd)
        val num = -sin(degToRad(angle)) - sin(degToRad(latitude)) * sin(degToRad(decl))
        val den = cos(degToRad(latitude)) * cos(degToRad(decl))
        if (abs(den) < 1e-9) return Double.NaN
        val ratio = num / den
        if (ratio !in -1.0..1.0) return Double.NaN
        val t = radToDeg(acos(ratio)) / 15.0
        return if (ccw) t else t
    }

    private fun hoursToHHmm(rawHours: Double): String {
        val normalized = fixHour(rawHours)
        val totalMinutes = floor(normalized * 60.0 + 0.5).toInt() % (24 * 60)
        val h = totalMinutes / 60
        val m = totalMinutes % 60
        return String.format(Locale.US, "%02d:%02d", h, m)
    }

    private fun degToRad(d: Double): Double = d * Math.PI / 180.0
    private fun radToDeg(r: Double): Double = r * 180.0 / Math.PI
    private fun fixAngle(a: Double): Double = a - 360.0 * floor(a / 360.0)
    private fun fixHour(h: Double): Double = h - 24.0 * floor(h / 24.0)

    fun parseDateKeyParts(dateKey: String): Triple<Int, Int, Int>? {
        val parts = dateKey.split("-")
        if (parts.size != 3) return null
        val y = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        val d = parts[2].toIntOrNull() ?: return null
        return Triple(y, m, d)
    }

    fun timeToEpochMillis(timeZone: TimeZone, dateKey: String, hhmm: String, dayOffset: Int = 0): Long {
        val (y, m, d) = parseDateKeyParts(dateKey) ?: return 0L
        val tp = hhmm.split(":")
        val h = tp.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: 0
        val min = tp.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0
        val cal = GregorianCalendar(timeZone, Locale.US).apply {
            set(y, m - 1, d, h, min, 0)
            set(Calendar.MILLISECOND, 0)
            if (dayOffset != 0) add(Calendar.DAY_OF_MONTH, dayOffset)
        }
        return cal.timeInMillis
    }

    fun format12Hour(hhmm: String): String {
        val parts = hhmm.split(":")
        val h24 = parts.getOrNull(0)?.toIntOrNull() ?: return hhmm
        val m = parts.getOrNull(1)?.toIntOrNull() ?: return hhmm
        val amPm = if (h24 < 12) "AM" else "PM"
        val h12 = when {
            h24 == 0 -> 12
            h24 > 12 -> h24 - 12
            else -> h24
        }
        return String.format(Locale.US, "%d:%02d %s", h12, m, amPm)
    }

    fun formatCountdownMs(ms: Long): String {
        val sec = (ms / 1000L).coerceAtLeast(0L)
        val d = sec / 86_400L
        val h = (sec % 86_400L) / 3600L
        val m = (sec % 3600L) / 60L
        val s = sec % 60L
        return if (d > 0L) {
            String.format(Locale.US, "%dd %02d:%02d:%02d", d, h, m, s)
        } else {
            String.format(Locale.US, "%02d:%02d:%02d", h, m, s)
        }
    }

    fun resolveDayTimes(
        schedule: AnnualPrayerSchedule,
        cal: Calendar
    ): DayPrayerTimes {
        val key = formatDateKey(cal)
        schedule.days[key]?.let { return it }
        return calculateSingleDayOffline(
            year = cal.get(Calendar.YEAR),
            month = cal.get(Calendar.MONTH) + 1,
            day = cal.get(Calendar.DAY_OF_MONTH),
            latitude = schedule.latitude,
            longitude = schedule.longitude,
            timeZone = schedule.resolveTimeZone(),
            methodId = schedule.methodId,
            madhab = schedule.madhab
        )
    }

    fun computeIshaEndMillis(
        tz: TimeZone,
        dayTimes: DayPrayerTimes,
        ishaStartMillis: Long,
        nextDayFajrMillis: Long
    ): Long {
        val midHour = dayTimes.midnight.substringBefore(":").toIntOrNull() ?: 0
        val dayOffset = if (midHour < 12) 1 else 0
        val rawMid = timeToEpochMillis(tz, dayTimes.dateKey, dayTimes.midnight, dayOffset)
        val minEnd = ishaStartMillis + 30L * 60_000L
        val maxEnd = (nextDayFajrMillis - 60_000L).coerceAtLeast(minEnd)
        return rawMid.coerceIn(minEnd, maxEnd)
    }

    fun evaluateSoldierState(
        nowMillis: Long,
        schedule: AnnualPrayerSchedule,
        soldierEnabled: Boolean,
        soldierActivatedAtMillis: Long,
        completedDateKey: String,
        completedPrayersRaw: Set<String>,
        prevDateKey: String,
        prevIshaCompleted: Boolean
    ): SoldierEvaluation {
        val tz = schedule.resolveTimeZone()
        val todayCal = Calendar.getInstance(tz).apply { timeInMillis = nowMillis }
        val todayKey = formatDateKey(todayCal)
        val yesterdayCal = Calendar.getInstance(tz).apply {
            timeInMillis = nowMillis
            add(Calendar.DAY_OF_MONTH, -1)
        }
        val yesterdayKey = formatDateKey(yesterdayCal)
        val tomorrowCal = Calendar.getInstance(tz).apply {
            timeInMillis = nowMillis
            add(Calendar.DAY_OF_MONTH, 1)
        }

        val todayTimes = resolveDayTimes(schedule, todayCal)
        val yesterdayTimes = resolveDayTimes(schedule, yesterdayCal)
        val tomorrowTimes = resolveDayTimes(schedule, tomorrowCal)

        val tFajr = timeToEpochMillis(tz, todayKey, todayTimes.fajr)
        val tSunrise = timeToEpochMillis(tz, todayKey, todayTimes.sunrise)
        val tDhuhr = timeToEpochMillis(tz, todayKey, todayTimes.dhuhr)
        val tAsr = timeToEpochMillis(tz, todayKey, todayTimes.asr)
        val tMaghrib = timeToEpochMillis(tz, todayKey, todayTimes.maghrib)
        val tIsha = timeToEpochMillis(tz, todayKey, todayTimes.isha)
        val tomFajr = timeToEpochMillis(tz, tomorrowTimes.dateKey, tomorrowTimes.fajr)
        val tIshaEnd = computeIshaEndMillis(tz, todayTimes, tIsha, tomFajr)

        val yIsha = timeToEpochMillis(tz, yesterdayKey, yesterdayTimes.isha)
        val yIshaEnd = computeIshaEndMillis(tz, yesterdayTimes, yIsha, tFajr)

        val todayCompletedSet: Set<PrayerWaqt> = if (completedDateKey == todayKey) {
            completedPrayersRaw.mapNotNullTo(HashSet()) { name ->
                PrayerWaqt.entries.firstOrNull { it.name == name }
            }
        } else {
            emptySet()
        }

        val yesterdayIshaDone: Boolean = when {
            completedDateKey == yesterdayKey -> PrayerWaqt.ISHA.name in completedPrayersRaw
            prevDateKey == yesterdayKey -> prevIshaCompleted
            else -> false
        }

        data class WindowSpec(
            val waqt: PrayerWaqt,
            val startLabel: String,
            val endLabel: String,
            val startMs: Long,
            val endMs: Long
        )

        val todayWindows = listOf(
            WindowSpec(PrayerWaqt.FAJR, todayTimes.fajr, todayTimes.sunrise, tFajr, tSunrise),
            WindowSpec(PrayerWaqt.DHUHR, todayTimes.dhuhr, todayTimes.asr, tDhuhr, tAsr),
            WindowSpec(PrayerWaqt.ASR, todayTimes.asr, todayTimes.maghrib, tAsr, tMaghrib),
            WindowSpec(PrayerWaqt.MAGHRIB, todayTimes.maghrib, todayTimes.isha, tMaghrib, tIsha),
            WindowSpec(PrayerWaqt.ISHA, todayTimes.isha, todayTimes.midnight, tIsha, tIshaEnd)
        )

        val activeTodayWindow = todayWindows.firstOrNull { nowMillis in it.startMs until it.endMs }
        val activeYesterdayIsha = nowMillis in yIsha until yIshaEnd

        val items = todayWindows.map { w ->
            val isDone = w.waqt in todayCompletedSet
            val isActive = activeTodayWindow?.waqt == w.waqt
            val hasLaterCompletion = todayCompletedSet.any { it.index > w.waqt.index }
            val isMissed = soldierEnabled &&
                w.endMs <= nowMillis &&
                w.endMs > soldierActivatedAtMillis &&
                !isDone &&
                !hasLaterCompletion
            WaqtStatusItem(
                waqt = w.waqt,
                startTimeLabel = format12Hour(w.startLabel),
                endTimeLabel = format12Hour(w.endLabel),
                startMillis = w.startMs,
                endMillis = w.endMs,
                isCompleted = isDone,
                isActiveNow = isActive,
                isMissed = isMissed
            )
        }

        if (!soldierEnabled) {
            val nextWin = todayWindows.firstOrNull { it.startMs > nowMillis }
            return SoldierEvaluation(
                phase = SoldierPhase.DISABLED,
                isLocked = false,
                activeWaqt = activeTodayWindow?.waqt,
                targetWaqtToScan = activeTodayWindow?.waqt ?: nextWin?.waqt ?: PrayerWaqt.FAJR,
                scanTargetDateKey = todayKey,
                missedWaqt = null,
                nextTransitionMillis = activeTodayWindow?.endMs ?: nextWin?.startMs ?: tomFajr,
                nextWaqtName = nextWin?.waqt?.displayName ?: PrayerWaqt.FAJR.displayName,
                deadlineLabel = format12Hour((activeTodayWindow ?: nextWin)?.endLabel ?: tomorrowTimes.fajr),
                todayDateKey = todayKey,
                todayWaqtItems = items
            )
        }

        // Before today's Fajr starts (between 00:00 and today's Fajr)
        if (nowMillis < tFajr) {
            if (activeYesterdayIsha) {
                return if (yesterdayIshaDone) {
                    SoldierEvaluation(
                        phase = SoldierPhase.VERIFIED_UNLOCKED,
                        isLocked = false,
                        activeWaqt = PrayerWaqt.ISHA,
                        targetWaqtToScan = PrayerWaqt.ISHA,
                        scanTargetDateKey = yesterdayKey,
                        missedWaqt = null,
                        nextTransitionMillis = tFajr,
                        nextWaqtName = PrayerWaqt.FAJR.displayName,
                        deadlineLabel = format12Hour(todayTimes.fajr),
                        todayDateKey = todayKey,
                        todayWaqtItems = items
                    )
                } else {
                    SoldierEvaluation(
                        phase = SoldierPhase.GRACE_ACTIVE,
                        isLocked = false,
                        activeWaqt = PrayerWaqt.ISHA,
                        targetWaqtToScan = PrayerWaqt.ISHA,
                        scanTargetDateKey = yesterdayKey,
                        missedWaqt = null,
                        nextTransitionMillis = yIshaEnd,
                        nextWaqtName = "Midnight",
                        deadlineLabel = format12Hour(yesterdayTimes.midnight),
                        todayDateKey = todayKey,
                        todayWaqtItems = items
                    )
                }
            } else {
                val missedYesterdayIsha = yIshaEnd > soldierActivatedAtMillis && !yesterdayIshaDone
                return if (missedYesterdayIsha) {
                    SoldierEvaluation(
                        phase = SoldierPhase.LOCKED_MISSED,
                        isLocked = true,
                        activeWaqt = null,
                        targetWaqtToScan = PrayerWaqt.FAJR,
                        scanTargetDateKey = todayKey,
                        missedWaqt = PrayerWaqt.ISHA,
                        nextTransitionMillis = tFajr,
                        nextWaqtName = PrayerWaqt.FAJR.displayName,
                        deadlineLabel = format12Hour(todayTimes.fajr),
                        todayDateKey = todayKey,
                        todayWaqtItems = items
                    )
                } else {
                    SoldierEvaluation(
                        phase = SoldierPhase.STANDBY_UNLOCKED,
                        isLocked = false,
                        activeWaqt = null,
                        targetWaqtToScan = PrayerWaqt.FAJR,
                        scanTargetDateKey = todayKey,
                        missedWaqt = null,
                        nextTransitionMillis = tFajr,
                        nextWaqtName = PrayerWaqt.FAJR.displayName,
                        deadlineLabel = format12Hour(todayTimes.fajr),
                        todayDateKey = todayKey,
                        todayWaqtItems = items
                    )
                }
            }
        }

        // Find any unrecovered missed prayer from earlier today
        val unrecoveredMissedItem = items.lastOrNull { it.isMissed }

        if (activeTodayWindow != null) {
            val activeWaqt = activeTodayWindow.waqt
            val activeDone = activeWaqt in todayCompletedSet
            val nextStartMs = when (activeWaqt) {
                PrayerWaqt.FAJR -> tDhuhr
                PrayerWaqt.DHUHR -> tAsr
                PrayerWaqt.ASR -> tMaghrib
                PrayerWaqt.MAGHRIB -> tIsha
                PrayerWaqt.ISHA -> tomFajr
            }
            val nextName = activeWaqt.next().displayName

            return when {
                activeDone -> SoldierEvaluation(
                    phase = SoldierPhase.VERIFIED_UNLOCKED,
                    isLocked = false,
                    activeWaqt = activeWaqt,
                    targetWaqtToScan = activeWaqt,
                    scanTargetDateKey = todayKey,
                    missedWaqt = null,
                    nextTransitionMillis = nextStartMs,
                    nextWaqtName = nextName,
                    deadlineLabel = format12Hour(
                        when (activeWaqt) {
                            PrayerWaqt.FAJR -> todayTimes.dhuhr
                            PrayerWaqt.DHUHR -> todayTimes.asr
                            PrayerWaqt.ASR -> todayTimes.maghrib
                            PrayerWaqt.MAGHRIB -> todayTimes.isha
                            PrayerWaqt.ISHA -> tomorrowTimes.fajr
                        }
                    ),
                    todayDateKey = todayKey,
                    todayWaqtItems = items
                )
                unrecoveredMissedItem != null -> SoldierEvaluation(
                    phase = SoldierPhase.LOCKED_MISSED,
                    isLocked = true,
                    activeWaqt = activeWaqt,
                    targetWaqtToScan = activeWaqt,
                    scanTargetDateKey = todayKey,
                    missedWaqt = unrecoveredMissedItem.waqt,
                    nextTransitionMillis = activeTodayWindow.endMs,
                    nextWaqtName = activeWaqt.displayName,
                    deadlineLabel = format12Hour(activeTodayWindow.endLabel),
                    todayDateKey = todayKey,
                    todayWaqtItems = items
                )
                else -> SoldierEvaluation(
                    phase = SoldierPhase.GRACE_ACTIVE,
                    isLocked = false,
                    activeWaqt = activeWaqt,
                    targetWaqtToScan = activeWaqt,
                    scanTargetDateKey = todayKey,
                    missedWaqt = null,
                    nextTransitionMillis = activeTodayWindow.endMs,
                    nextWaqtName = activeWaqt.displayName,
                    deadlineLabel = format12Hour(activeTodayWindow.endLabel),
                    todayDateKey = todayKey,
                    todayWaqtItems = items
                )
            }
        }

        // Between two waqts (e.g., Sunrise -> Dhuhr, or post-Midnight -> tomorrow Fajr)
        val nextUpcomingWindow = todayWindows.firstOrNull { it.startMs > nowMillis }
        val nextStartMs = nextUpcomingWindow?.startMs ?: tomFajr
        val nextWaqt = nextUpcomingWindow?.waqt ?: PrayerWaqt.FAJR
        val nextStartLabel = nextUpcomingWindow?.startLabel ?: tomorrowTimes.fajr

        return if (unrecoveredMissedItem != null) {
            SoldierEvaluation(
                phase = SoldierPhase.LOCKED_MISSED,
                isLocked = true,
                activeWaqt = null,
                targetWaqtToScan = nextWaqt,
                scanTargetDateKey = todayKey,
                missedWaqt = unrecoveredMissedItem.waqt,
                nextTransitionMillis = nextStartMs,
                nextWaqtName = nextWaqt.displayName,
                deadlineLabel = format12Hour(nextStartLabel),
                todayDateKey = todayKey,
                todayWaqtItems = items
            )
        } else {
            val hasCompletedAny = todayCompletedSet.isNotEmpty()
            SoldierEvaluation(
                phase = if (hasCompletedAny) SoldierPhase.VERIFIED_UNLOCKED else SoldierPhase.STANDBY_UNLOCKED,
                isLocked = false,
                activeWaqt = null,
                targetWaqtToScan = nextWaqt,
                scanTargetDateKey = todayKey,
                missedWaqt = null,
                nextTransitionMillis = nextStartMs,
                nextWaqtName = nextWaqt.displayName,
                deadlineLabel = format12Hour(nextStartLabel),
                todayDateKey = todayKey,
                todayWaqtItems = items
            )
        }
    }

    data class CustomSoldierLockEval(
        val isLocked: Boolean,
        val source: String, // "TIMER" or "SCHEDULE" or "NONE"
        val label: String,
        val unlockAtMillis: Long
    )

    /**
     * Evaluates whether a user-configured SOLDIER countdown timer or daily schedule window
     * is currently locking distracting apps. Supports overnight wrap-around windows
     * (e.g. 22:00 -> 05:00) and weekday filters ("1"=Sun .. "7"=Sat matching Calendar.DAY_OF_WEEK).
     */
    fun evaluateCustomSoldierLock(
        nowMillis: Long,
        timerEndMillis: Long,
        timerLabel: String,
        scheduleEnabled: Boolean,
        scheduleStartMinute: Int,
        scheduleEndMinute: Int,
        activeDays: Set<String>,
        timeZone: TimeZone = TimeZone.getDefault()
    ): CustomSoldierLockEval {
        if (timerEndMillis > nowMillis) {
            return CustomSoldierLockEval(
                isLocked = true,
                source = "TIMER",
                label = timerLabel.ifBlank { "SOLDIER Mission Timer" },
                unlockAtMillis = timerEndMillis
            )
        }
        if (scheduleEnabled && scheduleStartMinute != scheduleEndMinute) {
            val cal = Calendar.getInstance(timeZone).apply { timeInMillis = nowMillis }
            val currentMin = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
            val todayDow = cal.get(Calendar.DAY_OF_WEEK).toString()
            val prevDow = (((cal.get(Calendar.DAY_OF_WEEK) - 2) + 7) % 7 + 1).toString()

            val inWindow: Boolean
            val endDayOffset: Int
            if (scheduleStartMinute < scheduleEndMinute) {
                inWindow = todayDow in activeDays &&
                    currentMin >= scheduleStartMinute && currentMin < scheduleEndMinute
                endDayOffset = 0
            } else {
                // Overnight window: e.g. 22:00 -> 05:30
                val inLatePart = todayDow in activeDays && currentMin >= scheduleStartMinute
                val inEarlyPart = prevDow in activeDays && currentMin < scheduleEndMinute
                inWindow = inLatePart || inEarlyPart
                endDayOffset = if (inLatePart) 1 else 0
            }
            if (inWindow) {
                val endCal = Calendar.getInstance(timeZone).apply {
                    timeInMillis = nowMillis
                    add(Calendar.DAY_OF_MONTH, endDayOffset)
                    set(Calendar.HOUR_OF_DAY, scheduleEndMinute / 60)
                    set(Calendar.MINUTE, scheduleEndMinute % 60)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                return CustomSoldierLockEval(
                    isLocked = true,
                    source = "SCHEDULE",
                    label = "SOLDIER Daily Window",
                    unlockAtMillis = endCal.timeInMillis.coerceAtLeast(nowMillis + 60_000L)
                )
            }
        }
        return CustomSoldierLockEval(
            isLocked = false,
            source = "NONE",
            label = "",
            unlockAtMillis = 0L
        )
    }

    const val MIN_STRICT_DAYS = 1
    const val MAX_STRICT_DAYS = 365
    private const val DAY_MS = 86_400_000L

    val SOLDIER_STRICT_PRESET_DAYS: List<Int> = listOf(1, 3, 7, 14, 21, 30, 60, 90, 120, 180, 270, 365)

    fun describeStrictDuration(days: Int): String {
        val safe = days.coerceIn(MIN_STRICT_DAYS, MAX_STRICT_DAYS)
        return when (safe) {
            1 -> "1 Day"
            7 -> "7 Days • 1 Week"
            14 -> "14 Days • 2 Weeks"
            21 -> "21 Days • 3 Weeks"
            30 -> "30 Days • 1 Month"
            60 -> "60 Days • 2 Months"
            90 -> "90 Days • 3 Months"
            120 -> "120 Days • 4 Months"
            180 -> "180 Days • 6 Months"
            270 -> "270 Days • 9 Months"
            365 -> "365 Days • 1 Full Year"
            else -> "$safe Days"
        }
    }

    /**
     * Computes a monotonic SOLDIER Strict Mode unlock timestamp (1..365 days).
     * If a lock is already active in the future, it can only be extended, never shortened.
     */
    fun computeStrictUnlockAtMillis(
        nowMillis: Long,
        existingUnlockAtMillis: Long,
        durationDays: Int
    ): Long {
        val safeDays = durationDays.coerceIn(MIN_STRICT_DAYS, MAX_STRICT_DAYS)
        val candidate = nowMillis + safeDays * DAY_MS
        return if (existingUnlockAtMillis > nowMillis) {
            maxOf(existingUnlockAtMillis, candidate)
        } else {
            candidate
        }
    }
}

/**
 * Compact file-based store for the full 1-year (365/366-day) prayer schedule so
 * Preferences DataStore stays fast and lightweight while the entire year stays offline.
 */
object SoldierScheduleStore {
    private const val FILE_NAME = "soldier_annual_schedule.json"

    fun save(context: Context, schedule: AnnualPrayerSchedule) {
        try {
            val root = JSONObject().apply {
                put("year", schedule.year)
                put("city", schedule.city)
                put("country", schedule.country)
                put("countryCode", schedule.countryCode)
                put("latitude", schedule.latitude)
                put("longitude", schedule.longitude)
                put("timezoneId", schedule.timezoneId)
                put("methodId", schedule.methodId)
                put("madhab", schedule.madhab.name)
                put("source", schedule.source)
                val arr = JSONArray()
                schedule.days.values.forEach { d ->
                    arr.put(
                        JSONObject().apply {
                            put("k", d.dateKey)
                            put("m", d.month)
                            put("d", d.day)
                            put("f", d.fajr)
                            put("sr", d.sunrise)
                            put("dh", d.dhuhr)
                            put("as", d.asr)
                            put("mg", d.maghrib)
                            put("is", d.isha)
                            put("mn", d.midnight)
                        }
                    )
                }
                put("days", arr)
            }
            File(context.filesDir, FILE_NAME).writeText(root.toString())
        } catch (_: Exception) {
        }
    }

    fun load(context: Context): AnnualPrayerSchedule? {
        return try {
            val file = File(context.filesDir, FILE_NAME)
            if (!file.exists()) return null
            val root = JSONObject(file.readText())
            val arr = root.optJSONArray("days") ?: return null
            val daysMap = LinkedHashMap<String, DayPrayerTimes>(arr.length())
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val key = o.optString("k")
                if (key.isBlank()) continue
                daysMap[key] = DayPrayerTimes(
                    dateKey = key,
                    month = o.optInt("m", 1),
                    day = o.optInt("d", 1),
                    fajr = o.optString("f", "05:00"),
                    sunrise = o.optString("sr", "06:15"),
                    dhuhr = o.optString("dh", "12:00"),
                    asr = o.optString("as", "15:30"),
                    maghrib = o.optString("mg", "17:45"),
                    isha = o.optString("is", "19:00"),
                    midnight = o.optString("mn", "23:45")
                )
            }
            if (daysMap.isEmpty()) return null
            AnnualPrayerSchedule(
                year = root.optInt("year", PrayerTimeEngine.currentYear()),
                city = root.optString("city", "Dhaka"),
                country = root.optString("country", "Bangladesh"),
                countryCode = root.optString("countryCode", "BD"),
                latitude = root.optDouble("latitude", 23.8103),
                longitude = root.optDouble("longitude", 90.4125),
                timezoneId = root.optString("timezoneId", TimeZone.getDefault().id),
                methodId = root.optInt("methodId", 1),
                madhab = PrayerMadhab.fromName(root.optString("madhab", PrayerMadhab.HANAFI.name)),
                source = root.optString("source", PrayerTimeEngine.SOURCE_OFFLINE_CALC),
                days = daysMap
            )
        } catch (_: Exception) {
            null
        }
    }
}
