package com.example.data

import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.model.AppNotification
import com.example.model.AuditLogEntry
import com.example.model.CatalogueCountryItem
import com.example.model.CatalogueUniversityItem
import com.example.model.CounsellingAppointment
import com.example.model.DocumentStatuses
import com.example.model.EmployeeProfile
import com.example.model.FollowUpTask
import com.example.model.InternalCounsellingNote
import com.example.model.ManagedLead
import com.example.model.RoadmapStageEntity
import com.example.model.SavedUniversity
import com.example.model.StudentDocument
import com.example.model.StudentProfile
import com.example.model.SystemSettingsData
import com.example.model.UniversityApplication
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import com.google.firebase.functions.FirebaseFunctions
import com.google.firebase.functions.FirebaseFunctionsException
import com.google.firebase.functions.functions
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.storage
import com.google.firebase.storage.storageMetadata
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

private val ALLOWED_DOCUMENT_MIME_TYPES = setOf(
    "application/pdf",
    "image/jpeg",
    "image/png",
    "application/msword",
    "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
)

private const val MAX_DOCUMENT_SIZE_BYTES = 10L * 1024L * 1024L

class OperationsRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
    private val functions: FirebaseFunctions = Firebase.functions,
    private val storage: FirebaseStorage = Firebase.storage
) {

    private fun requireUid(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Authenticated user session required.")

    // =========================================================================
    // STUDENT-SCOPED STREAMS & MUTATIONS
    // =========================================================================

    fun observeStudentApplications(studentId: String): Flow<List<UniversityApplication>> =
        observeQueryList(
            query = db.collection("applications").whereEqualTo("studentId", studentId),
            path = "applications",
            clazz = UniversityApplication::class.java
        ) { list -> list.sortedByDescending { it.createdAt?.seconds ?: 0L } }

    fun observeStudentDocuments(studentId: String): Flow<List<StudentDocument>> =
        observeQueryList(
            query = db.collection("documents").whereEqualTo("studentId", studentId),
            path = "documents",
            clazz = StudentDocument::class.java
        ) { list -> list.sortedByDescending { it.updatedAt?.seconds ?: 0L } }

    fun observeStudentAppointments(studentId: String): Flow<List<CounsellingAppointment>> =
        observeQueryList(
            query = db.collection("appointments").whereEqualTo("studentId", studentId),
            path = "appointments",
            clazz = CounsellingAppointment::class.java
        ) { list -> list.sortedByDescending { it.createdAt?.seconds ?: 0L } }

    fun observeStudentTasks(studentId: String): Flow<List<FollowUpTask>> =
        observeQueryList(
            query = db.collection("tasks").whereEqualTo("studentId", studentId),
            path = "tasks",
            clazz = FollowUpTask::class.java
        ) { list -> list.sortedByDescending { it.createdAt?.seconds ?: 0L } }

    fun observeNotifications(userId: String): Flow<List<AppNotification>> =
        observeQueryList(
            query = db.collection("notifications").whereEqualTo("targetUserId", userId),
            path = "notifications",
            clazz = AppNotification::class.java
        ) { list -> list.sortedByDescending { it.createdAt?.seconds ?: 0L } }

    fun observeCatalogueCountries(): Flow<List<CatalogueCountryItem>> =
        observeQueryList(
            query = db.collection("catalogue_countries"),
            path = "catalogue_countries",
            clazz = CatalogueCountryItem::class.java
        ) { list -> list.sortedBy { it.name } }

    fun observeCatalogueUniversities(): Flow<List<CatalogueUniversityItem>> =
        observeQueryList(
            query = db.collection("catalogue_universities"),
            path = "catalogue_universities",
            clazz = CatalogueUniversityItem::class.java
        ) { list -> list.sortedBy { it.universityName } }

    suspend fun createStudentApplication(app: UniversityApplication): Result<Unit> {
        val uid = requireUid()
        var docPath = "applications"
        return safeMutate(OperationType.CREATE, docPath) {
            require(app.universityName.isNotBlank() && app.courseName.isNotBlank()) {
                "University name and course name are required."
            }
            val ref = db.collection("applications").document()
            docPath = ref.path
            ref.set(
                mapOf(
                    "studentId" to uid,
                    "studentName" to app.studentName.trim().take(100),
                    "assignedEmployeeId" to app.assignedEmployeeId.trim(),
                    "universityName" to app.universityName.trim().take(200),
                    "courseName" to app.courseName.trim().take(200),
                    "country" to app.country.trim().take(80),
                    "intake" to app.intake.trim().take(60),
                    "applicationDate" to app.applicationDate.trim().take(40),
                    "status" to "Preparing",
                    "requiredDocuments" to app.requiredDocuments.trim().take(500),
                    "deadline" to app.deadline.trim().take(80),
                    "counsellorRemarks" to "",
                    "offerDetails" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun uploadStudentDocument(
        studentId: String,
        studentName: String,
        assignedEmployeeId: String,
        category: String,
        fileName: String,
        mimeType: String,
        fileBytes: ByteArray,
        replacingDocId: String? = null
    ): Result<Unit> {
        val uid = requireUid()
        require(uid == studentId) { "Students can only upload to their own account." }
        var docPath = "documents"
        return safeMutate(OperationType.WRITE, docPath) {
            require(mimeType in ALLOWED_DOCUMENT_MIME_TYPES) {
                "Unsupported file type ($mimeType). Allowed: PDF, JPG, PNG, DOC, DOCX."
            }
            require(fileBytes.isNotEmpty() && fileBytes.size.toLong() <= MAX_DOCUMENT_SIZE_BYTES) {
                "File size must be between 1 byte and 10 MB."
            }
            val safeName = fileName.replace(Regex("[^a-zA-Z0-9._\\-]"), "_").take(120)
                .ifBlank { "document.pdf" }
            val docRef = if (replacingDocId.isNullOrBlank()) {
                db.collection("documents").document()
            } else {
                db.collection("documents").document(replacingDocId)
            }
            docPath = docRef.path

            val storagePath = "student_documents/$studentId/${docRef.id}/$safeName"
            val storageRef = storage.reference.child(storagePath)
            val meta = storageMetadata { contentType = mimeType }
            storageRef.putBytes(fileBytes, meta).await()
            val downloadUrl = storageRef.downloadUrl.await().toString()

            if (replacingDocId.isNullOrBlank()) {
                docRef.set(
                    mapOf(
                        "studentId" to studentId,
                        "studentName" to studentName.trim().take(100),
                        "assignedEmployeeId" to assignedEmployeeId.trim(),
                        "category" to category,
                        "fileName" to safeName,
                        "mimeType" to mimeType,
                        "fileSizeBytes" to fileBytes.size.toLong(),
                        "storagePath" to storagePath,
                        "downloadUrl" to downloadUrl,
                        "status" to DocumentStatuses.PENDING,
                        "rejectionReason" to "",
                        "reviewedBy" to "",
                        "reviewedByName" to "",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "fileName" to safeName,
                        "mimeType" to mimeType,
                        "fileSizeBytes" to fileBytes.size.toLong(),
                        "storagePath" to storagePath,
                        "downloadUrl" to downloadUrl,
                        "status" to DocumentStatuses.PENDING,
                        "rejectionReason" to "",
                        "reviewedBy" to "",
                        "reviewedByName" to "",
                        "reviewedAt" to null,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        }
    }

    suspend fun requestAppointment(
        studentId: String,
        studentName: String,
        assignedEmployeeId: String,
        employeeName: String,
        preferredDate: String,
        preferredTime: String,
        topic: String,
        notes: String
    ): Result<Unit> {
        val uid = requireUid()
        require(uid == studentId)
        val ref = db.collection("appointments").document()
        return safeMutate(OperationType.CREATE, ref.path) {
            require(preferredDate.isNotBlank() && preferredTime.isNotBlank()) {
                "Preferred date and time are required."
            }
            ref.set(
                mapOf(
                    "studentId" to studentId,
                    "studentName" to studentName.trim().take(100),
                    "assignedEmployeeId" to assignedEmployeeId.trim(),
                    "employeeName" to employeeName.trim().take(100),
                    "preferredDate" to preferredDate.trim().take(40),
                    "preferredTime" to preferredTime.trim().take(40),
                    "topic" to topic.trim().take(150),
                    "notes" to notes.trim().take(400),
                    "status" to "Requested",
                    "followUpNotes" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun studentRescheduleOrCancelAppointment(
        appointmentId: String,
        newStatus: String,
        newDate: String,
        newTime: String,
        notes: String
    ): Result<Unit> {
        require(newStatus == "Rescheduled" || newStatus == "Cancelled")
        return safeMutate(OperationType.UPDATE, "appointments/$appointmentId") {
            db.collection("appointments").document(appointmentId).update(
                mapOf(
                    "status" to newStatus,
                    "preferredDate" to newDate.trim().take(40),
                    "preferredTime" to newTime.trim().take(40),
                    "notes" to notes.trim().take(400),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun studentUpdateTaskStatus(taskId: String, status: String): Result<Unit> {
        return safeMutate(OperationType.UPDATE, "tasks/$taskId") {
            db.collection("tasks").document(taskId).update(
                mapOf(
                    "status" to status,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun markNotificationRead(notificationId: String): Result<Unit> {
        return safeMutate(OperationType.UPDATE, "notifications/$notificationId") {
            db.collection("notifications").document(notificationId).update(
                mapOf(
                    "read" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    // =========================================================================
    // EMPLOYEE-SCOPED STREAMS & MUTATIONS
    // =========================================================================

    fun observeEmployeeProfile(employeeId: String): Flow<EmployeeProfile?> = flow {
        val path = "employees/$employeeId"
        emitAll(
            db.collection("employees").document(employeeId).snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(EmployeeProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { e ->
                    logStreamError(e, OperationType.GET, path)
                    throw e
                }
        )
    }

    fun observeAssignedStudents(employeeId: String): Flow<List<StudentProfile>> =
        observeQueryList(
            query = db.collection("users").whereEqualTo("assignedEmployeeId", employeeId),
            path = "users",
            clazz = StudentProfile::class.java
        ) { list -> list.sortedBy { it.studentName } }

    fun observeAssignedLeads(employeeId: String): Flow<List<ManagedLead>> =
        observeQueryList(
            query = db.collection("leads").whereEqualTo("assignedEmployeeId", employeeId),
            path = "leads",
            clazz = ManagedLead::class.java
        ) { list -> list.sortedByDescending { it.createdAt?.seconds ?: 0L } }

    fun observeAssignedApplications(employeeId: String): Flow<List<UniversityApplication>> =
        observeQueryList(
            query = db.collection("applications").whereEqualTo("assignedEmployeeId", employeeId),
            path = "applications",
            clazz = UniversityApplication::class.java
        ) { list -> list.sortedByDescending { it.updatedAt?.seconds ?: 0L } }

    fun observeAssignedDocuments(employeeId: String): Flow<List<StudentDocument>> =
        observeQueryList(
            query = db.collection("documents").whereEqualTo("assignedEmployeeId", employeeId),
            path = "documents",
            clazz = StudentDocument::class.java
        ) { list -> list.sortedByDescending { it.updatedAt?.seconds ?: 0L } }

    fun observeAssignedAppointments(employeeId: String): Flow<List<CounsellingAppointment>> =
        observeQueryList(
            query = db.collection("appointments").whereEqualTo("assignedEmployeeId", employeeId),
            path = "appointments",
            clazz = CounsellingAppointment::class.java
        ) { list -> list.sortedByDescending { it.createdAt?.seconds ?: 0L } }

    fun observeAssignedTasks(employeeId: String): Flow<List<FollowUpTask>> =
        observeQueryList(
            query = db.collection("tasks").whereEqualTo("assignedEmployeeId", employeeId),
            path = "tasks",
            clazz = FollowUpTask::class.java
        ) { list -> list.sortedByDescending { it.createdAt?.seconds ?: 0L } }

    fun observeStudentInternalNotes(studentId: String): Flow<List<InternalCounsellingNote>> =
        observeQueryList(
            query = db.collection("users").document(studentId).collection("internal_notes"),
            path = "users/$studentId/internal_notes",
            clazz = InternalCounsellingNote::class.java
        ) { list -> list.sortedByDescending { it.createdAt?.seconds ?: 0L } }

    fun observeStudentShortlistForCounsellor(studentId: String): Flow<List<SavedUniversity>> =
        observeQueryList(
            query = db.collection("users").document(studentId).collection("shortlist"),
            path = "users/$studentId/shortlist",
            clazz = SavedUniversity::class.java
        ) { list -> list }

    fun observeStudentRoadmapForCounsellor(studentId: String): Flow<List<RoadmapStageEntity>> =
        observeQueryList(
            query = db.collection("users").document(studentId).collection("roadmap_stages")
                .orderBy("stageNumber", Query.Direction.ASCENDING),
            path = "users/$studentId/roadmap_stages",
            clazz = RoadmapStageEntity::class.java
        ) { list -> list }

    suspend fun addInternalCounsellingNote(
        studentId: String,
        authorId: String,
        authorName: String,
        noteType: String,
        content: String,
        outcome: String,
        suggestedUniversities: String,
        nextFollowUpDate: String
    ): Result<Unit> {
        val ref = db.collection("users").document(studentId).collection("internal_notes").document()
        return safeMutate(OperationType.CREATE, ref.path) {
            require(content.trim().isNotEmpty()) { "Note content cannot be empty." }
            ref.set(
                mapOf(
                    "studentId" to studentId,
                    "authorId" to authorId,
                    "authorName" to authorName.trim().take(100),
                    "noteType" to noteType.trim().take(60),
                    "content" to content.trim().take(4000),
                    "outcome" to outcome.trim().take(500),
                    "suggestedUniversities" to suggestedUniversities.trim().take(600),
                    "nextFollowUpDate" to nextFollowUpDate.trim().take(40),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun updateStudentSharedCounsellingSummary(
        studentId: String,
        counsellingStage: String,
        sharedSummary: String
    ): Result<Unit> {
        return safeMutate(OperationType.UPDATE, "users/$studentId") {
            db.collection("users").document(studentId).update(
                mapOf(
                    "counsellingStage" to counsellingStage.trim().take(80),
                    "sharedCounsellorSummary" to sharedSummary.trim().take(2000),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            createNotificationInternal(
                targetUserId = studentId,
                title = "Counsellor Recommendation Updated",
                message = "Your Study Bridz counsellor updated your counselling summary and stage ($counsellingStage).",
                category = "Counsellor",
                relatedId = studentId
            )
        }
    }

    suspend fun updateLeadByEmployee(
        leadId: String,
        leadStatus: String,
        remarks: String,
        nextFollowUpDate: String,
        newContactEntry: String,
        existingHistory: List<String>
    ): Result<Unit> {
        return safeMutate(OperationType.UPDATE, "leads/$leadId") {
            val updatedHistory = if (newContactEntry.isNotBlank()) {
                (existingHistory + newContactEntry.trim()).takeLast(25)
            } else existingHistory
            db.collection("leads").document(leadId).update(
                mapOf(
                    "leadStatus" to leadStatus,
                    "followUpRemarks" to remarks.trim().take(1000),
                    "nextFollowUpDate" to nextFollowUpDate.trim().take(40),
                    "contactHistory" to updatedHistory,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun createApplicationByEmployeeOrAdmin(app: UniversityApplication): Result<Unit> {
        val ref = db.collection("applications").document()
        return safeMutate(OperationType.CREATE, ref.path) {
            require(app.studentId.isNotBlank() && app.universityName.isNotBlank() && app.courseName.isNotBlank()) {
                "Student, university, and course are required."
            }
            ref.set(
                mapOf(
                    "studentId" to app.studentId,
                    "studentName" to app.studentName.trim().take(100),
                    "assignedEmployeeId" to app.assignedEmployeeId.trim(),
                    "universityName" to app.universityName.trim().take(200),
                    "courseName" to app.courseName.trim().take(200),
                    "country" to app.country.trim().take(80),
                    "intake" to app.intake.trim().take(60),
                    "applicationDate" to app.applicationDate.trim().take(40),
                    "status" to app.status.ifBlank { "Preparing" },
                    "requiredDocuments" to app.requiredDocuments.trim().take(500),
                    "deadline" to app.deadline.trim().take(80),
                    "counsellorRemarks" to app.counsellorRemarks.trim().take(600),
                    "offerDetails" to app.offerDetails.trim().take(500),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            createNotificationInternal(
                targetUserId = app.studentId,
                title = "New Application Created",
                message = "${app.universityName} (${app.courseName}) added with status ${app.status}.",
                category = "Application",
                relatedId = ref.id
            )
        }
    }

    suspend fun updateApplicationStatus(
        applicationId: String,
        studentId: String,
        universityName: String,
        status: String,
        remarks: String,
        offerDetails: String
    ): Result<Unit> {
        return safeMutate(OperationType.UPDATE, "applications/$applicationId") {
            db.collection("applications").document(applicationId).update(
                mapOf(
                    "status" to status,
                    "counsellorRemarks" to remarks.trim().take(600),
                    "offerDetails" to offerDetails.trim().take(500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            createNotificationInternal(
                targetUserId = studentId,
                title = "Application Status Updated",
                message = "$universityName status changed to $status.",
                category = "Application",
                relatedId = applicationId
            )
        }
    }

    suspend fun reviewStudentDocument(
        docId: String,
        studentId: String,
        category: String,
        newStatus: String,
        rejectionReason: String,
        reviewerUid: String,
        reviewerName: String
    ): Result<Unit> {
        return safeMutate(OperationType.UPDATE, "documents/$docId") {
            require(
                newStatus != DocumentStatuses.REJECTED && newStatus != DocumentStatuses.REUPLOAD_REQUIRED ||
                    rejectionReason.trim().isNotEmpty()
            ) {
                "Please provide a clear reason when rejecting or requesting reupload."
            }
            db.collection("documents").document(docId).update(
                mapOf(
                    "status" to newStatus,
                    "rejectionReason" to if (newStatus == DocumentStatuses.VERIFIED) "" else rejectionReason.trim().take(500),
                    "reviewedBy" to reviewerUid,
                    "reviewedByName" to reviewerName.trim().take(100),
                    "reviewedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            createNotificationInternal(
                targetUserId = studentId,
                title = "Document Review: $category",
                message = if (newStatus == DocumentStatuses.VERIFIED) {
                    "Your $category document was verified."
                } else {
                    "Your $category status is $newStatus. ${rejectionReason.trim()}"
                }.trim(),
                category = "Document",
                relatedId = docId
            )
        }
    }

    suspend fun createFollowUpTask(
        studentId: String,
        studentName: String,
        employeeId: String,
        employeeName: String,
        title: String,
        description: String,
        dueDate: String
    ): Result<Unit> {
        val ref = db.collection("tasks").document()
        return safeMutate(OperationType.CREATE, ref.path) {
            require(title.trim().isNotEmpty()) { "Task title is required." }
            ref.set(
                mapOf(
                    "studentId" to studentId,
                    "studentName" to studentName.trim().take(100),
                    "assignedEmployeeId" to employeeId,
                    "employeeName" to employeeName.trim().take(100),
                    "title" to title.trim().take(160),
                    "description" to description.trim().take(500),
                    "dueDate" to dueDate.trim().take(40),
                    "status" to "Pending",
                    "outcomeNotes" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            createNotificationInternal(
                targetUserId = studentId,
                title = "New Counsellor Task",
                message = "$title (Due: ${dueDate.ifBlank { "As soon as possible" }})",
                category = "Deadline",
                relatedId = ref.id
            )
        }
    }

    suspend fun updateTaskByEmployee(
        taskId: String,
        status: String,
        outcomeNotes: String
    ): Result<Unit> {
        return safeMutate(OperationType.UPDATE, "tasks/$taskId") {
            db.collection("tasks").document(taskId).update(
                mapOf(
                    "status" to status,
                    "outcomeNotes" to outcomeNotes.trim().take(500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun updateAppointmentByStaff(
        appointmentId: String,
        studentId: String,
        status: String,
        date: String,
        time: String,
        followUpNotes: String
    ): Result<Unit> {
        return safeMutate(OperationType.UPDATE, "appointments/$appointmentId") {
            db.collection("appointments").document(appointmentId).update(
                mapOf(
                    "status" to status,
                    "preferredDate" to date.trim().take(40),
                    "preferredTime" to time.trim().take(40),
                    "followUpNotes" to followUpNotes.trim().take(500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            createNotificationInternal(
                targetUserId = studentId,
                title = "Appointment $status",
                message = "Your counselling appointment on $date at $time is now $status.",
                category = "Appointment",
                relatedId = appointmentId
            )
        }
    }

    // =========================================================================
    // ADMIN-SCOPED STREAMS, CLOUD FUNCTIONS & GOVERNANCE MUTATIONS
    // =========================================================================

    fun observeAllStudents(): Flow<List<StudentProfile>> =
        observeQueryList(db.collection("users"), "users", StudentProfile::class.java) { list ->
            list.sortedBy { it.studentName }
        }

    fun observeAllEmployees(): Flow<List<EmployeeProfile>> =
        observeQueryList(db.collection("employees"), "employees", EmployeeProfile::class.java) { list ->
            list.sortedBy { it.fullName }
        }

    fun observeAllLeads(): Flow<List<ManagedLead>> =
        observeQueryList(db.collection("leads"), "leads", ManagedLead::class.java) { list ->
            list.sortedByDescending { it.createdAt?.seconds ?: 0L }
        }

    fun observeAllApplications(): Flow<List<UniversityApplication>> =
        observeQueryList(db.collection("applications"), "applications", UniversityApplication::class.java) { list ->
            list.sortedByDescending { it.updatedAt?.seconds ?: 0L }
        }

    fun observeAllDocuments(): Flow<List<StudentDocument>> =
        observeQueryList(db.collection("documents"), "documents", StudentDocument::class.java) { list ->
            list.sortedByDescending { it.updatedAt?.seconds ?: 0L }
        }

    fun observeAllAppointments(): Flow<List<CounsellingAppointment>> =
        observeQueryList(db.collection("appointments"), "appointments", CounsellingAppointment::class.java) { list ->
            list.sortedByDescending { it.createdAt?.seconds ?: 0L }
        }

    fun observeAuditLogs(): Flow<List<AuditLogEntry>> =
        observeQueryList(
            db.collection("audit_logs").orderBy("createdAt", Query.Direction.DESCENDING).limit(100),
            "audit_logs",
            AuditLogEntry::class.java
        ) { list -> list }

    fun observeSystemSettings(): Flow<SystemSettingsData> = flow {
        val path = "system_settings/global"
        emitAll(
            db.collection("system_settings").document("global").snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(SystemSettingsData::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?: SystemSettingsData()
                    } else SystemSettingsData()
                }
                .catch { e ->
                    logStreamError(e, OperationType.GET, path)
                    throw e
                }
        )
    }

    suspend fun createEmployeeViaCloudFunction(
        fullName: String,
        email: String,
        password: String,
        phone: String,
        designation: String
    ): Result<Unit> {
        return try {
            require(fullName.trim().length >= 2) { "Full name is required." }
            require(email.contains("@")) { "Valid email address is required." }
            require(password.length >= 8) { "Initial password must be at least 8 characters." }
            functions.getHttpsCallable("createEmployeeAccount").call(
                mapOf(
                    "fullName" to fullName.trim(),
                    "email" to email.trim().lowercase(),
                    "password" to password,
                    "phone" to phone.trim(),
                    "designation" to designation.trim().ifBlank { "Overseas Education Counsellor" },
                    "department" to "Counselling"
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseFunctionsException) {
            val msg = when (e.code) {
                FirebaseFunctionsException.Code.NOT_FOUND,
                FirebaseFunctionsException.Code.UNIMPLEMENTED,
                FirebaseFunctionsException.Code.UNAVAILABLE ->
                    "Cloud Function 'createEmployeeAccount' is not deployed. Run 'firebase deploy --only functions' first."
                else -> e.localizedMessage ?: "Failed to create employee."
            }
            Result.failure(IllegalStateException(msg, e))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateAccountStatusViaCloudFunction(
        targetUid: String,
        targetRole: String,
        newStatus: String
    ): Result<Unit> {
        return try {
            functions.getHttpsCallable("updateUserAccountStatus").call(
                mapOf(
                    "targetUid" to targetUid,
                    "targetRole" to targetRole,
                    "newStatus" to newStatus
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseFunctionsException) {
            val msg = when (e.code) {
                FirebaseFunctionsException.Code.NOT_FOUND,
                FirebaseFunctionsException.Code.UNIMPLEMENTED,
                FirebaseFunctionsException.Code.UNAVAILABLE ->
                    "Cloud Function 'updateUserAccountStatus' is not deployed. Run 'firebase deploy --only functions' first."
                else -> e.localizedMessage ?: "Failed to update account status."
            }
            Result.failure(IllegalStateException(msg, e))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateEmployeeProfileByAdmin(
        employeeId: String,
        fullName: String,
        phone: String,
        designation: String
    ): Result<Unit> {
        return safeMutate(OperationType.UPDATE, "employees/$employeeId") {
            db.collection("employees").document(employeeId).update(
                mapOf(
                    "fullName" to fullName.trim().take(100),
                    "phone" to phone.trim().take(30),
                    "designation" to designation.trim().take(100),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun assignStudentToEmployee(
        adminUid: String,
        adminEmail: String,
        studentId: String,
        studentName: String,
        employeeId: String,
        employeeName: String
    ): Result<Unit> {
        return safeMutate(OperationType.UPDATE, "users/$studentId") {
            val batch = db.batch()
            batch.update(
                db.collection("users").document(studentId),
                mapOf(
                    "assignedEmployeeId" to employeeId,
                    "assignedEmployeeName" to employeeName,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val apps = db.collection("applications").whereEqualTo("studentId", studentId).get().await()
            apps.documents.forEach { doc ->
                batch.update(doc.reference, mapOf("assignedEmployeeId" to employeeId, "updatedAt" to FieldValue.serverTimestamp()))
            }
            val docs = db.collection("documents").whereEqualTo("studentId", studentId).get().await()
            docs.documents.forEach { doc ->
                batch.update(doc.reference, mapOf("assignedEmployeeId" to employeeId, "updatedAt" to FieldValue.serverTimestamp()))
            }
            val appts = db.collection("appointments").whereEqualTo("studentId", studentId).get().await()
            appts.documents.forEach { doc ->
                batch.update(doc.reference, mapOf("assignedEmployeeId" to employeeId, "employeeName" to employeeName, "updatedAt" to FieldValue.serverTimestamp()))
            }
            val tasks = db.collection("tasks").whereEqualTo("studentId", studentId).get().await()
            tasks.documents.forEach { doc ->
                batch.update(doc.reference, mapOf("assignedEmployeeId" to employeeId, "employeeName" to employeeName, "updatedAt" to FieldValue.serverTimestamp()))
            }
            val auditRef = db.collection("audit_logs").document()
            batch.set(
                auditRef,
                mapOf(
                    "actorUid" to adminUid,
                    "actorRole" to "admin",
                    "actorEmail" to adminEmail,
                    "action" to "ASSIGN_STUDENT",
                    "targetType" to "users",
                    "targetId" to studentId,
                    "details" to "Assigned student $studentName to counsellor $employeeName",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            createNotificationInternal(
                targetUserId = studentId,
                title = "Counsellor Assigned",
                message = "$employeeName has been assigned as your Study Bridz counsellor.",
                category = "Counsellor",
                relatedId = employeeId
            )
            createNotificationInternal(
                targetUserId = employeeId,
                title = "New Student Assigned",
                message = "Student $studentName has been assigned to you.",
                category = "Counsellor",
                relatedId = studentId
            )
        }
    }

    suspend fun assignLeadToEmployee(
        adminUid: String,
        adminEmail: String,
        leadId: String,
        studentName: String,
        employeeId: String,
        employeeName: String
    ): Result<Unit> {
        return safeMutate(OperationType.UPDATE, "leads/$leadId") {
            val batch = db.batch()
            batch.update(
                db.collection("leads").document(leadId),
                mapOf(
                    "assignedEmployeeId" to employeeId,
                    "assignedEmployeeName" to employeeName,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("audit_logs").document(),
                mapOf(
                    "actorUid" to adminUid,
                    "actorRole" to "admin",
                    "actorEmail" to adminEmail,
                    "action" to "ASSIGN_LEAD",
                    "targetType" to "leads",
                    "targetId" to leadId,
                    "details" to "Assigned lead for $studentName to $employeeName",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            createNotificationInternal(
                targetUserId = employeeId,
                title = "New Counselling Lead Assigned",
                message = "Lead for $studentName was assigned to you.",
                category = "Announcement",
                relatedId = leadId
            )
        }
    }

    suspend fun assignAppointmentToEmployee(
        adminUid: String,
        adminEmail: String,
        appointmentId: String,
        employeeId: String,
        employeeName: String,
        status: String
    ): Result<Unit> {
        return safeMutate(OperationType.UPDATE, "appointments/$appointmentId") {
            val batch = db.batch()
            batch.update(
                db.collection("appointments").document(appointmentId),
                mapOf(
                    "assignedEmployeeId" to employeeId,
                    "employeeName" to employeeName,
                    "status" to status,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("audit_logs").document(),
                mapOf(
                    "actorUid" to adminUid,
                    "actorRole" to "admin",
                    "actorEmail" to adminEmail,
                    "action" to "ASSIGN_APPOINTMENT",
                    "targetType" to "appointments",
                    "targetId" to appointmentId,
                    "details" to "Assigned appointment $appointmentId to $employeeName ($status)",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
        }
    }

    suspend fun saveCatalogueCountry(item: CatalogueCountryItem): Result<Unit> {
        val docId = item.id.ifBlank {
            item.name.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "country_${System.currentTimeMillis()}" }
        }
        return safeMutate(OperationType.WRITE, "catalogue_countries/$docId") {
            require(item.name.isNotBlank()) { "Country name is required." }
            db.collection("catalogue_countries").document(docId).set(
                mapOf(
                    "name" to item.name.trim().take(80),
                    "tuitionGuidance" to item.tuitionGuidance.trim().take(400),
                    "livingGuidance" to item.livingGuidance.trim().take(400),
                    "postStudyWork" to item.postStudyWork.trim().take(400),
                    "keyStrengths" to item.keyStrengths.trim().take(400),
                    "officialImmigrationNote" to item.officialImmigrationNote.trim().take(400),
                    "englishTestNote" to item.englishTestNote.trim().take(400),
                    "active" to item.active,
                    "createdAt" to (item.createdAt ?: FieldValue.serverTimestamp()),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun saveCatalogueUniversity(item: CatalogueUniversityItem): Result<Unit> {
        val ref = if (item.id.isBlank()) db.collection("catalogue_universities").document()
        else db.collection("catalogue_universities").document(item.id)
        return safeMutate(OperationType.WRITE, ref.path) {
            require(item.universityName.isNotBlank() && item.courseName.isNotBlank()) {
                "University and course names are required."
            }
            ref.set(
                mapOf(
                    "universityName" to item.universityName.trim().take(200),
                    "country" to item.country.trim().take(80),
                    "city" to item.city.trim().take(80),
                    "courseName" to item.courseName.trim().take(200),
                    "tuitionInfo" to item.tuitionInfo.trim().take(300),
                    "intakes" to item.intakes.trim().take(120),
                    "admissionRequirements" to item.admissionRequirements.trim().take(400),
                    "scholarshipInfo" to item.scholarshipInfo.trim().take(300),
                    "englishRequirement" to item.englishRequirement.trim().take(200),
                    "officialWebsite" to item.officialWebsite.trim().take(300),
                    "active" to item.active,
                    "createdAt" to (item.createdAt ?: FieldValue.serverTimestamp()),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun saveSystemSettings(adminUid: String, adminEmail: String, settings: SystemSettingsData): Result<Unit> {
        return safeMutate(OperationType.WRITE, "system_settings/global") {
            val batch = db.batch()
            batch.set(
                db.collection("system_settings").document("global"),
                mapOf(
                    "consultancyName" to settings.consultancyName.trim().ifBlank { "Study Bridz" }.take(100),
                    "supportPhone" to settings.supportPhone.trim().ifBlank { "+91 9609123456" }.take(30),
                    "officeAddress" to settings.officeAddress.trim().take(250),
                    "allowStudentSelfRegistration" to settings.allowStudentSelfRegistration,
                    "requireEmailVerificationForStudents" to settings.requireEmailVerificationForStudents,
                    "maxDocumentSizeMb" to settings.maxDocumentSizeMb.coerceIn(1, 25),
                    "announcementBanner" to settings.announcementBanner.trim().take(400),
                    "updatedBy" to adminUid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("audit_logs").document(),
                mapOf(
                    "actorUid" to adminUid,
                    "actorRole" to "admin",
                    "actorEmail" to adminEmail,
                    "action" to "UPDATE_SYSTEM_SETTINGS",
                    "targetType" to "system_settings",
                    "targetId" to "global",
                    "details" to "Updated global Study Bridz settings",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
        }
    }

    // =========================================================================
    // HELPERS
    // =========================================================================

    private suspend fun createNotificationInternal(
        targetUserId: String,
        title: String,
        message: String,
        category: String,
        relatedId: String
    ) {
        if (targetUserId.isBlank()) return
        try {
            db.collection("notifications").document().set(
                mapOf(
                    "targetUserId" to targetUserId,
                    "title" to title.take(200),
                    "message" to message.take(1000),
                    "category" to category,
                    "read" to false,
                    "relatedId" to relatedId,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Non-fatal side effect; primary transaction already succeeded.
            handleFirestoreError(e, OperationType.CREATE, "notifications")
        }
    }

    private fun <T> observeQueryList(
        query: Query,
        path: String,
        clazz: Class<T>,
        transform: (List<T>) -> List<T>
    ): Flow<List<T>> = flow {
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    val items = snapshot.toObjects(clazz, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    transform(items)
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    private suspend fun safeMutate(
        operationType: OperationType,
        path: String,
        block: suspend () -> Unit
    ): Result<Unit> {
        return try {
            block()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, operationType, path)
            Result.failure(e)
        }
    }

    private fun logStreamError(
        error: Throwable,
        operationType: OperationType,
        path: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser != null) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
    }
}
