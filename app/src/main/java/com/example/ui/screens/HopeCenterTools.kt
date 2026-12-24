package com.example.ui.screens

import android.app.DatePickerDialog
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhoneInTalk
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.MotivationMediaCacheManager
import com.example.hope.EmotionalMood
import com.example.hope.FeelingsJournalEntry
import com.example.hope.HopeCatalog
import com.example.hope.HopeUserPreferences
import com.example.ui.theme.AlertRed
import com.example.ui.theme.AmberGold
import com.example.ui.theme.GuardGreen
import com.example.ui.theme.MonoFontFamily
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun HopeGrowTab(
    isBn: Boolean,
    hopePrefs: HopeUserPreferences,
    onStartChallenge: (Int, String) -> Unit,
    onToggleChallengeDay: (Int) -> Unit,
    onResetChallenge: () -> Unit,
    onAddSmallWin: (String) -> Unit,
    onDeleteSmallWin: (String) -> Unit,
    onAddFutureLetter: (String, String, Long) -> Unit,
    onDeleteFutureLetter: (String) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current
    val fmt = remember { SimpleDateFormat("dd MMM yyyy", Locale.US) }

    var challengeGoal by remember { mutableStateOf("Rebuild Daily Focus") }
    var winInput by remember { mutableStateOf("") }
    var letterTitle by remember { mutableStateOf("") }
    var letterMessage by remember { mutableStateOf("") }
    var letterTargetMillis by remember {
        mutableLongStateOf(System.currentTimeMillis() + 30L * 24L * 60L * 60L * 1000L)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Comeback Challenge (7-day or 30-day)
        item {
            val ch = hopePrefs.comebackChallenge
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = cs.surface,
                border = BorderStroke(1.dp, AmberGold.copy(alpha = 0.4f))
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = AmberGold)
                        Text(
                            text = if (isBn) "কামব্যাক চ্যালেঞ্জ (৭ বা ৩০ দিন)" else "Comeback Challenge (7 / 30 Days)",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = cs.onSurface
                        )
                    }

                    if (!ch.isActive) {
                        OutlinedTextField(
                            value = challengeGoal,
                            onValueChange = { if (it.length <= 60) challengeGoal = it },
                            label = { Text("Your Comeback Goal") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { onStartChallenge(7, challengeGoal) },
                                colors = ButtonDefaults.buttonColors(containerColor = GuardGreen, contentColor = Color(0xFF061611)),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Text("Start 7-Day", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { onStartChallenge(30, challengeGoal) },
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Text("Start 30-Day")
                            }
                        }
                    } else {
                        Text(
                            text = "${ch.goalTitle} • ${ch.completedDayIndices.size}/${ch.totalDays} days done",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = cs.onSurface
                        )
                        LinearProgressIndicator(
                            progress = { ch.progressFraction },
                            color = GuardGreen,
                            trackColor = cs.surfaceVariant,
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(999.dp))
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            (1..ch.totalDays).forEach { day ->
                                val done = day in ch.completedDayIndices
                                Surface(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onToggleChallengeDay(day) },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (done) GuardGreen else cs.surfaceVariant
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        if (done) {
                                            Icon(Icons.Rounded.Check, contentDescription = "Day $day complete", tint = Color(0xFF061611), modifier = Modifier.size(18.dp))
                                        } else {
                                            Text(
                                                text = "$day",
                                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                                                color = cs.onSurface
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        OutlinedButton(onClick = onResetChallenge, modifier = Modifier.height(48.dp)) {
                            Text("Reset Challenge")
                        }
                    }
                }
            }
        }

        // Small Wins Tracker
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = cs.surface,
                border = BorderStroke(1.dp, GuardGreen.copy(alpha = 0.35f))
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (isBn) "আজকের ছোট অর্জন (Small Wins)" else "Small Wins • Celebrate Tiny Steps",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = cs.onSurface
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = winInput,
                            onValueChange = { if (it.length <= 100) winInput = it },
                            placeholder = { Text("e.g., Read 2 pages, drank water...") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("hope_small_win_input")
                        )
                        Button(
                            enabled = winInput.isNotBlank(),
                            onClick = {
                                onAddSmallWin(winInput)
                                winInput = ""
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = GuardGreen, contentColor = Color(0xFF061611)),
                            modifier = Modifier.height(52.dp).testTag("hope_add_win_btn")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Add win")
                        }
                    }
                    hopePrefs.smallWins.take(6).forEach { w ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Check, contentDescription = null, tint = GuardGreen, modifier = Modifier.size(18.dp))
                                Text("${w.title} (${w.dateKey})", style = MaterialTheme.typography.bodySmall, color = cs.onSurface)
                            }
                            IconButton(onClick = { onDeleteSmallWin(w.id) }, modifier = Modifier.minimumInteractiveComponentSize()) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete win", tint = AlertRed, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }

        // Future Self Reminder
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = cs.surface,
                border = BorderStroke(1.dp, cs.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Future Self Reminder",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = cs.onSurface
                    )
                    OutlinedTextField(
                        value = letterTitle,
                        onValueChange = { if (it.length <= 80) letterTitle = it },
                        label = { Text("Goal / Letter Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = letterMessage,
                        onValueChange = { if (it.length <= 600) letterMessage = it },
                        label = { Text("Message to your future self") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                val cal = Calendar.getInstance().apply { timeInMillis = letterTargetMillis }
                                DatePickerDialog(
                                    context,
                                    { _, y, m, d ->
                                        cal.set(y, m, d, 9, 0, 0)
                                        letterTargetMillis = cal.timeInMillis
                                    },
                                    cal.get(Calendar.YEAR),
                                    cal.get(Calendar.MONTH),
                                    cal.get(Calendar.DAY_OF_MONTH)
                                ).show()
                            },
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(fmt.format(Date(letterTargetMillis)), maxLines = 1)
                        }
                        Button(
                            enabled = letterMessage.isNotBlank(),
                            onClick = {
                                onAddFutureLetter(letterTitle, letterMessage, letterTargetMillis)
                                letterTitle = ""
                                letterMessage = ""
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = GuardGreen, contentColor = Color(0xFF061611)),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("Save", fontWeight = FontWeight.Bold)
                        }
                    }

                    hopePrefs.futureSelfLetters.forEach { l ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = cs.surfaceVariant.copy(alpha = 0.55f)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(l.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                                    Text(l.message, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                                    Text("Reminder Date: ${fmt.format(Date(l.targetDateMillis))}", style = MaterialTheme.typography.labelSmall, color = AmberGold)
                                }
                                IconButton(onClick = { onDeleteFutureLetter(l.id) }, modifier = Modifier.minimumInteractiveComponentSize()) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Delete reminder", tint = AlertRed)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun HopeJournalTab(
    isBn: Boolean,
    entries: List<FeelingsJournalEntry>,
    onAddEntry: (String, String) -> Unit,
    onDeleteEntry: (String) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val fmt = remember { SimpleDateFormat("dd MMM • h:mm a", Locale.US) }
    var selectedMood by remember { mutableStateOf(EmotionalMood.SAD.code) }
    var note by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = cs.surface,
                border = BorderStroke(1.dp, GuardGreen.copy(alpha = 0.35f))
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, tint = GuardGreen, modifier = Modifier.size(18.dp))
                        Text(
                            text = if (isBn) "My Feelings Journal (সম্পূর্ণ অফলাইন ও ব্যক্তিগত)" else "My Feelings Journal (100% On-Device)",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = cs.onSurface
                        )
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        EmotionalMood.entries.forEach { mood ->
                            FilterChip(
                                selected = selectedMood == mood.code,
                                onClick = { selectedMood = mood.code },
                                label = { Text("${mood.emoji} ${if (isBn) mood.labelBn else mood.labelEn}") }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = note,
                        onValueChange = { if (it.length <= 1200) note = it },
                        placeholder = { Text(if (isBn) "মনের কথা এখানে লিখে হালকা হও..." else "Write freely — stored privately only on your phone...") },
                        minLines = 3,
                        maxLines = 6,
                        modifier = Modifier.fillMaxWidth().testTag("hope_journal_input")
                    )
                    Button(
                        enabled = note.trim().isNotEmpty(),
                        onClick = {
                            onAddEntry(selectedMood, note)
                            note = ""
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = GuardGreen, contentColor = Color(0xFF061611)),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("hope_journal_save")
                    ) {
                        Text("Save Private Entry", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (entries.isEmpty()) {
            item {
                Text(
                    text = "No journal entries yet. Writing a few lines can help calm heavy thoughts.",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                    modifier = Modifier.padding(8.dp)
                )
            }
        } else {
            items(entries, key = { it.id }) { e ->
                val mood = EmotionalMood.fromCode(e.moodCode)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = cs.surface,
                    border = BorderStroke(1.dp, cs.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(mood.emoji, fontSize = 22.sp)
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "${if (isBn) mood.labelBn else mood.labelEn} • ${fmt.format(Date(e.createdAtMillis))}",
                                style = MaterialTheme.typography.labelSmall,
                                color = GuardGreen
                            )
                            Text(e.note, style = MaterialTheme.typography.bodyMedium, color = cs.onSurface)
                        }
                        IconButton(onClick = { onDeleteEntry(e.id) }, modifier = Modifier.minimumInteractiveComponentSize()) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete journal entry", tint = AlertRed)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun HopeHelpAndSettingsTab(
    isBn: Boolean,
    hopePrefs: HopeUserPreferences,
    onAddContact: (String, String, String) -> Unit,
    onDeleteContact: (String) -> Unit,
    onSetAutoDownload: (Boolean) -> Unit,
    onSetCheckInEnabled: (Boolean) -> Unit,
    onSetDisplayMode: (String) -> Unit,
    onSubmitSupportTicket: ((category: String, subject: String, message: String, onDone: (Result<String>) -> Unit) -> Unit)? = null
) {
    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current
    var cName by remember { mutableStateOf("") }
    var cRel by remember { mutableStateOf("") }
    var cPhone by remember { mutableStateOf("") }
    var cacheBytes by remember { mutableLongStateOf(MotivationMediaCacheManager.getCacheSizeBytes(context)) }
    var cacheFiles by remember { mutableIntStateOf(MotivationMediaCacheManager.getCacheFileCount(context)) }
    var showSupportDialog by remember { mutableStateOf(false) }
    var supportStatus by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // You Are Not Alone + Help Me Now Banner
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = Color(0xFF2B1218),
                border = BorderStroke(1.dp, Color(0xFFFB7185).copy(alpha = 0.55f))
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = Color(0xFFFB7185))
                        Text(
                            text = if (isBn) "তুমি একা নও — Help Me Now" else "You Are Not Alone — Help Me Now",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                    }
                    Text(
                        text = if (isBn) {
                            "খুব বিপর্যস্ত বা অসহায় মনে হলে দয়া করে এখনই একজন বিশ্বস্ত মানুষ বা হেল্পলাইনের সাথে কথা বলো। তোমার জীবন মূল্যবান।"
                        } else {
                            "If you feel overwhelmed or unsafe right now, please reach out to a trusted person or free confidential helpline immediately."
                        },
                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 20.sp),
                        color = Color(0xFFF6D4DA)
                    )
                }
            }
        }

        // Trusted Personal Contacts
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = cs.surface,
                border = BorderStroke(1.dp, cs.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "My Trusted Support Contacts",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = cs.onSurface
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = cName,
                            onValueChange = { cName = it },
                            label = { Text("Name") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = cRel,
                            onValueChange = { cRel = it },
                            label = { Text("Relation") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = cPhone,
                            onValueChange = { cPhone = it },
                            label = { Text("Phone Number") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            enabled = cName.isNotBlank() && cPhone.isNotBlank(),
                            onClick = {
                                onAddContact(cName, cRel, cPhone)
                                cName = ""; cRel = ""; cPhone = ""
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = GuardGreen, contentColor = Color(0xFF061611)),
                            modifier = Modifier.height(52.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Add contact")
                        }
                    }

                    hopePrefs.trustedContacts.forEach { c ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${c.name} (${c.relation})", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = cs.onSurface)
                                Text(c.phone, style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily), color = cs.onSurfaceVariant)
                            }
                            Row {
                                IconButton(
                                    onClick = {
                                        val safe = com.example.security.SafeUrlValidator.sanitizePhoneForDialer(c.phone)
                                        if (safe != null) {
                                            runCatching {
                                                context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$safe")))
                                            }
                                        }
                                    },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Rounded.PhoneInTalk, contentDescription = "Call ${c.name}", tint = GuardGreen)
                                }
                                IconButton(
                                    onClick = { onDeleteContact(c.id) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Remove ${c.name}", tint = AlertRed)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Verified Crisis Helplines
        items(HopeCatalog.emergencyHelplines, key = { it.first }) { (title, numDesc) ->
            val (phone, desc) = numDesc
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = cs.surface,
                border = BorderStroke(1.dp, cs.outlineVariant)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                        Text(desc, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                    }
                    Button(
                        onClick = {
                            val safe = com.example.security.SafeUrlValidator.sanitizePhoneForDialer(phone)
                            if (safe != null) {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$safe")))
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFB7185), contentColor = Color.White),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text(phone, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Privacy, Consent & Offline Media Cache Preferences
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = cs.surface,
                border = BorderStroke(1.dp, cs.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Privacy, Delivery & Offline Cache", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Emotional Check-In Prompts", style = MaterialTheme.typography.bodyMedium, color = cs.onSurface)
                            Text("Optional gentle mood question you control", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                        }
                        Switch(checked = hopePrefs.emotionalCheckInEnabled, onCheckedChange = onSetCheckInEnabled)
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Auto-Download Offline Media", style = MaterialTheme.typography.bodyMedium, color = cs.onSurface)
                            Text("Cache Firebase audio/video for offline viewing", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                        }
                        Switch(checked = hopePrefs.autoDownloadEnabled, onCheckedChange = onSetAutoDownload)
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Intervention Display Mode", style = MaterialTheme.typography.labelSmall, color = GuardGreen)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("FULLSCREEN" to "Full-Screen", "FLOATING" to "Floating", "OFF" to "Off").forEach { (code, label) ->
                                FilterChip(
                                    selected = hopePrefs.interventionDisplayMode == code,
                                    onClick = { onSetDisplayMode(code) },
                                    label = { Text(label) }
                                )
                            }
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        val mb = cacheBytes / (1024.0 * 1024.0)
                        Text(
                            text = String.format(Locale.US, "Cached Media: %d files (%.2f MB)", cacheFiles, mb),
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )
                        OutlinedButton(
                            onClick = {
                                MotivationMediaCacheManager.clearCache(context)
                                cacheBytes = 0L
                                cacheFiles = 0
                            },
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("Clear Cache")
                        }
                    }
                }
            }
        }

        if (onSubmitSupportTicket != null) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = cs.surface,
                    border = BorderStroke(1.dp, GuardGreen.copy(alpha = 0.4f))
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = if (isBn) "সাপোর্ট / বাগ রিপোর্ট / ডেটা রিকোয়েস্ট" else "Contact Support / Bug / Data Request",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = cs.onSurface
                        )
                        Text(
                            text = "Send a message directly to the Attar Prohori Owner Support Inbox.",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )
                        if (!supportStatus.isNullOrBlank()) {
                            Text(supportStatus.orEmpty(), style = MaterialTheme.typography.labelMedium, color = GuardGreen)
                        }
                        Button(
                            onClick = { showSupportDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = GuardGreen, contentColor = Color(0xFF061611)),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("open_support_ticket_btn")
                        ) {
                            Text(if (isBn) "নতুন সাপোর্ট টিকিট পাঠাও" else "Submit Support Ticket", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    if (showSupportDialog && onSubmitSupportTicket != null) {
        var category by remember { mutableStateOf("SUPPORT") }
        var subject by remember { mutableStateOf("") }
        var message by remember { mutableStateOf("") }
        var sending by remember { mutableStateOf(false) }

        androidx.compose.material3.AlertDialog(
            onDismissRequest = { if (!sending) showSupportDialog = false },
            title = { Text("Send Support Ticket") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            "SUPPORT" to "Support",
                            "BUG" to "Bug",
                            "FEATURE" to "Idea",
                            "DATA_EXPORT" to "Data Export",
                            "DELETE_ACCOUNT" to "Delete Account"
                        ).forEach { (code, lbl) ->
                            FilterChip(selected = category == code, onClick = { category = code }, label = { Text(lbl) })
                        }
                    }
                    OutlinedTextField(
                        value = subject,
                        onValueChange = { if (it.length <= 120) subject = it },
                        label = { Text("Subject") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = message,
                        onValueChange = { if (it.length <= 1000) message = it },
                        label = { Text("Message") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = !sending && subject.trim().length >= 3 && message.trim().length >= 5,
                    onClick = {
                        sending = true
                        onSubmitSupportTicket(category, subject, message) { res ->
                            sending = false
                            supportStatus = if (res.isSuccess) {
                                "Ticket submitted! Admin will reply soon."
                            } else {
                                res.exceptionOrNull()?.localizedMessage ?: "Failed to submit ticket."
                            }
                            showSupportDialog = false
                        }
                    }
                ) { Text(if (sending) "Sending..." else "Send") }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(
                    enabled = !sending,
                    onClick = { showSupportDialog = false }
                ) { Text("Cancel") }
            }
        )
    }
}
