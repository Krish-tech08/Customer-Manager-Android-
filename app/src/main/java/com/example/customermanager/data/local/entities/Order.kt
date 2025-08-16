package com.example.customermanager.data.local.entities

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey

@Entity(
    tableName = "orders",
    foreignKeys = [
        ForeignKey(
            entity = Customer::class,
            parentColumns = ["id"],
            childColumns = ["customer_id"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class Order(
    @PrimaryKey
    val id: String,
    val customer_id: String,
    val order_title: String,
    val order_amount: Double,
    val order_date: Long = System.currentTimeMillis(),
    val synced: Boolean = false
)