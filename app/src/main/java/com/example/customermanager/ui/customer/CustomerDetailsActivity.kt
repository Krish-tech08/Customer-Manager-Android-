package com.example.customermanager.ui.customer

import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.customermanager.R
import com.example.customermanager.data.local.CustomerDatabase
import com.example.customermanager.data.local.entities.Order
import com.example.customermanager.data.remote.ApiService
import com.example.customermanager.data.remote.FirebaseService
import com.example.customermanager.data.repository.CustomerRepository
import com.example.customermanager.databinding.ActivityCustomerDetailsBinding
import com.example.customermanager.ui.order.OrderAdapter
import com.example.customermanager.utils.NetworkUtils
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class CustomerDetailsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCustomerDetailsBinding
    private lateinit var repository: CustomerRepository
    private lateinit var orderAdapter: OrderAdapter
    private var customerId: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Edge-to-edge support
        WindowCompat.setDecorFitsSystemWindows(window, false)

        binding = ActivityCustomerDetailsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Apply system window insets (status & nav bars)
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
            val systemBarsInsets = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.updatePadding(
                top = systemBarsInsets.top,
                bottom = systemBarsInsets.bottom
            )
            insets
        }

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        title = "Customer Details"

        customerId = intent.getStringExtra("customer_id")
        if (customerId == null) {
            finish()
            return
        }

        setupRepository()
        loadCustomerDetails()
        setupRecyclerView()

        binding.fabAddOrder.setOnClickListener { addSampleOrder() }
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

    private fun loadCustomerDetails() {
        customerId?.let { id ->
            lifecycleScope.launch {
                val customer = repository.getCustomerById(id)
                customer?.let {
                    binding.tvName.text = it.name
                    binding.tvEmail.text = it.email
                    binding.tvPhone.text = it.phone
                    binding.tvCompany.text = it.company

                    val dateFormat = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
                    binding.tvCreatedAt.text = "Created: ${dateFormat.format(Date(it.created_at))}"
                }
            }
        }
    }

    private fun setupRecyclerView() {
        orderAdapter = OrderAdapter()
        binding.recyclerViewOrders.apply {
            adapter = orderAdapter
            layoutManager = LinearLayoutManager(this@CustomerDetailsActivity)
        }

        customerId?.let { id ->
            lifecycleScope.launch {
                repository.getOrdersByCustomerId(id).collect { orders ->
                    orderAdapter.updateOrders(orders)
                }
            }
        }
    }

    private fun addSampleOrder() {
        customerId?.let { id ->
            lifecycleScope.launch {
                val order = Order(
                    id = UUID.randomUUID().toString(),
                    customer_id = id,
                    order_title = "Sample Order #${(1000..9999).random()}",
                    order_amount = (100..5000).random().toDouble()
                )
                repository.insertOrder(order)
                Toast.makeText(this@CustomerDetailsActivity, "Order added!", Toast.LENGTH_SHORT)
                    .show()
            }
        }
    }

    // Menu
    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.customer_details_menu, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_edit -> {
                val intent = Intent(this, AddEditCustomerActivity::class.java)
                intent.putExtra("customer_id", customerId)
                startActivity(intent)
                true
            }
            android.R.id.home -> {
                onBackPressed()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        onBackPressed()
        return true
    }

    override fun onResume() {
        super.onResume()
        loadCustomerDetails()
    }
}
