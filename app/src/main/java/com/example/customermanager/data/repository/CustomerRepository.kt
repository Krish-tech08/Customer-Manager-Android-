package com.example.customermanager.data.repository

import com.example.customermanager.data.local.CustomerDao
import com.example.customermanager.data.local.OrderDao
import com.example.customermanager.data.local.entities.Customer
import com.example.customermanager.data.local.entities.Order
import com.example.customermanager.data.remote.ApiService
import com.example.customermanager.data.remote.FirebaseService
import com.example.customermanager.utils.NetworkUtils
import kotlinx.coroutines.flow.Flow
import java.util.UUID

class CustomerRepository(
    private val customerDao: CustomerDao,
    private val orderDao: OrderDao,
    private val apiService: ApiService,
    val firebaseService: FirebaseService,
    private val networkUtils: NetworkUtils
) {

    fun getAllCustomers(): Flow<List<Customer>> = customerDao.getAllCustomers()

    suspend fun getCustomerById(id: String): Customer? = customerDao.getCustomerById(id)

    fun getOrdersByCustomerId(customerId: String): Flow<List<Order>> =
        orderDao.getOrdersByCustomerId(customerId)

    suspend fun insertCustomer(customer: Customer) {
        customerDao.insertCustomer(customer)
        syncToFirebaseIfOnline()
    }

    suspend fun updateCustomer(customer: Customer) {
        customerDao.updateCustomer(customer.copy(synced = false))
        syncToFirebaseIfOnline()
    }

    suspend fun deleteCustomer(customer: Customer) {
        customerDao.deleteCustomer(customer)
    }

    suspend fun insertOrder(order: Order) {
        orderDao.insertOrder(order)
        syncToFirebaseIfOnline()
    }

    suspend fun getRandomCompanyAndCreateCustomer(): Customer? {
        return try {
            val response = apiService.getRandomCompany()
            if (response.isSuccessful) {
                response.body()?.let { company ->
                    Customer(
                        id = UUID.randomUUID().toString(),
                        name = company.business_name,
                        email = "${company.business_name.replace(" ", "").lowercase()}@${company.industry.lowercase()}.com",
                        phone = "+1-555-${(1000000..9999999).random()}",
                        company = company.business_name
                    )
                }
            } else null
        } catch (e: Exception) {
            null
        }
    }

    private suspend fun syncToFirebaseIfOnline() {
        if (networkUtils.isNetworkAvailable()) {
            syncUnsyncedData()
        }
    }

    suspend fun syncUnsyncedData() {
        if (!networkUtils.isNetworkAvailable()) return

        // Sync unsynced customers
        val unsyncedCustomers = customerDao.getUnsyncedCustomers()
        unsyncedCustomers.forEach { customer ->
            if (firebaseService.syncCustomerToFirebase(customer)) {
                customerDao.markAsSynced(customer.id)
            }
        }

        // Sync unsynced orders
        val unsyncedOrders = orderDao.getUnsyncedOrders()
        unsyncedOrders.forEach { order ->
            if (firebaseService.syncOrderToFirebase(order)) {
                orderDao.markAsSynced(order.id)
            }
        }
    }

    suspend fun syncFromFirebase() {
        if (!networkUtils.isNetworkAvailable()) return

        // Get data from Firebase and insert/update local database
        val firebaseCustomers = firebaseService.getCustomersFromFirebase()
        firebaseCustomers.forEach { customer ->
            customerDao.insertCustomer(customer)
        }

        val firebaseOrders = firebaseService.getOrdersFromFirebase()
        firebaseOrders.forEach { order ->
            orderDao.insertOrder(order)
        }
    }
}