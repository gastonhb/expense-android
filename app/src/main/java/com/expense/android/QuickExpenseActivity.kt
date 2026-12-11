package com.expense.android

import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.expense.android.databinding.ActivityQuickExpenseBinding
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.time.LocalDate

class QuickExpenseActivity : AppCompatActivity() {
    private lateinit var binding: ActivityQuickExpenseBinding

    private var typesList = listOf<Type>()
    private var subtypesList = listOf<Subtype>()
    private var paymentMethodsList = listOf<PaymentMethod>()

    private var selectedTypeId: String? = null
    private var selectedSubtypeId: String? = null
    private var selectedPaymentMethodId: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityQuickExpenseBinding.inflate(layoutInflater)
        setContentView(binding.root)

        title = "Nuevo gasto"
        binding.saveButton.setOnClickListener { saveExpense() }

        setupDropdowns()
        loadMetaData()
    }

    private fun setupDropdowns() {
        binding.typeInput.setOnItemClickListener { _, _, position, _ ->
            if (position in typesList.indices) {
                val selectedType = typesList[position]
                selectedTypeId = selectedType.id
                selectedSubtypeId = null
                binding.subtypeInput.setText("", false)
                updateSubtypeAdapter(selectedType.id)
            }
        }

        binding.subtypeInput.setOnItemClickListener { _, _, position, _ ->
            val currentFiltered = subtypesList.filter { it.typeId == selectedTypeId }
            if (position in currentFiltered.indices) {
                selectedSubtypeId = currentFiltered[position].id
            }
        }

        binding.paymentMethodInput.setOnItemClickListener { _, _, position, _ ->
            if (position in paymentMethodsList.indices) {
                selectedPaymentMethodId = paymentMethodsList[position].id
            }
        }
    }

    private fun updateSubtypeAdapter(typeId: String) {
        val filtered = subtypesList.filter { it.typeId == typeId }
        val adapter = ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, filtered.map { it.name })
        binding.subtypeInput.setAdapter(adapter)
    }

    private fun loadMetaData() {
        lifecycleScope.launch {
            try {
                val user = FirebaseAuth.getInstance().currentUser
                val token = user?.getIdToken(true)?.await()?.token
                    ?: SessionManager(this@QuickExpenseActivity).idToken

                if (token.isNullOrBlank()) return@launch

                val authHeader = "Bearer $token"
                val typesDeferred = async { ExpenseApi.service.getTypes(authHeader) }
                val subtypesDeferred = async { ExpenseApi.service.getSubtypes(authHeader) }
                val paymentMethodsDeferred = async { ExpenseApi.service.getPaymentMethods(authHeader) }

                val typesRes = typesDeferred.await()
                val subtypesRes = subtypesDeferred.await()
                val pmRes = paymentMethodsDeferred.await()

                typesList = typesRes.results
                subtypesList = subtypesRes.results
                paymentMethodsList = pmRes.results

                val typeAdapter = ArrayAdapter(this@QuickExpenseActivity, android.R.layout.simple_dropdown_item_1line, typesList.map { it.name })
                binding.typeInput.setAdapter(typeAdapter)

                val pmAdapter = ArrayAdapter(this@QuickExpenseActivity, android.R.layout.simple_dropdown_item_1line, paymentMethodsList.map { it.name })
                binding.paymentMethodInput.setAdapter(pmAdapter)

            } catch (e: Exception) {
                Toast.makeText(this@QuickExpenseActivity, "Error cargando categorias: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun saveExpense() {
        val amount = binding.amountInput.text?.toString()?.trim()?.toDoubleOrNull()
        val description = binding.descriptionInput.text?.toString()?.trim().orEmpty()

        if (amount == null || amount <= 0.0) {
            Toast.makeText(this, "Ingresa un monto valido", Toast.LENGTH_SHORT).show()
            return
        }

        binding.saveButton.isEnabled = false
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
                    typeId = selectedTypeId,
                    subtypeId = selectedSubtypeId,
                    paymentMethodId = selectedPaymentMethodId
                )

                ExpenseApi.service.createExpense("Bearer $token", request)
                Toast.makeText(this@QuickExpenseActivity, "Gasto registrado", Toast.LENGTH_LONG).show()

                // Clear form for next entry
                binding.amountInput.setText("")
                binding.descriptionInput.setText("")
                binding.typeInput.setText("", false)
                binding.subtypeInput.setText("", false)
                binding.paymentMethodInput.setText("", false)
                selectedTypeId = null
                selectedSubtypeId = null
                selectedPaymentMethodId = null
            } catch (error: Exception) {
                Toast.makeText(
                    this@QuickExpenseActivity,
                    error.localizedMessage ?: "No se pudo registrar el gasto",
                    Toast.LENGTH_LONG,
                ).show()
            } finally {
                binding.saveButton.isEnabled = true
            }
        }
    }
}
