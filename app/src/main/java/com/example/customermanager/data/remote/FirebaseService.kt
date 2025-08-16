package com.example.customermanager.data.remote

import com.google.firebase.firestore.FirebaseFirestore
import com.example.customermanager.data.local.entities.Customer
import com.example.customermanager.data.local.entities.Order
import kotlinx.coroutines.tasks.await

class FirebaseService {
    private val firestore = FirebaseFirestore.getInstance()

    suspend fun syncCustomerToFirebase(customer: Customer): Boolean {
        return try {
            firestore.collection("customers")
                .document(customer.id)
                .set(customer)
                .await()
            true
        } catch (e: Exception) {
            false
        }
    }

    suspend fun syncOrderToFirebase(order: Order): Boolean {
        return try {
            firestore.collection("orders")
                .document(order.id)
                .set(order)
                .await()
            true
        } catch (e: Exception) {
            false
        }
    }

    suspend fun getCustomersFromFirebase(): List<Customer> {
        return try {
            val snapshot = firestore.collection("customers").get().await()
            snapshot.documents.mapNotNull { doc ->
                doc.toObject(Customer::class.java)?.copy(synced = true)
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun getOrdersFromFirebase(): List<Order> {
        return try {
            val snapshot = firestore.collection("orders").get().await()
            snapshot.documents.mapNotNull { doc ->
                doc.toObject(Order::class.java)?.copy(synced = true)
            }
        } catch (e: Exception) {
            emptyList()
        }
    }
}