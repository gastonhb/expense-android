package com.expense.android

import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.credentials.Credential
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import androidx.lifecycle.lifecycleScope
import com.expense.android.databinding.ActivityMainBinding
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.security.MessageDigest

class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding
    private lateinit var session: SessionManager
    private lateinit var credentialManager: CredentialManager
    private val auth = FirebaseAuth.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        session = SessionManager(this)
        credentialManager = CredentialManager.create(this)

        if (session.isAuthenticated || auth.currentUser != null) {
            openQuickExpense()
            return
        }

        binding.loginButton.setOnClickListener { signInWithEmail() }
        binding.googleLoginButton.setOnClickListener { signInWithGoogle() }
    }

    private fun signInWithEmail() {
        clearError()
        val email = binding.emailInput.text?.toString()?.trim().orEmpty()
        val password = binding.passwordInput.text?.toString().orEmpty()

        if (email.isBlank() || password.isBlank()) {
            Toast.makeText(this, "Completa email y contrasena", Toast.LENGTH_SHORT).show()
            return
        }

        setButtonsEnabled(false)
        lifecycleScope.launch {
            try {
                val result = auth.signInWithEmailAndPassword(email, password).await()
                val token = result.user?.getIdToken(true)?.await()?.token
                if (token.isNullOrBlank()) {
                    throw IllegalStateException("No se pudo obtener el token")
                }
                session.idToken = token
                openQuickExpense()
            } catch (error: Exception) {
                showDebugError("Email sign-in", error)
            } finally {
                setButtonsEnabled(true)
            }
        }
    }

    private fun signInWithGoogle() {
        clearError()
        setButtonsEnabled(false)
        lifecycleScope.launch {
            try {
                val credential = requestGoogleCredential()
                handleGoogleCredential(credential)
            } catch (error: Exception) {
                showDebugError("Google sign-in", error)
            } finally {
                setButtonsEnabled(true)
            }
        }
    }

    private suspend fun requestGoogleCredential(): Credential {
        val webClientId = getString(R.string.default_web_client_id)
        val signInWithGoogleOption = GetSignInWithGoogleOption.Builder(webClientId).build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(signInWithGoogleOption)
            .build()

        return try {
            credentialManager.getCredential(
                request = request,
                context = this@MainActivity,
            ).credential
        } catch (_: NoCredentialException) {
            val googleIdOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(false)
                .setServerClientId(webClientId)
                .build()
            val fallbackRequest = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()
            credentialManager.getCredential(
                request = fallbackRequest,
                context = this@MainActivity,
            ).credential
        }
    }

    private suspend fun handleGoogleCredential(credential: Credential) {
        if (credential !is CustomCredential ||
            credential.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            throw IllegalStateException("Tipo de credencial no soportado: ${credential.type}")
        }

        val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
        val firebaseCredential =
            GoogleAuthProvider.getCredential(googleIdTokenCredential.idToken, null)
        val result = auth.signInWithCredential(firebaseCredential).await()
        val token = result.user?.getIdToken(true)?.await()?.token
        if (token.isNullOrBlank()) {
            throw IllegalStateException("No se pudo obtener el token")
        }
        session.idToken = token
        openQuickExpense()
    }

    private fun clearError() {
        binding.debugErrorText.text = ""
        binding.debugErrorText.visibility = View.GONE
    }

    private fun showDebugError(flow: String, error: Throwable) {
        val details = buildString {
            appendLine("Flujo: $flow")
            appendLine("Clase: ${error::class.java.name}")
            if (error is GetCredentialException) {
                appendLine("Tipo: ${error.type}")
                appendLine("ErrorMessage: ${error.errorMessage}")
            }
            appendLine("Message: ${error.message}")
            error.cause?.let { cause ->
                appendLine("Cause: ${cause::class.java.name}: ${cause.message}")
            }
            appendLine("Package: $packageName")
            appendLine("WebClientId: ${getString(R.string.default_web_client_id)}")
            append("App SHA-1: ${getAppSha1()}")
        }
        binding.debugErrorText.text = details
        binding.debugErrorText.visibility = View.VISIBLE
    }

    private fun getAppSha1(): String {
        return try {
            val signatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val info = packageManager.getPackageInfo(
                    packageName,
                    PackageManager.GET_SIGNING_CERTIFICATES,
                )
                info.signingInfo?.apkContentsSigners
            } else {
                @Suppress("DEPRECATION")
                val info = packageManager.getPackageInfo(
                    packageName,
                    PackageManager.GET_SIGNATURES,
                )
                @Suppress("DEPRECATION")
                info.signatures
            }
            val cert = signatures?.firstOrNull()?.toByteArray() ?: return "sin firma"
            val digest = MessageDigest.getInstance("SHA-1").digest(cert)
            digest.joinToString(":") { "%02X".format(it) }
        } catch (e: Exception) {
            "error leyendo SHA-1: ${e.message}"
        }
    }

    private fun setButtonsEnabled(enabled: Boolean) {
        binding.loginButton.isEnabled = enabled
        binding.googleLoginButton.isEnabled = enabled
    }

    private fun openQuickExpense() {
        startActivity(Intent(this, QuickExpenseActivity::class.java))
        finish()
    }
}
