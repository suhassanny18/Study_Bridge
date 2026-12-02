package com.example.ui.screens.admin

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ContactPhone
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.model.AccountStatuses
import com.example.model.AppointmentStatuses
import com.example.model.CounsellingAppointment
import com.example.model.DocumentStatuses
import com.example.model.EmployeeProfile
import com.example.model.LeadStatuses
import com.example.model.ManagedLead
import com.example.model.StudentDocument
import com.example.model.StudentProfile
import com.example.model.UiState
import com.example.model.UniversityApplication
import com.example.ui.components.DashboardMetricCard
import com.example.ui.components.DistributionBarCard

@Composable
fun AdminDashboardScreen(
    adminEmail: String,
    studentsState: UiState<List<StudentProfile>>,
    employeesState: UiState<List<EmployeeProfile>>,
    leadsState: UiState<List<ManagedLead>>,
    applicationsState: UiState<List<UniversityApplication>>,
    documentsState: UiState<List<StudentDocument>>,
    appointmentsState: UiState<List<CounsellingAppointment>>,
    onOpenPeople: () -> Unit,
    onOpenOperations: () -> Unit,
    onOpenAnalytics: () -> Unit,
    modifier: Modifier = Modifier
) {
    val students = (studentsState as? UiState.Success)?.data.orEmpty()
    val employees = (employeesState as? UiState.Success)?.data.orEmpty()
    val leads = (leadsState as? UiState.Success)?.data.orEmpty()
    val apps = (applicationsState as? UiState.Success)?.data.orEmpty()
    val docs = (documentsState as? UiState.Success)?.data.orEmpty()
    val appointments = (appointmentsState as? UiState.Success)?.data.orEmpty()

    val activeStudents = students.count { it.accountStatus == AccountStatuses.ACTIVE }
    val activeEmployees = employees.count { it.status == AccountStatuses.ACTIVE }
    val newLeads = leads.count { it.leadStatus == LeadStatuses.NEW }
    val convertedLeads = leads.count { it.leadStatus == LeadStatuses.CONVERTED }
    val inProgressApps = apps.count { it.status !in listOf("Completed", "Rejected") }
    val offersReceived = apps.count { it.status in listOf("Offer Received", "Conditional Offer", "Accepted") }
    val pendingDocs = docs.count { it.status == DocumentStatuses.PENDING || it.status == DocumentStatuses.UNDER_REVIEW }
    val upcomingAppts = appointments.count {
        it.status in listOf(AppointmentStatuses.REQUESTED, AppointmentStatuses.CONFIRMED, AppointmentStatuses.RESCHEDULED)
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        item {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Study Bridz Executive Console",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Signed in as Admin ($adminEmail) • Live Firestore Operations",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                DashboardMetricCard(
                    title = "Students",
                    value = "${students.size}",
                    subtitle = "$activeStudents active accounts",
                    icon = Icons.Filled.Group,
                    onClick = onOpenPeople,
                    modifier = Modifier.weight(1f)
                )
                DashboardMetricCard(
                    title = "Employees",
                    value = "${employees.size}",
                    subtitle = "$activeEmployees active counsellors",
                    icon = Icons.Filled.Badge,
                    accentColor = MaterialTheme.colorScheme.secondary,
                    onClick = onOpenPeople,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                DashboardMetricCard(
                    title = "New Leads",
                    value = "$newLeads",
                    subtitle = "$convertedLeads converted / ${leads.size} total",
                    icon = Icons.Filled.ContactPhone,
                    onClick = onOpenOperations,
                    modifier = Modifier.weight(1f)
                )
                DashboardMetricCard(
                    title = "Applications",
                    value = "$inProgressApps",
                    subtitle = "${apps.size} total applications",
                    icon = Icons.Filled.School,
                    accentColor = MaterialTheme.colorScheme.secondary,
                    onClick = onOpenOperations,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                DashboardMetricCard(
                    title = "Offers Received",
                    value = "$offersReceived",
                    subtitle = "Admissions progress",
                    icon = Icons.Filled.EmojiEvents,
                    accentColor = MaterialTheme.colorScheme.tertiary,
                    onClick = onOpenAnalytics,
                    modifier = Modifier.weight(1f)
                )
                DashboardMetricCard(
                    title = "Pending Docs",
                    value = "$pendingDocs",
                    subtitle = "${docs.size} uploaded total",
                    icon = Icons.Filled.Description,
                    onClick = onOpenOperations,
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
                    onClick = onOpenOperations,
                    modifier = Modifier.weight(1f)
                )
                DashboardMetricCard(
                    title = "Unassigned Leads",
                    value = "${leads.count { it.assignedEmployeeId.isBlank() }}",
                    subtitle = "Need counsellor routing",
                    icon = Icons.AutoMirrored.Filled.TrendingUp,
                    accentColor = MaterialTheme.colorScheme.error,
                    onClick = onOpenOperations,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            DistributionBarCard(
                title = "Lead Pipeline Breakdown",
                entries = leads.groupBy { it.leadStatus }.map { it.key to it.value.size }.sortedByDescending { it.second }
            )
        }

        item {
            DistributionBarCard(
                title = "Application Status Breakdown",
                entries = apps.groupBy { it.status }.map { it.key to it.value.size }.sortedByDescending { it.second }
            )
        }
    }
}
