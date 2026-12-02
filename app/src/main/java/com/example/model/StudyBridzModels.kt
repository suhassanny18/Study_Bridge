package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class StudentProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val studentName: String = "",
    val email: String = "",
    val phone: String = "",
    val highestQualification: String = "",
    val currentDegree: String = "",
    val specialization: String = "",
    val collegeName: String = "",
    val graduationYear: String = "",
    val cgpaOrPercentage: String = "",
    val backlogs: String = "",
    val workExperience: String = "",
    val targetQualification: String = "",
    val preferredCourse: String = "",
    val preferredCountry: String = "",
    val preferredIntake: String = "",
    val preferredUniversityType: String = "",
    val preferredDuration: String = "",
    val totalBudgetInr: String = "",
    val annualTuitionBudgetInr: String = "",
    val livingFundingAbility: String = "",
    val scholarshipInterest: Boolean = true,
    val englishTestType: String = "",
    val englishTestScore: String = "",
    val assignedEmployeeId: String = "",
    val assignedEmployeeName: String = "",
    val accountStatus: String = "Active",
    val counsellingStage: String = "Initial",
    val sharedCounsellorSummary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessageEntity(
    @DocumentId val id: String = "",
    val userId: String = "",
    val role: String = "model",
    val text: String = "",
    val timestampMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SavedUniversity(
    @DocumentId val id: String = "",
    val userId: String = "",
    val universityName: String = "",
    val countryCity: String = "",
    val courseName: String = "",
    val category: String = "Target",
    val duration: String = "",
    val tuitionFee: String = "",
    val livingExpenses: String = "",
    val academicEligibility: String = "",
    val englishRequirements: String = "",
    val intakes: String = "",
    val deadlines: String = "",
    val scholarships: String = "",
    val officialWebsite: String = "",
    val reasoning: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RoadmapStageEntity(
    @DocumentId val id: String = "",
    val userId: String = "",
    val stageNumber: Long = 1L,
    val title: String = "",
    val summary: String = "",
    val timeline: String = "",
    val tasks: List<String> = emptyList(),
    val completedTasks: List<String> = emptyList(),
    val completed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CounsellingLead(
    @DocumentId val id: String = "",
    val userId: String = "",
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
    val leadStatus: String = "New",
    val consentGiven: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class CountrySummary(
    val name: String,
    val tuitionGuidance: String,
    val livingGuidance: String,
    val postStudyWork: String,
    val keyStrengths: String,
    val officialImmigrationNote: String
)

data class EnglishExamGuide(
    val examName: String,
    val sections: String,
    val scoringScale: String,
    val typicalMinimum: String,
    val prepTips: String
)

data class BudgetBreakdownReport(
    val country: String,
    val currencyNote: String,
    val lowTotalInr: String,
    val moderateTotalInr: String,
    val highTotalInr: String,
    val lineItems: List<BudgetLineItem>,
    val scholarships: List<ScholarshipItem>,
    val verificationDisclaimer: String
)

data class BudgetLineItem(
    val label: String,
    val localRange: String,
    val inrRange: String,
    val frequency: String
)

data class ScholarshipItem(
    val name: String,
    val organization: String,
    val type: String,
    val eligibility: String,
    val approxValue: String,
    val deadlineNote: String,
    val requiredDocuments: String,
    val officialSiteNote: String
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
