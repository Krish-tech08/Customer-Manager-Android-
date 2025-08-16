package com.example.customermanager.ui.customer

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.example.customermanager.data.local.CustomerDatabase
import com.example.customermanager.data.local.entities.Customer
import com.example.customermanager.data.remote.ApiService
import com.example.customermanager.data.remote.FirebaseService
import com.example.customermanager.data.repository.CustomerRepository
import com.example.customermanager.databinding.ActivityAddEditCustomerBinding
import com.example.customermanager.utils.NetworkUtils
import kotlinx.coroutines.launch
import java.util.UUID

class AddEditCustomerActivity : AppCompatActivity() {
    private lateinit var binding: ActivityAddEditCustomerBinding
    private lateinit var repository: CustomerRepository
    private var customerId: String? = null
    private var isEditMode = false

    override fun onCreate(savedInstanceState: Bundle?) {
        // Enable Material 3 edge-to-edge
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        binding = ActivityAddEditCustomerBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Apply insets properly with ViewCompat
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(
                systemBars.left,
                systemBars.top,
                systemBars.right,
                systemBars.bottom
            )
            WindowInsetsCompat.CONSUMED
        }

        setupRepository()
        setupUI()

        customerId = intent.getStringExtra("customer_id")
        isEditMode = customerId != null

        if (isEditMode) {
            loadCustomer()
            title = "Edit Customer"
        } else {
            title = "Add Customer"
        }

        binding.btnSave.setOnClickListener { saveCustomer() }
    }

    private fun setupRepository() {
        val database = CustomerDatabase.getDatabase(this)
        repository = CustomerRepository(
            database.customerDao(),
            database.orderDao(),
            ApiService.create(),
            FirebaseService(),
            NetworkUtils(this)
        )
    }

    private fun setupUI() {
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
    }

    private fun loadCustomer() {
        customerId?.let { id ->
            lifecycleScope.launch {
                val customer = repository.getCustomerById(id)
                customer?.let {
                    binding.etName.setText(it.name)
                    binding.etEmail.setText(it.email)
                    binding.etPhone.setText(it.phone)
                    binding.etCompany.setText(it.company)
                }
            }
        }
    }

    private fun saveCustomer() {
        val name = binding.etName.text.toString().trim()
        val email = binding.etEmail.text.toString().trim()
        val phone = binding.etPhone.text.toString().trim()
        val company = binding.etCompany.text.toString().trim()

        if (name.isEmpty() || email.isEmpty() || phone.isEmpty() || company.isEmpty()) {
            Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show()
            return
        }

        val customer = Customer(
            id = customerId ?: UUID.randomUUID().toString(),
            name = name,
            email = email,
            phone = phone,
            company = company
        )

        lifecycleScope.launch {
            // Save locally in Room
            if (isEditMode) {
                repository.updateCustomer(customer)
            } else {
                repository.insertCustomer(customer)
            }


            // Sync to Firestore
            val success = repository.firebaseService.syncCustomerToFirebase(customer)
            if (success) {
                Toast.makeText(this@AddEditCustomerActivity, "Customer saved to Firestore!", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this@AddEditCustomerActivity, "Error syncing customer!", Toast.LENGTH_SHORT).show()
            }

            finish()
        }
    }


    override fun onSupportNavigateUp(): Boolean {
        onBackPressed()
        return true
    }
}
