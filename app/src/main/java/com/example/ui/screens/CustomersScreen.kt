package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.entity.ClothingOrderEntity
import com.example.data.local.entity.CustomerEntity
import com.example.data.local.entity.MeasurementProfileEntity
import com.example.data.local.entity.PaymentEntity
import com.example.domain.model.OrderStatus
import com.example.ui.StitchProViewModel
import com.example.ui.components.AtelierCard
import com.example.ui.components.AtelierSearchBar
import com.example.ui.components.CustomerAvatar
import com.example.ui.components.EmptyAtelierState
import com.example.ui.components.OrderStatusBadge
import com.example.ui.components.StitchProConfirmDialog
import com.example.ui.components.StitchProTopBar
import com.example.ui.theme.StitchProTheme
import com.example.util.Formatters
import kotlinx.coroutines.launch

@Composable
fun CustomersScreen(
    customers: List<CustomerEntity>,
    orders: List<ClothingOrderEntity>,
    showAddDialogInitially: Boolean = false,
    onConsumeAddFlag: () -> Unit = {},
    onOpenCustomerDetail: (Long) -> Unit,
    viewModel: StitchProViewModel,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var showFormDialog by remember { mutableStateOf(showAddDialogInitially) }
    var editingCustomer by remember { mutableStateOf<CustomerEntity?>(null) }

    if (showAddDialogInitially && !showFormDialog) {
        showFormDialog = true
        onConsumeAddFlag()
    } else if (showAddDialogInitially) {
        onConsumeAddFlag()
    }

    val filtered = remember(customers, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) customers
        else customers.filter {
            it.fullName.lowercase().contains(q) ||
                it.phoneNumber.lowercase().contains(q) ||
                it.customerCode.lowercase().contains(q)
        }
    }

    val orderCountByCustomer = remember(orders) {
        orders.groupingBy { it.customerId }.eachCount()
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingCustomer = null
                    showFormDialog = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("fab_add_customer")
            ) {
                Icon(Icons.Default.PersonAdd, contentDescription = "Add customer")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            StitchProTopBar(
                title = "Customers",
                subtitle = "${customers.size} registered clients"
            )

            AtelierSearchBar(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                placeholder = "Search by name, phone, or ID...",
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .testTag("customer_search_input")
            )

            Spacer(modifier = Modifier.height(12.dp))

            if (filtered.isEmpty()) {
                EmptyAtelierState(
                    title = if (searchQuery.isBlank()) "No Customers Yet" else "No Matching Clients",
                    message = if (searchQuery.isBlank()) {
                        "Register your clients to store their contact details, body measurements, and order history."
                    } else {
                        "Try searching with another name, phone number, or customer code."
                    },
                    actionLabel = if (searchQuery.isBlank()) "Register Customer" else null,
                    onAction = if (searchQuery.isBlank()) {
                        {
                            editingCustomer = null
                            showFormDialog = true
                        }
                    } else null
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filtered, key = { it.id }) { customer ->
                        val count = orderCountByCustomer[customer.id] ?: 0
                        AtelierCard(
                            onClick = { onOpenCustomerDetail(customer.id) },
                            contentPadding = PaddingValues(14.dp),
                            modifier = Modifier.testTag("customer_card_${customer.id}")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CustomerAvatar(
                                    name = customer.fullName,
                                    photoPath = customer.photoPath,
                                    size = 52.dp
                                )
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = customer.customerCode,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = customer.fullName,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = customer.phoneNumber,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "$count",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (count == 1) "order" else "orders",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showFormDialog) {
        CustomerFormDialog(
            initialCustomer = editingCustomer,
            onImportPhoto = { uri -> viewModel.importLocalImage(uri, "customers") },
            onSave = { customer ->
                viewModel.saveCustomer(customer)
                showFormDialog = false
            },
            onDismiss = { showFormDialog = false }
        )
    }
}

@Composable
fun CustomerDetailScreen(
    customerId: Long,
    currencySymbol: String,
    viewModel: StitchProViewModel,
    onBack: () -> Unit,
    onNewOrderForCustomer: (Long) -> Unit,
    onAddMeasurementForCustomer: (Long) -> Unit,
    onEditMeasurement: (Long, Long) -> Unit,
    onOpenOrder: (Long) -> Unit,
    onOpenReceipt: (Long) -> Unit
) {
    BackHandler(onBack = onBack)

    val customer by viewModel.observeCustomer(customerId).collectAsStateWithLifecycle(initialValue = null)
    val measurements by viewModel.observeCustomerMeasurements(customerId)
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val orders by viewModel.observeCustomerOrders(customerId)
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val payments by viewModel.observeCustomerPayments(customerId)
        .collectAsStateWithLifecycle(initialValue = emptyList())

    var selectedTab by remember { mutableIntStateOf(0) }
    var showEditDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var deletingMeasurement by remember { mutableStateOf<MeasurementProfileEntity?>(null) }

    val current = customer
    if (current == null) {
        Column(modifier = Modifier.fillMaxSize()) {
            StitchProTopBar(title = "Customer Profile", onBack = onBack)
            EmptyAtelierState(title = "Customer Not Found", message = "This customer record may have been deleted.")
        }
        return
    }

    Column(modifier = Modifier.fillMaxSize()) {
        StitchProTopBar(
            title = current.fullName,
            subtitle = current.customerCode,
            onBack = onBack,
            actions = {
                IconButton(
                    onClick = { showEditDialog = true },
                    modifier = Modifier.testTag("edit_customer_btn")
                ) {
                    Icon(Icons.Default.Edit, contentDescription = "Edit customer")
                }
                IconButton(
                    onClick = { showDeleteConfirm = true },
                    modifier = Modifier.testTag("delete_customer_btn")
                ) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete customer")
                }
            }
        )

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                AtelierCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CustomerAvatar(
                            name = current.fullName,
                            photoPath = current.photoPath,
                            size = 68.dp
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(current.fullName, style = MaterialTheme.typography.headlineSmall)
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Default.Phone,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp),
                                    tint = MaterialTheme.colorScheme.secondary
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(current.phoneNumber, style = MaterialTheme.typography.bodyMedium)
                            }
                            if (!current.email.isNullOrBlank()) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Default.Email,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp),
                                        tint = MaterialTheme.colorScheme.secondary
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(current.email, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            if (!current.address.isNullOrBlank()) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Default.Home,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp),
                                        tint = MaterialTheme.colorScheme.secondary
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(current.address, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                    if (!current.notes.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Notes: ${current.notes}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { onNewOrderForCustomer(current.id) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("customer_new_order_btn")
                        ) {
                            Icon(Icons.Default.Checkroom, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("New Order")
                        }
                        FilledTonalButton(
                            onClick = { onAddMeasurementForCustomer(current.id) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("customer_add_measurement_btn")
                        ) {
                            Icon(Icons.Default.Straighten, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Measure")
                        }
                    }
                }
            }

            item {
                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text("Orders (${orders.size})") }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text("Measures (${measurements.size})") }
                    )
                    Tab(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        text = { Text("Payments (${payments.size})") }
                    )
                }
            }

            when (selectedTab) {
                0 -> {
                    if (orders.isEmpty()) {
                        item {
                            AtelierCard {
                                Text(
                                    text = "No orders recorded for ${current.fullName} yet.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        items(orders, key = { "co_${it.id}" }) { order ->
                            val status = OrderStatus.fromName(order.status)
                            val overdue = status != OrderStatus.DELIVERED &&
                                status != OrderStatus.CANCELLED &&
                                Formatters.daysFromToday(order.expectedDeliveryDate) < 0
                            AtelierCard(
                                onClick = { onOpenOrder(order.id) },
                                contentPadding = PaddingValues(14.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = order.orderNumber,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                        Text(
                                            text = "${order.clothingCategory} (${order.outfitCount}x)",
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                        Text(
                                            text = "Due: ${Formatters.formatDate(order.expectedDeliveryDate)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    OrderStatusBadge(status = status, isOverdue = overdue)
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Total: ${Formatters.formatCurrency(order.sewingCharge, currencySymbol)} • Balance: ${Formatters.formatCurrency(order.outstandingBalance, currencySymbol)}",
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }
                }

                1 -> {
                    if (measurements.isEmpty()) {
                        item {
                            AtelierCard {
                                Text(
                                    text = "No saved measurement profiles yet.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        items(measurements, key = { "cm_${it.id}" }) { profile ->
                            MeasurementSummaryCard(
                                profile = profile,
                                customerName = current.fullName,
                                onEdit = { onEditMeasurement(current.id, profile.id) },
                                onDelete = { deletingMeasurement = profile }
                            )
                        }
                    }
                }

                2 -> {
                    if (payments.isEmpty()) {
                        item {
                            AtelierCard {
                                Text(
                                    text = "No payments recorded for ${current.fullName} yet.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        items(payments, key = { "cp_${it.id}" }) { payment ->
                            AtelierCard(
                                onClick = { onOpenReceipt(payment.id) },
                                contentPadding = PaddingValues(14.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = payment.receiptNumber,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                        Text(
                                            text = "${payment.paymentType} • ${payment.paymentMethod}",
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                        Text(
                                            text = Formatters.formatDate(payment.paymentDate),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = Formatters.formatCurrency(payment.amount, currencySymbol),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = StitchProTheme.semanticColors.success
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditDialog) {
        CustomerFormDialog(
            initialCustomer = current,
            onImportPhoto = { uri -> viewModel.importLocalImage(uri, "customers") },
            onSave = { updated ->
                viewModel.saveCustomer(updated)
                showEditDialog = false
            },
            onDismiss = { showEditDialog = false }
        )
    }

    if (showDeleteConfirm) {
        StitchProConfirmDialog(
            title = "Delete Customer?",
            message = "Deleting ${current.fullName} will also remove their measurement profiles, orders, and payment history. This cannot be undone.",
            confirmLabel = "Delete",
            isDestructive = true,
            onConfirm = {
                showDeleteConfirm = false
                viewModel.deleteCustomer(current, onDeleted = onBack)
            },
            onDismiss = { showDeleteConfirm = false }
        )
    }

    deletingMeasurement?.let { m ->
        StitchProConfirmDialog(
            title = "Delete Measurement Profile?",
            message = "Remove '${m.profileName}' for ${current.fullName}?",
            confirmLabel = "Delete",
            isDestructive = true,
            onConfirm = {
                viewModel.deleteMeasurement(m)
                deletingMeasurement = null
            },
            onDismiss = { deletingMeasurement = null }
        )
    }
}

@Composable
fun CustomerFormDialog(
    initialCustomer: CustomerEntity?,
    onImportPhoto: suspend (android.net.Uri) -> String?,
    onSave: (CustomerEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var fullName by remember { mutableStateOf(initialCustomer?.fullName ?: "") }
    var phone by remember { mutableStateOf(initialCustomer?.phoneNumber ?: "") }
    var email by remember { mutableStateOf(initialCustomer?.email ?: "") }
    var address by remember { mutableStateOf(initialCustomer?.address ?: "") }
    var notes by remember { mutableStateOf(initialCustomer?.notes ?: "") }
    var photoPath by remember { mutableStateOf(initialCustomer?.photoPath) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val path = onImportPhoto(uri)
                if (path != null) photoPath = path
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initialCustomer == null) "Register Customer" else "Edit Customer",
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CustomerAvatar(
                        name = fullName.ifBlank { "New" },
                        photoPath = photoPath,
                        size = 56.dp
                    )
                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    ) {
                        Icon(Icons.Default.AddAPhoto, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (photoPath == null) "Add Photo" else "Change Photo")
                    }
                }

                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it; errorMsg = null },
                    label = { Text("Full Name *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("customer_name_input")
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it; errorMsg = null },
                    label = { Text("Phone Number *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("customer_phone_input")
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email Address (Optional)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Home Address (Optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Additional Notes") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                if (errorMsg != null) {
                    Text(
                        text = errorMsg!!,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmedName = fullName.trim()
                    val trimmedPhone = phone.trim()
                    if (trimmedName.isEmpty()) {
                        errorMsg = "Please enter the customer's full name."
                        return@Button
                    }
                    if (trimmedPhone.isEmpty()) {
                        errorMsg = "Please enter a valid phone number."
                        return@Button
                    }
                    onSave(
                        (initialCustomer ?: CustomerEntity(
                            customerCode = "",
                            fullName = trimmedName,
                            phoneNumber = trimmedPhone
                        )).copy(
                            fullName = trimmedName,
                            phoneNumber = trimmedPhone,
                            email = email.trim().ifBlank { null },
                            address = address.trim().ifBlank { null },
                            photoPath = photoPath,
                            notes = notes.trim().ifBlank { null }
                        )
                    )
                },
                modifier = Modifier.testTag("save_customer_button")
            ) {
                Text("Save Customer")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
