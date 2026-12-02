package com.example.ui.screens.employee

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.ContactPhone
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.FolderShared
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.ContactPhone
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.FolderShared
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.core.OfflineStatusBanner
import com.example.core.rememberIsOnline
import com.example.data.OperationsRepository
import com.example.model.UiState
import com.example.viewmodel.EmployeeViewModel
import com.google.firebase.firestore.FirebaseFirestore

private enum class EmployeeTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    DASHBOARD("Home", Icons.Filled.Dashboard, Icons.Outlined.Dashboard, "nav_employee_dashboard"),
    STUDENTS("Students", Icons.Filled.Group, Icons.Outlined.Group, "nav_employee_students"),
    LEADS("Leads", Icons.Filled.ContactPhone, Icons.Outlined.ContactPhone, "nav_employee_leads"),
    OPERATIONS("Work", Icons.Filled.FolderShared, Icons.Outlined.FolderShared, "nav_employee_work"),
    REPORTS("Reports", Icons.Filled.Analytics, Icons.Outlined.Analytics, "nav_employee_reports")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EmployeePortal(
    currentUserId: String,
    displayName: String,
    onSignOut: () -> Unit
) {
    val employeeVm: EmployeeViewModel = viewModel(
        key = "employee_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                EmployeeViewModel(
                    repository = OperationsRepository(db),
                    employeeId = currentUserId,
                    defaultDisplayName = displayName
                )
            }
        }
    )

    val employeeProfile by employeeVm.employeeProfile.collectAsStateWithLifecycle()
    val assignedStudents by employeeVm.assignedStudents.collectAsStateWithLifecycle()
    val assignedLeads by employeeVm.assignedLeads.collectAsStateWithLifecycle()
    val assignedApps by employeeVm.assignedApplications.collectAsStateWithLifecycle()
    val assignedDocs by employeeVm.assignedDocuments.collectAsStateWithLifecycle()
    val assignedAppts by employeeVm.assignedAppointments.collectAsStateWithLifecycle()
    val assignedTasks by employeeVm.assignedTasks.collectAsStateWithLifecycle()
    val notifications by employeeVm.notificationsState.collectAsStateWithLifecycle()

    val selectedStudentId by employeeVm.selectedStudentId.collectAsStateWithLifecycle()
    val selectedNotes by employeeVm.selectedStudentNotes.collectAsStateWithLifecycle()
    val selectedShortlist by employeeVm.selectedStudentShortlist.collectAsStateWithLifecycle()
    val selectedRoadmap by employeeVm.selectedStudentRoadmap.collectAsStateWithLifecycle()
    val statusBanner by employeeVm.statusBanner.collectAsStateWithLifecycle()

    val isOnline = rememberIsOnline()
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var workInitialSection by rememberSaveable { mutableIntStateOf(0) }
    var showSignOutConfirm by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(statusBanner) {
        val msg = statusBanner
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            employeeVm.dismissBanner()
        }
    }

    if (selectedTab != EmployeeTab.DASHBOARD.ordinal && selectedStudentId == null) {
        BackHandler { selectedTab = EmployeeTab.DASHBOARD.ordinal }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = { Text("Study Bridz • Employee Portal") },
                    actions = {
                        IconButton(onClick = { showSignOutConfirm = true }, modifier = Modifier.testTag("employee_sign_out_button")) {
                            Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "Sign out")
                        }
                    }
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar {
                        EmployeeTab.entries.forEachIndexed { index, tab ->
                            val selected = selectedTab == index
                            NavigationBarItem(
                                selected = selected,
                                onClick = { selectedTab = index },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                OfflineStatusBanner(isOnline = isOnline)
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                if (useRail) {
                    NavigationRail {
                        EmployeeTab.entries.forEachIndexed { index, tab ->
                            val selected = selectedTab == index
                            NavigationRailItem(
                                selected = selected,
                                onClick = { selectedTab = index },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                when (EmployeeTab.entries[selectedTab]) {
                    EmployeeTab.DASHBOARD -> EmployeeDashboardScreen(
                        employeeProfile = employeeProfile,
                        displayName = displayName,
                        studentsState = assignedStudents,
                        leadsState = assignedLeads,
                        applicationsState = assignedApps,
                        documentsState = assignedDocs,
                        appointmentsState = assignedAppts,
                        tasksState = assignedTasks,
                        notifications = notifications,
                        onOpenStudents = { selectedTab = EmployeeTab.STUDENTS.ordinal },
                        onOpenLeads = { selectedTab = EmployeeTab.LEADS.ordinal },
                        onOpenApplications = {
                            workInitialSection = 0
                            selectedTab = EmployeeTab.OPERATIONS.ordinal
                        },
                        onOpenDocuments = {
                            workInitialSection = 1
                            selectedTab = EmployeeTab.OPERATIONS.ordinal
                        },
                        onOpenAppointments = {
                            workInitialSection = 2
                            selectedTab = EmployeeTab.OPERATIONS.ordinal
                        },
                        modifier = Modifier.weight(1f)
                    )

                    EmployeeTab.STUDENTS -> EmployeeStudentsScreen(
                        studentsState = assignedStudents,
                        selectedStudentId = selectedStudentId,
                        selectedStudentNotes = selectedNotes,
                        selectedStudentShortlist = selectedShortlist,
                        selectedStudentRoadmap = selectedRoadmap,
                        assignedTasks = (assignedTasks as? UiState.Success)?.data.orEmpty(),
                        onSelectStudent = employeeVm::selectStudentForWorkspace,
                        onAddInternalNote = employeeVm::addInternalNote,
                        onUpdateSharedSummary = employeeVm::updateSharedCounsellingSummary,
                        onCreateTask = employeeVm::createTask,
                        onUpdateTask = employeeVm::updateTask,
                        modifier = Modifier.weight(1f)
                    )

                    EmployeeTab.LEADS -> EmployeeLeadsScreen(
                        leadsState = assignedLeads,
                        onUpdateLead = employeeVm::updateLead,
                        modifier = Modifier.weight(1f)
                    )

                    EmployeeTab.OPERATIONS -> EmployeeOperationsHubScreen(
                        assignedStudents = (assignedStudents as? UiState.Success)?.data.orEmpty(),
                        applicationsState = assignedApps,
                        documentsState = assignedDocs,
                        appointmentsState = assignedAppts,
                        initialSection = workInitialSection,
                        onCreateApplication = employeeVm::createApplication,
                        onUpdateApplication = employeeVm::updateApplicationStatus,
                        onReviewDocument = employeeVm::reviewDocument,
                        onUpdateAppointment = employeeVm::updateAppointment,
                        modifier = Modifier.weight(1f)
                    )

                    EmployeeTab.REPORTS -> EmployeeReportsScreen(
                        students = (assignedStudents as? UiState.Success)?.data.orEmpty(),
                        leads = (assignedLeads as? UiState.Success)?.data.orEmpty(),
                        applications = (assignedApps as? UiState.Success)?.data.orEmpty(),
                        documents = (assignedDocs as? UiState.Success)?.data.orEmpty(),
                        appointments = (assignedAppts as? UiState.Success)?.data.orEmpty(),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            }
        }
    }

    if (showSignOutConfirm) {
        AlertDialog(
            onDismissRequest = { showSignOutConfirm = false },
            title = { Text("Sign Out?") },
            text = { Text("Are you sure you want to sign out of the Employee Portal?") },
            confirmButton = {
                Button(
                    onClick = {
                        showSignOutConfirm = false
                        onSignOut()
                    }
                ) { Text("Sign Out") }
            },
            dismissButton = {
                TextButton(onClick = { showSignOutConfirm = false }) { Text("Cancel") }
            }
        )
    }
}
