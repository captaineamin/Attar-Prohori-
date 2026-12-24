package com.example.protection

import com.example.data.local.AppReligion
import com.example.data.local.QuranSeedData
import kotlin.math.abs

data class FaithPassage(
    val id: String,
    val religion: AppReligion,
    val category: String,
    val englishText: String,
    val reference: String
)

data class OfflineWisdomItem(
    val id: String,
    val tradition: AppReligion,
    val category: String,
    val title: String,
    val primaryText: String,
    val secondaryText: String,
    val reference: String
)

/**
 * Provides clean English scripture, Post-Salah Adhkar, Lectio Divina readings,
 * Buddhist/Hindu reflections, Stoic drills, and 100% offline full-text search.
 */
object FaithContentEngine {

    private val islamPassages = listOf(
        FaithPassage(
            id = "islam_1",
            religion = AppReligion.ISLAM,
            category = "Lowering the Gaze & Modesty",
            englishText = "Tell the believing men to lower their gaze and guard their modesty. That is purer for them. Indeed, Allah is All-Aware of what they do.",
            reference = "Surah An-Nur — 24:30"
        ),
        FaithPassage(
            id = "islam_2",
            religion = AppReligion.ISLAM,
            category = "Purity & Protection",
            englishText = "And do not approach unlawful immorality. Indeed, it is ever shameful and an evil way.",
            reference = "Surah Al-Isra — 17:32"
        ),
        FaithPassage(
            id = "islam_3",
            religion = AppReligion.ISLAM,
            category = "Accountability",
            englishText = "Indeed, the hearing, the sight, and the heart — about all of those you will be questioned.",
            reference = "Surah Al-Isra — 17:36"
        ),
        FaithPassage(
            id = "islam_4",
            religion = AppReligion.ISLAM,
            category = "Self-Control",
            englishText = "But as for the one who feared standing before their Lord and restrained the soul from base desires, indeed Paradise will be their refuge.",
            reference = "Surah An-Nazi'at — 79:40-41"
        ),
        FaithPassage(
            id = "islam_5",
            religion = AppReligion.ISLAM,
            category = "Awareness of God",
            englishText = "Does he not know that Allah sees all?",
            reference = "Surah Al-Alaq — 96:14"
        ),
        FaithPassage(
            id = "islam_6",
            religion = AppReligion.ISLAM,
            category = "Heart Purification",
            englishText = "He has truly succeeded who purifies his soul, and he has failed who corrupts it.",
            reference = "Surah Ash-Shams — 91:9-10"
        ),
        FaithPassage(
            id = "islam_7",
            religion = AppReligion.ISLAM,
            category = "Value of Time",
            englishText = "By time, indeed mankind is in loss — except those who believe, do righteous deeds, and encourage truth and patience.",
            reference = "Surah Al-Asr — 103:1-3"
        ),
        FaithPassage(
            id = "islam_8",
            religion = AppReligion.ISLAM,
            category = "Peace & Remembrance",
            englishText = "Unquestionably, by the remembrance of Allah do hearts find true peace and rest.",
            reference = "Surah Ar-Ra'd — 13:28"
        )
    )

    private val hinduismPassages = listOf(
        FaithPassage(
            id = "hindu_1",
            religion = AppReligion.HINDUISM,
            category = "Conquering the Mind",
            englishText = "Elevate yourself through the power of your own mind, and do not degrade yourself. For the mind can be both the friend and the enemy of the self.",
            reference = "Bhagavad Gita — 6:5"
        ),
        FaithPassage(
            id = "hindu_2",
            religion = AppReligion.HINDUISM,
            category = "Overcoming Craving",
            englishText = "It is lust and anger, born of passion, that becomes the all-devouring enemy on earth. Recognize it and master it with wisdom.",
            reference = "Bhagavad Gita — 3:37"
        ),
        FaithPassage(
            id = "hindu_3",
            religion = AppReligion.HINDUISM,
            category = "Steadiness of Intellect",
            englishText = "By dwelling on sensory temptations, attachment arises; from attachment comes craving; when unrestrained, it clouds wisdom and ruins clarity.",
            reference = "Bhagavad Gita — 2:62-63"
        ),
        FaithPassage(
            id = "hindu_4",
            religion = AppReligion.HINDUISM,
            category = "Gates of Self-Control",
            englishText = "Lust, anger, and greed are the three gates to self-destruction. Wise souls abandon all three to protect their peace and purpose.",
            reference = "Bhagavad Gita — 16:21"
        )
    )

    private val christianityPassages = listOf(
        FaithPassage(
            id = "christian_1",
            religion = AppReligion.CHRISTIANITY,
            category = "Purity & Honor",
            englishText = "Flee from sexual immorality. Every other sin is outside the body, but your body is a temple of the Holy Spirit within you.",
            reference = "1 Corinthians — 6:18-19"
        ),
        FaithPassage(
            id = "christian_2",
            religion = AppReligion.CHRISTIANITY,
            category = "Self-Control",
            englishText = "Like a city whose walls are broken through is a person who lacks self-control.",
            reference = "Proverbs — 25:28"
        ),
        FaithPassage(
            id = "christian_3",
            religion = AppReligion.CHRISTIANITY,
            category = "Spirit of Discipline",
            englishText = "For God has not given us a spirit of fear, but of power, love, and a sound, disciplined mind.",
            reference = "2 Timothy — 1:7"
        ),
        FaithPassage(
            id = "christian_4",
            religion = AppReligion.CHRISTIANITY,
            category = "Renewing the Mind",
            englishText = "Whatever is true, noble, right, pure, lovely, and admirable — think steadily on such things, and peace will guard your heart.",
            reference = "Philippians — 4:8-9"
        )
    )

    private val buddhismPassages = listOf(
        FaithPassage(
            id = "buddhist_1",
            religion = AppReligion.BUDDHISM,
            category = "Mastery of Thought",
            englishText = "Mind precedes all mental states. Mind is their chief; they are all mind-wrought. Speak or act with a pure mind, and happiness follows like a shadow.",
            reference = "Dhammapada — Verse 1"
        ),
        FaithPassage(
            id = "buddhist_2",
            religion = AppReligion.BUDDHISM,
            category = "Taming Restlessness",
            englishText = "Just as a fletcher straightens an arrow, the wise person straightens the flickering, unsteady mind that is hard to guard and hard to restrain.",
            reference = "Dhammapada — Verse 33"
        ),
        FaithPassage(
            id = "buddhist_3",
            religion = AppReligion.BUDDHISM,
            category = "Path of Purification",
            englishText = "Not to do any evil, to cultivate good, and to purify one's mind — this is the core teaching of the awakened ones.",
            reference = "Dhammapada — Verse 183"
        ),
        FaithPassage(
            id = "buddhist_4",
            religion = AppReligion.BUDDHISM,
            category = "Steadfast Effort",
            englishText = "You yourself must strive; teachers only point the way. Those who enter the path of mindfulness free themselves from bondage.",
            reference = "Dhammapada — Verse 276"
        )
    )

    private val otherPassages = listOf(
        FaithPassage(
            id = "other_1",
            religion = AppReligion.OTHER,
            category = "Inner Sovereignty",
            englishText = "You have power over your mind — not outside events. Realize this, and you will immediately reclaim your strength and clarity.",
            reference = "Marcus Aurelius — Meditations"
        ),
        FaithPassage(
            id = "other_2",
            religion = AppReligion.OTHER,
            category = "True Freedom",
            englishText = "No person is truly free who is a slave to impulsive habits. Real discipline chooses long-term dignity over momentary distraction.",
            reference = "Seneca — Letters on Ethics"
        ),
        FaithPassage(
            id = "other_3",
            religion = AppReligion.OTHER,
            category = "Power of Habit",
            englishText = "We are what we repeatedly do. Excellence and self-respect are not one-time acts, but daily habits guarded carefully.",
            reference = "Will Durant / Aristotelian Ethics"
        ),
        FaithPassage(
            id = "other_4",
            religion = AppReligion.OTHER,
            category = "Protecting Attention",
            englishText = "Guard your attention as your most valuable possession. What you feed your mind today becomes the character you live with tomorrow.",
            reference = "Universal Focus Discipline"
        )
    )

    val postSalahAdhkar: List<OfflineWisdomItem> = listOf(
        OfflineWisdomItem(
            id = "adhkar_istighfar",
            tradition = AppReligion.ISLAM,
            category = "Post-Salah Adhkar",
            title = "Seeking Forgiveness (3x after Salam)",
            primaryText = "أَسْتَغْفِرُ اللَّهَ (٣) اللَّهُمَّ أَنْتَ السَّلَامُ وَمِنْكَ السَّلَامُ تَبَارَكْتَ يَا ذَا الْجَلَالِ وَالْإِكْرَامِ",
            secondaryText = "Astaghfirullah (3x). O Allah, You are Peace and from You comes peace. Blessed are You, O Possessor of Majesty and Honor.",
            reference = "Sahih Muslim 591"
        ),
        OfflineWisdomItem(
            id = "adhkar_tasbih_fatimah",
            tradition = AppReligion.ISLAM,
            category = "Post-Salah Adhkar",
            title = "Tasbih Fatimah (33 / 33 / 33 + 1)",
            primaryText = "سُبْحَانَ اللَّهِ (٣٣) • الْحَمْدُ لِلَّهِ (٣٣) • اللَّهُ أَكْبَرُ (٣٣)",
            secondaryText = "Glory be to Allah (33x), Praise be to Allah (33x), Allah is the Greatest (33x), then 'La ilaha illallah wahdahu la sharika lah...'",
            reference = "Sahih Muslim 597"
        ),
        OfflineWisdomItem(
            id = "adhkar_ayat_kursi",
            tradition = AppReligion.ISLAM,
            category = "Post-Salah & Bedtime",
            title = "Ayat al-Kursi Protection",
            primaryText = "اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ ۚ لَا تَأْخُذُهُ سِنَةٌ وَلَا نَوْمٌ",
            secondaryText = "Allah — there is no deity except Him, the Ever-Living, the Sustainer of existence. Neither drowsiness overtakes Him nor sleep.",
            reference = "Surah Al-Baqarah 2:255"
        ),
        OfflineWisdomItem(
            id = "adhkar_morning_evening",
            tradition = AppReligion.ISLAM,
            category = "Morning & Evening Shield",
            title = "Sayyidul Istighfar & Heart Guard",
            primaryText = "يَا مُقَلِّبَ الْقُلُوبِ ثَبِّتْ قَلْبِي عَلَى دِينِكَ",
            secondaryText = "O Turner of the hearts, keep my heart firm upon Your guidance and integrity.",
            reference = "Jami' at-Tirmidhi 2140"
        ),
        OfflineWisdomItem(
            id = "adhkar_purity_dua",
            tradition = AppReligion.ISLAM,
            category = "Protection Against Temptation",
            title = "Prophetic Dua for Chastity & Self-Sufficiency",
            primaryText = "اللَّهُمَّ إِنِّي أَسْأَلُكَ الْهُدَىٰ وَالتُّقَىٰ وَالْعَفَافَ وَالْغِنَىٰ",
            secondaryText = "O Allah, I ask You for guidance, piety, chastity (purity from harm), and contentment.",
            reference = "Sahih Muslim 2721"
        )
    )

    val stoicAndWellbeingDrills: List<OfflineWisdomItem> = listOf(
        OfflineWisdomItem(
            id = "stoic_1",
            tradition = AppReligion.OTHER,
            category = "Dopamine Neuroscience",
            title = "The 10-Minute Urge-Surfing Rule",
            primaryText = "Cravings peak and subside like waves within 8–12 minutes if you do not feed them.",
            secondaryText = "Stand up, drink a glass of cold water, do 4-7-8 breathing, and step away from isolated screens.",
            reference = "Behavioral Habit Science"
        ),
        OfflineWisdomItem(
            id = "stoic_2",
            tradition = AppReligion.OTHER,
            category = "Stoic Discipline",
            title = "Dichotomy of Control",
            primaryText = "External feeds fight for your clicks; only you decide where your attention rests.",
            secondaryText = "Ask before unlocking an app: 'Is this serving my future self or stealing my quiet focus?'",
            reference = "Epictetus — Enchiridion"
        ),
        OfflineWisdomItem(
            id = "stoic_3",
            tradition = AppReligion.OTHER,
            category = "Evening Review",
            title = "Seneca's Nightly Audit",
            primaryText = "Review three things today: one temptation avoided, one duty honored, one way to improve tomorrow.",
            secondaryText = "Record your answer inside Attar Offline Journal before enabling Night Curfew.",
            reference = "Seneca — On Anger"
        )
    )

    val allSearchableLibrary: List<OfflineWisdomItem> by lazy {
        val quranItems = QuranSeedData.ayahs.map { a ->
            OfflineWisdomItem(
                id = "quran_${a.id}",
                tradition = AppReligion.ISLAM,
                category = a.category,
                title = a.surahRefEnglish,
                primaryText = a.arabicText,
                secondaryText = "${a.englishTranslation}\n${a.banglaTranslation}",
                reference = "${a.surahRefEnglish} • ${a.surahRefBangla}"
            )
        }
        val extraFaith = (hinduismPassages + christianityPassages + buddhismPassages + otherPassages).map { p ->
            OfflineWisdomItem(
                id = p.id,
                tradition = p.religion,
                category = p.category,
                title = p.reference,
                primaryText = p.englishText,
                secondaryText = "${p.religion.displayName} • ${p.category}",
                reference = p.reference
            )
        }
        quranItems + postSalahAdhkar + extraFaith + stoicAndWellbeingDrills
    }

    fun searchOfflineWisdom(query: String, traditionFilter: AppReligion? = null): List<OfflineWisdomItem> {
        val clean = query.trim().lowercase()
        return allSearchableLibrary.filter { item ->
            val matchTradition = traditionFilter == null || item.tradition == traditionFilter
            val matchQuery = clean.isEmpty() ||
                item.title.lowercase().contains(clean) ||
                item.category.lowercase().contains(clean) ||
                item.primaryText.lowercase().contains(clean) ||
                item.secondaryText.lowercase().contains(clean) ||
                item.reference.lowercase().contains(clean)
            matchTradition && matchQuery
        }
    }

    fun passagesFor(religion: AppReligion): List<FaithPassage> {
        return when (religion) {
            AppReligion.ISLAM -> islamPassages
            AppReligion.HINDUISM -> hinduismPassages
            AppReligion.CHRISTIANITY -> christianityPassages
            AppReligion.BUDDHISM -> buddhismPassages
            AppReligion.OTHER -> otherPassages
        }
    }

    fun passagesFor(religionCode: String?): List<FaithPassage> =
        passagesFor(AppReligion.fromCode(religionCode))

    fun passageForSeed(religionCode: String?, seedMillis: Long = System.currentTimeMillis()): FaithPassage {
        val list = passagesFor(religionCode)
        val idx = abs((seedMillis / 1000L).toInt()) % list.size
        return list[idx]
    }
}
