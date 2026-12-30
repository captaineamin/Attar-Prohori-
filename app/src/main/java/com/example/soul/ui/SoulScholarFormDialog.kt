package com.example.soul.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.soul.ConsultationMode
import com.example.soul.SoulDomain
import com.example.soul.SoulLocations
import com.example.soul.SoulScholarDoc
import com.example.soul.SoulValidators
import com.example.ui.theme.DeepEmerald

data class ScholarFormPayload(
    val name: String,
    val title: String,
    val credentials: String,
    val bio: String,
    val countryCode: String,
    val countryName: String,
    val division: String,
    val district: String,
    val upazila: String,
    val unionName: String,
    val address: String,
    val phoneNumber: String,
    val whatsappNumber: String,
    val publicContactConsent: Boolean,
    val languages: List<String>,
    val domains: List<String>,
    val modes: List<String>,
    val availability: String,
    val contactHint: String
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ScholarApplicationDialog(
    isBangla: Boolean,
    isAdminMode: Boolean,
    editingScholar: SoulScholarDoc? = null,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (ScholarFormPayload) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    var name by remember(editingScholar) { mutableStateOf(editingScholar?.name.orEmpty()) }
    var title by remember(editingScholar) {
        mutableStateOf(editingScholar?.title ?: if (isBangla) "ইমাম ও সমাজ পরামর্শদাতা" else "Imam & Community Counselor")
    }
    var credentials by remember(editingScholar) { mutableStateOf(editingScholar?.credentials.orEmpty()) }
    var bio by remember(editingScholar) { mutableStateOf(editingScholar?.bio.orEmpty()) }
    var countryCode by remember(editingScholar) { mutableStateOf(editingScholar?.countryCode?.ifBlank { "BD" } ?: "BD") }
    var division by remember(editingScholar) { mutableStateOf(editingScholar?.division?.ifBlank { "Dhaka" } ?: "Dhaka") }
    var district by remember(editingScholar) { mutableStateOf(editingScholar?.district.orEmpty()) }
    var upazila by remember(editingScholar) { mutableStateOf(editingScholar?.upazila.orEmpty()) }
    var unionName by remember(editingScholar) { mutableStateOf(editingScholar?.unionName.orEmpty()) }
    var address by remember(editingScholar) { mutableStateOf(editingScholar?.address.orEmpty()) }
    var phoneNumber by remember(editingScholar) { mutableStateOf(editingScholar?.phoneNumber.orEmpty()) }
    var whatsappNumber by remember(editingScholar) { mutableStateOf(editingScholar?.whatsappNumber.orEmpty()) }
    var publicContactConsent by remember(editingScholar) { mutableStateOf(editingScholar?.publicContactConsent ?: isAdminMode) }
    var availability by remember(editingScholar) {
        mutableStateOf(editingScholar?.availability?.ifBlank { "Sat–Thu, 8:00 PM – 10:00 PM" } ?: "Sat–Thu, 8:00 PM – 10:00 PM")
    }
    var contactHint by remember(editingScholar) { mutableStateOf(editingScholar?.contactHint.orEmpty()) }

    val selectedDomains = remember(editingScholar) {
        mutableStateListOf<String>().apply {
            val init = editingScholar?.domains?.takeIf { it.isNotEmpty() }
                ?: listOf(SoulDomain.SPIRITUAL_MORAL.code, SoulDomain.ADDICTION_RECOVERY.code)
            addAll(init)
        }
    }
    val selectedModes = remember(editingScholar) {
        mutableStateListOf<String>().apply {
            val init = editingScholar?.consultationModes?.takeIf { it.isNotEmpty() }
                ?: listOf(ConsultationMode.ONLINE.code, ConsultationMode.PHONE.code)
            addAll(init)
        }
    }
    val selectedLangs = remember(editingScholar) {
        mutableStateListOf<String>().apply {
            val init = editingScholar?.languages?.takeIf { it.isNotEmpty() }
                ?: if (countryCode == "BD") listOf("bn", "en") else listOf("en")
            addAll(init)
        }
    }

    val countryName = remember(countryCode) {
        SoulLocations.countries.firstOrNull { it.first == countryCode }?.second?.substringBefore(" / ") ?: countryCode
    }
    val districtOptions = remember(division) { SoulLocations.districtsFor(division) }
    val phoneValid = SoulValidators.validatePhoneOptional(phoneNumber).isValid &&
        SoulValidators.validatePhoneOptional(whatsappNumber).isValid

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                when {
                    editingScholar != null -> "Edit Scholar Profile"
                    isAdminMode -> "Add Verified Scholar / Union Imam"
                    isBangla -> "স্থানীয় আলেম / পরামর্শদাতা আবেদন"
                    else -> "Apply / Nominate Local Scholar"
                },
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = name, onValueChange = { name = it },
                    label = { Text(if (isBangla) "পূর্ণ নাম *" else "Full Name *") },
                    singleLine = true, modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = title, onValueChange = { title = it },
                    label = { Text(if (isBangla) "পদবী / পরিচয় *" else "Role / Title *") },
                    singleLine = true, modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = credentials, onValueChange = { credentials = it },
                    label = { Text(if (isBangla) "শিক্ষাগত যোগ্যতা / মাদরাসা / ডিগ্রি" else "Credentials / Madrasa / Degree") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = bio, onValueChange = { bio = it },
                    label = { Text(if (isBangla) "সংক্ষিপ্ত পরিচিতি" else "Short Bio") },
                    minLines = 2, modifier = Modifier.fillMaxWidth()
                )

                Text(if (isBangla) "দেশ (সকল ১১টি দেশ):" else "Country (All 11):", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SoulLocations.countries.filter { it.first != "ALL" }.forEach { (code, label) ->
                        FilterChip(
                            selected = countryCode == code,
                            onClick = {
                                countryCode = code
                                if (code != "BD") division = ""
                                else if (division.isBlank()) division = "Dhaka"
                            },
                            label = { Text(if (isBangla) label.substringAfter(" / ") else label.substringBefore(" / ")) }
                        )
                    }
                }

                if (countryCode == "BD") {
                    Text(if (isBangla) "বিভাগ (৮টি):" else "Division (8):", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SoulLocations.bdDivisions.filter { it != "ALL" }.forEach { div ->
                            FilterChip(
                                selected = division == div,
                                onClick = {
                                    division = div
                                    if (district.isNotBlank() && district !in SoulLocations.districtsFor(div)) {
                                        district = ""
                                    }
                                },
                                label = { Text(div) }
                            )
                        }
                    }

                    Text(if (isBangla) "জেলা (${districtOptions.size}টি):" else "District (${districtOptions.size}):", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        districtOptions.forEach { dist ->
                            FilterChip(
                                selected = district.equals(dist, true),
                                onClick = { district = dist },
                                label = { Text(dist) }
                            )
                        }
                    }
                }

                if (countryCode != "BD") {
                    OutlinedTextField(
                        value = district, onValueChange = { district = it },
                        label = { Text(if (isBangla) "শহর / প্রদেশ" else "City / State") },
                        singleLine = true, modifier = Modifier.fillMaxWidth()
                    )
                }
                OutlinedTextField(
                    value = upazila, onValueChange = { upazila = it },
                    label = { Text(if (isBangla) "উপজেলা / থানা" else "Upazila / Thana") },
                    singleLine = true, modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = unionName, onValueChange = { unionName = it },
                    label = { Text(if (isBangla) "ইউনিয়ন / ওয়ার্ড" else "Union / Ward Name") },
                    singleLine = true, modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = address, onValueChange = { address = it },
                    label = { Text(if (isBangla) "বিস্তারিত ঠিকানা (মসজিদ/মাদরাসা/বাড়ি)" else "Full Street / Mosque / Office Address") },
                    singleLine = false, maxLines = 2, modifier = Modifier.fillMaxWidth()
                )

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = DeepEmerald.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, DeepEmerald.copy(alpha = 0.3f))
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = if (isBangla) "সরাসরি কল ও WhatsApp যোগাযোগ" else "Direct Call & WhatsApp Contact",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = DeepEmerald
                        )
                        OutlinedTextField(
                            value = phoneNumber, onValueChange = { phoneNumber = it },
                            label = { Text(if (isBangla) "ফোন নাম্বার (যেমন: 017XXXXXXXX)" else "Phone Number (e.g., 017XXXXXXXX)") },
                            singleLine = true, modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = whatsappNumber, onValueChange = { whatsappNumber = it },
                            label = { Text(if (isBangla) "WhatsApp নাম্বার (খালি রাখলে ফোন নাম্বারই ব্যবহৃত হবে)" else "WhatsApp Number (blank = use phone)") },
                            singleLine = true, modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(checked = publicContactConsent, onCheckedChange = { publicContactConsent = it })
                            Text(
                                text = if (isBangla) {
                                    "যাচাইয়ের পর এই নাম্বারটি সাধারণ ব্যবহারকারীদের কল/SMS/WhatsApp বাটনে দেখানোর সম্মতি দিচ্ছি।"
                                } else {
                                    "Consent to show Call / SMS / WhatsApp buttons once verified."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurface
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = availability, onValueChange = { availability = it },
                    label = { Text(if (isBangla) "উপস্থিতির সময়সূচি" else "Availability Hours") },
                    singleLine = true, modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = contactHint, onValueChange = { contactHint = it },
                    label = { Text(if (isBangla) "যোগাযোগের নির্দেশনা (যেমন: মাগরিবের পর মসজিদে)" else "Booking Note (e.g., After Maghrib at Mosque)") },
                    singleLine = true, modifier = Modifier.fillMaxWidth()
                )

                Text(if (isBangla) "ভাষা:" else "Languages:", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("bn" to "বাংলা", "en" to "English", "ar" to "العربية", "ur" to "اردو", "hi" to "हिन्दी", "ms" to "Melayu").forEach { (code, lbl) ->
                        val active = code in selectedLangs
                        FilterChip(
                            selected = active,
                            onClick = {
                                if (active && selectedLangs.size > 1) selectedLangs.remove(code)
                                else if (!active) selectedLangs.add(code)
                            },
                            label = { Text(lbl) }
                        )
                    }
                }

                Text(if (isBangla) "সহায়তার ক্ষেত্র:" else "Guidance Areas:", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SoulDomain.entries.forEach { d ->
                        val active = d.code in selectedDomains
                        FilterChip(
                            selected = active,
                            onClick = {
                                if (active && selectedDomains.size > 1) selectedDomains.remove(d.code)
                                else if (!active) selectedDomains.add(d.code)
                            },
                            label = { Text(d.shortLabel(isBangla)) }
                        )
                    }
                }

                Text(if (isBangla) "পরামর্শের মাধ্যম:" else "Consultation Modes:", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ConsultationMode.entries.forEach { m ->
                        val active = m.code in selectedModes
                        FilterChip(
                            selected = active,
                            onClick = {
                                if (active && selectedModes.size > 1) selectedModes.remove(m.code)
                                else if (!active) selectedModes.add(m.code)
                            },
                            label = { Text(m.label(isBangla)) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isBusy && name.trim().length >= 2 && title.trim().length >= 2 && phoneValid,
                onClick = {
                    onSubmit(
                        ScholarFormPayload(
                            name = name,
                            title = title,
                            credentials = credentials,
                            bio = bio,
                            countryCode = countryCode,
                            countryName = countryName,
                            division = if (countryCode == "BD") division else "",
                            district = district,
                            upazila = upazila,
                            unionName = unionName,
                            address = address,
                            phoneNumber = phoneNumber,
                            whatsappNumber = whatsappNumber,
                            publicContactConsent = publicContactConsent,
                            languages = selectedLangs.toList(),
                            domains = selectedDomains.toList(),
                            modes = selectedModes.toList(),
                            availability = availability,
                            contactHint = contactHint
                        )
                    )
                }
            ) {
                Text(
                    when {
                        editingScholar != null -> "Save Changes"
                        isAdminMode -> "Publish Verified"
                        isBangla -> "আবেদন জমা দিন"
                        else -> "Submit for Review"
                    }
                )
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(if (isBangla) "বাতিল" else "Cancel") } }
    )
}
