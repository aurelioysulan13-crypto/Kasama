package com.example.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.local.ProfilePreferencesRepository
import com.example.data.remote.UserProfile
import com.example.data.remote.UserProfileRepository
import com.example.data.remote.UserRole
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import com.google.firebase.auth.userProfileChangeRequest
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

sealed interface AuthSessionState {
    data object Loading : AuthSessionState
    data object Unauthenticated : AuthSessionState
    data class NeedsRole(
        val uid: String,
        val email: String?,
        val displayName: String?
    ) : AuthSessionState
    data class NeedsSchool(
        val uid: String,
        val profile: UserProfile
    ) : AuthSessionState
    data class Ready(
        val uid: String,
        val profile: UserProfile
    ) : AuthSessionState
    data class Error(
        val uid: String,
        val message: String
    ) : AuthSessionState
}

data class AuthFormUiState(
    val isAuthSubmitting: Boolean = false,
    val authErrorMessage: String? = null,
    val isProfileSaving: Boolean = false,
    val profileErrorMessage: String? = null
)

internal fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        trySend(firebaseAuth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@OptIn(ExperimentalCoroutinesApi::class)
class AuthViewModel(
    private val auth: FirebaseAuth,
    private val userProfileRepository: UserProfileRepository,
    private val profilePreferencesRepository: ProfilePreferencesRepository
) : ViewModel() {

    private val retryTrigger = MutableStateFlow(0)

    private val _formState = MutableStateFlow(AuthFormUiState())
    val formState: StateFlow<AuthFormUiState> = _formState.asStateFlow()

    val sessionState: StateFlow<AuthSessionState> = combine(
        auth.authStateFlow(),
        retryTrigger
    ) { user, _ -> user }
        .flatMapLatest { user ->
            if (user == null) {
                flowOf(AuthSessionState.Unauthenticated)
            } else {
                userProfileRepository.observeUserProfile(user.uid)
                    .map<UserProfile?, AuthSessionState> { profile ->
                        val parsedRole = profile?.parsedRole
                        when {
                            profile == null || parsedRole == null -> AuthSessionState.NeedsRole(
                                uid = user.uid,
                                email = user.email,
                                displayName = user.displayName
                            )
                            !profile.onboardingCompleted -> AuthSessionState.NeedsSchool(
                                uid = user.uid,
                                profile = profile
                            )
                            else -> AuthSessionState.Ready(
                                uid = user.uid,
                                profile = profile
                            )
                        }
                    }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val rootError = firestoreError ?: error
                        Log.w(TAG, "Error observing user profile", rootError)
                        emit(
                            AuthSessionState.Error(
                                uid = user.uid,
                                message = rootError.localizedMessage
                                    ?: "Unable to load your profile. Please try again."
                            )
                        )
                    }
                    .onStart { emit(AuthSessionState.Loading) }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = AuthSessionState.Loading
        )

    fun clearAuthError() {
        _formState.update { it.copy(authErrorMessage = null) }
    }

    fun clearProfileError() {
        _formState.update { it.copy(profileErrorMessage = null) }
    }

    fun retryProfileLoad() {
        retryTrigger.update { it + 1 }
    }

    fun signInWithGoogle(context: Context) {
        val clientId = try {
            context.getString(R.string.default_web_client_id)
        } catch (_: Exception) {
            _formState.update {
                it.copy(
                    isAuthSubmitting = false,
                    authErrorMessage = "Google Sign-In is not configured yet (missing default_web_client_id)."
                )
            }
            return
        }
        val activity = context.findActivity()
        if (activity == null) {
            _formState.update {
                it.copy(
                    isAuthSubmitting = false,
                    authErrorMessage = "Unable to launch Google Sign-In from this context."
                )
            }
            return
        }

        val credentialManager = CredentialManager.create(context)
        val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(signInOption)
            .build()

        viewModelScope.launch {
            _formState.update { it.copy(isAuthSubmitting = true, authErrorMessage = null) }
            try {
                val credential = credentialManager.getCredential(activity, request).credential
                if (credential is CustomCredential &&
                    credential.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
                ) {
                    val token = GoogleIdTokenCredential.createFrom(credential.data).idToken
                    if (token.isBlank()) {
                        _formState.update {
                            it.copy(
                                isAuthSubmitting = false,
                                authErrorMessage = "Google Sign-In did not return an ID token."
                            )
                        }
                    } else {
                        val authResult = auth.signInWithCredential(
                            GoogleAuthProvider.getCredential(token, null)
                        ).await()
                        if (authResult.user == null) {
                            _formState.update {
                                it.copy(
                                    isAuthSubmitting = false,
                                    authErrorMessage = "Firebase sign-in did not return a user account."
                                )
                            }
                        } else {
                            _formState.update {
                                it.copy(isAuthSubmitting = false, authErrorMessage = null)
                            }
                        }
                    }
                } else {
                    _formState.update {
                        it.copy(
                            isAuthSubmitting = false,
                            authErrorMessage = "Unexpected credential type returned by Google Sign-In."
                        )
                    }
                }
            } catch (e: GetCredentialCancellationException) {
                Log.w(TAG, "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
                val detail = e.localizedMessage?.takeIf { it.isNotBlank() }
                _formState.update {
                    it.copy(
                        isAuthSubmitting = false,
                        authErrorMessage = if (detail != null) {
                            "Google Sign-In cancelled: $detail"
                        } else {
                            "Google Sign-In was cancelled. Please try again."
                        }
                    )
                }
            } catch (e: NoCredentialException) {
                Log.w(TAG, "No Google credentials available: ${e.message}", e)
                _formState.update {
                    it.copy(
                        isAuthSubmitting = false,
                        authErrorMessage = "No Google account found on this device. Add one in Settings or use email & password."
                    )
                }
            } catch (e: GetCredentialException) {
                Log.e(TAG, "Credential Manager error during Google Sign-In", e)
                val detail = e.localizedMessage?.takeIf { it.isNotBlank() } ?: e.javaClass.simpleName
                _formState.update {
                    it.copy(
                        isAuthSubmitting = false,
                        authErrorMessage = "Google Sign-In failed ($detail)."
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Google Sign-In failed", e)
                _formState.update {
                    it.copy(
                        isAuthSubmitting = false,
                        authErrorMessage = mapFirebaseAuthError(e)
                    )
                }
            }
        }
    }

    fun signUpWithEmail(
        name: String,
        email: String,
        password: String,
        confirmPassword: String
    ) {
        val cleanName = name.trim()
        val cleanEmail = email.trim()
        val validationError = when {
            cleanEmail.isEmpty() -> "Please enter your email address."
            !EMAIL_REGEX.matches(cleanEmail) -> "Please enter a valid email address."
            password.length < 6 -> "Password must be at least 6 characters."
            password != confirmPassword -> "Passwords do not match."
            else -> null
        }
        if (validationError != null) {
            _formState.update { it.copy(authErrorMessage = validationError) }
            return
        }

        viewModelScope.launch {
            _formState.update { it.copy(isAuthSubmitting = true, authErrorMessage = null) }
            try {
                val result = auth.createUserWithEmailAndPassword(cleanEmail, password).await()
                if (cleanName.isNotEmpty()) {
                    try {
                        result.user?.updateProfile(
                            userProfileChangeRequest { displayName = cleanName }
                        )?.await()
                    } catch (profileEx: Exception) {
                        Log.w(TAG, "Non-fatal displayName update error: ${profileEx.message}")
                    }
                }
                _formState.update { it.copy(isAuthSubmitting = false, authErrorMessage = null) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Email sign-up failed", e)
                _formState.update {
                    it.copy(
                        isAuthSubmitting = false,
                        authErrorMessage = mapFirebaseAuthError(e)
                    )
                }
            }
        }
    }

    fun signInWithEmail(email: String, password: String) {
        val cleanEmail = email.trim()
        val validationError = when {
            cleanEmail.isEmpty() -> "Please enter your email address."
            !EMAIL_REGEX.matches(cleanEmail) -> "Please enter a valid email address."
            password.isEmpty() -> "Please enter your password."
            else -> null
        }
        if (validationError != null) {
            _formState.update { it.copy(authErrorMessage = validationError) }
            return
        }

        viewModelScope.launch {
            _formState.update { it.copy(isAuthSubmitting = true, authErrorMessage = null) }
            try {
                auth.signInWithEmailAndPassword(cleanEmail, password).await()
                _formState.update { it.copy(isAuthSubmitting = false, authErrorMessage = null) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Email sign-in failed", e)
                _formState.update {
                    it.copy(
                        isAuthSubmitting = false,
                        authErrorMessage = mapFirebaseAuthError(e)
                    )
                }
            }
        }
    }

    fun selectRole(role: UserRole) {
        val user = auth.currentUser ?: return
        viewModelScope.launch {
            _formState.update { it.copy(isProfileSaving = true, profileErrorMessage = null) }
            val result = userProfileRepository.saveRoleSelection(
                userId = user.uid,
                role = role,
                email = user.email,
                displayName = user.displayName
            )
            result.fold(
                onSuccess = {
                    val name = user.displayName?.trim().orEmpty()
                    if (role == UserRole.STUDENT && name.isNotEmpty()) {
                        try {
                            val currentLocal = profilePreferencesRepository.profile.first()
                            if (currentLocal.studentName.isBlank()) {
                                profilePreferencesRepository.updateProfile(
                                    currentLocal.copy(studentName = name)
                                )
                            }
                        } catch (e: Exception) {
                            Log.w(TAG, "Unable to sync local profile name: ${e.message}")
                        }
                    }
                    _formState.update { it.copy(isProfileSaving = false, profileErrorMessage = null) }
                },
                onFailure = { error ->
                    _formState.update {
                        it.copy(
                            isProfileSaving = false,
                            profileErrorMessage = error.localizedMessage
                                ?: "Failed to save your role. Please try again."
                        )
                    }
                }
            )
        }
    }

    fun selectSchool(school: String, skipped: Boolean) {
        val user = auth.currentUser ?: return
        val cleanSchool = if (skipped) "" else school.trim()
        if (!skipped && cleanSchool.isBlank()) {
            _formState.update {
                it.copy(profileErrorMessage = "Please select a school or tap Set up later.")
            }
            return
        }

        viewModelScope.launch {
            _formState.update { it.copy(isProfileSaving = true, profileErrorMessage = null) }
            val result = userProfileRepository.saveSchoolSelection(
                userId = user.uid,
                school = cleanSchool,
                skipped = skipped
            )
            result.fold(
                onSuccess = {
                    if (!skipped && cleanSchool.isNotEmpty()) {
                        try {
                            val currentLocal = profilePreferencesRepository.profile.first()
                            profilePreferencesRepository.updateProfile(
                                currentLocal.copy(schoolName = cleanSchool)
                            )
                        } catch (e: Exception) {
                            Log.w(TAG, "Unable to sync local school name: ${e.message}")
                        }
                    }
                    _formState.update { it.copy(isProfileSaving = false, profileErrorMessage = null) }
                },
                onFailure = { error ->
                    _formState.update {
                        it.copy(
                            isProfileSaving = false,
                            profileErrorMessage = error.localizedMessage
                                ?: "Failed to save your school. Please try again."
                        )
                    }
                }
            )
        }
    }

    fun signOut(context: Context) {
        val credentialManager = CredentialManager.create(context.applicationContext)
        viewModelScope.launch {
            withContext(NonCancellable) {
                try {
                    credentialManager.clearCredentialState(ClearCredentialStateRequest())
                } catch (e: Exception) {
                    Log.w(TAG, "Failed to clear credential state: ${e.message}")
                } finally {
                    auth.signOut()
                    _formState.value = AuthFormUiState()
                }
            }
        }
    }

    private fun mapFirebaseAuthError(exception: Exception): String {
        val code = (exception as? FirebaseAuthException)?.errorCode
        return when (code) {
            "ERROR_EMAIL_ALREADY_IN_USE" ->
                "An account with this email already exists. Try signing in instead."
            "ERROR_INVALID_EMAIL" ->
                "Please enter a valid email address."
            "ERROR_WEAK_PASSWORD" ->
                "Password is too weak. Use at least 6 characters."
            "ERROR_USER_NOT_FOUND",
            "ERROR_WRONG_PASSWORD",
            "ERROR_INVALID_CREDENTIAL" ->
                "Incorrect email or password."
            "ERROR_OPERATION_NOT_ALLOWED" ->
                "Email/password sign-in is not enabled in Firebase Console yet. Enable it under Authentication → Sign-in method, or use Google Sign-In."
            "ERROR_USER_DISABLED" ->
                "This account has been disabled."
            "ERROR_NETWORK_REQUEST_FAILED" ->
                "Network error. Check your connection and try again."
            "ERROR_TOO_MANY_REQUESTS" ->
                "Too many attempts. Please wait a moment and try again."
            else -> exception.localizedMessage ?: "Authentication failed. Please try again."
        }
    }

    companion object {
        private const val TAG = "Auth"
        private val EMAIL_REGEX = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")

        fun factory(context: Context): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val appContext = context.applicationContext
                val databaseId = appContext.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                val auth = Firebase.auth
                AuthViewModel(
                    auth = auth,
                    userProfileRepository = UserProfileRepository(db = db, auth = auth),
                    profilePreferencesRepository = ProfilePreferencesRepository(appContext)
                )
            }
        }
    }
}
