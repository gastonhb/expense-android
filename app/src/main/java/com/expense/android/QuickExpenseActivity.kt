package com.expense.android

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.exceptions.ClearCredentialException
import androidx.lifecycle.lifecycleScope
import com.expense.android.databinding.ActivityQuickExpenseBinding
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.time.LocalDate

class QuickExpenseActivity : AppCompatActivity() {
    private lateinit var binding: ActivityQuickExpenseBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityQuickExpenseBinding.inflate(layoutInflater)
        setContentView(binding.root)

        title = "Nuevo gasto"
        binding.saveButton.setOnClickListener { saveExpense() }
        binding.logoutButton.setOnClickListener { signOut() }
    }

    private fun saveExpense() {
        val amount = binding.amountInput.text?.toString()?.trim()?.toDoubleOrNull()
        val description = binding.descriptionInput.text?.toString()?.trim().orEmpty()

        if (amount == null || amount <= 0.0) {
            Toast.makeText(this, "Ingresa un monto valido", Toast.LENGTH_SHORT).show()
            return
        }

        binding.saveButton.isEnabled = false
        binding.logoutButton.isEnabled = false
        lifecycleScope.launch {
            try {
                val user = FirebaseAuth.getInstance().currentUser
                val token = user?.getIdToken(true)?.await()?.token
                    ?: SessionManager(this@QuickExpenseActivity).idToken

                if (token.isNullOrBlank()) {
                    throw IllegalStateException("Inicia sesion nuevamente")
                }

                val request = CreateExpenseRequest(
                    date = LocalDate.now().toString(),
                    amount = amount,
                    description = description.ifBlank { "Gasto rapido" },
                )

                ExpenseApi.service.createExpense("Bearer $token", request)
                Toast.makeText(this@QuickExpenseActivity, "Gasto registrado", Toast.LENGTH_LONG).show()
                finish()
            } catch (error: Exception) {
                Toast.makeText(
                    this@QuickExpenseActivity,
                    error.localizedMessage ?: "No se pudo registrar el gasto",
                    Toast.LENGTH_LONG,
                ).show()
            } finally {
                binding.saveButton.isEnabled = true
                binding.logoutButton.isEnabled = true
            }
        }
    }

    private fun signOut() {
        binding.saveButton.isEnabled = false
        binding.logoutButton.isEnabled = false
        lifecycleScope.launch {
            FirebaseAuth.getInstance().signOut()
            SessionManager(this@QuickExpenseActivity).clear()
            try {
                CredentialManager.create(this@QuickExpenseActivity)
                    .clearCredentialState(ClearCredentialStateRequest())
            } catch (_: ClearCredentialException) {
                // Ignore if no active credential state exists
            }

            val intent = Intent(this@QuickExpenseActivity, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
            startActivity(intent)
            finish()
        }
    }
}
