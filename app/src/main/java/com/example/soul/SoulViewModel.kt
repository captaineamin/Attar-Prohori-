package com.example.soul

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SoulUiState(
    val courses: List<SoulCourseDoc> = SoulCatalogSeed.defaultCourses(),
    val customCourses: List<SoulCourseDoc> = emptyList(),
    val liveClasses: List<SoulLiveClassDoc> = emptyList(),
    val progressByCourse: Map<String, SoulCourseProgressDoc> = emptyMap(),
    val verifiedScholars: List<SoulScholarDoc> = emptyList(),
    val myScholarApplications: List<SoulScholarDoc> = emptyList(),
    val allScholarsAdmin: List<SoulScholarDoc> = emptyList(),
    val myRequests: List<SoulSupportRequestDoc> = emptyList(),
    val assignedRequestsForScholar: List<SoulSupportRequestDoc> = emptyList(),
    val allRequestsAdmin: List<SoulSupportRequestDoc> = emptyList(),
    val activeChatMessages: List<SoulSupportMessageDoc> = emptyList(),
    val isBusy: Boolean = false,
    val statusMessage: String? = null
) {
    val activeCourses: List<SoulCourseDoc>
        get() = courses.filter { it.active }

    val activeLiveCount: Int
        get() = liveClasses.count { it.active && it.resolvedStatus() == LiveClassStatus.LIVE }

    val totalCompletedLessons: Int
        get() = progressByCourse.values.sumOf { it.completedLessonIds.size }

    val totalLessonsAvailable: Int
        get() = activeCourses.sumOf { it.parsedLessons().size }

    val pendingScholarCount: Int
        get() = allScholarsAdmin.count { it.resolvedStatus() == ScholarStatus.PENDING }

    val openRequestCount: Int
        get() = allRequestsAdmin.count {
            it.resolvedStatus() != RequestStatus.COMPLETED && it.resolvedStatus() != RequestStatus.CLOSED
        }

    val crisisRequestCount: Int
        get() = allRequestsAdmin.count {
            it.resolvedUrgency() == RequestUrgency.CRISIS_REFERRAL &&
                it.resolvedStatus() != RequestStatus.CLOSED &&
                it.resolvedStatus() != RequestStatus.COMPLETED
        }

    val totalSeededNotOverridden: Int
        get() {
            val customIds = customCourses.map { it.resolvedCourseId() }.toSet()
            return SoulCatalogSeed.defaultCourses().count { it.resolvedCourseId() !in customIds }
        }
}

class SoulViewModel(
    private val repository: SoulRepository,
    private val isAdmin: Boolean
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        SoulUiState(
            courses = SoulCatalogSeed.defaultCourses(),
            progressByCourse = repository.loadLocalProgress()
        )
    )
    val uiState: StateFlow<SoulUiState> = _uiState.asStateFlow()

    private var activeChatJob: Job? = null

    init {
        startListeners()
    }

    private fun startListeners() {
        viewModelScope.launch {
            repository.observeCourses().collect { remoteCourses ->
                val merged = (SoulCatalogSeed.defaultCourses() + remoteCourses)
                    .associateBy { it.resolvedCourseId() }
                    .values
                    .toList()
                _uiState.update {
                    it.copy(
                        customCourses = remoteCourses,
                        courses = merged
                    )
                }
            }
        }
        viewModelScope.launch {
            repository.observeLiveClasses().collect { live ->
                _uiState.update { it.copy(liveClasses = live) }
            }
        }
        viewModelScope.launch {
            repository.observeMyProgress().collect { remoteProgress ->
                _uiState.update { it.copy(progressByCourse = remoteProgress) }
            }
        }
        viewModelScope.launch {
            repository.observeVerifiedScholars().collect { scholars ->
                _uiState.update { it.copy(verifiedScholars = scholars) }
            }
        }
        viewModelScope.launch {
            repository.observeMyScholarApplications().collect { apps ->
                _uiState.update { it.copy(myScholarApplications = apps) }
            }
        }
        if (isAdmin) {
            viewModelScope.launch {
                repository.observeAllScholarsForAdmin().collect { all ->
                    _uiState.update { it.copy(allScholarsAdmin = all) }
                }
            }
        }
    }

    fun clearStatus() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    fun startObservingChat(requestId: String) {
        activeChatJob?.cancel()
        _uiState.update { it.copy(activeChatMessages = emptyList()) }
        activeChatJob = viewModelScope.launch {
            repository.observeRequestMessages(requestId).collect { msgs ->
                _uiState.update { it.copy(activeChatMessages = msgs) }
            }
        }
    }

    fun stopObservingChat() {
        activeChatJob?.cancel()
        activeChatJob = null
        _uiState.update { it.copy(activeChatMessages = emptyList()) }
    }

    fun toggleLessonComplete(courseId: String, lessonId: String) {
        val currentDoc = _uiState.value.progressByCourse[courseId]
            ?: SoulCourseProgressDoc(courseId = courseId)
        val nextLessons = currentDoc.completedLessonIds.toMutableList().apply {
            if (contains(lessonId)) remove(lessonId) else add(lessonId)
        }
        val nextDoc = currentDoc.copy(completedLessonIds = nextLessons)
        _uiState.update {
            it.copy(progressByCourse = it.progressByCourse + (courseId to nextDoc))
        }
        viewModelScope.launch {
            val res = repository.saveCourseProgress(courseId, nextLessons, currentDoc.reflectionNote)
            if (res.isFailure) {
                _uiState.update {
                    it.copy(statusMessage = "অফলাইনে সংরক্ষিত (সিঙ্ক অপেক্ষমাণ) / Saved offline (sync pending).")
                }
            }
        }
    }

    fun saveReflectionNote(courseId: String, note: String) {
        val currentDoc = _uiState.value.progressByCourse[courseId]
            ?: SoulCourseProgressDoc(courseId = courseId)
        val nextDoc = currentDoc.copy(reflectionNote = note.take(1000))
        _uiState.update {
            it.copy(progressByCourse = it.progressByCourse + (courseId to nextDoc))
        }
        viewModelScope.launch {
            val res = repository.saveCourseProgress(courseId, currentDoc.completedLessonIds, note)
            _uiState.update {
                it.copy(
                    statusMessage = if (res.isSuccess) {
                        "নোট গোপনে সংরক্ষিত হয়েছে / Reflection saved privately."
                    } else {
                        "অফলাইনে সংরক্ষিত (সিঙ্ক অপেক্ষমাণ) / Saved offline (sync pending)."
                    }
                )
            }
        }
    }

    fun submitScholarApplication(
        name: String,
        title: String,
        credentials: String,
        bio: String,
        countryCode: String,
        countryName: String,
        division: String,
        district: String,
        upazila: String,
        unionName: String,
        address: String,
        phoneNumber: String,
        whatsappNumber: String,
        publicContactConsent: Boolean,
        languages: List<String>,
        domains: List<String>,
        modes: List<String>,
        availability: String,
        contactHint: String,
        assignedUid: String = "",
        verifyImmediatelyAsAdmin: Boolean = false,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, statusMessage = null) }
            val res = repository.submitScholarApplicationOrCreate(
                name = name,
                title = title,
                credentials = credentials,
                bio = bio,
                countryCode = countryCode,
                countryName = countryName,
                division = division,
                district = district,
                upazila = upazila,
                unionName = unionName,
                address = address,
                phoneNumber = phoneNumber,
                whatsappNumber = whatsappNumber,
                publicContactConsent = publicContactConsent,
                languages = languages,
                domains = domains,
                modes = modes,
                availability = availability,
                contactHint = contactHint,
                assignedUid = assignedUid,
                verifyImmediatelyAsAdmin = verifyImmediatelyAsAdmin
            )
            _uiState.update {
                it.copy(
                    isBusy = false,
                    statusMessage = res.fold(
                        onSuccess = {
                            if (verifyImmediatelyAsAdmin && isAdmin) {
                                "যাচাইকৃত আলেম নেটওয়ার্কে যুক্ত হয়েছে / Verified scholar published."
                            } else {
                                "আবেদন জমা হয়েছে! Admin যাচাইয়ের পর তালিকাভুক্ত হবে / Application submitted for review."
                            }
                        },
                        onFailure = { err -> err.message ?: "Could not submit scholar application." }
                    )
                )
            }
            if (res.isSuccess) onDone()
        }
    }

    fun adminUpdateScholarDetails(
        scholarId: String,
        name: String,
        title: String,
        credentials: String,
        bio: String,
        countryCode: String,
        countryName: String,
        division: String,
        district: String,
        upazila: String,
        unionName: String,
        address: String,
        phoneNumber: String,
        whatsappNumber: String,
        publicContactConsent: Boolean,
        languages: List<String>,
        domains: List<String>,
        modes: List<String>,
        availability: String,
        contactHint: String,
        assignedUid: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, statusMessage = null) }
            val res = repository.adminUpdateScholarDetails(
                scholarId = scholarId,
                name = name,
                title = title,
                credentials = credentials,
                bio = bio,
                countryCode = countryCode,
                countryName = countryName,
                division = division,
                district = district,
                upazila = upazila,
                unionName = unionName,
                address = address,
                phoneNumber = phoneNumber,
                whatsappNumber = whatsappNumber,
                publicContactConsent = publicContactConsent,
                languages = languages,
                domains = domains,
                modes = modes,
                availability = availability,
                contactHint = contactHint,
                assignedUid = assignedUid
            )
            _uiState.update {
                it.copy(
                    isBusy = false,
                    statusMessage = if (res.isSuccess) {
                        "Scholar profile & contact updated."
                    } else {
                        res.exceptionOrNull()?.message ?: "Update failed."
                    }
                )
            }
            if (res.isSuccess) onDone()
        }
    }

    fun submitSupportRequest(
        realName: String?,
        useAnonymousAlias: Boolean,
        domain: SoulDomain,
        scholarId: String,
        scholarName: String,
        unionLocationSummary: String,
        preferredMode: ConsultationMode,
        preferredTime: String,
        message: String,
        consentToShare: Boolean,
        urgencyLevel: RequestUrgency,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, statusMessage = null) }
            val res = repository.submitSupportRequest(
                realName = realName,
                useAnonymousAlias = useAnonymousAlias,
                domain = domain,
                scholarId = scholarId,
                scholarName = scholarName,
                unionLocationSummary = unionLocationSummary,
                preferredMode = preferredMode,
                preferredTime = preferredTime,
                message = message,
                consentToShare = consentToShare,
                urgencyLevel = urgencyLevel
            )
            _uiState.update {
                it.copy(
                    isBusy = false,
                    statusMessage = res.fold(
                        onSuccess = {
                            "অনুরোধ নিরাপদে পাঠানো হয়েছে / Request submitted privately."
                        },
                        onFailure = { err -> err.message ?: "Could not send request." }
                    )
                )
            }
            if (res.isSuccess) onDone()
        }
    }

    fun closeMySupportRequest(requestId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            val res = repository.closeMySupportRequest(requestId)
            _uiState.update {
                it.copy(
                    isBusy = false,
                    statusMessage = if (res.isSuccess) "অনুরোধ বন্ধ হয়েছে / Request closed." else res.exceptionOrNull()?.message
                )
            }
        }
    }

    fun deleteMySupportRequest(requestId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            val res = repository.deleteMySupportRequest(requestId)
            _uiState.update {
                it.copy(
                    isBusy = false,
                    statusMessage = if (res.isSuccess) "অনুরোধ মুছে ফেলা হয়েছে / Request deleted." else res.exceptionOrNull()?.message
                )
            }
        }
    }

    fun scholarUpdateAssignedRequest(
        requestId: String,
        status: RequestStatus,
        preferredTime: String,
        reply: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            val res = repository.scholarUpdateAssignedRequest(requestId, status, preferredTime, reply)
            _uiState.update {
                it.copy(
                    isBusy = false,
                    statusMessage = if (res.isSuccess) {
                        "উত্তর পাঠানো হয়েছে / Scholar response saved."
                    } else {
                        res.exceptionOrNull()?.message
                    }
                )
            }
            if (res.isSuccess) onDone()
        }
    }

    fun sendChatMessage(
        requestId: String,
        senderRole: String,
        senderLabel: String,
        text: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val res = repository.sendRequestMessage(requestId, senderRole, senderLabel, text)
            if (res.isSuccess) {
                onDone()
            } else {
                _uiState.update { it.copy(statusMessage = res.exceptionOrNull()?.message ?: "Could not send message.") }
            }
        }
    }

    fun adminUpdateScholarStatus(scholarId: String, status: ScholarStatus, active: Boolean) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            val res = repository.adminUpdateScholarStatus(scholarId, status, active)
            _uiState.update {
                it.copy(
                    isBusy = false,
                    statusMessage = if (res.isSuccess) "Scholar status updated to ${status.labelEn}." else res.exceptionOrNull()?.message
                )
            }
        }
    }

    fun adminDeleteScholar(scholarId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            val res = repository.deleteScholar(scholarId)
            _uiState.update {
                it.copy(
                    isBusy = false,
                    statusMessage = if (res.isSuccess) "Scholar record removed." else res.exceptionOrNull()?.message
                )
            }
        }
    }

    fun adminUpdateSupportRequest(
        requestId: String,
        status: RequestStatus,
        assignedScholar: SoulScholarDoc?,
        preferredTime: String,
        reply: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            val res = repository.adminUpdateSupportRequest(requestId, status, assignedScholar, preferredTime, reply)
            _uiState.update {
                it.copy(
                    isBusy = false,
                    statusMessage = if (res.isSuccess) "Guidance request updated." else res.exceptionOrNull()?.message
                )
            }
            if (res.isSuccess) onDone()
        }
    }

    fun adminSaveCourse(
        existingCourseId: String?,
        domain: SoulDomain,
        titleEn: String,
        titleBn: String,
        summaryEn: String,
        summaryBn: String,
        level: String,
        estimatedMinutes: Int,
        youtubeUrl: String,
        lessons: List<SoulLesson>,
        active: Boolean = true,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            val res = repository.adminSaveCourse(
                existingCourseId = existingCourseId,
                domain = domain,
                titleEn = titleEn,
                titleBn = titleBn,
                summaryEn = summaryEn,
                summaryBn = summaryBn,
                level = level,
                estimatedMinutes = estimatedMinutes,
                youtubeUrl = youtubeUrl,
                lessons = lessons,
                active = active
            )
            _uiState.update {
                it.copy(
                    isBusy = false,
                    statusMessage = if (res.isSuccess) {
                        if (existingCourseId.isNullOrBlank()) "New video course published!" else "Course updated!"
                    } else res.exceptionOrNull()?.message
                )
            }
            if (res.isSuccess) onDone()
        }
    }

    fun adminToggleCourseActive(courseId: String, active: Boolean) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            val res = repository.adminToggleCourseActive(courseId, active)
            _uiState.update {
                it.copy(
                    isBusy = false,
                    statusMessage = if (res.isSuccess) "Course visibility updated." else res.exceptionOrNull()?.message
                )
            }
        }
    }

    fun adminDeleteCourse(courseId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            val res = repository.adminDeleteCourse(courseId)
            _uiState.update {
                it.copy(
                    isBusy = false,
                    statusMessage = if (res.isSuccess) "Custom course removed." else res.exceptionOrNull()?.message
                )
            }
        }
    }

    fun adminSaveLiveClass(
        existingClassId: String?,
        domain: SoulDomain,
        titleEn: String,
        titleBn: String,
        descriptionEn: String,
        descriptionBn: String,
        instructorName: String,
        scholarId: String,
        scheduledAtMillis: Long,
        durationMinutes: Int,
        status: LiveClassStatus,
        joinUrl: String,
        replayYoutubeUrl: String,
        active: Boolean = true,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            val res = repository.adminSaveLiveClass(
                existingClassId = existingClassId,
                domain = domain,
                titleEn = titleEn,
                titleBn = titleBn,
                descriptionEn = descriptionEn,
                descriptionBn = descriptionBn,
                instructorName = instructorName,
                scholarId = scholarId,
                scheduledAtMillis = scheduledAtMillis,
                durationMinutes = durationMinutes,
                status = status,
                joinUrl = joinUrl,
                replayYoutubeUrl = replayYoutubeUrl,
                active = active
            )
            _uiState.update {
                it.copy(
                    isBusy = false,
                    statusMessage = if (res.isSuccess) {
                        if (existingClassId.isNullOrBlank()) "Live class scheduled!" else "Live class updated!"
                    } else res.exceptionOrNull()?.message
                )
            }
            if (res.isSuccess) onDone()
        }
    }

    fun adminUpdateLiveClassStatus(classId: String, status: LiveClassStatus, active: Boolean = true) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            val res = repository.adminUpdateLiveClassStatus(classId, status, active)
            _uiState.update {
                it.copy(
                    isBusy = false,
                    statusMessage = if (res.isSuccess) "Live class status set to ${status.labelEn}." else res.exceptionOrNull()?.message
                )
            }
        }
    }

    fun adminDeleteLiveClass(classId: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            val res = repository.adminDeleteLiveClass(classId)
            _uiState.update {
                it.copy(
                    isBusy = false,
                    statusMessage = if (res.isSuccess) "Live class deleted." else res.exceptionOrNull()?.message
                )
            }
        }
    }

    companion object {
        fun create(context: Context, userId: String, isAdmin: Boolean): SoulViewModel {
            return SoulViewModel(
                repository = SoulRepository(
                    context = context.applicationContext,
                    userId = userId,
                    isAdmin = isAdmin
                ),
                isAdmin = isAdmin
            )
        }
    }
}
