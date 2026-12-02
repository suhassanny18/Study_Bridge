package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.OperationsRepository
import com.example.model.AppNotification
import com.example.model.CatalogueCountryItem
import com.example.model.CatalogueUniversityItem
import com.example.model.CounsellingAppointment
import com.example.model.FollowUpTask
import com.example.model.StudentDocument
import com.example.model.UiState
import com.example.model.UniversityApplication
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "StudentOpsVM"
private const val STOP_TIMEOUT_MS = 5000L

class StudentOperationsViewModel(
    private val repository: OperationsRepository,
    private val studentId: String
) : ViewModel() {

    val applicationsState: StateFlow<UiState<List<UniversityApplication>>> =
        repository.observeStudentApplications(studentId)
            .map<List<UniversityApplication>, UiState<List<UniversityApplication>>> { UiState.Success(it) }
            .unwrapErrors("Failed to load applications")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val documentsState: StateFlow<UiState<List<StudentDocument>>> =
        repository.observeStudentDocuments(studentId)
            .map<List<StudentDocument>, UiState<List<StudentDocument>>> { UiState.Success(it) }
            .unwrapErrors("Failed to load documents")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val appointmentsState: StateFlow<UiState<List<CounsellingAppointment>>> =
        repository.observeStudentAppointments(studentId)
            .map<List<CounsellingAppointment>, UiState<List<CounsellingAppointment>>> { UiState.Success(it) }
            .unwrapErrors("Failed to load appointments")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val tasksState: StateFlow<UiState<List<FollowUpTask>>> =
        repository.observeStudentTasks(studentId)
            .map<List<FollowUpTask>, UiState<List<FollowUpTask>>> { UiState.Success(it) }
            .unwrapErrors("Failed to load assigned tasks")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val notificationsState: StateFlow<UiState<List<AppNotification>>> =
        repository.observeNotifications(studentId)
            .map<List<AppNotification>, UiState<List<AppNotification>>> { UiState.Success(it) }
            .unwrapErrors("Failed to load notifications")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val catalogueCountries: StateFlow<List<CatalogueCountryItem>> =
        repository.observeCatalogueCountries()
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val catalogueUniversities: StateFlow<List<CatalogueUniversityItem>> =
        repository.observeCatalogueUniversities()
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    private val _isUploading = MutableStateFlow(false)
    val isUploading: StateFlow<Boolean> = _isUploading.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    fun dismissBanner() {
        _statusBanner.value = null
    }

    fun createApplication(app: UniversityApplication) {
        viewModelScope.launch {
            repository.createStudentApplication(app)
                .onSuccess { _statusBanner.value = "Application tracker added for ${app.universityName}." }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to add application." }
        }
    }

    fun uploadDocument(
        studentName: String,
        assignedEmployeeId: String,
        category: String,
        fileName: String,
        mimeType: String,
        fileBytes: ByteArray,
        replacingDocId: String? = null
    ) {
        viewModelScope.launch {
            _isUploading.value = true
            repository.uploadStudentDocument(
                studentId = studentId,
                studentName = studentName,
                assignedEmployeeId = assignedEmployeeId,
                category = category,
                fileName = fileName,
                mimeType = mimeType,
                fileBytes = fileBytes,
                replacingDocId = replacingDocId
            ).onSuccess {
                _statusBanner.value = if (replacingDocId == null) {
                    "$category uploaded ($fileName). Status: Pending review."
                } else {
                    "Replacement uploaded for $category. Status reset to Pending."
                }
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage
                    ?: "Upload failed. Ensure Firebase Storage is initialized in Firebase Console."
            }
            _isUploading.value = false
        }
    }

    fun requestAppointment(
        studentName: String,
        assignedEmployeeId: String,
        employeeName: String,
        preferredDate: String,
        preferredTime: String,
        topic: String,
        notes: String
    ) {
        viewModelScope.launch {
            repository.requestAppointment(
                studentId = studentId,
                studentName = studentName,
                assignedEmployeeId = assignedEmployeeId,
                employeeName = employeeName,
                preferredDate = preferredDate,
                preferredTime = preferredTime,
                topic = topic,
                notes = notes
            ).onSuccess {
                _statusBanner.value = "Appointment requested for $preferredDate at $preferredTime."
            }.onFailure {
                _statusBanner.value = it.localizedMessage ?: "Failed to request appointment."
            }
        }
    }

    fun rescheduleOrCancelAppointment(
        appointmentId: String,
        newStatus: String,
        newDate: String,
        newTime: String,
        notes: String
    ) {
        viewModelScope.launch {
            repository.studentRescheduleOrCancelAppointment(appointmentId, newStatus, newDate, newTime, notes)
                .onSuccess { _statusBanner.value = "Appointment $newStatus." }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to update appointment." }
        }
    }

    fun updateTaskStatus(taskId: String, newStatus: String) {
        viewModelScope.launch {
            repository.studentUpdateTaskStatus(taskId, newStatus)
                .onSuccess { _statusBanner.value = "Task marked $newStatus." }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to update task." }
        }
    }

    fun markNotificationRead(notificationId: String) {
        viewModelScope.launch {
            repository.markNotificationRead(notificationId)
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
