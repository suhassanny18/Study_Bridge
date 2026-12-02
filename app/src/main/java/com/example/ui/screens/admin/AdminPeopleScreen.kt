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
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.core.ValidationUtils
import com.example.model.AccountStatuses
import com.example.model.EmployeeProfile
import com.example.model.StudentProfile
import com.example.model.UiState
import com.example.ui.components.EmptyPortalStateCard
import com.example.ui.components.ErrorPortalStateCard
import com.example.ui.components.StatusBadgeChip

@Composable
fun AdminPeopleScreen(
    studentsState: UiState<List<StudentProfile>>,
    employeesState: UiState<List<EmployeeProfile>>,
    isBusy: Boolean,
    onCreateEmployee: (fullName: String, email: String, password: String, phone: String, designation: String) -> Unit,
    onUpdateEmployeeProfile: (employeeId: String, fullName: String, phone: String, designation: String) -> Unit,
    onUpdateAccountStatus: (uid: String, role: String, status: String) -> Unit,
    onAssignStudent: (StudentProfile, EmployeeProfile) -> Unit,
    modifier: Modifier = Modifier
) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val students = (studentsState as? UiState.Success)?.data.orEmpty()
    val employees = (employeesState as? UiState.Success)?.data.orEmpty()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            FilterChip(selected = tab == 0, onClick = { tab = 0 }, label = { Text("Students (${students.size})") })
            FilterChip(selected = tab == 1, onClick = { tab = 1 }, label = { Text("Employees (${employees.size})") })
        }

        if (tab == 0) {
            AdminStudentsTab(
                studentsState = studentsState,
                employees = employees,
                isBusy = isBusy,
                onAssignStudent = onAssignStudent,
                onUpdateAccountStatus = { uid, status -> onUpdateAccountStatus(uid, "student", status) },
                modifier = Modifier.weight(1f)
            )
        } else {
            AdminEmployeesTab(
                employeesState = employeesState,
                students = students,
                isBusy = isBusy,
                onCreateEmployee = onCreateEmployee,
                onUpdateEmployeeProfile = onUpdateEmployeeProfile,
                onUpdateAccountStatus = { uid, status -> onUpdateAccountStatus(uid, "employee", status) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AdminStudentsTab(
    studentsState: UiState<List<StudentProfile>>,
    employees: List<EmployeeProfile>,
    isBusy: Boolean,
    onAssignStudent: (StudentProfile, EmployeeProfile) -> Unit,
    onUpdateAccountStatus: (uid: String, status: String) -> Unit,
    modifier: Modifier = Modifier
) {
    var search by remember { mutableStateOf("") }
    var assignTarget by remember { mutableStateOf<StudentProfile?>(null) }
    var inspectTarget by remember { mutableStateOf<StudentProfile?>(null) }
    var statusConfirmTarget by remember { mutableStateOf<Triple<String, String, String>?>(null) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier.fillMaxSize()
    ) {
        item {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                leadingIcon = { Icon(Icons.Filled.Search, null) },
                label = { Text("Search students by name, email, country") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("admin_student_search")
            )
        }

        when (studentsState) {
            is UiState.Loading -> item {
                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> item {
                ErrorPortalStateCard(
                    title = "Students Unavailable",
                    message = studentsState.message
                )
            }
            is UiState.Success -> {
                val filtered = studentsState.data.filter { s ->
                    search.isBlank() || listOf(s.studentName, s.email, s.preferredCountry, s.assignedEmployeeName)
                        .any { it.contains(search, ignoreCase = true) }
                }
                if (filtered.isEmpty()) {
                    item {
                        EmptyPortalStateCard(
                            icon = Icons.Filled.Group,
                            title = "No Students Found",
                            subtitle = "Registered students appear here for counsellor assignment and status governance."
                        )
                    }
                } else {
                    items(filtered, key = { it.userId.ifBlank { it.id } }) { student ->
                        val sid = student.userId.ifBlank { student.id }
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(14.dp)) {
                                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(student.studentName.ifBlank { student.email }, style = MaterialTheme.typography.titleMedium)
                                        Text(student.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    StatusBadgeChip(student.accountStatus)
                                }
                                Text(
                                    text = "Counsellor: ${student.assignedEmployeeName.ifBlank { "Unassigned" }} • Stage: ${student.counsellingStage}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "${student.preferredCourse.ifBlank { "Course TBD" }} (${student.preferredCountry.ifBlank { "Country TBD" }})",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.horizontalScroll(rememberScrollState())
                                ) {
                                    Button(onClick = { assignTarget = student }, enabled = employees.isNotEmpty() && !isBusy) {
                                        Text(if (student.assignedEmployeeId.isBlank()) "Assign Counsellor" else "Reassign")
                                    }
                                    OutlinedButton(onClick = { inspectTarget = student }) { Text("Profile") }
                                    val nextStatus = if (student.accountStatus == AccountStatuses.ACTIVE) AccountStatuses.SUSPENDED else AccountStatuses.ACTIVE
                                    OutlinedButton(
                                        onClick = {
                                            if (nextStatus == AccountStatuses.ACTIVE) {
                                                onUpdateAccountStatus(sid, nextStatus)
                                            } else {
                                                statusConfirmTarget = Triple(sid, student.studentName.ifBlank { student.email }, nextStatus)
                                            }
                                        },
                                        enabled = !isBusy
                                    ) {
                                        Text(if (nextStatus == AccountStatuses.ACTIVE) "Activate" else "Suspend")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    assignTarget?.let { student ->
        val activeEmployees = employees.filter { it.status == AccountStatuses.ACTIVE }.ifEmpty { employees }
        var selectedEmp by remember(student.userId) { mutableStateOf(activeEmployees.firstOrNull()) }
        var expanded by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { assignTarget = null },
            title = { Text("Assign Counsellor") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Student: ${student.studentName.ifBlank { student.email }}")
                    if (activeEmployees.isEmpty()) {
                        Text("Create an Employee account first before assigning students.", color = MaterialTheme.colorScheme.error)
                    } else {
                        ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
                            OutlinedTextField(
                                value = selectedEmp?.fullName ?: "",
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Select Counsellor") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
                                modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            )
                            ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                                activeEmployees.forEach { emp ->
                                    DropdownMenuItem(
                                        text = { Text("${emp.fullName} (${emp.designation})") },
                                        onClick = {
                                            selectedEmp = emp
                                            expanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        selectedEmp?.let { onAssignStudent(student, it) }
                        assignTarget = null
                    },
                    enabled = selectedEmp != null
                ) { Text("Assign") }
            },
            dismissButton = { TextButton(onClick = { assignTarget = null }) { Text("Cancel") } }
        )
    }

    inspectTarget?.let { student ->
        AlertDialog(
            onDismissRequest = { inspectTarget = null },
            title = { Text(student.studentName.ifBlank { student.email }) },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    Text("Email: ${student.email}")
                    Text("Phone: ${student.phone.ifBlank { "-" }}")
                    Text("Qualification: ${student.highestQualification} — ${student.currentDegree}")
                    Text("CGPA / %: ${student.cgpaOrPercentage.ifBlank { "-" }} | Backlogs: ${student.backlogs.ifBlank { "0" }}")
                    Text("Preferences: ${student.preferredCourse} • ${student.preferredCountry} • Intake ${student.preferredIntake}")
                    Text("Budget: ${student.totalBudgetInr.ifBlank { "-" }}")
                    Text("English: ${student.englishTestType.ifBlank { "-" }} (${student.englishTestScore.ifBlank { "-" }})")
                    Text("Counsellor: ${student.assignedEmployeeName.ifBlank { "Unassigned" }}")
                }
            },
            confirmButton = { TextButton(onClick = { inspectTarget = null }) { Text("Close") } }
        )
    }

    statusConfirmTarget?.let { (uid, label, targetStatus) ->
        AlertDialog(
            onDismissRequest = { statusConfirmTarget = null },
            title = { Text("$targetStatus Student Account?") },
            text = { Text("Change account status for $label to $targetStatus? They will immediately lose portal access until reactivated.") },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateAccountStatus(uid, targetStatus)
                        statusConfirmTarget = null
                    }
                ) { Text(targetStatus) }
            },
            dismissButton = {
                TextButton(onClick = { statusConfirmTarget = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun AdminEmployeesTab(
    employeesState: UiState<List<EmployeeProfile>>,
    students: List<StudentProfile>,
    isBusy: Boolean,
    onCreateEmployee: (String, String, String, String, String) -> Unit,
    onUpdateEmployeeProfile: (String, String, String, String) -> Unit,
    onUpdateAccountStatus: (uid: String, status: String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showCreate by remember { mutableStateOf(false) }
    var editingEmp by remember { mutableStateOf<EmployeeProfile?>(null) }
    var statusConfirmTarget by remember { mutableStateOf<Triple<String, String, String>?>(null) }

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
                Text("Counsellor & Staff Accounts", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                Button(
                    onClick = { showCreate = true },
                    enabled = !isBusy,
                    modifier = Modifier.testTag("admin_add_employee_button")
                ) {
                    Icon(Icons.Filled.Add, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add Staff")
                }
            }
        }

        when (employeesState) {
            is UiState.Loading -> item {
                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> item {
                ErrorPortalStateCard(
                    title = "Employees Unavailable",
                    message = employeesState.message
                )
            }
            is UiState.Success -> {
                val employees = employeesState.data
                if (employees.isEmpty()) {
                    item {
                        EmptyPortalStateCard(
                            icon = Icons.Filled.Badge,
                            title = "No Employee Accounts Yet",
                            subtitle = "Add Study Bridz counsellors via Firebase Cloud Functions without storing passwords in Firestore."
                        )
                    }
                } else {
                    items(employees, key = { it.employeeId.ifBlank { it.id } }) { emp ->
                        val eid = emp.employeeId.ifBlank { emp.id }
                        val workload = students.count { it.assignedEmployeeId == eid }
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(14.dp)) {
                                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(emp.fullName, style = MaterialTheme.typography.titleMedium)
                                        Text("${emp.designation} • ${emp.email}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    StatusBadgeChip(emp.status)
                                }
                                Text("Assigned Students: $workload | Phone: ${emp.phone.ifBlank { "-" }}", style = MaterialTheme.typography.bodySmall)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { editingEmp = emp }) { Text("Edit") }
                                    val nextStatus = if (emp.status == AccountStatuses.ACTIVE) AccountStatuses.INACTIVE else AccountStatuses.ACTIVE
                                    OutlinedButton(
                                        onClick = {
                                            if (nextStatus == AccountStatuses.ACTIVE) {
                                                onUpdateAccountStatus(eid, nextStatus)
                                            } else {
                                                statusConfirmTarget = Triple(eid, emp.fullName, nextStatus)
                                            }
                                        },
                                        enabled = !isBusy
                                    ) {
                                        Text(if (nextStatus == AccountStatuses.ACTIVE) "Activate" else "Deactivate")
                                    }
                                    if (emp.status != AccountStatuses.SUSPENDED) {
                                        TextButton(
                                            onClick = { statusConfirmTarget = Triple(eid, emp.fullName, AccountStatuses.SUSPENDED) },
                                            enabled = !isBusy
                                        ) {
                                            Text("Suspend", color = MaterialTheme.colorScheme.error)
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

    if (showCreate) {
        var name by remember { mutableStateOf("") }
        var email by remember { mutableStateOf("") }
        var password by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        var designation by remember { mutableStateOf("Overseas Education Counsellor") }

        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text("Create Employee Account") },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    Text(
                        "Provisioned securely via createEmployeeAccount Cloud Function (Auth + custom role='employee').",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(name, { name = it }, label = { Text("Full Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(email, { email = it }, label = { Text("Work Email *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(
                        password,
                        { password = it },
                        label = { Text("Initial Password (min 8 chars) *") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(phone, { phone = it }, label = { Text("Phone Number") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(designation, { designation = it }, label = { Text("Designation") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                val phoneValid = phone.isBlank() || ValidationUtils.isValidPhone(phone)
                Button(
                    onClick = {
                        onCreateEmployee(name.trim(), email.trim(), password, phone.trim(), designation.trim())
                        showCreate = false
                    },
                    enabled = name.trim().length >= 2 && ValidationUtils.isValidEmail(email) && password.length >= 8 && phoneValid
                ) { Text("Create Employee") }
            },
            dismissButton = { TextButton(onClick = { showCreate = false }) { Text("Cancel") } }
        )
    }

    editingEmp?.let { emp ->
        val eid = emp.employeeId.ifBlank { emp.id }
        var name by remember(eid) { mutableStateOf(emp.fullName) }
        var phone by remember(eid) { mutableStateOf(emp.phone) }
        var designation by remember(eid) { mutableStateOf(emp.designation) }

        AlertDialog(
            onDismissRequest = { editingEmp = null },
            title = { Text("Edit Employee Profile") },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    OutlinedTextField(name, { name = it }, label = { Text("Full Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(phone, { phone = it }, label = { Text("Phone") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(designation, { designation = it }, label = { Text("Designation") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                val phoneValid = phone.isBlank() || ValidationUtils.isValidPhone(phone)
                Button(
                    onClick = {
                        onUpdateEmployeeProfile(eid, name.trim(), phone.trim(), designation.trim())
                        editingEmp = null
                    },
                    enabled = name.trim().length >= 2 && phoneValid
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editingEmp = null }) { Text("Cancel") } }
        )
    }

    statusConfirmTarget?.let { (uid, label, targetStatus) ->
        AlertDialog(
            onDismissRequest = { statusConfirmTarget = null },
            title = { Text("$targetStatus Employee Account?") },
            text = { Text("Change account status for $label to $targetStatus? Staff access will be disabled until reactivated.") },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateAccountStatus(uid, targetStatus)
                        statusConfirmTarget = null
                    }
                ) { Text("Confirm") }
            },
            dismissButton = {
                TextButton(onClick = { statusConfirmTarget = null }) { Text("Cancel") }
            }
        )
    }
}
