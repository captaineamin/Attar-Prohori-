package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppReligion
import com.example.data.local.FilterRuleType
import com.example.data.local.FiveHourLockEntity
import com.example.data.local.GuardRepository
import com.example.data.remote.CustomFilterRuleDoc
import com.example.data.remote.FirebaseSyncRepository
import com.example.data.remote.FiveHourLockDoc
import com.example.data.remote.ProtectionEventDoc
import com.example.data.remote.SubscriptionTier
import com.example.data.remote.UserGuardProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface CloudSyncUiState {
    data object Loading : CloudSyncUiState
    data class Synced(
        val customFilterCount: Int,
        val activeLockCount: Int,
        val eventCount: Int
    ) : CloudSyncUiState
    data class Error(val message: String) : CloudSyncUiState
}

class CloudSyncViewModel(
    private val cloudRepo: FirebaseSyncRepository,
    private val localRepo: GuardRepository,
    private val currentUserId: String
) : ViewModel() {

    private val _lastSyncError = MutableStateFlow<String?>(null)

    private val profileStream = cloudRepo.observeProfile(currentUserId)
        .map<UserGuardProfile?, Result<UserGuardProfile?>> { Result.success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(Result.failure(firestoreError ?: error))
        }

    private val filtersStream = cloudRepo.observeCustomFilters(currentUserId)
        .map<List<CustomFilterRuleDoc>, Result<List<CustomFilterRuleDoc>>> { Result.success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(Result.failure(firestoreError ?: error))
        }

    private val locksStream = cloudRepo.observeFiveHourLocks(currentUserId)
        .map<List<FiveHourLockDoc>, Result<List<FiveHourLockDoc>>> { Result.success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(Result.failure(firestoreError ?: error))
        }

    private val eventsStream = cloudRepo.observeProtectionEvents(currentUserId)
        .map<List<ProtectionEventDoc>, Result<List<ProtectionEventDoc>>> { Result.success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(Result.failure(firestoreError ?: error))
        }

    val syncState: StateFlow<CloudSyncUiState> = combine(
        profileStream,
        filtersStream,
        locksStream,
        eventsStream,
        _lastSyncError
    ) { profRes, filtRes, lockRes, evtRes, writeErr ->
        val firstFailure = listOf(profRes, filtRes, lockRes, evtRes)
            .firstNotNullOfOrNull { it.exceptionOrNull() }
        if (firstFailure != null) {
            CloudSyncUiState.Error(firstFailure.message ?: "Cloud sync unavailable")
        } else if (writeErr != null) {
            CloudSyncUiState.Error(writeErr)
        } else {
            val now = System.currentTimeMillis()
            val filters = filtRes.getOrNull().orEmpty()
            val locks = lockRes.getOrNull().orEmpty().filter { it.unlockAtMillis > now }
            val events = evtRes.getOrNull().orEmpty()
            CloudSyncUiState.Synced(
                customFilterCount = filters.size,
                activeLockCount = locks.size,
                eventCount = events.size
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(0L),
        initialValue = CloudSyncUiState.Loading
    )

    private val syncedRuleStates = mutableMapOf<String, Boolean>()
    private val syncedEventKeys = mutableSetOf<String>()
    private var lastSyncedLocks = emptyMap<String, Long>()
    private val initialProfileChecked = CompletableDeferred<Unit>()
    private val _initialCloudProfileResolved = MutableStateFlow(false)
    val initialCloudProfileResolved: StateFlow<Boolean> = _initialCloudProfileResolved.asStateFlow()

    init {
        startBidirectionalSync()
    }

    private fun startBidirectionalSync() {
        // 1. Seed initial cloud profile or restore settings from cloud
        viewModelScope.launch(Dispatchers.IO) {
            profileStream.collectLatest { res ->
                val profile = res.getOrNull()
                if (res.isSuccess && profile == null) {
                    val snapshot = localRepo.getSettingsSnapshot()
                    cloudRepo.upsertUserProfile(snapshot).onFailure {
                        _lastSyncError.value = it.localizedMessage
                    }
                    initialProfileChecked.complete(Unit)
                    _initialCloudProfileResolved.value = true
                } else if (profile != null) {
                    applyCloudProfileToLocal(profile)
                    initialProfileChecked.complete(Unit)
                    _initialCloudProfileResolved.value = true
                } else if (res.isFailure) {
                    initialProfileChecked.complete(Unit)
                    _initialCloudProfileResolved.value = true
                }
            }
        }

        // 2. Push local settings edits to Firestore (filtered to user-editable profile fields only)
        viewModelScope.launch(Dispatchers.IO) {
            initialProfileChecked.await()
            localRepo.settingsFlow
                .map { s ->
                    listOf(
                        s.language,
                        s.protectionEnabled,
                        s.adultBlurEnabled,
                        s.antiTamperEnabled,
                        s.customFilterFiveHourLock,
                        s.dailyChallengeStreak,
                        s.religion,
                        s.countryCode,
                        s.countryName,
                        s.studyGroup,
                        s.onboardingCompleted,
                        s.reelsBlockEnabled
                    )
                }
                .distinctUntilChanged()
                .collectLatest {
                    val settings = localRepo.getSettingsSnapshot()
                    cloudRepo.upsertUserProfile(settings).onFailure {
                        _lastSyncError.value = it.localizedMessage
                    }
                }
        }

        // 2b. Observe Admin-published global blocklist, pricing & announcement banner
        viewModelScope.launch(Dispatchers.IO) {
            cloudRepo.observeGlobalAppConfig().collectLatest { cfg ->
                if (cfg != null) {
                    localRepo.applyGlobalAppConfig(
                        noticeTitle = cfg.noticeTitle,
                        noticeMessage = cfg.noticeMessage,
                        noticeActive = cfg.noticeActive,
                        domains = cfg.globalBlockedDomains,
                        keywords = cfg.globalBlockedKeywords,
                        monthlyPriceBdt = cfg.monthlyPriceBdt,
                        yearlyPriceBdt = cfg.yearlyPriceBdt,
                        lifetimePriceBdt = cfg.lifetimePriceBdt,
                        bkashNumber = cfg.bkashNumber,
                        nagadNumber = cfg.nagadNumber,
                        supportContact = cfg.supportContact,
                        focusModeEnabled = cfg.focusModeEnabled,
                        focusLeaderboardEnabled = cfg.focusLeaderboardEnabled,
                        focusLeaderboardDifficulty = cfg.focusLeaderboardDifficulty,
                        focusDailyTargetHours = cfg.focusDailyTargetHours,
                        focusChallengeTitle = cfg.focusChallengeTitle,
                        focusLeaderboardCustomNames = cfg.focusLeaderboardCustomNames
                    )
                }
            }
        }

        // 3. Push local custom filter rules & mirror deletions (skip unchanged rules)
        viewModelScope.launch(Dispatchers.IO) {
            localRepo.customFilterRulesFlow.collectLatest { localRules ->
                val currentKeys = mutableSetOf<String>()
                for (rule in localRules) {
                    val key = "${rule.ruleType}:${rule.pattern}"
                    currentKeys.add(key)
                    if (syncedRuleStates[key] != rule.isEnabled) {
                        cloudRepo.upsertCustomFilterRule(rule)
                            .onSuccess {
                                syncedRuleStates[key] = rule.isEnabled
                                _lastSyncError.value = null
                            }
                            .onFailure { err ->
                                syncedRuleStates.remove(key)
                                _lastSyncError.value = err.message ?: "Failed to sync filter rule"
                            }
                    }
                }
                val removedKeys = syncedRuleStates.keys - currentKeys
                for (removed in removedKeys) {
                    val parts = removed.split(":", limit = 2)
                    if (parts.size == 2) {
                        cloudRepo.deleteCustomFilterRule(parts[0], parts[1])
                            .onSuccess {
                                syncedRuleStates.remove(removed)
                                _lastSyncError.value = null
                            }
                            .onFailure { err ->
                                _lastSyncError.value = err.message ?: "Failed to delete cloud filter rule"
                            }
                    } else {
                        syncedRuleStates.remove(removed)
                    }
                }
            }
        }

        // 4. Restore cloud custom filters & mirror deletions from cloud
        var lastCloudRuleKeys: Set<String>? = null
        viewModelScope.launch(Dispatchers.IO) {
            filtersStream.collectLatest { res ->
                val cloudFilters = res.getOrNull() ?: return@collectLatest
                val currentCloudKeys = HashSet<String>()
                for (doc in cloudFilters) {
                    val type = if (doc.ruleType == FilterRuleType.KEYWORD.name) {
                        FilterRuleType.KEYWORD
                    } else {
                        FilterRuleType.DOMAIN
                    }
                    currentCloudKeys.add("${type.name}:${doc.pattern}")
                    localRepo.syncCustomFilterFromCloud(doc.pattern, type, doc.enabled)
                }
                val prevKeys = lastCloudRuleKeys
                if (prevKeys != null) {
                    val deletedKeys = prevKeys - currentCloudKeys
                    if (deletedKeys.isNotEmpty()) {
                        val snapshot = localRepo.getAllCustomFilterRulesSnapshot()
                        for (deleted in deletedKeys) {
                            val parts = deleted.split(":", limit = 2)
                            if (parts.size == 2) {
                                snapshot.firstOrNull { it.ruleType == parts[0] && it.pattern == parts[1] }
                                    ?.let { localRepo.deleteCustomFilterRule(it.id) }
                            }
                        }
                    }
                }
                lastCloudRuleKeys = currentCloudKeys
            }
        }

        // 5. Push local 5-hour locks to cloud
        viewModelScope.launch(Dispatchers.IO) {
            localRepo.allFiveHourLocksFlow.collectLatest { localLocks ->
                val now = System.currentTimeMillis()
                val active = localLocks.filter { it.unlockAtMillis > now }
                val activeMap = active.associate { it.packageName to it.unlockAtMillis }
                val nextSyncedLocks = mutableMapOf<String, Long>()
                for (lock in active) {
                    if (lastSyncedLocks[lock.packageName] != lock.unlockAtMillis) {
                        cloudRepo.upsertFiveHourLock(lock)
                            .onSuccess {
                                nextSyncedLocks[lock.packageName] = lock.unlockAtMillis
                                _lastSyncError.value = null
                            }
                            .onFailure { err ->
                                lastSyncedLocks[lock.packageName]?.let { prev ->
                                    nextSyncedLocks[lock.packageName] = prev
                                }
                                _lastSyncError.value = err.message ?: "Failed to sync lock timer"
                            }
                    } else {
                        nextSyncedLocks[lock.packageName] = lock.unlockAtMillis
                    }
                }
                for ((pkg, prevUnlock) in lastSyncedLocks) {
                    if (pkg !in activeMap) {
                        cloudRepo.deleteFiveHourLock(pkg)
                            .onSuccess { _lastSyncError.value = null }
                            .onFailure { err ->
                                nextSyncedLocks[pkg] = prevUnlock
                                _lastSyncError.value = err.message ?: "Failed to clear cloud lock timer"
                            }
                    }
                }
                lastSyncedLocks = nextSyncedLocks
            }
        }

        // 6. Restore cloud 5-hour locks not expired
        viewModelScope.launch(Dispatchers.IO) {
            locksStream.collectLatest { res ->
                val cloudLocks = res.getOrNull() ?: return@collectLatest
                val now = System.currentTimeMillis()
                for (doc in cloudLocks) {
                    if (doc.unlockAtMillis > now && doc.packageName.isNotBlank()) {
                        localRepo.upsertFiveHourLockFromCloud(
                            FiveHourLockEntity(
                                packageName = doc.packageName,
                                appName = doc.appName.ifBlank { doc.packageName },
                                lockedAtMillis = now,
                                unlockAtMillis = doc.unlockAtMillis,
                                triggerKeyword = "Cloud Synced Lock",
                                ayahId = doc.ayahId.coerceIn(1, 12)
                            )
                        )
                    }
                }
            }
        }

        // 7. Push recent protection events (last 10) cleanly
        viewModelScope.launch(Dispatchers.IO) {
            localRepo.recentProtectionEventsFlow.collectLatest { events ->
                for (event in events.take(10)) {
                    val key = FirebaseSyncRepository.eventDocId(event)
                    if (syncedEventKeys.add(key)) {
                        cloudRepo.recordProtectionEventIfNew(event)
                            .onSuccess { _lastSyncError.value = null }
                            .onFailure { err ->
                                syncedEventKeys.remove(key)
                                _lastSyncError.value = err.message ?: "Failed to sync protection event"
                            }
                    }
                }
            }
        }
    }

    private suspend fun applyCloudProfileToLocal(profile: UserGuardProfile) {
        val local = localRepo.getSettingsSnapshot()
        val normalizedLang = com.attarprohori.shared.GlobalLanguageCatalog.normalizeCode(local.language)
        if (local.language != normalizedLang) {
            localRepo.setLanguage(normalizedLang)
        }
        if (!initialProfileChecked.isCompleted) {
            if (profile.protectionEnabled != local.protectionEnabled) {
                localRepo.setProtectionEnabled(profile.protectionEnabled)
            }
            if (profile.adultBlurEnabled != local.adultBlurEnabled) {
                localRepo.setAdultBlurEnabled(profile.adultBlurEnabled)
            }
            if (profile.antiTamperEnabled != local.antiTamperEnabled) {
                localRepo.setAntiTamperEnabled(profile.antiTamperEnabled)
            }
            if (profile.customFilterFiveHourLock != local.customFilterFiveHourLock) {
                localRepo.setCustomFilterFiveHourLock(profile.customFilterFiveHourLock)
            }
            if (profile.reelsBlockEnabled != local.reelsBlockEnabled) {
                localRepo.setReelsBlockEnabled(profile.reelsBlockEnabled)
            }
        }
        if (profile.onboardingCompleted && !local.onboardingCompleted) {
            localRepo.saveUserProfileOnboarding(
                religion = AppReligion.fromCode(profile.religion),
                countryCode = profile.countryCode.ifBlank { local.countryCode },
                countryName = profile.countryName.ifBlank { local.countryName },
                studyGroup = profile.studyGroup.ifBlank { local.studyGroup },
                completed = true
            )
        }
        // Always sync Admin-controlled subscription entitlement & suspension state from cloud
        localRepo.applyCloudSubscriptionState(
            isPremium = profile.hasActivePremium(),
            tier = SubscriptionTier.fromCode(profile.subscriptionTier).code,
            expiresAtMillis = profile.subscriptionExpiresAtMillis,
            suspended = profile.accountSuspended,
            activeLicenseCode = profile.activeLicenseCode
        )
    }
}
