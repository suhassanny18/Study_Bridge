package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.StudyBridzAiService
import com.example.data.StudyBridzCatalog
import com.example.data.StudyBridzRepository
import com.example.data.UniversityRecommendationBatch
import com.example.model.BudgetBreakdownReport
import com.example.model.ChatMessageEntity
import com.example.model.CounsellingLead
import com.example.model.RoadmapStageEntity
import com.example.model.SavedUniversity
import com.example.model.StudentProfile
import com.example.model.UiState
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

private const val TAG = "StudyBridzVM"
private const val STOP_TIMEOUT_MILLIS = 5000L

class StudyBridzViewModel(
    private val repository: StudyBridzRepository,
    private val aiService: StudyBridzAiService,
    private val currentUserId: String,
    private val defaultDisplayName: String,
    private val defaultEmail: String
) : ViewModel() {

    val profileState: StateFlow<UiState<StudentProfile>> = repository.observeProfile(currentUserId)
        .map<StudentProfile?, UiState<StudentProfile>> { loaded ->
            UiState.Success(
                loaded ?: StudentProfile(
                    userId = currentUserId,
                    studentName = defaultDisplayName,
                    email = defaultEmail
                )
            )
        }
        .unwrapFirestoreErrors("Failed to load student profile")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val messagesState: StateFlow<UiState<List<ChatMessageEntity>>> = repository.observeMessages(currentUserId)
        .map<List<ChatMessageEntity>, UiState<List<ChatMessageEntity>>> { UiState.Success(it) }
        .unwrapFirestoreErrors("Failed to load conversation history")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val shortlistState: StateFlow<UiState<List<SavedUniversity>>> = repository.observeShortlist(currentUserId)
        .map<List<SavedUniversity>, UiState<List<SavedUniversity>>> { UiState.Success(it) }
        .unwrapFirestoreErrors("Failed to load shortlisted universities")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val roadmapState: StateFlow<UiState<List<RoadmapStageEntity>>> = repository.observeRoadmap(currentUserId)
        .map<List<RoadmapStageEntity>, UiState<List<RoadmapStageEntity>>> { list ->
            UiState.Success(if (list.isEmpty()) StudyBridzCatalog.defaultRoadmapStages() else list)
        }
        .unwrapFirestoreErrors("Failed to load roadmap")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val leadsState: StateFlow<UiState<List<CounsellingLead>>> = repository.observeLeads(currentUserId)
        .map<List<CounsellingLead>, UiState<List<CounsellingLead>>> { UiState.Success(it) }
        .unwrapFirestoreErrors("Failed to load saved inquiries")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    private val _streamingReply = MutableStateFlow<String?>(null)
    val streamingReply: StateFlow<String?> = _streamingReply.asStateFlow()

    private val _isSendingChat = MutableStateFlow(false)
    val isSendingChat: StateFlow<Boolean> = _isSendingChat.asStateFlow()

    private val _aiRecommendationsState = MutableStateFlow<UiState<UniversityRecommendationBatch>?>(null)
    val aiRecommendationsState: StateFlow<UiState<UniversityRecommendationBatch>?> = _aiRecommendationsState.asStateFlow()

    private val _budgetReportState = MutableStateFlow<UiState<BudgetBreakdownReport>?>(null)
    val budgetReportState: StateFlow<UiState<BudgetBreakdownReport>?> = _budgetReportState.asStateFlow()

    private val _isGeneratingRoadmap = MutableStateFlow(false)
    val isGeneratingRoadmap: StateFlow<Boolean> = _isGeneratingRoadmap.asStateFlow()

    private val _isSyncingProfile = MutableStateFlow(false)
    val isSyncingProfile: StateFlow<Boolean> = _isSyncingProfile.asStateFlow()

    private val _isSavingProfile = MutableStateFlow(false)
    val isSavingProfile: StateFlow<Boolean> = _isSavingProfile.asStateFlow()

    private val _isSubmittingLead = MutableStateFlow(false)
    val isSubmittingLead: StateFlow<Boolean> = _isSubmittingLead.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _lastSubmittedLead = MutableStateFlow<CounsellingLead?>(null)
    val lastSubmittedLead: StateFlow<CounsellingLead?> = _lastSubmittedLead.asStateFlow()

    fun dismissBanner() {
        _statusBanner.value = null
    }

    fun sendChatMessage(rawText: String) {
        val text = rawText.trim()
        if (text.isEmpty() || _isSendingChat.value) return

        viewModelScope.launch {
            _isSendingChat.value = true
            _statusBanner.value = null
            val currentMessages = (messagesState.value as? UiState.Success)?.data.orEmpty()
            val currentProfile = (profileState.value as? UiState.Success)?.data

            try {
                val now = System.currentTimeMillis()
                // Seed initial greeting if this is the first turn in the conversation
                val seededHistory = if (currentMessages.isEmpty()) {
                    repository.addMessage(
                        userId = currentUserId,
                        role = "model",
                        text = StudyBridzCatalog.INITIAL_COUNSELLOR_MESSAGE,
                        timestampMs = now - 10L
                    ).onFailure {
                        _statusBanner.value = it.localizedMessage ?: "Failed to save greeting."
                    }
                    listOf(
                        ChatMessageEntity(
                            userId = currentUserId,
                            role = "model",
                            text = StudyBridzCatalog.INITIAL_COUNSELLOR_MESSAGE,
                            timestampMs = now - 10L
                        )
                    )
                } else {
                    currentMessages
                }

                repository.addMessage(
                    userId = currentUserId,
                    role = "user",
                    text = text,
                    timestampMs = now
                ).onFailure { err ->
                    _statusBanner.value = err.localizedMessage ?: "Could not save message."
                }

                var finalReply = ""
                aiService.sendChatMessageStream(seededHistory, currentProfile, text).collect { partial ->
                    finalReply = partial
                    _streamingReply.value = partial
                }

                if (finalReply.isNotBlank()) {
                    repository.addMessage(
                        userId = currentUserId,
                        role = "model",
                        text = finalReply,
                        timestampMs = System.currentTimeMillis()
                    ).onFailure { err ->
                        _statusBanner.value = err.localizedMessage ?: "Reply received, but failed to save."
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _statusBanner.value = aiService.mapAiError(e)
            } finally {
                _streamingReply.value = null
                _isSendingChat.value = false
            }
        }
    }

    fun startNewChatSession() {
        if (_isSendingChat.value) return
        viewModelScope.launch {
            repository.clearMessages(currentUserId)
                .onSuccess { _statusBanner.value = "Started a fresh counselling session." }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to reset chat." }
        }
    }

    fun syncProfileFromConversation() {
        val currentMessages = (messagesState.value as? UiState.Success)?.data.orEmpty()
        if (currentMessages.isEmpty()) {
            _statusBanner.value = "Share a few details in chat first so I can extract your profile."
            return
        }
        val currentProfile = (profileState.value as? UiState.Success)?.data ?: StudentProfile(
            userId = currentUserId,
            studentName = defaultDisplayName,
            email = defaultEmail
        )
        viewModelScope.launch {
            _isSyncingProfile.value = true
            try {
                val updated = aiService.extractProfileFromConversation(currentMessages, currentProfile)
                repository.saveProfile(currentUserId, updated)
                    .onSuccess { _statusBanner.value = "Profile synced from your counselling chat." }
                    .onFailure { _statusBanner.value = it.localizedMessage ?: "Could not save extracted profile." }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _statusBanner.value = aiService.mapAiError(e)
            } finally {
                _isSyncingProfile.value = false
            }
        }
    }

    fun saveStudentProfile(profile: StudentProfile, onSaved: () -> Unit = {}) {
        if (_isSavingProfile.value) return
        viewModelScope.launch {
            _isSavingProfile.value = true
            try {
                repository.saveProfile(currentUserId, profile)
                    .onSuccess {
                        _statusBanner.value = "Student profile saved."
                        onSaved()
                    }
                    .onFailure {
                        _statusBanner.value = it.localizedMessage ?: "Failed to save profile."
                    }
            } finally {
                _isSavingProfile.value = false
            }
        }
    }

    fun generateUniversityRecommendations(focusQuery: String) {
        val currentProfile = (profileState.value as? UiState.Success)?.data
        viewModelScope.launch {
            _aiRecommendationsState.value = UiState.Loading
            try {
                val batch = aiService.generateUniversityRecommendations(currentProfile, focusQuery)
                _aiRecommendationsState.value = UiState.Success(batch)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _aiRecommendationsState.value = UiState.Error(aiService.mapAiError(e))
            }
        }
    }

    fun shortlistUniversity(university: SavedUniversity) {
        viewModelScope.launch {
            repository.saveUniversity(currentUserId, university)
                .onSuccess { _statusBanner.value = "Saved ${university.universityName} to your shortlist." }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to shortlist university." }
        }
    }

    fun removeShortlistedUniversity(universityId: String) {
        viewModelScope.launch {
            repository.removeUniversity(currentUserId, universityId)
                .onSuccess { _statusBanner.value = "Removed from shortlist." }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to remove university." }
        }
    }

    fun generateBudgetAndScholarships(country: String, course: String) {
        val currentProfile = (profileState.value as? UiState.Success)?.data
        viewModelScope.launch {
            _budgetReportState.value = UiState.Loading
            try {
                val report = aiService.generateBudgetAndScholarships(currentProfile, country, course)
                _budgetReportState.value = UiState.Success(report)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _budgetReportState.value = UiState.Error(aiService.mapAiError(e))
            }
        }
    }

    fun generatePersonalizedRoadmap() {
        val currentProfile = (profileState.value as? UiState.Success)?.data
        viewModelScope.launch {
            _isGeneratingRoadmap.value = true
            try {
                val generated = aiService.generatePersonalizedRoadmap(currentProfile)
                repository.saveRoadmapStages(currentUserId, generated)
                    .onSuccess { _statusBanner.value = "Personalized 8-stage roadmap updated." }
                    .onFailure { _statusBanner.value = it.localizedMessage ?: "Could not save roadmap." }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _statusBanner.value = aiService.mapAiError(e)
            } finally {
                _isGeneratingRoadmap.value = false
            }
        }
    }

    fun toggleRoadmapTask(stage: RoadmapStageEntity, taskLabel: String) {
        viewModelScope.launch {
            val currentList = (roadmapState.value as? UiState.Success)?.data ?: StudyBridzCatalog.defaultRoadmapStages()
            // If stages haven't been persisted to Firestore yet (no doc ID), save them first.
            if (stage.id.isBlank()) {
                val updatedStages = currentList.map { item ->
                    if (item.stageNumber == stage.stageNumber) {
                        val nextCompleted = if (taskLabel in item.completedTasks) {
                            item.completedTasks - taskLabel
                        } else {
                            (item.completedTasks + taskLabel).distinct()
                        }
                        item.copy(
                            completedTasks = nextCompleted,
                            completed = item.tasks.isNotEmpty() && item.tasks.all { it in nextCompleted }
                        )
                    } else item
                }
                repository.saveRoadmapStages(currentUserId, updatedStages)
                    .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to save roadmap progress." }
            } else {
                repository.toggleRoadmapTask(currentUserId, stage, taskLabel)
                    .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to update task." }
            }
        }
    }

    fun submitCounsellingLead(lead: CounsellingLead) {
        if (_isSubmittingLead.value) return
        viewModelScope.launch {
            _isSubmittingLead.value = true
            try {
                repository.submitLead(currentUserId, lead)
                    .onSuccess {
                        _lastSubmittedLead.value = lead.copy(leadStatus = "New")
                        _statusBanner.value = "Counselling inquiry saved for Study Bridz review."
                    }
                    .onFailure {
                        _statusBanner.value = it.localizedMessage ?: "Failed to submit counselling inquiry."
                    }
            } finally {
                _isSubmittingLead.value = false
            }
        }
    }

    private fun <T> Flow<UiState<T>>.unwrapFirestoreErrors(fallbackMsg: String): Flow<UiState<T>> =
        catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, fallbackMsg, rootError)
            emit(UiState.Error(rootError.localizedMessage ?: fallbackMsg))
        }
}
