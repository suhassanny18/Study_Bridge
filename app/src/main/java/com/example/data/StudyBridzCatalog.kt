package com.example.data

import com.example.model.CountrySummary
import com.example.model.EnglishExamGuide
import com.example.model.RoadmapStageEntity

object StudyBridzCatalog {

    const val BUSINESS_NAME = "Study Bridz"
    const val TAGLINE = "Fly High With Us."
    const val CONTACT_PERSON = "Visalakshi Medaboyina"
    const val LOCATION = "Swaroop Nagar, Rajahmundry, Andhra Pradesh, India"
    const val PHONE_DISPLAY = "+91 9609123456"
    const val PHONE_DIAL = "+919609123456"
    const val OFFICIAL_PHONE = "+91 9542319999"
    const val OFFICIAL_EMAIL = "info@studybridz.com"
    const val OFFICIAL_WEBSITE = "https://www.studybridz.com"
    const val OFFICE_TIMINGS = "10:00 AM to 6:00 PM"

    const val INITIAL_COUNSELLOR_MESSAGE =
        "Hello! Welcome to Study Bridz. How can we help you with your study-abroad plans today?"

    val countryGuides = listOf(
        CountrySummary(
            name = "USA",
            tuitionGuidance = "Broad range across public & private universities (verify exact programme tuition on official university pages).",
            livingGuidance = "Varies widely by city (higher in metro hubs; lower in college towns).",
            postStudyWork = "F-1 OPT (12 months) with potential 24-month STEM OPT extension subject to official USCIS/DHS rules.",
            keyStrengths = "Flexible curriculum, extensive research & assistantship options, global career ecosystem.",
            officialImmigrationNote = "Check studyinthestates.dhs.gov & travel.state.gov for current F-1 visa policy."
        ),
        CountrySummary(
            name = "UK",
            tuitionGuidance = "Often 1-year Master's programmes, helping lower overall living duration.",
            livingGuidance = "London vs outside-London living cost tiers per UKVI maintenance rules.",
            postStudyWork = "Graduate Route visa policies are governed by UK Home Office; verify current duration before applying.",
            keyStrengths = "1-year intensive Master's, Russell Group & modern career-focused universities.",
            officialImmigrationNote = "Verify Student Route rules on gov.uk/student-visa."
        ),
        CountrySummary(
            name = "Canada",
            tuitionGuidance = "Public universities and DLI colleges with co-op options.",
            livingGuidance = "IRCC sets minimum proof-of-funds thresholds; verify updated GIC/living requirements.",
            postStudyWork = "Post-Graduation Work Permit (PGWP) eligibility depends on institution and programme rules.",
            keyStrengths = "Co-op integrated learning, welcoming multicultural campuses.",
            officialImmigrationNote = "Check canada.ca/en/immigration-refugees-citizenship for latest study permit caps & PGWP rules."
        ),
        CountrySummary(
            name = "Germany",
            tuitionGuidance = "Many public universities have zero or low tuition (check state-specific non-EU policies such as Baden-Württemberg or TUM).",
            livingGuidance = "Blocked account (Sperrkonto) requirement updated periodically by German authorities.",
            postStudyWork = "Job-seeker residence permit options post-graduation subject to official German rules.",
            keyStrengths = "Strong engineering, automotive, AI, and research reputation with high affordability.",
            officialImmigrationNote = "Check make-it-in-germany.com and daad.de for verified tuition & visa updates."
        ),
        CountrySummary(
            name = "Australia",
            tuitionGuidance = "Group of Eight & technology universities; check scholarship waivers.",
            livingGuidance = "Department of Home Affairs updates financial capacity requirements periodically.",
            postStudyWork = "Temporary Graduate visa (Subclass 485) rules vary by degree & regional campus.",
            keyStrengths = "High quality of life, strong STEM, healthcare, and business programmes.",
            officialImmigrationNote = "Verify Subclass 500 rules at immi.homeaffairs.gov.au."
        ),
        CountrySummary(
            name = "Ireland",
            tuitionGuidance = "Competitive European tuition with 1-year taught Master's programmes.",
            livingGuidance = "Dublin housing costs are higher than Cork, Galway, or Limerick.",
            postStudyWork = "Third Level Graduate Programme (Stamp 1G) subject to Irish Immigration Service rules.",
            keyStrengths = "English-speaking EU tech & pharma hub.",
            officialImmigrationNote = "Check irishimmigration.ie for Stamp 2 & financial requirements."
        ),
        CountrySummary(
            name = "Netherlands",
            tuitionGuidance = "Research universities & Universities of Applied Sciences with many English-taught degrees.",
            livingGuidance = "Moderate to high urban housing costs; apply early for student housing.",
            postStudyWork = "Orientation Year (Zoekjaar) permit options for graduates.",
            keyStrengths = "Strong engineering, sustainability, business, and international classrooms.",
            officialImmigrationNote = "Verify requirements at ind.nl and studyinnl.org."
        ),
        CountrySummary(
            name = "New Zealand",
            tuitionGuidance = "All 8 public universities globally ranked with transparent fee bands.",
            livingGuidance = "Immigration New Zealand sets annual living-fund benchmarks.",
            postStudyWork = "Post Study Work Visa depends on qualification level and duration.",
            keyStrengths = "Safe, research-friendly environment with personalized campus support.",
            officialImmigrationNote = "Verify visa rules at immigration.govt.nz."
        )
    )

    val englishExamGuides = listOf(
        EnglishExamGuide(
            examName = "IELTS Academic",
            sections = "Listening (30m), Reading (60m), Writing (60m), Speaking (11-14m face-to-face or video call).",
            scoringScale = "Band 0.0 to 9.0 (in 0.5 increments), overall + individual section bands.",
            typicalMinimum = "Commonly 6.0-6.5 overall for Bachelor's/Master's (higher for top programmes); always check university section minimums.",
            prepTips = "Practice Academic Task 1 data interpretation & Task 2 essays under strict timing; focus on paraphrasing in Reading."
        ),
        EnglishExamGuide(
            examName = "TOEFL iBT",
            sections = "Reading, Listening, Speaking, Writing (computer-delivered academic format).",
            scoringScale = "0 to 120 total (0-30 per section).",
            typicalMinimum = "Often 79-90+ for Master's/Bachelor's (100+ for highly selective programmes); verify section cutoffs.",
            prepTips = "Build integrated Speaking & Writing note-taking habits combining reading passages with lecture audio."
        ),
        EnglishExamGuide(
            examName = "PTE Academic",
            sections = "Speaking & Writing, Reading, Listening (fully computer-scored).",
            scoringScale = "10 to 90 overall and per communicative skill.",
            typicalMinimum = "Often 58-65+ overall; verify whether your target country/university/visa accepts PTE Academic.",
            prepTips = "Maintain steady speaking pace and clarity for microphone capture; practice Read Aloud and Summarize Spoken Text."
        )
    )

    fun defaultRoadmapStages(): List<RoadmapStageEntity> = listOf(
        RoadmapStageEntity(
            stageNumber = 1L,
            title = "Stage 1: Profile Evaluation",
            summary = "Assess academic background, CGPA/percentage, backlogs, work experience, and total INR budget.",
            timeline = "12-14 months before intake",
            tasks = listOf(
                "Confirm target degree (Bachelor's / Master's / Other) & preferred course",
                "Calculate CGPA/percentage and document any backlogs",
                "Define realistic total & annual education budget in INR"
            ),
            completedTasks = emptyList(),
            completed = false
        ),
        RoadmapStageEntity(
            stageNumber = 2L,
            title = "Stage 2: Country and University Selection",
            summary = "Compare study destinations and shortlist Ambitious, Target, and Safer university options.",
            timeline = "10-12 months before intake",
            tasks = listOf(
                "Compare 2-3 suitable countries across tuition, living & visa policies",
                "Shortlist universities in Ambitious, Target & Safer categories",
                "Verify official course prerequisites & intakes on university websites"
            ),
            completedTasks = emptyList(),
            completed = false
        ),
        RoadmapStageEntity(
            stageNumber = 3L,
            title = "Stage 3: Examination Preparation",
            summary = "Prepare for IELTS Academic, TOEFL iBT, PTE Academic, or required aptitude tests (GRE/GMAT if applicable).",
            timeline = "8-10 months before intake",
            tasks = listOf(
                "Confirm which English test each shortlisted university accepts",
                "Take a diagnostic mock test and plan weekly study schedule",
                "Book official test date and achieve target overall & section scores"
            ),
            completedTasks = emptyList(),
            completed = false
        ),
        RoadmapStageEntity(
            stageNumber = 4L,
            title = "Stage 4: Document Preparation",
            summary = "Compile verified academic, personal, and financial documents ahead of priority deadlines.",
            timeline = "6-8 months before intake",
            tasks = listOf(
                "Academic transcripts & provisional/degree certificates",
                "Valid Passport (check expiry >= 6 months beyond travel)",
                "Tailored Statement of Purpose (SOP)",
                "2-3 Letters of Recommendation (LORs) from faculty/managers",
                "Academic/Professional Resume or CV",
                "Official English proficiency test score report",
                "Initial financial/sponsorship readiness documents"
            ),
            completedTasks = emptyList(),
            completed = false
        ),
        RoadmapStageEntity(
            stageNumber = 5L,
            title = "Stage 5: University Applications",
            summary = "Submit accurate applications and scholarship essays before university priority deadlines.",
            timeline = "5-7 months before intake",
            tasks = listOf(
                "Review programme-specific deadlines & application fees",
                "Submit university portals and upload attested documents",
                "Apply separately for merit/need/government scholarships where required"
            ),
            completedTasks = emptyList(),
            completed = false
        ),
        RoadmapStageEntity(
            stageNumber = 6L,
            title = "Stage 6: Admission Decisions",
            summary = "Evaluate conditional and unconditional offers, scholarship awards, and deposit deadlines.",
            timeline = "3-5 months before intake",
            tasks = listOf(
                "Compare offer letters, tuition waivers & living costs",
                "Fulfill any conditional offer requirements (final transcripts/test scores)",
                "Accept chosen offer and pay required tuition deposit"
            ),
            completedTasks = emptyList(),
            completed = false
        ),
        RoadmapStageEntity(
            stageNumber = 7L,
            title = "Stage 7: Financial and Visa Preparation",
            summary = "Arrange education loans/liquid funds and follow the destination's official government immigration checklist.",
            timeline = "2-3 months before intake",
            tasks = listOf(
                "Check latest rules on official government immigration website",
                "Prepare education loan sanction, bank statements, or blocked account",
                "Complete medical/biometrics & submit official student visa application"
            ),
            completedTasks = emptyList(),
            completed = false
        ),
        RoadmapStageEntity(
            stageNumber = 8L,
            title = "Stage 8: Pre-departure Preparation",
            summary = "Finalize student accommodation, travel bookings, health insurance, and university orientation.",
            timeline = "1 month before intake",
            tasks = listOf(
                "Confirm on-campus or verified student accommodation",
                "Arrange health insurance, forex card & flight booking",
                "Complete online university enrolment & pre-departure checklist"
            ),
            completedTasks = emptyList(),
            completed = false
        )
    )
}
