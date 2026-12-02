package com.example.data

import android.content.Context
import com.example.R
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.model.ChatMessageEntity
import com.example.model.CounsellingLead
import com.example.model.RoadmapStageEntity
import com.example.model.SavedUniversity
import com.example.model.StudentProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class StudyBridzRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in before accessing Firestore.")
    }

    private fun checkUserMatches(userId: String) {
        val uid = requireUserId()
        check(uid == userId && uid.isNotBlank()) {
            "Signed-in user changed; refusing cross-user access."
        }
    }

    fun observeProfile(userId: String): Flow<StudentProfile?> = flow {
        checkUserMatches(userId)
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            StudentProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.GET, path, userId)
                    throw error
                }
        )
    }

    suspend fun saveProfile(userId: String, profile: StudentProfile): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            checkUserMatches(userId)
            val currentUser = auth.currentUser
            val resolvedName = profile.studentName.trim()
                .ifBlank { currentUser?.displayName?.trim().orEmpty() }
                .ifBlank { "Study Bridz Student" }
                .take(100)
            val resolvedEmail = profile.email.trim()
                .ifBlank { currentUser?.email?.trim().orEmpty() }
                .take(150)

            val docRef = db.collection("users").document(userId)
            val existingSnap = docRef.get().await()

            val mutableFields = mapOf(
                "studentName" to resolvedName,
                "email" to resolvedEmail,
                "phone" to profile.phone.trim().take(30),
                "highestQualification" to profile.highestQualification.trim().take(100),
                "currentDegree" to profile.currentDegree.trim().take(120),
                "specialization" to profile.specialization.trim().take(120),
                "collegeName" to profile.collegeName.trim().take(150),
                "graduationYear" to profile.graduationYear.trim().take(20),
                "cgpaOrPercentage" to profile.cgpaOrPercentage.trim().take(40),
                "backlogs" to profile.backlogs.trim().take(40),
                "workExperience" to profile.workExperience.trim().take(120),
                "targetQualification" to profile.targetQualification.trim().take(50),
                "preferredCourse" to profile.preferredCourse.trim().take(120),
                "preferredCountry" to profile.preferredCountry.trim().take(80),
                "preferredIntake" to profile.preferredIntake.trim().take(60),
                "preferredUniversityType" to profile.preferredUniversityType.trim().take(60),
                "preferredDuration" to profile.preferredDuration.trim().take(50),
                "totalBudgetInr" to profile.totalBudgetInr.trim().take(60),
                "annualTuitionBudgetInr" to profile.annualTuitionBudgetInr.trim().take(60),
                "livingFundingAbility" to profile.livingFundingAbility.trim().take(120),
                "scholarshipInterest" to profile.scholarshipInterest,
                "englishTestType" to profile.englishTestType.trim().take(40),
                "englishTestScore" to profile.englishTestScore.trim().take(40),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            if (existingSnap.exists()) {
                docRef.update(mutableFields).await()
            } else {
                val createPayload = mutableFields + mapOf(
                    "userId" to userId,
                    "createdAt" to FieldValue.serverTimestamp()
                )
                docRef.set(createPayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    fun observeMessages(userId: String): Flow<List<ChatMessageEntity>> = flow {
        checkUserMatches(userId)
        val path = "users/$userId/messages"
        emitAll(
            db.collection("users").document(userId).collection("messages")
                .orderBy("timestampMs", Query.Direction.ASCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ChatMessageEntity::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    suspend fun addMessage(
        userId: String,
        role: String,
        text: String,
        timestampMs: Long = System.currentTimeMillis()
    ): Result<Unit> {
        var docPath = "users/$userId/messages"
        return try {
            checkUserMatches(userId)
            val safeRole = if (role == "user") "user" else "model"
            val safeText = text.trim().ifBlank { "..." }.take(20000)
            val docRef = db.collection("users").document(userId).collection("messages").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to userId,
                "role" to safeRole,
                "text" to safeText,
                "timestampMs" to timestampMs.coerceAtLeast(0L),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun clearMessages(userId: String): Result<Unit> {
        val collectionPath = "users/$userId/messages"
        return try {
            checkUserMatches(userId)
            val snapshot = db.collection("users").document(userId).collection("messages").get().await()
            if (!snapshot.isEmpty) {
                val batch = db.batch()
                snapshot.documents.forEach { doc -> batch.delete(doc.reference) }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, collectionPath)
            Result.failure(e)
        }
    }

    fun observeShortlist(userId: String): Flow<List<SavedUniversity>> = flow {
        checkUserMatches(userId)
        val path = "users/$userId/shortlist"
        emitAll(
            db.collection("users").document(userId).collection("shortlist")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SavedUniversity::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    suspend fun saveUniversity(userId: String, university: SavedUniversity): Result<Unit> {
        var docPath = "users/$userId/shortlist"
        return try {
            checkUserMatches(userId)
            val normalizedCategory = when (university.category) {
                "Ambitious", "Target", "Safer Options" -> university.category
                else -> "Target"
            }
            val safeDocId = buildSafeDocId("${university.universityName}_${university.courseName}")
            val docRef = db.collection("users").document(userId)
                .collection("shortlist").document(safeDocId)
            docPath = docRef.path

            val existingSnap = docRef.get().await()
            val mutableFields = mapOf(
                "universityName" to university.universityName.trim().ifBlank { "University" }.take(200),
                "countryCity" to university.countryCity.trim().ifBlank { "International" }.take(150),
                "courseName" to university.courseName.trim().ifBlank { "Degree Programme" }.take(200),
                "category" to normalizedCategory,
                "duration" to university.duration.trim().take(80),
                "tuitionFee" to university.tuitionFee.trim().take(150),
                "livingExpenses" to university.livingExpenses.trim().take(150),
                "academicEligibility" to university.academicEligibility.trim().take(400),
                "englishRequirements" to university.englishRequirements.trim().take(250),
                "intakes" to university.intakes.trim().take(120),
                "deadlines" to university.deadlines.trim().take(200),
                "scholarships" to university.scholarships.trim().take(400),
                "officialWebsite" to university.officialWebsite.trim().take(300),
                "reasoning" to university.reasoning.trim().take(600),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (existingSnap.exists()) {
                docRef.update(mutableFields).await()
            } else {
                docRef.set(
                    mutableFields + mapOf(
                        "userId" to userId,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun removeUniversity(userId: String, universityId: String): Result<Unit> {
        val docPath = "users/$userId/shortlist/$universityId"
        return try {
            checkUserMatches(userId)
            require(universityId.isNotBlank()) { "University ID must not be blank" }
            db.collection("users").document(userId)
                .collection("shortlist").document(universityId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    fun observeRoadmap(userId: String): Flow<List<RoadmapStageEntity>> = flow {
        checkUserMatches(userId)
        val path = "users/$userId/roadmap_stages"
        emitAll(
            db.collection("users").document(userId).collection("roadmap_stages")
                .orderBy("stageNumber", Query.Direction.ASCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        RoadmapStageEntity::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    suspend fun saveRoadmapStages(userId: String, stages: List<RoadmapStageEntity>): Result<Unit> {
        val collectionPath = "users/$userId/roadmap_stages"
        return try {
            checkUserMatches(userId)
            val colRef = db.collection("users").document(userId).collection("roadmap_stages")
            val existingDocs = colRef.get().await().documents.associateBy { it.id }

            val batch = db.batch()
            stages.take(8).forEach { stage ->
                val stageNum = stage.stageNumber.coerceIn(1L, 8L)
                val docId = "stage_$stageNum"
                val docRef = colRef.document(docId)
                val safeTasks = stage.tasks.map { it.trim() }.filter { it.isNotEmpty() }.take(20)
                val safeCompleted = stage.completedTasks.filter { it in safeTasks }.take(20)
                val mutableFields = mapOf(
                    "stageNumber" to stageNum,
                    "title" to stage.title.trim().ifBlank { "Stage $stageNum" }.take(150),
                    "summary" to stage.summary.trim().take(600),
                    "timeline" to stage.timeline.trim().take(120),
                    "tasks" to safeTasks,
                    "completedTasks" to safeCompleted,
                    "completed" to (safeTasks.isNotEmpty() && safeCompleted.size == safeTasks.size || stage.completed),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (existingDocs.containsKey(docId)) {
                    batch.update(docRef, mutableFields)
                } else {
                    batch.set(
                        docRef,
                        mutableFields + mapOf(
                            "userId" to userId,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, collectionPath)
            Result.failure(e)
        }
    }

    suspend fun toggleRoadmapTask(
        userId: String,
        stage: RoadmapStageEntity,
        taskLabel: String
    ): Result<Unit> {
        val stageId = stage.id.ifBlank { "stage_${stage.stageNumber}" }
        val docPath = "users/$userId/roadmap_stages/$stageId"
        return try {
            checkUserMatches(userId)
            val updatedCompletedTasks = if (taskLabel in stage.completedTasks) {
                stage.completedTasks - taskLabel
            } else {
                (stage.completedTasks + taskLabel).distinct().take(20)
            }
            val isNowCompleted = stage.tasks.isNotEmpty() &&
                stage.tasks.all { it in updatedCompletedTasks }

            db.collection("users").document(userId)
                .collection("roadmap_stages").document(stageId)
                .update(
                    mapOf(
                        "completedTasks" to updatedCompletedTasks,
                        "completed" to isNowCompleted,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    fun observeLeads(userId: String): Flow<List<CounsellingLead>> = flow {
        checkUserMatches(userId)
        val path = "users/$userId/leads"
        emitAll(
            db.collection("users").document(userId).collection("leads")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CounsellingLead::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    suspend fun submitLead(userId: String, lead: CounsellingLead): Result<Unit> {
        var docPath = "users/$userId/leads"
        return try {
            checkUserMatches(userId)
            require(lead.consentGiven) { "Student consent is required before saving counselling inquiry." }
            require(lead.studentName.trim().isNotEmpty()) { "Student name is required." }
            require(lead.phone.trim().length >= 6) { "Valid phone number is required." }
            require(lead.email.trim().length >= 3) { "Valid email address is required." }

            val userLeadRef = db.collection("users").document(userId).collection("leads").document()
            val topLeadRef = db.collection("leads").document(userLeadRef.id)
            docPath = userLeadRef.path

            val safeName = lead.studentName.trim().take(100)
            val safePhone = lead.phone.trim().take(30)
            val safeEmail = lead.email.trim().take(150)
            val safeQual = lead.academicQualification.trim().take(120)
            val safeSpec = lead.specialization.trim().take(120)
            val safeCgpa = lead.cgpaOrPercentage.trim().take(40)
            val safeBacklogs = lead.backlogs.trim().take(40)
            val safeCourse = lead.preferredCourse.trim().take(120)
            val safeCountry = lead.preferredCountry.trim().take(80)
            val safeBudget = lead.budgetInr.trim().take(60)
            val safeEnglish = lead.englishTest.trim().take(60)
            val safeIntake = lead.intendedIntake.trim().take(60)
            val safeInterest = lead.counsellingInterest.trim().take(500)

            val userLeadPayload = mapOf(
                "userId" to userId,
                "studentName" to safeName,
                "phone" to safePhone,
                "email" to safeEmail,
                "academicQualification" to safeQual,
                "specialization" to safeSpec,
                "cgpaOrPercentage" to safeCgpa,
                "backlogs" to safeBacklogs,
                "preferredCourse" to safeCourse,
                "preferredCountry" to safeCountry,
                "budgetInr" to safeBudget,
                "englishTest" to safeEnglish,
                "intendedIntake" to safeIntake,
                "counsellingInterest" to safeInterest,
                "leadStatus" to "New",
                "consentGiven" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            val managedLeadPayload = mapOf(
                "studentId" to userId,
                "assignedEmployeeId" to "",
                "assignedEmployeeName" to "",
                "studentName" to safeName,
                "phone" to safePhone,
                "email" to safeEmail,
                "academicQualification" to safeQual,
                "specialization" to safeSpec,
                "cgpaOrPercentage" to safeCgpa,
                "backlogs" to safeBacklogs,
                "preferredCourse" to safeCourse,
                "preferredCountry" to safeCountry,
                "budgetInr" to safeBudget,
                "englishTest" to safeEnglish,
                "intendedIntake" to safeIntake,
                "counsellingInterest" to safeInterest,
                "leadStatus" to "New",
                "followUpRemarks" to "",
                "contactHistory" to emptyList<String>(),
                "nextFollowUpDate" to "",
                "consentGiven" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            val batch = db.batch()
            batch.set(userLeadRef, userLeadPayload)
            batch.set(topLeadRef, managedLeadPayload)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    private fun logStreamErrorIfActive(
        error: Throwable,
        operationType: OperationType,
        path: String,
        userId: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == userId) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
    }

    private fun buildSafeDocId(raw: String): String {
        val sanitized = raw.lowercase()
            .replace(Regex("[^a-z0-9_\\-]+"), "_")
            .trim('_')
            .take(80)
        return sanitized.ifBlank { "item_${System.currentTimeMillis()}" }
    }
}
