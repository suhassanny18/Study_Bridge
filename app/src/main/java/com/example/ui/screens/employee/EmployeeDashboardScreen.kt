package com.example.ui.screens.employee

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ContactPhone
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.AppNotification
import com.example.model.AppointmentStatuses
import com.example.model.CounsellingAppointment
import com.example.model.DocumentStatuses
import com.example.model.EmployeeProfile
import com.example.model.FollowUpTask
import com.example.model.LeadStatuses
import com.example.model.ManagedLead
import com.example.model.StudentDocument
import com.example.model.StudentProfile
import com.example.model.TaskStatuses
import com.example.model.UiState
import com.example.model.UniversityApplication
import com.example.ui.components.DashboardMetricCard
import com.example.ui.components.EmptyPortalStateCard
import com.example.ui.components.StatusBadgeChip

@Composable
fun EmployeeDashboardScreen(
    employeeProfile: EmployeeProfile?,
    displayName: String,
    studentsState: UiState<List<StudentProfile>>,
    leadsState: UiState<List<ManagedLead>>,
    applicationsState: UiState<List<UniversityApplication>>,
    documentsState: UiState<List<StudentDocument>>,
    appointmentsState: UiState<List<CounsellingAppointment>>,
    tasksState: UiState<List<FollowUpTask>>,
    notifications: List<AppNotification>,
    onOpenStudents: () -> Unit,
    onOpenLeads: () -> Unit,
    onOpenApplications: () -> Unit,
    onOpenDocuments: () -> Unit,
    onOpenAppointments: () -> Unit,
    modifier: Modifier = Modifier
) {
    val students = (studentsState as? UiState.Success)?.data.orEmpty()
    val leads = (leadsState as? UiState.Success)?.data.orEmpty()
    val apps = (applicationsState as? UiState.Success)?.data.orEmpty()
    val docs = (documentsState as? UiState.Success)?.data.orEmpty()
    val appointments = (appointmentsState as? UiState.Success)?.data.orEmpty()
    val tasks = (tasksState as? UiState.Success)?.data.orEmpty()

    val newEnquiries = leads.count { it.leadStatus == LeadStatuses.NEW }
    val pendingFollowUps = leads.count { it.leadStatus in listOf(LeadStatuses.NEW, LeadStatuses.CONTACTED, LeadStatuses.IN_PROGRESS) }
    val pendingDocs = docs.count { it.status == DocumentStatuses.PENDING || it.status == DocumentStatuses.UNDER_REVIEW }
    val activeApps = apps.count { it.status !in listOf("Completed", "Rejected") }
    val upcomingAppts = appointments.count {
        it.status in listOf(AppointmentStatuses.REQUESTED, AppointmentStatuses.CONFIRMED, AppointmentStatuses.RESCHEDULED)
    }
    val openTasks = tasks.filter { it.status != TaskStatuses.COMPLETED }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        item {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Welcome, ${employeeProfile?.fullName?.ifBlank { displayName } ?: displayName}",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${employeeProfile?.designation ?: "Overseas Education Counsellor"} • Assigned Scope Workspace",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                DashboardMetricCard(
                    title = "Assigned Students",
                    value = "${students.size}",
                    subtitle = "Active caseload",
                    icon = Icons.Filled.Group,
                    onClick = onOpenStudents,
                    modifier = Modifier.weight(1f)
                )
                DashboardMetricCard(
                    title = "New Enquiries",
                    value = "$newEnquiries",
                    subtitle = "$pendingFollowUps pending follow-ups",
                    icon = Icons.Filled.ContactPhone,
                    accentColor = MaterialTheme.colorScheme.secondary,
                    onClick = onOpenLeads,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                DashboardMetricCard(
                    title = "Pending Docs",
                    value = "$pendingDocs",
                    subtitle = "Awaiting verification",
                    icon = Icons.Filled.Description,
                    accentColor = MaterialTheme.colorScheme.tertiary,
                    onClick = onOpenDocuments,
                    modifier = Modifier.weight(1f)
                )
                DashboardMetricCard(
                    title = "Applications",
                    value = "$activeApps",
                    subtitle = "${apps.size} total assigned",
                    icon = Icons.Filled.School,
                    onClick = onOpenApplications,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                DashboardMetricCard(
                    title = "Appointments",
                    value = "$upcomingAppts",
                    subtitle = "Upcoming sessions",
                    icon = Icons.Filled.CalendarMonth,
                    onClick = onOpenAppointments,
                    modifier = Modifier.weight(1f)
                )
                DashboardMetricCard(
                    title = "Tasks Due",
                    value = "${openTasks.size}",
                    subtitle = "${tasks.size} total tasks",
                    icon = Icons.AutoMirrored.Filled.Assignment,
                    accentColor = MaterialTheme.colorScheme.secondary,
                    onClick = onOpenStudents,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Text("Follow-Up Tasks Due", style = MaterialTheme.typography.titleMedium)
        }

        if (openTasks.isEmpty()) {
            item {
                EmptyPortalStateCard(
                    icon = Icons.Filled.TaskAlt,
                    title = "No Pending Follow-Up Tasks",
                    subtitle = "Open any assigned student's workspace to assign or track tasks."
                )
            }
        } else {
            items(openTasks.take(5), key = { it.id }) { task ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(14.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(task.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = "${task.studentName} • Due: ${task.dueDate.ifBlank { "TBD" }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        StatusBadgeChip(task.status)
                    }
                }
            }
        }

        item {
            Text("Recent Notifications", style = MaterialTheme.typography.titleMedium)
        }

        if (notifications.isEmpty()) {
            item {
                EmptyPortalStateCard(
                    icon = Icons.Filled.Notifications,
                    title = "No Staff Alerts",
                    subtitle = "Student assignments and appointment updates appear here."
                )
            }
        } else {
            items(notifications.take(5), key = { it.id }) { notif ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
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
                    }
                }
            }
        }
    }
}
