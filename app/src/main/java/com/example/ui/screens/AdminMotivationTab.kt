package com.example.ui.screens

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.remote.GitHubReleasesMediaHelper
import com.example.data.remote.MotivationDoc
import com.example.hope.HopeCatalog
import com.example.hope.MotivationTrigger
import com.example.ui.components.MotivationImageLoader
import com.example.ui.components.StatusPill
import com.example.ui.theme.AlertRed
import com.example.ui.theme.AmberGoldSoft
import com.example.ui.theme.BorderLight
import com.example.ui.theme.GuardGreen
import com.example.ui.theme.GuardGreenSoft
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NeonBlueSoft
import com.example.ui.theme.NeonPurpleSoft
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceSoft
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * STRICTLY ADMIN-ONLY CMS for Attar Prohori Hope & Motivation Center:
 * Full Date & Time scheduling, Daily window, Weekday targeting, Content categories,
 * Video/Audio/Image delivery, Campaigns, Trigger rules, Consent-First toggles, Edit Mode, & Analytics.
 */
@Composable
internal fun AdminMotivationTabContent(
    motivations: List<MotivationDoc>,
    isBusy: Boolean,
    onSaveMotivation: (draft: MotivationDoc, existingId: String?, onDone: () -> Unit) -> Unit,
    onToggleActive: (String, Boolean) -> Unit,
    onDeleteMotivation: (String) -> Unit,
    onPreviewMotivation: (MotivationDoc) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val dateFmt = remember { SimpleDateFormat("dd MMM yyyy • h:mm a", Locale.US) }
    val nowMillis = remember(motivations.size) { System.currentTimeMillis() }

    // Draft fields
    var editingId by remember { mutableStateOf<String?>(null) }
    var title by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var sourceRef by remember { mutableStateOf("") }
    var campaignName by remember { mutableStateOf("") }
    var contentType by remember { mutableStateOf("QUOTE") }
    var category by remember { mutableStateOf("HOPE") }
    var displayMode by remember { mutableStateOf("FULLSCREEN") }
    var accentHex by remember { mutableStateOf("#10B981") }
    var targetReligion by remember { mutableStateOf("ALL") }
    var targetCountry by remember { mutableStateOf("ALL") }
    var targetLanguage by remember { mutableStateOf("ALL") }
    var targetUserId by remember { mutableStateOf("") }
    var triggerType by remember { mutableStateOf("ANY") }

    // Date & Time Scheduling
    var startAtMillis by remember { mutableLongStateOf(0L) }
    var endAtMillis by remember { mutableLongStateOf(0L) }
    var dailyStartMinute by remember { mutableIntStateOf(-1) }
    var dailyEndMinute by remember { mutableIntStateOf(-1) }
    var activeDaysMask by remember { mutableIntStateOf(127) }
    var maxDisplaysPerDay by remember { mutableIntStateOf(1) }

    // Media & Consent
    var imageUrl by remember { mutableStateOf("") }
    var audioUrl by remember { mutableStateOf("") }
    var videoUrl by remember { mutableStateOf("") }
    var soundPreset by remember { mutableStateOf("CHIME") }
    var speakAloud by remember { mutableStateOf(true) }
    var autoDownload by remember { mutableStateOf(true) }
    var requireConsentPlay by remember { mutableStateOf(true) }
    var requireViewSeconds by remember { mutableIntStateOf(10) }

    var localPhotoStatus by remember { mutableStateOf<String?>(null) }
    var previewBmp by remember { mutableStateOf<Bitmap?>(null) }

    fun resetForm() {
        editingId = null
        title = ""
        message = ""
        sourceRef = ""
        campaignName = ""
        contentType = "QUOTE"
        category = "HOPE"
        displayMode = "FULLSCREEN"
        accentHex = "#10B981"
        targetReligion = "ALL"
        targetCountry = "ALL"
        targetLanguage = "ALL"
        targetUserId = ""
        triggerType = "ANY"
        startAtMillis = 0L
        endAtMillis = 0L
        dailyStartMinute = -1
        dailyEndMinute = -1
        activeDaysMask = 127
        maxDisplaysPerDay = 1
        imageUrl = ""
        audioUrl = ""
        videoUrl = ""
        soundPreset = "CHIME"
        speakAloud = true
        autoDownload = true
        requireConsentPlay = true
        requireViewSeconds = 10
        localPhotoStatus = null
    }

    fun loadForEdit(doc: MotivationDoc) {
        editingId = doc.id
        title = doc.title
        message = doc.resolvedMessage()
        sourceRef = doc.sourceRef
        campaignName = doc.campaignName
        contentType = doc.contentType.ifBlank { "QUOTE" }
        category = doc.category.ifBlank { "HOPE" }
        displayMode = doc.displayMode.ifBlank { "FULLSCREEN" }
        accentHex = doc.accentHex.ifBlank { "#10B981" }
        targetReligion = doc.targetReligion.ifBlank { "ALL" }
        targetCountry = doc.targetCountry.ifBlank { "ALL" }
        targetLanguage = doc.targetLanguage.ifBlank { "ALL" }
        targetUserId = doc.targetUserId
        triggerType = doc.triggerType.ifBlank { "ANY" }
        startAtMillis = doc.startAtMillis
        endAtMillis = doc.endAtMillis
        dailyStartMinute = doc.dailyStartMinute
        dailyEndMinute = doc.dailyEndMinute
        activeDaysMask = doc.activeDaysMask
        maxDisplaysPerDay = doc.maxDisplaysPerDay
        imageUrl = doc.imageUrl
        audioUrl = doc.audioUrl
        videoUrl = doc.videoUrl
        soundPreset = doc.soundPreset.ifBlank { "CHIME" }
        speakAloud = doc.speakMessageAloud
        autoDownload = doc.autoDownload
        requireConsentPlay = doc.requireConsentPlay
        requireViewSeconds = doc.requireViewSeconds
        localPhotoStatus = null
    }

    fun pickDateTime(initialMillis: Long, onPicked: (Long) -> Unit) {
        val cal = Calendar.getInstance().apply {
            if (initialMillis > 0L) timeInMillis = initialMillis
        }
        DatePickerDialog(
            context,
            { _, year, month, day ->
                TimePickerDialog(
                    context,
                    { _, hour, minute ->
                        val chosen = Calendar.getInstance().apply {
                            set(year, month, day, hour, minute, 0)
                            set(Calendar.MILLISECOND, 0)
                        }
                        onPicked(chosen.timeInMillis)
                    },
                    cal.get(Calendar.HOUR_OF_DAY),
                    cal.get(Calendar.MINUTE),
                    false
                ).show()
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    fun pickMinuteOfDay(initialMinute: Int, onPicked: (Int) -> Unit) {
        val initH = if (initialMinute in 0..1439) initialMinute / 60 else 9
        val initM = if (initialMinute in 0..1439) initialMinute % 60 else 0
        TimePickerDialog(context, { _, h, m -> onPicked(h * 60 + m) }, initH, initM, false).show()
    }

    fun buildDraft(): MotivationDoc = MotivationDoc(
        id = editingId ?: "preview_local",
        title = title.trim(),
        message = message.trim(),
        sourceRef = sourceRef.trim(),
        campaignName = campaignName.trim(),
        contentType = contentType,
        category = category,
        displayMode = displayMode,
        accentHex = accentHex,
        targetReligion = targetReligion,
        targetCountry = targetCountry,
        targetLanguage = targetLanguage,
        targetUserId = targetUserId.trim(),
        triggerType = triggerType,
        startAtMillis = startAtMillis,
        endAtMillis = endAtMillis,
        dailyStartMinute = dailyStartMinute,
        dailyEndMinute = dailyEndMinute,
        activeDaysMask = activeDaysMask,
        maxDisplaysPerDay = maxDisplaysPerDay,
        imageUrl = imageUrl.trim(),
        audioUrl = audioUrl.trim(),
        videoUrl = videoUrl.trim(),
        soundPreset = soundPreset,
        speakMessageAloud = speakAloud,
        autoDownload = autoDownload,
        requireConsentPlay = requireConsentPlay,
        requireViewSeconds = requireViewSeconds,
        active = true
    )

    LaunchedEffect(imageUrl) {
        previewBmp = if (imageUrl.isNotBlank()) MotivationImageLoader.loadBitmap(imageUrl, context) else null
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            localPhotoStatus = "Compressing photo for low-cost delivery..."
            scope.launch {
                val res = MotivationImageLoader.encodeUriToCompactDataUri(context, uri)
                res.onSuccess { dataUri ->
                    imageUrl = dataUri
                    val approxKb = (dataUri.length * 3 / 4) / 1024
                    localPhotoStatus = "Photo ready (${approxKb} KB inline • Zero Storage cost)"
                }.onFailure { err ->
                    localPhotoStatus = err.localizedMessage ?: "Photo compression failed."
                }
            }
        }
    }

    // Aggregate Analytics
    val liveCount = motivations.count { it.scheduleStatusLabel(nowMillis) == "LIVE" }
    val scheduledCount = motivations.count { it.scheduleStatusLabel(nowMillis) == "SCHEDULED" }
    val totalViews = motivations.sumOf { it.viewCount }
    val totalListens = motivations.sumOf { it.listenCount }
    val totalSaved = motivations.sumOf { it.savedCount }

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Analytics Summary Strip
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = cs.surface,
                border = BorderStroke(1.dp, GuardGreen.copy(alpha = 0.35f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "HOPE & MOTIVATION ANALYTICS",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = GuardGreenSoft
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AdminStatTile("Live", "$liveCount", GuardGreenSoft, Modifier.weight(1f))
                        AdminStatTile("Scheduled", "$scheduledCount", AmberGoldSoft, Modifier.weight(1f))
                        AdminStatTile("Views", "$totalViews", NeonBlueSoft, Modifier.weight(1f))
                        AdminStatTile("Listens", "$totalListens", NeonPurpleSoft, Modifier.weight(1f))
                        AdminStatTile("Saved", "$totalSaved", GuardGreenSoft, Modifier.weight(1f))
                    }
                }
            }
        }

        // Composer / Editor Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = cs.surface,
                border = BorderStroke(1.dp, if (editingId != null) AmberGoldSoft else BorderLight),
                shadowElevation = 2.dp
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.NotificationsActive, contentDescription = null, tint = GuardGreenSoft, modifier = Modifier.size(22.dp))
                            Column {
                                Text(
                                    text = if (editingId != null) "Edit Scheduled Campaign" else "Create Motivation Campaign",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = cs.onSurface
                                )
                                Text(
                                    text = "Admin CMS • Date/Time schedule, media cache & consent-first play",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant
                                )
                            }
                        }
                        if (editingId != null) {
                            IconButton(onClick = { resetForm() }, modifier = Modifier.minimumInteractiveComponentSize()) {
                                Icon(Icons.Rounded.Close, contentDescription = "Cancel edit", tint = AlertRed)
                            }
                        }
                    }

                    // Content Type & Display Mode
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("CONTENT TYPE", style = MaterialTheme.typography.labelSmall, color = GuardGreenSoft)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            HopeCatalog.contentTypes.forEach { (code, label) ->
                                FilterChip(selected = contentType == code, onClick = { contentType = code }, label = { Text(label) })
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("CATEGORY", style = MaterialTheme.typography.labelSmall, color = NeonBlueSoft)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            HopeCatalog.categories.forEach { (code, label) ->
                                FilterChip(selected = category == code, onClick = { category = code }, label = { Text(label) })
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        FilterChip(selected = displayMode == "FULLSCREEN", onClick = { displayMode = "FULLSCREEN" }, label = { Text("Full-Screen Popup") })
                        FilterChip(selected = displayMode == "FLOATING", onClick = { displayMode = "FLOATING" }, label = { Text("Floating Overlay") })
                    }

                    // Custom Screen Theme Accent
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("ACCENT", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                        HopeCatalog.accentPresets.forEach { (hex, label) ->
                            val col = runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrDefault(GuardGreen)
                            Surface(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .clickable { accentHex = hex },
                                shape = CircleShape,
                                color = col,
                                border = BorderStroke(if (accentHex == hex) 3.dp else 1.dp, if (accentHex == hex) InkPrimary else BorderLight)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    if (accentHex == hex) Text("✓", color = Color.White, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = campaignName,
                        onValueChange = { if (it.length <= 80) campaignName = it },
                        label = { Text("Campaign Name (Optional)") },
                        placeholder = { Text("e.g., Exam Week Hope Drive") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = title,
                        onValueChange = { if (it.length <= 120) title = it },
                        label = { Text("Headline Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("mot_title_input")
                    )

                    OutlinedTextField(
                        value = message,
                        onValueChange = { if (it.length <= 1000) message = it },
                        label = { Text("Motivation Message (English / Bangla)") },
                        minLines = 3,
                        maxLines = 6,
                        modifier = Modifier.fillMaxWidth().testTag("mot_message_input")
                    )

                    OutlinedTextField(
                        value = sourceRef,
                        onValueChange = { if (it.length <= 120) sourceRef = it },
                        label = { Text("Source / Credit (Optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    // DATE & TIME SCHEDULING SECTION
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = cs.surfaceVariant,
                        border = BorderStroke(1.dp, AmberGoldSoft.copy(alpha = 0.4f))
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = AmberGoldSoft, modifier = Modifier.size(18.dp))
                                Text("DATE & TIME SCHEDULE", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = AmberGoldSoft)
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = { pickDateTime(startAtMillis) { startAtMillis = it } },
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("mot_start_datetime_btn")
                                ) {
                                    Text(
                                        text = if (startAtMillis > 0L) dateFmt.format(Date(startAtMillis)) else "Start Date/Time",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                                if (startAtMillis > 0L) {
                                    IconButton(onClick = { startAtMillis = 0L }, modifier = Modifier.minimumInteractiveComponentSize()) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Clear start date", tint = AlertRed)
                                    }
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = { pickDateTime(endAtMillis) { endAtMillis = it } },
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("mot_end_datetime_btn")
                                ) {
                                    Text(
                                        text = if (endAtMillis > 0L) dateFmt.format(Date(endAtMillis)) else "End Date/Time",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                                if (endAtMillis > 0L) {
                                    IconButton(onClick = { endAtMillis = 0L }, modifier = Modifier.minimumInteractiveComponentSize()) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Clear end date", tint = AlertRed)
                                    }
                                }
                            }

                            // Daily Window (e.g., show only between 7:00 PM and 11:00 PM)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = { pickMinuteOfDay(dailyStartMinute) { dailyStartMinute = it } },
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (dailyStartMinute >= 0) "From ${HopeCatalog.formatMinutes(dailyStartMinute)}" else "Daily Start",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                                OutlinedButton(
                                    onClick = { pickMinuteOfDay(dailyEndMinute) { dailyEndMinute = it } },
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    Text(
                                        text = if (dailyEndMinute >= 0) "To ${HopeCatalog.formatMinutes(dailyEndMinute)}" else "Daily End",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                                if (dailyStartMinute >= 0 || dailyEndMinute >= 0) {
                                    IconButton(
                                        onClick = { dailyStartMinute = -1; dailyEndMinute = -1 },
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Clear daily window", tint = AlertRed)
                                    }
                                }
                            }

                            // Active Weekdays (Mon=0..Sun=6)
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("M", "T", "W", "T", "F", "S", "S").forEachIndexed { idx, lbl ->
                                    val selected = (activeDaysMask and (1 shl idx)) != 0
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            activeDaysMask = if (selected) activeDaysMask and (1 shl idx).inv() else activeDaysMask or (1 shl idx)
                                        },
                                        label = { Text(lbl) }
                                    )
                                }
                            }
                        }
                    }

                    // Targeting: Religion, Country, Language, User UID, Trigger, Display Frequency
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("AUDIENCE RELIGION", style = MaterialTheme.typography.labelSmall, color = GuardGreenSoft)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("ALL" to "All Users", "MUSLIM" to "Muslim Only", "NON_MUSLIM" to "Non-Muslim Only")
                                .forEach { (code, label) ->
                                    FilterChip(selected = targetReligion == code, onClick = { targetReligion = code }, label = { Text(label) })
                                }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("COUNTRY & LANGUAGE", style = MaterialTheme.typography.labelSmall, color = NeonBlueSoft)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            HopeCatalog.countries.forEach { (code, label) ->
                                FilterChip(selected = targetCountry == code, onClick = { targetCountry = code }, label = { Text(label) })
                            }
                        }
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            HopeCatalog.languages.forEach { (code, label) ->
                                FilterChip(selected = targetLanguage == code, onClick = { targetLanguage = code }, label = { Text(label) })
                            }
                        }
                    }

                    OutlinedTextField(
                        value = targetUserId,
                        onValueChange = { if (it.length <= 128) targetUserId = it },
                        label = { Text("Target Specific User UID (Optional)") },
                        placeholder = { Text("Leave blank to send to matching audience") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("SMART TRIGGER", style = MaterialTheme.typography.labelSmall, color = NeonPurpleSoft)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MotivationTrigger.entries.forEach { tr ->
                                FilterChip(selected = triggerType == tr.code, onClick = { triggerType = tr.code }, label = { Text(tr.label) })
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("DISPLAY FREQUENCY / DAY", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(1 to "1× / day", 2 to "2× / day", 3 to "3× / day", 5 to "5× / day", 0 to "Unlimited").forEach { (cap, label) ->
                                FilterChip(selected = maxDisplaysPerDay == cap, onClick = { maxDisplaysPerDay = cap }, label = { Text(label) })
                            }
                        }
                    }

                    // Media: Image / Audio / Video
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("MEDIA (IMAGE / AUDIO / VIDEO)", style = MaterialTheme.typography.labelSmall, color = NeonBlueSoft)
                            OutlinedButton(
                                onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                modifier = Modifier.height(48.dp)
                            ) {
                                Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Pick Photo")
                            }
                        }

                        GitHubReleasesMediaPickerCard(
                            onAssetSelected = { asset ->
                                when (asset.kind) {
                                    GitHubReleasesMediaHelper.AssetKind.IMAGE -> {
                                        imageUrl = asset.downloadUrl
                                        localPhotoStatus = "Attached from GitHub Releases (0 cost): ${asset.name}"
                                        if (contentType == "QUOTE") contentType = "POSTER"
                                    }
                                    GitHubReleasesMediaHelper.AssetKind.AUDIO -> {
                                        audioUrl = asset.downloadUrl
                                        contentType = "AUDIO"
                                    }
                                    GitHubReleasesMediaHelper.AssetKind.VIDEO -> {
                                        videoUrl = asset.downloadUrl
                                        contentType = "VIDEO"
                                    }
                                    else -> Unit
                                }
                                autoDownload = true
                            }
                        )

                        if (GitHubReleasesMediaHelper.isGitHubHostedMediaUrl(imageUrl) ||
                            GitHubReleasesMediaHelper.isGitHubHostedMediaUrl(audioUrl) ||
                            GitHubReleasesMediaHelper.isGitHubHostedMediaUrl(videoUrl)
                        ) {
                            StatusPill(text = "GITHUB RELEASES • 0 COST", color = GuardGreen)
                        }

                        OutlinedTextField(
                            value = if (imageUrl.startsWith("data:image")) "(Inline compressed photo attached)" else imageUrl,
                            onValueChange = { if (!it.startsWith("(Inline")) { imageUrl = it; localPhotoStatus = null } },
                            label = { Text("Image HTTPS URL (or Pick Photo)") },
                            singleLine = true,
                            trailingIcon = {
                                if (imageUrl.isNotBlank()) {
                                    IconButton(onClick = { imageUrl = ""; localPhotoStatus = null }, modifier = Modifier.minimumInteractiveComponentSize()) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Clear image", tint = AlertRed)
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (localPhotoStatus != null) {
                            Text(localPhotoStatus.orEmpty(), style = MaterialTheme.typography.bodySmall, color = GuardGreenSoft)
                        }
                        if (previewBmp != null) {
                            Image(
                                bitmap = previewBmp!!.asImageBitmap(),
                                contentDescription = "Popup preview",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxWidth().height(132.dp).clip(RoundedCornerShape(14.dp))
                            )
                        }

                        OutlinedTextField(
                            value = audioUrl,
                            onValueChange = { if (it.length <= 500) audioUrl = it },
                            label = { Text("Audio / Voice HTTPS URL (MP3/M4A)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = videoUrl,
                            onValueChange = { if (it.length <= 500) videoUrl = it },
                            label = { Text("Video HTTPS URL (MP4)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("CHIME" to "Chime", "GENTLE" to "Gentle", "BELL" to "Bell", "NONE" to "Silent")
                                .forEach { (code, label) ->
                                    FilterChip(selected = soundPreset == code, onClick = { soundPreset = code }, label = { Text(label) })
                                }
                        }

                        AdminToggleRow("Auto-Download Offline Cache", "Save media locally for offline viewing", autoDownload) { autoDownload = it }
                        AdminToggleRow("Consent-First Playback", "Never auto-play audio/video without user tap", requireConsentPlay) { requireConsentPlay = it }
                        AdminToggleRow("TTS Voice Readout Option", "Allow users to listen via voice when no audio URL", speakAloud) { speakAloud = it }
                    }

                    // Mandatory view time
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.Timer, contentDescription = null, tint = AmberGoldSoft, modifier = Modifier.size(18.dp))
                            Text("MANDATORY VIEW TIME (FULLSCREEN)", style = MaterialTheme.typography.labelSmall, color = AmberGoldSoft)
                        }
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(0 to "Instant", 5 to "5s", 10 to "10s", 15 to "15s", 30 to "30s", 60 to "60s")
                                .forEach { (sec, label) ->
                                    FilterChip(selected = requireViewSeconds == sec, onClick = { requireViewSeconds = sec }, label = { Text(label) })
                                }
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            enabled = title.trim().length >= 2 && message.trim().length >= 4,
                            onClick = { onPreviewMotivation(buildDraft()) },
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Preview")
                        }
                        Button(
                            enabled = !isBusy && title.trim().length >= 2 && message.trim().length >= 4,
                            onClick = {
                                onSaveMotivation(buildDraft(), editingId) { resetForm() }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = GuardGreen, contentColor = PureWhite),
                            modifier = Modifier.weight(1.4f).height(48.dp).testTag("mot_publish_button")
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (editingId != null) "Save Update" else "Publish", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "CAMPAIGNS & SCHEDULED POPUPS (${motivations.size})",
                style = MaterialTheme.typography.labelMedium,
                color = GuardGreenSoft
            )
        }

        if (motivations.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = cs.surfaceVariant,
                    border = BorderStroke(1.dp, BorderLight)
                ) {
                    Text(
                        text = "No motivation campaigns published yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(motivations, key = { it.id }) { doc ->
                val statusLabel = doc.scheduleStatusLabel(nowMillis)
                val statusColor = when (statusLabel) {
                    "LIVE" -> GuardGreenSoft
                    "SCHEDULED", "WAITING TIME" -> AmberGoldSoft
                    "EXPIRED" -> AlertRed
                    else -> InkSecondary
                }
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = cs.surface,
                    border = BorderStroke(1.dp, BorderLight)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().background(cs.surface).padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(doc.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = cs.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (doc.campaignName.isNotBlank()) {
                                    Text("Campaign: ${doc.campaignName}", style = MaterialTheme.typography.labelSmall, color = GuardGreenSoft)
                                }
                                Text(doc.resolvedMessage(), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                            Switch(
                                checked = doc.active,
                                enabled = !isBusy,
                                onCheckedChange = { onToggleActive(doc.id, it) },
                                colors = SwitchDefaults.colors(checkedThumbColor = PureWhite, checkedTrackColor = GuardGreen)
                            )
                        }

                        if (doc.startAtMillis > 0L || doc.endAtMillis > 0L || doc.dailyStartMinute >= 0) {
                            val schedTxt = buildString {
                                if (doc.startAtMillis > 0L) append("From ${dateFmt.format(Date(doc.startAtMillis))} ")
                                if (doc.endAtMillis > 0L) append("Until ${dateFmt.format(Date(doc.endAtMillis))} ")
                                if (doc.dailyStartMinute >= 0 && doc.dailyEndMinute >= 0) {
                                    append("• Daily ${HopeCatalog.formatMinutes(doc.dailyStartMinute)}–${HopeCatalog.formatMinutes(doc.dailyEndMinute)}")
                                }
                            }
                            Text(schedTxt.trim(), style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily), color = AmberGoldSoft)
                        }

                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            StatusPill(text = statusLabel, color = statusColor)
                            StatusPill(text = doc.contentType, color = NeonBlueSoft)
                            StatusPill(text = "${doc.targetReligion}/${doc.targetCountry}", color = NeonPurpleSoft)
                            StatusPill(text = "V:${doc.viewCount} L:${doc.listenCount} S:${doc.savedCount}", color = GuardGreenSoft)
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            IconButton(onClick = { onPreviewMotivation(doc) }, modifier = Modifier.minimumInteractiveComponentSize()) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = "Preview", tint = GuardGreenSoft)
                            }
                            IconButton(onClick = { loadForEdit(doc) }, modifier = Modifier.minimumInteractiveComponentSize()) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Edit campaign", tint = AmberGoldSoft)
                            }
                            IconButton(enabled = !isBusy, onClick = { onDeleteMotivation(doc.id) }, modifier = Modifier.minimumInteractiveComponentSize()) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = AlertRed)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminStatTile(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = cs.surfaceVariant,
        border = BorderStroke(1.dp, color.copy(alpha = 0.25f))
    ) {
        Column(modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold, fontFamily = MonoFontFamily), color = color)
            Text(label, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant, maxLines = 1)
        }
    }
}

@Composable
private fun AdminToggleRow(title: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val cs = MaterialTheme.colorScheme
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, color = cs.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = PureWhite, checkedTrackColor = GuardGreen)
        )
    }
}
