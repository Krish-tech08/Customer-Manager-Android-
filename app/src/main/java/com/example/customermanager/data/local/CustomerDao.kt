package com.example.customermanager.data.local

import androidx.room.*
import com.example.customermanager.data.local.entities.Customer
import kotlinx.coroutines.flow.Flow

@Dao
interface CustomerDao {



    @Query("SELECT * FROM customers ORDER BY created_at DESC")
    fun getAllCustomers(): Flow<List<Customer>>


    @Query("SELECT * FROM customers WHERE id = :id LIMIT 1")
    suspend fun getCustomerById(id: String): Customer?


    @Query("SELECT * FROM customers WHERE synced = 0")
    suspend fun getUnsyncedCustomers(): List<Customer>


    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomer(customer: Customer)


    @Update
    suspend fun updateCustomer(customer: Customer)


    @Delete
    suspend fun deleteCustomer(customer: Customer)


    @Query("UPDATE customers SET synced = 1 WHERE id = :id")
    suspend fun markAsSynced(id: String)
}
