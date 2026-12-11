package com.expense.android

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.expense.android.databinding.ActivityMainBinding
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding
    private lateinit var session: SessionManager
    private val auth = FirebaseAuth.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        session = SessionManager(this)

        if (session.isAuthenticated) {
            openQuickExpense()
            return
        }

        binding.loginButton.setOnClickListener {
            val email = binding.emailInput.text?.toString()?.trim().orEmpty()
            val password = binding.passwordInput.text?.toString().orEmpty()

            if (email.isBlank() || password.isBlank()) {
                Toast.makeText(this, "Completa email y contrasena", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            binding.loginButton.isEnabled = false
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
                        Toast.LENGTH_LONG
                    ).show()
                } finally {
                    binding.loginButton.isEnabled = true
                }
            }
        }
    }

    private fun openQuickExpense() {
        startActivity(Intent(this, QuickExpenseActivity::class.java))
        finish()
    }
}
