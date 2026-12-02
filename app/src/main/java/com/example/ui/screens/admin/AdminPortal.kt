package com.example.ui.screens.admin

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
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.outlined.Assignment
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Settings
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
import com.example.viewmodel.AdminViewModel
import com.google.firebase.firestore.FirebaseFirestore

private enum class AdminTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    DASHBOARD("Home", Icons.Filled.Dashboard, Icons.Outlined.Dashboard, "nav_admin_dashboard"),
    PEOPLE("People", Icons.Filled.Group, Icons.Outlined.Group, "nav_admin_people"),
    OPERATIONS("Ops", Icons.AutoMirrored.Filled.Assignment, Icons.AutoMirrored.Outlined.Assignment, "nav_admin_ops"),
    ANALYTICS("Catalogue", Icons.Filled.Analytics, Icons.Outlined.Analytics, "nav_admin_catalogue"),
    SETTINGS("Settings", Icons.Filled.Settings, Icons.Outlined.Settings, "nav_admin_settings")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminPortal(
    currentUserId: String,
    adminEmail: String,
    onSignOut: () -> Unit
) {
    val adminVm: AdminViewModel = viewModel(
        key = "admin_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                AdminViewModel(
                    repository = OperationsRepository(db),
                    adminUid = currentUserId,
                    adminEmail = adminEmail
                )
            }
        }
    )

    val studentsState by adminVm.allStudents.collectAsStateWithLifecycle()
    val employeesState by adminVm.allEmployees.collectAsStateWithLifecycle()
    val leadsState by adminVm.allLeads.collectAsStateWithLifecycle()
    val appsState by adminVm.allApplications.collectAsStateWithLifecycle()
    val docsState by adminVm.allDocuments.collectAsStateWithLifecycle()
    val apptsState by adminVm.allAppointments.collectAsStateWithLifecycle()
    val countries by adminVm.catalogueCountries.collectAsStateWithLifecycle()
    val universities by adminVm.catalogueUniversities.collectAsStateWithLifecycle()
    val settings by adminVm.systemSettings.collectAsStateWithLifecycle()
    val auditLogs by adminVm.auditLogs.collectAsStateWithLifecycle()
    val isBusy by adminVm.isBusy.collectAsStateWithLifecycle()
    val statusBanner by adminVm.statusBanner.collectAsStateWithLifecycle()

    val isOnline = rememberIsOnline()
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var showSignOutConfirm by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(statusBanner) {
        val msg = statusBanner
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            adminVm.dismissBanner()
        }
    }

    if (selectedTab != AdminTab.DASHBOARD.ordinal) {
        BackHandler { selectedTab = AdminTab.DASHBOARD.ordinal }
    }

    val studentsList = (studentsState as? UiState.Success)?.data.orEmpty()
    val employeesList = (employeesState as? UiState.Success)?.data.orEmpty()
    val leadsList = (leadsState as? UiState.Success)?.data.orEmpty()
    val appsList = (appsState as? UiState.Success)?.data.orEmpty()
    val docsList = (docsState as? UiState.Success)?.data.orEmpty()
    val apptsList = (apptsState as? UiState.Success)?.data.orEmpty()

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = { Text("Study Bridz • Admin Console") },
                    actions = {
                        IconButton(onClick = { showSignOutConfirm = true }, modifier = Modifier.testTag("admin_sign_out_button")) {
                            Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "Sign out")
                        }
                    }
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar {
                        AdminTab.entries.forEachIndexed { idx, tab ->
                            val selected = selectedTab == idx
                            NavigationBarItem(
                                selected = selected,
                                onClick = { selectedTab = idx },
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
                        AdminTab.entries.forEachIndexed { idx, tab ->
                            val selected = selectedTab == idx
                            NavigationRailItem(
                                selected = selected,
                                onClick = { selectedTab = idx },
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

                when (AdminTab.entries[selectedTab]) {
                    AdminTab.DASHBOARD -> AdminDashboardScreen(
                        adminEmail = adminEmail,
                        studentsState = studentsState,
                        employeesState = employeesState,
                        leadsState = leadsState,
                        applicationsState = appsState,
                        documentsState = docsState,
                        appointmentsState = apptsState,
                        onOpenPeople = { selectedTab = AdminTab.PEOPLE.ordinal },
                        onOpenOperations = { selectedTab = AdminTab.OPERATIONS.ordinal },
                        onOpenAnalytics = { selectedTab = AdminTab.ANALYTICS.ordinal },
                        modifier = Modifier.weight(1f)
                    )

                    AdminTab.PEOPLE -> AdminPeopleScreen(
                        studentsState = studentsState,
                        employeesState = employeesState,
                        isBusy = isBusy,
                        onCreateEmployee = adminVm::createEmployee,
                        onUpdateEmployeeProfile = adminVm::updateEmployeeProfile,
                        onUpdateAccountStatus = adminVm::updateUserAccountStatus,
                        onAssignStudent = adminVm::assignStudentToEmployee,
                        modifier = Modifier.weight(1f)
                    )

                    AdminTab.OPERATIONS -> AdminOperationsScreen(
                        employees = employeesList,
                        leadsState = leadsState,
                        applicationsState = appsState,
                        documentsState = docsState,
                        appointmentsState = apptsState,
                        onAssignLead = adminVm::assignLeadToEmployee,
                        onUpdateApplicationStatus = adminVm::updateApplicationStatus,
                        onReviewDocument = adminVm::reviewDocument,
                        onAssignAppointment = adminVm::assignAppointmentToEmployee,
                        modifier = Modifier.weight(1f)
                    )

                    AdminTab.ANALYTICS -> AdminCatalogueAndAnalyticsScreen(
                        countries = countries,
                        universities = universities,
                        students = studentsList,
                        employees = employeesList,
                        leads = leadsList,
                        applications = appsList,
                        documents = docsList,
                        appointments = apptsList,
                        onSaveCountry = adminVm::saveCatalogueCountry,
                        onSaveUniversity = adminVm::saveCatalogueUniversity,
                        onBuildCsv = adminVm::buildOrgReportCsv,
                        modifier = Modifier.weight(1f)
                    )

                    AdminTab.SETTINGS -> AdminGovernanceScreen(
                        settings = settings,
                        auditLogs = auditLogs,
                        onSaveSettings = adminVm::saveSystemSettings,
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
            text = { Text("Are you sure you want to sign out of the Admin Console?") },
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
