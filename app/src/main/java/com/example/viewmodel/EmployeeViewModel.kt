package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.OperationsRepository
import com.example.model.AppNotification
import com.example.model.CounsellingAppointment
import com.example.model.EmployeeProfile
import com.example.model.FollowUpTask
import com.example.model.InternalCounsellingNote
import com.example.model.ManagedLead
import com.example.model.RoadmapStageEntity
import com.example.model.SavedUniversity
import com.example.model.StudentDocument
import com.example.model.StudentProfile
import com.example.model.UiState
import com.example.model.UniversityApplication
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "EmployeeVM"
private const val STOP_TIMEOUT_MS = 5000L

@OptIn(ExperimentalCoroutinesApi::class)
class EmployeeViewModel(
    private val repository: OperationsRepository,
    private val employeeId: String,
    private val defaultDisplayName: String
) : ViewModel() {

    val employeeProfile: StateFlow<EmployeeProfile?> =
        repository.observeEmployeeProfile(employeeId)
            .catch { emit(null) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    val assignedStudents: StateFlow<UiState<List<StudentProfile>>> =
        repository.observeAssignedStudents(employeeId)
            .map<List<StudentProfile>, UiState<List<StudentProfile>>> { UiState.Success(it) }
            .unwrapErrors("Failed to load assigned students")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val assignedLeads: StateFlow<UiState<List<ManagedLead>>> =
        repository.observeAssignedLeads(employeeId)
            .map<List<ManagedLead>, UiState<List<ManagedLead>>> { UiState.Success(it) }
            .unwrapErrors("Failed to load assigned leads")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val assignedApplications: StateFlow<UiState<List<UniversityApplication>>> =
        repository.observeAssignedApplications(employeeId)
            .map<List<UniversityApplication>, UiState<List<UniversityApplication>>> { UiState.Success(it) }
            .unwrapErrors("Failed to load assigned applications")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val assignedDocuments: StateFlow<UiState<List<StudentDocument>>> =
        repository.observeAssignedDocuments(employeeId)
            .map<List<StudentDocument>, UiState<List<StudentDocument>>> { UiState.Success(it) }
            .unwrapErrors("Failed to load assigned documents")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val assignedAppointments: StateFlow<UiState<List<CounsellingAppointment>>> =
        repository.observeAssignedAppointments(employeeId)
            .map<List<CounsellingAppointment>, UiState<List<CounsellingAppointment>>> { UiState.Success(it) }
            .unwrapErrors("Failed to load assigned appointments")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val assignedTasks: StateFlow<UiState<List<FollowUpTask>>> =
        repository.observeAssignedTasks(employeeId)
            .map<List<FollowUpTask>, UiState<List<FollowUpTask>>> { UiState.Success(it) }
            .unwrapErrors("Failed to load tasks")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val notificationsState: StateFlow<List<AppNotification>> =
        repository.observeNotifications(employeeId)
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    private val _selectedStudentId = MutableStateFlow<String?>(null)
    val selectedStudentId: StateFlow<String?> = _selectedStudentId.asStateFlow()

    val selectedStudentNotes: StateFlow<List<InternalCounsellingNote>> =
        _selectedStudentId.flatMapLatest { sid ->
            if (sid.isNullOrBlank()) flowOf(emptyList())
            else repository.observeStudentInternalNotes(sid).catch { emit(emptyList()) }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val selectedStudentShortlist: StateFlow<List<SavedUniversity>> =
        _selectedStudentId.flatMapLatest { sid ->
            if (sid.isNullOrBlank()) flowOf(emptyList())
            else repository.observeStudentShortlistForCounsellor(sid).catch { emit(emptyList()) }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val selectedStudentRoadmap: StateFlow<List<RoadmapStageEntity>> =
        _selectedStudentId.flatMapLatest { sid ->
            if (sid.isNullOrBlank()) flowOf(emptyList())
            else repository.observeStudentRoadmapForCounsellor(sid).catch { emit(emptyList()) }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    fun dismissBanner() {
        _statusBanner.value = null
    }

    fun selectStudentForWorkspace(studentId: String?) {
        _selectedStudentId.value = studentId
    }

    private fun employeeName(): String =
        employeeProfile.value?.fullName?.takeIf { it.isNotBlank() } ?: defaultDisplayName

    fun addInternalNote(
        studentId: String,
        noteType: String,
        content: String,
        outcome: String,
        suggestedUniversities: String,
        nextFollowUpDate: String
    ) {
        viewModelScope.launch {
            repository.addInternalCounsellingNote(
                studentId = studentId,
                authorId = employeeId,
                authorName = employeeName(),
                noteType = noteType,
                content = content,
                outcome = outcome,
                suggestedUniversities = suggestedUniversities,
                nextFollowUpDate = nextFollowUpDate
            ).onSuccess {
                _statusBanner.value = "Internal employee note saved (hidden from student)."
            }.onFailure {
                _statusBanner.value = it.localizedMessage ?: "Failed to save internal note."
            }
        }
    }

    fun updateSharedCounsellingSummary(
        studentId: String,
        counsellingStage: String,
        sharedSummary: String
    ) {
        viewModelScope.launch {
            repository.updateStudentSharedCounsellingSummary(studentId, counsellingStage, sharedSummary)
                .onSuccess {
                    _statusBanner.value = "Student-visible counselling summary updated."
                }.onFailure {
                    _statusBanner.value = it.localizedMessage ?: "Failed to update shared summary."
                }
        }
    }

    fun updateLead(
        lead: ManagedLead,
        newStatus: String,
        remarks: String,
        nextFollowUpDate: String,
        contactLogEntry: String
    ) {
        viewModelScope.launch {
            repository.updateLeadByEmployee(
                leadId = lead.id,
                leadStatus = newStatus,
                remarks = remarks,
                nextFollowUpDate = nextFollowUpDate,
                newContactEntry = contactLogEntry,
                existingHistory = lead.contactHistory
            ).onSuccess {
                _statusBanner.value = "Lead updated to $newStatus."
            }.onFailure {
                _statusBanner.value = it.localizedMessage ?: "Failed to update lead."
            }
        }
    }

    fun createApplication(
        studentId: String,
        studentName: String,
        universityName: String,
        courseName: String,
        country: String,
        intake: String,
        deadline: String,
        requiredDocs: String,
        remarks: String
    ) {
        viewModelScope.launch {
            repository.createApplicationByEmployeeOrAdmin(
                UniversityApplication(
                    studentId = studentId,
                    studentName = studentName,
                    assignedEmployeeId = employeeId,
                    universityName = universityName,
                    courseName = courseName,
                    country = country,
                    intake = intake,
                    deadline = deadline,
                    requiredDocuments = requiredDocs,
                    counsellorRemarks = remarks,
                    status = "Preparing"
                )
            ).onSuccess {
                _statusBanner.value = "Application added for $studentName."
            }.onFailure {
                _statusBanner.value = it.localizedMessage ?: "Failed to create application."
            }
        }
    }

    fun updateApplicationStatus(
        app: UniversityApplication,
        newStatus: String,
        remarks: String,
        offerDetails: String
    ) {
        viewModelScope.launch {
            repository.updateApplicationStatus(
                applicationId = app.id,
                studentId = app.studentId,
                universityName = app.universityName,
                status = newStatus,
                remarks = remarks,
                offerDetails = offerDetails
            ).onSuccess {
                _statusBanner.value = "${app.universityName} updated to $newStatus."
            }.onFailure {
                _statusBanner.value = it.localizedMessage ?: "Failed to update application."
            }
        }
    }

    fun reviewDocument(
        doc: StudentDocument,
        newStatus: String,
        rejectionReason: String
    ) {
        viewModelScope.launch {
            repository.reviewStudentDocument(
                docId = doc.id,
                studentId = doc.studentId,
                category = doc.category,
                newStatus = newStatus,
                rejectionReason = rejectionReason,
                reviewerUid = employeeId,
                reviewerName = employeeName()
            ).onSuccess {
                _statusBanner.value = "Document ${doc.category} marked as $newStatus."
            }.onFailure {
                _statusBanner.value = it.localizedMessage ?: "Failed to review document."
            }
        }
    }

    fun createTask(
        studentId: String,
        studentName: String,
        title: String,
        description: String,
        dueDate: String
    ) {
        viewModelScope.launch {
            repository.createFollowUpTask(
                studentId = studentId,
                studentName = studentName,
                employeeId = employeeId,
                employeeName = employeeName(),
                title = title,
                description = description,
                dueDate = dueDate
            ).onSuccess {
                _statusBanner.value = "Task assigned to $studentName."
            }.onFailure {
                _statusBanner.value = it.localizedMessage ?: "Failed to assign task."
            }
        }
    }

    fun updateTask(taskId: String, status: String, outcomeNotes: String) {
        viewModelScope.launch {
            repository.updateTaskByEmployee(taskId, status, outcomeNotes)
                .onSuccess { _statusBanner.value = "Task updated to $status." }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to update task." }
        }
    }

    fun updateAppointment(
        appointment: CounsellingAppointment,
        status: String,
        date: String,
        time: String,
        followUpNotes: String
    ) {
        viewModelScope.launch {
            repository.updateAppointmentByStaff(
                appointmentId = appointment.id,
                studentId = appointment.studentId,
                status = status,
                date = date,
                time = time,
                followUpNotes = followUpNotes
            ).onSuccess {
                _statusBanner.value = "Appointment $status."
            }.onFailure {
                _statusBanner.value = it.localizedMessage ?: "Failed to update appointment."
            }
        }
    }

    private fun <T> Flow<UiState<T>>.unwrapErrors(fallbackMsg: String): Flow<UiState<T>> =
        catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            Log.w(TAG, fallbackMsg, root)
            emit(UiState.Error(root.localizedMessage ?: fallbackMsg))
        }
}
