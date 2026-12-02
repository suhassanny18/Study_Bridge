package com.example.ui.screens.employee

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.FollowUpTask
import com.example.model.InternalCounsellingNote
import com.example.model.RoadmapStageEntity
import com.example.model.SavedUniversity
import com.example.model.StudentProfile
import com.example.model.TaskStatuses
import com.example.model.UiState
import com.example.ui.components.EmptyPortalStateCard
import com.example.ui.components.ErrorPortalStateCard
import com.example.ui.components.StatusBadgeChip

@Composable
fun EmployeeStudentsScreen(
    studentsState: UiState<List<StudentProfile>>,
    selectedStudentId: String?,
    selectedStudentNotes: List<InternalCounsellingNote>,
    selectedStudentShortlist: List<SavedUniversity>,
    selectedStudentRoadmap: List<RoadmapStageEntity>,
    assignedTasks: List<FollowUpTask>,
    onSelectStudent: (String?) -> Unit,
    onAddInternalNote: (
        studentId: String,
        noteType: String,
        content: String,
        outcome: String,
        suggestedUniversities: String,
        nextFollowUpDate: String
    ) -> Unit,
    onUpdateSharedSummary: (studentId: String, stage: String, summary: String) -> Unit,
    onCreateTask: (studentId: String, studentName: String, title: String, desc: String, dueDate: String) -> Unit,
    onUpdateTask: (taskId: String, status: String, notes: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val students = (studentsState as? UiState.Success)?.data.orEmpty()
    val selectedStudent = students.firstOrNull {
        (it.userId.ifBlank { it.id }) == selectedStudentId
    }

    if (selectedStudent != null) {
        BackHandler { onSelectStudent(null) }
        StudentCounsellingWorkspace(
            student = selectedStudent,
            internalNotes = selectedStudentNotes,
            shortlist = selectedStudentShortlist,
            roadmap = selectedStudentRoadmap,
            tasks = assignedTasks.filter { it.studentId == (selectedStudent.userId.ifBlank { selectedStudent.id }) },
            onBack = { onSelectStudent(null) },
            onAddInternalNote = onAddInternalNote,
            onUpdateSharedSummary = onUpdateSharedSummary,
            onCreateTask = onCreateTask,
            onUpdateTask = onUpdateTask,
            modifier = modifier
        )
        return
    }

    var searchQuery by remember { mutableStateOf("") }
    var stageFilter by remember { mutableStateOf("All") }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        item {
            Text("Assigned Students", style = MaterialTheme.typography.headlineSmall)
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                leadingIcon = { Icon(Icons.Filled.Search, null) },
                label = { Text("Search by name, course, country") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("employee_student_search")
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                listOf("All", "Profile Evaluation", "Shortlisting", "Applications", "Visa Prep").forEach { stage ->
                    FilterChip(
                        selected = stageFilter == stage,
                        onClick = { stageFilter = stage },
                        label = { Text(stage) }
                    )
                }
            }
        }

        when (studentsState) {
            is UiState.Loading -> item {
                Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> item {
                ErrorPortalStateCard(
                    title = "Assigned Students Unavailable",
                    message = studentsState.message
                )
            }
            is UiState.Success -> {
                val filtered = students.filter { s ->
                    val matchesQuery = searchQuery.isBlank() || listOf(
                        s.studentName,
                        s.email,
                        s.preferredCourse,
                        s.preferredCountry
                    ).any { it.contains(searchQuery, ignoreCase = true) }
                    val matchesStage = stageFilter == "All" || s.counsellingStage.contains(stageFilter, ignoreCase = true)
                    matchesQuery && matchesStage
                }
                if (filtered.isEmpty()) {
                    item {
                        EmptyPortalStateCard(
                            icon = Icons.Filled.Group,
                            title = "No Assigned Students Match",
                            subtitle = "Students assigned to you by Study Bridz Admin appear here."
                        )
                    }
                } else {
                    items(filtered, key = { it.userId.ifBlank { it.id } }) { student ->
                        val sid = student.userId.ifBlank { student.id }
                        Card(
                            onClick = { onSelectStudent(sid) },
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("assigned_student_card_$sid")
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(16.dp)) {
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = student.studentName.ifBlank { student.email },
                                        style = MaterialTheme.typography.titleMedium,
                                        modifier = Modifier.weight(1f)
                                    )
                                    StatusBadgeChip(student.counsellingStage.ifBlank { "Evaluation" })
                                }
                                Text(
                                    text = "${student.preferredCourse.ifBlank { "Course TBD" }} • ${student.preferredCountry.ifBlank { "Country TBD" }}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "CGPA: ${student.cgpaOrPercentage.ifBlank { "-" }} | Budget: ${student.totalBudgetInr.ifBlank { "-" }} | Intake: ${student.preferredIntake.ifBlank { "-" }}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StudentCounsellingWorkspace(
    student: StudentProfile,
    internalNotes: List<InternalCounsellingNote>,
    shortlist: List<SavedUniversity>,
    roadmap: List<RoadmapStageEntity>,
    tasks: List<FollowUpTask>,
    onBack: () -> Unit,
    onAddInternalNote: (String, String, String, String, String, String) -> Unit,
    onUpdateSharedSummary: (String, String, String) -> Unit,
    onCreateTask: (String, String, String, String, String) -> Unit,
    onUpdateTask: (String, String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val sid = student.userId.ifBlank { student.id }
    var showNoteDialog by remember { mutableStateOf(false) }
    var showSharedDialog by remember { mutableStateOf(false) }
    var showTaskDialog by remember { mutableStateOf(false) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to assigned students")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(student.studentName.ifBlank { student.email }, style = MaterialTheme.typography.titleLarge)
                    Text(student.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                StatusBadgeChip(student.counsellingStage.ifBlank { "Profile Evaluation" })
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(16.dp)) {
                    Text("Academic, Financial & Exam Profile", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    Text("Qualification: ${student.highestQualification} — ${student.currentDegree} (${student.specialization})")
                    Text("College: ${student.collegeName.ifBlank { "-" }} | Grad Year: ${student.graduationYear.ifBlank { "-" }}")
                    Text("CGPA / %: ${student.cgpaOrPercentage.ifBlank { "-" }} | Backlogs: ${student.backlogs.ifBlank { "0" }} | Exp: ${student.workExperience.ifBlank { "None" }}")
                    Text("Preferences: ${student.targetQualification} • ${student.preferredCourse} • ${student.preferredCountry} • Intake ${student.preferredIntake}")
                    Text("Budget (INR): Total ${student.totalBudgetInr.ifBlank { "-" }} | Annual Tuition ${student.annualTuitionBudgetInr.ifBlank { "-" }} | Living Funded: ${student.livingFundingAbility.ifBlank { "-" }}")
                    Text("English Tests: ${student.englishTestType.ifBlank { "Not specified" }} (${student.englishTestScore.ifBlank { "-" }})")
                    if (student.phone.isNotBlank()) {
                        Text("Phone: ${student.phone}", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // Student-Visible Summary Section
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Filled.Visibility, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(6.dp))
                        Text("Student-Visible Summary & Stage", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        OutlinedButton(onClick = { showSharedDialog = true }) { Text("Update") }
                    }
                    Text(
                        text = student.sharedCounsellorSummary.ifBlank { "No summary shared with student yet." },
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        // Internal Staff-Only Notes Section
        item {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Lock, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.secondary)
                    Spacer(Modifier.width(6.dp))
                    Text("Internal Notes (Hidden from Student)", style = MaterialTheme.typography.titleMedium)
                }
                Button(onClick = { showNoteDialog = true }, modifier = Modifier.testTag("add_internal_note_button")) {
                    Icon(Icons.Filled.Add, null, Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Note")
                }
            }
        }

        if (internalNotes.isEmpty()) {
            item {
                Text(
                    text = "No internal notes logged yet. Students cannot access this subcollection.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(internalNotes, key = { it.id }) { note ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(14.dp)) {
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text("${note.noteType} • ${note.authorName}", style = MaterialTheme.typography.labelLarge)
                            if (note.nextFollowUpDate.isNotBlank()) {
                                Text("Follow-up: ${note.nextFollowUpDate}", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        Text(note.content, style = MaterialTheme.typography.bodySmall)
                        if (note.outcome.isNotBlank()) {
                            Text("Outcome: ${note.outcome}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                        }
                        if (note.suggestedUniversities.isNotBlank()) {
                            Text("Suggested Universities: ${note.suggestedUniversities}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }

        // Follow-up Tasks
        item {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.AutoMirrored.Filled.Assignment, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(6.dp))
                    Text("Follow-Up Tasks (${tasks.size})", style = MaterialTheme.typography.titleMedium)
                }
                OutlinedButton(onClick = { showTaskDialog = true }) { Text("Assign Task") }
            }
        }

        items(tasks, key = { it.id }) { task ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(14.dp)) {
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text(task.title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        StatusBadgeChip(task.status)
                    }
                    if (task.description.isNotBlank()) Text(task.description, style = MaterialTheme.typography.bodySmall)
                    Text("Due: ${task.dueDate.ifBlank { "Flexible" }}", style = MaterialTheme.typography.labelSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (task.status != TaskStatuses.COMPLETED) {
                            TextButton(onClick = { onUpdateTask(task.id, TaskStatuses.COMPLETED, "Verified by counsellor") }) {
                                Text("Mark Completed")
                            }
                        }
                        if (task.status != TaskStatuses.IN_PROGRESS && task.status != TaskStatuses.COMPLETED) {
                            TextButton(onClick = { onUpdateTask(task.id, TaskStatuses.IN_PROGRESS, task.outcomeNotes) }) {
                                Text("In Progress")
                            }
                        }
                    }
                }
            }
        }

        // Shortlist & Roadmap Review
        item {
            HorizontalDivider()
            Text("Shortlisted Universities (${shortlist.size})", style = MaterialTheme.typography.titleMedium)
            if (shortlist.isEmpty()) {
                Text("Student has not shortlisted any universities yet.", style = MaterialTheme.typography.bodySmall)
            } else {
                shortlist.forEach { uni ->
                    Text("• ${uni.universityName} — ${uni.courseName} (${uni.category})", style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        item {
            val done = roadmap.count { it.completed }
            Text("8-Stage Roadmap Progress: $done / ${roadmap.size} stages completed", style = MaterialTheme.typography.titleMedium)
            roadmap.forEach { stage ->
                Text(
                    text = "${if (stage.completed) "[✓]" else "[ ]"} Stage ${stage.stageNumber}: ${stage.title}",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }

    if (showNoteDialog) {
        var noteType by remember { mutableStateOf("Counselling Call") }
        var content by remember { mutableStateOf("") }
        var outcome by remember { mutableStateOf("") }
        var suggestedUnis by remember { mutableStateOf("") }
        var followUpDate by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showNoteDialog = false },
            title = { Text("Add Internal Note (Staff Only)") },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    OutlinedTextField(noteType, { noteType = it }, label = { Text("Note Type") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(content, { content = it }, label = { Text("Discussion Notes *") }, maxLines = 4, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(outcome, { outcome = it }, label = { Text("Outcome") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(suggestedUnis, { suggestedUnis = it }, label = { Text("Suggested Universities") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(followUpDate, { followUpDate = it }, label = { Text("Next Follow-Up Date") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddInternalNote(sid, noteType, content, outcome, suggestedUnis, followUpDate)
                        showNoteDialog = false
                    },
                    enabled = content.isNotBlank()
                ) { Text("Save Note") }
            },
            dismissButton = { TextButton(onClick = { showNoteDialog = false }) { Text("Cancel") } }
        )
    }

    if (showSharedDialog) {
        var stage by remember { mutableStateOf(student.counsellingStage.ifBlank { "Shortlisting" }) }
        var summary by remember { mutableStateOf(student.sharedCounsellorSummary) }
        AlertDialog(
            onDismissRequest = { showSharedDialog = false },
            title = { Text("Update Student-Visible Summary") },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    OutlinedTextField(stage, { stage = it }, label = { Text("Counselling Stage") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(summary, { summary = it }, label = { Text("Summary Shared With Student") }, maxLines = 4, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateSharedSummary(sid, stage, summary)
                        showSharedDialog = false
                    }
                ) { Text("Publish") }
            },
            dismissButton = { TextButton(onClick = { showSharedDialog = false }) { Text("Cancel") } }
        )
    }

    if (showTaskDialog) {
        var title by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var due by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showTaskDialog = false },
            title = { Text("Assign Follow-Up Task") },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    OutlinedTextField(title, { title = it }, label = { Text("Task Title *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(desc, { desc = it }, label = { Text("Instructions") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(due, { due = it }, label = { Text("Due Date (e.g., 20 Dec 2026)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreateTask(sid, student.studentName.ifBlank { student.email }, title, desc, due)
                        showTaskDialog = false
                    },
                    enabled = title.isNotBlank()
                ) { Text("Assign") }
            },
            dismissButton = { TextButton(onClick = { showTaskDialog = false }) { Text("Cancel") } }
        )
    }
}
