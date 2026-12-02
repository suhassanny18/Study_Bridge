package com.example.ui.screens.admin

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ContactPhone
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
import com.example.model.AccountStatuses
import com.example.model.ApplicationStatuses
import com.example.model.AppointmentStatuses
import com.example.model.CounsellingAppointment
import com.example.model.DocumentStatuses
import com.example.model.EmployeeProfile
import com.example.model.LeadStatuses
import com.example.model.ManagedLead
import com.example.model.StudentDocument
import com.example.model.UiState
import com.example.model.UniversityApplication
import com.example.ui.components.EmptyPortalStateCard
import com.example.ui.components.ErrorPortalStateCard
import com.example.ui.components.StatusBadgeChip

@Composable
fun AdminOperationsScreen(
    employees: List<EmployeeProfile>,
    leadsState: UiState<List<ManagedLead>>,
    applicationsState: UiState<List<UniversityApplication>>,
    documentsState: UiState<List<StudentDocument>>,
    appointmentsState: UiState<List<CounsellingAppointment>>,
    onAssignLead: (ManagedLead, EmployeeProfile) -> Unit,
    onUpdateApplicationStatus: (UniversityApplication, String, String, String) -> Unit,
    onReviewDocument: (StudentDocument, String, String) -> Unit,
    onAssignAppointment: (CounsellingAppointment, EmployeeProfile, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var section by rememberSaveable { mutableIntStateOf(0) }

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
            listOf("Leads", "Applications", "Documents", "Appointments").forEachIndexed { idx, label ->
                FilterChip(selected = section == idx, onClick = { section = idx }, label = { Text(label) })
            }
        }

        when (section) {
            0 -> AdminLeadsTab(leadsState, employees, onAssignLead, Modifier.weight(1f))
            1 -> AdminApplicationsTab(applicationsState, onUpdateApplicationStatus, Modifier.weight(1f))
            2 -> AdminDocumentsTab(documentsState, onReviewDocument, Modifier.weight(1f))
            else -> AdminAppointmentsTab(appointmentsState, employees, onAssignAppointment, Modifier.weight(1f))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AdminLeadsTab(
    leadsState: UiState<List<ManagedLead>>,
    employees: List<EmployeeProfile>,
    onAssignLead: (ManagedLead, EmployeeProfile) -> Unit,
    modifier: Modifier = Modifier
) {
    var filterStatus by remember { mutableStateOf("All") }
    var assignLeadTarget by remember { mutableStateOf<ManagedLead?>(null) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier.fillMaxSize()
    ) {
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                (listOf("All", "Unassigned") + LeadStatuses.all).forEach { st ->
                    FilterChip(selected = filterStatus == st, onClick = { filterStatus = st }, label = { Text(st) })
                }
            }
        }
        when (leadsState) {
            is UiState.Loading -> item {
                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            }
            is UiState.Error -> item {
                ErrorPortalStateCard(
                    title = "Leads Unavailable",
                    message = leadsState.message
                )
            }
            is UiState.Success -> {
                val filtered = leadsState.data.filter {
                    when (filterStatus) {
                        "All" -> true
                        "Unassigned" -> it.assignedEmployeeId.isBlank()
                        else -> it.leadStatus == filterStatus
                    }
                }
                if (filtered.isEmpty()) {
                    item {
                        EmptyPortalStateCard(
                            icon = Icons.Filled.ContactPhone,
                            title = "No Leads Match",
                            subtitle = "Counselling inquiries submitted by students appear here for routing."
                        )
                    }
                } else {
                    items(filtered, key = { it.id }) { lead ->
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(14.dp)) {
                                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Text(lead.studentName, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                    StatusBadgeChip(lead.leadStatus)
                                }
                                Text("${lead.preferredCourse} • ${lead.preferredCountry}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                Text("Assigned: ${lead.assignedEmployeeName.ifBlank { "Unassigned" }} | Phone: ${lead.phone}", style = MaterialTheme.typography.bodySmall)
                                Button(onClick = { assignLeadTarget = lead }, enabled = employees.isNotEmpty()) {
                                    Text(if (lead.assignedEmployeeId.isBlank()) "Assign to Counsellor" else "Reassign Counsellor")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    assignLeadTarget?.let { lead ->
        val activeEmployees = employees.filter { it.status == AccountStatuses.ACTIVE }.ifEmpty { employees }
        var selectedEmp by remember(lead.id) { mutableStateOf(activeEmployees.firstOrNull()) }
        var expanded by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { assignLeadTarget = null },
            title = { Text("Assign Lead: ${lead.studentName}") },
            text = {
                ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
                    OutlinedTextField(
                        value = selectedEmp?.fullName ?: "",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Counsellor") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
                        modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        activeEmployees.forEach { emp ->
                            DropdownMenuItem(
                                text = { Text(emp.fullName) },
                                onClick = {
                                    selectedEmp = emp
                                    expanded = false
                                }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        selectedEmp?.let { onAssignLead(lead, it) }
                        assignLeadTarget = null
                    },
                    enabled = selectedEmp != null
                ) { Text("Assign") }
            },
            dismissButton = { TextButton(onClick = { assignLeadTarget = null }) { Text("Cancel") } }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AdminApplicationsTab(
    applicationsState: UiState<List<UniversityApplication>>,
    onUpdateApplicationStatus: (UniversityApplication, String, String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var statusFilter by remember { mutableStateOf("All") }
    var editingApp by remember { mutableStateOf<UniversityApplication?>(null) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier.fillMaxSize()
    ) {
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                (listOf("All") + ApplicationStatuses.all).forEach { st ->
                    FilterChip(selected = statusFilter == st, onClick = { statusFilter = st }, label = { Text(st) })
                }
            }
        }
        when (applicationsState) {
            is UiState.Loading -> item {
                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            }
            is UiState.Error -> item {
                ErrorPortalStateCard(
                    title = "Applications Unavailable",
                    message = applicationsState.message
                )
            }
            is UiState.Success -> {
                val filtered = applicationsState.data.filter { statusFilter == "All" || it.status == statusFilter }
                if (filtered.isEmpty()) {
                    item {
                        EmptyPortalStateCard(
                            icon = Icons.Filled.School,
                            title = "No Applications in This Filter",
                            subtitle = "University applications across all students appear here."
                        )
                    }
                } else {
                    items(filtered, key = { it.id }) { app ->
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(14.dp)) {
                                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(app.universityName, style = MaterialTheme.typography.titleMedium)
                                        Text("${app.studentName} • ${app.courseName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                    }
                                    StatusBadgeChip(app.status)
                                }
                                Text("Country: ${app.country} | Deadline: ${app.deadline.ifBlank { "TBD" }}", style = MaterialTheme.typography.bodySmall)
                                OutlinedButton(onClick = { editingApp = app }) { Text("Update Status") }
                            }
                        }
                    }
                }
            }
        }
    }

    editingApp?.let { target ->
        var status by remember(target.id) { mutableStateOf(target.status) }
        var expanded by remember { mutableStateOf(false) }
        var remarks by remember(target.id) { mutableStateOf(target.counsellorRemarks) }
        var offer by remember(target.id) { mutableStateOf(target.offerDetails) }

        AlertDialog(
            onDismissRequest = { editingApp = null },
            title = { Text("Application Oversight: ${target.universityName}") },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
                        OutlinedTextField(
                            value = status,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Status") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
                            modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                            ApplicationStatuses.all.forEach { st ->
                                DropdownMenuItem(
                                    text = { Text(st) },
                                    onClick = { status = st; expanded = false }
                                )
                            }
                        }
                    }
                    OutlinedTextField(remarks, { remarks = it }, label = { Text("Admin / Counsellor Remarks") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(offer, { offer = it }, label = { Text("Offer Details") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateApplicationStatus(target, status, remarks, offer)
                    editingApp = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editingApp = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun AdminDocumentsTab(
    documentsState: UiState<List<StudentDocument>>,
    onReviewDocument: (StudentDocument, String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var filterStatus by remember { mutableStateOf("All") }
    var rejectTarget by remember { mutableStateOf<Pair<StudentDocument, String>?>(null) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier.fillMaxSize()
    ) {
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                (listOf("All") + DocumentStatuses.all).forEach { st ->
                    FilterChip(selected = filterStatus == st, onClick = { filterStatus = st }, label = { Text(st) })
                }
            }
        }
        when (documentsState) {
            is UiState.Loading -> item {
                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            }
            is UiState.Error -> item {
                ErrorPortalStateCard(
                    title = "Documents Unavailable",
                    message = documentsState.message
                )
            }
            is UiState.Success -> {
                val filtered = documentsState.data.filter { filterStatus == "All" || it.status == filterStatus }
                if (filtered.isEmpty()) {
                    item {
                        EmptyPortalStateCard(
                            icon = Icons.Filled.Description,
                            title = "No Documents Found",
                            subtitle = "Uploaded student documents across the consultancy appear here."
                        )
                    }
                } else {
                    items(filtered, key = { it.id }) { doc ->
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(14.dp)) {
                                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Text("${doc.studentName} — ${doc.category}", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                    StatusBadgeChip(doc.status)
                                }
                                Text("${doc.fileName} | Reviewed by: ${doc.reviewedByName.ifBlank { "Pending" }}", style = MaterialTheme.typography.bodySmall)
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
                                    Button(onClick = { onReviewDocument(doc, DocumentStatuses.VERIFIED, "") }) { Text("Verify") }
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
        var reason by remember(doc.id) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { rejectTarget = null },
            title = { Text("Reject ${doc.category}") },
            text = {
                OutlinedTextField(reason, { reason = it }, label = { Text("Rejection Reason *") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
            },
            confirmButton = {
                Button(onClick = { onReviewDocument(doc, targetStatus, reason); rejectTarget = null }, enabled = reason.isNotBlank()) {
                    Text("Reject")
                }
            },
            dismissButton = { TextButton(onClick = { rejectTarget = null }) { Text("Cancel") } }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AdminAppointmentsTab(
    appointmentsState: UiState<List<CounsellingAppointment>>,
    employees: List<EmployeeProfile>,
    onAssignAppointment: (CounsellingAppointment, EmployeeProfile, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var assignTarget by remember { mutableStateOf<CounsellingAppointment?>(null) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier.fillMaxSize()
    ) {
        when (appointmentsState) {
            is UiState.Loading -> item {
                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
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
                            title = "No Appointments Scheduled",
                            subtitle = "All student appointment requests appear here for assignment and monitoring."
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
                                Text("${appt.preferredDate} at ${appt.preferredTime}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                Text("Assigned Counsellor: ${appt.employeeName.ifBlank { "Unassigned" }}", style = MaterialTheme.typography.bodySmall)
                                Button(onClick = { assignTarget = appt }, enabled = employees.isNotEmpty()) {
                                    Text("Assign / Update")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    assignTarget?.let { appt ->
        val activeEmployees = employees.filter { it.status == AccountStatuses.ACTIVE }.ifEmpty { employees }
        var selectedEmp by remember(appt.id) {
            mutableStateOf(activeEmployees.firstOrNull { (it.employeeId.ifBlank { it.id }) == appt.assignedEmployeeId } ?: activeEmployees.firstOrNull())
        }
        var status by remember(appt.id) { mutableStateOf(appt.status) }
        var empExpanded by remember { mutableStateOf(false) }
        var stExpanded by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { assignTarget = null },
            title = { Text("Manage Appointment") },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    ExposedDropdownMenuBox(expanded = empExpanded, onExpandedChange = { empExpanded = it }) {
                        OutlinedTextField(
                            value = selectedEmp?.fullName ?: "",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Counsellor") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(empExpanded) },
                            modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(expanded = empExpanded, onDismissRequest = { empExpanded = false }) {
                            activeEmployees.forEach { emp ->
                                DropdownMenuItem(text = { Text(emp.fullName) }, onClick = { selectedEmp = emp; empExpanded = false })
                            }
                        }
                    }
                    ExposedDropdownMenuBox(expanded = stExpanded, onExpandedChange = { stExpanded = it }) {
                        OutlinedTextField(
                            value = status,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Status") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(stExpanded) },
                            modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(expanded = stExpanded, onDismissRequest = { stExpanded = false }) {
                            AppointmentStatuses.all.forEach { st ->
                                DropdownMenuItem(text = { Text(st) }, onClick = { status = st; stExpanded = false })
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        selectedEmp?.let { onAssignAppointment(appt, it, status) }
                        assignTarget = null
                    },
                    enabled = selectedEmp != null
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { assignTarget = null }) { Text("Cancel") } }
        )
    }
}
