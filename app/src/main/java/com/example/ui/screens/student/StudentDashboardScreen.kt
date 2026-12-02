package com.example.ui.screens.student

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.AppNotification
import com.example.model.CounsellingAppointment
import com.example.model.DocumentCategories
import com.example.model.DocumentStatuses
import com.example.model.FollowUpTask
import com.example.model.RoadmapStageEntity
import com.example.model.SavedUniversity
import com.example.model.StudentDocument
import com.example.model.StudentProfile
import com.example.model.UiState
import com.example.model.UniversityApplication
import com.example.ui.components.DashboardMetricCard
import com.example.ui.components.StatusBadgeChip

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudentDashboardScreen(
    profileState: UiState<StudentProfile>,
    roadmapState: UiState<List<RoadmapStageEntity>>,
    shortlistState: UiState<List<SavedUniversity>>,
    applicationsState: UiState<List<UniversityApplication>>,
    documentsState: UiState<List<StudentDocument>>,
    appointmentsState: UiState<List<CounsellingAppointment>>,
    tasksState: UiState<List<FollowUpTask>>,
    notificationsState: UiState<List<AppNotification>>,
    onOpenCounsellor: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenRoadmap: () -> Unit,
    onOpenApplications: () -> Unit,
    onOpenDocuments: () -> Unit,
    onOpenAppointments: () -> Unit,
    onOpenNotifications: () -> Unit,
    onToggleAssignedTask: (FollowUpTask) -> Unit,
    modifier: Modifier = Modifier
) {
    val profile = (profileState as? UiState.Success)?.data ?: StudentProfile()
    val roadmap = (roadmapState as? UiState.Success)?.data.orEmpty()
    val shortlist = (shortlistState as? UiState.Success)?.data.orEmpty()
    val applications = (applicationsState as? UiState.Success)?.data.orEmpty()
    val documents = (documentsState as? UiState.Success)?.data.orEmpty()
    val appointments = (appointmentsState as? UiState.Success)?.data.orEmpty()
    val tasks = (tasksState as? UiState.Success)?.data.orEmpty()
    val notifications = (notificationsState as? UiState.Success)?.data.orEmpty()

    val profileFields = listOf(
        profile.studentName, profile.email, profile.phone, profile.highestQualification,
        profile.cgpaOrPercentage, profile.targetQualification, profile.preferredCourse,
        profile.preferredCountry, profile.preferredIntake, profile.totalBudgetInr,
        profile.englishTestType
    )
    val profilePct = ((profileFields.count { it.isNotBlank() }.toFloat() / profileFields.size) * 100).toInt()

    val totalRoadmapTasks = roadmap.sumOf { it.tasks.size }.coerceAtLeast(1)
    val completedRoadmapTasks = roadmap.sumOf { it.completedTasks.size }
    val roadmapPct = ((completedRoadmapTasks.toFloat() / totalRoadmapTasks) * 100).toInt()

    val uploadedCategories = documents.map { it.category }.toSet()
    val pendingDocCount = (DocumentCategories.all.size - uploadedCategories.size).coerceAtLeast(0) +
        documents.count { it.status == DocumentStatuses.REJECTED || it.status == DocumentStatuses.REUPLOAD_REQUIRED }
    val upcomingAppointments = appointments.filter { it.status in listOf("Requested", "Confirmed", "Rescheduled") }
    val unreadNotifs = notifications.count { !it.read }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("student_dashboard_list")
    ) {
        // Welcome Header Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "Welcome back, ${profile.studentName.ifBlank { "Student" }}",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (profile.preferredCountry.isNotBlank() || profile.preferredCourse.isNotBlank()) {
                            "Goal: ${profile.preferredCourse.ifBlank { "Higher Education" }} • ${profile.preferredCountry.ifBlank { "Global" }}"
                        } else {
                            "Complete your profile and chat with Study Bridz AI Counsellor to personalize your plan."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onOpenCounsellor,
                            colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondary,
                                contentColor = MaterialTheme.colorScheme.onSecondary
                            ),
                            modifier = Modifier.testTag("dashboard_ask_ai_button")
                        ) {
                            Icon(Icons.Filled.AutoAwesome, null, Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Ask AI Counsellor")
                        }
                        OutlinedButton(
                            onClick = onOpenProfile,
                            colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        ) {
                            Text("Edit Profile")
                        }
                    }
                }
            }
        }

        // Assigned Counsellor Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.padding(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(
                            imageVector = Icons.Filled.Badge,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Assigned Counsellor",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = profile.assignedEmployeeName.ifBlank { "Awaiting Admin Assignment" },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (profile.counsellingStage.isNotBlank()) {
                                Text(
                                    text = "Stage: ${profile.counsellingStage}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                    }
                    TextButton(onClick = onOpenAppointments) {
                        Text("Book Session")
                    }
                }
                if (profile.sharedCounsellorSummary.isNotBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, bottom = 14.dp)
                    ) {
                        Text(
                            text = "Counsellor Note: ${profile.sharedCounsellorSummary}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        }

        // Progress Bars Card (Profile % and Roadmap %)
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(16.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Profile Completion", style = MaterialTheme.typography.labelLarge)
                        Text("$profilePct%", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    }
                    LinearProgressIndicator(
                        progress = { profilePct / 100f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("8-Stage Roadmap Progress", style = MaterialTheme.typography.labelLarge)
                        Text("$roadmapPct%", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.tertiary)
                    }
                    LinearProgressIndicator(
                        progress = { roadmapPct / 100f },
                        color = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(4.dp))
                    )
                }
            }
        }

        // 2x2 Quick Metric Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    DashboardMetricCard(
                        title = "Applications",
                        value = "${applications.size}",
                        subtitle = "${applications.count { it.status.contains("Offer", true) || it.status == "Accepted" }} offers • ${shortlist.size} shortlisted",
                        icon = Icons.Filled.School,
                        onClick = onOpenApplications,
                        modifier = Modifier.weight(1f)
                    )
                    DashboardMetricCard(
                        title = "Documents",
                        value = "${documents.size}",
                        subtitle = "$pendingDocCount action(s) needed",
                        icon = Icons.Filled.Description,
                        accentColor = MaterialTheme.colorScheme.secondary,
                        onClick = onOpenDocuments,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    DashboardMetricCard(
                        title = "Appointments",
                        value = "${upcomingAppointments.size}",
                        subtitle = "Upcoming sessions",
                        icon = Icons.Filled.CalendarMonth,
                        accentColor = MaterialTheme.colorScheme.tertiary,
                        onClick = onOpenAppointments,
                        modifier = Modifier.weight(1f)
                    )
                    DashboardMetricCard(
                        title = "Notifications",
                        value = "$unreadNotifs",
                        subtitle = "${notifications.size} total alerts",
                        icon = Icons.Filled.Notifications,
                        onClick = onOpenNotifications,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Application Deadlines
        if (applications.isNotEmpty()) {
            item {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Applications & Deadlines", style = MaterialTheme.typography.titleMedium)
                    TextButton(onClick = onOpenApplications) { Text("View All") }
                }
            }
            items(applications.take(3), key = { it.id }) { app ->
                Card(
                    onClick = onOpenApplications,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(app.universityName, style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "${app.courseName} • Deadline: ${app.deadline.ifBlank { "Verify portal" }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        StatusBadgeChip(app.status)
                    }
                }
            }
        }

        // Counsellor-Assigned Tasks
        if (tasks.isNotEmpty()) {
            item {
                Text("Counsellor Follow-Up Tasks", style = MaterialTheme.typography.titleMedium)
            }
            items(tasks.take(4), key = { it.id }) { task ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(task.title, style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "Due: ${task.dueDate.ifBlank { "Upcoming" }} • ${task.description}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        if (task.status != "Completed") {
                            OutlinedButton(onClick = { onToggleAssignedTask(task) }) {
                                Icon(Icons.Filled.CheckCircle, null, Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Done")
                            }
                        } else {
                            StatusBadgeChip("Completed")
                        }
                    }
                }
            }
        }

        // Recent Notifications Preview
        if (notifications.isNotEmpty()) {
            item {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Recent Notifications", style = MaterialTheme.typography.titleMedium)
                    TextButton(onClick = onOpenNotifications) { Text("All Alerts") }
                }
            }
            items(notifications.take(3), key = { it.id }) { notif ->
                Surface(
                    color = if (!notif.read) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                    else MaterialTheme.colorScheme.surface,
                    shape = MaterialTheme.shapes.medium,
                    tonalElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = notif.title,
                                style = MaterialTheme.typography.titleSmall,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            StatusBadgeChip(notif.category)
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(notif.message, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}
