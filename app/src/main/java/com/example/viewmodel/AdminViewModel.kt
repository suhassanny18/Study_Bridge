package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.OperationsRepository
import com.example.model.AuditLogEntry
import com.example.model.CatalogueCountryItem
import com.example.model.CatalogueUniversityItem
import com.example.model.CounsellingAppointment
import com.example.model.EmployeeProfile
import com.example.model.ManagedLead
import com.example.model.StudentDocument
import com.example.model.StudentProfile
import com.example.model.SystemSettingsData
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

private const val TAG = "AdminVM"
private const val STOP_TIMEOUT_MS = 5000L

class AdminViewModel(
    private val repository: OperationsRepository,
    private val adminUid: String,
    private val adminEmail: String
) : ViewModel() {

    val allStudents: StateFlow<UiState<List<StudentProfile>>> =
        repository.observeAllStudents()
            .map<List<StudentProfile>, UiState<List<StudentProfile>>> { UiState.Success(it) }
            .unwrapErrors("Failed to load students")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val allEmployees: StateFlow<UiState<List<EmployeeProfile>>> =
        repository.observeAllEmployees()
            .map<List<EmployeeProfile>, UiState<List<EmployeeProfile>>> { UiState.Success(it) }
            .unwrapErrors("Failed to load employees")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val allLeads: StateFlow<UiState<List<ManagedLead>>> =
        repository.observeAllLeads()
            .map<List<ManagedLead>, UiState<List<ManagedLead>>> { UiState.Success(it) }
            .unwrapErrors("Failed to load leads")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val allApplications: StateFlow<UiState<List<UniversityApplication>>> =
        repository.observeAllApplications()
            .map<List<UniversityApplication>, UiState<List<UniversityApplication>>> { UiState.Success(it) }
            .unwrapErrors("Failed to load applications")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val allDocuments: StateFlow<UiState<List<StudentDocument>>> =
        repository.observeAllDocuments()
            .map<List<StudentDocument>, UiState<List<StudentDocument>>> { UiState.Success(it) }
            .unwrapErrors("Failed to load documents")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val allAppointments: StateFlow<UiState<List<CounsellingAppointment>>> =
        repository.observeAllAppointments()
            .map<List<CounsellingAppointment>, UiState<List<CounsellingAppointment>>> { UiState.Success(it) }
            .unwrapErrors("Failed to load appointments")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val catalogueCountries: StateFlow<List<CatalogueCountryItem>> =
        repository.observeCatalogueCountries()
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val catalogueUniversities: StateFlow<List<CatalogueUniversityItem>> =
        repository.observeCatalogueUniversities()
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val systemSettings: StateFlow<SystemSettingsData> =
        repository.observeSystemSettings()
            .catch { emit(SystemSettingsData()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), SystemSettingsData())

    val auditLogs: StateFlow<List<AuditLogEntry>> =
        repository.observeAuditLogs()
            .catch { emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    fun dismissBanner() {
        _statusBanner.value = null
    }

    fun createEmployee(
        fullName: String,
        email: String,
        password: String,
        phone: String,
        designation: String
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.createEmployeeViaCloudFunction(fullName, email, password, phone, designation)
                .onSuccess {
                    _statusBanner.value = "Employee $fullName created with verified employee claim."
                }
                .onFailure { err ->
                    _statusBanner.value = err.localizedMessage ?: "Failed to create employee."
                }
            _isBusy.value = false
        }
    }

    fun updateUserAccountStatus(targetUid: String, targetRole: String, newStatus: String) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.updateAccountStatusViaCloudFunction(targetUid, targetRole, newStatus)
                .onSuccess {
                    _statusBanner.value = "Account status updated to $newStatus."
                }
                .onFailure { err ->
                    _statusBanner.value = err.localizedMessage ?: "Failed to update account status."
                }
            _isBusy.value = false
        }
    }

    fun updateEmployeeProfile(employeeId: String, fullName: String, phone: String, designation: String) {
        viewModelScope.launch {
            repository.updateEmployeeProfileByAdmin(employeeId, fullName, phone, designation)
                .onSuccess { _statusBanner.value = "Employee profile updated." }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to update employee." }
        }
    }

    fun assignStudentToEmployee(student: StudentProfile, employee: EmployeeProfile) {
        viewModelScope.launch {
            repository.assignStudentToEmployee(
                adminUid = adminUid,
                adminEmail = adminEmail,
                studentId = student.userId.ifBlank { student.id },
                studentName = student.studentName,
                employeeId = employee.employeeId.ifBlank { employee.id },
                employeeName = employee.fullName
            ).onSuccess {
                _statusBanner.value = "Assigned ${student.studentName} to ${employee.fullName}."
            }.onFailure {
                _statusBanner.value = it.localizedMessage ?: "Failed to assign student."
            }
        }
    }

    fun assignLeadToEmployee(lead: ManagedLead, employee: EmployeeProfile) {
        viewModelScope.launch {
            repository.assignLeadToEmployee(
                adminUid = adminUid,
                adminEmail = adminEmail,
                leadId = lead.id,
                studentName = lead.studentName,
                employeeId = employee.employeeId.ifBlank { employee.id },
                employeeName = employee.fullName
            ).onSuccess {
                _statusBanner.value = "Lead for ${lead.studentName} assigned to ${employee.fullName}."
            }.onFailure {
                _statusBanner.value = it.localizedMessage ?: "Failed to assign lead."
            }
        }
    }

    fun assignAppointmentToEmployee(
        appointment: CounsellingAppointment,
        employee: EmployeeProfile,
        status: String
    ) {
        viewModelScope.launch {
            repository.assignAppointmentToEmployee(
                adminUid = adminUid,
                adminEmail = adminEmail,
                appointmentId = appointment.id,
                employeeId = employee.employeeId.ifBlank { employee.id },
                employeeName = employee.fullName,
                status = status
            ).onSuccess {
                _statusBanner.value = "Appointment assigned to ${employee.fullName}."
            }.onFailure {
                _statusBanner.value = it.localizedMessage ?: "Failed to update appointment."
            }
        }
    }

    fun updateApplicationStatus(app: UniversityApplication, status: String, remarks: String, offerDetails: String) {
        viewModelScope.launch {
            repository.updateApplicationStatus(app.id, app.studentId, app.universityName, status, remarks, offerDetails)
                .onSuccess { _statusBanner.value = "Application updated to $status." }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to update application." }
        }
    }

    fun reviewDocument(doc: StudentDocument, status: String, reason: String) {
        viewModelScope.launch {
            repository.reviewStudentDocument(
                docId = doc.id,
                studentId = doc.studentId,
                category = doc.category,
                newStatus = status,
                rejectionReason = reason,
                reviewerUid = adminUid,
                reviewerName = adminEmail.ifBlank { "Study Bridz Admin" }
            ).onSuccess { _statusBanner.value = "Document ${doc.category} marked $status." }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to review document." }
        }
    }

    fun saveCatalogueCountry(item: CatalogueCountryItem) {
        viewModelScope.launch {
            repository.saveCatalogueCountry(item)
                .onSuccess { _statusBanner.value = "Country guide saved for ${item.name}." }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to save country." }
        }
    }

    fun saveCatalogueUniversity(item: CatalogueUniversityItem) {
        viewModelScope.launch {
            repository.saveCatalogueUniversity(item)
                .onSuccess { _statusBanner.value = "University ${item.universityName} saved to catalogue." }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to save university." }
        }
    }

    fun saveSystemSettings(settings: SystemSettingsData) {
        viewModelScope.launch {
            repository.saveSystemSettings(adminUid, adminEmail, settings)
                .onSuccess { _statusBanner.value = "System settings saved and logged." }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to save settings." }
        }
    }

    fun buildOrgReportCsv(): String {
        val students = (allStudents.value as? UiState.Success)?.data.orEmpty()
        val leads = (allLeads.value as? UiState.Success)?.data.orEmpty()
        val apps = (allApplications.value as? UiState.Success)?.data.orEmpty()
        val docs = (allDocuments.value as? UiState.Success)?.data.orEmpty()

        fun csvEscape(value: String): String = "\"${value.replace("\"", "\"\"")}\""

        return buildString {
            appendLine("Section,Primary,Secondary,Status,Country,Extra")
            students.forEach { s ->
                appendLine(
                    listOf(
                        "Student",
                        csvEscape(s.studentName),
                        csvEscape(s.email),
                        csvEscape(s.accountStatus),
                        csvEscape(s.preferredCountry),
                        csvEscape("Counsellor: ${s.assignedEmployeeName.ifBlank { "Unassigned" }}")
                    ).joinToString(",")
                )
            }
            leads.forEach { l ->
                appendLine(
                    listOf(
                        "Lead",
                        csvEscape(l.studentName),
                        csvEscape(l.preferredCourse),
                        csvEscape(l.leadStatus),
                        csvEscape(l.preferredCountry),
                        csvEscape("Assigned: ${l.assignedEmployeeName.ifBlank { "Unassigned" }}")
                    ).joinToString(",")
                )
            }
            apps.forEach { a ->
                appendLine(
                    listOf(
                        "Application",
                        csvEscape(a.universityName),
                        csvEscape(a.courseName),
                        csvEscape(a.status),
                        csvEscape(a.country),
                        csvEscape("Student: ${a.studentName}")
                    ).joinToString(",")
                )
            }
            docs.forEach { d ->
                appendLine(
                    listOf(
                        "Document",
                        csvEscape(d.category),
                        csvEscape(d.fileName),
                        csvEscape(d.status),
                        "",
                        csvEscape("Student: ${d.studentName}")
                    ).joinToString(",")
                )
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
