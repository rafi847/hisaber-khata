package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

class TallyRepository(private val tallyDao: TallyDao) {

    val allCustomers: Flow<List<Customer>> = tallyDao.getAllCustomers()
    val allTransactions: Flow<List<TallyTransaction>> = tallyDao.getAllTransactions()

    val customersWithBalances: Flow<List<CustomerWithBalance>> = tallyDao.getAllCustomers()
        .combine(tallyDao.getAllTransactions()) { customers, transactions ->
            val transactionMap = transactions.groupBy { it.customerId }
            customers.map { customer ->
                val customerTxs = transactionMap[customer.id] ?: emptyList()
                val totalReceived = customerTxs.filter { it.type == "JOMA" }.sumOf { it.amount }
                val totalGiven = customerTxs.filter { it.type == "BAKI" }.sumOf { it.amount }
                CustomerWithBalance(
                    customer = customer,
                    totalReceived = totalReceived,
                    totalGiven = totalGiven,
                    netBalance = totalGiven - totalReceived
                )
            }
        }

    fun getCustomerById(customerId: Int): Flow<Customer?> = tallyDao.getCustomerById(customerId)

    fun getTransactionsForCustomer(customerId: Int): Flow<List<TallyTransaction>> =
        tallyDao.getTransactionsForCustomer(customerId)

    suspend fun insertCustomer(name: String, phone: String, details: String): Long {
        return tallyDao.insertCustomer(Customer(name = name, phone = phone, details = details))
    }

    suspend fun deleteCustomer(customer: Customer) {
        tallyDao.deleteTransactionsForCustomer(customer.id)
        tallyDao.deleteCustomer(customer)
    }

    suspend fun insertTransaction(customerId: Int, amount: Double, type: String, description: String = ""): Long {
        return tallyDao.insertTransaction(
            TallyTransaction(
                customerId = customerId,
                amount = amount,
                type = type,
                description = description
            )
        )
    }

    suspend fun deleteTransaction(transaction: TallyTransaction) {
        tallyDao.deleteTransaction(transaction)
    }
}
