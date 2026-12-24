package com.example.campus

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.HikmatixApp
import com.example.protection.PermissionHelper
import com.example.protection.UsageStatsHelper
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CampusUiState(
    val role: CampusRole = CampusRole.NONE,
    val institution: InstitutionDoc? = null,
    val staffInstitutions: List<InstitutionDoc> = emptyList(),
    val classes: List<InstitutionClassDoc> = emptyList(),
    val students: List<InstitutionStudentDoc> = emptyList(),
    val studentSelf: InstitutionStudentDoc? = null,
    val notices: List<InstitutionNoticeDoc> = emptyList(),
    val exceptions: List<InstitutionExceptionDoc> = emptyList(),
    val lookupInstitution: InstitutionCodeDoc? = null,
    val lookupClasses: List<InstitutionClassDoc> = emptyList(),
    val summary: CampusComplianceSummary = CampusComplianceSummary(),
    val isBusy: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null
)

class InstitutionViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as HikmatixApp
    private val localRepo = app.repository
    private val campusRepo = InstitutionRepository(application)

    private val _uiState = MutableStateFlow(CampusUiState())
    val uiState: StateFlow<CampusUiState> = _uiState.asStateFlow()

    private var instJob: Job? = null
    private var classesJob: Job? = null
    private var studentsJob: Job? = null
    private var studentSelfJob: Job? = null
    private var noticesJob: Job? = null
    private var exceptionsJob: Job? = null
    private var staffListJob: Job? = null

    private var activeObservedKey: String = ""
    private var lastStaffSyncSignature: String = ""

    init {
        viewModelScope.launch {
            localRepo.settingsFlow.collectLatest { settings ->
                val role = CampusRole.fromCode(settings.campusRole)
                val instId = settings.campusInstId
                _uiState.update { it.copy(role = role) }
                val key = "${role.code}:$instId:${currentUid()}"
                if (key != activeObservedKey) {
                    activeObservedKey = key
                    rebindListeners(role, instId)
                }
            }
        }
    }

    private fun currentUid(): String = Firebase.auth.currentUser?.uid.orEmpty()
    private fun currentDisplayName(): String =
        Firebase.auth.currentUser?.displayName?.takeIf { it.isNotBlank() } ?: "Member"

    private fun cancelDetailListeners() {
        instJob?.cancel()
        classesJob?.cancel()
        studentsJob?.cancel()
        studentSelfJob?.cancel()
        noticesJob?.cancel()
        exceptionsJob?.cancel()
    }

    private fun rebindListeners(role: CampusRole, instId: String) {
        cancelDetailListeners()
        staffListJob?.cancel()
        val uid = currentUid()
        if (uid.isBlank()) return

        if (role == CampusRole.NONE) {
            // Silently discover if user already administers/teaches an institution
            staffListJob = viewModelScope.launch {
                campusRepo.observeStaffInstitutions(uid).collectLatest { list ->
                    _uiState.update { it.copy(staffInstitutions = list) }
                }
            }
            return
        }

        if (instId.isBlank()) return

        instJob = viewModelScope.launch {
            campusRepo.observeInstitution(instId).collectLatest { inst ->
                _uiState.update { it.copy(institution = inst) }
                if (inst != null) {
                    if (role == CampusRole.INSTITUTION_ADMIN && inst.adminUid == uid) {
                        val sig = inst.staffUids.sorted().joinToString(",")
                        if (lastStaffSyncSignature.isNotEmpty() && lastStaffSyncSignature != sig) {
                            campusRepo.syncStaffUidsAcrossSubcollections(inst.instId, inst.staffUids)
                        }
                        lastStaffSyncSignature = sig
                    }
                    syncEffectivePolicyIfStudent()
                }
            }
        }

        classesJob = viewModelScope.launch {
            campusRepo.observeClasses(instId).collectLatest { classes ->
                _uiState.update { it.copy(classes = classes) }
                syncEffectivePolicyIfStudent()
            }
        }

        noticesJob = viewModelScope.launch {
            campusRepo.observeNotices(instId).collectLatest { notices ->
                _uiState.update { it.copy(notices = notices) }
            }
        }

        if (role.isStaff) {
            studentsJob = viewModelScope.launch {
                campusRepo.observeStudentsForStaff(instId, uid).collectLatest { students ->
                    _uiState.update { state ->
                        state.copy(
                            students = students,
                            summary = InstitutionPolicyEngine.computeComplianceSummary(
                                students = students,
                                pendingExceptions = state.exceptions,
                                nowMillis = System.currentTimeMillis()
                            )
                        )
                    }
                }
            }
            exceptionsJob = viewModelScope.launch {
                campusRepo.observeExceptionsForStaff(instId, uid).collectLatest { excs ->
                    _uiState.update { state ->
                        state.copy(
                            exceptions = excs,
                            summary = InstitutionPolicyEngine.computeComplianceSummary(
                                students = state.students,
                                pendingExceptions = excs,
                                nowMillis = System.currentTimeMillis()
                            )
                        )
                    }
                }
            }
        } else if (role == CampusRole.STUDENT) {
            studentSelfJob = viewModelScope.launch {
                campusRepo.observeSingleStudent(instId, uid).collectLatest { self ->
                    _uiState.update { it.copy(studentSelf = self) }
                    syncEffectivePolicyIfStudent()
                }
            }
            exceptionsJob = viewModelScope.launch {
                campusRepo.observeExceptionsForStudent(instId, uid).collectLatest { excs ->
                    _uiState.update { it.copy(exceptions = excs) }
                }
            }
        }
    }

    private suspend fun syncEffectivePolicyIfStudent() {
        val state = _uiState.value
        if (state.role != CampusRole.STUDENT) return
        val inst = state.institution ?: return
        val self = state.studentSelf
        val classDoc = state.classes.firstOrNull { it.classId == self?.classId }
        val effective = InstitutionPolicyEngine.mergeEffectivePolicy(inst, classDoc, self)
        localRepo.applyCampusPolicySnapshot(
            instId = effective.instId,
            instName = effective.instName,
            instType = effective.instType,
            classId = effective.classId,
            className = effective.className,
            rollNumber = self?.rollNumber.orEmpty(),
            protectionLocked = effective.protectionLocked,
            adultBlockForced = effective.adultBlockForced,
            reelsBlockForced = effective.reelsBlockForced,
            youtubeStudyForced = effective.youtubeStudyForced,
            examLockActive = effective.examLockActive,
            examLockUntilMillis = effective.examLockUntilMillis,
            examLockLabel = effective.examLockLabel,
            scheduleEnabled = effective.scheduleEnabled,
            scheduleStartMinute = effective.scheduleStartMinute,
            scheduleEndMinute = effective.scheduleEndMinute,
            scheduleDays = effective.scheduleDays,
            dailyLimitMinutes = effective.dailyLimitMinutes,
            blockedDomains = effective.blockedDomains,
            blockedPackages = effective.blockedAppPackages,
            individualPaused = effective.individualPaused,
            approvedExceptionUntilMillis = effective.approvedExceptionUntilMillis,
            lastNoticeTitle = effective.noticeTitle,
            lastNoticeMessage = effective.noticeMessage,
            extendedPolicies = effective.extendedPolicies
        )
    }

    fun clearMessages() {
        _uiState.update { it.copy(statusMessage = null, errorMessage = null) }
    }

    fun activateExistingStaffInstitution(inst: InstitutionDoc) {
        val uid = currentUid()
        if (uid.isBlank()) return
        val role = if (inst.adminUid == uid) CampusRole.INSTITUTION_ADMIN else CampusRole.TEACHER
        viewModelScope.launch {
            localRepo.setCampusIdentity(
                role = role.code,
                instId = inst.instId,
                instName = inst.name,
                instType = inst.type,
                classId = "",
                className = "",
                rollNumber = ""
            )
            _uiState.update { it.copy(statusMessage = "Opened ${inst.name}") }
        }
    }

    fun createInstitution(name: String, type: InstitutionType, city: String) {
        val uid = currentUid()
        if (uid.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Please sign in with Google first.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null, statusMessage = null) }
            campusRepo.createInstitution(
                adminUid = uid,
                adminName = currentDisplayName(),
                name = name,
                type = type,
                city = city
            ).onSuccess { inst ->
                localRepo.setCampusIdentity(
                    role = CampusRole.INSTITUTION_ADMIN.code,
                    instId = inst.instId,
                    instName = inst.name,
                    instType = inst.type,
                    classId = "",
                    className = "",
                    rollNumber = ""
                )
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        institution = inst,
                        statusMessage = "Institution created! Share Join Code ${inst.joinCode} with students."
                    )
                }
            }.onFailure { err ->
                _uiState.update { it.copy(isBusy = false, errorMessage = err.message ?: "Could not create institution.") }
            }
        }
    }

    fun lookupCampusCode(rawCode: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null, lookupInstitution = null, lookupClasses = emptyList()) }
            campusRepo.lookupCode(rawCode).onSuccess { codeDoc ->
                val classes = if (codeDoc.role == CampusRole.STUDENT.code) {
                    campusRepo.fetchClassesOnce(codeDoc.instId).getOrDefault(emptyList())
                } else emptyList()
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        lookupInstitution = codeDoc,
                        lookupClasses = classes,
                        statusMessage = "Found ${codeDoc.instName}"
                    )
                }
            }.onFailure { err ->
                _uiState.update { it.copy(isBusy = false, errorMessage = err.message ?: "Code lookup failed.") }
            }
        }
    }

    fun joinAsTeacher(rawCode: String) {
        val uid = currentUid()
        if (uid.isBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null) }
            campusRepo.joinAsTeacher(uid, rawCode).onSuccess { inst ->
                val role = if (inst.adminUid == uid) CampusRole.INSTITUTION_ADMIN else CampusRole.TEACHER
                localRepo.setCampusIdentity(
                    role = role.code,
                    instId = inst.instId,
                    instName = inst.name,
                    instType = inst.type,
                    classId = "",
                    className = "",
                    rollNumber = ""
                )
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        lookupInstitution = null,
                        institution = inst,
                        statusMessage = "Joined ${inst.name} as Staff! Ask Principal to sync if student list is empty."
                    )
                }
            }.onFailure { err ->
                _uiState.update { it.copy(isBusy = false, errorMessage = err.message ?: "Failed to join as teacher.") }
            }
        }
    }

    fun enrollAsStudent(
        rawCode: String,
        studentName: String,
        rollNumber: String,
        classDoc: InstitutionClassDoc?,
        guardianConsentGiven: Boolean
    ) {
        val uid = currentUid()
        if (uid.isBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null) }
            val accEnabled = PermissionHelper.isAccessibilityEnabled(app)
            campusRepo.enrollAsStudent(
                studentUid = uid,
                studentName = studentName.ifBlank { currentDisplayName() },
                rollNumber = rollNumber,
                rawCode = rawCode,
                classDoc = classDoc,
                guardianConsentGiven = guardianConsentGiven,
                accessibilityEnabled = accEnabled
            ).onSuccess { (inst, student) ->
                localRepo.setCampusIdentity(
                    role = CampusRole.STUDENT.code,
                    instId = inst.instId,
                    instName = inst.name,
                    instType = inst.type,
                    classId = student.classId,
                    className = student.className,
                    rollNumber = student.rollNumber
                )
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        lookupInstitution = null,
                        lookupClasses = emptyList(),
                        institution = inst,
                        studentSelf = student,
                        statusMessage = "Enrolled in ${inst.name} (${student.className})."
                    )
                }
                syncEffectivePolicyIfStudent()
            }.onFailure { err ->
                _uiState.update { it.copy(isBusy = false, errorMessage = err.message ?: "Enrollment failed.") }
            }
        }
    }

    fun syncStaffAccess() {
        val inst = _uiState.value.institution ?: return
        if (inst.adminUid != currentUid()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null) }
            campusRepo.syncStaffUidsAcrossSubcollections(inst.instId, inst.staffUids)
                .onSuccess { count ->
                    _uiState.update {
                        it.copy(isBusy = false, statusMessage = "Staff permissions synced across $count record(s).")
                    }
                }.onFailure { err ->
                    _uiState.update { it.copy(isBusy = false, errorMessage = err.message ?: "Sync failed.") }
                }
        }
    }

    fun setExamLock(active: Boolean, durationMinutes: Int, label: String = "Exam Focus Lock") {
        val inst = _uiState.value.institution ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null) }
            campusRepo.setExamLock(inst.instId, active, durationMinutes, label)
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            statusMessage = if (active) {
                                "Exam Lock activated for ${InstitutionPolicyEngine.formatDurationShort(durationMinutes)}!"
                            } else {
                                "Exam Lock turned off."
                            }
                        )
                    }
                }.onFailure { err ->
                    _uiState.update { it.copy(isBusy = false, errorMessage = err.message ?: "Failed to update Exam Lock.") }
                }
        }
    }

    fun updateGlobalPolicy(updates: Map<String, Any>, message: String = "Campus policy updated.") {
        val inst = _uiState.value.institution ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null) }
            campusRepo.updateInstitutionPolicy(inst.instId, updates)
                .onSuccess { _uiState.update { it.copy(isBusy = false, statusMessage = message) } }
                .onFailure { err -> _uiState.update { it.copy(isBusy = false, errorMessage = err.message ?: "Policy update failed.") } }
        }
    }

    fun createClass(name: String, teacherName: String) {
        val inst = _uiState.value.institution ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null) }
            campusRepo.createClass(inst, name, teacherName)
                .onSuccess { cls -> _uiState.update { it.copy(isBusy = false, statusMessage = "Created ${cls.name}") } }
                .onFailure { err -> _uiState.update { it.copy(isBusy = false, errorMessage = err.message ?: "Could not create class.") } }
        }
    }

    fun toggleClassExamLock(classDoc: InstitutionClassDoc, active: Boolean, durationMinutes: Int = 60) {
        val inst = _uiState.value.institution ?: return
        viewModelScope.launch {
            campusRepo.toggleClassExamLock(inst.instId, classDoc.classId, active, durationMinutes)
                .onSuccess {
                    _uiState.update {
                        it.copy(statusMessage = "${classDoc.name}: ${if (active) "Exam Lock ON" else "Exam Lock OFF"}")
                    }
                }.onFailure { err ->
                    _uiState.update { it.copy(errorMessage = err.message ?: "Could not update class lock.") }
                }
        }
    }

    fun deleteClass(classDoc: InstitutionClassDoc) {
        val inst = _uiState.value.institution ?: return
        viewModelScope.launch {
            campusRepo.deleteClass(inst.instId, classDoc.classId)
                .onSuccess { _uiState.update { it.copy(statusMessage = "Deleted ${classDoc.name}") } }
                .onFailure { err -> _uiState.update { it.copy(errorMessage = err.message ?: "Failed to delete class.") } }
        }
    }

    fun toggleStudentPause(student: InstitutionStudentDoc) {
        val inst = _uiState.value.institution ?: return
        val next = !student.individualPaused
        viewModelScope.launch {
            campusRepo.setStudentPaused(inst.instId, student.studentUid, next)
                .onSuccess {
                    _uiState.update {
                        it.copy(statusMessage = "${student.studentName}: ${if (next) "Paused" else "Resumed"}")
                    }
                }.onFailure { err ->
                    _uiState.update { it.copy(errorMessage = err.message ?: "Could not update student.") }
                }
        }
    }

    fun removeStudent(student: InstitutionStudentDoc) {
        val inst = _uiState.value.institution ?: return
        viewModelScope.launch {
            campusRepo.removeStudent(inst.instId, student.studentUid)
                .onSuccess { _uiState.update { it.copy(statusMessage = "Removed ${student.studentName}") } }
                .onFailure { err -> _uiState.update { it.copy(errorMessage = err.message ?: "Remove failed.") } }
        }
    }

    fun broadcastNotice(title: String, body: String, priority: NoticePriority, targetClassId: String = "") {
        val inst = _uiState.value.institution ?: return
        val uid = currentUid()
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null) }
            campusRepo.broadcastNotice(inst, uid, currentDisplayName(), title, body, targetClassId, priority)
                .onSuccess { _uiState.update { it.copy(isBusy = false, statusMessage = "Notice broadcast to campus.") } }
                .onFailure { err -> _uiState.update { it.copy(isBusy = false, errorMessage = err.message ?: "Failed to send notice.") } }
        }
    }

    fun deleteNotice(notice: InstitutionNoticeDoc) {
        val inst = _uiState.value.institution ?: return
        viewModelScope.launch {
            campusRepo.deleteNotice(inst.instId, notice.noticeId)
                .onFailure { err -> _uiState.update { it.copy(errorMessage = err.message ?: "Failed to delete notice.") } }
        }
    }

    fun submitExceptionRequest(reason: String, requestedMinutes: Int) {
        val inst = _uiState.value.institution ?: return
        val self = _uiState.value.studentSelf ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null) }
            campusRepo.submitExceptionRequest(inst.instId, self, reason, requestedMinutes)
                .onSuccess { _uiState.update { it.copy(isBusy = false, statusMessage = "Temporary pass request sent to staff.") } }
                .onFailure { err -> _uiState.update { it.copy(isBusy = false, errorMessage = err.message ?: "Could not submit request.") } }
        }
    }

    fun reviewException(request: InstitutionExceptionDoc, approve: Boolean) {
        val inst = _uiState.value.institution ?: return
        viewModelScope.launch {
            campusRepo.reviewExceptionRequest(inst.instId, request, approve, currentUid(), currentDisplayName())
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            statusMessage = if (approve) {
                                "Approved ${request.requestedMinutes}m pass for ${request.studentName}"
                            } else {
                                "Declined request from ${request.studentName}"
                            }
                        )
                    }
                }.onFailure { err ->
                    _uiState.update { it.copy(errorMessage = err.message ?: "Review failed.") }
                }
        }
    }

    fun publishOrSyncStudentTelemetry() {
        val uid = currentUid()
        if (uid.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            val s = localRepo.getSettingsSnapshot()
            if (CampusRole.fromCode(s.campusRole) != CampusRole.STUDENT || s.campusInstId.isBlank()) return@launch
            val screenMins = UsageStatsHelper.getUsageForDay(app, 0)
                .filter { it.packageName != app.packageName }
                .sumOf { it.durationMinutes }
                .coerceIn(0, 1440)
            val blockedAttempts = localRepo.recentProtectionEventsFlow.first().size.coerceIn(0, 1_000_000)
            val accEnabled = PermissionHelper.isAccessibilityEnabled(app)
            campusRepo.pushStudentTelemetry(s.campusInstId, uid, screenMins, blockedAttempts, accEnabled)
        }
    }

    fun leaveOrExitCampusRole() {
        viewModelScope.launch {
            val s = localRepo.getSettingsSnapshot()
            val role = CampusRole.fromCode(s.campusRole)
            val now = System.currentTimeMillis()
            if (role == CampusRole.STUDENT) {
                val effective = EffectiveCampusPolicy(
                    instId = s.campusInstId,
                    protectionLocked = s.campusProtectionLocked,
                    examLockActive = s.campusExamLockActive,
                    examLockUntilMillis = s.campusExamLockUntilMillis
                )
                if (!InstitutionPolicyEngine.canStudentLeave(effective, now)) {
                    _uiState.update {
                        it.copy(errorMessage = "Locked by your institution policy or active Exam Lock. Ask your Teacher/Principal to release.")
                    }
                    return@launch
                }
            }
            localRepo.clearCampusMode()
            _uiState.update { CampusUiState(statusMessage = "Exited Campus Mode.") }
        }
    }

    override fun onCleared() {
        cancelDetailListeners()
        staffListJob?.cancel()
        super.onCleared()
    }
}
