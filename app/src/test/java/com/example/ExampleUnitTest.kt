package com.example

import com.example.core.ValidationUtils
import com.example.data.StudyBridzAiService
import com.example.data.StudyBridzCatalog
import com.example.model.AccountStatuses
import com.example.model.ApplicationStatuses
import com.example.model.AppointmentStatuses
import com.example.model.ChatMessageEntity
import com.example.model.DocumentCategories
import com.example.model.DocumentStatuses
import com.example.model.LeadStatuses
import com.example.model.StudentProfile
import com.example.model.TaskStatuses
import com.example.model.UserRole
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun `study bridz catalog has valid contact details and 8 roadmap stages`() {
        assertEquals("Study Bridz", StudyBridzCatalog.BUSINESS_NAME)
        assertEquals("Fly High With Us.", StudyBridzCatalog.TAGLINE)
        assertEquals("Visalakshi Medaboyina", StudyBridzCatalog.CONTACT_PERSON)
        assertEquals("+91 9609123456", StudyBridzCatalog.PHONE_DISPLAY)
        assertEquals("+91 9542319999", StudyBridzCatalog.OFFICIAL_PHONE)
        assertEquals("info@studybridz.com", StudyBridzCatalog.OFFICIAL_EMAIL)
        assertEquals("https://www.studybridz.com", StudyBridzCatalog.OFFICIAL_WEBSITE)
        assertEquals("10:00 AM to 6:00 PM", StudyBridzCatalog.OFFICE_TIMINGS)
        assertTrue(StudyBridzCatalog.INITIAL_COUNSELLOR_MESSAGE.startsWith("Hello! Welcome to Study Bridz."))

        val stages = StudyBridzCatalog.defaultRoadmapStages()
        assertEquals(8, stages.size)
        assertEquals((1L..8L).toList(), stages.map { it.stageNumber })
        assertTrue(stages.all { it.tasks.isNotEmpty() })
        assertTrue(StudyBridzCatalog.countryGuides.isNotEmpty())
        assertTrue(StudyBridzCatalog.englishExamGuides.size >= 3)
    }

    @Test
    fun `user role claim parsing handles case whitespace and rejects invalid roles`() {
        assertEquals(UserRole.STUDENT, UserRole.fromClaim("student"))
        assertEquals(UserRole.EMPLOYEE, UserRole.fromClaim(" Employee "))
        assertEquals(UserRole.ADMIN, UserRole.fromClaim("ADMIN"))
        assertNull(UserRole.fromClaim(null))
        assertNull(UserRole.fromClaim(""))
        assertNull(UserRole.fromClaim("superadmin"))
    }

    @Test
    fun `portal domain statuses and student defaults match backend contracts`() {
        assertEquals(listOf("Active", "Inactive", "Suspended"), AccountStatuses.all)
        assertTrue(LeadStatuses.all.containsAll(listOf("New", "Contacted", "Converted", "Closed")))
        assertEquals(11, ApplicationStatuses.all.size)
        assertEquals(9, DocumentCategories.all.size)
        assertTrue(DocumentStatuses.all.containsAll(listOf("Pending", "Verified", "Rejected", "Reupload Required")))
        assertTrue(AppointmentStatuses.all.containsAll(listOf("Requested", "Confirmed", "Rescheduled", "Completed", "Cancelled")))
        assertTrue(TaskStatuses.all.containsAll(listOf("Pending", "In Progress", "Completed", "Overdue")))

        val defaultProfile = StudentProfile()
        assertEquals(AccountStatuses.ACTIVE, defaultProfile.accountStatus)
        assertEquals("Initial", defaultProfile.counsellingStage)
        assertEquals("", defaultProfile.assignedEmployeeId)
    }

    @Test
    fun `validation utils verifies emails phones and safe http urls`() {
        assertTrue(ValidationUtils.isValidEmail("student@studybridz.com"))
        assertTrue(ValidationUtils.isValidEmail("  user+tag@university.edu.uk "))
        assertFalse(ValidationUtils.isValidEmail(""))
        assertFalse(ValidationUtils.isValidEmail("invalid-email"))
        assertFalse(ValidationUtils.isValidEmail("user@domain"))

        assertTrue(ValidationUtils.isValidPhone("+91 9542319999"))
        assertTrue(ValidationUtils.isValidPhone("9876543210"))
        assertFalse(ValidationUtils.isValidPhone("123"))
        assertFalse(ValidationUtils.isValidPhone("abc1234567"))

        assertTrue(ValidationUtils.isSafeHttpUrl("https://www.studybridz.com"))
        assertTrue(ValidationUtils.isSafeHttpUrl("http://ox.ac.uk/admissions"))
        assertFalse(ValidationUtils.isSafeHttpUrl("javascript:alert(1)"))
        assertFalse(ValidationUtils.isSafeHttpUrl("file:///etc/passwd"))
        assertFalse(ValidationUtils.isSafeHttpUrl("content://com.example/doc"))
        assertFalse(ValidationUtils.isSafeHttpUrl("https://bad host.com"))
        assertFalse(ValidationUtils.isSafeHttpUrl(""))
    }

    @Test
    fun `validation utils checks auth profile and lead inputs`() {
        assertNull(
            ValidationUtils.validateAuthInputs(
                isRegistration = true,
                fullName = "Aarav Sharma",
                email = "aarav@example.com",
                password = "Password123",
                confirmPassword = "Password123"
            )
        )
        assertNotNull(
            ValidationUtils.validateAuthInputs(
                isRegistration = true,
                fullName = "A",
                email = "aarav@example.com",
                password = "Password123",
                confirmPassword = "Password123"
            )
        )
        assertNotNull(
            ValidationUtils.validateAuthInputs(
                isRegistration = true,
                fullName = "Aarav Sharma",
                email = "aarav@example.com",
                password = "short",
                confirmPassword = "short"
            )
        )
        assertNotNull(
            ValidationUtils.validateAuthInputs(
                isRegistration = true,
                fullName = "Aarav Sharma",
                email = "aarav@example.com",
                password = "Password123",
                confirmPassword = "DifferentPassword"
            )
        )
        assertNull(ValidationUtils.validatePasswordResetEmail("student@studybridz.com"))
        assertNotNull(ValidationUtils.validatePasswordResetEmail("not-an-email"))

        assertNull(
            ValidationUtils.validateStudentProfile(
                StudentProfile(
                    studentName = "Ananya Rao",
                    email = "ananya@example.com",
                    phone = "+91 9542319999"
                )
            )
        )
        assertNotNull(
            ValidationUtils.validateStudentProfile(
                StudentProfile(studentName = "A", email = "bad", phone = "12")
            )
        )

        assertNull(
            ValidationUtils.validateLeadSubmission(
                name = "Rohan Verma",
                phone = "+91 9542319999",
                email = "rohan@example.com",
                consentChecked = true
            )
        )
        assertNotNull(
            ValidationUtils.validateLeadSubmission(
                name = "Rohan Verma",
                phone = "+91 9542319999",
                email = "rohan@example.com",
                consentChecked = false
            )
        )
    }

    @Test
    fun `ai service parses groq rate limit retry delays and compacts long histories`() {
        val ai = StudyBridzAiService { "gsk_test_key" }
        assertTrue(ai.isRateLimitError(429, "Rate limit reached"))
        assertFalse(ai.isRateLimitError(500, "Internal error"))

        assertEquals(
            7448L,
            ai.parseRetryAfterMillis(
                null,
                "Rate limit reached on tokens per minute (TPM): Limit 8000, Used 4970, Requested 4023. Please try again in 7.4475s."
            )
        )
        assertEquals(5000L, ai.parseRetryAfterMillis("5", ""))
        assertEquals(650L, ai.parseRetryAfterMillis(null, "Please try again in 650ms."))

        val longMessages = (1..15).map { idx ->
            ChatMessageEntity(
                role = if (idx % 2 == 0) "user" else "model",
                text = "Message $idx " + "x".repeat(400)
            )
        }
        val compacted = ai.compactHistoryMessages(longMessages, maxMessages = 10, maxTotalChars = 1500)
        assertTrue(compacted.size in 1..4)
        assertTrue(compacted.sumOf { it.second.length } <= 1500)
        assertTrue(compacted.last().second.startsWith("Message 15"))
    }

    @Test
    fun `ai service detects json validation errors and strips think blocks and markdown fences`() {
        val ai = StudyBridzAiService { "gsk_test_key" }
        val groqErrBody = """
            {"error":{"message":"Failed to validate JSON. Please adjust your prompt. See 'failed_generation' for more details.","type":"invalid_request_error","code":"json_validate_failed"}}
        """.trimIndent()

        assertTrue(ai.isJsonModeError(400, groqErrBody))
        assertTrue(ai.isJsonModeError(400, "Unsupported parameter: response_format"))
        assertFalse(ai.isJsonModeError(500, groqErrBody))
        assertFalse(ai.isValidJsonObjectContent("""{"truncated": true"""))
        assertEquals(
            """{"stages":[{"stageNumber":1}]}""",
            ai.stripCodeFences("<think>reasoning</think>\n```json\n{\"stages\":[{\"stageNumber\":1}]}\n```")
        )
    }
}


