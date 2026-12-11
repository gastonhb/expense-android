package com.expense.android

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.credentials.Credential
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import androidx.lifecycle.lifecycleScope
import com.expense.android.databinding.ActivityMainBinding
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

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
                Toast.makeText(
                    this@MainActivity,
                    error.localizedMessage ?: "No se pudo iniciar sesion",
                    Toast.LENGTH_LONG,
                ).show()
            } finally {
                setButtonsEnabled(true)
            }
        }
    }

    private fun signInWithGoogle() {
        setButtonsEnabled(false)
        lifecycleScope.launch {
            try {
                val credential = requestGoogleCredential()
                handleGoogleCredential(credential)
            } catch (_: GetCredentialCancellationException) {
                Toast.makeText(
                    this@MainActivity,
                    "Inicio de sesion cancelado",
                    Toast.LENGTH_SHORT,
                ).show()
            } catch (_: NoCredentialException) {
                Toast.makeText(
                    this@MainActivity,
                    "No hay cuentas de Google disponibles en el dispositivo",
                    Toast.LENGTH_LONG,
                ).show()
            } catch (error: GetCredentialException) {
                Toast.makeText(
                    this@MainActivity,
                    error.localizedMessage ?: "No se pudo iniciar sesion con Google",
                    Toast.LENGTH_LONG,
                ).show()
            } catch (error: GoogleIdTokenParsingException) {
                Toast.makeText(
                    this@MainActivity,
                    error.localizedMessage ?: "Token de Google invalido",
                    Toast.LENGTH_LONG,
                ).show()
            } catch (error: Exception) {
                Toast.makeText(
                    this@MainActivity,
                    error.localizedMessage ?: "No se pudo iniciar sesion con Google",
                    Toast.LENGTH_LONG,
                ).show()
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
            throw IllegalStateException("Tipo de credencial no soportado")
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

    private fun setButtonsEnabled(enabled: Boolean) {
        binding.loginButton.isEnabled = enabled
        binding.googleLoginButton.isEnabled = enabled
    }

    private fun openQuickExpense() {
        startActivity(Intent(this, QuickExpenseActivity::class.java))
        finish()
    }
}
