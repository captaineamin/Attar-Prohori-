package com.example.examos.ui

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.examos.AdaptiveTemplateEngine
import com.example.examos.AutoMapEngine
import com.example.examos.AutoMapResult
import com.example.examos.DeviceExamRole
import com.example.examos.ExamAuditChain
import com.example.examos.ExamAuditEvent
import com.example.examos.ExamDefinition
import com.example.examos.ExamDisplayMode
import com.example.examos.ExamEvaluationEngine
import com.example.examos.ExamPackageCrypto
import com.example.examos.ExamPage
import com.example.examos.ExamPdfHelper
import com.example.examos.ExamQuestionRegion
import com.example.examos.ExamQuestionType
import com.example.examos.ExamRelayProtocol
import com.example.examos.ExamResultSummary
import com.example.examos.ExamStatus
import com.example.examos.ExamSubmission
import com.example.examos.ExamTemplateLevel
import com.example.examos.ExamTemplateProfile
import com.example.examos.MeritEntry
import com.example.examos.RelayPacketType
import com.example.examos.RelayTelemetry
import com.example.examos.data.ExamOsDatabase
import com.example.examos.data.ExamOsRepository
import com.example.examos.transport.DEFAULT_SOCKET_PORT
import com.example.examos.transport.DiscoveredPeer
import com.example.examos.transport.ExamLocalTransport
import com.example.examos.transport.TransportStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

enum class ExamOsSubScreen {
    HUB,
    TEACHER_STUDIO,
    STUDENT_RUNNER,
    RESULTS
}

data class ExamOsUiState(
    val role: DeviceExamRole = DeviceExamRole.TEACHER_ROOT,
    val subScreen: ExamOsSubScreen = ExamOsSubScreen.HUB,
    val exams: List<ExamDefinition> = emptyList(),
    val selectedExamId: String? = null,
    val pages: List<ExamPage> = emptyList(),
    val selectedPageIndex: Int = 0,
    val regions: List<ExamQuestionRegion> = emptyList(),
    val templates: List<ExamTemplateProfile> = emptyList(),
    val submissions: List<ExamSubmission> = emptyList(),
    val auditLogs: List<ExamAuditEvent> = emptyList(),
    val auditChainValid: Boolean = true,
    val auditChainRoot: String = "GENESIS",
    val auditChainStatus: String = "Empty log (genesis)",
    val meritList: List<MeritEntry> = emptyList(),
    val lastAutoMap: AutoMapResult? = null,
    val qrBitmap: Bitmap? = null,
    val qrPairingPayload: String = "",
    val relayTelemetry: RelayTelemetry = RelayTelemetry(DeviceExamRole.TEACHER_ROOT, 0, 0, 0, 0, 0, 0, 0),
    val pendingRelayQueueCount: Int = 0,
    val transportStatus: TransportStatus = TransportStatus(),
    val studentName: String = "",
    val studentRoll: String = "",
    val studentHostIp: String = "",
    val studentSessionActive: Boolean = false,
    val studentAnswers: Map<String, String> = emptyMap(),
    val studentRemainingSeconds: Long = 0L,
    val studentStartedAtMillis: Long = 0L,
    val studentAppSwitchCount: Int = 0,
    val studentDisplayMode: ExamDisplayMode = ExamDisplayMode.MIXED,
    val studentAutoSavedAtMillis: Long = 0L,
    val lastStudentResult: ExamResultSummary? = null,
    val statusMessage: String? = null,
    val errorMessage: String? = null,
    val isBusy: Boolean = false
) {
    val selectedExam: ExamDefinition? get() = exams.firstOrNull { it.id == selectedExamId }
    val selectedPage: ExamPage? get() = pages.firstOrNull { it.pageIndex == selectedPageIndex } ?: pages.firstOrNull()
    val currentPageRegions: List<ExamQuestionRegion>
        get() = regions.filter { it.pageIndex == (selectedPage?.pageIndex ?: 0) }.sortedBy { it.questionNumber }
}

class ExamOsViewModel(application: Application) : AndroidViewModel(application) {

    private val db = ExamOsDatabase.getInstance(application)
    private val repo = ExamOsRepository(db.examOsDao())
    val transport = ExamLocalTransport(application)

    private val nodeId = "node_${UUID.randomUUID().toString().take(8)}"
    private val relayProtocol = ExamRelayProtocol(nodeId, DeviceExamRole.TEACHER_ROOT)

    private val _uiState = MutableStateFlow(ExamOsUiState())
    val uiState: StateFlow<ExamOsUiState> = _uiState.asStateFlow()

    private var examDetailJobs: List<Job> = emptyList()
    private var lastObservedExamId: String? = null
    private var timerJob: Job? = null
    private var serverJob: Job? = null

    init {
        viewModelScope.launch {
            repo.observeExams().collectLatest { exams ->
                _uiState.update { cur ->
                    val nextSelected = cur.selectedExamId?.takeIf { id -> exams.any { it.id == id } }
                        ?: exams.firstOrNull()?.id
                    cur.copy(exams = exams, selectedExamId = nextSelected)
                }
                val selectedId = _uiState.value.selectedExamId
                if (selectedId != lastObservedExamId) {
                    if (selectedId != null) {
                        observeExamDetails(selectedId)
                    } else {
                        examDetailJobs.forEach { it.cancel() }
                        examDetailJobs = emptyList()
                        lastObservedExamId = null
                    }
                }
            }
        }
        viewModelScope.launch {
            repo.observeTemplates().collectLatest { templates ->
                _uiState.update { it.copy(templates = templates) }
            }
        }
        viewModelScope.launch {
            repo.observePendingRelayCount().collectLatest { count ->
                _uiState.update { it.copy(pendingRelayQueueCount = count) }
            }
        }
        viewModelScope.launch {
            transport.status.collectLatest { st ->
                _uiState.update { it.copy(transportStatus = st, relayTelemetry = relayProtocol.telemetry()) }
            }
        }
    }

    fun selectRole(role: DeviceExamRole) {
        relayProtocol.role = role
        _uiState.update {
            it.copy(
                role = role,
                relayTelemetry = relayProtocol.telemetry(),
                statusMessage = "Switched device to ${role.label}"
            )
        }
    }

    fun openSubScreen(screen: ExamOsSubScreen) {
        if (screen == ExamOsSubScreen.RESULTS) recomputeMeritList()
        _uiState.update { it.copy(subScreen = screen, errorMessage = null) }
    }

    fun selectExam(examId: String) {
        if (_uiState.value.selectedExamId == examId && examDetailJobs.isNotEmpty()) return
        _uiState.update { it.copy(selectedExamId = examId, selectedPageIndex = 0, lastAutoMap = null, qrBitmap = null) }
        observeExamDetails(examId)
    }

    fun selectPageIndex(pageIndex: Int) {
        _uiState.update { it.copy(selectedPageIndex = pageIndex, lastAutoMap = null) }
    }

    fun clearMessages() {
        _uiState.update { it.copy(statusMessage = null, errorMessage = null) }
    }

    private fun observeExamDetails(examId: String) {
        lastObservedExamId = examId
        examDetailJobs.forEach { it.cancel() }
        examDetailJobs = listOf(
            viewModelScope.launch {
                repo.observePages(examId).collectLatest { pages ->
                    _uiState.update { cur ->
                        val pageIdx = cur.selectedPageIndex.takeIf { idx -> pages.any { it.pageIndex == idx } }
                            ?: pages.firstOrNull()?.pageIndex ?: 0
                        cur.copy(pages = pages, selectedPageIndex = pageIdx)
                    }
                }
            },
            viewModelScope.launch {
                repo.observeRegions(examId).collectLatest { regions ->
                    _uiState.update { it.copy(regions = regions) }
                    recomputeMeritList()
                }
            },
            viewModelScope.launch {
                repo.observeSubmissions(examId).collectLatest { subs ->
                    _uiState.update { it.copy(submissions = subs) }
                    recomputeMeritList()
                }
            },
            viewModelScope.launch {
                repo.observeAuditLogs(examId).collectLatest { logs ->
                    val chain = ExamAuditChain.buildChain(logs)
                    val verification = ExamAuditChain.verifyChain(chain)
                    _uiState.update {
                        it.copy(
                            auditLogs = logs,
                            auditChainValid = verification.isValid,
                            auditChainRoot = verification.rootFingerprint,
                            auditChainStatus = verification.reason
                        )
                    }
                }
            }
        )
    }

    fun createExam(
        title: String,
        subject: String,
        className: String,
        durationMinutes: Int,
        totalMarks: Double,
        negativeMark: Double,
        lockedRequired: Boolean
    ) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "Please enter an exam title.") }
            return
        }
        viewModelScope.launch {
            val examId = "exam_${UUID.randomUUID().toString().take(8)}"
            val exam = ExamDefinition(
                id = examId,
                title = cleanTitle,
                subject = subject.trim().ifBlank { "General" },
                className = className.trim(),
                teacherName = "Teacher Root",
                durationMinutes = durationMinutes.coerceIn(1, 240),
                totalMarks = totalMarks.coerceAtLeast(1.0),
                negativeMarkPerWrong = negativeMark.coerceIn(0.0, 5.0),
                displayMode = ExamDisplayMode.MIXED,
                status = ExamStatus.DRAFT,
                joinCode = ExamPackageCrypto.generateJoinCode(6),
                examSecretHex = ExamPackageCrypto.generateExamSecretHex(),
                expiresAtMillis = System.currentTimeMillis() + 7L * 24L * 3600_000L,
                lockedModeRequired = lockedRequired
            )
            repo.saveExam(exam)
            repo.logAudit(examId, DeviceExamRole.TEACHER_ROOT, "EXAM_CREATED", "Code ${exam.joinCode} • ${exam.durationMinutes} min")
            _uiState.update {
                it.copy(
                    selectedExamId = examId,
                    subScreen = ExamOsSubScreen.TEACHER_STUDIO,
                    statusMessage = "Exam created offline (Code: ${exam.joinCode})"
                )
            }
            observeExamDetails(examId)
        }
    }

    fun deleteSelectedExam() {
        val id = _uiState.value.selectedExamId ?: return
        viewModelScope.launch {
            repo.deleteExam(id)
            _uiState.update { it.copy(selectedExamId = null, subScreen = ExamOsSubScreen.HUB, statusMessage = "Exam deleted locally.") }
        }
    }

    fun importImagePages(uris: List<Uri>) {
        val exam = _uiState.value.selectedExam ?: return
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null) }
            val startIndex = (_uiState.value.pages.maxOfOrNull { it.pageIndex } ?: -1) + 1
            val imported = mutableListOf<ExamPage>()
            withContext(Dispatchers.IO) {
                uris.forEachIndexed { offset, uri ->
                    ExamPdfHelper.importImageUri(getApplication(), uri, exam.id, startIndex + offset)
                        .onSuccess { imported.add(it) }
                }
            }
            if (imported.isNotEmpty()) {
                repo.savePages(imported)
                repo.logAudit(exam.id, DeviceExamRole.TEACHER_ROOT, "PAGES_IMPORTED", "${imported.size} image page(s) added")
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        selectedPageIndex = imported.first().pageIndex,
                        statusMessage = "Imported ${imported.size} question paper page(s) offline."
                    )
                }
            } else {
                _uiState.update { it.copy(isBusy = false, errorMessage = "Could not import selected image(s).") }
            }
        }
    }

    fun importPdfDocument(uri: Uri) {
        val exam = _uiState.value.selectedExam ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null) }
            val startIndex = (_uiState.value.pages.maxOfOrNull { it.pageIndex } ?: -1) + 1
            val res = withContext(Dispatchers.IO) {
                ExamPdfHelper.importPdfUri(getApplication(), uri, exam.id, startIndex)
            }
            res.onSuccess { pages ->
                repo.savePages(pages)
                repo.logAudit(exam.id, DeviceExamRole.TEACHER_ROOT, "PDF_IMPORTED", "${pages.size} PDF page(s) rendered")
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        selectedPageIndex = pages.firstOrNull()?.pageIndex ?: it.selectedPageIndex,
                        statusMessage = "Rendered ${pages.size} PDF page(s) offline."
                    )
                }
            }.onFailure { err ->
                _uiState.update { it.copy(isBusy = false, errorMessage = err.message ?: "PDF import failed.") }
            }
        }
    }

    fun runAutoMapOnCurrentPage() {
        val exam = _uiState.value.selectedExam ?: return
        val page = _uiState.value.selectedPage ?: run {
            _uiState.update { it.copy(errorMessage = "Import a question photo or PDF page first.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null) }
            val nextStartNum = (_uiState.value.regions.filter { it.pageIndex < page.pageIndex }.maxOfOrNull { it.questionNumber } ?: 0) + 1
            val result = withContext(Dispatchers.Default) {
                val bmp = BitmapFactory.decodeFile(page.imagePath) ?: return@withContext null
                try {
                    AutoMapEngine.detectFromBitmap(
                        bitmap = bmp,
                        examId = exam.id,
                        pageIndex = page.pageIndex,
                        startQuestionNumber = nextStartNum,
                        defaultType = ExamQuestionType.MCQ
                    )
                } finally {
                    bmp.recycle()
                }
            }
            if (result == null) {
                _uiState.update { it.copy(isBusy = false, errorMessage = "Unable to decode page bitmap.") }
                return@launch
            }
            repo.replacePageRegions(exam.id, page.pageIndex, result.regions)
            repo.logAudit(
                exam.id,
                DeviceExamRole.TEACHER_ROOT,
                "AUTOMAP_RUN",
                "Page ${page.pageIndex + 1}: ${result.regions.size} boxes (${result.detectedColumns}-col, ${result.processingTimeMs}ms)"
            )
            _uiState.update {
                it.copy(
                    isBusy = false,
                    lastAutoMap = result,
                    statusMessage = "AutoMap found ${result.regions.size} question(s) • ${result.detectedColumns}-col • ${result.autoAcceptedCount} auto / ${result.reviewCount} review"
                )
            }
        }
    }

    fun addManualRegion(
        left: Float,
        top: Float,
        right: Float,
        bottom: Float,
        type: ExamQuestionType = ExamQuestionType.MCQ
    ) {
        val exam = _uiState.value.selectedExam ?: return
        val pageIdx = _uiState.value.selectedPage?.pageIndex ?: 0
        val nextNum = (_uiState.value.regions.maxOfOrNull { it.questionNumber } ?: 0) + 1
        val region = ExamQuestionRegion(
            id = "${exam.id}_p${pageIdx}_q${nextNum}_${UUID.randomUUID().toString().take(4)}",
            examId = exam.id,
            pageIndex = pageIdx,
            questionNumber = nextNum,
            type = type,
            left = left,
            top = top,
            right = right,
            bottom = bottom,
            confidence = 1.0f,
            source = "MANUAL",
            marks = 1.0,
            negativeMarks = exam.negativeMarkPerWrong,
            topic = exam.subject
        ).clamped()
        viewModelScope.launch {
            repo.saveRegions(listOf(region))
            _uiState.update { it.copy(statusMessage = "Mapped Q$nextNum (${type.label})") }
        }
    }

    fun addDigitalOnlyQuestion(type: ExamQuestionType, correctAnswer: String, marks: Double) {
        val exam = _uiState.value.selectedExam ?: return
        val pageIdx = _uiState.value.selectedPage?.pageIndex ?: 0
        val nextNum = (_uiState.value.regions.maxOfOrNull { it.questionNumber } ?: 0) + 1
        val slot = (nextNum - 1) % 6
        val region = ExamQuestionRegion(
            id = "${exam.id}_dq${nextNum}_${UUID.randomUUID().toString().take(4)}",
            examId = exam.id,
            pageIndex = pageIdx,
            questionNumber = nextNum,
            type = type,
            left = 0.05f,
            top = (0.05f + slot * 0.14f).coerceAtMost(0.84f),
            right = 0.95f,
            bottom = (0.17f + slot * 0.14f).coerceAtMost(0.98f),
            confidence = 1.0f,
            source = "MANUAL_GRID",
            correctAnswer = correctAnswer.trim(),
            marks = marks.coerceAtLeast(0.5),
            negativeMarks = exam.negativeMarkPerWrong,
            topic = exam.subject
        ).clamped()
        viewModelScope.launch {
            repo.saveRegions(listOf(region))
            _uiState.update { it.copy(statusMessage = "Added Q$nextNum to digital answer grid.") }
        }
    }

    fun updateRegion(updated: ExamQuestionRegion) {
        viewModelScope.launch { repo.saveRegions(listOf(updated)) }
    }

    fun deleteRegion(regionId: String) {
        viewModelScope.launch { repo.deleteRegion(regionId) }
    }

    fun saveCurrentPageAsTemplate(name: String, level: ExamTemplateLevel, publisher: String, optionLayout: String) {
        val exam = _uiState.value.selectedExam ?: return
        val pageRegions = _uiState.value.currentPageRegions
        if (pageRegions.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "Map 2–3 sample questions first to teach ATLE.") }
            return
        }
        viewModelScope.launch {
            val sig = computePageSignature(_uiState.value.selectedPage?.imagePath)
            val tpl = AdaptiveTemplateEngine.learnTemplate(
                name = name.ifBlank { "${exam.subject} ${level.label}" },
                level = level,
                subject = exam.subject,
                bookOrPublisher = publisher,
                optionLayout = optionLayout,
                sampleRegions = pageRegions.take(12),
                pageRowInkSignature = sig
            )
            repo.saveTemplate(tpl)
            repo.logAudit(exam.id, DeviceExamRole.TEACHER_ROOT, "ATLE_LEARNED", "${tpl.name} (${tpl.columnCount}-col, ${tpl.sampleRegions.size} samples)")
            _uiState.update { it.copy(statusMessage = "ATLE saved '${tpl.name}' offline for reuse!") }
        }
    }

    fun applyTemplateToCurrentPage(template: ExamTemplateProfile, fillRemaining: Boolean) {
        val exam = _uiState.value.selectedExam ?: return
        val page = _uiState.value.selectedPage ?: return
        viewModelScope.launch {
            val sig = computePageSignature(page.imagePath)
            val startNum = (_uiState.value.regions.filter { it.pageIndex < page.pageIndex }.maxOfOrNull { it.questionNumber } ?: 0) + 1
            val mapped = AdaptiveTemplateEngine.applyTemplate(
                template = template,
                examId = exam.id,
                targetPageIndex = page.pageIndex,
                startQuestionNumber = startNum,
                targetPageSignature = sig,
                fillRemainingPage = fillRemaining
            )
            repo.replacePageRegions(exam.id, page.pageIndex, mapped)
            repo.logAudit(exam.id, DeviceExamRole.TEACHER_ROOT, "ATLE_APPLIED", "${template.name} -> ${mapped.size} questions on p${page.pageIndex + 1}")
            _uiState.update { it.copy(statusMessage = "ATLE applied '${template.name}' (${mapped.size} boxes).") }
        }
    }

    private suspend fun computePageSignature(path: String?): List<Float> = withContext(Dispatchers.Default) {
        if (path.isNullOrBlank()) return@withContext emptyList()
        val bmp = BitmapFactory.decodeFile(path) ?: return@withContext emptyList()
        try {
            val w = 160
            val h = ((bmp.height.toFloat() / bmp.width.coerceAtLeast(1).toFloat()) * w).toInt().coerceIn(80, 260)
            val scaled = Bitmap.createScaledBitmap(bmp, w, h, true)
            val px = IntArray(w * h)
            scaled.getPixels(px, 0, w, 0, 0, w, h)
            if (scaled !== bmp) scaled.recycle()
            val gray = IntArray(px.size) { i ->
                val c = px[i]
                (((c ushr 16) and 0xFF) * 299 + ((c ushr 8) and 0xFF) * 587 + (c and 0xFF) * 114) / 1000
            }
            AutoMapEngine.computeRowInkSignature(gray, w, h)
        } finally {
            bmp.recycle()
        }
    }

    fun prepareEncryptedDistribution() {
        val exam = _uiState.value.selectedExam ?: return
        viewModelScope.launch {
            val baseQr = ExamPackageCrypto.buildQrPairingPayload(exam)
            val qrPayload = runCatching {
                val st = transport.status.value
                val obj = JSONObject(baseQr)
                val hostIp = st.localIpAddress.ifBlank { st.wifiDirectGroupIp }
                if (hostIp.isNotBlank()) obj.put("ip", hostIp)
                obj.put("port", st.serverPort)
                if (st.hotspotActive && st.hotspotSsid.isNotBlank()) {
                    obj.put("ssid", st.hotspotSsid)
                    obj.put("psk", st.hotspotPassphrase)
                }
                obj.toString()
            }.getOrDefault(baseQr)
            val qrBmp = withContext(Dispatchers.Default) {
                ExamPdfHelper.generateQrBitmap(qrPayload, 520)
            }
            val liveExam = exam.copy(status = ExamStatus.LIVE)
            repo.saveExam(liveExam)

            val envelopeJson = buildEncryptedExamEnvelopeJson(liveExam, _uiState.value.regions)
            val chunks = relayProtocol.chunkPayload(liveExam.id, "BROADCAST", envelopeJson, chunkSize = 4_096)
            chunks.forEach { chk ->
                repo.queuePendingRelay(chk.messageId, liveExam.id, chk.type.name, chk.targetId, chk.payload)
            }
            repo.logAudit(
                liveExam.id,
                DeviceExamRole.TEACHER_ROOT,
                "PACKAGE_ENCRYPTED",
                "AES-256-GCM + HMAC signed • ${chunks.size} relay chunk(s)"
            )
            _uiState.update {
                it.copy(
                    qrPairingPayload = qrPayload,
                    qrBitmap = qrBmp,
                    relayTelemetry = relayProtocol.telemetry(),
                    statusMessage = "Exam encrypted (AES-256-GCM) & ready via QR / Wi-Fi / Relay."
                )
            }
        }
    }

    fun startTeacherDistributionServer() {
        val exam = _uiState.value.selectedExam
        val joinCode = exam?.joinCode ?: "EXAM"
        transport.startBleBeacon(joinCode)
        transport.registerNsdService(joinCode, DEFAULT_SOCKET_PORT)
        if (serverJob?.isActive == true) return
        serverJob = viewModelScope.launch {
            transport.startLocalSocketServer(DEFAULT_SOCKET_PORT) { rawPayload ->
                handleIncomingSocketPacket(rawPayload)
            }
        }
    }

    fun startLocalHotspotHost() {
        transport.startLocalOnlyHotspot()
        startTeacherDistributionServer()
    }

    fun stopLocalHotspotHost() {
        transport.stopLocalOnlyHotspot()
    }

    fun startWifiDirectGroup() {
        transport.createWifiDirectGroup()
        startTeacherDistributionServer()
    }

    fun stopWifiDirectGroup() {
        transport.removeWifiDirectGroup()
    }

    fun stopTeacherDistributionServer() {
        transport.stopBleBeacon()
        transport.unregisterNsdService()
        transport.stopLocalSocketServer()
        transport.stopLocalOnlyHotspot()
        transport.removeWifiDirectGroup()
        serverJob?.cancel()
        serverJob = null
    }

    fun startNearbyDiscovery() {
        transport.startNsdDiscovery()
        transport.startBleDiscovery()
        transport.discoverWifiDirectPeers()
    }

    fun connectToPeer(peer: DiscoveredPeer) {
        when {
            peer.channel == "Wi-Fi Direct" && peer.address.isNotBlank() -> {
                transport.connectToWifiDirectPeer(peer.address)
                _uiState.update {
                    it.copy(
                        studentHostIp = it.studentHostIp.ifBlank { "192.168.49.1" },
                        statusMessage = "Connecting to ${peer.name} via Wi-Fi Direct..."
                    )
                }
            }

            peer.address.isNotBlank() && peer.channel.contains("mDNS") -> {
                _uiState.update {
                    it.copy(
                        studentHostIp = peer.address,
                        statusMessage = "Paired Teacher host ${peer.name} (${peer.address}:${peer.port})"
                    )
                }
                pingConnectedHost(peer.address, peer.port)
            }

            else -> {
                _uiState.update {
                    it.copy(statusMessage = "Found ${peer.name} (${peer.channel}) — scan QR or start mDNS")
                }
            }
        }
    }

    fun pingConnectedHost(
        hostIp: String = _uiState.value.studentHostIp,
        port: Int = DEFAULT_SOCKET_PORT
    ) {
        viewModelScope.launch {
            val res = transport.pingHost(hostIp, port)
            res.onSuccess { rtt ->
                _uiState.update {
                    it.copy(statusMessage = "Connected to host (${rtt}ms RTT)")
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(errorMessage = "Ping failed: ${err.message ?: "host unreachable"}")
                }
            }
        }
    }

    private suspend fun handleIncomingSocketPacket(raw: String): String {
        return runCatching {
            val obj = JSONObject(raw)
            val kind = obj.optString("kind")
            if (kind == "PING") {
                JSONObject().put("ack", true).put("kind", "PONG").put("ts", System.currentTimeMillis()).toString()
            } else if (kind == "SUBMISSION") {
                val examId = obj.optString("examId").trim()
                val studentId = obj.optString("studentId").trim()
                if (examId.isBlank() || studentId.isBlank() || _uiState.value.exams.none { it.id == examId }) {
                    return@runCatching JSONObject().put("ack", false).put("error", "unknown_or_invalid_exam").toString()
                }
                val sub = ExamSubmission(
                    id = obj.optString("id", "sub_${UUID.randomUUID().toString().take(8)}"),
                    examId = examId,
                    studentId = studentId,
                    studentName = obj.optString("name", "Student"),
                    rollNumber = obj.optString("roll", ""),
                    answers = jsonToStringMap(obj.optJSONObject("answers")),
                    startedAtMillis = obj.optLong("startedAt", System.currentTimeMillis()),
                    submittedAtMillis = obj.optLong("submittedAt", System.currentTimeMillis()),
                    autoSubmitted = obj.optBoolean("auto", false),
                    appSwitchCount = obj.optInt("switches", 0),
                    deviceToken = obj.optString("dev", ""),
                    relayDelivered = true
                )
                repo.saveSubmission(sub)
                repo.logAudit(examId, DeviceExamRole.TEACHER_ROOT, "SUBMISSION_ACK", "${sub.studentName} (Roll ${sub.rollNumber})")
                JSONObject().put("ack", true).put("id", sub.id).toString()
            } else {
                val exam = _uiState.value.selectedExam
                if (exam != null && kind == "SYNC_EXAM") {
                    buildEncryptedExamEnvelopeJson(exam, _uiState.value.regions)
                } else {
                    JSONObject().put("ack", true).toString()
                }
            }
        }.getOrElse {
            JSONObject().put("ack", false).toString()
        }
    }

    fun updateStudentProfile(name: String, roll: String, hostIp: String) {
        _uiState.update { it.copy(studentName = name, studentRoll = roll, studentHostIp = hostIp) }
    }

    fun setStudentDisplayMode(mode: ExamDisplayMode) {
        _uiState.update { it.copy(studentDisplayMode = mode) }
    }

    fun joinExamFromQrPayload(rawJson: String) {
        val parsed = ExamPackageCrypto.parseQrPairingPayload(rawJson)
        val embeddedHostIp = runCatching { JSONObject(rawJson).optString("ip").trim() }.getOrDefault("")
        parsed.onSuccess { imported ->
            viewModelScope.launch {
                repo.saveExam(imported)
                repo.logAudit(imported.id, DeviceExamRole.STUDENT, "EXAM_JOINED", "Paired offline via QR (${imported.joinCode})")
                _uiState.update {
                    it.copy(
                        selectedExamId = imported.id,
                        studentHostIp = embeddedHostIp.ifBlank { it.studentHostIp },
                        subScreen = ExamOsSubScreen.STUDENT_RUNNER,
                        statusMessage = if (embeddedHostIp.isNotBlank()) {
                            "Paired '${imported.title}' • Host $embeddedHostIp ready!"
                        } else {
                            "Paired with '${imported.title}' offline!"
                        }
                    )
                }
                observeExamDetails(imported.id)
            }
        }.onFailure { err ->
            _uiState.update { it.copy(errorMessage = err.message ?: "Invalid pairing payload.") }
        }
    }

    fun startStudentExamSession() {
        val exam = _uiState.value.selectedExam ?: run {
            _uiState.update { it.copy(errorMessage = "Select or join an exam first.") }
            return
        }
        if (_uiState.value.studentName.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Enter student name before starting.") }
            return
        }
        val startedAt = System.currentTimeMillis()
        val durationSec = exam.durationMinutes.coerceAtLeast(1) * 60L
        val studentId = studentKey()
        viewModelScope.launch {
            val savedDrafts = runCatching {
                repo.observeStudentAnswers(exam.id, studentId).first()
            }.getOrDefault(emptyMap())
            if (savedDrafts.isNotEmpty()) {
                _uiState.update { cur ->
                    val restored = savedDrafts.mapValues { it.value.response }
                    cur.copy(studentAnswers = restored + cur.studentAnswers)
                }
            }
            repo.logAudit(
                exam.id,
                DeviceExamRole.STUDENT,
                "EXAM_STARTED",
                "${_uiState.value.studentName} • Lock=${exam.lockedModeRequired}"
            )
        }
        _uiState.update {
            it.copy(
                studentSessionActive = true,
                studentStartedAtMillis = startedAt,
                studentRemainingSeconds = durationSec,
                studentAppSwitchCount = 0,
                lastStudentResult = null,
                errorMessage = null
            )
        }
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            var remaining = durationSec
            while (remaining > 0L && _uiState.value.studentSessionActive) {
                delay(1_000L)
                remaining--
                _uiState.update { it.copy(studentRemainingSeconds = remaining) }
            }
            if (remaining <= 0L && _uiState.value.studentSessionActive) {
                submitStudentExam(autoSubmitted = true)
            }
        }
    }

    fun recordStudentAnswer(question: ExamQuestionRegion, response: String) {
        val exam = _uiState.value.selectedExam ?: return
        val studentId = studentKey()
        val now = System.currentTimeMillis()
        _uiState.update { cur ->
            cur.copy(
                studentAnswers = cur.studentAnswers + (question.id to response),
                studentAutoSavedAtMillis = now
            )
        }
        viewModelScope.launch {
            repo.autoSaveAnswer(exam.id, studentId, question.id, question.questionNumber, response)
        }
    }

    fun recordAppSwitchDetected() {
        val st = _uiState.value
        if (!st.studentSessionActive) return
        val exam = st.selectedExam ?: return
        val nextCount = st.studentAppSwitchCount + 1
        _uiState.update { it.copy(studentAppSwitchCount = nextCount) }
        viewModelScope.launch {
            repo.logAudit(
                exam.id,
                DeviceExamRole.STUDENT,
                "APP_SWITCH_DETECTED",
                "${st.studentName} left exam screen (count #$nextCount)"
            )
        }
    }

    fun submitStudentExam(autoSubmitted: Boolean = false) {
        val st = _uiState.value
        val exam = st.selectedExam ?: return
        timerJob?.cancel()
        val submittedAt = System.currentTimeMillis()
        val studentId = studentKey()
        val devToken = ExamPackageCrypto.deriveDeviceBindingToken(exam.id, studentId, exam.examSecretHex)

        val submission = ExamSubmission(
            id = "sub_${UUID.randomUUID().toString().take(8)}",
            examId = exam.id,
            studentId = studentId,
            studentName = st.studentName.ifBlank { "Student" },
            rollNumber = st.studentRoll.trim(),
            answers = st.studentAnswers,
            startedAtMillis = st.studentStartedAtMillis.takeIf { it > 0L } ?: submittedAt,
            submittedAtMillis = submittedAt,
            autoSubmitted = autoSubmitted,
            appSwitchCount = st.studentAppSwitchCount,
            deviceToken = devToken,
            relayDelivered = false
        )

        val eval = ExamEvaluationEngine.evaluateSubmission(exam, st.regions, submission)
        viewModelScope.launch {
            repo.saveSubmission(submission)
            repo.clearDraftAnswers(exam.id, studentId)
            repo.logAudit(
                exam.id,
                DeviceExamRole.STUDENT,
                if (autoSubmitted) "AUTO_SUBMITTED" else "SUBMITTED",
                "${submission.studentName} • Score ${eval.score}/${eval.maxAutoMarks} • Switches ${submission.appSwitchCount}"
            )

            val payload = JSONObject().apply {
                put("kind", "SUBMISSION")
                put("id", submission.id)
                put("examId", submission.examId)
                put("studentId", submission.studentId)
                put("name", submission.studentName)
                put("roll", submission.rollNumber)
                put("startedAt", submission.startedAtMillis)
                put("submittedAt", submission.submittedAtMillis)
                put("auto", submission.autoSubmitted)
                put("switches", submission.appSwitchCount)
                put("dev", submission.deviceToken)
                put("answers", JSONObject().apply {
                    submission.answers.forEach { (k, v) -> put(k, v) }
                })
            }.toString()

            val packet = relayProtocol.createPacket(exam.id, RelayPacketType.ANSWER_SUBMISSION, "TEACHER_ROOT", payload)
            repo.queuePendingRelay(packet.messageId, exam.id, packet.type.name, packet.targetId, payload)

            val host = st.studentHostIp.trim().ifBlank { transport.resolveBestHostIpFallback() }
            if (host.isNotEmpty()) {
                val res = transport.sendPayloadOverSocket(host, DEFAULT_SOCKET_PORT, payload)
                if (res.isSuccess) {
                    repo.markRelayDelivered(packet.messageId)
                    repo.saveSubmission(submission.copy(relayDelivered = true))
                }
            }

            _uiState.update {
                it.copy(
                    studentSessionActive = false,
                    lastStudentResult = eval,
                    relayTelemetry = relayProtocol.telemetry(),
                    statusMessage = if (autoSubmitted) {
                        "Time up — auto-submitted & saved offline!"
                    } else {
                        "Answers saved & queued securely offline."
                    }
                )
            }
        }
    }

    fun exportAndShareMeritPdf() {
        val st = _uiState.value
        val exam = st.selectedExam ?: return
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                ExamPdfHelper.exportMeritListPdf(getApplication(), exam, st.meritList, st.regions.size)
            }
            result.onSuccess { file ->
                repo.logAudit(exam.id, st.role, "PDF_RESULT_EXPORTED", file.name)
                runCatching { ExamPdfHelper.sharePdfFile(getApplication(), file) }
                _uiState.update { it.copy(statusMessage = "PDF result sheet ready: ${file.name}") }
            }.onFailure { err ->
                _uiState.update { it.copy(errorMessage = err.message ?: "PDF export failed.") }
            }
        }
    }

    private fun recomputeMeritList() {
        val st = _uiState.value
        val exam = st.selectedExam ?: return
        val merit = ExamEvaluationEngine.buildMeritList(exam, st.regions, st.submissions)
        _uiState.update { it.copy(meritList = merit) }
    }

    private fun buildEncryptedExamEnvelopeJson(exam: ExamDefinition, regions: List<ExamQuestionRegion>): String {
        val qArr = JSONArray().apply {
            regions.forEach { r ->
                put(
                    JSONObject()
                        .put("id", r.id)
                        .put("p", r.pageIndex)
                        .put("qn", r.questionNumber)
                        .put("t", r.type.name)
                        .put("l", r.left)
                        .put("top", r.top)
                        .put("r", r.right)
                        .put("b", r.bottom)
                        .put("m", r.marks)
                )
            }
        }
        val plaintext = JSONObject()
            .put("examId", exam.id)
            .put("title", exam.title)
            .put("duration", exam.durationMinutes)
            .put("questions", qArr)
            .toString()
        val env = ExamPackageCrypto.encryptPackage(
            examId = exam.id,
            joinCode = exam.joinCode,
            plaintextPayload = plaintext,
            secretHex = exam.examSecretHex,
            expiresAtMillis = exam.expiresAtMillis
        )
        return ExamPackageCrypto.envelopeToJson(env)
    }

    private fun jsonToStringMap(obj: JSONObject?): Map<String, String> {
        if (obj == null) return emptyMap()
        val out = mutableMapOf<String, String>()
        obj.keys().forEach { k -> out[k] = obj.optString(k, "") }
        return out
    }

    private fun studentKey(): String {
        val st = _uiState.value
        return "${st.studentName.trim().lowercase()}_${st.studentRoll.trim().lowercase()}".ifBlank { "student_local" }
    }

    private val bitmapCache = android.util.LruCache<String, Bitmap>(6)

    fun loadBitmapForPath(path: String): Bitmap? {
        bitmapCache.get(path)?.let { cached ->
            if (!cached.isRecycled) return cached
            bitmapCache.remove(path)
        }
        return runCatching {
            val f = File(path)
            if (f.exists()) BitmapFactory.decodeFile(path)?.also { bitmapCache.put(path, it) } else null
        }.getOrNull()
    }

    override fun onCleared() {
        timerJob?.cancel()
        serverJob?.cancel()
        bitmapCache.evictAll()
        transport.shutdown()
        super.onCleared()
    }
}
