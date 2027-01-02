package com.example.data.sync

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.R
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

sealed interface SignInResult {
    data class Success(val user: FirebaseUser) : SignInResult
    data object Cancelled : SignInResult
    data class Error(val message: String) : SignInResult
}

/**
 * Handles Firebase Google Sign-In / Sign-Out via Jetpack Credential Manager.
 * Package follows the app's Gradle namespace (com.example); applicationId remains com.aistudio.hisab.kxmpzq.
 */
class AuthManager(appContext: Context) {
    private val context = appContext.applicationContext
    private val auth: FirebaseAuth = Firebase.auth
    private val credentialManager: CredentialManager = CredentialManager.create(context)

    private val _currentUser = MutableStateFlow(auth.currentUser)
    val currentUser: StateFlow<FirebaseUser?> = _currentUser.asStateFlow()

    private val authListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        _currentUser.value = firebaseAuth.currentUser
    }

    init {
        auth.addAuthStateListener(authListener)
    }

    fun release() {
        auth.removeAuthStateListener(authListener)
    }

    suspend fun signInWithGoogle(uiContext: Context): SignInResult {
        val activity = uiContext.findActivity()
            ?: return SignInResult.Error("Unable to launch Google Sign-In without an Activity context.")

        val webClientId = try {
            context.getString(R.string.default_web_client_id)
        } catch (_: Exception) {
            return SignInResult.Error(
                "Missing default_web_client_id. Check app/google-services.json and enable Google Sign-In in Firebase Console."
            )
        }

        val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = webClientId).build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(signInOption)
            .build()

        return try {
            val response = credentialManager.getCredential(activity, request)
            val credential = response.credential
            if (credential is CustomCredential && credential.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val idToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
                val authResult = auth
                    .signInWithCredential(GoogleAuthProvider.getCredential(idToken, null))
                    .await()
                val user = authResult.user
                    ?: return SignInResult.Error("Google Sign-In succeeded, but no Firebase user was returned.")
                _currentUser.value = user
                SignInResult.Success(user)
            } else {
                SignInResult.Error("Unexpected credential type received from Google.")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w("AuthManager", "Google Sign-In cancelled or dismissed: ${e.message}", e)
            SignInResult.Cancelled
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("AuthManager", "Google Sign-In failed", e)
            SignInResult.Error(e.localizedMessage ?: "Google Sign-In failed.")
        }
    }

    suspend fun signOut() {
        withContext(NonCancellable) {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w("AuthManager", "Failed to clear credential state: ${e.message}")
            } finally {
                auth.signOut()
                _currentUser.value = null
            }
        }
    }

    private tailrec fun Context?.findActivity(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }
}
