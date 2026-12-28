package com.example.xdr

import android.content.Context
import android.os.Build
import com.example.BuildConfig
import com.example.R
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.omnishield.xdr.bridge.SecurityProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

data class SoarDeviceRecord(
    val deviceId: String,
    val deviceName: String,
    val platform: String,
    val activeProfile: SecurityProfile,
    val networkKillSwitch: Boolean,
    val focusLockActive: Boolean,
    val safetyScore: Int,
    val appVersion: String,
    val lastSeenAtMillis: Long,
    val isCurrentDevice: Boolean
)

data class SoarSyncUiState(
    val isSignedIn: Boolean = false,
    val devices: List<SoarDeviceRecord> = emptyList(),
    val statusMessage: String? = null,
    val errorMessage: String? = null
)

/**
 * Multi-device SOAR remote policy sync repository backed by Firestore
 * (`users/{uid}/xdr_devices/{deviceId}`). Gracefully falls back when signed out.
 */
class OmniShieldSoarSyncRepository(private val context: Context) {

    private val prefs by lazy {
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    val currentDeviceId: String by lazy {
        val existing = prefs.getString(KEY_DEVICE_ID, null)
        if (!existing.isNullOrBlank()) {
            existing
        } else {
            val created = "android_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            prefs.edit().putString(KEY_DEVICE_ID, created).apply()
            created
        }
    }

    private val currentDeviceName: String
        get() {
            val mfg = Build.MANUFACTURER.orEmpty().trim()
            val model = Build.MODEL.orEmpty().trim()
            return listOf(mfg, model).filter { it.isNotBlank() }.joinToString(" ")
                .ifBlank { "Android Device" }
                .take(80)
        }

    private val _state = MutableStateFlow(SoarSyncUiState())
    val state: StateFlow<SoarSyncUiState> = _state.asStateFlow()

    private var listener: ListenerRegistration? = null

    private fun currentUid(): String? = runCatching {
        FirebaseAuth.getInstance().currentUser?.uid
    }.getOrNull()

    fun startObserving(onRemoteKillSwitchChanged: ((Boolean) -> Unit)? = null) {
        stopObserving()
        val uid = currentUid()
        if (uid.isNullOrBlank()) {
            _state.value = SoarSyncUiState(
                isSignedIn = false,
                statusMessage = "Sign in with Google to sync policies across your devices."
            )
            return
        }
        val db = runCatching {
            FirebaseFirestore.getInstance(context.applicationContext.getString(R.string.firestore_database_id))
        }.getOrNull() ?: run {
            _state.value = SoarSyncUiState(
                isSignedIn = true,
                errorMessage = "Cloud sync is unavailable in this build."
            )
            return
        }

        _state.value = _state.value.copy(isSignedIn = true, errorMessage = null)
        listener = db.collection("users")
            .document(uid)
            .collection("xdr_devices")
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    _state.value = _state.value.copy(
                        isSignedIn = true,
                        errorMessage = err.message?.take(120) ?: "Sync permission pending."
                    )
                    return@addSnapshotListener
                }
                val list = snap?.documents.orEmpty().mapNotNull { doc ->
                    val id = doc.getString("deviceId") ?: doc.id
                    val name = doc.getString("deviceName") ?: return@mapNotNull null
                    val platform = doc.getString("platform") ?: "ANDROID"
                    val profile = SecurityProfile.fromCode(doc.getString("activeProfile"))
                    val kill = doc.getBoolean("networkKillSwitch") ?: false
                    val focus = doc.getBoolean("focusLockActive") ?: false
                    val score = (doc.getLong("safetyScore") ?: 0L).toInt().coerceIn(0, 100)
                    val version = doc.getString("appVersion") ?: "?"
                    val seen = doc.getLong("lastSeenAtMillis") ?: 0L
                    SoarDeviceRecord(
                        deviceId = id,
                        deviceName = name,
                        platform = platform,
                        activeProfile = profile,
                        networkKillSwitch = kill,
                        focusLockActive = focus,
                        safetyScore = score,
                        appVersion = version,
                        lastSeenAtMillis = seen,
                        isCurrentDevice = id == currentDeviceId
                    )
                }.sortedByDescending { it.isCurrentDevice }

                list.firstOrNull { it.isCurrentDevice }?.let { me ->
                    onRemoteKillSwitchChanged?.invoke(me.networkKillSwitch)
                }

                _state.value = SoarSyncUiState(
                    isSignedIn = true,
                    devices = list,
                    statusMessage = if (list.isEmpty()) "Tap Register to connect this device." else "${list.size} device(s) synced",
                    errorMessage = null
                )
            }
    }

    fun stopObserving() {
        listener?.remove()
        listener = null
    }

    fun registerOrHeartbeatCurrentDevice(
        activeProfile: SecurityProfile,
        networkKillSwitch: Boolean,
        focusLockActive: Boolean,
        safetyScore: Int
    ) {
        val uid = currentUid() ?: run {
            _state.value = _state.value.copy(
                isSignedIn = false,
                errorMessage = "Please sign in first to register this device."
            )
            return
        }
        val db = runCatching {
            FirebaseFirestore.getInstance(context.applicationContext.getString(R.string.firestore_database_id))
        }.getOrNull() ?: return
        val docRef = db.collection("users")
            .document(uid)
            .collection("xdr_devices")
            .document(currentDeviceId)

        val nowMs = System.currentTimeMillis()
        docRef.get().addOnSuccessListener { existing ->
            val payload = hashMapOf<String, Any>(
                "deviceName" to currentDeviceName,
                "activeProfile" to activeProfile.code,
                "networkKillSwitch" to networkKillSwitch,
                "focusLockActive" to focusLockActive,
                "safetyScore" to safetyScore.coerceIn(0, 100),
                "appVersion" to BuildConfig.VERSION_NAME.take(40),
                "lastSeenAtMillis" to nowMs,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!existing.exists()) {
                payload["userId"] = uid
                payload["deviceId"] = currentDeviceId
                payload["platform"] = "ANDROID"
                payload["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(payload)
            } else {
                docRef.update(payload)
            }
                .addOnSuccessListener {
                    _state.value = _state.value.copy(
                        statusMessage = "Device synced with Cloud SOAR.",
                        errorMessage = null
                    )
                }
                .addOnFailureListener { e ->
                    _state.value = _state.value.copy(
                        errorMessage = e.message?.take(120) ?: "Failed to sync device."
                    )
                }
        }.addOnFailureListener { e ->
            _state.value = _state.value.copy(
                errorMessage = e.message?.take(120) ?: "Failed to reach Cloud SOAR."
            )
        }
    }

    fun sendRemotePolicy(
        targetDeviceId: String,
        activeProfile: SecurityProfile? = null,
        networkKillSwitch: Boolean? = null,
        focusLockActive: Boolean? = null
    ) {
        val uid = currentUid() ?: return
        val db = runCatching {
            FirebaseFirestore.getInstance(context.applicationContext.getString(R.string.firestore_database_id))
        }.getOrNull() ?: return
        val updates = hashMapOf<String, Any>(
            "updatedAt" to FieldValue.serverTimestamp()
        )
        activeProfile?.let { updates["activeProfile"] = it.code }
        networkKillSwitch?.let { updates["networkKillSwitch"] = it }
        focusLockActive?.let { updates["focusLockActive"] = it }

        db.collection("users")
            .document(uid)
            .collection("xdr_devices")
            .document(targetDeviceId)
            .update(updates)
            .addOnSuccessListener {
                _state.value = _state.value.copy(
                    statusMessage = "Remote policy sent.",
                    errorMessage = null
                )
            }
            .addOnFailureListener { e ->
                _state.value = _state.value.copy(
                    errorMessage = e.message?.take(120) ?: "Failed to send remote policy."
                )
            }
    }

    companion object {
        private const val PREFS_NAME = "omnishield_soar_prefs"
        private const val KEY_DEVICE_ID = "install_device_id"
    }
}
