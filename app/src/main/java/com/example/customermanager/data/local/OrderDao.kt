package com.example.customermanager.data.local

import androidx.room.*
import com.example.customermanager.data.local.entities.Order
import kotlinx.coroutines.flow.Flow

@Dao
interface OrderDao {
    @Query("SELECT * FROM orders WHERE customer_id = :customerId ORDER BY order_date DESC")
    fun getOrdersByCustomerId(customerId: String): Flow<List<Order>>

    @Query("SELECT * FROM orders WHERE synced = 0")
    suspend fun getUnsyncedOrders(): List<Order>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrder(order: Order)

    @Update
    suspend fun updateOrder(order: Order)

    @Delete
    suspend fun deleteOrder(order: Order)

    @Query("UPDATE orders SET synced = 1 WHERE id = :id")
    suspend fun markAsSynced(id: String)
}