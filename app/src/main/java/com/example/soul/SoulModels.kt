package com.example.soul

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.net.URI
import java.net.URLEncoder

enum class SoulDomain(
    val code: String,
    val titleEn: String,
    val titleBn: String,
    val subtitleEn: String,
    val subtitleBn: String,
    val shortEn: String,
    val shortBn: String
) {
    FAILURE_COMEBACK(
        code = "FAILURE_COMEBACK",
        titleEn = "Failure & Comeback",
        titleBn = "ব্যর্থতা ও ঘুরে দাঁড়ানো",
        subtitleEn = "Rebuild after exam, career, or personal setbacks with structured resilience steps.",
        subtitleBn = "পরীক্ষা, কর্মজীবন বা ব্যক্তিগত ব্যর্থতার পর নতুন করে ঘুরে দাঁড়ানোর বাস্তবমুখী প্রশিক্ষণ।",
        shortEn = "Comeback",
        shortBn = "ঘুরে দাঁড়ানো"
    ),
    EMOTIONAL_RELATIONSHIP(
        code = "EMOTIONAL_RELATIONSHIP",
        titleEn = "Emotional & Relationship Recovery",
        titleBn = "মানসিক কষ্ট ও সম্পর্ক পুনর্গঠন",
        subtitleEn = "Navigate heartbreak, loneliness, family tension, and emotional balance privately.",
        subtitleBn = "ভালোবাসায় বিচ্ছেদ, একাকিত্ব, পারিবারিক অশান্তি ও আবেগ নিয়ন্ত্রণে গোপনীয় সহায়তা।",
        shortEn = "Emotional",
        shortBn = "আবেগ ও সম্পর্ক"
    ),
    DEPRESSION_PURPOSE(
        code = "DEPRESSION_PURPOSE",
        titleEn = "Depression, Hopelessness & Purpose",
        titleBn = "হতাশা, আশা ও জীবনের লক্ষ্য",
        subtitleEn = "Guided support and safe referral pathways to licensed mental health professionals.",
        subtitleBn = "হতাশা ও উদ্দেশ্যহীনতা কাটাতে সহায়তা এবং প্রয়োজনে পেশাদার চিকিৎসকের কাছে নিরাপদ সংযোগ।",
        shortEn = "Hope & Care",
        shortBn = "হতাশা ও আশা"
    ),
    ADDICTION_RECOVERY(
        code = "ADDICTION_RECOVERY",
        titleEn = "Pornography & Habit Recovery",
        titleBn = "পর্নোগ্রাফি ও আসক্তি মুক্তি",
        subtitleEn = "Privacy-first habit rewiring, trigger plans, and steady accountability.",
        subtitleBn = "গোপনীয়তা বজায় রেখে পর্নোগ্রাফি ও ক্ষতিকর ডিজিটাল অভ্যাস থেকে মুক্তির ধাপে ধাপে কৌশল।",
        shortEn = "Recovery",
        shortBn = "আসক্তি মুক্তি"
    ),
    SPIRITUAL_MORAL(
        code = "SPIRITUAL_MORAL",
        titleEn = "Spiritual & Moral Development",
        titleBn = "আত্মশুদ্ধি ও নৈতিক চরিত্র",
        subtitleEn = "Character building, self-control, patience, responsibility, and Islamic values.",
        subtitleBn = "আত্মশুদ্ধি, ধৈর্য, দায়িত্ববোধ ও ইসলামী মূল্যবোধভিত্তিক জীবন পরিচালনার শিক্ষা।",
        shortEn = "Spiritual",
        shortBn = "আত্মশুদ্ধি"
    ),
    FINANCIAL_HALAL(
        code = "FINANCIAL_HALAL",
        titleEn = "Financial Struggles & Halal Income",
        titleBn = "আর্থিক সংকট ও হালাল আয়",
        subtitleEn = "Practical skill roadmaps, job readiness, ethical entrepreneurship, and debt recovery.",
        subtitleBn = "দক্ষতা উন্নয়ন, কর্মসংস্থানের প্রস্তুতি, উদ্যোক্তা শিক্ষা ও হালাল উপায়ে জীবিকা নির্বাহের দিকনির্দেশনা।",
        shortEn = "Halal Income",
        shortBn = "হালাল আয়"
    ),
    PERSONAL_GROWTH(
        code = "PERSONAL_GROWTH",
        titleEn = "Personal Growth & Life Purpose",
        titleBn = "ব্যক্তিত্ব উন্নয়ন ও জীবনের উদ্দেশ্য",
        subtitleEn = "Confidence, time discipline, healthy routines, and clear personal direction.",
        subtitleBn = "আত্মবিশ্বাস বৃদ্ধি, সময় ব্যবস্থাপনা, ইতিবাচক অভ্যাস ও সুস্পষ্ট জীবন পরিকল্পনা।",
        shortEn = "Growth",
        shortBn = "আত্মউন্নয়ন"
    );

    fun title(isBangla: Boolean): String = if (isBangla) titleBn else titleEn
    fun subtitle(isBangla: Boolean): String = if (isBangla) subtitleBn else subtitleEn
    fun shortLabel(isBangla: Boolean): String = if (isBangla) shortBn else shortEn

    companion object {
        fun fromCode(raw: String?): SoulDomain {
            return entries.firstOrNull { it.code.equals(raw?.trim(), ignoreCase = true) }
                ?: PERSONAL_GROWTH
        }
    }
}

enum class ScholarStatus(val code: String, val labelEn: String, val labelBn: String) {
    PENDING("PENDING", "Pending Review", "যাচাই অপেক্ষমাণ"),
    VERIFIED("VERIFIED", "Verified", "যাচাইকৃত"),
    SUSPENDED("SUSPENDED", "Suspended", "স্থগিত");

    companion object {
        fun fromCode(raw: String?): ScholarStatus =
            entries.firstOrNull { it.code.equals(raw?.trim(), ignoreCase = true) } ?: PENDING
    }
}

enum class ConsultationMode(val code: String, val labelEn: String, val labelBn: String) {
    ONLINE("ONLINE", "Online Session", "অনলাইন পরামর্শ"),
    PHONE("PHONE", "Phone Call", "ফোনে আলোচনা"),
    IN_PERSON("IN_PERSON", "In-Person Visit", "সরাসরি সাক্ষাৎ");

    fun label(isBangla: Boolean): String = if (isBangla) labelBn else labelEn

    companion object {
        fun fromCode(raw: String?): ConsultationMode =
            entries.firstOrNull { it.code.equals(raw?.trim(), ignoreCase = true) } ?: ONLINE
    }
}

enum class RequestUrgency(val code: String, val labelEn: String, val labelBn: String) {
    NORMAL("NORMAL", "Standard", "সাধারণ"),
    HIGH("HIGH", "Priority", "গুরুত্বপূর্ণ"),
    CRISIS_REFERRAL("CRISIS_REFERRAL", "Urgent / Professional Referral", "জরুরি / পেশাদার সহায়তা");

    fun label(isBangla: Boolean): String = if (isBangla) labelBn else labelEn

    companion object {
        fun fromCode(raw: String?): RequestUrgency =
            entries.firstOrNull { it.code.equals(raw?.trim(), ignoreCase = true) } ?: NORMAL
    }
}

enum class RequestStatus(val code: String, val labelEn: String, val labelBn: String) {
    OPEN("OPEN", "Open", "খোলা"),
    ASSIGNED("ASSIGNED", "Scholar Assigned", "পরামর্শদাতা নির্ধারিত"),
    SCHEDULED("SCHEDULED", "Scheduled", "সময় নির্ধারিত"),
    COMPLETED("COMPLETED", "Completed", "সম্পন্ন"),
    CLOSED("CLOSED", "Closed", "বন্ধ");

    fun label(isBangla: Boolean): String = if (isBangla) labelBn else labelEn

    companion object {
        fun fromCode(raw: String?): RequestStatus =
            entries.firstOrNull { it.code.equals(raw?.trim(), ignoreCase = true) } ?: OPEN
    }
}

enum class LiveClassStatus(val code: String, val labelEn: String, val labelBn: String) {
    UPCOMING("UPCOMING", "Upcoming", "আসন্ন"),
    LIVE("LIVE", "LIVE NOW", "এখন লাইভ"),
    ENDED("ENDED", "Replay Ready", "সম্পন্ন / রিপ্লে"),
    CANCELLED("CANCELLED", "Cancelled", "বাতিল");

    fun label(isBangla: Boolean): String = if (isBangla) labelBn else labelEn

    companion object {
        fun fromCode(raw: String?): LiveClassStatus =
            entries.firstOrNull { it.code.equals(raw?.trim(), ignoreCase = true) } ?: UPCOMING
    }
}

@Keep
@IgnoreExtraProperties
data class SoulLesson(
    val lessonId: String = "",
    val titleEn: String = "",
    val titleBn: String = "",
    val summaryEn: String = "",
    val summaryBn: String = "",
    val practiceEn: String = "",
    val practiceBn: String = "",
    val youtubeUrl: String = "",
    val minutes: Int = 10
) {
    fun title(isBangla: Boolean): String = if (isBangla) titleBn.ifBlank { titleEn } else titleEn.ifBlank { titleBn }
    fun summary(isBangla: Boolean): String = if (isBangla) summaryBn.ifBlank { summaryEn } else summaryEn.ifBlank { summaryBn }
    fun practice(isBangla: Boolean): String = if (isBangla) practiceBn.ifBlank { practiceEn } else practiceEn.ifBlank { practiceBn }
    fun youtubeVideoId(): String? = SoulMediaUtils.extractYouTubeVideoId(youtubeUrl)

    fun toMap(): Map<String, Any> = mapOf(
        "lessonId" to lessonId.ifBlank { "l1" },
        "titleEn" to titleEn.trim().take(120),
        "titleBn" to titleBn.trim().take(160),
        "summaryEn" to summaryEn.trim().take(400),
        "summaryBn" to summaryBn.trim().take(500),
        "practiceEn" to practiceEn.trim().take(300),
        "practiceBn" to practiceBn.trim().take(400),
        "youtubeUrl" to youtubeUrl.trim().take(300),
        "minutes" to minutes.coerceIn(1, 180)
    )
}

@Keep
@IgnoreExtraProperties
data class SoulCourseDoc(
    @DocumentId val id: String = "",
    val courseId: String = "",
    val domain: String = SoulDomain.PERSONAL_GROWTH.code,
    val titleEn: String = "",
    val titleBn: String = "",
    val summaryEn: String = "",
    val summaryBn: String = "",
    val level: String = "FOUNDATION",
    val estimatedMinutes: Int = 40,
    val youtubeUrl: String = "",
    val lessons: List<Map<String, Any>> = emptyList(),
    val active: Boolean = true,
    val createdByUid: String = "system",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedCourseId(): String = courseId.ifBlank { id }
    fun resolvedDomain(): SoulDomain = SoulDomain.fromCode(domain)
    fun title(isBangla: Boolean): String = if (isBangla) titleBn.ifBlank { titleEn } else titleEn.ifBlank { titleBn }
    fun summary(isBangla: Boolean): String = if (isBangla) summaryBn.ifBlank { summaryEn } else summaryEn.ifBlank { summaryBn }
    fun youtubeVideoId(): String? = SoulMediaUtils.extractYouTubeVideoId(youtubeUrl)

    fun parsedLessons(): List<SoulLesson> {
        return lessons.mapIndexedNotNull { idx, raw ->
            val tEn = (raw["titleEn"] as? String).orEmpty().trim()
            val tBn = (raw["titleBn"] as? String).orEmpty().trim()
            if (tEn.isBlank() && tBn.isBlank()) return@mapIndexedNotNull null
            SoulLesson(
                lessonId = (raw["lessonId"] as? String).orEmpty().ifBlank { "l_${idx + 1}" },
                titleEn = tEn,
                titleBn = tBn,
                summaryEn = (raw["summaryEn"] as? String).orEmpty(),
                summaryBn = (raw["summaryBn"] as? String).orEmpty(),
                practiceEn = (raw["practiceEn"] as? String).orEmpty(),
                practiceBn = (raw["practiceBn"] as? String).orEmpty(),
                youtubeUrl = (raw["youtubeUrl"] as? String).orEmpty(),
                minutes = ((raw["minutes"] as? Number)?.toInt() ?: 10).coerceIn(1, 180)
            )
        }
    }
}

@Keep
@IgnoreExtraProperties
data class SoulLiveClassDoc(
    @DocumentId val id: String = "",
    val classId: String = "",
    val domain: String = SoulDomain.SPIRITUAL_MORAL.code,
    val titleEn: String = "",
    val titleBn: String = "",
    val descriptionEn: String = "",
    val descriptionBn: String = "",
    val instructorName: String = "",
    val scholarId: String = "",
    val scheduledAtMillis: Long = 0L,
    val durationMinutes: Int = 60,
    val status: String = LiveClassStatus.UPCOMING.code,
    val joinUrl: String = "",
    val replayYoutubeUrl: String = "",
    val active: Boolean = true,
    val createdByUid: String = "system",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedClassId(): String = classId.ifBlank { id }
    fun resolvedDomain(): SoulDomain = SoulDomain.fromCode(domain)
    fun resolvedStatus(): LiveClassStatus = LiveClassStatus.fromCode(status)
    fun title(isBangla: Boolean): String = if (isBangla) titleBn.ifBlank { titleEn } else titleEn.ifBlank { titleBn }
    fun description(isBangla: Boolean): String = if (isBangla) descriptionBn.ifBlank { descriptionEn } else descriptionEn.ifBlank { descriptionBn }
    fun replayVideoId(): String? = SoulMediaUtils.extractYouTubeVideoId(replayYoutubeUrl)
    fun joinVideoId(): String? = SoulMediaUtils.extractYouTubeVideoId(joinUrl)
}

@Keep
@IgnoreExtraProperties
data class SoulScholarDoc(
    @DocumentId val id: String = "",
    val scholarId: String = "",
    val name: String = "",
    val title: String = "Islamic Scholar & Counselor",
    val credentials: String = "",
    val bio: String = "",
    val countryCode: String = "BD",
    val countryName: String = "Bangladesh",
    val division: String = "",
    val district: String = "",
    val upazila: String = "",
    val unionName: String = "",
    val address: String = "",
    val phoneNumber: String = "",
    val whatsappNumber: String = "",
    val publicContactConsent: Boolean = false,
    val languages: List<String> = listOf("bn", "en"),
    val domains: List<String> = listOf(SoulDomain.SPIRITUAL_MORAL.code),
    val consultationModes: List<String> = listOf(ConsultationMode.ONLINE.code),
    val availability: String = "",
    val contactHint: String = "",
    val status: String = ScholarStatus.PENDING.code,
    val active: Boolean = false,
    val submittedByUid: String = "",
    val verifiedByUid: String = "",
    val assignedUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedScholarId(): String = scholarId.ifBlank { id }
    fun resolvedStatus(): ScholarStatus = ScholarStatus.fromCode(status)

    fun effectiveWhatsApp(): String = whatsappNumber.trim().ifBlank { phoneNumber.trim() }

    fun canShowDirectContact(): Boolean =
        publicContactConsent && (phoneNumber.isNotBlank() || whatsappNumber.isNotBlank())

    fun locationLabel(): String {
        val parts = listOf(unionName, upazila, district, division, countryName)
            .map { it.trim() }
            .filter { it.isNotBlank() }
        return if (parts.isEmpty()) countryName else parts.joinToString(", ")
    }

    fun fullAddressLabel(): String {
        val base = locationLabel()
        return if (address.isNotBlank()) "${address.trim()} • $base" else base
    }
}

@Keep
@IgnoreExtraProperties
data class SoulSupportRequestDoc(
    @DocumentId val id: String = "",
    val requestId: String = "",
    val userId: String = "",
    val userDisplayName: String = "Anonymous",
    val useAnonymousAlias: Boolean = true,
    val domain: String = SoulDomain.PERSONAL_GROWTH.code,
    val scholarId: String = "",
    val scholarName: String = "",
    val assignedScholarUid: String = "",
    val unionLocationSummary: String = "",
    val preferredMode: String = ConsultationMode.ONLINE.code,
    val preferredTime: String = "",
    val message: String = "",
    val consentToShare: Boolean = false,
    val urgencyLevel: String = RequestUrgency.NORMAL.code,
    val status: String = RequestStatus.OPEN.code,
    val adminOrScholarReply: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedRequestId(): String = requestId.ifBlank { id }
    fun resolvedDomain(): SoulDomain = SoulDomain.fromCode(domain)
    fun resolvedMode(): ConsultationMode = ConsultationMode.fromCode(preferredMode)
    fun resolvedUrgency(): RequestUrgency = RequestUrgency.fromCode(urgencyLevel)
    fun resolvedStatus(): RequestStatus = RequestStatus.fromCode(status)
}

@Keep
@IgnoreExtraProperties
data class SoulSupportMessageDoc(
    @DocumentId val id: String = "",
    val messageId: String = "",
    val senderUid: String = "",
    val senderRole: String = "USER",
    val senderLabel: String = "",
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun resolvedMessageId(): String = messageId.ifBlank { id }
}

@Keep
@IgnoreExtraProperties
data class SoulCourseProgressDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val courseId: String = "",
    val completedLessonIds: List<String> = emptyList(),
    val reflectionNote: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class SoulValidationResult(
    val isValid: Boolean,
    val errorMessage: String? = null
)

object SoulMediaUtils {
    private val YT_ID_REGEX = Regex("^[a-zA-Z0-9_-]{11}$")

    fun isValidHttpsUrl(raw: String): Boolean {
        val trimmed = raw.trim()
        if (trimmed.isEmpty() || !trimmed.startsWith("https://", ignoreCase = true)) return false
        return runCatching {
            val uri = URI(trimmed)
            val host = uri.host.orEmpty()
            uri.scheme.equals("https", true) && host.contains('.') && host.length >= 4
        }.getOrDefault(false)
    }

    fun extractYouTubeVideoId(rawUrl: String?): String? {
        val input = rawUrl?.trim().orEmpty()
        if (input.isEmpty()) return null
        if (YT_ID_REGEX.matches(input)) return input
        val normalized = if (input.startsWith("http://", true) || input.startsWith("https://", true)) input else "https://$input"
        return runCatching {
            val uri = URI(normalized)
            val host = uri.host?.lowercase().orEmpty().removePrefix("www.").removePrefix("m.")
            val path = uri.path.orEmpty()
            val candidate: String? = when {
                host == "youtu.be" -> path.trim('/').substringBefore('/')
                host.endsWith("youtube.com") || host.endsWith("youtube-nocookie.com") -> {
                    when {
                        path.startsWith("/watch") -> {
                            uri.rawQuery?.split('&')
                                ?.firstOrNull { it.startsWith("v=") }
                                ?.substringAfter("v=")
                                ?.substringBefore('&')
                        }
                        path.startsWith("/shorts/") -> path.removePrefix("/shorts/").substringBefore('/')
                        path.startsWith("/live/") -> path.removePrefix("/live/").substringBefore('/')
                        path.startsWith("/embed/") -> path.removePrefix("/embed/").substringBefore('/')
                        else -> null
                    }
                }
                else -> null
            }
            candidate?.takeIf { YT_ID_REGEX.matches(it) }
        }.getOrNull()
    }

    fun buildYouTubeWatchUrl(videoId: String): String = "https://www.youtube.com/watch?v=$videoId"
    fun buildYouTubeEmbedUrl(videoId: String): String =
        "https://www.youtube-nocookie.com/embed/$videoId?rel=0&modestbranding=1&playsinline=1"
    fun buildYouTubeThumbnailUrl(videoId: String): String =
        "https://img.youtube.com/vi/$videoId/hqdefault.jpg"

    fun normalizePhoneDigitsForWhatsApp(raw: String, defaultCountryDial: String = "880"): String {
        val digits = raw.filter { it.isDigit() }
        if (digits.isEmpty()) return ""
        return when {
            digits.startsWith("00") && digits.length > 4 -> digits.drop(2)
            digits.startsWith("880") && digits.length in 12..14 -> digits
            digits.startsWith("0") && digits.length == 11 && defaultCountryDial == "880" -> "880" + digits.drop(1)
            digits.startsWith("1") && digits.length == 10 && defaultCountryDial == "880" -> "880$digits"
            else -> digits
        }
    }

    fun sanitizeDialDigits(raw: String): String {
        val trimmed = raw.trim()
        val hasPlus = trimmed.startsWith("+")
        val digits = trimmed.filter { it.isDigit() }
        if (digits.isEmpty()) return ""
        return if (hasPlus) "+$digits" else digits
    }

    fun buildDialUri(phoneRaw: String): String? {
        val clean = sanitizeDialDigits(phoneRaw)
        return if (clean.length >= 3) "tel:$clean" else null
    }

    fun buildSmsUri(phoneRaw: String): String? {
        val clean = sanitizeDialDigits(phoneRaw)
        return if (clean.length >= 3) "smsto:$clean" else null
    }

    fun buildWhatsAppUrl(phoneRaw: String, prefillText: String = "", defaultCountryDial: String = "880"): String? {
        val digits = normalizePhoneDigitsForWhatsApp(phoneRaw, defaultCountryDial)
        if (digits.length < 7) return null
        val encoded = if (prefillText.isNotBlank()) {
            "?text=" + URLEncoder.encode(prefillText.take(300), "UTF-8")
        } else ""
        return "https://wa.me/$digits$encoded"
    }
}

object SoulValidators {
    const val ANONYMOUS_ALIAS = "Anonymous Member"
    private val BD_PHONE_IN_TEXT = Regex("(?<!\\d)(?:\\+?880|0)?1[3-9]\\d{8}(?!\\d)")
    private val EMAIL_IN_TEXT = Regex("[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}")

    fun resolveDisplayName(useAnonymous: Boolean, realName: String?): String {
        if (useAnonymous) return ANONYMOUS_ALIAS
        val cleaned = realName?.trim().orEmpty()
        return if (cleaned.isNotBlank()) cleaned.take(100) else ANONYMOUS_ALIAS
    }

    fun detectPossiblePiiInAnonymousMessage(message: String): Boolean {
        return BD_PHONE_IN_TEXT.containsMatchIn(message) || EMAIL_IN_TEXT.containsMatchIn(message)
    }

    fun validatePhoneOptional(raw: String): SoulValidationResult {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return SoulValidationResult(true)
        val digits = trimmed.filter { it.isDigit() }
        if (digits.length !in 7..16 || trimmed.length > 32) {
            return SoulValidationResult(false, "Please enter a valid phone/WhatsApp number (7–16 digits).")
        }
        return SoulValidationResult(true)
    }

    fun validateSupportRequest(
        message: String,
        consentToShare: Boolean,
        preferredTime: String,
        unionLocation: String
    ): SoulValidationResult {
        if (!consentToShare) {
            return SoulValidationResult(
                false,
                "Please confirm your privacy consent before submitting a private guidance request."
            )
        }
        val cleanMsg = message.trim()
        if (cleanMsg.length < 10) {
            return SoulValidationResult(false, "Please share at least 10 characters so your advisor understands how to help.")
        }
        if (cleanMsg.length > 1200) {
            return SoulValidationResult(false, "Message must be 1,200 characters or fewer.")
        }
        if (preferredTime.trim().length > 120) {
            return SoulValidationResult(false, "Preferred time note must be 120 characters or fewer.")
        }
        if (unionLocation.trim().length > 200) {
            return SoulValidationResult(false, "Location summary must be 200 characters or fewer.")
        }
        return SoulValidationResult(true)
    }

    fun validateScholarSubmission(
        name: String,
        title: String,
        countryCode: String,
        domains: List<String>,
        modes: List<String>,
        phoneNumber: String = "",
        whatsappNumber: String = ""
    ): SoulValidationResult {
        if (name.trim().length < 2) {
            return SoulValidationResult(false, "Scholar full name must be at least 2 characters.")
        }
        if (title.trim().length < 2) {
            return SoulValidationResult(false, "Role or title must be at least 2 characters.")
        }
        if (countryCode.trim().length < 2) {
            return SoulValidationResult(false, "Please select a valid country.")
        }
        if (domains.isEmpty()) {
            return SoulValidationResult(false, "Please select at least one guidance area.")
        }
        if (modes.isEmpty()) {
            return SoulValidationResult(false, "Please select at least one consultation mode.")
        }
        val phoneCheck = validatePhoneOptional(phoneNumber)
        if (!phoneCheck.isValid) return phoneCheck
        val waCheck = validatePhoneOptional(whatsappNumber)
        if (!waCheck.isValid) return waCheck
        return SoulValidationResult(true)
    }

    fun validateCourseDraft(
        titleEn: String,
        titleBn: String,
        lessons: List<SoulLesson>,
        estimatedMinutes: Int,
        youtubeUrl: String = ""
    ): SoulValidationResult {
        if (titleEn.trim().length < 3 || titleBn.trim().length < 3) {
            return SoulValidationResult(false, "Both English and Bangla course titles (3+ chars) are required.")
        }
        val validLessons = lessons.filter { it.titleEn.trim().length >= 3 || it.titleBn.trim().length >= 3 }
        if (validLessons.isEmpty()) {
            return SoulValidationResult(false, "At least one lesson title (3+ chars) is required.")
        }
        if (validLessons.size > 30) {
            return SoulValidationResult(false, "A course can include up to 30 lessons.")
        }
        if (estimatedMinutes !in 5..600) {
            return SoulValidationResult(false, "Estimated duration must be between 5 and 600 minutes.")
        }
        if (youtubeUrl.isNotBlank() && SoulMediaUtils.extractYouTubeVideoId(youtubeUrl) == null && !SoulMediaUtils.isValidHttpsUrl(youtubeUrl)) {
            return SoulValidationResult(false, "Course video link must be a valid YouTube or https:// URL.")
        }
        validLessons.forEachIndexed { idx, l ->
            if (l.youtubeUrl.isNotBlank() && SoulMediaUtils.extractYouTubeVideoId(l.youtubeUrl) == null && !SoulMediaUtils.isValidHttpsUrl(l.youtubeUrl)) {
                return SoulValidationResult(false, "Lesson ${idx + 1} video link must be a valid YouTube or https:// URL.")
            }
        }
        return SoulValidationResult(true)
    }

    fun validateCourseDraft(
        titleEn: String,
        titleBn: String,
        lessonTitle: String,
        estimatedMinutes: Int
    ): SoulValidationResult = validateCourseDraft(
        titleEn = titleEn,
        titleBn = titleBn,
        lessons = if (lessonTitle.trim().length >= 3) listOf(SoulLesson(lessonId = "l1", titleEn = lessonTitle, titleBn = lessonTitle)) else emptyList(),
        estimatedMinutes = estimatedMinutes
    )

    fun validateLiveClassDraft(
        titleEn: String,
        titleBn: String,
        instructorName: String,
        durationMinutes: Int,
        joinUrl: String,
        replayYoutubeUrl: String
    ): SoulValidationResult {
        if (titleEn.trim().length < 3 || titleBn.trim().length < 3) {
            return SoulValidationResult(false, "Both English and Bangla live class titles (3+ chars) are required.")
        }
        if (instructorName.trim().length < 2) {
            return SoulValidationResult(false, "Instructor / scholar name is required.")
        }
        if (durationMinutes !in 5..360) {
            return SoulValidationResult(false, "Live class duration must be between 5 and 360 minutes.")
        }
        if (joinUrl.isNotBlank() && !SoulMediaUtils.isValidHttpsUrl(joinUrl)) {
            return SoulValidationResult(false, "Live join link must start with https:// (YouTube Live, Meet, Zoom, etc.).")
        }
        if (replayYoutubeUrl.isNotBlank() && SoulMediaUtils.extractYouTubeVideoId(replayYoutubeUrl) == null && !SoulMediaUtils.isValidHttpsUrl(replayYoutubeUrl)) {
            return SoulValidationResult(false, "Replay video link must be a valid YouTube or https:// URL.")
        }
        return SoulValidationResult(true)
    }

    fun sanitizeId(prefix: String, raw: String): String {
        val cleaned = raw.lowercase()
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .take(48)
        return "${prefix}_${cleaned.ifBlank { "item" }}"
    }

    fun normalizeSearch(raw: String): String =
        raw.lowercase().replace(Regex("[\\s\\-,]+"), " ").trim()

    fun matchesLocationFilter(
        scholar: SoulScholarDoc,
        countryCode: String,
        division: String,
        district: String,
        unionQuery: String
    ): Boolean {
        if (countryCode.isNotBlank() && !countryCode.equals("ALL", true) &&
            !scholar.countryCode.equals(countryCode, true)
        ) return false
        if (division.isNotBlank() && !division.equals("ALL", true) &&
            !scholar.division.equals(division, true)
        ) return false
        if (district.isNotBlank() && !district.equals("ALL", true) &&
            !normalizeSearch(scholar.district).contains(normalizeSearch(district))
        ) return false
        if (unionQuery.isNotBlank()) {
            val q = normalizeSearch(unionQuery)
            val hay = normalizeSearch(
                "${scholar.unionName} ${scholar.upazila} ${scholar.district} ${scholar.division} ${scholar.address} ${scholar.countryName} ${scholar.name} ${scholar.credentials} ${scholar.phoneNumber}"
            )
            val terms = q.split(' ').filter { it.isNotBlank() }
            if (terms.any { !hay.contains(it) }) return false
        }
        return true
    }
}

object SoulLocations {
    val countries = listOf(
        "ALL" to "All Countries / বিশ্বব্যাপী",
        "BD" to "Bangladesh / বাংলাদেশ",
        "MY" to "Malaysia / মালয়েশিয়া",
        "ID" to "Indonesia / ইন্দোনেশিয়া",
        "PK" to "Pakistan / পাকিস্তান",
        "IN" to "India / ভারত",
        "GB" to "United Kingdom / যুক্তরাজ্য",
        "US" to "United States / যুক্তরাষ্ট্র",
        "CA" to "Canada / কানাডা",
        "SA" to "Saudi Arabia / সৌদি আরব",
        "AE" to "UAE / সংযুক্ত আরব আমিরাত"
    )

    val bdDivisions = listOf(
        "ALL", "Dhaka", "Chattogram", "Rajshahi", "Khulna",
        "Barishal", "Sylhet", "Rangpur", "Mymensingh"
    )

    /** Complete 8 divisions → 64 districts of Bangladesh for structured local scholar discovery. */
    val bdDistrictsByDivision: Map<String, List<String>> = mapOf(
        "Dhaka" to listOf(
            "Dhaka", "Faridpur", "Gazipur", "Gopalganj", "Kishoreganj", "Madaripur",
            "Manikganj", "Munshiganj", "Narayanganj", "Narsingdi", "Rajbari", "Shariatpur", "Tangail"
        ),
        "Chattogram" to listOf(
            "Bandarban", "Brahmanbaria", "Chandpur", "Chattogram", "Comilla", "Cox's Bazar",
            "Feni", "Khagrachhari", "Lakshmipur", "Noakhali", "Rangamati"
        ),
        "Rajshahi" to listOf(
            "Bogura", "Chapainawabganj", "Joypurhat", "Naogaon", "Natore", "Pabna", "Rajshahi", "Sirajganj"
        ),
        "Khulna" to listOf(
            "Bagerhat", "Chuadanga", "Jashore", "Jhenaidah", "Khulna", "Kushtia",
            "Magura", "Meherpur", "Narail", "Satkhira"
        ),
        "Barishal" to listOf(
            "Barguna", "Barishal", "Bhola", "Jhalokati", "Patuakhali", "Pirojpur"
        ),
        "Sylhet" to listOf(
            "Habiganj", "Moulvibazar", "Sunamganj", "Sylhet"
        ),
        "Rangpur" to listOf(
            "Dinajpur", "Gaibandha", "Kurigram", "Lalmonirhat", "Nilphamari", "Panchagarh", "Rangpur", "Thakurgaon"
        ),
        "Mymensingh" to listOf(
            "Jamalpur", "Mymensingh", "Netrokona", "Sherpur"
        )
    )

    fun districtsFor(division: String): List<String> =
        if (division.equals("ALL", true)) {
            bdDistrictsByDivision.values.flatten().sorted()
        } else {
            bdDistrictsByDivision[division].orEmpty()
        }
}
