package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.Customer
import com.example.data.CustomerWithBalance
import com.example.data.TallyDatabase
import com.example.data.TallyRepository
import com.example.data.TallyTransaction
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class FilterType {
    ALL, RECEIVABLE, PAYABLE
}

class TallyViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: TallyRepository
    
    // Search query State
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery

    // Filter Type State
    private val _filterType = MutableStateFlow(FilterType.ALL)
    val filterType: StateFlow<FilterType> = _filterType

    // Selected customer for detail view
    private val _selectedCustomerId = MutableStateFlow<Int?>(null)
    val selectedCustomerId: StateFlow<Int?> = _selectedCustomerId

    init {
        val tallyDao = TallyDatabase.getDatabase(application).tallyDao()
        repository = TallyRepository(tallyDao)

        // Pre-populate if database is empty to make onboarding delighting and polished
        viewModelScope.launch {
            repository.allCustomers.collect { customers ->
                if (customers.isEmpty()) {
                    prepopulateDatabase()
                }
            }
        }
    }

    // Expose all customers with balances filtered and searched
    val customersList: StateFlow<List<CustomerWithBalance>> = combine(
        repository.customersWithBalances,
        _searchQuery,
        _filterType
    ) { list, query, filter ->
        list.filter { item ->
            val matchesSearch = item.customer.name.contains(query, ignoreCase = true) ||
                    item.customer.phone.contains(query)
            val matchesFilter = when (filter) {
                FilterType.ALL -> true
                FilterType.RECEIVABLE -> item.netBalance > 0
                FilterType.PAYABLE -> item.netBalance < 0
            }
            matchesSearch && matchesFilter
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // Details for currently selected customer (including total balances and items)
    val selectedCustomerWithBalance: StateFlow<CustomerWithBalance?> = combine(
        repository.customersWithBalances,
        _selectedCustomerId
    ) { list, selectedId ->
        if (selectedId == null) null
        else list.find { it.customer.id == selectedId }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null
    )

    // Expose transactions of selected customer
    val activeTransactions: StateFlow<List<TallyTransaction>> = _selectedCustomerId.flatMapLatest { id ->
        if (id == null) flowOf(emptyList())
        else repository.getTransactionsForCustomer(id)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // Summary calculations
    val summaryReceivable: StateFlow<Double> = repository.customersWithBalances.combine(flowOf(Unit)) { list, _ ->
        list.filter { it.netBalance > 0 }.sumOf { it.netBalance }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val summaryPayable: StateFlow<Double> = repository.customersWithBalances.combine(flowOf(Unit)) { list, _ ->
        list.filter { it.netBalance < 0 }.sumOf { -it.netBalance }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val summaryTransactionsCount: StateFlow<Int> = repository.allTransactions.combine(flowOf(Unit)) { list, _ ->
        list.size
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    // Set Search Query
    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    // Set Filter Type
    fun setFilterType(filter: FilterType) {
        _filterType.value = filter
    }

    // Select Customer for Details
    fun selectCustomer(customerId: Int?) {
        _selectedCustomerId.value = customerId
    }

    // Add New Customer
    fun addCustomer(name: String, phone: String, details: String) {
        viewModelScope.launch {
            repository.insertCustomer(name, phone, details)
        }
    }

    // Delete Customer
    fun deleteCustomer(customer: Customer) {
        viewModelScope.launch {
            if (_selectedCustomerId.value == customer.id) {
                _selectedCustomerId.value = null
            }
            repository.deleteCustomer(customer)
        }
    }

    // Add Transaction to active customer
    fun addTransaction(amount: Double, type: String, description: String) {
        val customerId = _selectedCustomerId.value ?: return
        viewModelScope.launch {
            repository.insertTransaction(customerId, amount, type, description)
        }
    }

    // Delete Transaction
    fun deleteTransaction(transaction: TallyTransaction) {
        viewModelScope.launch {
            repository.deleteTransaction(transaction)
        }
    }

    private suspend fun prepopulateDatabase() {
        // Business Demo Data to show app value instantly
        val id1 = repository.insertCustomer(
            name = "রাফি হাসান",
            phone = "01712345678",
            details = "পাইকারি ক্রেতা (বসুন্ধরা)"
        )
        val id2 = repository.insertCustomer(
            name = "করিম ব্রাদার্স",
            phone = "01811223344",
            details = "মুদি দোকান সরবরাহকারী"
        )
        val id3 = repository.insertCustomer(
            name = "মিজানুর রহমান",
            phone = "01999887766",
            details = "নিয়মিত কাস্টমার"
        )

        // Insert some initial transactions
        // Rafa: Baki 5000, JOMA 3000 -> Net 2000 "পাবেন"
        repository.insertTransaction(id1.toInt(), 5000.0, "BAKI", "মালামাল ক্রয় (বাকি)")
        repository.insertTransaction(id1.toInt(), 3000.0, "JOMA", "নগদ পরিশোধ")

        // Karim: Baki 1500, JOMA 2000 -> Net -500 "দেবেন"
        repository.insertTransaction(id2.toInt(), 1500.0, "BAKI", "কার্টন ক্রয়")
        repository.insertTransaction(id2.toInt(), 2000.0, "JOMA", "অগ্রিম প্রদান (জমা)")

        // Mijanur: Baki 4000, JOMA 4000 -> Net 0 "পরিশোধ"
        repository.insertTransaction(id3.toInt(), 4000.0, "BAKI", "মোবাইল এক্সেসরিজ")
        repository.insertTransaction(id3.toInt(), 4000.0, "JOMA", "সম্পূর্ণ ক্যাশ পরিশোধ")
    }
}
