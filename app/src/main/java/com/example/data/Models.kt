package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "customers")
data class Customer(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val phone: String = "",
    val details: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "transactions")
data class TallyTransaction(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val customerId: Int,
    val amount: Double,
    val type: String, // "JOMA" (Received/Credit) or "BAKI" (Given/Debit)
    val description: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

data class CustomerWithBalance(
    val customer: Customer,
    val totalReceived: Double,
    val totalGiven: Double,
    val netBalance: Double
)
