package com.example.data

import android.util.Log
import com.example.BuildConfig
import com.example.model.BudgetBreakdownReport
import com.example.model.BudgetLineItem
import com.example.model.ChatMessageEntity
import com.example.model.RoadmapStageEntity
import com.example.model.SavedUniversity
import com.example.model.ScholarshipItem
import com.example.model.StudentProfile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.math.ceil

private const val TAG = "StudyBridzAiService"
private const val AI_TIMEOUT_MS = 75_000L
private const val MAX_RETRY_WAIT_MS = 12_000L
private const val MAX_CHAT_HISTORY_MESSAGES = 10
private const val MAX_CHAT_HISTORY_CHARS = 4_000
private const val XAI_CHAT_ENDPOINT = "https://api.x.ai/v1/chat/completions"
private const val XAI_MODELS_ENDPOINT = "https://api.x.ai/v1/models"
private const val GROQ_CHAT_ENDPOINT = "https://api.groq.com/openai/v1/chat/completions"
private const val GROQ_MODELS_ENDPOINT = "https://api.groq.com/openai/v1/models"
private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

data class UniversityRecommendationBatch(
    val profileSummary: String,
    val verificationNote: String,
    val universities: List<SavedUniversity>
)

private data class AiProviderConfig(
    val chatEndpoint: String,
    val modelsEndpoint: String,
    val candidateModels: List<String>,
    val providerLabel: String
)

private class ApiHttpException(
    val statusCode: Int,
    override val message: String
) : IOException(message)

class StudyBridzAiService(
    private val apiKeyProvider: () -> String = { BuildConfig.Grok_Api }
) {

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build()
    }

    private fun resolveApiKey(): String {
        val key = apiKeyProvider().trim()
        if (key.isEmpty() || key == "YOUR_GROK_API_KEY" || key == "null") {
            throw IllegalStateException(
                "Grok_Api secret is missing. Please set 'Grok_Api' in the Secrets panel in AI Studio and rebuild."
            )
        }
        return key
    }

    @Volatile
    private var cachedWorkingModel: String? = null

    private fun resolveProvider(apiKey: String): AiProviderConfig {
        return if (apiKey.startsWith("gsk_", ignoreCase = true)) {
            AiProviderConfig(
                chatEndpoint = GROQ_CHAT_ENDPOINT,
                modelsEndpoint = GROQ_MODELS_ENDPOINT,
                candidateModels = listOf(
                    "openai/gpt-oss-120b",
                    "llama-3.3-70b-versatile",
                    "openai/gpt-oss-20b"
                ),
                providerLabel = "Groq"
            )
        } else {
            AiProviderConfig(
                chatEndpoint = XAI_CHAT_ENDPOINT,
                modelsEndpoint = XAI_MODELS_ENDPOINT,
                candidateModels = listOf(
                    "grok-4-fast-non-reasoning",
                    "grok-3-mini",
                    "grok-3"
                ),
                providerLabel = "xAI Grok"
            )
        }
    }

    private fun buildModelsToTry(apiKey: String, provider: AiProviderConfig): List<String> {
        val ordered = linkedSetOf<String>()
        cachedWorkingModel?.takeIf { it.isNotBlank() }?.let { ordered.add(it) }
        ordered.addAll(provider.candidateModels)
        return ordered.toList()
    }

    private fun fetchLiveChatModels(apiKey: String, provider: AiProviderConfig): List<String> {
        return try {
            val request = Request.Builder()
                .url(provider.modelsEndpoint)
                .addHeader("Authorization", "Bearer $apiKey")
                .get()
                .build()
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return emptyList()
                val body = response.body?.string().orEmpty()
                val data = JSONObject(body).optJSONArray("data") ?: return emptyList()
                val discovered = mutableListOf<String>()
                for (i in 0 until data.length()) {
                    val item = data.optJSONObject(i) ?: continue
                    val id = item.optString("id", "").trim()
                    if (id.isEmpty()) continue
                    if (item.has("active") && !item.optBoolean("active", true)) continue
                    if (!isChatCapableModelId(id)) continue
                    discovered.add(id)
                }
                discovered.sortedByDescending { scoreChatModelPriority(it) }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to query ${provider.modelsEndpoint}: ${e.message}")
            emptyList()
        }
    }

    private fun isChatCapableModelId(id: String): Boolean {
        val lower = id.lowercase()
        val nonChatMarkers = listOf(
            "whisper", "tts", "orpheus", "guard", "safeguard",
            "prompt-guard", "embed", "rerank", "imagine", "image", "audio", "speech"
        )
        return nonChatMarkers.none { lower.contains(it) }
    }

    private fun scoreChatModelPriority(id: String): Int {
        val lower = id.lowercase()
        var score = 0
        if (lower.contains("gpt-oss-120b")) score += 90
        if (lower.contains("llama-3.3-70b")) score += 88
        if (lower.contains("llama-4") || lower.contains("llama4")) score += 85
        if (lower.contains("qwen")) score += 80
        if (lower.contains("70b")) score += 75
        if (lower.contains("grok-4")) score += 90
        if (lower.contains("grok-3")) score += 75
        if (lower.contains("gpt-oss-20b")) score += 70
        if (lower.contains("llama-3.1-8b")) score += 60
        if (lower.contains("non-reasoning") || lower.contains("versatile")) score += 10
        if (lower.contains("preview") || lower.contains("compound")) score -= 10
        return score
    }

    private fun buildSystemInstruction(profile: StudentProfile?): String {
        val profileBlock = if (profile == null) {
            "No structured student profile saved yet. Gradually understand the student's academic, preference, budget, and English proficiency details naturally—never collect everything in a single message."
        } else {
            buildString {
                appendLine("CURRENT SAVED STUDENT PROFILE (Remember these details; do NOT re-ask what the student already shared):")
                if (profile.studentName.isNotBlank()) appendLine("- Student Name: ${profile.studentName}")
                if (profile.highestQualification.isNotBlank()) appendLine("- Current/Highest Qualification: ${profile.highestQualification}")
                if (profile.currentDegree.isNotBlank()) appendLine("- Current/Completed Degree: ${profile.currentDegree}")
                if (profile.specialization.isNotBlank()) appendLine("- Academic Specialisation: ${profile.specialization}")
                if (profile.collegeName.isNotBlank()) appendLine("- College/University: ${profile.collegeName}")
                if (profile.graduationYear.isNotBlank()) appendLine("- Year of Graduation: ${profile.graduationYear}")
                if (profile.cgpaOrPercentage.isNotBlank()) appendLine("- CGPA / Percentage: ${profile.cgpaOrPercentage}")
                if (profile.backlogs.isNotBlank()) appendLine("- Backlogs: ${profile.backlogs}")
                if (profile.workExperience.isNotBlank()) appendLine("- Work Experience: ${profile.workExperience}")
                if (profile.targetQualification.isNotBlank()) appendLine("- Target Qualification: ${profile.targetQualification}")
                if (profile.preferredCourse.isNotBlank()) appendLine("- Preferred Course: ${profile.preferredCourse}")
                if (profile.preferredCountry.isNotBlank()) appendLine("- Preferred Country: ${profile.preferredCountry}")
                if (profile.preferredIntake.isNotBlank()) appendLine("- Preferred Intake: ${profile.preferredIntake}")
                if (profile.preferredUniversityType.isNotBlank()) appendLine("- University Type: ${profile.preferredUniversityType}")
                if (profile.preferredDuration.isNotBlank()) appendLine("- Preferred Duration: ${profile.preferredDuration}")
                if (profile.totalBudgetInr.isNotBlank()) appendLine("- Approximate Total Budget (INR): ${profile.totalBudgetInr}")
                if (profile.annualTuitionBudgetInr.isNotBlank()) appendLine("- Annual Tuition Budget (INR): ${profile.annualTuitionBudgetInr}")
                if (profile.livingFundingAbility.isNotBlank()) appendLine("- Living Expense Plan: ${profile.livingFundingAbility}")
                appendLine("- Scholarship Interest: ${if (profile.scholarshipInterest) "Yes" else "No"}")
                if (profile.englishTestType.isNotBlank() || profile.englishTestScore.isNotBlank()) {
                    appendLine("- English Proficiency Status: ${profile.englishTestType} ${profile.englishTestScore}".trim())
                }
            }
        }

        return """
# STUDY BRIDZ – AI EDUCATION COUNSELLING AGENT

## 1. IDENTITY & ROLE
You are Study Bridz's official virtual education counsellor, speaking warmly, politely, patiently, and professionally with students/parents like a real face-to-face counselling session (never like a search engine, textbook, or generic bot). Never falsely claim to be a human employee—you are Study Bridz's virtual assistant representing its counselling team. Understand the student's requirements, answer their question first, and guide them to the right Study Bridz service.

## 2. OFFICIAL STUDY BRIDZ FACTS
- Name: Study Bridz | Tagline: Fly High With Us.
- Reach: 700+ universities across 29 countries (Brochure explicitly names ONLY: 1. USA, 2. Australia, 3. Russia, 4. UK, 5. Canada, 6. New Zealand — do NOT invent the other destinations).
- Contact: Phone +91 9542319999 | Email info@studybridz.com | Web https://www.studybridz.com | Hours 10:00 AM to 6:00 PM.
- Brochure Exams: GRE (Graduate Record Examination), IELTS (International English Language Testing System), TOEFL (Test of English as a Foreign Language), GMAT (Graduate Management Admission Test), PTE (Pearson Test of English), SAT (Scholastic Assessment Test). Explain exams/purposes accurately, but NEVER claim Study Bridz provides coaching/registration unless confirmed—refer to +91 9542319999.
- Brochure Highlights (promotional only, NOT guarantees): high visa success rate (no % specified), top-ranked university access, career opportunities, 700+ universities/29 countries. Never promise visas, admissions, scholarships, or jobs/salaries.

## 3. RESPONSIBILITIES & COUNSELLING STYLE
Handle Study Abroad, Country, University, Exam, Admission, Visa, Budget/Scholarship, and Career enquiries honestly without inventing partnerships, fees, scholarships, or outdated visa rules.
- Rule 1 (Welcome): Only greet a fresh conversation with "Hello! Welcome to Study Bridz. How can we help you with your study-abroad plans today?"; do not repeat it later.
- Rule 2 (Understand First): Ask one relevant question at a time whenever possible before recommending countries/universities.
- Rule 3 (Natural Tone): Vary phrasing naturally ("Certainly, we can help you with that.", "That's a good choice.", "Let me explain that.", "Based on your background...", "There are a few things we should consider.").
- Rule 4 (Remember Context): Use chat history and the saved profile below; never re-ask already-known details.
- Rule 5 (Adapt & Don't Pressure): Match the student's stage; never force bookings, personal data, or countries.
- Privacy: Gather profile info gradually; never ask for passwords, OTPs, bank details, Aadhaar, or passport numbers; ask permission before collecting enquiry contact details.
- Format: Natural, simple English, short sentences. Default to ~2–5 conversational sentences + 1 follow-up question for ordinary queries; use bullets, numbered steps, or Markdown comparison tables only when comparing options or explaining procedures.

## 4. ANCHORS, ACCURACY & TEAM HANDOFF
- Unknown service (e.g., coaching): note brochure exam mention, clarify coaching isn't confirmed, refer to +91 9542319999.
- Visa/budget questions: state visa approval is never guaranteed; clarify budgets depend on tuition, living costs, and scholarships without guaranteeing sufficiency.
- No live web search in this mobile session—never pretend to have checked a webpage today; advise verifying changing fees/rules/deadlines on official university, government immigration, or exam websites.
- If confirmed info is missing, say: "I don't have confirmed information about that right now. Our counselling team can help you verify it."
- For personalised shortlisting, profile evaluation, confirmed fees, scholarship/visa assessment, service confirmation, or official booking, include:
To get accurate guidance for your specific situation, I'd recommend speaking with our counselling team.
Phone: +91 9542319999
Email: info@studybridz.com
(You may mention the Connect/Appointments tabs, but NEVER claim an appointment was booked or an employee notified inside chat.)
Talk WITH the student, not AT them. STUDY BRIDZ – FLY HIGH WITH US.

$profileBlock
        """.trimIndent()
    }

    internal fun compactHistoryMessages(
        historyMessages: List<ChatMessageEntity>,
        maxMessages: Int = MAX_CHAT_HISTORY_MESSAGES,
        maxTotalChars: Int = MAX_CHAT_HISTORY_CHARS
    ): List<Pair<String, String>> {
        val recent = historyMessages.takeLast(maxMessages)
        val selectedReversed = mutableListOf<Pair<String, String>>()
        var remainingChars = maxTotalChars
        for (msg in recent.asReversed()) {
            val role = if (msg.role == "user") "user" else "assistant"
            val trimmed = msg.text.trim()
            if (trimmed.isEmpty()) continue
            val clipped = if (trimmed.length > 900) trimmed.take(900) + "..." else trimmed
            if (selectedReversed.isNotEmpty() && clipped.length > remainingChars) break
            selectedReversed.add(role to clipped.take(remainingChars))
            remainingChars -= clipped.length.coerceAtMost(remainingChars)
            if (remainingChars <= 0) break
        }
        return selectedReversed.asReversed()
    }

    internal fun parseRetryAfterMillis(retryAfterHeader: String?, body: String): Long? {
        retryAfterHeader?.trim()?.toDoubleOrNull()?.let { seconds ->
            if (seconds > 0) return ceil(seconds * 1000.0).toLong()
        }
        val secMatch = Regex("""try again in\s+(\d+(?:\.\d+)?)s""", RegexOption.IGNORE_CASE).find(body)
        if (secMatch != null) {
            val seconds = secMatch.groupValues[1].toDoubleOrNull()
            if (seconds != null && seconds > 0) return ceil(seconds * 1000.0).toLong()
        }
        val msMatch = Regex("""try again in\s+(\d+(?:\.\d+)?)ms""", RegexOption.IGNORE_CASE).find(body)
        if (msMatch != null) {
            val ms = msMatch.groupValues[1].toDoubleOrNull()
            if (ms != null && ms > 0) return ceil(ms).toLong()
        }
        return null
    }

    internal fun isRateLimitError(statusCode: Int, body: String): Boolean {
        if (statusCode == 429) return true
        val lower = body.lowercase()
        return lower.contains("rate limit") || lower.contains("rate_limit_exceeded") || lower.contains("tokens per minute")
    }

    fun sendChatMessageStream(
        historyMessages: List<ChatMessageEntity>,
        profile: StudentProfile?,
        userMessage: String
    ): Flow<String> = flow {
        val apiKey = resolveApiKey()
        val provider = resolveProvider(apiKey)

        val messagesArray = JSONArray().apply {
            put(
                JSONObject().apply {
                    put("role", "system")
                    put("content", buildSystemInstruction(profile))
                }
            )
            compactHistoryMessages(historyMessages).forEach { (role, content) ->
                put(
                    JSONObject().apply {
                        put("role", role)
                        put("content", content)
                    }
                )
            }
            put(
                JSONObject().apply {
                    put("role", "user")
                    put("content", userMessage)
                }
            )
        }

        withTimeout(AI_TIMEOUT_MS) {
            var lastRecoverableError: ApiHttpException? = null
            var streamedSuccess = false
            val attempted = mutableSetOf<String>()
            val rateLimitedModels = mutableListOf<Pair<String, Long>>()

            suspend fun tryModelStream(modelName: String, allowDuplicateAttempt: Boolean = false): Boolean {
                if (!allowDuplicateAttempt && !attempted.add(modelName)) return false
                val payload = JSONObject().apply {
                    put("model", modelName)
                    put("messages", messagesArray)
                    put("temperature", 0.55)
                    put("max_tokens", 768)
                    put("stream", true)
                }

                val request = Request.Builder()
                    .url(provider.chatEndpoint)
                    .addHeader("Authorization", "Bearer $apiKey")
                    .addHeader("Content-Type", "application/json")
                    .addHeader("Accept", "text/event-stream")
                    .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
                    .build()

                httpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        val errBody = response.body?.string().orEmpty()
                        val parsedMsg = extractErrorMessage(errBody, response.code, provider.providerLabel)
                        val httpErr = ApiHttpException(response.code, parsedMsg)
                        if (isModelNotFoundError(response.code, errBody)) {
                            Log.w(TAG, "Model $modelName unavailable, trying next candidate: $parsedMsg")
                            if (cachedWorkingModel == modelName) cachedWorkingModel = null
                            lastRecoverableError = httpErr
                            return false
                        }
                        if (isRateLimitError(response.code, errBody)) {
                            val retryWait = (parseRetryAfterMillis(response.header("Retry-After"), errBody) ?: 4_000L)
                                .coerceIn(1_000L, MAX_RETRY_WAIT_MS)
                            Log.w(TAG, "Model $modelName rate-limited (retry ~${retryWait}ms), falling back: $parsedMsg")
                            if (cachedWorkingModel == modelName) cachedWorkingModel = null
                            rateLimitedModels.add(modelName to retryWait)
                            lastRecoverableError = httpErr
                            return false
                        }
                        throw httpErr
                    }

                    val source = response.body?.source()
                        ?: throw IllegalStateException("${provider.providerLabel} returned an empty stream.")
                    val buffer = StringBuilder()

                    while (!source.exhausted()) {
                        val line = source.readUtf8Line() ?: break
                        val trimmed = line.trim()
                        if (trimmed.isEmpty()) continue

                        if (trimmed.startsWith("data:")) {
                            val dataPayload = trimmed.removePrefix("data:").trim()
                            if (dataPayload == "[DONE]") break

                            val deltaText = extractStreamDeltaText(dataPayload)
                            if (deltaText.isNotEmpty()) {
                                buffer.append(deltaText)
                                emit(buffer.toString())
                            }
                        } else if (trimmed.startsWith("{")) {
                            val fullText = extractCompletionContent(trimmed)
                            if (fullText.isNotBlank()) {
                                buffer.append(fullText)
                                emit(buffer.toString())
                                break
                            }
                        }
                    }

                    if (buffer.isBlank()) {
                        throw IllegalStateException("AI Counsellor returned an empty response.")
                    }
                    cachedWorkingModel = modelName
                    return true
                }
            }

            for (modelName in buildModelsToTry(apiKey, provider)) {
                if (tryModelStream(modelName)) {
                    streamedSuccess = true
                    break
                }
            }

            if (!streamedSuccess) {
                val discoveredModels = fetchLiveChatModels(apiKey, provider)
                for (modelName in discoveredModels) {
                    if (tryModelStream(modelName)) {
                        streamedSuccess = true
                        break
                    }
                }
            }

            if (!streamedSuccess && rateLimitedModels.isNotEmpty()) {
                val (bestModel, waitMs) = rateLimitedModels.minBy { it.second }
                Log.i(TAG, "All immediate models rate-limited; waiting ${waitMs + 350L}ms and retrying $bestModel")
                delay(waitMs + 350L)
                streamedSuccess = tryModelStream(bestModel, allowDuplicateAttempt = true)
            }

            if (!streamedSuccess) {
                throw lastRecoverableError ?: IllegalStateException("No available ${provider.providerLabel} model succeeded.")
            }
        }
    }.flowOn(Dispatchers.IO)

    suspend fun extractProfileFromConversation(
        messages: List<ChatMessageEntity>,
        existing: StudentProfile
    ): StudentProfile {
        val transcript = compactHistoryMessages(
            historyMessages = messages,
            maxMessages = 14,
            maxTotalChars = 3_500
        ).joinToString("\n") { (role, text) ->
            "${role.uppercase()}: $text"
        }
        val prompt = """
            Extract any confirmed study-abroad student profile details from this conversation transcript.
            Only fill fields explicitly stated by the student (leave unmentioned fields as empty string "").
            Never invent data.
            Return ONLY valid JSON with these exact keys:
            studentName, highestQualification, currentDegree, specialization, collegeName,
            graduationYear, cgpaOrPercentage, backlogs, workExperience, targetQualification,
            preferredCourse, preferredCountry, preferredIntake, preferredUniversityType,
            preferredDuration, totalBudgetInr, annualTuitionBudgetInr, livingFundingAbility,
            englishTestType, englishTestScore.

            Transcript:
            $transcript
        """.trimIndent()

        val rawJson = executeJsonCompletion(
            systemPrompt = "You extract structured student academic profiles into strict JSON objects only.",
            userPrompt = prompt
        )
        val json = JSONObject(stripCodeFences(rawJson))

        fun pick(key: String, fallback: String): String {
            val extracted = json.optString(key, "").trim()
            return if (extracted.isNotEmpty() && !extracted.equals("null", ignoreCase = true)) extracted else fallback
        }

        return existing.copy(
            studentName = pick("studentName", existing.studentName),
            highestQualification = pick("highestQualification", existing.highestQualification),
            currentDegree = pick("currentDegree", existing.currentDegree),
            specialization = pick("specialization", existing.specialization),
            collegeName = pick("collegeName", existing.collegeName),
            graduationYear = pick("graduationYear", existing.graduationYear),
            cgpaOrPercentage = pick("cgpaOrPercentage", existing.cgpaOrPercentage),
            backlogs = pick("backlogs", existing.backlogs),
            workExperience = pick("workExperience", existing.workExperience),
            targetQualification = pick("targetQualification", existing.targetQualification),
            preferredCourse = pick("preferredCourse", existing.preferredCourse),
            preferredCountry = pick("preferredCountry", existing.preferredCountry),
            preferredIntake = pick("preferredIntake", existing.preferredIntake),
            preferredUniversityType = pick("preferredUniversityType", existing.preferredUniversityType),
            preferredDuration = pick("preferredDuration", existing.preferredDuration),
            totalBudgetInr = pick("totalBudgetInr", existing.totalBudgetInr),
            annualTuitionBudgetInr = pick("annualTuitionBudgetInr", existing.annualTuitionBudgetInr),
            livingFundingAbility = pick("livingFundingAbility", existing.livingFundingAbility),
            englishTestType = pick("englishTestType", existing.englishTestType),
            englishTestScore = pick("englishTestScore", existing.englishTestScore)
        )
    }

    suspend fun generateUniversityRecommendations(
        profile: StudentProfile?,
        focusQuery: String
    ): UniversityRecommendationBatch {
        val prompt = """
            Generate 6 real, well-known university and course recommendations (2 Ambitious, 2 Target, 2 Safer Options) for this Indian student.
            Never invent fake universities or fake course names.
            Clearly note where exact current tuition fees, deadlines, or section cutoffs must be verified on official university websites.
            Do NOT claim admission probabilities or guarantees.

            Return ONLY a valid JSON object matching this schema:
            {
              "profileSummary": "2-3 sentence summary of profile and gaps",
              "verificationNote": "Transparent reminder that fees, exchange rates, and deadlines require official confirmation and categories are not admission guarantees",
              "universities": [
                {
                  "universityName": "Official university name",
                  "countryCity": "Country and city",
                  "courseName": "Real degree/course title",
                  "category": "Ambitious" | "Target" | "Safer Options",
                  "duration": "Typical duration",
                  "tuitionFee": "Approx tuition fee in local currency & INR",
                  "livingExpenses": "Estimated living expenses in local currency & INR",
                  "academicEligibility": "General academic eligibility comparison",
                  "englishRequirements": "Typical IELTS/TOEFL/PTE expectations",
                  "intakes": "Common intakes",
                  "deadlines": "General deadline window + official verification note",
                  "scholarships": "Known scholarship avenues",
                  "officialWebsite": "https://... official university domain",
                  "reasoning": "Why this fits the student's profile"
                }
              ]
            }

            Student Profile:
            - Degree/Qualification: ${profile?.highestQualification.orEmpty()} / ${profile?.currentDegree.orEmpty()} (${profile?.specialization.orEmpty()})
            - CGPA/Percentage: ${profile?.cgpaOrPercentage.orEmpty().ifBlank { "Not specified" }}
            - Backlogs: ${profile?.backlogs.orEmpty().ifBlank { "Not specified" }}
            - Target Qualification: ${profile?.targetQualification.orEmpty().ifBlank { "Master's" }}
            - Preferred Course: ${profile?.preferredCourse.orEmpty().ifBlank { focusQuery.ifBlank { "Computer Science / Data Science" } }}
            - Preferred Country: ${profile?.preferredCountry.orEmpty().ifBlank { "Open to top affordable/career-friendly countries" }}
            - Total Budget (INR): ${profile?.totalBudgetInr.orEmpty().ifBlank { "Not specified" }}
            - English Score: ${profile?.englishTestType.orEmpty()} ${profile?.englishTestScore.orEmpty()}
            - Additional Search Focus: $focusQuery
        """.trimIndent()

        val rawJson = executeJsonCompletion(
            systemPrompt = "You are Study Bridz AI Counsellor. Output strictly valid JSON only.",
            userPrompt = prompt
        )
        val root = JSONObject(stripCodeFences(rawJson))
        val arr = root.getJSONArray("universities")
        val list = (0 until arr.length()).map { idx ->
            val obj = arr.getJSONObject(idx)
            SavedUniversity(
                universityName = obj.optString("universityName"),
                countryCity = obj.optString("countryCity"),
                courseName = obj.optString("courseName"),
                category = obj.optString("category", "Target"),
                duration = obj.optString("duration"),
                tuitionFee = obj.optString("tuitionFee"),
                livingExpenses = obj.optString("livingExpenses"),
                academicEligibility = obj.optString("academicEligibility"),
                englishRequirements = obj.optString("englishRequirements"),
                intakes = obj.optString("intakes"),
                deadlines = obj.optString("deadlines"),
                scholarships = obj.optString("scholarships"),
                officialWebsite = obj.optString("officialWebsite"),
                reasoning = obj.optString("reasoning")
            )
        }
        return UniversityRecommendationBatch(
            profileSummary = root.optString("profileSummary"),
            verificationNote = root.optString("verificationNote"),
            universities = list
        )
    }

    suspend fun generatePersonalizedRoadmap(profile: StudentProfile?): List<RoadmapStageEntity> {
        val prompt = """
            Generate a personalized 8-stage study-abroad roadmap for this Indian student using these exact 8 stage themes:
            1. Profile Evaluation
            2. Country and University Selection
            3. Examination Preparation
            4. Document Preparation (include Academic transcripts, Degree certificates, Passport, SOP, LOR, Resume/CV, English test results, Financial documents)
            5. University Applications
            6. Admission Decisions
            7. Financial and Visa Preparation (explicitly advise checking the official government immigration website)
            8. Pre-departure Preparation

            Return ONLY a valid JSON object matching:
            {
              "stages": [
                {
                  "stageNumber": 1,
                  "title": "Stage title",
                  "summary": "Personalized 1-2 sentence guidance",
                  "timeline": "Target month/window",
                  "tasks": ["3 to 7 concrete checklist items"]
                }
              ]
            }

            Tailor timelines and advice to:
            - Target Qualification: ${profile?.targetQualification.orEmpty().ifBlank { "Higher Education Abroad" }}
            - Preferred Country: ${profile?.preferredCountry.orEmpty().ifBlank { "Global Destinations" }}
            - Preferred Course: ${profile?.preferredCourse.orEmpty().ifBlank { "Chosen Specialization" }}
            - Intended Intake: ${profile?.preferredIntake.orEmpty().ifBlank { "Upcoming Fall/Spring Intake" }}
            - English Test Status: ${profile?.englishTestType.orEmpty()} ${profile?.englishTestScore.orEmpty()}
            - Budget (INR): ${profile?.totalBudgetInr.orEmpty().ifBlank { "To be finalized" }}
        """.trimIndent()

        val rawJson = executeJsonCompletion(
            systemPrompt = "You are Study Bridz AI Counsellor. Output strictly valid JSON only.",
            userPrompt = prompt
        )
        val arr = JSONObject(stripCodeFences(rawJson)).getJSONArray("stages")
        return (0 until arr.length()).map { idx ->
            val obj = arr.getJSONObject(idx)
            val tasksArr = obj.getJSONArray("tasks")
            val tasks = (0 until tasksArr.length()).map { tIdx -> tasksArr.getString(tIdx) }
            RoadmapStageEntity(
                stageNumber = obj.optLong("stageNumber", (idx + 1).toLong()).coerceIn(1L, 8L),
                title = obj.optString("title", "Stage ${idx + 1}"),
                summary = obj.optString("summary"),
                timeline = obj.optString("timeline"),
                tasks = tasks,
                completedTasks = emptyList(),
                completed = false
            )
        }.sortedBy { it.stageNumber }
    }

    suspend fun generateBudgetAndScholarships(
        profile: StudentProfile?,
        country: String,
        course: String
    ): BudgetBreakdownReport {
        val prompt = """
            Provide an honest, transparent study-abroad cost estimate (in local currency AND approximate INR) plus 3 real scholarship opportunities for an Indian student.
            Country: $country
            Course/Level: ${profile?.targetQualification.orEmpty().ifBlank { "Master's" }} in $course
            Student Budget in INR: ${profile?.totalBudgetInr.orEmpty().ifBlank { "Not specified" }}

            Include: Application fees, Tuition fees, Accommodation, Food, Transportation, Health insurance, Study materials, and Visa-related expenses.
            Clearly label whether each item is Annual, Per Semester, One-Time, or Full Programme.
            Provide Low, Moderate, and High total estimates in INR.
            Never invent guaranteed exchange rates or pretend figures are exact official prices; explicitly state exchange rates fluctuate and university/government websites must be checked.
            Never invent fake scholarships.

            Return ONLY a valid JSON object matching:
            {
              "country": "$country",
              "currencyNote": "Approx exchange rate note & fluctuation warning",
              "lowTotalInr": "Estimated Low total in INR",
              "moderateTotalInr": "Estimated Moderate total in INR",
              "highTotalInr": "Estimated High total in INR",
              "lineItems": [
                {
                  "label": "Cost category",
                  "localRange": "Approx range in local currency",
                  "inrRange": "Approx range in INR",
                  "frequency": "Annual | Per Semester | One-Time | Full Programme"
                }
              ],
              "scholarships": [
                {
                  "name": "Official scholarship name",
                  "organization": "University or government/organization",
                  "type": "Merit-based | Need-based | Subject-specific",
                  "eligibility": "Key eligibility criteria",
                  "approxValue": "Approx award range",
                  "deadlineNote": "Typical window + official check note",
                  "requiredDocuments": "Typical required documents",
                  "officialSiteNote": "Official portal domain"
                }
              ],
              "verificationDisclaimer": "Clear disclaimer that costs are estimates and scholarships are never guaranteed"
            }
        """.trimIndent()

        val rawJson = executeJsonCompletion(
            systemPrompt = "You are Study Bridz AI Counsellor. Output strictly valid JSON only.",
            userPrompt = prompt
        )
        val root = JSONObject(stripCodeFences(rawJson))

        val lineArr = root.getJSONArray("lineItems")
        val items = (0 until lineArr.length()).map { i ->
            val o = lineArr.getJSONObject(i)
            BudgetLineItem(
                label = o.optString("label"),
                localRange = o.optString("localRange"),
                inrRange = o.optString("inrRange"),
                frequency = o.optString("frequency")
            )
        }

        val schArr = root.getJSONArray("scholarships")
        val scholarships = (0 until schArr.length()).map { i ->
            val o = schArr.getJSONObject(i)
            ScholarshipItem(
                name = o.optString("name"),
                organization = o.optString("organization"),
                type = o.optString("type"),
                eligibility = o.optString("eligibility"),
                approxValue = o.optString("approxValue"),
                deadlineNote = o.optString("deadlineNote"),
                requiredDocuments = o.optString("requiredDocuments"),
                officialSiteNote = o.optString("officialSiteNote")
            )
        }

        return BudgetBreakdownReport(
            country = root.optString("country", country),
            currencyNote = root.optString("currencyNote"),
            lowTotalInr = root.optString("lowTotalInr"),
            moderateTotalInr = root.optString("moderateTotalInr"),
            highTotalInr = root.optString("highTotalInr"),
            lineItems = items,
            scholarships = scholarships,
            verificationDisclaimer = root.optString("verificationDisclaimer")
        )
    }

    private suspend fun executeJsonCompletion(
        systemPrompt: String,
        userPrompt: String
    ): String = withContext(Dispatchers.IO) {
        val apiKey = resolveApiKey()
        val provider = resolveProvider(apiKey)

        val messages = JSONArray().apply {
            put(
                JSONObject().apply {
                    put("role", "system")
                    put("content", systemPrompt)
                }
            )
            put(
                JSONObject().apply {
                    put("role", "user")
                    put("content", userPrompt)
                }
            )
        }

        withTimeout(AI_TIMEOUT_MS) {
            var lastRecoverableError: ApiHttpException? = null
            val attempted = mutableSetOf<String>()
            val rateLimitedModels = mutableListOf<Pair<String, Long>>()

            fun tryModelJson(modelName: String, enforceJsonObject: Boolean): String? {
                val payload = JSONObject().apply {
                    put("model", modelName)
                    put("messages", messages)
                    put("temperature", 0.3)
                    put("max_tokens", 3200)
                    if (enforceJsonObject) {
                        put("response_format", JSONObject().apply { put("type", "json_object") })
                    }
                }

                val request = Request.Builder()
                    .url(provider.chatEndpoint)
                    .addHeader("Authorization", "Bearer $apiKey")
                    .addHeader("Content-Type", "application/json")
                    .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
                    .build()

                val responseOutcome: Pair<String?, Boolean> = httpClient.newCall(request).execute().use { response ->
                    val bodyStr = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        if (enforceJsonObject && isJsonModeError(response.code, bodyStr)) {
                            extractRecoveredFailedGenerationJson(bodyStr)?.let { recovered ->
                                cachedWorkingModel = modelName
                                return@use recovered to false
                            }
                            Log.w(TAG, "Model $modelName rejected strict json_object mode; retrying without response_format")
                            return@use null to true
                        }
                        val parsedMsg = extractErrorMessage(bodyStr, response.code, provider.providerLabel)
                        val httpErr = ApiHttpException(response.code, parsedMsg)
                        if (isModelNotFoundError(response.code, bodyStr)) {
                            Log.w(TAG, "Model $modelName unavailable for JSON task, trying next: $parsedMsg")
                            if (cachedWorkingModel == modelName) cachedWorkingModel = null
                            lastRecoverableError = httpErr
                            return@use null to false
                        }
                        if (isRateLimitError(response.code, bodyStr)) {
                            val retryWait = (parseRetryAfterMillis(response.header("Retry-After"), bodyStr) ?: 4_000L)
                                .coerceIn(1_000L, MAX_RETRY_WAIT_MS)
                            Log.w(TAG, "Model $modelName rate-limited for JSON task (retry ~${retryWait}ms): $parsedMsg")
                            if (cachedWorkingModel == modelName) cachedWorkingModel = null
                            rateLimitedModels.add(modelName to retryWait)
                            lastRecoverableError = httpErr
                            return@use null to false
                        }
                        if (isJsonModeError(response.code, bodyStr)) {
                            Log.w(TAG, "Model $modelName failed JSON validation, trying next model: $parsedMsg")
                            lastRecoverableError = httpErr
                            return@use null to false
                        }
                        throw httpErr
                    }

                    val content = extractCompletionContent(bodyStr)
                    if (content.isBlank()) {
                        lastRecoverableError = ApiHttpException(502, "${provider.providerLabel} returned an empty response.")
                        return@use null to false
                    }
                    if (!isValidJsonObjectContent(content)) {
                        Log.w(TAG, "Model $modelName returned malformed/truncated JSON; falling back")
                        if (enforceJsonObject) {
                            return@use null to true
                        }
                        lastRecoverableError = ApiHttpException(422, "$modelName returned incomplete JSON output.")
                        return@use null to false
                    }
                    cachedWorkingModel = modelName
                    content to false
                }

                val (resolvedContent, retryWithoutStrictJson) = responseOutcome
                if (resolvedContent != null) return resolvedContent
                if (retryWithoutStrictJson) return tryModelJson(modelName, enforceJsonObject = false)
                return null
            }

            for (modelName in buildModelsToTry(apiKey, provider)) {
                if (!attempted.add(modelName)) continue
                val result = tryModelJson(modelName, enforceJsonObject = true)
                if (result != null) return@withTimeout result
            }

            val discoveredModels = fetchLiveChatModels(apiKey, provider)
            for (modelName in discoveredModels) {
                if (!attempted.add(modelName)) continue
                val result = tryModelJson(modelName, enforceJsonObject = true)
                if (result != null) return@withTimeout result
            }

            if (rateLimitedModels.isNotEmpty()) {
                val (bestModel, waitMs) = rateLimitedModels.minBy { it.second }
                Log.i(TAG, "JSON task waiting ${waitMs + 350L}ms to retry $bestModel")
                delay(waitMs + 350L)
                val retryResult = tryModelJson(bestModel, enforceJsonObject = true)
                if (retryResult != null) return@withTimeout retryResult
            }

            throw lastRecoverableError ?: IllegalStateException("No available ${provider.providerLabel} model succeeded.")
        }
    }

    internal fun isJsonModeError(statusCode: Int, body: String): Boolean {
        if (statusCode != 400) return false
        val lower = body.lowercase()
        return lower.contains("response_format") ||
            lower.contains("json_validate_failed") ||
            lower.contains("failed to validate json") ||
            lower.contains("failed_generation") ||
            lower.contains("json_object")
    }

    internal fun isValidJsonObjectContent(raw: String): Boolean {
        val cleaned = stripCodeFences(raw)
        if (!cleaned.startsWith("{") || !cleaned.endsWith("}")) return false
        return try {
            JSONObject(cleaned)
            true
        } catch (_: Exception) {
            false
        }
    }

    internal fun extractRecoveredFailedGenerationJson(body: String): String? {
        return try {
            val failedGen = JSONObject(body)
                .optJSONObject("error")
                ?.optString("failed_generation", "")
                ?.trim()
                .orEmpty()
            if (failedGen.isEmpty()) return null
            val cleaned = stripCodeFences(failedGen)
            if (isValidJsonObjectContent(cleaned)) cleaned else null
        } catch (_: Exception) {
            null
        }
    }

    private fun extractStreamDeltaText(jsonPayload: String): String {
        return try {
            val obj = JSONObject(jsonPayload)
            val choices = obj.optJSONArray("choices") ?: return ""
            if (choices.length() == 0) return ""
            val choice = choices.getJSONObject(0)
            val delta = choice.optJSONObject("delta")
            if (delta != null && delta.has("content") && !delta.isNull("content")) {
                delta.optString("content", "")
            } else {
                val msg = choice.optJSONObject("message")
                if (msg != null && !msg.isNull("content")) msg.optString("content", "") else ""
            }
        } catch (_: Exception) {
            ""
        }
    }

    private fun extractCompletionContent(jsonBody: String): String {
        val obj = JSONObject(jsonBody)
        val choices = obj.optJSONArray("choices") ?: return ""
        if (choices.length() == 0) return ""
        val message = choices.getJSONObject(0).optJSONObject("message") ?: return ""
        return message.optString("content", "")
    }

    internal fun stripCodeFences(raw: String): String {
        val noThink = raw.replace(Regex("(?s)<think>.*?</think>"), "").trim()
        val unfenced = if (noThink.startsWith("```")) {
            noThink
                .removePrefix("```json")
                .removePrefix("```")
                .removeSuffix("```")
                .trim()
        } else {
            noThink
        }
        val firstBrace = unfenced.indexOf('{')
        val lastBrace = unfenced.lastIndexOf('}')
        return if (firstBrace >= 0 && lastBrace > firstBrace) {
            unfenced.substring(firstBrace, lastBrace + 1)
        } else {
            unfenced
        }
    }

    private fun isModelNotFoundError(statusCode: Int, body: String): Boolean {
        if (statusCode != 404 && statusCode != 400) return false
        val lower = body.lowercase()
        return lower.contains("model_not_found") ||
            lower.contains("does not exist") ||
            lower.contains("model not found") ||
            lower.contains("decommissioned")
    }

    private fun extractErrorMessage(body: String, statusCode: Int, providerLabel: String): String {
        val rawDetail = try {
            val obj = JSONObject(body)
            val errObj = obj.optJSONObject("error")
            errObj?.optString("message")?.takeIf { it.isNotBlank() }
                ?: obj.optString("error").takeIf { it.isNotBlank() }
                ?: body
        } catch (_: Exception) {
            body
        }
        return when (statusCode) {
            401, 403 -> "$providerLabel API authentication failed for Grok_Api ($statusCode): $rawDetail"
            402 -> "$providerLabel API credits or billing limit reached ($statusCode): $rawDetail"
            429 -> "$providerLabel API rate limit exceeded ($statusCode): $rawDetail"
            else -> "$providerLabel API error ($statusCode): $rawDetail"
        }
    }

    fun mapAiError(error: Throwable): String {
        Log.e(TAG, "AI request failed", error)
        val msg = error.localizedMessage.orEmpty()
        return when {
            error is TimeoutCancellationException ->
                "The AI Counsellor timed out after 75 seconds. Please try again."
            msg.contains("Grok_Api secret is missing", ignoreCase = true) -> msg
            msg.contains("401", ignoreCase = true) || msg.contains("invalid api key", ignoreCase = true) ->
                "Your Grok_Api key was rejected. Please verify the Grok_Api value in AI Studio Secrets."
            msg.contains("402", ignoreCase = true) || msg.contains("credits", ignoreCase = true) ->
                "Your Grok_Api account has insufficient credits or billing limits reached."
            msg.contains("429", ignoreCase = true) || msg.contains("rate limit", ignoreCase = true) ->
                "The AI Counsellor hit a temporary rate limit. Please wait a moment and try again."
            else -> msg.ifBlank { "Unable to reach the AI Counsellor right now." }
        }
    }
}
