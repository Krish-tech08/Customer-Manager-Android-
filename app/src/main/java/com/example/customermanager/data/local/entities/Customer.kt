package com.example.customermanager.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "customers")
data class Customer(
    @PrimaryKey
    val id: String,
    val name: String,
    val email: String,
    val phone: String,
    val company: String,
    val created_at: Long = System.currentTimeMillis(),
    val synced: Boolean = false
)