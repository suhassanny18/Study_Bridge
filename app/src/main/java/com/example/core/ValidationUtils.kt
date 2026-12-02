package com.example.core

import com.example.model.StudentProfile

object ValidationUtils {

    private val EMAIL_REGEX = Regex(
        "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$"
    )

    fun isValidEmail(raw: String): Boolean {
        val clean = raw.trim()
        return clean.isNotEmpty() && EMAIL_REGEX.matches(clean)
    }

    fun isValidPhone(raw: String): Boolean {
        val clean = raw.trim()
        if (clean.isEmpty()) return false
        val digits = clean.count { it.isDigit() }
        val allowedCharsOnly = clean.all { it.isDigit() || it in "+-() " }
        return allowedCharsOnly && digits in 7..15
    }

    fun isSafeHttpUrl(raw: String): Boolean {
        val clean = raw.trim()
        if (clean.isEmpty() || clean.any { it.isWhitespace() }) return false
        val lower = clean.lowercase()
        if (!lower.startsWith("https://") && !lower.startsWith("http://")) return false
        val withoutScheme = clean.substringAfter("://")
        val host = withoutScheme.substringBefore('/').substringBefore('?').substringBefore('#')
        return host.isNotBlank() && host.contains('.')
    }

    fun validateAuthInputs(
        isRegistration: Boolean,
        fullName: String,
        email: String,
        password: String,
        confirmPassword: String
    ): String? {
        if (isRegistration && fullName.trim().length < 2) {
            return "Please enter your full name (at least 2 characters)."
        }
        if (!isValidEmail(email)) {
            return "Please enter a valid email address."
        }
        if (password.length < 6) {
            return "Password must be at least 6 characters."
        }
        if (isRegistration) {
            if (password.length < 8) {
                return "Please choose a password of at least 8 characters."
            }
            if (password != confirmPassword) {
                return "Passwords do not match."
            }
        }
        return null
    }

    fun validatePasswordResetEmail(email: String): String? =
        if (isValidEmail(email)) null else "Enter a valid email address to reset your password."

    fun validateStudentProfile(profile: StudentProfile): String? {
        if (profile.studentName.trim().length < 2) {
            return "Full name must be at least 2 characters."
        }
        if (profile.email.isNotBlank() && !isValidEmail(profile.email)) {
            return "Please enter a valid email address."
        }
        if (profile.phone.isNotBlank() && !isValidPhone(profile.phone)) {
            return "Please enter a valid phone number (7–15 digits)."
        }
        return null
    }

    fun validateLeadSubmission(
        name: String,
        phone: String,
        email: String,
        consentChecked: Boolean
    ): String? {
        if (name.trim().length < 2) {
            return "Please enter your full name."
        }
        if (!isValidPhone(phone)) {
            return "Please enter a valid contact phone number (7–15 digits)."
        }
        if (!isValidEmail(email)) {
            return "Please enter a valid email address."
        }
        if (!consentChecked) {
            return "Please check the consent box before submitting your inquiry."
        }
        return null
    }
}
