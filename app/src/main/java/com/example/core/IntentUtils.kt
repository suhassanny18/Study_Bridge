package com.example.core

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast

object IntentUtils {

    fun safeDialPhone(context: Context, rawPhone: String) {
        val sanitized = rawPhone.filter { it.isDigit() || it == '+' }
        if (sanitized.isBlank()) {
            Toast.makeText(context, "Phone number is unavailable.", Toast.LENGTH_SHORT).show()
            return
        }
        try {
            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$sanitized"))
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, "No phone dialer app available on this device.", Toast.LENGTH_SHORT).show()
        } catch (_: Exception) {
            Toast.makeText(context, "Unable to open phone dialer.", Toast.LENGTH_SHORT).show()
        }
    }

    fun safeSendEmail(context: Context, email: String, subject: String = "") {
        if (!ValidationUtils.isValidEmail(email)) {
            Toast.makeText(context, "Email address is invalid.", Toast.LENGTH_SHORT).show()
            return
        }
        try {
            val uri = Uri.Builder()
                .scheme("mailto")
                .opaquePart(email.trim())
                .build()
            val intent = Intent(Intent.ACTION_SENDTO, uri).apply {
                if (subject.isNotBlank()) {
                    putExtra(Intent.EXTRA_SUBJECT, subject)
                }
            }
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, "No email app available on this device.", Toast.LENGTH_SHORT).show()
        } catch (_: Exception) {
            Toast.makeText(context, "Unable to open email client.", Toast.LENGTH_SHORT).show()
        }
    }

    fun safeOpenUrl(context: Context, rawUrl: String) {
        val clean = rawUrl.trim()
        if (!ValidationUtils.isSafeHttpUrl(clean)) {
            Toast.makeText(context, "Invalid or unsupported link.", Toast.LENGTH_SHORT).show()
            return
        }
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(clean))
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, "No browser or viewer app installed to open this link.", Toast.LENGTH_SHORT).show()
        } catch (_: Exception) {
            Toast.makeText(context, "Unable to open link.", Toast.LENGTH_SHORT).show()
        }
    }
}
