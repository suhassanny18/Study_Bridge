# Study Bridz — AI-Powered Study Abroad Counselling

<p align="center">
  <strong>Your journey to studying abroad, organised in one place.</strong>
</p>

<p align="center">
  An Android-based study abroad counselling platform that combines AI-powered guidance, student profile management, university recommendations, personalised roadmaps, and employee-assisted counselling.
</p>

---

## Table of Contents

- [Overview](#overview)
- [Core Features](#core-features)
- [User Roles](#user-roles)
- [Technology Stack](#technology-stack)
- [System Architecture](#system-architecture)
- [Application Workflows](#application-workflows)
- [AI Architecture](#ai-architecture)
- [Firebase Backend](#firebase-backend)
- [Security and Access Control](#security-and-access-control)
- [Project Structure](#project-structure)
- [Getting Started](#getting-started)
- [Environment Configuration](#environment-configuration)
- [Deployment](#deployment)
- [Current Implementation and Remaining Work](#current-implementation-and-remaining-work)

---

## Overview

**Study Bridz** is an AI-powered study abroad counselling application designed to simplify the process of planning international education.

Students can explore study destinations, understand university eligibility, receive personalised recommendations, estimate expenses, and follow a structured preparation roadmap.

The application also provides dedicated portals for employees and administrators to manage students, counselling activities, and platform operations.

### What problem does it solve?

Students planning to study abroad often struggle with:

- Identifying suitable countries and universities.
- Understanding admission requirements.
- Estimating tuition fees and living expenses.
- Finding scholarships and funding opportunities.
- Organising application tasks and deadlines.
- Getting consistent counselling support.

Study Bridz brings these activities into a single platform with AI-assisted guidance and human counselling support.

---

## Core Features

### 1. AI Study Abroad Counsellor

- Conversational AI assistance.
- Study destination guidance.
- University recommendations.
- Eligibility-related guidance.
- Personalised study abroad roadmaps.
- Budget and scholarship guidance.
- Student-context-aware responses.

### 2. Student Management

- Student registration and authentication.
- Student profile creation and updates.
- Academic information management.
- Preferred country and course details.
- Budget and scholarship preferences.
- Employee assignment and counselling progress.

### 3. University Recommendations

- University suggestions based on student information.
- Ambitious, Target, and Safer Options categories.
- Course and location information.
- Tuition and living expense information.
- Eligibility and English-language requirements.
- University shortlisting.

### 4. Personalised Roadmap

- Structured study abroad preparation stages.
- Tasks associated with each stage.
- Task completion tracking.
- Progress monitoring.

### 5. Employee Portal

- Access to assigned students.
- Student counselling information.
- Counselling progress management.
- Internal counselling notes.
- Student-related workflow management.

### 6. Admin Portal

- Employee account creation.
- User role management.
- Account activation, deactivation, and suspension.
- Administrative access control.
- Audit logging of administrative operations.

---

## User Roles

The application supports three primary roles.

| Role | Responsibility |
|---|---|
| Student | Uses AI counselling, manages academic profile, explores universities, and tracks preparation |
| Employee | Supports assigned students and manages counselling activities |
| Admin | Manages employees, account permissions, and platform administration |

### Role-based access

```mermaid
flowchart TD
    A["Open Study Bridz"] --> B["Authentication"]
    B --> C{"Identify User Role"}
    C -->|Student| D["Student Portal"]
    C -->|Employee| E["Employee Portal"]
    C -->|Admin| F["Admin Portal"]
    D --> G["AI Counsellor and Student Features"]
    E --> H["Assigned Student Management"]
    F --> I["Employee and Account Administration"]
```

---

## Technology Stack

### Android Application

| Technology | Purpose |
|---|---|
| Kotlin | Main application programming language |
| Jetpack Compose | Declarative Android UI |
| Android SDK | Android application platform |
| AndroidX Lifecycle | Lifecycle-aware application components |
| ViewModel | UI-related state management |
| Navigation Compose | Navigation between application screens |
| Kotlin Coroutines | Asynchronous operations |
| OkHttp | HTTP communication with external AI APIs |

### Backend and Cloud Services

| Technology | Purpose |
|---|---|
| Firebase Authentication | User authentication |
| Cloud Firestore | Application data storage |
| Firebase Cloud Storage | Student document storage |
| Firebase Cloud Functions | Server-side business logic |
| Firebase Admin SDK | Privileged server-side Firebase operations |
| Firebase App Check | Application authenticity protection |
| Firestore Security Rules | Database access control |
| Storage Security Rules | File access control |

### AI Integration

| Technology | Purpose |
|---|---|
| External LLM APIs | AI-generated counselling responses |
| OkHttp | Sends HTTP requests to AI providers |
| Kotlin JSON handling | Processes structured AI responses |

The repository's `.env.example` currently declares a `Grok_Api` key. Configure the actual provider and model according to the AI service implementation.

---

## System Architecture

Study Bridz uses a **native Android client with Firebase-managed backend services**.

The Android application handles the user interface, navigation, user interactions, and client-side application logic.

Firebase provides authentication, database, file storage, and server-side execution through Cloud Functions.

```mermaid
flowchart TB
    subgraph CLIENT["Android Application"]
        UI["Jetpack Compose UI"]
        NAV["Navigation and ViewModels"]
        SERVICES["Application Services"]
        AI["AI Service"]
    end

    subgraph CLOUD["Firebase / Google Cloud"]
        AUTH["Firebase Authentication"]
        DB["Cloud Firestore"]
        STORAGE["Firebase Cloud Storage"]
        FUNCTIONS["Cloud Functions"]
        ADMIN["Firebase Admin SDK"]
    end

    LLM["External LLM API"]

    UI --> NAV
    NAV --> SERVICES
    SERVICES --> AUTH
    SERVICES --> DB
    SERVICES --> STORAGE
    SERVICES --> FUNCTIONS
    AI --> LLM
    FUNCTIONS --> ADMIN
    ADMIN --> DB
    ADMIN --> AUTH
```

### Architecture explanation

1. **Android UI:** Displays the Student, Employee, and Admin interfaces.
2. **ViewModels and application services:** Coordinate user actions and application operations.
3. **Firebase Authentication:** Handles user identity and authentication.
4. **Cloud Firestore:** Stores application records and student-related information.
5. **Cloud Storage:** Stores uploaded student documents.
6. **Cloud Functions:** Executes trusted server-side operations.
7. **External LLM API:** Generates AI responses and counselling guidance.

**Important:** Firebase Cloud Functions provide backend execution without requiring a separately managed application server. They are not the same thing as Firebase Hosting.

---

## Application Workflows

### 1. Authentication and Portal Selection

```mermaid
flowchart TD
    A["Launch Application"] --> B["Login / Registration"]
    B --> C["Firebase Authentication"]
    C --> D{"Authenticated?"}
    D -->|No| E["Show Authentication Error"]
    D -->|Yes| F["Read Role and Account Status"]
    F --> G{"Account Active?"}
    G -->|No| H["Block Portal Access"]
    G -->|Yes| I{"User Role"}
    I -->|Student| J["Student Portal"]
    I -->|Employee| K["Employee Portal"]
    I -->|Admin| L["Admin Portal"]
```

### 2. Student Journey

```mermaid
flowchart TD
    A["Student Registration"] --> B["Account Provisioning"]
    B --> C["Create / Update Student Profile"]
    C --> D["AI Counselling"]
    D --> E["University Recommendations"]
    E --> F["Save University Shortlist"]
    D --> G["Generate Personalised Roadmap"]
    G --> H["Track Preparation Tasks"]
    H --> I["Continue Counselling"]
    I --> J["Employee Support"]
```

### 3. AI Counselling Workflow

```mermaid
flowchart TD
    A["Student Enters Message"] --> B["Build Student Context"]
    B --> C["Prepare System Instructions"]
    C --> D["Send Request to LLM API"]
    D --> E["Receive Model Response"]
    E --> F["Process Response"]
    F --> G["Display Response"]
    G --> H["Persist Conversation"]
```

### 4. Admin Creates an Employee

```mermaid
flowchart TD
    A["Admin Opens Employee Management"] --> B["Enter Employee Details"]
    B --> C["Call createEmployeeAccount"]
    C --> D["Verify Admin Authentication"]
    D --> E{"Admin Active?"}
    E -->|No| F["Reject Request"]
    E -->|Yes| G["Validate Employee Details"]
    G --> H["Create Firebase Auth Account"]
    H --> I["Assign Employee Role and Status"]
    I --> J["Create Employee Firestore Record"]
    J --> K["Write Audit Log"]
    K --> L["Return Success Response"]
```

### 5. Account Status Management

```mermaid
flowchart TD
    A["Admin Selects User"] --> B["Choose New Status"]
    B --> C["Call updateUserAccountStatus"]
    C --> D["Validate Admin Permissions"]
    D --> E["Update Firebase Auth Account"]
    E --> F["Update Custom Claims"]
    F --> G["Revoke Refresh Tokens"]
    G --> H["Synchronise Firestore Status"]
    H --> I["Write Audit Log"]
```

---

## AI Architecture

Study Bridz uses an AI service to provide study abroad-related capabilities.

### Main AI capabilities

| Capability | Responsibility |
|---|---|
| Conversational Counselling | Answers student questions |
| Profile Extraction | Extracts relevant student details from conversations |
| University Recommendations | Generates university suggestions |
| Personalised Roadmap | Creates structured preparation plans |
| Budget Guidance | Provides estimated budget and scholarship guidance |

### AI request lifecycle

```mermaid
sequenceDiagram
    participant S as Student
    participant A as Android App
    participant C as AI Service
    participant L as External LLM API
    participant F as Firestore

    S->>A: Submit question
    A->>C: Send message and student context
    C->>C: Build system instructions
    C->>L: Send model request
    L-->>C: Return AI response
    C-->>A: Processed response
    A-->>S: Display answer
    A->>F: Save conversation
```

### Important architectural distinction

The current implementation should be understood as a central AI service with multiple specialised capabilities.

It should not be described as a fully autonomous multi-agent workforce or a supervisor-agent architecture unless those components are implemented separately.

---

## Firebase Backend

Firebase is responsible for several backend operations.

### Firebase Authentication

Used for:

- User registration and login.
- Maintaining authenticated user identity.
- Managing user account status.
- Assigning custom role claims.

### Cloud Firestore

Stores application information such as:

- Student profiles.
- Employee records.
- Student conversations.
- Saved universities.
- Roadmap stages.
- Counselling leads.
- Internal counselling notes.
- Other application workflow records.

### Firebase Cloud Storage

Used for student document storage.

The configured Storage rules restrict file access based on account role and student ownership or employee assignment.

The configured upload validation permits PDF, JPEG, PNG, DOC, and DOCX files up to 10 MB.

### Firebase Cloud Functions

The current `functions/index.js` exports the following callable functions:

| Function | Purpose |
|---|---|
| `provisionStudentAccount` | Assigns the Student role and provisions the student's Firestore record |
| `createEmployeeAccount` | Creates an Employee authentication account and Firestore record |
| `updateUserAccountStatus` | Activates, deactivates, or suspends an account |
| `manageUserRole` | Updates a user's role and associated account information |

### Backend execution flow

```mermaid
flowchart TD
    A["Android Client"] --> B["Firebase Callable Function"]
    B --> C["Authenticate Request"]
    C --> D["Validate Role and Permissions"]
    D --> E["Execute Server-side Logic"]
    E --> F["Firebase Admin SDK"]
    F --> G["Firebase Authentication"]
    F --> H["Cloud Firestore"]
    E --> I["Write Audit Log"]
    E --> J["Return Response"]
    J --> A
```

---

## Security and Access Control

Security is enforced at multiple levels.

### Authentication and roles

The application uses Firebase Authentication and custom claims to identify user roles:

- `student`
- `employee`
- `admin`

Account status values include:

- `Active`
- `Inactive`
- `Suspended`

### Firestore Security Rules

The Firestore rules implement:

- Default-deny access.
- Role-based permissions.
- Student ownership checks.
- Employee-to-student assignment checks.
- Field validation.
- Restrictions on sensitive counselling information.

### Storage Security Rules

The Storage rules implement:

- Default-deny access.
- Student ownership checks.
- Assigned employee access.
- Admin access.
- File type and file size validation.

### Administrative audit logging

Administrative operations are recorded in the `audit_logs` collection with details such as:

- Actor UID and role.
- Action performed.
- Target type and ID.
- Action details.
- Server timestamp.

---

## Project Structure

The repository currently contains the following major areas:

```text
Study_Bridge/
│
├── app/                         # Android application
│
├── functions/
│   └── index.js                 # Firebase Cloud Functions
│
├── gradle/                      # Gradle configuration
│
├── public/
│   └── assets/
│       └── aistudio/            # AI Studio assets
│
├── scripts/                     # Project scripts
│
├── .env.example                 # Example API-key configuration
├── build.gradle.kts             # Root Gradle configuration
├── settings.gradle.kts          # Gradle project settings
├── gradle.properties            # Gradle properties
│
├── firebase.json                # Firebase deployment configuration
├── firebase-blueprint.json      # Firebase project blueprint
├── firestore.rules              # Firestore security rules
├── firestore.indexes.json       # Firestore composite indexes
├── storage.rules                # Firebase Storage security rules
│
└── README.md
```

---

## Getting Started

### Prerequisites

Install the following:

- Android Studio.
- Android SDK compatible with the project.
- JDK compatible with the configured Gradle toolchain.
- A Firebase project with the required services enabled.
- An API key for the configured AI provider.

### 1. Clone the repository

```bash
git clone https://github.com/suhassanny18/Study_Bridge.git

cd Study_Bridge
```

### 2. Open the Android project

1. Open Android Studio.
2. Select **Open**.
3. Choose the cloned `Study_Bridge` directory.
4. Allow Gradle synchronisation to finish.
5. Resolve any SDK or Gradle compatibility prompts.

### 3. Configure the environment

Create a `.env` file in the project root.

Use the variable expected by the current application configuration. The committed example currently contains:

```env
Grok_Api=YOUR_GROK_API_KEY
```

Do not commit the actual `.env` file or expose API keys in screenshots, logs, or public repositories.

### 4. Configure Firebase

Ensure the Android application is connected to the correct Firebase project.

Enable and configure:

- Firebase Authentication.
- Cloud Firestore.
- Firebase Cloud Storage.
- Firebase Cloud Functions.
- Firebase App Check.

The repository includes Firebase configuration and security-rule files. Verify that the Firebase project and database configuration match the environment being used.

### 5. Run the application

1. Select an Android emulator or connect a physical Android device.
2. Allow Gradle to build the application.
3. Click **Run** in Android Studio.
4. Complete the authentication flow.

---

## Environment Configuration

| Configuration | Purpose |
|---|---|
| `.env` | Local secrets and API-key configuration |
| `.env.example` | Example environment variable names |
| Firebase configuration | Connects the Android application to Firebase |
| `firebase.json` | Configures Firebase deployment targets |
| `firestore.rules` | Defines database permissions |
| `storage.rules` | Defines file-storage permissions |

**Important configuration note:** The existing repository README refers to `GEMINI_API_KEY`, while the current `.env.example` declares `Grok_Api`. These names must be reconciled with the actual AI service implementation before publishing final setup instructions.

---

## Deployment

Study Bridz uses managed Firebase infrastructure for its backend operations.

### Deploy Cloud Functions

From the project root, after installing the Firebase CLI and authenticating with the correct Firebase project:

```bash
firebase login
firebase use YOUR_FIREBASE_PROJECT_ID
firebase deploy --only functions
```

### Deploy Firestore Rules and Indexes

```bash
firebase deploy --only firestore
```

### Deploy Storage Rules

```bash
firebase deploy --only storage
```

### Build the Android application

Use Android Studio to generate the APK or Android App Bundle.

Before a production release:

- Configure release signing credentials.
- Verify Firebase project configuration.
- Confirm all API keys are protected.
- Test authentication and role-based permissions.
- Test the application on physical devices.
- Verify Cloud Functions deployment and logs.

**Hosting clarification:** The repository's Firebase configuration declares Firestore, Storage, and Functions deployment targets. It does not currently declare a Firebase Hosting target. The Android application is built and distributed separately from the Cloud Functions backend.

---

## Current Implementation and Remaining Work

This section distinguishes existing repository capabilities from enhancements that should not yet be presented as completed features.

### Existing implementation

- [x] Android application structure.
- [x] Kotlin and Jetpack Compose configuration.
- [x] Firebase Authentication integration.
- [x] Cloud Firestore integration.
- [x] Firebase Storage integration.
- [x] Firebase Cloud Functions configuration.
- [x] Student account provisioning function.
- [x] Admin-only employee creation function.
- [x] Account status management function.
- [x] User role management function.
- [x] Administrative audit logging.
- [x] Firestore security rules.
- [x] Storage security rules.
- [x] Firestore composite indexes.
- [x] External AI API configuration.

### Enhancements to complete or verify

- [ ] Reconcile the AI provider and environment variable naming across the application and README.
- [ ] Verify that API secrets are not exposed in the distributed Android application.
- [ ] Move privileged or secret-dependent AI operations to a protected backend endpoint where appropriate.
- [ ] Complete and test AI response validation and structured error handling.
- [ ] Verify profile extraction and university recommendation accuracy.
- [ ] Add comprehensive automated tests for Cloud Functions.
- [ ] Test Firestore and Storage rules using the Firebase Emulator Suite.
- [ ] Verify document upload, review, and re-upload workflows end to end.
- [ ] Verify appointment booking and counselling workflow persistence.
- [ ] Verify notification creation, delivery, and read-state synchronisation.
- [ ] Add production deployment and environment documentation.
- [ ] Add application screenshots and a demonstration video.
- [ ] Configure CI/CD for automated testing and deployment.
- [ ] Add monitoring, logging, and production error reporting.

### Future AI enhancements

These are proposed extensions, not claims about the current implementation.

- [ ] Explicit AI tool/function calling for application actions.
- [ ] Structured tool schemas and validated action arguments.
- [ ] Human approval before sensitive AI-triggered operations.
- [ ] Persistent conversational memory with controlled retrieval.
- [ ] Retrieval-Augmented Generation (RAG) using verified study-abroad information.
- [ ] Workflow orchestration for multi-step counselling tasks.
- [ ] Supervisor-based coordination of specialised AI agents.
- [ ] Telegram integration.
- [ ] Google Sheets integration.
- [ ] Gmail integration.

---

## Important Architecture Notes

1. Study Bridz is a native Android application, not a React web application.
2. Firebase provides managed backend services, but application-specific server-side logic still exists in Firebase Cloud Functions.
3. Firebase Authentication, Firestore, Storage, and Cloud Functions are separate services with different responsibilities.
4. An AI API call is different from a Firebase API call.
5. A Kotlin function does not automatically make an API request; it only does so when it invokes a network or service operation.
6. The existing Cloud Functions provide server-side execution without requiring a continuously running, self-managed application server.
7. The current central AI service should not be described as a multi-agent workforce until autonomous agents and their orchestration are actually implemented.

---

## Contributing

Contributions and improvements are welcome.

1. Fork the repository.
2. Create a feature branch.
3. Implement and test your changes.
4. Commit your changes with a meaningful message.
5. Submit a pull request.

---

## Repository

**GitHub:** [suhassanny18/Study_Bridge](https://github.com/suhassanny18/Study_Bridge)

**Application:** Study Bridz

**Platform:** Android

**Category:** AI-powered Study Abroad Counselling

---

<p align="center">
  <strong>Study Bridz</strong><br/>
  Making the study abroad journey more structured, informed, and accessible.
</p>
