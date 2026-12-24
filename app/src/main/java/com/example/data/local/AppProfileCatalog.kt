package com.example.data.local

import java.util.Locale

/**
 * Supported faiths for 3-step onboarding and faith-adapted reflection texts.
 * Note: Strictly restricted to these five choices per product specification.
 */
enum class AppReligion(
    val displayName: String,
    val subtitle: String,
    val scriptureName: String,
    val supportsSoldierPrayer: Boolean
) {
    ISLAM(
        displayName = "Islam",
        subtitle = "SOLDIER 5-Waqt Prayer Guard & English Quranic Verses",
        scriptureName = "Holy Quran (English)",
        supportsSoldierPrayer = true
    ),
    HINDUISM(
        displayName = "Hinduism",
        subtitle = "Bhagavad Gita Wisdom & Self-Mastery Discipline",
        scriptureName = "Bhagavad Gita (English)",
        supportsSoldierPrayer = false
    ),
    CHRISTIANITY(
        displayName = "Christianity",
        subtitle = "Biblical Temperance & Mind Renewal Focus",
        scriptureName = "Holy Bible (English)",
        supportsSoldierPrayer = false
    ),
    BUDDHISM(
        displayName = "Buddhism",
        subtitle = "Dhammapada Mindfulness & Inner Clarity",
        scriptureName = "Dhammapada (English)",
        supportsSoldierPrayer = false
    ),
    OTHER(
        displayName = "Other / Secular",
        subtitle = "Universal Self-Control & Stoic Focus Discipline",
        scriptureName = "Universal Discipline",
        supportsSoldierPrayer = false
    );

    companion object {
        fun fromCode(raw: String?): AppReligion {
            return entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: ISLAM
        }
    }
}

enum class StudyPlanTier(
    val displayName: String,
    val badgeLabel: String,
    val durationDays: Int,
    val description: String
) {
    NONE(
        displayName = "Flexible Daily",
        badgeLabel = "Flexible",
        durationDays = 0,
        description = "Adjustable daily study target with standard focus controls."
    ),
    DAYS_7(
        displayName = "7-Day Sprint",
        badgeLabel = "7 Days Locked",
        durationDays = 7,
        description = "Unbreakable 7-day focus contract. Cannot be cancelled or shortened once locked."
    ),
    MONTHLY(
        displayName = "Monthly Mastery",
        badgeLabel = "30 Days Locked",
        durationDays = 30,
        description = "Unbreakable 30-day exam preparation lock for consistent daily study."
    ),
    YEARLY(
        displayName = "Yearly Scholar",
        badgeLabel = "365 Days Locked",
        durationDays = 365,
        description = "Unbreakable 365-day long-term commitment for competitive & board excellence."
    );

    companion object {
        fun fromCode(raw: String?): StudyPlanTier {
            return entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: NONE
        }
    }
}

data class CountryCohortPreset(
    val countryCode: String,
    val countryName: String,
    val studyGroups: List<String>
)

data class SuggestedReadingGroupTemplate(
    val id: String,
    val name: String,
    val studyGroup: String,
    val subject: String,
    val description: String
)

object CountryStudyCatalog {
    val featuredCountries: List<CountryCohortPreset> = listOf(
        CountryCohortPreset(
            countryCode = "BD",
            countryName = "Bangladesh",
            studyGroups = listOf(
                "General Focus",
                "Class 7",
                "Class 8",
                "HSC (Class 11-12)",
                "University Admission",
                "BCS & Govt Job Prep"
            )
        ),
        CountryCohortPreset(
            countryCode = "IN",
            countryName = "India",
            studyGroups = listOf(
                "Class 7-8",
                "Class 9-10 (CBSE/ICSE)",
                "Class 11-12",
                "JEE / NEET",
                "UPSC / SSC",
                "University & Tech"
            )
        ),
        CountryCohortPreset(
            countryCode = "PK",
            countryName = "Pakistan",
            studyGroups = listOf(
                "Class 7-8",
                "Matric (9-10)",
                "FSc / Intermediate",
                "MDCAT / ECAT",
                "CSS / PMS",
                "University"
            )
        ),
        CountryCohortPreset(
            countryCode = "ID",
            countryName = "Indonesia",
            studyGroups = listOf(
                "SMP (Grade 7-9)",
                "SMA / SMK (Grade 10-12)",
                "SNBT / UTBK",
                "CPNS / Career Prep",
                "University"
            )
        ),
        CountryCohortPreset(
            countryCode = "MY",
            countryName = "Malaysia",
            studyGroups = listOf(
                "Form 1-3 (PT3)",
                "Form 4-5 (SPM)",
                "STPM / Matriculation",
                "University"
            )
        ),
        CountryCohortPreset(
            countryCode = "SA",
            countryName = "Saudi Arabia",
            studyGroups = listOf(
                "Intermediate School",
                "High School (Qudurat/Tahsili)",
                "University & Research"
            )
        ),
        CountryCohortPreset(
            countryCode = "GB",
            countryName = "United Kingdom",
            studyGroups = listOf(
                "KS3 (Year 7-9)",
                "GCSE (Year 10-11)",
                "A-Levels",
                "University & UCAT"
            )
        ),
        CountryCohortPreset(
            countryCode = "US",
            countryName = "United States",
            studyGroups = listOf(
                "Middle School",
                "High School / AP",
                "SAT / ACT Prep",
                "College / MCAT / GRE"
            )
        ),
        CountryCohortPreset(
            countryCode = "AE",
            countryName = "United Arab Emirates",
            studyGroups = listOf(
                "Middle School (Grade 6-8)",
                "High School / EmSAT",
                "University & Research"
            )
        ),
        CountryCohortPreset(
            countryCode = "TR",
            countryName = "Turkey",
            studyGroups = listOf(
                "Ortaokul (LGS Prep)",
                "Lise / YKS (TYT-AYT)",
                "KPSS / University"
            )
        ),
        CountryCohortPreset(
            countryCode = "EG",
            countryName = "Egypt",
            studyGroups = listOf(
                "Preparatory School",
                "Thanaweya Amma",
                "University & STEM"
            )
        ),
        CountryCohortPreset(
            countryCode = "NG",
            countryName = "Nigeria",
            studyGroups = listOf(
                "JSS 1-3",
                "SSS 1-3 (WAEC / JAMB)",
                "University & Professional"
            )
        ),
        CountryCohortPreset(
            countryCode = "DE",
            countryName = "Germany",
            studyGroups = listOf(
                "Sekundarstufe I",
                "Abitur (Gymnasium)",
                "Universität / Ausbildung"
            )
        ),
        CountryCohortPreset(
            countryCode = "CA",
            countryName = "Canada",
            studyGroups = listOf(
                "Grade 7-9",
                "High School (Grade 10-12)",
                "University / MCAT"
            )
        ),
        CountryCohortPreset(
            countryCode = "AU",
            countryName = "Australia",
            studyGroups = listOf(
                "Year 7-9",
                "HSC / VCE / ATAR",
                "University & GAMSAT"
            )
        )
    )

    private val defaultUniversalStudyGroups: List<String> = listOf(
        "Middle School (Grade 6-8)",
        "High School / Board Exams",
        "University Admission / SAT / IELTS",
        "Undergraduate / Research",
        "Competitive & Deep Work"
    )

    /**
     * Complete ISO-3166 world country catalog so every country on Earth is searchable & selectable.
     */
    val allWorldCountries: List<CountryCohortPreset> by lazy {
        val featuredMap = featuredCountries.associateBy { it.countryCode }
        val isoPresets = Locale.getISOCountries()
            .asSequence()
            .map { code -> code.uppercase(Locale.US) }
            .distinct()
            .map { code ->
                featuredMap[code] ?: run {
                    val locale = Locale.Builder().setRegion(code).build()
                    val displayName = locale.getDisplayCountry(Locale.ENGLISH).trim().ifEmpty { code }
                    CountryCohortPreset(
                        countryCode = code,
                        countryName = displayName,
                        studyGroups = defaultUniversalStudyGroups
                    )
                }
            }
            .sortedWith(
                compareBy<CountryCohortPreset> { preset ->
                    val idx = featuredCountries.indexOfFirst { it.countryCode == preset.countryCode }
                    if (idx >= 0) idx else Int.MAX_VALUE
                }.thenBy { it.countryName.lowercase(Locale.US) }
            )
            .toList()

        isoPresets + CountryCohortPreset(
            countryCode = "GLOBAL",
            countryName = "Global / International",
            studyGroups = defaultUniversalStudyGroups
        )
    }

    // Backwards-compatible reference for quick-chip rows and tests
    val countries: List<CountryCohortPreset>
        get() = featuredCountries

    val defaultAcademicYouTubeChannels: Set<String> = setOf(
        "khan academy",
        "10 minute school",
        "shikho",
        "udvash",
        "acs",
        "apars classroom",
        "physics wallah",
        "apna college",
        "mit opencourseware",
        "3blue1brown",
        "crashcourse",
        "ted-ed",
        "freecodecamp",
        "nptel",
        "the organic chemistry tutor"
    )

    fun presetForCode(countryCode: String?): CountryCohortPreset {
        val code = countryCode?.trim()?.uppercase(Locale.US).orEmpty()
        return allWorldCountries.firstOrNull { it.countryCode == code } ?: featuredCountries.first()
    }

    fun groupsForCountry(countryCode: String?): List<String> {
        return presetForCode(countryCode).studyGroups
    }

    fun allDistinctGroups(): List<String> {
        return (featuredCountries.flatMap { it.studyGroups } + defaultUniversalStudyGroups).distinct()
    }

    fun searchCountries(query: String): List<CountryCohortPreset> {
        val clean = query.trim().lowercase(Locale.US)
        if (clean.isEmpty()) return allWorldCountries
        return allWorldCountries.filter {
            it.countryName.lowercase(Locale.US).contains(clean) ||
                it.countryCode.lowercase(Locale.US) == clean
        }
    }

    fun suggestedOpenGroupsFor(countryCode: String?, studyGroup: String?): List<SuggestedReadingGroupTemplate> {
        val preset = presetForCode(countryCode)
        val groupLabel = studyGroup?.trim()?.ifEmpty { preset.studyGroups.first() } ?: preset.studyGroups.first()
        val codeLower = preset.countryCode.lowercase(Locale.US)
        val slug = groupLabel.lowercase(Locale.US).replace(Regex("[^a-z0-9]+"), "_").trim('_').ifEmpty { "cohort" }
        return listOf(
            SuggestedReadingGroupTemplate(
                id = "open_${codeLower}_${slug}_main",
                name = "${preset.countryName} $groupLabel Desk",
                studyGroup = groupLabel,
                subject = "Exam & Board Mastery",
                description = "Auto-matched public silent desk for ${preset.countryName} learners in $groupLabel."
            ),
            SuggestedReadingGroupTemplate(
                id = "open_${codeLower}_dawn_circle",
                name = "${preset.countryName} Dawn Deep Focus",
                studyGroup = preset.studyGroups.firstOrNull() ?: "Deep Work",
                subject = "Mathematics & Science",
                description = "Early morning distraction-free accountability table in ${preset.countryName}."
            ),
            SuggestedReadingGroupTemplate(
                id = "open_global_scholars_hall",
                name = "Global Silent Library Hall",
                studyGroup = "Global / International",
                subject = "All Academic Subjects",
                description = "Worldwide quiet reading hall open to disciplined students everywhere."
            )
        )
    }
}
