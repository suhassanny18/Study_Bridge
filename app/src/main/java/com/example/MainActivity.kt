package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.auth.AuthRepository
import com.example.auth.authStateFlow
import com.example.core.configureAppCheck
import com.example.model.AuthSessionState
import com.example.model.UserRole
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.EmailVerificationGateScreen
import com.example.ui.screens.admin.AdminPortal
import com.example.ui.screens.employee.EmployeePortal
import com.example.ui.screens.student.StudentPortal
import com.example.ui.theme.StudyBridzTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure App Check with launch intent before any UI, ViewModels, or Firebase calls
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            StudyBridzTheme {
                StudyBridzRoot()
            }
        }
    }
}

@Composable
fun StudyBridzRoot(auth: FirebaseAuth = Firebase.auth) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val authRepository = remember(context) {
        val db = FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))
        AuthRepository(db = db, auth = auth)
    }

    val currentUser by auth.authStateFlow()
        .collectAsStateWithLifecycle(initialValue = auth.currentUser)

    var sessionState by remember {
        mutableStateOf<AuthSessionState>(
            if (auth.currentUser == null) AuthSessionState.Unauthenticated else AuthSessionState.Verifying
        )
    }
    var isAuthOperationInProgress by remember { mutableStateOf(false) }
    var authErrorBanner by remember { mutableStateOf<String?>(null) }

    // Whenever FirebaseAuth user changes (cold start restored user, or sign out),
    // verify the server-signed ID token custom claims before admitting to any portal.
    // Skip while AuthScreen is actively running signIn() or registerStudent() so
    // server-side provisioning (provisionStudentAccount) can finish uninterrupted.
    LaunchedEffect(currentUser?.uid) {
        if (isAuthOperationInProgress) return@LaunchedEffect
        val user = currentUser
        if (user == null) {
            sessionState = AuthSessionState.Unauthenticated
        } else {
            val currentAuth = sessionState
            val alreadyMatchesCurrentUid =
                (currentAuth is AuthSessionState.Authorized && currentAuth.uid == user.uid) ||
                (currentAuth is AuthSessionState.EmailVerificationRequired && currentAuth.uid == user.uid)
            if (!alreadyMatchesCurrentUid) {
                sessionState = AuthSessionState.Verifying
                val verified = authRepository.verifyCurrentUserSession(expectedRole = null)
                if (verified is AuthSessionState.AccessDenied) {
                    authErrorBanner = "${verified.title}: ${verified.message}"
                    sessionState = AuthSessionState.Unauthenticated
                } else {
                    sessionState = verified
                }
            }
        }
    }

    val handleSignOut: () -> Unit = {
        scope.launch {
            authRepository.signOut()
            authErrorBanner = null
            sessionState = AuthSessionState.Unauthenticated
        }
    }

    when (val state = sessionState) {
        is AuthSessionState.Unauthenticated -> {
            AuthScreen(
                authRepository = authRepository,
                externalError = authErrorBanner,
                onAuthOperationChange = { inProgress -> isAuthOperationInProgress = inProgress },
                onSessionResolved = { resolved ->
                    authErrorBanner = null
                    sessionState = resolved
                }
            )
        }

        is AuthSessionState.AccessDenied -> {
            AuthScreen(
                authRepository = authRepository,
                externalError = "${state.title}: ${state.message}",
                onAuthOperationChange = { inProgress -> isAuthOperationInProgress = inProgress },
                onSessionResolved = { resolved ->
                    authErrorBanner = null
                    sessionState = resolved
                }
            )
        }

        is AuthSessionState.Verifying -> {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxSize()
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator()
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Verifying portal credentials…",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }

        is AuthSessionState.EmailVerificationRequired -> {
            EmailVerificationGateScreen(
                email = state.email,
                authRepository = authRepository,
                onVerified = { resolved -> sessionState = resolved },
                onSignedOut = handleSignOut
            )
        }

        is AuthSessionState.Authorized -> {
            key("${state.uid}_${state.role.claimValue}") {
                when (state.role) {
                    UserRole.STUDENT -> StudentPortal(
                        currentUserId = state.uid,
                        displayName = state.displayName,
                        email = state.email,
                        onSignOut = handleSignOut
                    )
                    UserRole.EMPLOYEE -> EmployeePortal(
                        currentUserId = state.uid,
                        displayName = state.displayName,
                        onSignOut = handleSignOut
                    )
                    UserRole.ADMIN -> AdminPortal(
                        currentUserId = state.uid,
                        adminEmail = state.email,
                        onSignOut = handleSignOut
                    )
                }
            }
        }
    }
}

