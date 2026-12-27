package com.omnishield.xdr.bridge

enum class PacketVerdict {
    ALLOW,
    BLOCK,
    QUARANTINE
}

enum class SecurityProfile(
    val code: String,
    val label: String,
    val description: String
) {
    AUTOPILOT(
        code = "autopilot",
        label = "Autopilot",
        description = "Balanced threat, tracker, ad & DNS protection for everyday use."
    ),
    DEEP_WORK(
        code = "deep_work",
        label = "Deep Work",
        description = "Blocks short-video feeds, social networks & distracting domains."
    ),
    STUDY_CAMPUS(
        code = "study_campus",
        label = "Study",
        description = "Campus-safe strict focus allowing educational & reference domains."
    ),
    BANKING_LOCK(
        code = "banking_lock",
        label = "Banking Lock",
        description = "Freezes non-essential background traffic & flags sensor/overlay risk."
    );

    companion object {
        fun fromCode(code: String?): SecurityProfile =
            entries.firstOrNull { it.code.equals(code?.trim(), ignoreCase = true) } ?: AUTOPILOT
    }
}

enum class PipelineStage(val label: String) {
    FAST_PATH_BLOCKLIST("Step 1 • Fast-Path Blocklist"),
    ZTNA_CONTEXT_POLICY("Step 2 • ZTNA & Context Profile"),
    AI_ANOMALY_SCORER("Step 3 • Behavioral Anomaly Engine"),
    SAFE_DOH_FORWARD("Step 4 • Safe DoH Forward")
}

data class NetworkPacketInfo(
    val sourceAppId: String,
    val processId: Int,
    val destinationIp: String,
    val destinationPort: Int,
    val domain: String?,
    val protocol: String,
    val payloadSize: Int,
    val timestampMs: Long
)

data class PacketEvaluationResult(
    val verdict: PacketVerdict,
    val stage: PipelineStage,
    val riskScore: Float,
    val reason: String
)

data class RansomwareCheckResult(
    val shouldKillProcess: Boolean,
    val eventsInWindow: Int,
    val summary: String
)

data class DeviceHealthReport(
    val safetyScore: Int,
    val isRootedOrJailbroken: Boolean,
    val isAdbDebuggingEnabled: Boolean,
    val isDnsEncrypted: Boolean,
    val dnsModeLabel: String,
    val isVpnActive: Boolean,
    val securityPatchLevel: String,
    val openRiskyPorts: List<Int>,
    val suspiciousApps: List<String>
)

data class PlatformBridgeSpec(
    val platform: String,
    val nativeApi: String,
    val implementationLanguage: String,
    val enforcementStatus: String,
    val isActiveHere: Boolean
)

/**
 * Shared KMP contract matching the OmniShield XDR + Productivity OS blueprint.
 * Implemented natively on Android via Android APIs & on future Desktop/Apple targets
 * via WinDivert/WFP, eBPF/Aya, and NetworkExtension bridges.
 */
interface PlatformSecurityBridge {
    fun evaluatePacket(packet: NetworkPacketInfo, profile: SecurityProfile): PacketEvaluationResult
    fun applySecurityProfile(profile: SecurityProfile)
    fun checkDeviceIntegrity(): DeviceHealthReport
}
