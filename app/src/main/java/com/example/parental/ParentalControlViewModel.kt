package com.example.parental

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.HikmatixApp
import com.example.data.local.GuardSettingsState
import com.example.engine.AdultFilterEngine
import com.example.protection.UsageStatsHelper
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

data class ParentalControlUiState(
    val signedInUid: String = "",
    val signedInName: String = "",
    val linkedChildren: List<ParentalLinkDoc> = emptyList(),
    val childRemoteLink: ParentalLinkDoc? = null,
    val selectedChildUid: String = "",
    val isBusy: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null,
    val childSessionUnlocked: Boolean = false
)

class ParentalControlViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as HikmatixApp
    private val localRepo = app.repository
    private val remoteRepo = ParentalControlRepository(application)

    private val _uiState = MutableStateFlow(ParentalControlUiState())
    val uiState: StateFlow<ParentalControlUiState> = _uiState.asStateFlow()

    private var parentChildrenJob: Job? = null
    private var childLinkJob: Job? = null

    private val authListener = FirebaseAuth.AuthStateListener { auth ->
        val user = auth.currentUser
        _uiState.value = _uiState.value.copy(
            signedInUid = user?.uid.orEmpty(),
            signedInName = user?.displayName?.takeIf { it.isNotBlank() }
                ?: user?.email?.substringBefore('@')
                ?: "User"
        )
        attachCloudListeners()
    }

    init {
        runCatching { Firebase.auth.addAuthStateListener(authListener) }
        val user = runCatching { Firebase.auth.currentUser }.getOrNull()
        _uiState.value = _uiState.value.copy(
            signedInUid = user?.uid.orEmpty(),
            signedInName = user?.displayName?.takeIf { it.isNotBlank() }
                ?: user?.email?.substringBefore('@')
                ?: "User"
        )
        viewModelScope.launch {
            localRepo.settingsFlow.collectLatest { settings ->
                if (!settings.isChildModeActive && _uiState.value.childSessionUnlocked) {
                    _uiState.value = _uiState.value.copy(childSessionUnlocked = false)
                }
                attachCloudListeners()
            }
        }
    }

    private fun attachCloudListeners() {
        viewModelScope.launch {
            val uid = _uiState.value.signedInUid
            val settings = localRepo.getSettingsSnapshot()
            if (uid.isBlank()) {
                parentChildrenJob?.cancel()
                childLinkJob?.cancel()
                return@launch
            }
            when (ParentalRole.fromCode(settings.parentalRole)) {
                ParentalRole.PARENT -> {
                    childLinkJob?.cancel()
                    if (parentChildrenJob?.isActive != true) {
                        parentChildrenJob = viewModelScope.launch {
                            remoteRepo.observeParentLinkedChildren(uid).collectLatest { children ->
                                val currentSelected = _uiState.value.selectedChildUid
                                val nextSelected = children.firstOrNull { it.childUid == currentSelected }?.childUid
                                    ?: children.firstOrNull()?.childUid.orEmpty()
                                _uiState.value = _uiState.value.copy(
                                    linkedChildren = children,
                                    selectedChildUid = nextSelected
                                )
                            }
                        }
                    }
                }
                ParentalRole.CHILD -> {
                    parentChildrenJob?.cancel()
                    if (childLinkJob?.isActive != true) {
                        childLinkJob = viewModelScope.launch {
                            remoteRepo.observeChildLink(uid).collectLatest { linkDoc ->
                                _uiState.value = _uiState.value.copy(childRemoteLink = linkDoc)
                                if (linkDoc != null) {
                                    localRepo.setChildPairingInfo(
                                        pairingCode = linkDoc.pairingCode.ifBlank { settings.childPairingCode },
                                        linkedParentUid = linkDoc.parentUid,
                                        linkedParentName = linkDoc.parentName
                                    )
                                    localRepo.applyChildParentalPolicy(
                                        protectionLocked = linkDoc.protectionLocked,
                                        forcedShield = linkDoc.blockAdultWebsitesForced,
                                        forcedReelsBlock = linkDoc.reelsBlockForced,
                                        forcedYouTubeStudy = linkDoc.youtubeStudyForced,
                                        instantLocked = linkDoc.instantLockActive,
                                        dailyLimitMinutes = linkDoc.dailyScreenLimitMinutes,
                                        bedtimeEnabled = linkDoc.bedtimeEnabled,
                                        bedtimeStartMinute = linkDoc.bedtimeStartMinute,
                                        bedtimeEndMinute = linkDoc.bedtimeEndMinute,
                                        blockedDomains = linkDoc.blockedDomains.toSet()
                                    )
                                }
                            }
                        }
                    }
                }
                ParentalRole.NONE -> {
                    parentChildrenJob?.cancel()
                    childLinkJob?.cancel()
                }
            }
        }
    }

    fun clearMessages() {
        _uiState.value = _uiState.value.copy(statusMessage = null, errorMessage = null)
    }

    fun selectRoleAsParent() {
        viewModelScope.launch {
            localRepo.setParentalRole(ParentalRole.PARENT.code)
            _uiState.value = _uiState.value.copy(
                statusMessage = "Parent Controller Mode activated. Enter your child's pairing code to link.",
                errorMessage = null
            )
            attachCloudListeners()
        }
    }

    fun activateChildMode(
        pin: String,
        protectionLocked: Boolean,
        forcedShield: Boolean,
        forcedReelsBlock: Boolean,
        forcedYouTubeStudy: Boolean,
        dailyLimitMinutes: Int,
        bedtimeEnabled: Boolean,
        bedtimeStartMinute: Int,
        bedtimeEndMinute: Int
    ) {
        if (!ParentalPinHelper.isValidPinFormat(pin)) {
            _uiState.value = _uiState.value.copy(errorMessage = "Parent PIN must be 4 to 8 digits.")
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isBusy = true, errorMessage = null, statusMessage = null)
            val salt = ParentalPinHelper.generateSalt()
            val hash = ParentalPinHelper.hashPin(pin, salt)
            val existing = localRepo.getSettingsSnapshot()
            val code = existing.childPairingCode.ifBlank { ParentalPinHelper.generatePairingCode() }

            localRepo.setParentalPin(hash, salt)
            localRepo.setChildPairingInfo(code, existing.linkedParentUid, existing.linkedParentName)
            localRepo.setParentalRole(ParentalRole.CHILD.code)
            localRepo.applyChildParentalPolicy(
                protectionLocked = protectionLocked,
                forcedShield = forcedShield,
                forcedReelsBlock = forcedReelsBlock,
                forcedYouTubeStudy = forcedYouTubeStudy,
                instantLocked = false,
                dailyLimitMinutes = dailyLimitMinutes,
                bedtimeEnabled = bedtimeEnabled,
                bedtimeStartMinute = bedtimeStartMinute,
                bedtimeEndMinute = bedtimeEndMinute,
                blockedDomains = existing.childBlockedDomains
            )

            val uid = _uiState.value.signedInUid
            if (uid.isNotBlank()) {
                val updatedSnap = localRepo.getSettingsSnapshot()
                remoteRepo.ensureChildLinkPublished(
                    childUid = uid,
                    childName = _uiState.value.signedInName,
                    pairingCode = code,
                    settings = updatedSnap
                )
            }
            _uiState.value = _uiState.value.copy(
                isBusy = false,
                childSessionUnlocked = false,
                statusMessage = "Child Protected Mode active. Share Pairing Code $code with Parent's phone."
            )
            attachCloudListeners()
        }
    }

    fun publishOrSyncChildTelemetry() {
        viewModelScope.launch(Dispatchers.IO) {
            val uid = _uiState.value.signedInUid
            val settings = localRepo.getSettingsSnapshot()
            if (uid.isBlank() || !settings.isChildModeActive) return@launch
            val code = settings.childPairingCode.ifBlank {
                ParentalPinHelper.generatePairingCode().also { generated ->
                    localRepo.setChildPairingInfo(generated, settings.linkedParentUid, settings.linkedParentName)
                }
            }
            remoteRepo.ensureChildLinkPublished(
                childUid = uid,
                childName = _uiState.value.signedInName,
                pairingCode = code,
                settings = settings
            )
            val usageList = UsageStatsHelper.getUsageForDay(getApplication(), dayOffset = 0)
            val totalScreenMinutes = usageList
                .filter { it.packageName != getApplication<Application>().packageName }
                .sumOf { it.durationMinutes }
                .coerceIn(0, 1440)
            val blockedAttempts = localRepo.recentProtectionEventsFlow.first().size
            remoteRepo.syncChildTelemetry(
                childUid = uid,
                childName = _uiState.value.signedInName,
                pairingCode = code,
                todayScreenMinutes = totalScreenMinutes,
                blockedAttempts = blockedAttempts
            )
        }
    }

    fun regenerateChildPairingCode() {
        viewModelScope.launch {
            val settings = localRepo.getSettingsSnapshot()
            if (settings.isChildProtectionLocked && !_uiState.value.childSessionUnlocked) {
                _uiState.value = _uiState.value.copy(errorMessage = "Unlock with Parent PIN first.")
                return@launch
            }
            val newCode = ParentalPinHelper.generatePairingCode()
            localRepo.setChildPairingInfo(newCode, settings.linkedParentUid, settings.linkedParentName)
            val uid = _uiState.value.signedInUid
            if (uid.isNotBlank()) {
                remoteRepo.ensureChildLinkPublished(
                    childUid = uid,
                    childName = _uiState.value.signedInName,
                    pairingCode = newCode,
                    settings = localRepo.getSettingsSnapshot()
                )
            }
            _uiState.value = _uiState.value.copy(statusMessage = "New Pairing Code generated: $newCode")
        }
    }

    fun verifyChildPinAndUnlock(pin: String): Boolean {
        val settings = kotlinx.coroutines.runBlocking { localRepo.getSettingsSnapshot() }
        val ok = ParentalPinHelper.verifyPin(pin, settings.parentalPinHash, settings.parentalPinSalt)
        if (ok) {
            _uiState.value = _uiState.value.copy(
                childSessionUnlocked = true,
                errorMessage = null,
                statusMessage = "Parent PIN verified — edits unlocked for this session."
            )
        } else {
            _uiState.value = _uiState.value.copy(errorMessage = "Incorrect Parent PIN.")
        }
        return ok
    }

    fun lockChildSessionAgain() {
        _uiState.value = _uiState.value.copy(
            childSessionUnlocked = false,
            statusMessage = "Child Protected Mode re-locked."
        )
    }

    fun updateLocalChildPolicy(
        protectionLocked: Boolean,
        forcedShield: Boolean,
        forcedReelsBlock: Boolean,
        forcedYouTubeStudy: Boolean,
        dailyLimitMinutes: Int,
        bedtimeEnabled: Boolean,
        bedtimeStartMinute: Int,
        bedtimeEndMinute: Int,
        blockedDomains: Set<String>
    ) {
        viewModelScope.launch {
            val settings = localRepo.getSettingsSnapshot()
            if (settings.isChildProtectionLocked && !_uiState.value.childSessionUnlocked) {
                _uiState.value = _uiState.value.copy(errorMessage = "Verify Parent PIN first.")
                return@launch
            }
            localRepo.applyChildParentalPolicy(
                protectionLocked = protectionLocked,
                forcedShield = forcedShield,
                forcedReelsBlock = forcedReelsBlock,
                forcedYouTubeStudy = forcedYouTubeStudy,
                instantLocked = false,
                dailyLimitMinutes = dailyLimitMinutes,
                bedtimeEnabled = bedtimeEnabled,
                bedtimeStartMinute = bedtimeStartMinute,
                bedtimeEndMinute = bedtimeEndMinute,
                blockedDomains = blockedDomains
            )
            val uid = _uiState.value.signedInUid
            if (uid.isNotBlank() && settings.linkedParentUid.isBlank()) {
                remoteRepo.pushLocalChildPolicyIfUnlinked(
                    childUid = uid,
                    childName = _uiState.value.signedInName,
                    pairingCode = settings.childPairingCode,
                    protectionLocked = protectionLocked,
                    forcedShield = forcedShield,
                    forcedReelsBlock = forcedReelsBlock,
                    forcedYouTubeStudy = forcedYouTubeStudy,
                    dailyLimitMinutes = dailyLimitMinutes,
                    bedtimeEnabled = bedtimeEnabled,
                    bedtimeStartMinute = bedtimeStartMinute,
                    bedtimeEndMinute = bedtimeEndMinute,
                    blockedDomains = blockedDomains
                )
            }
            _uiState.value = _uiState.value.copy(statusMessage = "Child protection rules saved.")
        }
    }

    fun exitChildModeWithPinVerification(pin: String) {
        viewModelScope.launch {
            val settings = localRepo.getSettingsSnapshot()
            if (settings.linkedParentUid.isNotBlank()) {
                _uiState.value = _uiState.value.copy(
                    errorMessage = "Unlink from Parent Controller device first before exiting Child Mode."
                )
                return@launch
            }
            if (settings.hasParentalPin && !ParentalPinHelper.verifyPin(pin, settings.parentalPinHash, settings.parentalPinSalt)) {
                _uiState.value = _uiState.value.copy(errorMessage = "Incorrect Parent PIN.")
                return@launch
            }
            localRepo.resetParentalControl()
            _uiState.value = _uiState.value.copy(
                childSessionUnlocked = false,
                statusMessage = "Child Protected Mode disabled."
            )
        }
    }

    fun switchBackFromParentMode() {
        viewModelScope.launch {
            if (_uiState.value.linkedChildren.isNotEmpty()) {
                _uiState.value = _uiState.value.copy(
                    errorMessage = "Unlink your child device first before switching modes."
                )
                return@launch
            }
            localRepo.resetParentalControl()
            _uiState.value = _uiState.value.copy(statusMessage = "Switched back to mode selection.")
        }
    }

    fun selectChild(childUid: String) {
        _uiState.value = _uiState.value.copy(selectedChildUid = childUid)
    }

    fun pairChildWithCode(rawCode: String) {
        val parentUid = _uiState.value.signedInUid
        if (parentUid.isBlank()) {
            _uiState.value = _uiState.value.copy(errorMessage = "Sign in with Google to pair with your child's phone.")
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isBusy = true, errorMessage = null, statusMessage = null)
            val result = remoteRepo.linkChildByPairingCode(
                parentUid = parentUid,
                parentName = _uiState.value.signedInName,
                rawCode = rawCode
            )
            _uiState.value = result.fold(
                onSuccess = { doc ->
                    _uiState.value.copy(
                        isBusy = false,
                        selectedChildUid = doc.childUid,
                        statusMessage = "Linked to ${doc.childName} successfully!"
                    )
                },
                onFailure = { e ->
                    _uiState.value.copy(
                        isBusy = false,
                        errorMessage = e.localizedMessage ?: "Failed to pair child device."
                    )
                }
            )
        }
    }

    fun pushParentPolicy(
        childUid: String,
        protectionLocked: Boolean,
        blockAdultWebsitesForced: Boolean,
        reelsBlockForced: Boolean,
        youtubeStudyForced: Boolean,
        instantLockActive: Boolean,
        dailyScreenLimitMinutes: Int,
        bedtimeEnabled: Boolean,
        bedtimeStartMinute: Int,
        bedtimeEndMinute: Int,
        blockedDomains: List<String>
    ) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isBusy = true, errorMessage = null, statusMessage = null)
            val result = remoteRepo.updateChildPolicyAsParent(
                childUid = childUid,
                parentName = _uiState.value.signedInName,
                protectionLocked = protectionLocked,
                blockAdultWebsitesForced = blockAdultWebsitesForced,
                reelsBlockForced = reelsBlockForced,
                youtubeStudyForced = youtubeStudyForced,
                instantLockActive = instantLockActive,
                dailyScreenLimitMinutes = dailyScreenLimitMinutes,
                bedtimeEnabled = bedtimeEnabled,
                bedtimeStartMinute = bedtimeStartMinute,
                bedtimeEndMinute = bedtimeEndMinute,
                blockedDomains = blockedDomains.map { AdultFilterEngine.normalizeDomainInput(it) }
            )
            _uiState.value = result.fold(
                onSuccess = {
                    _uiState.value.copy(
                        isBusy = false,
                        statusMessage = "Remote rules pushed to child device."
                    )
                },
                onFailure = { e ->
                    _uiState.value.copy(
                        isBusy = false,
                        errorMessage = e.localizedMessage ?: "Failed to update child policy."
                    )
                }
            )
        }
    }

    fun unlinkChild(childUid: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isBusy = true, errorMessage = null, statusMessage = null)
            val result = remoteRepo.unlinkChildAsParent(childUid)
            _uiState.value = result.fold(
                onSuccess = {
                    _uiState.value.copy(
                        isBusy = false,
                        statusMessage = "Child device unlinked."
                    )
                },
                onFailure = { e ->
                    _uiState.value.copy(
                        isBusy = false,
                        errorMessage = e.localizedMessage ?: "Unable to unlink child device."
                    )
                }
            )
        }
    }

    override fun onCleared() {
        runCatching { Firebase.auth.removeAuthStateListener(authListener) }
        super.onCleared()
    }
}
