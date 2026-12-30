package com.example

import com.example.soul.ConsultationMode
import com.example.soul.SoulCatalogSeed
import com.example.soul.SoulDomain
import com.example.soul.SoulLesson
import com.example.soul.SoulLocations
import com.example.soul.SoulMediaUtils
import com.example.soul.SoulScholarDoc
import com.example.soul.SoulValidators
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UnstoppableSoulTest {

    @Test
    fun catalogHasAllEightCoreTracksAndValidBilingualLessons() {
        val courses = SoulCatalogSeed.defaultCourses()
        assertEquals(8, courses.size)
        courses.forEach { course ->
            assertTrue("Course ${course.courseId} missing EN title", course.titleEn.length >= 3)
            assertTrue("Course ${course.courseId} missing BN title", course.titleBn.length >= 3)
            val parsed = course.parsedLessons()
            assertTrue("Course ${course.courseId} should have lessons", parsed.size >= 4)
            parsed.forEach { l ->
                assertTrue(l.titleEn.isNotBlank())
                assertTrue(l.titleBn.isNotBlank())
                assertTrue(l.practiceEn.isNotBlank())
                assertTrue(l.practiceBn.isNotBlank())
            }
        }
    }

    @Test
    fun supportRequestEnforcesExplicitPrivacyConsentAndLength() {
        val noConsent = SoulValidators.validateSupportRequest(
            message = "I need private advice about recovery.",
            consentToShare = false,
            preferredTime = "Evening",
            unionLocation = "Dhanmondi"
        )
        assertFalse(noConsent.isValid)

        val tooShort = SoulValidators.validateSupportRequest(
            message = "Help me",
            consentToShare = true,
            preferredTime = "",
            unionLocation = ""
        )
        assertFalse(tooShort.isValid)

        val ok = SoulValidators.validateSupportRequest(
            message = "Looking for confidential guidance on rebuilding self-discipline.",
            consentToShare = true,
            preferredTime = "After 9 PM",
            unionLocation = "Mirpur, Dhaka"
        )
        assertTrue(ok.isValid)
    }

    @Test
    fun anonymousAliasHidesRealNameWhenEnabled() {
        assertEquals(
            SoulValidators.ANONYMOUS_ALIAS,
            SoulValidators.resolveDisplayName(useAnonymous = true, realName = "MD Eamin Islam")
        )
        assertEquals(
            "MD Eamin Islam",
            SoulValidators.resolveDisplayName(useAnonymous = false, realName = "MD Eamin Islam")
        )
    }

    @Test
    fun allSevenDomainsAreDefinedAndParseable() {
        assertEquals(7, SoulDomain.entries.size)
        SoulDomain.entries.forEach { domain ->
            assertEquals(domain, SoulDomain.fromCode(domain.code))
            assertTrue(domain.titleEn.isNotBlank())
            assertTrue(domain.titleBn.isNotBlank())
        }
    }

    @Test
    fun scholarLocationFilterSupportsUnionAndGlobalQueries() {
        val bdScholar = SoulScholarDoc(
            scholarId = "s1",
            name = "Maulana Rahman",
            countryCode = "BD",
            countryName = "Bangladesh",
            division = "Dhaka",
            district = "Gazipur",
            upazila = "Sreepur",
            unionName = "Telihati Union",
            domains = listOf(SoulDomain.SPIRITUAL_MORAL.code),
            consultationModes = listOf(ConsultationMode.IN_PERSON.code, ConsultationMode.ONLINE.code)
        )
        assertTrue(SoulValidators.matchesLocationFilter(bdScholar, "BD", "Dhaka", "Gazipur", "Telihati"))
        assertTrue(SoulValidators.matchesLocationFilter(bdScholar, "ALL", "ALL", "ALL", "Gazipur Sreepur"))
        assertFalse(SoulValidators.matchesLocationFilter(bdScholar, "MY", "ALL", "ALL", ""))
        assertFalse(SoulValidators.matchesLocationFilter(bdScholar, "BD", "Sylhet", "ALL", ""))
    }

    @Test
    fun scholarAndCourseDraftValidatorsRejectIncompleteInputs() {
        assertFalse(
            SoulValidators.validateScholarSubmission("", "Imam", "BD", listOf("SPIRITUAL_MORAL"), listOf("ONLINE")).isValid
        )
        assertTrue(
            SoulValidators.validateScholarSubmission(
                "Ustadh Karim", "Imam", "BD", listOf("SPIRITUAL_MORAL"), listOf("ONLINE"),
                phoneNumber = "01712345678", whatsappNumber = "+8801712345678"
            ).isValid
        )
        assertFalse(
            SoulValidators.validateScholarSubmission(
                "Ustadh Karim", "Imam", "BD", listOf("SPIRITUAL_MORAL"), listOf("ONLINE"),
                phoneNumber = "123"
            ).isValid
        )
        assertFalse(SoulValidators.validateCourseDraft("Hi", "হাই", "Lesson 1", 30).isValid)
        assertTrue(SoulValidators.validateCourseDraft("Calm Habits", "শান্ত অভ্যাস", "Day 1 Reset", 30).isValid)
    }

    @Test
    fun youtubeUrlParserSupportsAllStandardFormatsAndRejectsUnsafeLinks() {
        assertEquals("dQw4w9WgXcQ", SoulMediaUtils.extractYouTubeVideoId("https://www.youtube.com/watch?v=dQw4w9WgXcQ"))
        assertEquals("dQw4w9WgXcQ", SoulMediaUtils.extractYouTubeVideoId("https://youtu.be/dQw4w9WgXcQ?t=42"))
        assertEquals("dQw4w9WgXcQ", SoulMediaUtils.extractYouTubeVideoId("https://youtube.com/shorts/dQw4w9WgXcQ"))
        assertEquals("dQw4w9WgXcQ", SoulMediaUtils.extractYouTubeVideoId("https://www.youtube.com/live/dQw4w9WgXcQ?feature=share"))
        assertEquals("dQw4w9WgXcQ", SoulMediaUtils.extractYouTubeVideoId("https://www.youtube-nocookie.com/embed/dQw4w9WgXcQ"))
        assertNull(SoulMediaUtils.extractYouTubeVideoId("https://evil.example.com/watch?v=dQw4w9WgXcQ"))
        assertNull(SoulMediaUtils.extractYouTubeVideoId("javascript:alert(1)"))
    }

    @Test
    fun phoneDialSmsAndWhatsAppUrlsNormalizeBangladeshNumbers() {
        assertEquals("8801712345678", SoulMediaUtils.normalizePhoneDigitsForWhatsApp("01712-345678"))
        assertEquals("8801712345678", SoulMediaUtils.normalizePhoneDigitsForWhatsApp("+880 1712 345678"))
        assertEquals("tel:01712345678", SoulMediaUtils.buildDialUri("01712-345678"))
        assertEquals("smsto:+8801712345678", SoulMediaUtils.buildSmsUri("+880 1712-345678"))
        assertTrue(SoulMediaUtils.buildWhatsAppUrl("01712345678", "Salam")!!.startsWith("https://wa.me/8801712345678?text="))
    }

    @Test
    fun bangladeshGeoDirectoryContainsAllEightDivisionsSixtyFourDistrictsAndElevenCountries() {
        assertEquals(11, SoulLocations.countries.size)
        assertEquals(8, SoulLocations.bdDistrictsByDivision.size)
        assertEquals(64, SoulLocations.districtsFor("ALL").size)
    }

    @Test
    fun anonymousPiiDetectorWarnsOnPhoneOrEmailAndValidatesLiveClassAndVideoCourses() {
        assertTrue(SoulValidators.detectPossiblePiiInAnonymousMessage("Call me at 01712345678 please"))
        assertTrue(SoulValidators.detectPossiblePiiInAnonymousMessage("My mail is test@example.com"))
        assertFalse(SoulValidators.detectPossiblePiiInAnonymousMessage("I want help staying consistent with Salah and study."))

        assertTrue(
            SoulValidators.validateLiveClassDraft(
                titleEn = "Weekly Recovery Q&A",
                titleBn = "সাপ্তাহিক প্রশ্নোত্তর",
                instructorName = "Ustadh Tariq",
                durationMinutes = 60,
                joinUrl = "https://www.youtube.com/live/dQw4w9WgXcQ",
                replayYoutubeUrl = "https://youtu.be/dQw4w9WgXcQ"
            ).isValid
        )
        assertFalse(
            SoulValidators.validateLiveClassDraft(
                titleEn = "Live Talk",
                titleBn = "লাইভ ক্লাস",
                instructorName = "Ustadh",
                durationMinutes = 60,
                joinUrl = "http://insecure.example.com",
                replayYoutubeUrl = ""
            ).isValid
        )
        assertTrue(
            SoulValidators.validateCourseDraft(
                titleEn = "Discipline Video Track",
                titleBn = "শৃঙ্খলা ভিডিও কোর্স",
                lessons = listOf(SoulLesson("l1", "Day 1", "দিন ১", youtubeUrl = "https://youtu.be/dQw4w9WgXcQ")),
                estimatedMinutes = 40,
                youtubeUrl = "https://www.youtube.com/watch?v=dQw4w9WgXcQ"
            ).isValid
        )
        assertFalse(
            SoulValidators.validateCourseDraft(
                titleEn = "Bad Video",
                titleBn = "ভুল ভিডিও",
                lessons = listOf(SoulLesson("l1", "Day 1", "দিন ১")),
                estimatedMinutes = 40,
                youtubeUrl = "http://not-https.com/video"
            ).isValid
        )
    }
}
