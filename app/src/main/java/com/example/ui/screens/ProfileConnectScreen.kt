package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.IntentUtils
import com.example.core.ValidationUtils
import com.example.data.StudyBridzCatalog
import com.example.model.CounsellingLead
import com.example.model.StudentProfile
import com.example.model.UiState
import org.json.JSONObject

@Composable
fun ProfileConnectScreen(
    profileState: UiState<StudentProfile>,
    leadsState: UiState<List<CounsellingLead>>,
    lastSubmittedLead: CounsellingLead?,
    onSaveProfile: (StudentProfile) -> Unit,
    onSubmitLead: (CounsellingLead) -> Unit,
    onSignedOut: () -> Unit,
    isSavingProfile: Boolean = false,
    isSubmittingLead: Boolean = false,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    var selectedSubTab by rememberSaveable { mutableIntStateOf(0) }
    var showSignOutConfirm by remember { mutableStateOf(false) }
    val profile = (profileState as? UiState.Success)?.data ?: StudentProfile()
    val leads = (leadsState as? UiState.Success)?.data.orEmpty()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Surface(
            tonalElevation = 2.dp,
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.profile_connect_title),
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    OutlinedButton(
                        onClick = { showSignOutConfirm = true },
                        modifier = Modifier.testTag("sign_out_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, null, Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.sign_out))
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = selectedSubTab == 0,
                        onClick = { selectedSubTab = 0 },
                        label = { Text(stringResource(R.string.subtab_student_profile)) },
                        leadingIcon = { Icon(Icons.Filled.Person, null, Modifier.size(18.dp)) }
                    )
                    FilterChip(
                        selected = selectedSubTab == 1,
                        onClick = { selectedSubTab = 1 },
                        label = { Text(stringResource(R.string.subtab_connect_study_bridz)) },
                        leadingIcon = { Icon(Icons.Filled.SupportAgent, null, Modifier.size(18.dp)) }
                    )
                }
            }
        }

        if (selectedSubTab == 0) {
            StudentProfileEditor(
                profile = profile,
                isSavingProfile = isSavingProfile,
                onSaveProfile = onSaveProfile
            )
        } else {
            ConnectStudyBridzSection(
                profile = profile,
                leads = leads,
                lastSubmittedLead = lastSubmittedLead,
                isSubmittingLead = isSubmittingLead,
                onSubmitLead = onSubmitLead,
                onDialCounsellor = {
                    IntentUtils.safeDialPhone(context, StudyBridzCatalog.OFFICIAL_PHONE)
                },
                onEmailCounsellor = {
                    IntentUtils.safeSendEmail(
                        context = context,
                        email = StudyBridzCatalog.OFFICIAL_EMAIL,
                        subject = "Study Bridz Counselling Inquiry"
                    )
                },
                onOpenWebsite = {
                    IntentUtils.safeOpenUrl(context, StudyBridzCatalog.OFFICIAL_WEBSITE)
                }
            )
        }
    }

    if (showSignOutConfirm) {
        AlertDialog(
            onDismissRequest = { showSignOutConfirm = false },
            title = { Text("Sign Out?") },
            text = { Text("Are you sure you want to sign out of Study Bridz?") },
            confirmButton = {
                Button(
                    onClick = {
                        showSignOutConfirm = false
                        onSignedOut()
                    }
                ) { Text("Sign Out") }
            },
            dismissButton = {
                TextButton(onClick = { showSignOutConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun StudentProfileEditor(
    profile: StudentProfile,
    isSavingProfile: Boolean,
    onSaveProfile: (StudentProfile) -> Unit
) {
    var studentName by rememberSaveable { mutableStateOf(profile.studentName) }
    var email by rememberSaveable { mutableStateOf(profile.email) }
    var phone by rememberSaveable { mutableStateOf(profile.phone) }
    var highestQualification by rememberSaveable { mutableStateOf(profile.highestQualification) }
    var currentDegree by rememberSaveable { mutableStateOf(profile.currentDegree) }
    var specialization by rememberSaveable { mutableStateOf(profile.specialization) }
    var collegeName by rememberSaveable { mutableStateOf(profile.collegeName) }
    var graduationYear by rememberSaveable { mutableStateOf(profile.graduationYear) }
    var cgpaOrPercentage by rememberSaveable { mutableStateOf(profile.cgpaOrPercentage) }
    var backlogs by rememberSaveable { mutableStateOf(profile.backlogs) }
    var workExperience by rememberSaveable { mutableStateOf(profile.workExperience) }
    var targetQualification by rememberSaveable { mutableStateOf(profile.targetQualification) }
    var preferredCourse by rememberSaveable { mutableStateOf(profile.preferredCourse) }
    var preferredCountry by rememberSaveable { mutableStateOf(profile.preferredCountry) }
    var preferredIntake by rememberSaveable { mutableStateOf(profile.preferredIntake) }
    var totalBudgetInr by rememberSaveable { mutableStateOf(profile.totalBudgetInr) }
    var annualTuitionInr by rememberSaveable { mutableStateOf(profile.annualTuitionBudgetInr) }
    var livingFunding by rememberSaveable { mutableStateOf(profile.livingFundingAbility) }
    var scholarshipInterest by rememberSaveable { mutableStateOf(profile.scholarshipInterest) }
    var englishTestType by rememberSaveable { mutableStateOf(profile.englishTestType) }
    var englishTestScore by rememberSaveable { mutableStateOf(profile.englishTestScore) }
    var profileValidationError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(profile) {
        if (studentName.isBlank() && profile.studentName.isNotBlank()) studentName = profile.studentName
        if (email.isBlank() && profile.email.isNotBlank()) email = profile.email
        if (phone.isBlank() && profile.phone.isNotBlank()) phone = profile.phone
        if (highestQualification.isBlank() && profile.highestQualification.isNotBlank()) highestQualification = profile.highestQualification
        if (currentDegree.isBlank() && profile.currentDegree.isNotBlank()) currentDegree = profile.currentDegree
        if (specialization.isBlank() && profile.specialization.isNotBlank()) specialization = profile.specialization
        if (collegeName.isBlank() && profile.collegeName.isNotBlank()) collegeName = profile.collegeName
        if (graduationYear.isBlank() && profile.graduationYear.isNotBlank()) graduationYear = profile.graduationYear
        if (cgpaOrPercentage.isBlank() && profile.cgpaOrPercentage.isNotBlank()) cgpaOrPercentage = profile.cgpaOrPercentage
        if (backlogs.isBlank() && profile.backlogs.isNotBlank()) backlogs = profile.backlogs
        if (workExperience.isBlank() && profile.workExperience.isNotBlank()) workExperience = profile.workExperience
        if (targetQualification.isBlank() && profile.targetQualification.isNotBlank()) targetQualification = profile.targetQualification
        if (preferredCourse.isBlank() && profile.preferredCourse.isNotBlank()) preferredCourse = profile.preferredCourse
        if (preferredCountry.isBlank() && profile.preferredCountry.isNotBlank()) preferredCountry = profile.preferredCountry
        if (preferredIntake.isBlank() && profile.preferredIntake.isNotBlank()) preferredIntake = profile.preferredIntake
        if (totalBudgetInr.isBlank() && profile.totalBudgetInr.isNotBlank()) totalBudgetInr = profile.totalBudgetInr
        if (annualTuitionInr.isBlank() && profile.annualTuitionBudgetInr.isNotBlank()) annualTuitionInr = profile.annualTuitionBudgetInr
        if (livingFunding.isBlank() && profile.livingFundingAbility.isNotBlank()) livingFunding = profile.livingFundingAbility
        if (englishTestType.isBlank() && profile.englishTestType.isNotBlank()) englishTestType = profile.englishTestType
        if (englishTestScore.isBlank() && profile.englishTestScore.isNotBlank()) englishTestScore = profile.englishTestScore
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
    ) {
        item {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = stringResource(R.string.privacy_profile_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        item {
            ProfileSectionCard("Personal & Academic Background") {
                ProfileField("Full Name *", studentName) {
                    studentName = it
                    profileValidationError = null
                }
                ProfileField("Email", email) {
                    email = it
                    profileValidationError = null
                }
                ProfileField("Phone Number", phone) {
                    phone = it
                    profileValidationError = null
                }
                ProfileField("Highest Qualification (e.g., B.Tech / 12th)", highestQualification) { highestQualification = it }
                ProfileField("Current / Completed Degree", currentDegree) { currentDegree = it }
                ProfileField("Specialization / Stream", specialization) { specialization = it }
                ProfileField("College / University", collegeName) { collegeName = it }
                ProfileField("Graduation Year", graduationYear) { graduationYear = it }
                ProfileField("CGPA or Percentage", cgpaOrPercentage) { cgpaOrPercentage = it }
                ProfileField("Active / Historical Backlogs", backlogs) { backlogs = it }
                ProfileField("Work Experience (if any)", workExperience) { workExperience = it }
            }
        }

        item {
            ProfileSectionCard("Study Preferences") {
                ProfileField("Target Qualification (Bachelor's / Master's / Other)", targetQualification) { targetQualification = it }
                ProfileField("Preferred Course", preferredCourse) { preferredCourse = it }
                ProfileField("Preferred Country", preferredCountry) { preferredCountry = it }
                ProfileField("Preferred Intake (e.g., Fall 2027)", preferredIntake) { preferredIntake = it }
            }
        }

        item {
            ProfileSectionCard("Financial & English Proficiency") {
                ProfileField("Total Education Budget (INR)", totalBudgetInr) { totalBudgetInr = it }
                ProfileField("Annual Tuition Budget (INR)", annualTuitionInr) { annualTuitionInr = it }
                ProfileField("Living Expense Plan (Savings / Loan)", livingFunding) { livingFunding = it }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clickable { scholarshipInterest = !scholarshipInterest }
                        .padding(vertical = 4.dp)
                ) {
                    Text(
                        text = stringResource(R.string.interested_in_scholarships),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp)
                    )
                    Switch(
                        checked = scholarshipInterest,
                        onCheckedChange = { scholarshipInterest = it }
                    )
                }
                ProfileField("English Test (IELTS / TOEFL / PTE / Not Taken)", englishTestType) { englishTestType = it }
                ProfileField("English Test Score", englishTestScore) { englishTestScore = it }
            }
        }

        if (!profileValidationError.isNullOrBlank()) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = profileValidationError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }

        item {
            Button(
                onClick = {
                    val updated = profile.copy(
                        studentName = studentName.trim(),
                        email = email.trim(),
                        phone = phone.trim(),
                        highestQualification = highestQualification.trim(),
                        currentDegree = currentDegree.trim(),
                        specialization = specialization.trim(),
                        collegeName = collegeName.trim(),
                        graduationYear = graduationYear.trim(),
                        cgpaOrPercentage = cgpaOrPercentage.trim(),
                        backlogs = backlogs.trim(),
                        workExperience = workExperience.trim(),
                        targetQualification = targetQualification.trim(),
                        preferredCourse = preferredCourse.trim(),
                        preferredCountry = preferredCountry.trim(),
                        preferredIntake = preferredIntake.trim(),
                        totalBudgetInr = totalBudgetInr.trim(),
                        annualTuitionBudgetInr = annualTuitionInr.trim(),
                        livingFundingAbility = livingFunding.trim(),
                        scholarshipInterest = scholarshipInterest,
                        englishTestType = englishTestType.trim(),
                        englishTestScore = englishTestScore.trim()
                    )
                    val validationError = ValidationUtils.validateStudentProfile(updated)
                    if (validationError != null) {
                        profileValidationError = validationError
                    } else {
                        profileValidationError = null
                        onSaveProfile(updated)
                    }
                },
                enabled = !isSavingProfile,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("save_profile_button")
            ) {
                if (isSavingProfile) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Saving Profile…")
                } else {
                    Icon(Icons.Filled.Save, null, Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.save_profile_cta))
                }
            }
        }
    }
}

@Composable
private fun ConnectStudyBridzSection(
    profile: StudentProfile,
    leads: List<CounsellingLead>,
    lastSubmittedLead: CounsellingLead?,
    isSubmittingLead: Boolean,
    onSubmitLead: (CounsellingLead) -> Unit,
    onDialCounsellor: () -> Unit,
    onEmailCounsellor: () -> Unit,
    onOpenWebsite: () -> Unit
) {
    var name by rememberSaveable { mutableStateOf(profile.studentName) }
    var phone by rememberSaveable { mutableStateOf(profile.phone) }
    var email by rememberSaveable { mutableStateOf(profile.email) }
    var preferredCountry by rememberSaveable { mutableStateOf(profile.preferredCountry) }
    var preferredCourse by rememberSaveable { mutableStateOf(profile.preferredCourse) }
    var intendedIntake by rememberSaveable { mutableStateOf(profile.preferredIntake) }
    var counsellingInterest by rememberSaveable { mutableStateOf("") }
    var consentChecked by rememberSaveable { mutableStateOf(false) }
    var leadValidationError by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(18.dp)
                ) {
                    Text(
                        text = StudyBridzCatalog.BUSINESS_NAME,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Text(
                        text = "${StudyBridzCatalog.TAGLINE} • Counsellor: ${StudyBridzCatalog.CONTACT_PERSON}",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.95f)
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Filled.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = StudyBridzCatalog.LOCATION,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f)
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Filled.AccessTime,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Office Timings: ${StudyBridzCatalog.OFFICE_TIMINGS}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Button(
                        onClick = onDialCounsellor,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondary,
                            contentColor = MaterialTheme.colorScheme.onSecondary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("call_counsellor_button")
                    ) {
                        Icon(Icons.Filled.Call, null, Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Call ${StudyBridzCatalog.OFFICIAL_PHONE}")
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedButton(
                            onClick = onEmailCounsellor,
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.Email, null, Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = StudyBridzCatalog.OFFICIAL_EMAIL,
                                maxLines = 1,
                                textDecoration = TextDecoration.Underline
                            )
                        }
                        OutlinedButton(
                            onClick = onOpenWebsite,
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.Language, null, Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Website",
                                maxLines = 1,
                                textDecoration = TextDecoration.Underline
                            )
                        }
                    }
                }
            }
        }

        item {
            ProfileSectionCard(stringResource(R.string.request_counselling_title)) {
                Text(
                    text = stringResource(R.string.request_counselling_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                ProfileField("Full Name *", name) {
                    name = it
                    leadValidationError = null
                }
                ProfileField("Phone Number *", phone) {
                    phone = it
                    leadValidationError = null
                }
                ProfileField("Email Address *", email) {
                    email = it
                    leadValidationError = null
                }
                ProfileField("Preferred Country", preferredCountry) { preferredCountry = it }
                ProfileField("Preferred Course", preferredCourse) { preferredCourse = it }
                ProfileField("Intended Intake", intendedIntake) { intendedIntake = it }
                ProfileField("How can Study Bridz help you?", counsellingInterest, maxLines = 3) {
                    counsellingInterest = it
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clickable {
                            consentChecked = !consentChecked
                            leadValidationError = null
                        }
                        .padding(vertical = 6.dp)
                ) {
                    Checkbox(
                        checked = consentChecked,
                        onCheckedChange = {
                            consentChecked = it
                            leadValidationError = null
                        },
                        modifier = Modifier.testTag("lead_consent_checkbox")
                    )
                    Text(
                        text = stringResource(R.string.lead_consent_text),
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                }

                if (!leadValidationError.isNullOrBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = leadValidationError!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                val canSubmit = !isSubmittingLead &&
                    consentChecked &&
                    name.trim().length >= 2 &&
                    ValidationUtils.isValidPhone(phone) &&
                    ValidationUtils.isValidEmail(email)

                Button(
                    onClick = {
                        val validationError = ValidationUtils.validateLeadSubmission(
                            name = name,
                            phone = phone,
                            email = email,
                            consentChecked = consentChecked
                        )
                        if (validationError != null) {
                            leadValidationError = validationError
                            return@Button
                        }
                        leadValidationError = null
                        onSubmitLead(
                            CounsellingLead(
                                studentName = name.trim(),
                                phone = phone.trim(),
                                email = email.trim(),
                                academicQualification = profile.highestQualification.ifBlank { profile.currentDegree },
                                specialization = profile.specialization,
                                cgpaOrPercentage = profile.cgpaOrPercentage,
                                backlogs = profile.backlogs,
                                preferredCourse = preferredCourse.trim(),
                                preferredCountry = preferredCountry.trim(),
                                budgetInr = profile.totalBudgetInr,
                                englishTest = "${profile.englishTestType} ${profile.englishTestScore}".trim(),
                                intendedIntake = intendedIntake.trim(),
                                counsellingInterest = counsellingInterest.trim().ifBlank { "General Study Abroad Counselling" },
                                leadStatus = "New",
                                consentGiven = true
                            )
                        )
                    },
                    enabled = canSubmit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("submit_lead_button")
                ) {
                    if (isSubmittingLead) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Saving Inquiry…")
                    } else {
                        Text(stringResource(R.string.submit_inquiry_cta))
                    }
                }
            }
        }

        if (lastSubmittedLead != null) {
            item {
                val summaryJson = remember(lastSubmittedLead) {
                    JSONObject().apply {
                        put("student_name", lastSubmittedLead.studentName)
                        put("phone", lastSubmittedLead.phone)
                        put("email", lastSubmittedLead.email)
                        put("academic_qualification", lastSubmittedLead.academicQualification)
                        put("specialization", lastSubmittedLead.specialization)
                        put("cgpa_or_percentage", lastSubmittedLead.cgpaOrPercentage)
                        put("backlogs", lastSubmittedLead.backlogs)
                        put("preferred_course", lastSubmittedLead.preferredCourse)
                        put("preferred_country", lastSubmittedLead.preferredCountry)
                        put("budget_inr", lastSubmittedLead.budgetInr)
                        put("english_test", lastSubmittedLead.englishTest)
                        put("intended_intake", lastSubmittedLead.intendedIntake)
                        put("counselling_interest", lastSubmittedLead.counsellingInterest)
                        put("lead_status", lastSubmittedLead.leadStatus)
                    }.toString(2)
                }

                Surface(
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.6f),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.lead_saved_confirmation),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = summaryJson,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                }
            }
        }

        if (leads.isNotEmpty()) {
            item {
                Text(
                    text = stringResource(R.string.submitted_inquiries_title),
                    style = MaterialTheme.typography.titleMedium
                )
            }
            items(leads, key = { it.id.ifBlank { "${it.studentName}_${it.phone}" } }) { lead ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(lead.preferredCourse.ifBlank { "Study Abroad Counselling" }, style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = lead.leadStatus,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        }
                        Text(
                            text = "${lead.preferredCountry.ifBlank { "Global" }} • ${lead.intendedIntake}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (lead.counsellingInterest.isNotBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(lead.counsellingInterest, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
            content()
        }
    }
}

@Composable
private fun ProfileField(
    label: String,
    value: String,
    maxLines: Int = 1,
    onValueChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        maxLines = maxLines,
        singleLine = maxLines == 1,
        modifier = Modifier.fillMaxWidth()
    )
}
