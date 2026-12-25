package com.krishinest_ai.data

import com.google.android.gms.tasks.Task
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.UserProfileChangeRequest
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class FirebaseSessionData(
    val uid: String,
    val email: String,
    val displayName: String?,
    val emailVerified: Boolean,
    val role: String,
    val idToken: String,
    val expiresAtMillis: Long,
)

/**
 * Direct Firebase Authentication client using google-services.json (project: krishinest-ai).
 * Matches Backend/app/modules/auth/service.py so login, registration, password reset,
 * and role claims work directly inside the APK without requiring the local FastAPI server.
 */
class FirebaseAuthClient(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
) {
    suspend fun login(email: String, password: String): ApiResult<FirebaseSessionData> {
        val cleanEmail = email.trim().lowercase()
        return try {
            val result = auth.signInWithEmailAndPassword(cleanEmail, password).awaitTask()
            val user = result.user ?: return ApiResult.Error(
                message = "Sign-in succeeded but no user profile was returned.",
                code = "invalid_credentials",
            )
            ApiResult.Success(buildSession(user, forceRefresh = true))
        } catch (e: Exception) {
            mapFirebaseError(e, isSignIn = true)
        }
    }

    suspend fun register(
        displayName: String,
        email: String,
        password: String,
    ): ApiResult<FirebaseSessionData> {
        val cleanEmail = email.trim().lowercase()
        val cleanName = displayName.trim()
        return try {
            val result = auth.createUserWithEmailAndPassword(cleanEmail, password).awaitTask()
            val user = result.user ?: return ApiResult.Error(
                message = "Account created but no user session was returned.",
                code = "auth_error",
            )
            if (cleanName.isNotEmpty()) {
                runCatching {
                    val req = UserProfileChangeRequest.Builder()
                        .setDisplayName(cleanName)
                        .build()
                    user.updateProfile(req).awaitTask()
                }
            }
            ApiResult.Success(buildSession(user, forceRefresh = true, fallbackName = cleanName))
        } catch (e: Exception) {
            mapFirebaseError(e, isSignIn = false)
        }
    }

    suspend fun getCurrentSession(forceRefresh: Boolean = false): ApiResult<FirebaseSessionData?> {
        val user = auth.currentUser ?: return ApiResult.Success(null)
        return try {
            ApiResult.Success(buildSession(user, forceRefresh = forceRefresh))
        } catch (e: Exception) {
            mapFirebaseError(e, isSignIn = true)
        }
    }

    suspend fun sendPasswordReset(email: String): ApiResult<String> {
        val cleanEmail = email.trim().lowercase()
        return try {
            auth.sendPasswordResetEmail(cleanEmail).awaitTask()
            ApiResult.Success("If that account exists, a password reset email has been sent.")
        } catch (e: FirebaseAuthInvalidUserException) {
            // Keep neutral non-enumerating response matching Backend/app/modules/auth/router.py
            ApiResult.Success("If that account exists, a password reset email has been sent.")
        } catch (e: Exception) {
            mapFirebaseError(e, isSignIn = false)
        }
    }

    suspend fun sendEmailVerification(): ApiResult<String> {
        val user = auth.currentUser ?: return ApiResult.Error("Please sign in again.")
        return try {
            user.sendEmailVerification().awaitTask()
            val email = user.email.orEmpty()
            ApiResult.Success(
                if (email.isNotBlank()) "Verification link sent to $email. Check your inbox."
                else "Verification link sent. Check your inbox.",
            )
        } catch (e: Exception) {
            mapFirebaseError(e, isSignIn = false)
        }
    }

    suspend fun reloadEmailVerified(): ApiResult<Boolean> {
        val user = auth.currentUser ?: return ApiResult.Error("Please sign in again.")
        return try {
            user.reload().awaitTask()
            ApiResult.Success(user.isEmailVerified)
        } catch (e: Exception) {
            mapFirebaseError(e, isSignIn = true)
        }
    }

    fun signOut() {
        runCatching { auth.signOut() }
    }

    private suspend fun buildSession(
        user: FirebaseUser,
        forceRefresh: Boolean,
        fallbackName: String? = null,
    ): FirebaseSessionData {
        val tokenResult = user.getIdToken(forceRefresh).awaitTask()
        val token = tokenResult.token.orEmpty()
        val rawRole = (tokenResult.claims["role"] as? String).orEmpty()
        val role = when {
            rawRole.equals("nursery_owner", ignoreCase = true) -> "nursery"
            rawRole.isNotBlank() -> rawRole.lowercase()
            else -> "farmer"
        }
        val expiresAt = if (tokenResult.expirationTimestamp > 0L) {
            tokenResult.expirationTimestamp * 1000L
        } else {
            System.currentTimeMillis() + 3_600_000L
        }
        return FirebaseSessionData(
            uid = user.uid,
            email = user.email.orEmpty(),
            displayName = user.displayName?.takeIf { it.isNotBlank() } ?: fallbackName,
            emailVerified = user.isEmailVerified,
            role = role,
            idToken = token,
            expiresAtMillis = expiresAt,
        )
    }

    private fun mapFirebaseError(e: Exception, isSignIn: Boolean): ApiResult.Error {
        return when (e) {
            is FirebaseTooManyRequestsException -> ApiResult.Error(
                message = "Too many attempts. Please try again in a minute.",
                code = "too_many_attempts",
                statusCode = 429,
                isRateLimited = true,
            )
            is FirebaseNetworkException -> ApiResult.Error(
                message = "No internet connection. Check your network and try again.",
                code = "network_error",
                isNetworkError = true,
            )
            is FirebaseAuthUserCollisionException -> ApiResult.Error(
                message = "An account already uses this email. Please sign in instead.",
                code = "email_already_registered",
                statusCode = 409,
            )
            is FirebaseAuthWeakPasswordException -> ApiResult.Error(
                message = e.reason ?: "Password must be at least 8 characters.",
                code = "invalid_auth_input",
                statusCode = 422,
            )
            is FirebaseAuthInvalidUserException -> ApiResult.Error(
                message = when (e.errorCode) {
                    "ERROR_USER_DISABLED" -> "This account is disabled. Contact support for help."
                    else -> "Incorrect email or password. Please check and try again."
                },
                code = if (e.errorCode == "ERROR_USER_DISABLED") "account_disabled" else "invalid_credentials",
                statusCode = if (e.errorCode == "ERROR_USER_DISABLED") 403 else 401,
            )
            is FirebaseAuthInvalidCredentialsException -> ApiResult.Error(
                message = when (e.errorCode) {
                    "ERROR_INVALID_EMAIL" -> "Please enter a valid email address."
                    else -> if (isSignIn) {
                        "Incorrect email or password. Please check and try again."
                    } else {
                        "The email or password does not meet requirements."
                    }
                },
                code = if (e.errorCode == "ERROR_INVALID_EMAIL") "invalid_email" else "invalid_credentials",
                statusCode = if (e.errorCode == "ERROR_INVALID_EMAIL") 422 else 401,
            )
            is FirebaseAuthException -> ApiResult.Error(
                message = when (e.errorCode) {
                    "ERROR_OPERATION_NOT_ALLOWED" ->
                        "Email/password sign-in is currently unavailable. Please contact support."
                    "ERROR_INVALID_EMAIL" -> "Please enter a valid email address."
                    "ERROR_EMAIL_ALREADY_IN_USE" -> "An account already uses this email. Please sign in instead."
                    "ERROR_USER_DISABLED" -> "This account is disabled. Contact support for help."
                    "ERROR_WRONG_PASSWORD", "ERROR_INVALID_CREDENTIAL", "ERROR_USER_NOT_FOUND" ->
                        "Incorrect email or password. Please check and try again."
                    else -> e.localizedMessage ?: "Authentication failed (${e.errorCode})."
                },
                code = e.errorCode,
                statusCode = 401,
            )
            else -> ApiResult.Error(
                message = e.localizedMessage ?: "Authentication failed. Please try again.",
                code = "auth_error",
            )
        }
    }

    private suspend fun <T> Task<T>.awaitTask(): T = suspendCancellableCoroutine { cont ->
        addOnCompleteListener { task ->
            if (task.isSuccessful) {
                @Suppress("UNCHECKED_CAST")
                cont.resume(task.result as T)
            } else {
                cont.resumeWithException(task.exception ?: RuntimeException("Authentication request failed."))
            }
        }
    }
}
