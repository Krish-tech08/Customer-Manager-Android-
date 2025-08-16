package com.example.customermanager.ui.customer

import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.customermanager.R
import com.example.customermanager.data.local.CustomerDatabase
import com.example.customermanager.data.remote.ApiService
import com.example.customermanager.data.remote.FirebaseService
import com.example.customermanager.data.repository.CustomerRepository
import com.example.customermanager.databinding.ActivityCustomerListBinding
import com.example.customermanager.ui.auth.AuthActivity
import com.example.customermanager.utils.NetworkUtils
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch

class CustomerListActivity : AppCompatActivity() {
    private lateinit var binding: ActivityCustomerListBinding
    private lateinit var customerAdapter: CustomerAdapter
    private lateinit var repository: CustomerRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge() // ✅ Enables edge-to-edge layout

        binding = ActivityCustomerListBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setSupportActionBar(binding.toolbar)
        // Handle window insets (padding for status/navigation bars)
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        setupRepository()
        setupRecyclerView()
        setupFab()

        // Sync from Firebase when activity starts
        lifecycleScope.launch {
            repository.syncFromFirebase()
        }

        // Observe customers
        lifecycleScope.launch {
            repository.getAllCustomers().collect { customers ->
                customerAdapter.updateCustomers(customers)
            }
        }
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

    private fun setupRecyclerView() {
        customerAdapter = CustomerAdapter { customer ->
            val intent = Intent(this, CustomerDetailsActivity::class.java)
            intent.putExtra("customer_id", customer.id)
            startActivity(intent)
        }

        binding.recyclerViewCustomers.apply {
            adapter = customerAdapter
            layoutManager = LinearLayoutManager(this@CustomerListActivity)
        }
    }

    private fun setupFab() {
        binding.fabAddCustomer.setOnClickListener {
            startActivity(Intent(this, AddEditCustomerActivity::class.java))
        }
    }

    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.main_menu, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_add_random -> {
                addRandomCustomer()
                true
            }
            R.id.action_sync -> {
                syncData()
                true
            }
            R.id.action_logout -> {
                logout()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun addRandomCustomer() {
        lifecycleScope.launch {
            val customer = repository.getRandomCompanyAndCreateCustomer()
            if (customer != null) {
                repository.insertCustomer(customer)
                Toast.makeText(this@CustomerListActivity, "Random customer added!", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this@CustomerListActivity, "Failed to fetch random company", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun syncData() {
        lifecycleScope.launch {
            repository.syncUnsyncedData()
            repository.syncFromFirebase()
            Toast.makeText(this@CustomerListActivity, "Sync completed", Toast.LENGTH_SHORT).show()
        }
    }

    private fun logout() {
        FirebaseAuth.getInstance().signOut()
        startActivity(Intent(this, AuthActivity::class.java))
        finish()
    }
}
