package com.example.auth

import android.util.Log
import com.example.model.AccountStatuses
import com.example.model.AuthSessionState
import com.example.model.UserRole
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.auth.userProfileChangeRequest
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.functions.FirebaseFunctions
import com.google.firebase.functions.FirebaseFunctionsException
import com.google.firebase.functions.functions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

private const val TAG = "StudyBridzAuth"

fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

class AuthRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
    private val functions: FirebaseFunctions = Firebase.functions
) {

    suspend fun signIn(
        email: String,
        password: String,
        selectedRole: UserRole
    ): AuthSessionState {
        val cleanEmail = email.trim()
        return try {
            auth.signInWithEmailAndPassword(cleanEmail, password).await()
            verifyCurrentUserSession(expectedRole = selectedRole)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Sign-in failed", e)
            AuthSessionState.AccessDenied(
                title = "Sign-In Failed",
                message = mapAuthError(e)
            )
        }
    }

    suspend fun registerStudent(
        fullName: String,
        email: String,
        password: String
    ): AuthSessionState {
        val cleanName = fullName.trim()
        val cleanEmail = email.trim()
        return try {
            val user = try {
                auth.createUserWithEmailAndPassword(cleanEmail, password).await().user
            } catch (collision: FirebaseAuthUserCollisionException) {
                // Recover an interrupted prior registration if credentials match and no role claim was assigned yet
                val recoveredUser = try {
                    auth.signInWithEmailAndPassword(cleanEmail, password).await().user
                } catch (_: Exception) {
                    throw collision
                } ?: throw collision

                val existingRole = UserRole.fromClaim(
                    recoveredUser.getIdToken(true).await().claims["role"] as? String
                )
                if (existingRole != null) {
                    signOutSync()
                    throw collision
                }
                recoveredUser
            } ?: return AuthSessionState.AccessDenied(
                title = "Registration Failed",
                message = "Unable to initialize the new student account."
            )

            user.updateProfile(
                userProfileChangeRequest { displayName = cleanName }
            ).await()

            if (!user.isEmailVerified) {
                try {
                    user.sendEmailVerification().await()
                } catch (e: Exception) {
                    Log.w(TAG, "Email verification dispatch failed", e)
                }
            }

            // Server-trusted provisioning assigns custom claim { role: "student", status: "Active" }
            // and creates /users/{uid} in the named Firestore database.
            functions
                .getHttpsCallable("provisionStudentAccount")
                .call(
                    mapOf(
                        "fullName" to cleanName,
                        "email" to cleanEmail
                    )
                )
                .await()

            verifyCurrentUserSession(expectedRole = UserRole.STUDENT)
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseFunctionsException) {
            Log.e(TAG, "Cloud Function provisionStudentAccount failed: ${e.code}", e)
            signOutSync()
            val detail = when (e.code) {
                FirebaseFunctionsException.Code.NOT_FOUND,
                FirebaseFunctionsException.Code.UNIMPLEMENTED,
                FirebaseFunctionsException.Code.UNAVAILABLE ->
                    "Student role provisioning requires the 'provisionStudentAccount' Cloud Function to be deployed to Firebase. Deploy /functions and retry."
                else -> e.localizedMessage ?: "Server role provisioning failed."
            }
            AuthSessionState.AccessDenied("Provisioning Unavailable", detail)
        } catch (e: Exception) {
            Log.w(TAG, "Student registration failed", e)
            if (auth.currentUser != null) {
                signOutSync()
            }
            AuthSessionState.AccessDenied(
                title = "Registration Failed",
                message = mapAuthError(e)
            )
        }
    }

    suspend fun sendPasswordReset(email: String): Result<Unit> {
        return try {
            auth.sendPasswordResetEmail(email.trim()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(mapAuthError(e), e))
        }
    }

    suspend fun resendVerificationEmail(): Result<Unit> {
        return try {
            val user = auth.currentUser ?: return Result.failure(IllegalStateException("Not signed in."))
            user.sendEmailVerification().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(IllegalStateException(mapAuthError(e), e))
        }
    }

    suspend fun verifyCurrentUserSession(expectedRole: UserRole? = null): AuthSessionState {
        val user = auth.currentUser ?: return AuthSessionState.Unauthenticated
        return try {
            user.reload().await()
            val tokenResult = user.getIdToken(true).await()
            val claims = tokenResult.claims
            val claimRole = UserRole.fromClaim(claims["role"] as? String)
            val claimStatus = (claims["status"] as? String)?.trim().orEmpty()
                .ifBlank { AccountStatuses.ACTIVE }

            if (claimRole == null) {
                Log.w(TAG, "Missing or invalid Firebase custom claim 'role' for uid=${user.uid}")
                signOutSync()
                return AuthSessionState.AccessDenied(
                    title = "Role Verification Failed",
                    message = "This account does not have a verified server-side role claim. " +
                        "Students must register through the Student portal (with provisionStudentAccount deployed), " +
                        "Employees must be created by an Admin, and Admins must be provisioned via the Admin SDK bootstrap."
                )
            }

            if (expectedRole != null && claimRole != expectedRole) {
                Log.w(TAG, "Portal mismatch: selected=$expectedRole, verified=$claimRole")
                signOutSync()
                return AuthSessionState.AccessDenied(
                    title = "Portal Access Denied",
                    message = "Your verified account role is ${claimRole.label}. You cannot sign in to the ${expectedRole.label} Portal."
                )
            }

            if (claimStatus.equals(AccountStatuses.SUSPENDED, ignoreCase = true) ||
                claimStatus.equals(AccountStatuses.INACTIVE, ignoreCase = true)
            ) {
                signOutSync()
                return AuthSessionState.AccessDenied(
                    title = "Account $claimStatus",
                    message = "Your Study Bridz account is currently $claimStatus. Please contact Study Bridz administration (+91 9609123456)."
                )
            }

            // Cross-check live Firestore account status so immediate Admin suspension takes effect
            val firestoreStatus = fetchLiveAccountStatus(user.uid, claimRole)
            if (firestoreStatus.equals(AccountStatuses.SUSPENDED, ignoreCase = true) ||
                firestoreStatus.equals(AccountStatuses.INACTIVE, ignoreCase = true)
            ) {
                signOutSync()
                return AuthSessionState.AccessDenied(
                    title = "Account $firestoreStatus",
                    message = "Your Study Bridz account is currently $firestoreStatus. Please contact Study Bridz administration."
                )
            }

            if (claimRole == UserRole.STUDENT && !user.isEmailVerified) {
                return AuthSessionState.EmailVerificationRequired(
                    uid = user.uid,
                    email = user.email.orEmpty(),
                    displayName = user.displayName.orEmpty().ifBlank { "Student" }
                )
            }

            AuthSessionState.Authorized(
                uid = user.uid,
                email = user.email.orEmpty(),
                displayName = user.displayName.orEmpty().ifBlank { claimRole.label },
                role = claimRole,
                accountStatus = firestoreStatus
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Session verification failed", e)
            signOutSync()
            AuthSessionState.AccessDenied(
                title = "Verification Error",
                message = mapAuthError(e)
            )
        }
    }

    private suspend fun fetchLiveAccountStatus(uid: String, role: UserRole): String {
        return try {
            when (role) {
                UserRole.STUDENT -> {
                    val doc = db.collection("users").document(uid).get().await()
                    if (doc.exists()) {
                        doc.getString("accountStatus")?.takeIf { it.isNotBlank() } ?: AccountStatuses.ACTIVE
                    } else {
                        AccountStatuses.ACTIVE
                    }
                }
                UserRole.EMPLOYEE -> {
                    val doc = db.collection("employees").document(uid).get().await()
                    if (doc.exists()) {
                        doc.getString("status")?.takeIf { it.isNotBlank() } ?: AccountStatuses.ACTIVE
                    } else {
                        AccountStatuses.ACTIVE
                    }
                }
                UserRole.ADMIN -> AccountStatuses.ACTIVE
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Live status lookup skipped or denied: ${e.message}")
            AccountStatuses.ACTIVE
        }
    }

    suspend fun signOut() {
        signOutSync()
    }

    private suspend fun signOutSync() {
        withContext(NonCancellable) {
            auth.signOut()
        }
    }

    private fun mapAuthError(error: Throwable): String {
        val authEx = error as? FirebaseAuthException
        return when (authEx?.errorCode) {
            "ERROR_INVALID_EMAIL" -> "Please enter a valid email address."
            "ERROR_WRONG_PASSWORD", "ERROR_INVALID_CREDENTIAL" ->
                "Incorrect email or password. Please verify your credentials or reset your password."
            "ERROR_USER_NOT_FOUND" ->
                "No account found for this email address."
            "ERROR_USER_DISABLED" ->
                "This account has been disabled by an administrator."
            "ERROR_EMAIL_ALREADY_IN_USE" ->
                "An account with this email already exists. Try signing in instead."
            "ERROR_WEAK_PASSWORD" ->
                "Password must be at least 6 characters (8+ recommended)."
            "ERROR_TOO_MANY_REQUESTS" ->
                "Too many attempts. Please wait a moment before trying again."
            "ERROR_OPERATION_NOT_ALLOWED" ->
                "Email/Password sign-in is not yet enabled in Firebase Console -> Authentication -> Sign-in method."
            else -> error.localizedMessage ?: "Authentication error occurred."
        }
    }
}
