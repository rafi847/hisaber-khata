package com.example.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.Customer
import com.example.data.CustomerWithBalance
import com.example.data.TallyTransaction
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TallyHomeScreen(
    viewModel: TallyViewModel,
    modifier: Modifier = Modifier
) {
    val selectedCustomerId by viewModel.selectedCustomerId.collectAsStateWithLifecycle()
    val selectedCustomer by viewModel.selectedCustomerWithBalance.collectAsStateWithLifecycle()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = TallyBgLight,
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Crossfade(
                targetState = selectedCustomerId,
                label = "ScreenTransition"
            ) { customerId ->
                if (customerId == null) {
                    // Main High Density Dashboard
                    TallyDashboard(viewModel = viewModel)
                } else {
                    // Customer Details / Ledger Screen with matching visual identity
                    selectedCustomer?.let { customerData ->
                        LedgerDetailsScreen(
                            customerData = customerData,
                            viewModel = viewModel,
                            onBack = { viewModel.selectCustomer(null) }
                        )
                    } ?: run {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = TallyPrimary)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TallyDashboard(
    viewModel: TallyViewModel
) {
    val customers by viewModel.customersList.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val filterType by viewModel.filterType.collectAsStateWithLifecycle()

    val totalReceivable by viewModel.summaryReceivable.collectAsStateWithLifecycle()
    val totalPayable by viewModel.summaryPayable.collectAsStateWithLifecycle()
    val totalTxnsCount by viewModel.summaryTransactionsCount.collectAsStateWithLifecycle()

    var showAddDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(TallyBgLight)
    ) {
        // High Density Brand Header (Logo and title)
        AppHeader(totalTxnsCount = totalTxnsCount)

        // Nested Cohesive Balance Board (From Design Layout in HTML)
        SummaryBoard(
            receivable = totalReceivable,
            payable = totalPayable
        )

        // Integrated High Density Controls (Search field & Quick action buttons list)
        SearchAndFilterSection(
            query = searchQuery,
            onQueryChange = { viewModel.setSearchQuery(it) },
            activeFilter = filterType,
            onFilterChange = { viewModel.setFilterType(it) },
            onAddCustomerClick = { showAddDialog = true }
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Curved Bottom-Sheet List Wrapper
        Column(
            modifier = Modifier
                .fillMaxSize()
                .weight(1f)
                .background(
                    color = Color.White,
                    shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
                )
                .border(
                    width = 1.dp,
                    color = TallyCardBorder,
                    shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
                )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 24.dp, top = 20.dp, end = 24.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "গ্রাহক হিসাব তালিকা",
                    fontWeight = FontWeight.Bold,
                    color = TallyTextDark,
                    fontSize = 15.sp
                )
                
                Surface(
                    color = TallySecondary,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "মোট: ${customers.size} জন",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = TallyPrimary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            if (customers.isEmpty()) {
                EmptyStatePlaceholder(
                    hasQuery = searchQuery.isNotEmpty(),
                    onClearSearch = { viewModel.setSearchQuery("") },
                    onAddClick = { showAddDialog = true }
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(customers, key = { it.customer.id }) { customerWithBalance ->
                        CustomerCard(
                            customerData = customerWithBalance,
                            onClick = { viewModel.selectCustomer(customerWithBalance.customer.id) }
                        )
                    }
                    // Prevent FAB overlapping content
                    item {
                        Spacer(modifier = Modifier.height(84.dp))
                    }
                }
            }
        }
    }

    // High Density Floating Action Button inside the curved wrapper area
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(bottom = 20.dp, end = 20.dp),
        contentAlignment = Alignment.BottomEnd
    ) {
        FloatingActionButton(
            onClick = { showAddDialog = true },
            containerColor = TallyPrimary,
            contentColor = Color.White,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .testTag("add_customer_button")
                .size(56.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = "নতুন গ্রাহক যোগ করুন",
                modifier = Modifier.size(28.dp)
            )
        }
    }

    // Add Customer Dialog
    if (showAddDialog) {
        AddCustomerDialog(
            onDismiss = { showAddDialog = false },
            onConfirm = { name, phone, details ->
                viewModel.addCustomer(name, phone, details)
                showAddDialog = false
            }
        )
    }
}

@Composable
fun AppHeader(totalTxnsCount: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(TallyBgLight)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Distinct Book/Create vector emblem using standard Icons.Default.Create
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(TallyPrimary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Create,
                    contentDescription = "Hishaber Khata Logo",
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }
            Column {
                Text(
                    text = "হিসাবের খাতা",
                    fontSize = 19.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = TallyTextDark,
                    lineHeight = 22.sp
                )
                Text(
                    text = "DIGITAL TALI KHATA",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = TallyTextMuted,
                    letterSpacing = 1.sp
                )
            }
        }

        // Active database info badge using standard Icons.Default.List
        Surface(
            color = Color.White,
            shape = RoundedCornerShape(20.dp),
            border = borderStroke(TallyCardBorder)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.List,
                    contentDescription = null,
                    tint = TallyPrimary,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = "লেনদেন: $totalTxnsCount",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = TallyPrimary
                )
            }
        }
    }
}

@Composable
fun SummaryBoard(
    receivable: Double,
    payable: Double
) {
    val netBalance = receivable - payable
    val isReceivable = netBalance >= 0

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 2.dp),
        colors = CardDefaults.cardColors(containerColor = TallySecondary),
        shape = RoundedCornerShape(28.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            // Header Row: Net Balance status & Dynamic date badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column {
                    Text(
                        text = if (isReceivable) "মোট ব্যালেন্স (পাবেন)" else "মোট ব্যালেন্স (দেবেন)",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = TallyPrimaryDark.copy(alpha = 0.75f),
                        modifier = Modifier.padding(bottom = 2.dp)
                    )
                    val absBalance = if (netBalance < 0) -netBalance else netBalance
                    Text(
                        text = "৳ ${String.format("%,.2f", absBalance)}",
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Black,
                        color = TallyPrimaryDark
                    )
                }
                
                Surface(
                    color = Color.White.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.padding(top = 2.dp)
                ) {
                    Text(
                        text = remember {
                            val sdf = SimpleDateFormat("MMMM yyyy", Locale("bn"))
                            sdf.format(Date())
                        },
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = TallyPrimary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Nested 2 Column details board (from HTML structure in prompt)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Cash received container
                Card(
                    modifier = Modifier.weight(1f),
                    colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.85f)),
                    shape = RoundedCornerShape(16.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp)
                    ) {
                        Text(
                            text = "মোট ক্যাশ আদায়",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = TallyTextMuted
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "+ ৳ ${String.format("%,.0f", receivable)}",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = TallyGreen
                        )
                    }
                }

                // Balance due container
                Card(
                    modifier = Modifier.weight(1f),
                    colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.85f)),
                    shape = RoundedCornerShape(16.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp)
                    ) {
                        Text(
                            text = "মোট ক্যাশ বাকি",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = TallyTextMuted
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "- ৳ ${String.format("%,.0f", payable)}",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = TallyRed
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SearchAndFilterSection(
    query: String,
    onQueryChange: (String) -> Unit,
    activeFilter: FilterType,
    onFilterChange: (FilterType) -> Unit,
    onAddCustomerClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 14.dp)
    ) {
        // High Density Compact search textfield
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 46.dp),
            placeholder = { Text("গ্রাহক খুঁজুন (নাম বা মোবাইল)...", fontSize = 13.sp) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = "Search",
                    tint = TallyTextMuted,
                    modifier = Modifier.size(18.dp)
                )
            },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(
                            imageVector = Icons.Default.Clear,
                            contentDescription = "Clear",
                            tint = TallyTextMuted,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            },
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = TallyPrimary.copy(alpha = 0.5f),
                unfocusedBorderColor = TallyCardBorder,
                focusedContainerColor = Color.White,
                unfocusedContainerColor = Color.White
            ),
            singleLine = true,
            textStyle = LocalTextStyle.current.copy(fontSize = 13.sp)
        )

        Spacer(modifier = Modifier.height(14.dp))

        // High Density Horizontal Quick Action Control grid (From HTML buttons bar style)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Action 1: Add profile (using standard Icons.Default.Person)
            QuickButton(
                icon = Icons.Default.Person,
                label = "নতুন কাস্টমার",
                active = false,
                onClick = onAddCustomerClick
            )

            // Action 2: Reset / All (using standard Icons.Default.List)
            QuickButton(
                icon = Icons.Default.List,
                label = "সবাই",
                active = activeFilter == FilterType.ALL,
                onClick = { onFilterChange(FilterType.ALL) }
            )

            // Action 3: Show Receivable JOMA (using standard Icons.Default.KeyboardArrowDown)
            QuickButton(
                icon = Icons.Default.KeyboardArrowDown,
                label = "পাবেন (জমা)",
                active = activeFilter == FilterType.RECEIVABLE,
                iconTint = TallyGreen,
                onClick = { onFilterChange(FilterType.RECEIVABLE) }
            )

            // Action 4: Show Payable BAKI (using standard Icons.Default.KeyboardArrowUp)
            QuickButton(
                icon = Icons.Default.KeyboardArrowUp,
                label = "দেবেন (বাকি)",
                active = activeFilter == FilterType.PAYABLE,
                iconTint = TallyRed,
                onClick = { onFilterChange(FilterType.PAYABLE) }
            )
        }
    }
}

@Composable
fun QuickButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    iconTint: Color? = null,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(2.dp)
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(if (active) TallyPrimary else Color(0xFFE2E2E6)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) Color.White else (iconTint ?: TallyTextDark),
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.height(5.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
            color = if (active) TallyPrimary else TallyTextDark
        )
    }
}

@Composable
fun CustomerCard(
    customerData: CustomerWithBalance,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        border = borderStroke(TallyCardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Dynamic Initial Avatar with soft matching background
            val initial = if (customerData.customer.name.isNotEmpty()) {
                customerData.customer.name.first().toString()
            } else "গ"
            
            val isDebtor = customerData.netBalance > 0
            val avatarBg = if (customerData.netBalance == 0.0) Color(0xFFECEFF1) else if (isDebtor) Color(0xFFE8F5E9) else Color(0xFFFFEBEE)
            val avatarTint = if (customerData.netBalance == 0.0) TallyTextMuted else if (isDebtor) TallyGreen else TallyRed

            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(avatarBg),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = initial,
                    color = avatarTint,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Main Details
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = customerData.customer.name,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = TallyTextDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (customerData.customer.phone.isNotEmpty()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = 2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Phone,
                            contentDescription = null,
                            tint = TallyTextMuted,
                            modifier = Modifier.size(11.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = customerData.customer.phone,
                            fontSize = 11.sp,
                            color = TallyTextMuted
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            // Outstanding Due Balance Display
            Column(
                horizontalAlignment = Alignment.End
            ) {
                val balance = customerData.netBalance
                when {
                    balance > 0 -> {
                        Surface(
                            color = Color(0xFFE8F5E9),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.padding(bottom = 2.dp)
                        ) {
                            Text(
                                text = "+ ৳${String.format("%,.0f", balance)}",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = TallyGreen,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Text(
                            text = "পাবেন",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TallyGreen
                        )
                    }
                    balance < 0 -> {
                        Surface(
                            color = Color(0xFFFFEBEE),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.padding(bottom = 2.dp)
                        ) {
                            Text(
                                text = "— ৳${String.format("%,.0f", -balance)}",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = TallyRed,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Text(
                            text = "দেবেন",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TallyRed
                        )
                    }
                    else -> {
                        Surface(
                            color = Color(0xFFECEFF1),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.padding(bottom = 2.dp)
                        ) {
                            Text(
                                text = "৳ ০",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = TallyTextMuted,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Text(
                            text = "পরিশোধ",
                            fontSize = 9.sp,
                            color = TallyTextMuted
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun EmptyStatePlaceholder(
    hasQuery: Boolean,
    onClearSearch: () -> Unit,
    onAddClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        val message = if (hasQuery) "কোনো গ্রাহক পাওয়া যায়নি!" else "আপনার টালি খাতায় কোনো গ্রাহক নেই!"
        val tip = if (hasQuery) "পুনরায় সঠিক শব্দে লিখুন" else "হিসাব কষা শুরু করতে প্রথম খাতাটি যোগ করুন"

        Box(
            modifier = Modifier
                .size(64.dp)
                .background(TallyBgLight, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (hasQuery) Icons.Default.Search else Icons.Default.Person,
                contentDescription = null,
                tint = TallyPrimary,
                modifier = Modifier.size(32.dp)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = message,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = TallyTextDark
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = tip,
            fontSize = 12.sp,
            color = TallyTextMuted,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(20.dp))

        if (hasQuery) {
            Button(
                onClick = onClearSearch,
                colors = ButtonDefaults.buttonColors(containerColor = TallyPrimary),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("অনুসন্ধান বাতিল", fontWeight = FontWeight.Bold)
            }
        } else {
            Button(
                onClick = onAddClick,
                colors = ButtonDefaults.buttonColors(containerColor = TallyPrimary),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("গ্রাহক যোগ করুন", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LedgerDetailsScreen(
    customerData: CustomerWithBalance,
    viewModel: TallyViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val transactions by viewModel.activeTransactions.collectAsStateWithLifecycle()

    var showActionDialog by remember { mutableStateOf<String?>(null) } // "JOMA" or "BAKI"
    var showDeleteConfirm by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(TallyBgLight)
    ) {
        // High density visual Top Bar
        TopAppBar(
            title = {
                Column {
                    Text(
                        text = customerData.customer.name,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = TallyTextDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (customerData.customer.phone.isNotEmpty()) customerData.customer.phone else "মোবাইল নম্বর যোগ নেই",
                        fontSize = 11.sp,
                        color = TallyTextMuted
                    )
                }
            },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "ফিরে যান",
                        tint = TallyTextDark
                    )
                }
            },
            actions = {
                if (customerData.customer.phone.isNotEmpty()) {
                    IconButton(onClick = {
                        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${customerData.customer.phone}"))
                        context.startActivity(intent)
                    }) {
                        Icon(imageVector = Icons.Default.Phone, contentDescription = "ফোন করুন", tint = TallyPrimary)
                    }
                }
                IconButton(onClick = { showDeleteConfirm = true }) {
                    Icon(imageVector = Icons.Default.Delete, contentDescription = "মুছে ফেলুন", tint = TallyRed)
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
        )

        HorizontalDivider(color = TallyCardBorder, thickness = 1.dp)

        // Customer high-density balance dashboard
        LedgerBalanceCard(balance = customerData.netBalance)

        // Add Ledger operations: "+" জমা নিন vs "-" টাকা বাকি
        LedgerQuickActions(
            onReceived = { showActionDialog = "JOMA" },
            onGiven = { showActionDialog = "BAKI" }
        )

        Spacer(modifier = Modifier.height(14.dp))

        // History sheet list
        Column(
            modifier = Modifier
                .fillMaxSize()
                .weight(1f)
                .background(
                    color = Color.White,
                    shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
                )
                .border(
                    width = 1.dp,
                    color = TallyCardBorder,
                    shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
                )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 24.dp, top = 20.dp, end = 24.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "লেনদেন খতিয়ান বিবরণী",
                    fontWeight = FontWeight.Bold,
                    color = TallyTextDark,
                    fontSize = 14.sp
                )
                
                Surface(
                    color = TallySecondary,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "এন্ট্রি: ${transactions.size}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = TallyPrimary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            if (transactions.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.List,
                            contentDescription = null,
                            tint = TallyTextMuted,
                            modifier = Modifier.size(42.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "এই গ্রাহকের কোনো আর্থিক লেনদেন নেই",
                            fontSize = 12.sp,
                            color = TallyTextMuted,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(transactions, key = { it.id }) { transaction ->
                        TransactionRow(
                            transaction = transaction,
                            onDelete = { viewModel.deleteTransaction(transaction) }
                        )
                    }
                }
            }
        }
    }

    // Add Entry Dialog for Received/Given
    showActionDialog?.let { type ->
        AddEntryDialog(
            type = type,
            onDismiss = { showActionDialog = null },
            onConfirm = { amount, desc ->
                viewModel.addTransaction(amount, type, desc)
                showActionDialog = null
            }
        )
    }

    // Customer Delete Confirmation Display
    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("গ্রাহক মুছে ফেলবেন?", fontWeight = FontWeight.Bold, fontSize = 17.sp) },
            text = { Text("এই গ্রাহক ও তাঁর সাথে সম্পন্ন যাবতীয় খতিয়ান হিসাব চিরতরে মুছে যাবে।", fontSize = 14.sp) },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteCustomer(customerData.customer)
                        showDeleteConfirm = false
                    }
                ) {
                    Text("হ্যাঁ, মুছুন", color = TallyRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("বাতিল", color = TallyTextMuted)
                }
            }
        )
    }
}

@Composable
fun LedgerBalanceCard(balance: Double) {
    val containerColor = when {
        balance > 0 -> Color(0xFFE8F5E9) 
        balance < 0 -> Color(0xFFFFEBEE) 
        else -> Color(0xFFECEFF1) 
    }
    val contentColor = when {
        balance > 0 -> TallyGreen
        balance < 0 -> TallyRed
        else -> TallyTextDark
    }
    val label = when {
        balance > 0 -> "বর্তমান খতিয়ান অবস্থান: আপনি পাবেন"
        balance < 0 -> "বর্তমান খতিয়ান অবস্থান: আপনি দেবেন"
        else -> "হিসাব সম্পূর্ণ পরিশোধ রয়েছে"
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        shape = RoundedCornerShape(20.dp),
        border = borderStroke(contentColor.copy(alpha = 0.25f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = contentColor
            )
            Spacer(modifier = Modifier.height(8.dp))
            val displayAmt = if (balance < 0) -balance else balance
            Text(
                text = "৳ ${String.format("%,.2f", displayAmt)}",
                fontSize = 28.sp,
                fontWeight = FontWeight.Black,
                color = contentColor
            )
        }
    }
}

@Composable
fun LedgerQuickActions(
    onReceived: () -> Unit,
    onGiven: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Red Baki Button (using standard Icons.Default.KeyboardArrowUp)
        Button(
            onClick = onGiven,
            colors = ButtonDefaults.buttonColors(containerColor = TallyRed),
            modifier = Modifier
                .weight(1f)
                .height(48.dp),
            shape = RoundedCornerShape(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.KeyboardArrowUp,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "৳ বাকি দিন",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Green JOMA Button (using standard Icons.Default.KeyboardArrowDown)
        Button(
            onClick = onReceived,
            colors = ButtonDefaults.buttonColors(containerColor = TallyGreen),
            modifier = Modifier
                .weight(1f)
                .height(48.dp),
            shape = RoundedCornerShape(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "৳ জমা নিন",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun TransactionRow(
    transaction: TallyTransaction,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = borderStroke(TallyCardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Note, details & format time
            Column(
                modifier = Modifier.weight(1f)
            ) {
                val formattedDate = remember(transaction.timestamp) {
                    val sdf = SimpleDateFormat("dd MMMM, yyyy - hh:mm a", Locale("bn"))
                    sdf.format(Date(transaction.timestamp))
                }

                Text(
                    text = if (transaction.description.trim().isNotEmpty()) transaction.description else "হিসাব ভাউচার",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = TallyTextDark
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = formattedDate,
                    fontSize = 11.sp,
                    color = TallyTextMuted
                )
            }

            // Price / Indicator
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (transaction.type == "JOMA") {
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "+ ৳${String.format("%,.0f", transaction.amount)}",
                            color = TallyGreen,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = Color(0xFFE8F5E9)
                        ) {
                            Text(
                                text = "জমা",
                                fontSize = 9.sp,
                                color = TallyGreen,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                            )
                        }
                    }
                } else {
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "— ৳${String.format("%,.0f", transaction.amount)}",
                            color = TallyRed,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = Color(0xFFFFEBEE)
                        ) {
                            Text(
                                text = "বাকি",
                                fontSize = 9.sp,
                                color = TallyRed,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                var showRowDeleteConfirm by remember { mutableStateOf(false) }
                IconButton(
                    onClick = { showRowDeleteConfirm = true },
                    modifier = Modifier.size(24.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Clear,
                        contentDescription = "রিমুভ করুন",
                        tint = Color.Gray.copy(alpha = 0.6f),
                        modifier = Modifier.size(16.dp)
                    )
                }

                if (showRowDeleteConfirm) {
                    AlertDialog(
                        onDismissRequest = { showRowDeleteConfirm = false },
                        title = { Text("লেনদেনটি মুছবেন?", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
                        text = { Text("এই লেনদেন ভাউচারটি খতিয়ান খাতা থেকে চিরতরে মুছে যাবে।", fontSize = 13.sp) },
                        confirmButton = {
                            TextButton(
                                onClick = {
                                    onDelete()
                                    showRowDeleteConfirm = false
                                }
                            ) {
                                Text("হ্যাঁ, মুছুন", color = TallyRed, fontWeight = FontWeight.Bold)
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { showRowDeleteConfirm = false }) {
                                Text("বাতিল", color = TallyTextMuted)
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun AddCustomerDialog(
    onDismiss: () -> Unit,
    onConfirm: (name: String, phone: String, details: String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var details by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth().padding(10.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Text(
                    text = "নতুন গ্রাহক খাতা খুলুন",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Black,
                    color = TallyTextDark,
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        if (errorText != null && it.trim().isNotEmpty()) errorText = null
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("গ্রাহকের নাম (আবশ্যিক)") },
                    shape = RoundedCornerShape(10.dp),
                    isError = errorText != null
                )

                if (errorText != null) {
                    Text(
                        text = errorText ?: "",
                        color = TallyRed,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(start = 4.dp, top = 2.dp)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("মোবাইল নম্বর (ঐচ্ছিক)") },
                    shape = RoundedCornerShape(10.dp)
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = details,
                    onValueChange = { details = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("ঠিকানা বা মন্তব্য (ঐচ্ছিক)") },
                    shape = RoundedCornerShape(10.dp),
                    maxLines = 2
                )

                Spacer(modifier = Modifier.height(20.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("বাতিল", color = TallyTextMuted)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (name.trim().isEmpty()) {
                                errorText = "গ্রাহকের নাম আবশ্যক!"
                            } else {
                                onConfirm(name.trim(), phone.trim(), details.trim())
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = TallyPrimary),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("submit_button")
                    ) {
                        Text("গ্রাহক খাতা খুলুন", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun AddEntryDialog(
    type: String, // "JOMA" or "BAKI"
    onDismiss: () -> Unit,
    onConfirm: (amount: Double, description: String) -> Unit
) {
    var amountStr by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    val heading = if (type == "JOMA") "জমা (নগদ গ্রহণ) এন্ট্রি" else "বাকি (পণ্য বা ঋণ প্রদান) এন্ট্রি"
    val themeColor = if (type == "JOMA") TallyGreen else TallyRed
    val inputLabel = if (type == "JOMA") "জমার পরিমাণ (৳ টাকা)" else "বাকির পরিমাণ (৳ টাকা)"

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth().padding(10.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                Text(
                    text = heading,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Black,
                    color = themeColor,
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                OutlinedTextField(
                    value = amountStr,
                    onValueChange = {
                        amountStr = it
                        if (errorText != null && it.trim().isNotEmpty()) errorText = null
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(inputLabel) },
                    shape = RoundedCornerShape(10.dp),
                    isError = errorText != null
                )

                if (errorText != null) {
                    Text(
                        text = errorText ?: "",
                        color = TallyRed,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(start = 4.dp, top = 2.dp)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("লেনদেনের বিবরণ বা মালের বিবরণ (ঐচ্ছিক)") },
                    shape = RoundedCornerShape(10.dp),
                    placeholder = { Text("যেমন: খাতা ক্রয়, চালের দাম বাবদ ইত্যাদি") },
                    maxLines = 2
                )

                Spacer(modifier = Modifier.height(20.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("বাতিল", color = TallyTextMuted)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val amt = amountStr.toDoubleOrNull()
                            if (amt == null || amt <= 0) {
                                errorText = "অনুগ্রহ করে সঠিক টাকার অংক প্রবেশ করান!"
                            } else {
                                onConfirm(amt, description.trim())
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = themeColor),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("নিশ্চিত করুন", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// Custom Border stroke builder
private fun borderStroke(color: Color) = androidx.compose.foundation.BorderStroke(
    width = 1.dp,
    color = color
)
