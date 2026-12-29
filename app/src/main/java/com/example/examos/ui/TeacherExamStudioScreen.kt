package com.example.examos.ui

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.examos.AutoMapConfidenceTier
import com.example.examos.ExamQuestionRegion
import com.example.examos.ExamQuestionType
import com.example.examos.ExamTemplateLevel
import kotlin.math.max
import kotlin.math.min

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TeacherExamStudioScreen(
    state: ExamOsUiState,
    vm: ExamOsViewModel,
    onBack: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val exam = state.selectedExam
    val activePage = state.selectedPage
    var showTemplateDialog by remember { mutableStateOf(false) }
    var showAddDigitalDialog by remember { mutableStateOf(false) }
    var dragStart by remember { mutableStateOf<Offset?>(null) }
    var dragEnd by remember { mutableStateOf<Offset?>(null) }
    var drawType by remember { mutableStateOf(ExamQuestionType.MCQ) }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 10)
    ) { uris ->
        if (uris.isNotEmpty()) vm.importImagePages(uris)
    }
    val pdfPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) vm.importPdfDocument(uri)
    }
    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        vm.startTeacherDistributionServer()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = exam?.title ?: "Teacher Studio",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1
                        )
                        Text(
                            text = exam?.let { "Code ${it.joinCode} • ${state.regions.size} Qs • ${state.pages.size} Page(s)" }
                                ?: "Select an exam",
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.primary
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("studio_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (exam != null) {
                        IconButton(onClick = { vm.deleteSelectedExam() }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete exam")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = cs.surface)
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item { Spacer(Modifier.height(4.dp)) }

                state.statusMessage?.let { msg ->
                    item { StatusBanner(msg, isError = false, onDismiss = vm::clearMessages) }
                }
                state.errorMessage?.let { msg ->
                    item { StatusBanner(msg, isError = true, onDismiss = vm::clearMessages) }
                }
                if (state.isBusy) {
                    item {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Text("Processing offline...", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                // Import Paper & AutoMap Actions
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = cs.surfaceVariant.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, cs.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("1. Visual Paper Import & AutoMap", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        imagePicker.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("studio_import_photo_button")
                                ) {
                                    Text("Photo(s)")
                                }
                                OutlinedButton(
                                    onClick = { pdfPicker.launch(arrayOf("application/pdf")) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("studio_import_pdf_button")
                                ) {
                                    Text("PDF")
                                }
                                OutlinedButton(
                                    onClick = { showAddDigitalDialog = true },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("studio_add_digital_q_button")
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Grid Q")
                                }
                            }
                            if (state.pages.isNotEmpty()) {
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    state.pages.forEach { pg ->
                                        FilterChip(
                                            selected = pg.pageIndex == activePage?.pageIndex,
                                            onClick = { vm.selectPageIndex(pg.pageIndex) },
                                            label = { Text("P${pg.pageIndex + 1}") },
                                            modifier = Modifier.minimumInteractiveComponentSize()
                                        )
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { vm.runAutoMapOnCurrentPage() },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("studio_run_automap_button")
                                    ) {
                                        Icon(Icons.Rounded.Star, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Run AutoMap")
                                    }
                                    OutlinedButton(
                                        onClick = { showTemplateDialog = true },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("studio_save_atle_button")
                                    ) {
                                        Text("Save ATLE")
                                    }
                                }
                            }
                            state.lastAutoMap?.let { am ->
                                Text(
                                    "AutoMap (${am.processingTimeMs}ms • ${am.detectedColumns}-col): ${am.autoAcceptedCount} Green Auto • ${am.previewCount} Amber Preview • ${am.reviewCount} Red Review",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.primary
                                )
                            }
                        }
                    }
                }

                // Interactive Tap-to-Map Page Canvas
                if (activePage != null) {
                    item {
                        val pageBmp = remember(activePage.imagePath) { vm.loadBitmapForPath(activePage.imagePath) }
                        if (pageBmp != null) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, cs.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        "Drag on the paper to manually add a question box (${drawType.label})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = cs.onSurfaceVariant
                                    )
                                    Row(
                                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        ExamQuestionType.entries.forEach { t ->
                                            FilterChip(
                                                selected = drawType == t,
                                                onClick = { drawType = t },
                                                label = { Text(t.label) },
                                                modifier = Modifier.minimumInteractiveComponentSize()
                                            )
                                        }
                                    }
                                    val aspect = (pageBmp.width.toFloat() / pageBmp.height.coerceAtLeast(1).toFloat()).coerceIn(0.55f, 1.4f)
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(aspect)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(Color.White)
                                            .pointerInput(activePage.pageIndex, drawType) {
                                                detectDragGestures(
                                                    onDragStart = { start ->
                                                        dragStart = start
                                                        dragEnd = start
                                                    },
                                                    onDrag = { change, _ ->
                                                        change.consume()
                                                        dragEnd = change.position
                                                    },
                                                    onDragEnd = {
                                                        val s = dragStart
                                                        val e = dragEnd
                                                        if (s != null && e != null && size.width > 0 && size.height > 0) {
                                                            val l = min(s.x, e.x) / size.width
                                                            val r = max(s.x, e.x) / size.width
                                                            val t = min(s.y, e.y) / size.height
                                                            val b = max(s.y, e.y) / size.height
                                                            if (r - l > 0.04f && b - t > 0.025f) {
                                                                vm.addManualRegion(l, t, r, b, drawType)
                                                            }
                                                        }
                                                        dragStart = null
                                                        dragEnd = null
                                                    },
                                                    onDragCancel = {
                                                        dragStart = null
                                                        dragEnd = null
                                                    }
                                                )
                                            }
                                    ) {
                                        Image(
                                            bitmap = pageBmp.asImageBitmap(),
                                            contentDescription = "Question paper page ${activePage.pageIndex + 1}",
                                            contentScale = ContentScale.FillBounds,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        Canvas(modifier = Modifier.fillMaxSize()) {
                                            state.currentPageRegions.forEach { region ->
                                                val boxColor = when (region.confidenceTier) {
                                                    AutoMapConfidenceTier.AUTO_ACCEPTED -> Color(0xFF10B981)
                                                    AutoMapConfidenceTier.PREVIEW -> Color(0xFFF59E0B)
                                                    AutoMapConfidenceTier.NEEDS_REVIEW -> Color(0xFFEF4444)
                                                }
                                                val topLeft = Offset(region.left * size.width, region.top * size.height)
                                                val boxSize = Size(
                                                    (region.right - region.left) * size.width,
                                                    (region.bottom - region.top) * size.height
                                                )
                                                drawRect(color = boxColor.copy(alpha = 0.16f), topLeft = topLeft, size = boxSize)
                                                drawRect(color = boxColor, topLeft = topLeft, size = boxSize, style = Stroke(width = 3f))
                                            }
                                            val s = dragStart
                                            val e = dragEnd
                                            if (s != null && e != null) {
                                                val tl = Offset(min(s.x, e.x), min(s.y, e.y))
                                                val sz = Size(max(s.x, e.x) - tl.x, max(s.y, e.y) - tl.y)
                                                drawRect(color = Color(0xFF047857).copy(alpha = 0.2f), topLeft = tl, size = sz)
                                                drawRect(color = Color(0xFF047857), topLeft = tl, size = sz, style = Stroke(width = 4f))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // ATLE Saved Templates
                if (state.templates.isNotEmpty() && activePage != null) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = cs.surface,
                            border = BorderStroke(1.dp, cs.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("ATLE Learned Templates", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                state.templates.take(5).forEach { tpl ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(tpl.name, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold))
                                            Text(
                                                "${tpl.level.label} • ${tpl.columnCount}-col • ${tpl.sampleRegions.size} sample(s)",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = cs.onSurfaceVariant
                                            )
                                        }
                                        TextButton(onClick = { vm.applyTemplateToCurrentPage(tpl, fillRemaining = true) }) {
                                            Text("Apply")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Quick Answer Key Editor
                item {
                    Text(
                        text = "2. Quick Answer Key (${state.regions.size})",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                }

                if (state.regions.isEmpty()) {
                    item {
                        Text(
                            "Import a paper and tap Run AutoMap, drag boxes manually, or tap Grid Q to add questions.",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                } else {
                    items(state.regions.sortedWith(compareBy({ it.pageIndex }, { it.questionNumber })), key = { it.id }) { q ->
                        AnswerKeyRow(
                            region = q,
                            onUpdate = vm::updateRegion,
                            onDelete = { vm.deleteRegion(q.id) }
                        )
                    }
                }

                // Encrypt & Distribute Section
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = cs.primaryContainer,
                        border = BorderStroke(1.dp, cs.primary.copy(alpha = 0.3f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.Lock, contentDescription = null, tint = cs.primary, modifier = Modifier.size(18.dp))
                                Text(
                                    "3. Encrypt & Distribute Offline",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = cs.onPrimaryContainer
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                Button(
                                    onClick = { vm.prepareEncryptedDistribution() },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("studio_encrypt_qr_button")
                                ) {
                                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Generate QR")
                                }
                                OutlinedButton(
                                    onClick = {
                                        if (state.transportStatus.serverRunning) {
                                            vm.stopTeacherDistributionServer()
                                        } else if (vm.transport.hasRequiredPermissions()) {
                                            vm.startTeacherDistributionServer()
                                        } else {
                                            permLauncher.launch(vm.transport.requiredRuntimePermissions())
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("studio_toggle_server_button")
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (state.transportStatus.serverRunning) "Stop Hub" else "Start Hub")
                                }
                            }
                            if (state.transportStatus.serverRunning) {
                                Text(
                                    "Hub active on local port ${state.transportStatus.serverPort} • BLE Beacon=${state.transportStatus.bleAdvertising}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.primary
                                )
                            }
                            val qrBmp: Bitmap? = state.qrBitmap
                            if (qrBmp != null) {
                                Surface(shape = RoundedCornerShape(12.dp), color = Color.White) {
                                    Image(
                                        bitmap = qrBmp.asImageBitmap(),
                                        contentDescription = "Signed Exam OS Pairing QR",
                                        modifier = Modifier
                                            .size(210.dp)
                                            .padding(10.dp)
                                    )
                                }
                                Text(
                                    "Join Code: ${exam?.joinCode.orEmpty()} • Encrypted AES-256-GCM",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = cs.onPrimaryContainer
                                )
                            }
                        }
                    }
                }

                item { Spacer(Modifier.height(32.dp)) }
            }
        }
    }

    if (showTemplateDialog) {
        SaveAtleDialog(
            onDismiss = { showTemplateDialog = false },
            onSave = { name, level, publisher, optionLayout ->
                showTemplateDialog = false
                vm.saveCurrentPageAsTemplate(name, level, publisher, optionLayout)
            }
        )
    }
    if (showAddDigitalDialog) {
        AddDigitalQuestionDialog(
            onDismiss = { showAddDigitalDialog = false },
            onAdd = { type, correct, marks ->
                showAddDigitalDialog = false
                vm.addDigitalOnlyQuestion(type, correct, marks)
            }
        )
    }
}

@Composable
private fun AnswerKeyRow(
    region: ExamQuestionRegion,
    onUpdate: (ExamQuestionRegion) -> Unit,
    onDelete: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = cs.surface,
        border = BorderStroke(1.dp, cs.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(
                        Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = when (region.confidenceTier) {
                            AutoMapConfidenceTier.AUTO_ACCEPTED -> Color(0xFF10B981)
                            AutoMapConfidenceTier.PREVIEW -> Color(0xFFF59E0B)
                            AutoMapConfidenceTier.NEEDS_REVIEW -> Color(0xFFEF4444)
                        },
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        "Q${region.questionNumber} • P${region.pageIndex + 1} • ${region.type.label} (${(region.confidence * 100).toInt()}%)",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.Delete, contentDescription = "Delete Q${region.questionNumber}", modifier = Modifier.size(18.dp))
                }
            }
            when (region.type) {
                ExamQuestionType.MCQ -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("A", "B", "C", "D").forEach { opt ->
                            FilterChip(
                                selected = region.correctAnswer.equals(opt, ignoreCase = true),
                                onClick = { onUpdate(region.copy(correctAnswer = opt)) },
                                label = { Text(opt) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                        }
                    }
                }
                ExamQuestionType.TRUE_FALSE -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("TRUE", "FALSE").forEach { opt ->
                            FilterChip(
                                selected = region.correctAnswer.equals(opt, ignoreCase = true),
                                onClick = { onUpdate(region.copy(correctAnswer = opt)) },
                                label = { Text(opt) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            )
                        }
                    }
                }
                else -> {
                    OutlinedTextField(
                        value = region.correctAnswer,
                        onValueChange = { onUpdate(region.copy(correctAnswer = it)) },
                        label = { Text("Expected Answer / Rubric") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun SaveAtleDialog(
    onDismiss: () -> Unit,
    onSave: (String, ExamTemplateLevel, String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var publisher by remember { mutableStateOf("") }
    var optionLayout by remember { mutableStateOf("2x2 Grid") }
    var level by remember { mutableStateOf(ExamTemplateLevel.BOOK) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Save ATLE Template", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Teach SOLDIER this book/chapter layout once so future pages auto-map offline.",
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Template Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = publisher, onValueChange = { publisher = it }, label = { Text("Book / Publisher") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = optionLayout, onValueChange = { optionLayout = it }, label = { Text("Option Layout (e.g. 2x2 Grid)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ExamTemplateLevel.entries.forEach { lv ->
                        FilterChip(selected = level == lv, onClick = { level = lv }, label = { Text(lv.name) }, modifier = Modifier.minimumInteractiveComponentSize())
                    }
                }
            }
        },
        confirmButton = { Button(onClick = { onSave(name, level, publisher, optionLayout) }) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun AddDigitalQuestionDialog(
    onDismiss: () -> Unit,
    onAdd: (ExamQuestionType, String, Double) -> Unit
) {
    var type by remember { mutableStateOf(ExamQuestionType.MCQ) }
    var correct by remember { mutableStateOf("A") }
    var marks by remember { mutableStateOf("1") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Digital Grid Question", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ExamQuestionType.entries.forEach { t ->
                        FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t.label) }, modifier = Modifier.minimumInteractiveComponentSize())
                    }
                }
                OutlinedTextField(value = correct, onValueChange = { correct = it }, label = { Text("Correct Answer") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = marks, onValueChange = { marks = it }, label = { Text("Marks") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = { Button(onClick = { onAdd(type, correct, marks.toDoubleOrNull() ?: 1.0) }) { Text("Add") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
