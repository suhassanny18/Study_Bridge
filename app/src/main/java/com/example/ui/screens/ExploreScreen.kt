package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CurrencyRupee
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
import com.example.data.UniversityRecommendationBatch
import com.example.model.BudgetBreakdownReport
import com.example.model.CatalogueCountryItem
import com.example.model.CatalogueUniversityItem
import com.example.model.SavedUniversity
import com.example.model.StudentProfile
import com.example.model.UiState
import com.example.ui.components.ErrorPortalStateCard
import com.example.ui.theme.AmbitiousBadge
import com.example.ui.theme.AmbitiousContainer
import com.example.ui.theme.SaferBadge
import com.example.ui.theme.SaferContainer
import com.example.ui.theme.TargetBadge
import com.example.ui.theme.TargetContainer

@Composable
fun ExploreScreen(
    profileState: UiState<StudentProfile>,
    shortlistState: UiState<List<SavedUniversity>>,
    aiRecommendationsState: UiState<UniversityRecommendationBatch>?,
    budgetReportState: UiState<BudgetBreakdownReport>?,
    onGenerateUniversities: (String) -> Unit,
    onShortlistUniversity: (SavedUniversity) -> Unit,
    onRemoveShortlist: (String) -> Unit,
    onGenerateBudgetReport: (String, String) -> Unit,
    catalogueCountries: List<CatalogueCountryItem> = emptyList(),
    catalogueUniversities: List<CatalogueUniversityItem> = emptyList(),
    modifier: Modifier = Modifier
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    val profile = (profileState as? UiState.Success)?.data
    val savedShortlist = (shortlistState as? UiState.Success)?.data.orEmpty()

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
                Text(
                    text = stringResource(R.string.explore_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        label = { Text(stringResource(R.string.tab_universities)) },
                        leadingIcon = { Icon(Icons.Filled.AccountBalance, null, Modifier.size(18.dp)) }
                    )
                    FilterChip(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        label = { Text(stringResource(R.string.tab_countries)) },
                        leadingIcon = { Icon(Icons.Filled.Public, null, Modifier.size(18.dp)) }
                    )
                    FilterChip(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        label = { Text(stringResource(R.string.tab_budget_aid)) },
                        leadingIcon = { Icon(Icons.Filled.CurrencyRupee, null, Modifier.size(18.dp)) }
                    )
                    FilterChip(
                        selected = selectedTab == 3,
                        onClick = { selectedTab = 3 },
                        label = { Text(stringResource(R.string.tab_english_tests)) },
                        leadingIcon = { Icon(Icons.Filled.Translate, null, Modifier.size(18.dp)) }
                    )
                }
            }
        }

        when (selectedTab) {
            0 -> UniversitiesTab(
                profile = profile,
                savedShortlist = savedShortlist,
                catalogueUniversities = catalogueUniversities.filter { it.active },
                aiState = aiRecommendationsState,
                onGenerateUniversities = onGenerateUniversities,
                onShortlistUniversity = onShortlistUniversity,
                onRemoveShortlist = onRemoveShortlist
            )

            1 -> CountriesTab(extraCountries = catalogueCountries.filter { it.active })

            2 -> BudgetAndScholarshipsTab(
                profile = profile,
                budgetReportState = budgetReportState,
                onGenerateBudgetReport = onGenerateBudgetReport
            )

            3 -> EnglishTestsTab()
        }
    }
}

@Composable
private fun UniversitiesTab(
    profile: StudentProfile?,
    savedShortlist: List<SavedUniversity>,
    catalogueUniversities: List<CatalogueUniversityItem>,
    aiState: UiState<UniversityRecommendationBatch>?,
    onGenerateUniversities: (String) -> Unit,
    onShortlistUniversity: (SavedUniversity) -> Unit,
    onRemoveShortlist: (String) -> Unit
) {
    var focusQuery by rememberSaveable {
        mutableStateOf(
            listOfNotNull(
                profile?.preferredCourse?.takeIf { it.isNotBlank() },
                profile?.preferredCountry?.takeIf { it.isNotBlank() }
            ).joinToString(" in ")
        )
    }
    var showCompareDialog by remember { mutableStateOf(false) }
    var removeConfirmTarget by remember { mutableStateOf<SavedUniversity?>(null) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = stringResource(R.string.ai_uni_finder_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.ai_uni_finder_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = focusQuery,
                        onValueChange = { focusQuery = it },
                        label = { Text(stringResource(R.string.focus_course_country_hint)) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("university_focus_input")
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = { onGenerateUniversities(focusQuery) },
                        enabled = aiState !is UiState.Loading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("find_universities_button")
                    ) {
                        if (aiState is UiState.Loading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.generating_recommendations))
                        } else {
                            Icon(Icons.Filled.AutoAwesome, null, Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.find_universities_cta))
                        }
                    }
                }
            }
        }

        when (aiState) {
            is UiState.Error -> {
                item {
                    ErrorPortalStateCard(
                        title = "University Matcher Unavailable",
                        message = aiState.message
                    )
                }
            }

            is UiState.Success -> {
                val batch = aiState.data
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = stringResource(R.string.profile_summary_label),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = batch.profileSummary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            if (batch.verificationNote.isNotBlank()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = batch.verificationNote,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                    }
                }

                items(batch.universities, key = { "${it.universityName}_${it.courseName}" }) { uni ->
                    val isAlreadySaved = savedShortlist.any {
                        it.universityName.equals(uni.universityName, ignoreCase = true) &&
                            it.courseName.equals(uni.courseName, ignoreCase = true)
                    }
                    UniversityDetailCard(
                        university = uni,
                        isSaved = isAlreadySaved,
                        onSave = { onShortlistUniversity(uni) },
                        onRemove = null
                    )
                }
            }

            else -> {}
        }

        item {
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = stringResource(R.string.saved_shortlist_header, savedShortlist.size),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.weight(1f)
                )
                if (savedShortlist.size >= 2) {
                    OutlinedButton(
                        onClick = { showCompareDialog = true },
                        modifier = Modifier.testTag("compare_shortlist_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.CompareArrows, null, Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Compare")
                    }
                }
            }
        }

        if (savedShortlist.isEmpty()) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.School,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(36.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = stringResource(R.string.empty_shortlist_tip),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(savedShortlist, key = { it.id.ifBlank { "${it.universityName}_${it.courseName}" } }) { saved ->
                UniversityDetailCard(
                    university = saved,
                    isSaved = true,
                    onSave = null,
                    onRemove = { removeConfirmTarget = saved }
                )
            }
        }

        if (catalogueUniversities.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Study Bridz Featured Universities (${catalogueUniversities.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            items(catalogueUniversities, key = { "cat_${it.id}" }) { item ->
                val mapped = SavedUniversity(
                    category = "Target",
                    universityName = item.universityName,
                    countryCity = "${item.city}, ${item.country}".trim(' ', ','),
                    courseName = item.courseName,
                    tuitionFee = item.tuitionInfo,
                    intakes = item.intakes,
                    academicEligibility = item.admissionRequirements,
                    englishRequirements = item.englishRequirement,
                    scholarships = item.scholarshipInfo,
                    officialWebsite = item.officialWebsite
                )
                val alreadySaved = savedShortlist.any {
                    it.universityName.equals(item.universityName, ignoreCase = true) &&
                        it.courseName.equals(item.courseName, ignoreCase = true)
                }
                UniversityDetailCard(
                    university = mapped,
                    isSaved = alreadySaved,
                    onSave = { onShortlistUniversity(mapped) },
                    onRemove = null
                )
            }
        }
    }

    if (showCompareDialog && savedShortlist.size >= 2) {
        UniversityComparisonDialog(
            universities = savedShortlist.take(3),
            onDismiss = { showCompareDialog = false }
        )
    }

    removeConfirmTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { removeConfirmTarget = null },
            title = { Text("Remove from Shortlist?") },
            text = {
                Text("Remove ${target.universityName} (${target.courseName}) from your saved universities?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRemoveShortlist(target.id)
                        removeConfirmTarget = null
                    }
                ) { Text("Remove") }
            },
            dismissButton = {
                TextButton(onClick = { removeConfirmTarget = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun UniversityComparisonDialog(
    universities: List<SavedUniversity>,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Compare Shortlisted Universities") },
        text = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                universities.forEach { uni ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.width(210.dp)
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Text(
                                text = uni.universityName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(uni.courseName, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                            Text(uni.countryCity, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                            HorizontalDivider()
                            DetailBullet("Category", uni.category)
                            DetailBullet("Tuition", uni.tuitionFee.ifBlank { "Verify portal" })
                            DetailBullet("Living", uni.livingExpenses.ifBlank { "Verify portal" })
                            DetailBullet("Duration", uni.duration.ifBlank { "-" })
                            DetailBullet("Intakes", uni.intakes.ifBlank { "-" })
                            DetailBullet("English", uni.englishRequirements.ifBlank { "-" })
                            DetailBullet("Deadlines", uni.deadlines.ifBlank { "-" })
                            DetailBullet("Scholarships", uni.scholarships.ifBlank { "-" })
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
private fun UniversityDetailCard(
    university: SavedUniversity,
    isSaved: Boolean,
    onSave: (() -> Unit)?,
    onRemove: (() -> Unit)?
) {
    val (badgeBg, badgeFg) = when (university.category) {
        "Ambitious" -> AmbitiousContainer to AmbitiousBadge
        "Safer Options" -> SaferContainer to SaferBadge
        else -> TargetContainer to TargetBadge
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    color = badgeBg,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = university.category,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = badgeFg,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                if (onRemove != null) {
                    IconButton(onClick = onRemove) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = stringResource(R.string.cd_remove_shortlist),
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                } else if (onSave != null) {
                    IconButton(onClick = onSave, enabled = !isSaved) {
                        Icon(
                            imageVector = if (isSaved) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                            contentDescription = stringResource(R.string.cd_save_shortlist),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = university.universityName,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "${university.courseName} • ${university.countryCity}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary
            )

            Spacer(modifier = Modifier.height(10.dp))
            DetailBullet("Duration & Intakes", "${university.duration} | Intakes: ${university.intakes}")
            DetailBullet("Approx. Tuition", university.tuitionFee)
            DetailBullet("Est. Living", university.livingExpenses)
            DetailBullet("Eligibility", university.academicEligibility)
            DetailBullet("English Req.", university.englishRequirements)
            DetailBullet("Deadlines", university.deadlines)
            DetailBullet("Scholarships", university.scholarships)
            OfficialSiteBullet(university.officialWebsite)
            if (university.reasoning.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Counsellor Reasoning: ${university.reasoning}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun OfficialSiteBullet(url: String) {
    if (url.isBlank()) return
    val context = LocalContext.current
    val isSafeUrl = ValidationUtils.isSafeHttpUrl(url)
    Row(modifier = Modifier.padding(vertical = 2.dp)) {
        Text(
            text = "Official Site: ",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = url,
            style = MaterialTheme.typography.bodySmall.copy(
                textDecoration = if (isSafeUrl) TextDecoration.Underline else TextDecoration.None
            ),
            color = if (isSafeUrl) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .weight(1f)
                .then(
                    if (isSafeUrl) Modifier.clickable { IntentUtils.safeOpenUrl(context, url) }
                    else Modifier
                )
        )
    }
}

@Composable
private fun DetailBullet(label: String, value: String) {
    if (value.isBlank()) return
    Row(modifier = Modifier.padding(vertical = 2.dp)) {
        Text(
            text = "$label: ",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun CountriesTab(extraCountries: List<CatalogueCountryItem> = emptyList()) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        if (extraCountries.isNotEmpty()) {
            items(extraCountries, key = { "cat_country_${it.id}" }) { country ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = country.name,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        DetailBullet("Strengths", country.keyStrengths)
                        DetailBullet("Tuition Guidance", country.tuitionGuidance)
                        DetailBullet("Living Costs", country.livingGuidance)
                        DetailBullet("Post-Study Work", country.postStudyWork)
                        DetailBullet("English Tests", country.englishTestNote)
                        DetailBullet("Official Immigration", country.officialImmigrationNote)
                    }
                }
            }
        }
        items(StudyBridzCatalog.countryGuides, key = { it.name }) { country ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = country.name,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    DetailBullet("Strengths", country.keyStrengths)
                    DetailBullet("Tuition Guidance", country.tuitionGuidance)
                    DetailBullet("Living Costs", country.livingGuidance)
                    DetailBullet("Post-Study Work", country.postStudyWork)
                    DetailBullet("Official Immigration", country.officialImmigrationNote)
                }
            }
        }
    }
}

@Composable
private fun BudgetAndScholarshipsTab(
    profile: StudentProfile?,
    budgetReportState: UiState<BudgetBreakdownReport>?,
    onGenerateBudgetReport: (String, String) -> Unit
) {
    var country by rememberSaveable {
        mutableStateOf(profile?.preferredCountry?.ifBlank { "Germany" } ?: "Germany")
    }
    var course by rememberSaveable {
        mutableStateOf(profile?.preferredCourse?.ifBlank { "Computer Science" } ?: "Computer Science")
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = stringResource(R.string.budget_estimator_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = country,
                        onValueChange = { country = it },
                        label = { Text(stringResource(R.string.country_label)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = course,
                        onValueChange = { course = it },
                        label = { Text(stringResource(R.string.course_label)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = { onGenerateBudgetReport(country, course) },
                        enabled = budgetReportState !is UiState.Loading && country.isNotBlank(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("estimate_budget_button")
                    ) {
                        if (budgetReportState is UiState.Loading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.calculating_budget))
                        } else {
                            Icon(Icons.Filled.CurrencyRupee, null, Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.estimate_budget_cta))
                        }
                    }
                }
            }
        }

        when (budgetReportState) {
            is UiState.Error -> {
                item {
                    ErrorPortalStateCard(
                        title = "Budget Estimator Unavailable",
                        message = budgetReportState.message
                    )
                }
            }

            is UiState.Success -> {
                val report = budgetReportState.data
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "${report.country} — Approximate Cost Tiers (INR)",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                BudgetTierChip("Low", report.lowTotalInr, Modifier.weight(1f))
                                BudgetTierChip("Moderate", report.moderateTotalInr, Modifier.weight(1f))
                                BudgetTierChip("High", report.highTotalInr, Modifier.weight(1f))
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            report.lineItems.forEach { item ->
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(item.label, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            item.frequency,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(item.localRange, style = MaterialTheme.typography.labelSmall)
                                        Text(
                                            item.inrRange,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "${report.currencyNote}\n${report.verificationDisclaimer}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }

                item {
                    Text(
                        text = stringResource(R.string.relevant_scholarships_title),
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                items(report.scholarships, key = { it.name }) { sch ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = sch.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "${sch.organization} • ${sch.type}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            DetailBullet("Approx. Value", sch.approxValue)
                            DetailBullet("Eligibility", sch.eligibility)
                            DetailBullet("Deadlines", sch.deadlineNote)
                            DetailBullet("Documents", sch.requiredDocuments)
                            DetailBullet("Official Portal", sch.officialSiteNote)
                        }
                    }
                }
            }

            else -> {}
        }
    }
}

@Composable
private fun BudgetTierChip(title: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
        shape = MaterialTheme.shapes.small,
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(8.dp)
        ) {
            Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.height(2.dp))
            Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun EnglishTestsTab() {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = stringResource(R.string.english_test_disclaimer),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }
        items(StudyBridzCatalog.englishExamGuides, key = { it.examName }) { guide ->
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = guide.examName,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    DetailBullet("Sections", guide.sections)
                    DetailBullet("Scoring Scale", guide.scoringScale)
                    DetailBullet("General Benchmarks", guide.typicalMinimum)
                    DetailBullet("Preparation Tips", guide.prepTips)
                }
            }
        }
    }
}
