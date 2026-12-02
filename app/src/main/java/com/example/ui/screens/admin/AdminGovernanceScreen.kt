package com.example.ui.screens.admin

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.StudyBridzCatalog
import com.example.model.AuditLogEntry
import com.example.model.CatalogueCountryItem
import com.example.model.CatalogueUniversityItem
import com.example.model.CounsellingAppointment
import com.example.model.EmployeeProfile
import com.example.model.LeadStatuses
import com.example.model.ManagedLead
import com.example.model.StudentDocument
import com.example.model.StudentProfile
import com.example.model.SystemSettingsData
import com.example.model.UniversityApplication
import com.example.ui.components.DistributionBarCard
import com.example.ui.components.EmptyPortalStateCard
import com.example.ui.components.StatusBadgeChip

@Composable
fun AdminCatalogueAndAnalyticsScreen(
    countries: List<CatalogueCountryItem>,
    universities: List<CatalogueUniversityItem>,
    students: List<StudentProfile>,
    employees: List<EmployeeProfile>,
    leads: List<ManagedLead>,
    applications: List<UniversityApplication>,
    documents: List<StudentDocument>,
    appointments: List<CounsellingAppointment>,
    onSaveCountry: (CatalogueCountryItem) -> Unit,
    onSaveUniversity: (CatalogueUniversityItem) -> Unit,
    onBuildCsv: () -> String,
    modifier: Modifier = Modifier
) {
    var tab by rememberSaveable { mutableIntStateOf(0) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            FilterChip(selected = tab == 0, onClick = { tab = 0 }, label = { Text("Analytics & CSV") })
            FilterChip(selected = tab == 1, onClick = { tab = 1 }, label = { Text("Countries (${countries.size})") })
            FilterChip(selected = tab == 2, onClick = { tab = 2 }, label = { Text("Universities (${universities.size})") })
        }

        when (tab) {
            0 -> AdminAnalyticsTab(
                students = students,
                employees = employees,
                leads = leads,
                applications = applications,
                documents = documents,
                appointments = appointments,
                onBuildCsv = onBuildCsv,
                modifier = Modifier.weight(1f)
            )
            1 -> AdminCountriesCatalogueTab(countries, onSaveCountry, Modifier.weight(1f))
            else -> AdminUniversitiesCatalogueTab(universities, onSaveUniversity, Modifier.weight(1f))
        }
    }
}

@Composable
private fun AdminAnalyticsTab(
    students: List<StudentProfile>,
    employees: List<EmployeeProfile>,
    leads: List<ManagedLead>,
    applications: List<UniversityApplication>,
    documents: List<StudentDocument>,
    appointments: List<CounsellingAppointment>,
    onBuildCsv: () -> String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var exportStatus by remember { mutableStateOf<String?>(null) }

    val csvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        exportStatus = try {
            context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { writer ->
                writer.write(onBuildCsv())
            }
            "Organization report exported as CSV."
        } catch (e: Exception) {
            "CSV export failed: ${e.localizedMessage}"
        }
    }

    val convertedLeads = leads.count { it.leadStatus == LeadStatuses.CONVERTED }
    val conversionPct = if (leads.isEmpty()) 0 else (convertedLeads * 100) / leads.size

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.fillMaxSize()
    ) {
        item {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Consultancy Analytics", style = MaterialTheme.typography.titleLarge)
                    Text("Lead Conversion: $conversionPct% ($convertedLeads / ${leads.size})", style = MaterialTheme.typography.bodySmall)
                }
                Button(
                    onClick = { csvLauncher.launch("study_bridz_report.csv") },
                    modifier = Modifier.testTag("export_csv_button")
                ) {
                    Icon(Icons.Filled.Download, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Export CSV")
                }
            }
            exportStatus?.let { msg ->
                Spacer(Modifier.height(6.dp))
                Text(msg, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            }
        }

        item {
            DistributionBarCard(
                title = "Top Preferred Study Destinations",
                entries = students.map { it.preferredCountry.ifBlank { "Unspecified" } }
                    .groupingBy { it }.eachCount().toList().sortedByDescending { it.second }.take(8)
            )
        }

        item {
            DistributionBarCard(
                title = "Employee Caseload (Assigned Students)",
                entries = employees.map { emp ->
                    val eid = emp.employeeId.ifBlank { emp.id }
                    emp.fullName to students.count { it.assignedEmployeeId == eid }
                }.sortedByDescending { it.second }
            )
        }

        item {
            DistributionBarCard(
                title = "Document Verification Breakdown",
                entries = documents.groupingBy { it.status }.eachCount().toList().sortedByDescending { it.second }
            )
        }

        item {
            DistributionBarCard(
                title = "Appointments Breakdown",
                entries = appointments.groupingBy { it.status }.eachCount().toList().sortedByDescending { it.second }
            )
        }

        item {
            DistributionBarCard(
                title = "Applications by Country",
                entries = applications.map { it.country.ifBlank { "Unspecified" } }
                    .groupingBy { it }.eachCount().toList().sortedByDescending { it.second }.take(8)
            )
        }
    }
}

@Composable
private fun AdminCountriesCatalogueTab(
    countries: List<CatalogueCountryItem>,
    onSaveCountry: (CatalogueCountryItem) -> Unit,
    modifier: Modifier = Modifier
) {
    var editing by remember { mutableStateOf<CatalogueCountryItem?>(null) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier.fillMaxSize()
    ) {
        item {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Country Guides (${StudyBridzCatalog.countryGuides.size} built-in + ${countries.size} custom)", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                Button(onClick = { editing = CatalogueCountryItem() }) {
                    Icon(Icons.Filled.Add, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add")
                }
            }
        }
        if (countries.isEmpty()) {
            item {
                EmptyPortalStateCard(
                    icon = Icons.Filled.Public,
                    title = "No Custom Country Guides Yet",
                    subtitle = "Built-in Study Bridz guides remain active for students. Tap Add to publish additional destinations."
                )
            }
        } else {
            items(countries, key = { it.id }) { item ->
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(14.dp)) {
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text(item.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            StatusBadgeChip(if (item.active) "Active" else "Inactive")
                        }
                        Text("Tuition: ${item.tuitionGuidance}", style = MaterialTheme.typography.bodySmall)
                        Text("Work Rights: ${item.postStudyWork}", style = MaterialTheme.typography.bodySmall)
                        OutlinedButton(onClick = { editing = item }) { Text("Edit") }
                    }
                }
            }
        }
    }

    editing?.let { target ->
        var name by remember(target.id) { mutableStateOf(target.name) }
        var tuition by remember(target.id) { mutableStateOf(target.tuitionGuidance) }
        var living by remember(target.id) { mutableStateOf(target.livingGuidance) }
        var psw by remember(target.id) { mutableStateOf(target.postStudyWork) }
        var strengths by remember(target.id) { mutableStateOf(target.keyStrengths) }
        var immigration by remember(target.id) { mutableStateOf(target.officialImmigrationNote) }
        var english by remember(target.id) { mutableStateOf(target.englishTestNote) }
        var active by remember(target.id) { mutableStateOf(target.active) }

        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text(if (target.id.isBlank()) "Add Country Guide" else "Edit ${target.name}") },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    OutlinedTextField(name, { name = it }, label = { Text("Country Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(strengths, { strengths = it }, label = { Text("Key Strengths") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(tuition, { tuition = it }, label = { Text("Tuition Guidance") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(living, { living = it }, label = { Text("Living Cost Guidance") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(psw, { psw = it }, label = { Text("Post-Study Work") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(english, { english = it }, label = { Text("English Test Note") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(immigration, { immigration = it }, label = { Text("Official Immigration Note") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                    ) {
                        Text("Visible to Students", modifier = Modifier.weight(1f))
                        Switch(checked = active, onCheckedChange = { active = it })
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveCountry(
                            target.copy(
                                name = name,
                                tuitionGuidance = tuition,
                                livingGuidance = living,
                                postStudyWork = psw,
                                keyStrengths = strengths,
                                officialImmigrationNote = immigration,
                                englishTestNote = english,
                                active = active
                            )
                        )
                        editing = null
                    },
                    enabled = name.isNotBlank()
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editing = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun AdminUniversitiesCatalogueTab(
    universities: List<CatalogueUniversityItem>,
    onSaveUniversity: (CatalogueUniversityItem) -> Unit,
    modifier: Modifier = Modifier
) {
    var editing by remember { mutableStateOf<CatalogueUniversityItem?>(null) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier.fillMaxSize()
    ) {
        item {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Featured Universities (${universities.size})", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                Button(onClick = { editing = CatalogueUniversityItem() }) {
                    Icon(Icons.Filled.Add, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add")
                }
            }
        }
        if (universities.isEmpty()) {
            item {
                EmptyPortalStateCard(
                    icon = Icons.Filled.School,
                    title = "No Featured Universities Yet",
                    subtitle = "Add partner or featured universities so students see them in Explore."
                )
            }
        } else {
            items(universities, key = { it.id }) { item ->
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(14.dp)) {
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text(item.universityName, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            StatusBadgeChip(if (item.active) "Active" else "Inactive")
                        }
                        Text("${item.courseName} • ${item.city}, ${item.country}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        Text("Tuition: ${item.tuitionInfo} | Intakes: ${item.intakes}", style = MaterialTheme.typography.bodySmall)
                        OutlinedButton(onClick = { editing = item }) { Text("Edit") }
                    }
                }
            }
        }
    }

    editing?.let { target ->
        var uni by remember(target.id) { mutableStateOf(target.universityName) }
        var course by remember(target.id) { mutableStateOf(target.courseName) }
        var country by remember(target.id) { mutableStateOf(target.country) }
        var city by remember(target.id) { mutableStateOf(target.city) }
        var tuition by remember(target.id) { mutableStateOf(target.tuitionInfo) }
        var intakes by remember(target.id) { mutableStateOf(target.intakes) }
        var english by remember(target.id) { mutableStateOf(target.englishRequirement) }
        var scholarship by remember(target.id) { mutableStateOf(target.scholarshipInfo) }
        var active by remember(target.id) { mutableStateOf(target.active) }

        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text(if (target.id.isBlank()) "Add University" else "Edit ${target.universityName}") },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    OutlinedTextField(uni, { uni = it }, label = { Text("University Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(course, { course = it }, label = { Text("Course / Programme *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(country, { country = it }, label = { Text("Country") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(city, { city = it }, label = { Text("City") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(tuition, { tuition = it }, label = { Text("Tuition Info") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(intakes, { intakes = it }, label = { Text("Intakes") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(english, { english = it }, label = { Text("English Requirement") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(scholarship, { scholarship = it }, label = { Text("Scholarships") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                    ) {
                        Text("Active in Student Explore", modifier = Modifier.weight(1f))
                        Switch(checked = active, onCheckedChange = { active = it })
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveUniversity(
                            target.copy(
                                universityName = uni,
                                courseName = course,
                                country = country,
                                city = city,
                                tuitionInfo = tuition,
                                intakes = intakes,
                                englishRequirement = english,
                                scholarshipInfo = scholarship,
                                active = active
                            )
                        )
                        editing = null
                    },
                    enabled = uni.isNotBlank() && course.isNotBlank()
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editing = null }) { Text("Cancel") } }
        )
    }
}

@Composable
fun AdminGovernanceScreen(
    settings: SystemSettingsData,
    auditLogs: List<AuditLogEntry>,
    onSaveSettings: (SystemSettingsData) -> Unit,
    modifier: Modifier = Modifier
) {
    var name by remember { mutableStateOf(settings.consultancyName) }
    var phone by remember { mutableStateOf(settings.supportPhone) }
    var address by remember { mutableStateOf(settings.officeAddress) }
    var banner by remember { mutableStateOf(settings.announcementBanner) }
    var allowSelfReg by remember { mutableStateOf(settings.allowStudentSelfRegistration) }
    var requireEmailVerify by remember { mutableStateOf(settings.requireEmailVerificationForStudents) }

    LaunchedEffect(settings) {
        name = settings.consultancyName
        phone = settings.supportPhone
        address = settings.officeAddress
        banner = settings.announcementBanner
        allowSelfReg = settings.allowStudentSelfRegistration
        requireEmailVerify = settings.requireEmailVerificationForStudents
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        item {
            Text("System Settings & Governance", style = MaterialTheme.typography.headlineSmall)
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(16.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text("Consultancy Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(phone, { phone = it }, label = { Text("Support Phone") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(address, { address = it }, label = { Text("Office Address") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(banner, { banner = it }, label = { Text("Global Announcement Banner") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                    ) {
                        Text("Allow Student Self-Registration", modifier = Modifier.weight(1f))
                        Switch(checked = allowSelfReg, onCheckedChange = { allowSelfReg = it })
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                    ) {
                        Text("Require Student Email Verification", modifier = Modifier.weight(1f))
                        Switch(checked = requireEmailVerify, onCheckedChange = { requireEmailVerify = it })
                    }
                    Button(
                        onClick = {
                            onSaveSettings(
                                settings.copy(
                                    consultancyName = name,
                                    supportPhone = phone,
                                    officeAddress = address,
                                    announcementBanner = banner,
                                    allowStudentSelfRegistration = allowSelfReg,
                                    requireEmailVerificationForStudents = requireEmailVerify
                                )
                            )
                        },
                        modifier = Modifier.fillMaxWidth().testTag("save_system_settings_button")
                    ) { Text("Save Settings") }
                }
            }
        }

        item {
            Text("Security & Operations Audit Logs (${auditLogs.size})", style = MaterialTheme.typography.titleMedium)
        }

        if (auditLogs.isEmpty()) {
            item {
                EmptyPortalStateCard(
                    icon = Icons.Filled.History,
                    title = "No Audit Entries Yet",
                    subtitle = "Admin assignments, status changes, Cloud Function provisioning, and settings edits appear here."
                )
            }
        } else {
            items(auditLogs, key = { it.id }) { log ->
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.padding(12.dp)) {
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text(log.action, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            StatusBadgeChip(log.actorRole.ifBlank { "admin" })
                        }
                        Text(log.details, style = MaterialTheme.typography.bodySmall)
                        Text(
                            text = "Actor: ${log.actorEmail.ifBlank { log.actorUid }} • Target: ${log.targetType}/${log.targetId}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
