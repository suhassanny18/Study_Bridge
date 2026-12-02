package com.example.ui.screens.student

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Refresh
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.IntentUtils
import com.example.model.AppNotification
import com.example.model.CounsellingAppointment
import com.example.model.DocumentCategories
import com.example.model.DocumentStatuses
import com.example.model.SavedUniversity
import com.example.model.StudentDocument
import com.example.model.StudentProfile
import com.example.model.UiState
import com.example.model.UniversityApplication
import com.example.ui.components.EmptyPortalStateCard
import com.example.ui.components.ErrorPortalStateCard
import com.example.ui.components.StatusBadgeChip

@Composable
fun StudentApplicationsScreen(
    profile: StudentProfile,
    shortlist: List<SavedUniversity>,
    applicationsState: UiState<List<UniversityApplication>>,
    onCreateApplication: (UniversityApplication) -> Unit,
    modifier: Modifier = Modifier
) {
    var showCreateDialog by remember { mutableStateOf(false) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        item {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("My Applications", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        text = "Track university admissions, deadlines & counsellor remarks.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = { showCreateDialog = true },
                    modifier = Modifier.testTag("student_add_application_button")
                ) {
                    Icon(Icons.Filled.Add, null, Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Track")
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
                val apps = applicationsState.data
                if (apps.isEmpty()) {
                    item {
                        EmptyPortalStateCard(
                            icon = Icons.Filled.School,
                            title = "No Applications Tracked Yet",
                            subtitle = "Add a university application from your shortlist or tap Track."
                        )
                    }
                } else {
                    items(apps, key = { it.id }) { app ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(16.dp)
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = app.universityName,
                                        style = MaterialTheme.typography.titleMedium,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    StatusBadgeChip(app.status)
                                }
                                Text(
                                    text = "${app.courseName} • ${app.country.ifBlank { "International" }}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Intake: ${app.intake.ifBlank { "TBD" }} | Deadline: ${app.deadline.ifBlank { "Verify portal" }}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (app.requiredDocuments.isNotBlank()) {
                                    Text(
                                        text = "Required Documents: ${app.requiredDocuments}",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                                if (app.offerDetails.isNotBlank()) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                                        shape = MaterialTheme.shapes.small,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "Offer Update: ${app.offerDetails}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                                            modifier = Modifier.padding(8.dp)
                                        )
                                    }
                                }
                                if (app.counsellorRemarks.isNotBlank()) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                        shape = MaterialTheme.shapes.small,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "Counsellor Remarks: ${app.counsellorRemarks}",
                                            style = MaterialTheme.typography.bodySmall,
                                            modifier = Modifier.padding(8.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        var university by remember { mutableStateOf(shortlist.firstOrNull()?.universityName.orEmpty()) }
        var course by remember { mutableStateOf(shortlist.firstOrNull()?.courseName ?: profile.preferredCourse) }
        var country by remember { mutableStateOf(shortlist.firstOrNull()?.countryCity ?: profile.preferredCountry) }
        var intake by remember { mutableStateOf(profile.preferredIntake.ifBlank { "Fall 2027" }) }
        var deadline by remember { mutableStateOf("") }
        var requiredDocs by remember { mutableStateOf("Passport, Transcripts, SOP, 2 LORs, Resume, English Score") }

        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("Track University Application") },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    OutlinedTextField(university, { university = it }, label = { Text("University Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(course, { course = it }, label = { Text("Course / Programme *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(country, { country = it }, label = { Text("Country") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(intake, { intake = it }, label = { Text("Intake") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(deadline, { deadline = it }, label = { Text("Application Deadline") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(requiredDocs, { requiredDocs = it }, label = { Text("Required Documents") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreateApplication(
                            UniversityApplication(
                                studentId = profile.userId,
                                studentName = profile.studentName,
                                assignedEmployeeId = profile.assignedEmployeeId,
                                universityName = university,
                                courseName = course,
                                country = country,
                                intake = intake,
                                deadline = deadline,
                                requiredDocuments = requiredDocs
                            )
                        )
                        showCreateDialog = false
                    },
                    enabled = university.isNotBlank() && course.isNotBlank()
                ) { Text("Add") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentDocumentsScreen(
    profile: StudentProfile,
    documentsState: UiState<List<StudentDocument>>,
    isUploading: Boolean,
    onUploadDocument: (
        category: String,
        fileName: String,
        mimeType: String,
        bytes: ByteArray,
        replacingDocId: String?
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedCategory by remember { mutableStateOf(DocumentCategories.all.first()) }
    var categoryDropdownExpanded by remember { mutableStateOf(false) }
    var replacingDoc by remember { mutableStateOf<StudentDocument?>(null) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) {
            replacingDoc = null
            return@rememberLauncherForActivityResult
        }
        validationError = null
        val mime = context.contentResolver.getType(uri) ?: "application/pdf"
        val fileName = resolveDisplayName(context, uri) ?: "document.pdf"
        val bytes = try {
            context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
        } catch (e: Exception) {
            validationError = "Unable to read selected file: ${e.localizedMessage}"
            null
        }
        if (bytes != null) {
            if (bytes.isEmpty() || bytes.size > 10 * 1024 * 1024) {
                validationError = "Selected file must be between 1 byte and 10 MB."
            } else {
                val target = replacingDoc
                onUploadDocument(
                    target?.category ?: selectedCategory,
                    fileName,
                    mime,
                    bytes,
                    target?.id
                )
            }
        }
        replacingDoc = null
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(16.dp)) {
                    Text("Upload Study-Abroad Documents", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "Accepted formats: PDF, JPG, PNG, DOC, DOCX (max 10 MB). Stored securely in Firebase Storage for your counsellor's review.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    ExposedDropdownMenuBox(
                        expanded = categoryDropdownExpanded,
                        onExpandedChange = { categoryDropdownExpanded = it }
                    ) {
                        OutlinedTextField(
                            value = selectedCategory,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Document Category") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryDropdownExpanded) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(
                            expanded = categoryDropdownExpanded,
                            onDismissRequest = { categoryDropdownExpanded = false }
                        ) {
                            DocumentCategories.all.forEach { cat ->
                                DropdownMenuItem(
                                    text = { Text(cat) },
                                    onClick = {
                                        selectedCategory = cat
                                        categoryDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }
                    if (!validationError.isNullOrBlank()) {
                        Text(validationError!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                    Button(
                        onClick = {
                            replacingDoc = null
                            filePicker.launch(
                                arrayOf(
                                    "application/pdf",
                                    "image/jpeg",
                                    "image/png",
                                    "application/msword",
                                    "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
                                )
                            )
                        },
                        enabled = !isUploading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("upload_document_button")
                    ) {
                        if (isUploading) {
                            CircularProgressIndicator(Modifier.size(18.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Uploading…")
                        } else {
                            Icon(Icons.Filled.CloudUpload, null, Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Choose File & Upload")
                        }
                    }
                }
            }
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
                            title = "No Documents Uploaded Yet",
                            subtitle = "Upload your Passport, Academic Transcripts, Resume, SOP, and English scores above."
                        )
                    }
                } else {
                    items(docs, key = { it.id }) { doc ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(14.dp)) {
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(doc.category, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                    StatusBadgeChip(doc.status)
                                }
                                Text(
                                    text = "${doc.fileName} (${(doc.fileSizeBytes / 1024).coerceAtLeast(1)} KB)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (doc.rejectionReason.isNotBlank()) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.errorContainer,
                                        shape = MaterialTheme.shapes.small,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "Counsellor Feedback: ${doc.rejectionReason}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onErrorContainer,
                                            modifier = Modifier.padding(8.dp)
                                        )
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (doc.downloadUrl.isNotBlank()) {
                                        OutlinedButton(
                                            onClick = { IntentUtils.safeOpenUrl(context, doc.downloadUrl) }
                                        ) {
                                            Icon(Icons.AutoMirrored.Filled.OpenInNew, null, Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("View")
                                        }
                                    }
                                    if (doc.status == DocumentStatuses.REJECTED || doc.status == DocumentStatuses.REUPLOAD_REQUIRED) {
                                        Button(
                                            onClick = {
                                                replacingDoc = doc
                                                filePicker.launch(arrayOf("application/pdf", "image/jpeg", "image/png", "application/msword", "application/vnd.openxmlformats-officedocument.wordprocessingml.document"))
                                            },
                                            enabled = !isUploading
                                        ) {
                                            Icon(Icons.Filled.Refresh, null, Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Replace File")
                                        }
                                    }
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
fun StudentAppointmentsScreen(
    profile: StudentProfile,
    appointmentsState: UiState<List<CounsellingAppointment>>,
    onRequestAppointment: (date: String, time: String, topic: String, notes: String) -> Unit,
    onRescheduleOrCancel: (id: String, newStatus: String, date: String, time: String, notes: String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showRequestDialog by remember { mutableStateOf(false) }
    var rescheduleTarget by remember { mutableStateOf<CounsellingAppointment?>(null) }
    var cancelConfirmTarget by remember { mutableStateOf<CounsellingAppointment?>(null) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        item {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Counselling Appointments", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        text = if (profile.assignedEmployeeName.isNotBlank()) "Counsellor: ${profile.assignedEmployeeName}" else "Study Bridz Advisory Team",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = { showRequestDialog = true },
                    modifier = Modifier.testTag("request_appointment_button")
                ) {
                    Icon(Icons.Filled.Add, null, Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Book")
                }
            }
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
                val list = appointmentsState.data
                if (list.isEmpty()) {
                    item {
                        EmptyPortalStateCard(
                            icon = Icons.Filled.CalendarMonth,
                            title = "No Appointments Scheduled",
                            subtitle = "Request a 1-on-1 counselling session for university shortlisting, SOP review, or visa prep."
                        )
                    }
                } else {
                    items(list, key = { it.id }) { appt ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(14.dp)) {
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(appt.topic.ifBlank { "Study Abroad Counselling" }, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                    StatusBadgeChip(appt.status)
                                }
                                Text(
                                    text = "${appt.preferredDate} at ${appt.preferredTime}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                if (appt.employeeName.isNotBlank()) {
                                    Text("Counsellor: ${appt.employeeName}", style = MaterialTheme.typography.bodySmall)
                                }
                                if (appt.followUpNotes.isNotBlank()) {
                                    Text("Staff Notes: ${appt.followUpNotes}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                                }
                                if (appt.status in listOf("Requested", "Confirmed", "Rescheduled")) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(onClick = { rescheduleTarget = appt }) {
                                            Text("Reschedule")
                                        }
                                        TextButton(
                                            onClick = { cancelConfirmTarget = appt }
                                        ) {
                                            Text("Cancel", color = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showRequestDialog) {
        var date by remember { mutableStateOf("") }
        var time by remember { mutableStateOf("") }
        var topic by remember { mutableStateOf("University Shortlisting & Eligibility") }
        var notes by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showRequestDialog = false },
            title = { Text("Request Appointment") },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    OutlinedTextField(date, { date = it }, label = { Text("Preferred Date (e.g., 15 Dec 2026) *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(time, { time = it }, label = { Text("Preferred Time (e.g., 4:30 PM IST) *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(topic, { topic = it }, label = { Text("Session Topic") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(notes, { notes = it }, label = { Text("Notes / Questions") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRequestAppointment(date, time, topic, notes)
                        showRequestDialog = false
                    },
                    enabled = date.isNotBlank() && time.isNotBlank()
                ) { Text("Submit Request") }
            },
            dismissButton = {
                TextButton(onClick = { showRequestDialog = false }) { Text("Cancel") }
            }
        )
    }

    rescheduleTarget?.let { target ->
        var newDate by remember(target.id) { mutableStateOf(target.preferredDate) }
        var newTime by remember(target.id) { mutableStateOf(target.preferredTime) }
        var newNotes by remember(target.id) { mutableStateOf(target.notes) }

        AlertDialog(
            onDismissRequest = { rescheduleTarget = null },
            title = { Text("Reschedule Appointment") },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    OutlinedTextField(newDate, { newDate = it }, label = { Text("New Date *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(newTime, { newTime = it }, label = { Text("New Time *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(newNotes, { newNotes = it }, label = { Text("Reason / Notes") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRescheduleOrCancel(target.id, "Rescheduled", newDate, newTime, newNotes)
                        rescheduleTarget = null
                    },
                    enabled = newDate.isNotBlank() && newTime.isNotBlank()
                ) { Text("Confirm") }
            },
            dismissButton = {
                TextButton(onClick = { rescheduleTarget = null }) { Text("Cancel") }
            }
        )
    }

    cancelConfirmTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { cancelConfirmTarget = null },
            title = { Text("Cancel Appointment?") },
            text = {
                Text("Cancel your ${target.topic.ifBlank { "counselling" }} session scheduled for ${target.preferredDate} at ${target.preferredTime}?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRescheduleOrCancel(target.id, "Cancelled", target.preferredDate, target.preferredTime, target.notes)
                        cancelConfirmTarget = null
                    }
                ) { Text("Cancel Appointment") }
            },
            dismissButton = {
                TextButton(onClick = { cancelConfirmTarget = null }) { Text("Keep") }
            }
        )
    }
}

@Composable
fun StudentNotificationsScreen(
    notificationsState: UiState<List<AppNotification>>,
    onMarkRead: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        item {
            Text("Notifications & Alerts", style = MaterialTheme.typography.headlineSmall)
        }
        when (notificationsState) {
            is UiState.Loading -> item {
                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> item {
                ErrorPortalStateCard(
                    title = "Alerts Unavailable",
                    message = notificationsState.message
                )
            }
            is UiState.Success -> {
                val list = notificationsState.data
                if (list.isEmpty()) {
                    item {
                        EmptyPortalStateCard(
                            icon = Icons.Filled.Notifications,
                            title = "All Caught Up",
                            subtitle = "Document reviews, application updates, appointment confirmations, and deadlines appear here."
                        )
                    }
                } else {
                    items(list, key = { it.id }) { notif ->
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = if (!notif.read) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                                else MaterialTheme.colorScheme.surface
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(14.dp)) {
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(notif.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                    StatusBadgeChip(notif.category)
                                }
                                Text(notif.message, style = MaterialTheme.typography.bodySmall)
                                if (!notif.read) {
                                    TextButton(onClick = { onMarkRead(notif.id) }) {
                                        Text("Mark as Read")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun resolveDisplayName(context: android.content.Context, uri: Uri): String? {
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
        ?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) return cursor.getString(idx)
            }
        }
    return uri.lastPathSegment
}
