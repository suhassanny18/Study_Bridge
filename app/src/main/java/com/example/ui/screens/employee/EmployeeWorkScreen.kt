package com.example.ui.screens.employee

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.core.IntentUtils
import com.example.model.ApplicationStatuses
import com.example.model.AppointmentStatuses
import com.example.model.CounsellingAppointment
import com.example.model.DocumentStatuses
import com.example.model.LeadStatuses
import com.example.model.ManagedLead
import com.example.model.StudentDocument
import com.example.model.StudentProfile
import com.example.model.UiState
import com.example.model.UniversityApplication
import com.example.ui.components.DashboardMetricCard
import com.example.ui.components.DistributionBarCard
import com.example.ui.components.EmptyPortalStateCard
import com.example.ui.components.ErrorPortalStateCard
import com.example.ui.components.StatusBadgeChip

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EmployeeOperationsHubScreen(
    assignedStudents: List<StudentProfile>,
    applicationsState: UiState<List<UniversityApplication>>,
    documentsState: UiState<List<StudentDocument>>,
    appointmentsState: UiState<List<CounsellingAppointment>>,
    initialSection: Int = 0,
    onCreateApplication: (
        studentId: String,
        studentName: String,
        uni: String,
        course: String,
        country: String,
        intake: String,
        deadline: String,
        requiredDocs: String,
        remarks: String
    ) -> Unit,
    onUpdateApplication: (UniversityApplication, String, String, String) -> Unit,
    onReviewDocument: (StudentDocument, String, String) -> Unit,
    onUpdateAppointment: (CounsellingAppointment, String, String, String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var section by rememberSaveable(initialSection) { mutableIntStateOf(initialSection) }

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
            listOf("Applications", "Documents", "Appointments").forEachIndexed { idx, label ->
                FilterChip(
                    selected = section == idx,
                    onClick = { section = idx },
                    label = { Text(label) }
                )
            }
        }

        when (section) {
            0 -> EmployeeApplicationsTab(
                students = assignedStudents,
                applicationsState = applicationsState,
                onCreateApplication = onCreateApplication,
                onUpdateApplication = onUpdateApplication,
                modifier = Modifier.weight(1f)
            )
            1 -> EmployeeDocumentReviewTab(
                documentsState = documentsState,
                onReviewDocument = onReviewDocument,
                modifier = Modifier.weight(1f)
            )
            else -> EmployeeAppointmentsTab(
                appointmentsState = appointmentsState,
                onUpdateAppointment = onUpdateAppointment,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EmployeeApplicationsTab(
    students: List<StudentProfile>,
    applicationsState: UiState<List<UniversityApplication>>,
    onCreateApplication: (String, String, String, String, String, String, String, String, String) -> Unit,
    onUpdateApplication: (UniversityApplication, String, String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showCreate by remember { mutableStateOf(false) }
    var editingApp by remember { mutableStateOf<UniversityApplication?>(null) }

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
                Text("Student Applications", style = MaterialTheme.typography.titleLarge)
                if (students.isNotEmpty()) {
                    Button(onClick = { showCreate = true }) {
                        Icon(Icons.Filled.Add, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Create")
                    }
                }
            }
        }

        when (applicationsState) {
            is UiState.Loading -> item {
                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> item {
                ErrorPortalStateCard(
                    title = "Applications Unavailable",
                    message = applicationsState.message
                )
            }
            is UiState.Success -> {
                val list = applicationsState.data
                if (list.isEmpty()) {
                    item {
                        EmptyPortalStateCard(
                            icon = Icons.Filled.School,
                            title = "No Assigned Applications",
                            subtitle = "Create an application tracker for an assigned student or review student submissions."
                        )
                    }
                } else {
                    items(list, key = { it.id }) { app ->
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(16.dp)) {
                                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(app.universityName, style = MaterialTheme.typography.titleMedium)
                                        Text("${app.studentName} • ${app.courseName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                    }
                                    StatusBadgeChip(app.status)
                                }
                                Text("Country: ${app.country} | Intake: ${app.intake} | Deadline: ${app.deadline.ifBlank { "TBD" }}", style = MaterialTheme.typography.bodySmall)
                                if (app.counsellorRemarks.isNotBlank()) Text("Remarks: ${app.counsellorRemarks}", style = MaterialTheme.typography.bodySmall)
                                if (app.offerDetails.isNotBlank()) Text("Offer: ${app.offerDetails}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.tertiary)
                                OutlinedButton(onClick = { editingApp = app }) { Text("Update Stage & Offer") }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreate && students.isNotEmpty()) {
        var selectedStudent by remember { mutableStateOf(students.first()) }
        var studentExpanded by remember { mutableStateOf(false) }
        var uni by remember { mutableStateOf("") }
        var course by remember { mutableStateOf(selectedStudent.preferredCourse) }
        var country by remember { mutableStateOf(selectedStudent.preferredCountry) }
        var intake by remember { mutableStateOf(selectedStudent.preferredIntake.ifBlank { "Fall 2027" }) }
        var deadline by remember { mutableStateOf("") }
        var docs by remember { mutableStateOf("Passport, Transcripts, SOP, LORs, IELTS/PTE") }
        var remarks by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text("Create Application Record") },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    ExposedDropdownMenuBox(expanded = studentExpanded, onExpandedChange = { studentExpanded = it }) {
                        OutlinedTextField(
                            value = selectedStudent.studentName.ifBlank { selectedStudent.email },
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Student") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(studentExpanded) },
                            modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(expanded = studentExpanded, onDismissRequest = { studentExpanded = false }) {
                            students.forEach { st ->
                                DropdownMenuItem(
                                    text = { Text(st.studentName.ifBlank { st.email }) },
                                    onClick = {
                                        selectedStudent = st
                                        studentExpanded = false
                                    }
                                )
                            }
                        }
                    }
                    OutlinedTextField(uni, { uni = it }, label = { Text("University Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(course, { course = it }, label = { Text("Course *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(country, { country = it }, label = { Text("Country") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(intake, { intake = it }, label = { Text("Intake") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(deadline, { deadline = it }, label = { Text("Deadline") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(docs, { docs = it }, label = { Text("Required Documents") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(remarks, { remarks = it }, label = { Text("Remarks") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreateApplication(
                            selectedStudent.userId.ifBlank { selectedStudent.id },
                            selectedStudent.studentName.ifBlank { selectedStudent.email },
                            uni, course, country, intake, deadline, docs, remarks
                        )
                        showCreate = false
                    },
                    enabled = uni.isNotBlank() && course.isNotBlank()
                ) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text("Cancel") } }
        )
    }

    editingApp?.let { target ->
        var status by remember(target.id) { mutableStateOf(target.status) }
        var statusExpanded by remember { mutableStateOf(false) }
        var remarks by remember(target.id) { mutableStateOf(target.counsellorRemarks) }
        var offer by remember(target.id) { mutableStateOf(target.offerDetails) }

        AlertDialog(
            onDismissRequest = { editingApp = null },
            title = { Text("Update ${target.universityName}") },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    ExposedDropdownMenuBox(expanded = statusExpanded, onExpandedChange = { statusExpanded = it }) {
                        OutlinedTextField(
                            value = status,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Application Status") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(statusExpanded) },
                            modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(expanded = statusExpanded, onDismissRequest = { statusExpanded = false }) {
                            ApplicationStatuses.all.forEach { st ->
                                DropdownMenuItem(
                                    text = { Text(st) },
                                    onClick = {
                                        status = st
                                        statusExpanded = false
                                    }
                                )
                            }
                        }
                    }
                    OutlinedTextField(remarks, { remarks = it }, label = { Text("Counsellor Remarks") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(offer, { offer = it }, label = { Text("Offer Details / Conditions") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateApplication(target, status, remarks, offer)
                    editingApp = null
                }) { Text("Update") }
            },
            dismissButton = { TextButton(onClick = { editingApp = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun EmployeeDocumentReviewTab(
    documentsState: UiState<List<StudentDocument>>,
    onReviewDocument: (StudentDocument, String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var rejectTarget by remember { mutableStateOf<Pair<StudentDocument, String>?>(null) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.fillMaxSize()
    ) {
        item {
            Text("Document Verification Queue", style = MaterialTheme.typography.titleLarge)
        }
        when (documentsState) {
            is UiState.Loading -> item {
                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> item {
                ErrorPortalStateCard(
                    title = "Documents Unavailable",
                    message = documentsState.message
                )
            }
            is UiState.Success -> {
                val docs = documentsState.data
                if (docs.isEmpty()) {
                    item {
                        EmptyPortalStateCard(
                            icon = Icons.Filled.Description,
                            title = "No Student Documents Uploaded",
                            subtitle = "Documents uploaded by assigned students appear here for verification."
                        )
                    }
                } else {
                    items(docs, key = { it.id }) { doc ->
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(14.dp)) {
                                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${doc.studentName} — ${doc.category}", style = MaterialTheme.typography.titleSmall)
                                        Text("${doc.fileName} (${(doc.fileSizeBytes / 1024).coerceAtLeast(1)} KB)", style = MaterialTheme.typography.bodySmall)
                                    }
                                    StatusBadgeChip(doc.status)
                                }
                                if (doc.rejectionReason.isNotBlank()) {
                                    Text("Reason: ${doc.rejectionReason}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (doc.downloadUrl.isNotBlank()) {
                                        OutlinedButton(onClick = {
                                            IntentUtils.safeOpenUrl(context, doc.downloadUrl)
                                        }) {
                                            Icon(Icons.AutoMirrored.Filled.OpenInNew, null, Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("View")
                                        }
                                    }
                                    Button(onClick = { onReviewDocument(doc, DocumentStatuses.VERIFIED, "") }) {
                                        Text("Verify")
                                    }
                                    OutlinedButton(onClick = { rejectTarget = doc to DocumentStatuses.REUPLOAD_REQUIRED }) {
                                        Text("Reupload")
                                    }
                                    TextButton(onClick = { rejectTarget = doc to DocumentStatuses.REJECTED }) {
                                        Text("Reject", color = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    rejectTarget?.let { (doc, targetStatus) ->
        var reason by remember(doc.id, targetStatus) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { rejectTarget = null },
            title = { Text("$targetStatus: ${doc.category}") },
            text = {
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Reason / Instructions for Student *") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onReviewDocument(doc, targetStatus, reason)
                        rejectTarget = null
                    },
                    enabled = reason.isNotBlank()
                ) { Text("Submit") }
            },
            dismissButton = { TextButton(onClick = { rejectTarget = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun EmployeeAppointmentsTab(
    appointmentsState: UiState<List<CounsellingAppointment>>,
    onUpdateAppointment: (CounsellingAppointment, String, String, String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var editingAppt by remember { mutableStateOf<Pair<CounsellingAppointment, String>?>(null) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.fillMaxSize()
    ) {
        item {
            Text("Counselling Appointments", style = MaterialTheme.typography.titleLarge)
        }
        when (appointmentsState) {
            is UiState.Loading -> item {
                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> item {
                ErrorPortalStateCard(
                    title = "Appointments Unavailable",
                    message = appointmentsState.message
                )
            }
            is UiState.Success -> {
                val appts = appointmentsState.data
                if (appts.isEmpty()) {
                    item {
                        EmptyPortalStateCard(
                            icon = Icons.Filled.CalendarMonth,
                            title = "No Assigned Appointments",
                            subtitle = "Appointment requests from your assigned students appear here."
                        )
                    }
                } else {
                    items(appts, key = { it.id }) { appt ->
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(14.dp)) {
                                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Text("${appt.studentName} • ${appt.topic}", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                    StatusBadgeChip(appt.status)
                                }
                                Text("${appt.preferredDate} at ${appt.preferredTime}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                                if (appt.notes.isNotBlank()) Text("Student Notes: ${appt.notes}", style = MaterialTheme.typography.bodySmall)
                                if (appt.followUpNotes.isNotBlank()) Text("Follow-up Notes: ${appt.followUpNotes}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(onClick = { editingAppt = appt to AppointmentStatuses.CONFIRMED }) { Text("Confirm") }
                                    OutlinedButton(onClick = { editingAppt = appt to AppointmentStatuses.RESCHEDULED }) { Text("Reschedule") }
                                    OutlinedButton(onClick = { editingAppt = appt to AppointmentStatuses.COMPLETED }) { Text("Complete") }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingAppt?.let { (appt, targetStatus) ->
        var date by remember(appt.id) { mutableStateOf(appt.preferredDate) }
        var time by remember(appt.id) { mutableStateOf(appt.preferredTime) }
        var followUpNotes by remember(appt.id) { mutableStateOf(appt.followUpNotes) }

        AlertDialog(
            onDismissRequest = { editingAppt = null },
            title = { Text("Mark Appointment $targetStatus") },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    OutlinedTextField(date, { date = it }, label = { Text("Date") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(time, { time = it }, label = { Text("Time") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(followUpNotes, { followUpNotes = it }, label = { Text("Counsellor Follow-Up Notes") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateAppointment(appt, targetStatus, date, time, followUpNotes)
                    editingAppt = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editingAppt = null }) { Text("Cancel") } }
        )
    }
}

@Composable
fun EmployeeReportsScreen(
    students: List<StudentProfile>,
    leads: List<ManagedLead>,
    applications: List<UniversityApplication>,
    documents: List<StudentDocument>,
    appointments: List<CounsellingAppointment>,
    modifier: Modifier = Modifier
) {
    val converted = leads.count { it.leadStatus == LeadStatuses.CONVERTED }
    val conversionPct = if (leads.isEmpty()) 0 else (converted * 100) / leads.size

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        item {
            Text("My Caseload Reports", style = MaterialTheme.typography.headlineSmall)
            Text(
                text = "Scoped strictly to students, leads, applications, and documents assigned to you.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                DashboardMetricCard(
                    title = "Assigned Students",
                    value = "${students.size}",
                    subtitle = "${applications.size} applications",
                    icon = Icons.Filled.School,
                    modifier = Modifier.weight(1f)
                )
                DashboardMetricCard(
                    title = "Lead Conversion",
                    value = "$conversionPct%",
                    subtitle = "$converted of ${leads.size} converted",
                    icon = Icons.Filled.CheckCircle,
                    accentColor = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            DistributionBarCard(
                title = "Assigned Applications by Status",
                entries = applications.groupBy { it.status }.map { it.key to it.value.size }.sortedByDescending { it.second }
            )
        }

        item {
            DistributionBarCard(
                title = "Assigned Documents by Verification Status",
                entries = documents.groupBy { it.status }.map { it.key to it.value.size }.sortedByDescending { it.second }
            )
        }

        item {
            DistributionBarCard(
                title = "Assigned Appointments Summary",
                entries = appointments.groupBy { it.status }.map { it.key to it.value.size }.sortedByDescending { it.second }
            )
        }
    }
}
