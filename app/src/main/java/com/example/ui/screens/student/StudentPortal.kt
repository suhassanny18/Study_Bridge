package com.example.ui.screens.student

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.FolderShared
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.FolderShared
import androidx.compose.material.icons.outlined.Route
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.data.StudyBridzAiService
import com.example.data.StudyBridzRepository
import com.example.model.StudentProfile
import com.example.model.TaskStatuses
import com.example.model.UiState
import com.example.ui.screens.CounsellorScreen
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.ProfileConnectScreen
import com.example.ui.screens.RoadmapScreen
import com.example.viewmodel.StudentOperationsViewModel
import com.example.viewmodel.StudyBridzViewModel
import com.google.firebase.firestore.FirebaseFirestore

private enum class StudentPortalTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    DASHBOARD("Home", Icons.Filled.Dashboard, Icons.Outlined.Dashboard, "nav_student_dashboard"),
    COUNSELLOR("Counsellor", Icons.Filled.ChatBubble, Icons.Outlined.ChatBubbleOutline, "nav_counsellor"),
    EXPLORE("Explore", Icons.Filled.Explore, Icons.Outlined.Explore, "nav_explore"),
    ROADMAP("Roadmap", Icons.Filled.Route, Icons.Outlined.Route, "nav_roadmap"),
    WORKSPACE("Hub", Icons.Filled.FolderShared, Icons.Outlined.FolderShared, "nav_student_hub")
}

private enum class StudentHubSection(val label: String, val icon: ImageVector) {
    APPLICATIONS("Applications", Icons.Filled.School),
    DOCUMENTS("Documents", Icons.Filled.Description),
    APPOINTMENTS("Appointments", Icons.Filled.CalendarMonth),
    NOTIFICATIONS("Alerts", Icons.Filled.Notifications),
    PROFILE("Profile & Connect", Icons.Filled.Person)
}

@Composable
fun StudentPortal(
    currentUserId: String,
    displayName: String,
    email: String,
    onSignOut: () -> Unit
) {
    val counsellorVm: StudyBridzViewModel = viewModel(
        key = "student_main_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                StudyBridzViewModel(
                    repository = StudyBridzRepository(db),
                    aiService = StudyBridzAiService(),
                    currentUserId = currentUserId,
                    defaultDisplayName = displayName,
                    defaultEmail = email
                )
            }
        }
    )

    val opsVm: StudentOperationsViewModel = viewModel(
        key = "student_ops_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                StudentOperationsViewModel(
                    repository = OperationsRepository(db),
                    studentId = currentUserId
                )
            }
        }
    )

    val profileState by counsellorVm.profileState.collectAsStateWithLifecycle()
    val messagesState by counsellorVm.messagesState.collectAsStateWithLifecycle()
    val shortlistState by counsellorVm.shortlistState.collectAsStateWithLifecycle()
    val roadmapState by counsellorVm.roadmapState.collectAsStateWithLifecycle()
    val leadsState by counsellorVm.leadsState.collectAsStateWithLifecycle()
    val streamingReply by counsellorVm.streamingReply.collectAsStateWithLifecycle()
    val isSendingChat by counsellorVm.isSendingChat.collectAsStateWithLifecycle()
    val aiRecommendationsState by counsellorVm.aiRecommendationsState.collectAsStateWithLifecycle()
    val budgetReportState by counsellorVm.budgetReportState.collectAsStateWithLifecycle()
    val isGeneratingRoadmap by counsellorVm.isGeneratingRoadmap.collectAsStateWithLifecycle()
    val isSyncingProfile by counsellorVm.isSyncingProfile.collectAsStateWithLifecycle()
    val isSavingProfile by counsellorVm.isSavingProfile.collectAsStateWithLifecycle()
    val isSubmittingLead by counsellorVm.isSubmittingLead.collectAsStateWithLifecycle()
    val mainBanner by counsellorVm.statusBanner.collectAsStateWithLifecycle()
    val lastSubmittedLead by counsellorVm.lastSubmittedLead.collectAsStateWithLifecycle()

    val applicationsState by opsVm.applicationsState.collectAsStateWithLifecycle()
    val documentsState by opsVm.documentsState.collectAsStateWithLifecycle()
    val appointmentsState by opsVm.appointmentsState.collectAsStateWithLifecycle()
    val tasksState by opsVm.tasksState.collectAsStateWithLifecycle()
    val notificationsState by opsVm.notificationsState.collectAsStateWithLifecycle()
    val catalogueCountries by opsVm.catalogueCountries.collectAsStateWithLifecycle()
    val catalogueUniversities by opsVm.catalogueUniversities.collectAsStateWithLifecycle()
    val isUploading by opsVm.isUploading.collectAsStateWithLifecycle()
    val opsBanner by opsVm.statusBanner.collectAsStateWithLifecycle()

    val isOnline = rememberIsOnline()
    var selectedTabIndex by rememberSaveable { mutableIntStateOf(0) }
    var selectedHubIndex by rememberSaveable { mutableIntStateOf(0) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(mainBanner, opsBanner) {
        val msg = opsBanner ?: mainBanner
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            if (opsBanner != null) opsVm.dismissBanner()
            if (mainBanner != null) counsellorVm.dismissBanner()
        }
    }

    if (selectedTabIndex != StudentPortalTab.DASHBOARD.ordinal) {
        BackHandler {
            selectedTabIndex = StudentPortalTab.DASHBOARD.ordinal
        }
    }

    val currentProfile = (profileState as? UiState.Success)?.data ?: StudentProfile(
        userId = currentUserId,
        studentName = displayName,
        email = email
    )
    val currentShortlist = (shortlistState as? UiState.Success)?.data.orEmpty()

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing.exclude(WindowInsets.ime),
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar {
                        StudentPortalTab.entries.forEachIndexed { index, tab ->
                            val selected = selectedTabIndex == index
                            NavigationBarItem(
                                selected = selected,
                                onClick = { selectedTabIndex = index },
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
                    .consumeWindowInsets(innerPadding)
            ) {
                OfflineStatusBanner(isOnline = isOnline)
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                if (useRail) {
                    NavigationRail {
                        StudentPortalTab.entries.forEachIndexed { index, tab ->
                            val selected = selectedTabIndex == index
                            NavigationRailItem(
                                selected = selected,
                                onClick = { selectedTabIndex = index },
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

                when (StudentPortalTab.entries[selectedTabIndex]) {
                    StudentPortalTab.DASHBOARD -> {
                        StudentDashboardScreen(
                            profileState = profileState,
                            roadmapState = roadmapState,
                            shortlistState = shortlistState,
                            applicationsState = applicationsState,
                            documentsState = documentsState,
                            appointmentsState = appointmentsState,
                            tasksState = tasksState,
                            notificationsState = notificationsState,
                            onOpenCounsellor = { selectedTabIndex = StudentPortalTab.COUNSELLOR.ordinal },
                            onOpenProfile = {
                                selectedHubIndex = StudentHubSection.PROFILE.ordinal
                                selectedTabIndex = StudentPortalTab.WORKSPACE.ordinal
                            },
                            onOpenRoadmap = { selectedTabIndex = StudentPortalTab.ROADMAP.ordinal },
                            onOpenApplications = {
                                selectedHubIndex = StudentHubSection.APPLICATIONS.ordinal
                                selectedTabIndex = StudentPortalTab.WORKSPACE.ordinal
                            },
                            onOpenDocuments = {
                                selectedHubIndex = StudentHubSection.DOCUMENTS.ordinal
                                selectedTabIndex = StudentPortalTab.WORKSPACE.ordinal
                            },
                            onOpenAppointments = {
                                selectedHubIndex = StudentHubSection.APPOINTMENTS.ordinal
                                selectedTabIndex = StudentPortalTab.WORKSPACE.ordinal
                            },
                            onOpenNotifications = {
                                selectedHubIndex = StudentHubSection.NOTIFICATIONS.ordinal
                                selectedTabIndex = StudentPortalTab.WORKSPACE.ordinal
                            },
                            onToggleAssignedTask = { task ->
                                opsVm.updateTaskStatus(task.id, TaskStatuses.COMPLETED)
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    StudentPortalTab.COUNSELLOR -> {
                        CounsellorScreen(
                            messagesState = messagesState,
                            profileState = profileState,
                            streamingReply = streamingReply,
                            isSending = isSendingChat,
                            isSyncingProfile = isSyncingProfile,
                            onSendMessage = counsellorVm::sendChatMessage,
                            onSyncProfile = counsellorVm::syncProfileFromConversation,
                            onNewSession = counsellorVm::startNewChatSession,
                            onNavigateToConnect = {
                                selectedHubIndex = StudentHubSection.PROFILE.ordinal
                                selectedTabIndex = StudentPortalTab.WORKSPACE.ordinal
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    StudentPortalTab.EXPLORE -> {
                        ExploreScreen(
                            profileState = profileState,
                            shortlistState = shortlistState,
                            aiRecommendationsState = aiRecommendationsState,
                            budgetReportState = budgetReportState,
                            onGenerateUniversities = counsellorVm::generateUniversityRecommendations,
                            onShortlistUniversity = counsellorVm::shortlistUniversity,
                            onRemoveShortlist = counsellorVm::removeShortlistedUniversity,
                            onGenerateBudgetReport = counsellorVm::generateBudgetAndScholarships,
                            catalogueCountries = catalogueCountries,
                            catalogueUniversities = catalogueUniversities,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    StudentPortalTab.ROADMAP -> {
                        RoadmapScreen(
                            roadmapState = roadmapState,
                            isGeneratingRoadmap = isGeneratingRoadmap,
                            onGeneratePersonalizedRoadmap = counsellorVm::generatePersonalizedRoadmap,
                            onToggleTask = counsellorVm::toggleRoadmapTask,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    StudentPortalTab.WORKSPACE -> {
                        Column(modifier = Modifier.weight(1f).fillMaxSize()) {
                            Surface(
                                tonalElevation = 2.dp,
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState())
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    StudentHubSection.entries.forEachIndexed { idx, section ->
                                        FilterChip(
                                            selected = selectedHubIndex == idx,
                                            onClick = { selectedHubIndex = idx },
                                            label = { Text(section.label) },
                                            leadingIcon = {
                                                Icon(section.icon, null, Modifier.size(16.dp))
                                            }
                                        )
                                    }
                                }
                            }

                            when (StudentHubSection.entries[selectedHubIndex]) {
                                StudentHubSection.APPLICATIONS -> StudentApplicationsScreen(
                                    profile = currentProfile,
                                    shortlist = currentShortlist,
                                    applicationsState = applicationsState,
                                    onCreateApplication = opsVm::createApplication,
                                    modifier = Modifier.weight(1f)
                                )
                                StudentHubSection.DOCUMENTS -> StudentDocumentsScreen(
                                    profile = currentProfile,
                                    documentsState = documentsState,
                                    isUploading = isUploading,
                                    onUploadDocument = { cat, fileName, mime, bytes, replaceId ->
                                        opsVm.uploadDocument(
                                            studentName = currentProfile.studentName,
                                            assignedEmployeeId = currentProfile.assignedEmployeeId,
                                            category = cat,
                                            fileName = fileName,
                                            mimeType = mime,
                                            fileBytes = bytes,
                                            replacingDocId = replaceId
                                        )
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                                StudentHubSection.APPOINTMENTS -> StudentAppointmentsScreen(
                                    profile = currentProfile,
                                    appointmentsState = appointmentsState,
                                    onRequestAppointment = { date, time, topic, notes ->
                                        opsVm.requestAppointment(
                                            studentName = currentProfile.studentName,
                                            assignedEmployeeId = currentProfile.assignedEmployeeId,
                                            employeeName = currentProfile.assignedEmployeeName,
                                            preferredDate = date,
                                            preferredTime = time,
                                            topic = topic,
                                            notes = notes
                                        )
                                    },
                                    onRescheduleOrCancel = opsVm::rescheduleOrCancelAppointment,
                                    modifier = Modifier.weight(1f)
                                )
                                StudentHubSection.NOTIFICATIONS -> StudentNotificationsScreen(
                                    notificationsState = notificationsState,
                                    onMarkRead = opsVm::markNotificationRead,
                                    modifier = Modifier.weight(1f)
                                )
                                StudentHubSection.PROFILE -> ProfileConnectScreen(
                                    profileState = profileState,
                                    leadsState = leadsState,
                                    lastSubmittedLead = lastSubmittedLead,
                                    onSaveProfile = counsellorVm::saveStudentProfile,
                                    onSubmitLead = counsellorVm::submitCounsellingLead,
                                    onSignedOut = onSignOut,
                                    isSavingProfile = isSavingProfile,
                                    isSubmittingLead = isSubmittingLead,
                                    modifier = Modifier.weight(1f)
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
