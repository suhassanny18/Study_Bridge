package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class UserRole(val claimValue: String, val label: String, val portalTitle: String) {
    STUDENT("student", "Student", "Student Portal"),
    EMPLOYEE("employee", "Employee", "Employee Portal"),
    ADMIN("admin", "Admin", "Admin Portal");

    companion object {
        fun fromClaim(raw: String?): UserRole? {
            return entries.firstOrNull { it.claimValue.equals(raw?.trim(), ignoreCase = true) }
        }
    }
}

object AccountStatuses {
    const val ACTIVE = "Active"
    const val INACTIVE = "Inactive"
    const val SUSPENDED = "Suspended"
    val all = listOf(ACTIVE, INACTIVE, SUSPENDED)
}

object LeadStatuses {
    const val NEW = "New"
    const val CONTACTED = "Contacted"
    const val COUNSELLING_SCHEDULED = "Counselling Scheduled"
    const val IN_PROGRESS = "In Progress"
    const val CONVERTED = "Converted"
    const val NOT_INTERESTED = "Not Interested"
    const val CLOSED = "Closed"
    val all = listOf(
        NEW, CONTACTED, COUNSELLING_SCHEDULED, IN_PROGRESS, CONVERTED, NOT_INTERESTED, CLOSED
    )
}

object ApplicationStatuses {
    val all = listOf(
        "Not Started",
        "Preparing",
        "Documents Pending",
        "Submitted",
        "Under Review",
        "Offer Received",
        "Conditional Offer",
        "Rejected",
        "Accepted",
        "Visa Process",
        "Completed"
    )
}

object DocumentCategories {
    val all = listOf(
        "Passport",
        "Academic transcripts",
        "Degree certificates",
        "Resume",
        "English test scores",
        "Statement of Purpose",
        "Letters of Recommendation",
        "Financial documents",
        "Other supporting documents"
    )
}

object DocumentStatuses {
    const val PENDING = "Pending"
    const val UNDER_REVIEW = "Under Review"
    const val VERIFIED = "Verified"
    const val REJECTED = "Rejected"
    const val REUPLOAD_REQUIRED = "Reupload Required"
    val all = listOf(PENDING, UNDER_REVIEW, VERIFIED, REJECTED, REUPLOAD_REQUIRED)
}

object AppointmentStatuses {
    const val REQUESTED = "Requested"
    const val CONFIRMED = "Confirmed"
    const val RESCHEDULED = "Rescheduled"
    const val COMPLETED = "Completed"
    const val CANCELLED = "Cancelled"
    val all = listOf(REQUESTED, CONFIRMED, RESCHEDULED, COMPLETED, CANCELLED)
}

object TaskStatuses {
    const val PENDING = "Pending"
    const val IN_PROGRESS = "In Progress"
    const val COMPLETED = "Completed"
    const val OVERDUE = "Overdue"
    val all = listOf(PENDING, IN_PROGRESS, COMPLETED, OVERDUE)
}

sealed interface AuthSessionState {
    data object Unauthenticated : AuthSessionState
    data object Verifying : AuthSessionState
    data class EmailVerificationRequired(
        val uid: String,
        val email: String,
        val displayName: String
    ) : AuthSessionState
    data class AccessDenied(
        val title: String,
        val message: String
    ) : AuthSessionState
    data class Authorized(
        val uid: String,
        val email: String,
        val displayName: String,
        val role: UserRole,
        val accountStatus: String
    ) : AuthSessionState
}

@Keep
@IgnoreExtraProperties
data class EmployeeProfile(
    @DocumentId val id: String = "",
    val employeeId: String = "",
    val fullName: String = "",
    val email: String = "",
    val phone: String = "",
    val designation: String = "Overseas Education Counsellor",
    val department: String = "Counselling",
    val status: String = AccountStatuses.ACTIVE,
    val createdBy: String = "",
    val assignedStudentCount: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ManagedLead(
    @DocumentId val id: String = "",
    val studentId: String = "",
    val assignedEmployeeId: String = "",
    val assignedEmployeeName: String = "",
    val studentName: String = "",
    val phone: String = "",
    val email: String = "",
    val academicQualification: String = "",
    val specialization: String = "",
    val cgpaOrPercentage: String = "",
    val backlogs: String = "",
    val preferredCourse: String = "",
    val preferredCountry: String = "",
    val budgetInr: String = "",
    val englishTest: String = "",
    val intendedIntake: String = "",
    val counsellingInterest: String = "",
    val leadStatus: String = LeadStatuses.NEW,
    val followUpRemarks: String = "",
    val contactHistory: List<String> = emptyList(),
    val nextFollowUpDate: String = "",
    val consentGiven: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class InternalCounsellingNote(
    @DocumentId val id: String = "",
    val studentId: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val noteType: String = "Internal Note",
    val content: String = "",
    val outcome: String = "",
    val suggestedUniversities: String = "",
    val nextFollowUpDate: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UniversityApplication(
    @DocumentId val id: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val assignedEmployeeId: String = "",
    val universityName: String = "",
    val courseName: String = "",
    val country: String = "",
    val intake: String = "",
    val applicationDate: String = "",
    val status: String = "Preparing",
    val requiredDocuments: String = "",
    val deadline: String = "",
    val counsellorRemarks: String = "",
    val offerDetails: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StudentDocument(
    @DocumentId val id: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val assignedEmployeeId: String = "",
    val category: String = DocumentCategories.all.first(),
    val fileName: String = "",
    val mimeType: String = "",
    val fileSizeBytes: Long = 0L,
    val storagePath: String = "",
    val downloadUrl: String = "",
    val status: String = DocumentStatuses.PENDING,
    val rejectionReason: String = "",
    val reviewedBy: String = "",
    val reviewedByName: String = "",
    val reviewedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CounsellingAppointment(
    @DocumentId val id: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val assignedEmployeeId: String = "",
    val employeeName: String = "",
    val preferredDate: String = "",
    val preferredTime: String = "",
    val topic: String = "",
    val notes: String = "",
    val status: String = AppointmentStatuses.REQUESTED,
    val followUpNotes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FollowUpTask(
    @DocumentId val id: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val assignedEmployeeId: String = "",
    val employeeName: String = "",
    val title: String = "",
    val description: String = "",
    val dueDate: String = "",
    val status: String = TaskStatuses.PENDING,
    val outcomeNotes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val targetUserId: String = "",
    val title: String = "",
    val message: String = "",
    val category: String = "Announcement",
    val read: Boolean = false,
    val relatedId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CatalogueCountryItem(
    @DocumentId val id: String = "",
    val name: String = "",
    val tuitionGuidance: String = "",
    val livingGuidance: String = "",
    val postStudyWork: String = "",
    val keyStrengths: String = "",
    val officialImmigrationNote: String = "",
    val englishTestNote: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CatalogueUniversityItem(
    @DocumentId val id: String = "",
    val universityName: String = "",
    val country: String = "",
    val city: String = "",
    val courseName: String = "",
    val tuitionInfo: String = "",
    val intakes: String = "",
    val admissionRequirements: String = "",
    val scholarshipInfo: String = "",
    val englishRequirement: String = "",
    val officialWebsite: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SystemSettingsData(
    @DocumentId val id: String = "global",
    val consultancyName: String = "Study Bridz",
    val supportPhone: String = "+91 9609123456",
    val officeAddress: String = "Swaroop Nagar, Rajahmundry, Andhra Pradesh, India",
    val allowStudentSelfRegistration: Boolean = true,
    val requireEmailVerificationForStudents: Boolean = true,
    val maxDocumentSizeMb: Int = 10,
    val announcementBanner: String = "",
    val updatedBy: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AuditLogEntry(
    @DocumentId val id: String = "",
    val actorUid: String = "",
    val actorRole: String = "",
    val actorEmail: String = "",
    val action: String = "",
    val targetType: String = "",
    val targetId: String = "",
    val details: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)
