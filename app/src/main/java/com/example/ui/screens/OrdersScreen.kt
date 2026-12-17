package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.example.domain.model.ClothingCategory
import com.example.domain.model.MeasurementUnit
import com.example.domain.model.OrderStatus
import com.example.domain.model.PaymentMethod
import com.example.ui.OrderWithCustomer
import com.example.ui.StitchProViewModel
import com.example.ui.components.AtelierCard
import com.example.ui.components.AtelierSearchBar
import com.example.ui.components.EmptyAtelierState
import com.example.ui.components.OrderProgressTracker
import com.example.ui.components.OrderStatusBadge
import com.example.ui.components.PhotoStripEditor
import com.example.ui.components.StitchProConfirmDialog
import com.example.ui.components.StitchProDatePickerDialog
import com.example.ui.components.StitchProTopBar
import com.example.ui.theme.StitchProTheme
import com.example.util.Formatters

enum class OrderFilter(val label: String) {
    ALL("All Orders"),
    NEW("New Orders"),
    IN_PROGRESS("In Progress"),
    READY("Ready for Collection"),
    DELIVERED("Delivered"),
    OVERDUE("Overdue")
}

@Composable
fun OrdersScreen(
    orders: List<OrderWithCustomer>,
    currencySymbol: String,
    onOpenOrderDetail: (Long) -> Unit,
    onNewOrder: () -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf(OrderFilter.ALL) }

    val filtered = remember(orders, searchQuery, selectedFilter) {
        val q = searchQuery.trim().lowercase()
        orders.filter { item ->
            val status = OrderStatus.fromName(item.order.status)
            val matchesFilter = when (selectedFilter) {
                OrderFilter.ALL -> true
                OrderFilter.NEW -> status == OrderStatus.ORDER_RECEIVED || status == OrderStatus.AWAITING_MATERIALS
                OrderFilter.IN_PROGRESS -> status.isActiveProgress && status != OrderStatus.READY_FOR_COLLECTION
                OrderFilter.READY -> status == OrderStatus.READY_FOR_COLLECTION
                OrderFilter.DELIVERED -> status == OrderStatus.DELIVERED
                OrderFilter.OVERDUE -> item.isOverdue
            }
            val matchesQuery = if (q.isEmpty()) true else {
                item.order.orderNumber.lowercase().contains(q) ||
                    (item.customer?.fullName?.lowercase()?.contains(q) == true) ||
                    item.order.clothingCategory.lowercase().contains(q)
            }
            matchesFilter && matchesQuery
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        floatingActionButton = {
            FloatingActionButton(
                onClick = onNewOrder,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("fab_new_order")
            ) {
                Icon(Icons.Default.Add, contentDescription = "New clothing order")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            StitchProTopBar(
                title = "Clothing Orders",
                subtitle = "${orders.size} total orders"
            )

            AtelierSearchBar(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                placeholder = "Search by customer name or order number...",
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .testTag("order_search_input")
            )

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(OrderFilter.entries) { filter ->
                    FilterChip(
                        selected = selectedFilter == filter,
                        onClick = { selectedFilter = filter },
                        label = { Text(filter.label) },
                        modifier = Modifier.testTag("order_filter_${filter.name}")
                    )
                }
            }

            if (filtered.isEmpty()) {
                EmptyAtelierState(
                    title = "No Orders Found",
                    message = if (orders.isEmpty()) {
                        "Create your first tailoring order when a customer brings fabric or requests a bespoke design."
                    } else {
                        "No orders match the selected filter or search."
                    },
                    actionLabel = if (orders.isEmpty()) "New Order" else null,
                    onAction = if (orders.isEmpty()) onNewOrder else null
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filtered, key = { it.order.id }) { item ->
                        val status = OrderStatus.fromName(item.order.status)
                        AtelierCard(
                            onClick = { onOpenOrderDetail(item.order.id) },
                            contentPadding = PaddingValues(14.dp),
                            modifier = Modifier.testTag("order_card_${item.order.id}")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.order.orderNumber,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.secondary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = item.customer?.fullName ?: "Customer",
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${item.order.clothingCategory} (${item.order.outfitCount}x) • ${item.order.fabricType} (${item.order.fabricColor})",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                OrderStatusBadge(status = status, isOverdue = item.isOverdue)
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Due: ${Formatters.formatDate(item.order.expectedDeliveryDate)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (item.isOverdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = if (item.order.outstandingBalance > 0) {
                                        "Bal: ${Formatters.formatCurrency(item.order.outstandingBalance, currencySymbol)}"
                                    } else {
                                        "Paid (${Formatters.formatCurrency(item.order.sewingCharge, currencySymbol)})"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (item.order.outstandingBalance > 0) {
                                        MaterialTheme.colorScheme.error
                                    } else {
                                        StitchProTheme.semanticColors.success
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrderFormScreen(
    customers: List<CustomerEntity>,
    measurements: List<MeasurementProfileEntity>,
    initialCustomerId: Long?,
    existingOrder: ClothingOrderEntity?,
    currencySymbol: String,
    viewModel: StitchProViewModel,
    onBack: () -> Unit,
    onOrderSaved: (Long) -> Unit
) {
    BackHandler(onBack = onBack)

    var selectedCustomerId by remember {
        mutableLongStateOf(
            existingOrder?.customerId ?: initialCustomerId ?: customers.firstOrNull()?.id ?: 0L
        )
    }
    var customerExpanded by remember { mutableStateOf(false) }

    val customerMeasurements = remember(measurements, selectedCustomerId) {
        measurements.filter { it.customerId == selectedCustomerId }
    }
    var selectedMeasurementId by remember(selectedCustomerId) {
        mutableStateOf(
            existingOrder?.measurementProfileId
                ?: customerMeasurements.firstOrNull()?.id
        )
    }
    var measurementExpanded by remember { mutableStateOf(false) }

    var category by remember {
        mutableStateOf(existingOrder?.clothingCategory ?: ClothingCategory.NATIVE_WEAR.displayName)
    }
    var categoryExpanded by remember { mutableStateOf(false) }

    var designDescription by remember { mutableStateOf(existingOrder?.designDescription ?: "") }
    var fabricType by remember { mutableStateOf(existingOrder?.fabricType ?: "") }
    var fabricColor by remember { mutableStateOf(existingOrder?.fabricColor ?: "") }
    var outfitCount by remember { mutableStateOf(existingOrder?.outfitCount?.toString() ?: "1") }
    var customerSuppliedFabric by remember {
        mutableStateOf(existingOrder?.customerSuppliedFabric ?: true)
    }
    var additionalMaterials by remember { mutableStateOf(existingOrder?.additionalMaterials ?: "") }
    var sewingCharge by remember {
        mutableStateOf(existingOrder?.sewingCharge?.let { Formatters.formatNumber(it) } ?: "")
    }
    var initialDeposit by remember { mutableStateOf("") }
    var depositMethod by remember { mutableStateOf(PaymentMethod.CASH.label) }
    var methodExpanded by remember { mutableStateOf(false) }

    var orderDate by remember {
        mutableLongStateOf(existingOrder?.orderDate ?: System.currentTimeMillis())
    }
    var expectedDeliveryDate by remember {
        mutableLongStateOf(
            existingOrder?.expectedDeliveryDate
                ?: (System.currentTimeMillis() + 7L * 24L * 60L * 60L * 1000L)
        )
    }
    var showOrderDatePicker by remember { mutableStateOf(false) }
    var showDeliveryDatePicker by remember { mutableStateOf(false) }

    var specialInstructions by remember { mutableStateOf(existingOrder?.specialInstructions ?: "") }
    var fabricPhotos by remember {
        mutableStateOf(Formatters.parseStringList(existingOrder?.fabricPhotosJson))
    }
    var referencePhotos by remember {
        mutableStateOf(Formatters.parseStringList(existingOrder?.referencePhotosJson))
    }
    var samplePhotos by remember {
        mutableStateOf(Formatters.parseStringList(existingOrder?.samplePhotosJson))
    }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val selectedCustomer = customers.firstOrNull { it.id == selectedCustomerId }
    val chargeVal = sewingCharge.toDoubleOrNull() ?: 0.0
    val depositVal = initialDeposit.toDoubleOrNull() ?: 0.0
    val previewBalance = if (existingOrder == null) {
        (chargeVal - depositVal).coerceAtLeast(0.0)
    } else {
        (chargeVal - existingOrder.depositPaid).coerceAtLeast(0.0)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        StitchProTopBar(
            title = if (existingOrder == null) "Register New Order" else "Edit Order",
            subtitle = existingOrder?.orderNumber ?: "Auto-numbered upon save",
            onBack = onBack
        )

        if (customers.isEmpty()) {
            EmptyAtelierState(
                title = "Register a Customer First",
                message = "Please add a customer profile before creating a clothing order."
            )
            return
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ExposedDropdownMenuBox(
                expanded = customerExpanded,
                onExpandedChange = { if (existingOrder == null) customerExpanded = it }
            ) {
                OutlinedTextField(
                    value = selectedCustomer?.let { "${it.fullName} (${it.phoneNumber})" } ?: "Select Customer",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Customer *") },
                    trailingIcon = {
                        if (existingOrder == null) {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = customerExpanded)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        .testTag("order_customer_dropdown")
                )
                ExposedDropdownMenu(
                    expanded = customerExpanded,
                    onDismissRequest = { customerExpanded = false }
                ) {
                    customers.forEach { customer ->
                        DropdownMenuItem(
                            text = { Text("${customer.fullName} • ${customer.phoneNumber}") },
                            onClick = {
                                selectedCustomerId = customer.id
                                customerExpanded = false
                            }
                        )
                    }
                }
            }

            ExposedDropdownMenuBox(
                expanded = measurementExpanded,
                onExpandedChange = { measurementExpanded = it }
            ) {
                val chosenProfile = customerMeasurements.firstOrNull { it.id == selectedMeasurementId }
                OutlinedTextField(
                    value = chosenProfile?.let {
                        "${it.profileName} (${MeasurementUnit.fromCode(it.unit).shortLabel})"
                    } ?: if (customerMeasurements.isEmpty()) {
                        "No saved measurement profiles for customer"
                    } else {
                        "None selected"
                    },
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Measurement Profile") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = measurementExpanded) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                )
                ExposedDropdownMenu(
                    expanded = measurementExpanded,
                    onDismissRequest = { measurementExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("None") },
                        onClick = {
                            selectedMeasurementId = null
                            measurementExpanded = false
                        }
                    )
                    customerMeasurements.forEach { profile ->
                        DropdownMenuItem(
                            text = { Text("${profile.profileName} • ${Formatters.formatDateShort(profile.recordedAt)}") },
                            onClick = {
                                selectedMeasurementId = profile.id
                                measurementExpanded = false
                            }
                        )
                    }
                }
            }

            ExposedDropdownMenuBox(
                expanded = categoryExpanded,
                onExpandedChange = { categoryExpanded = it }
            ) {
                OutlinedTextField(
                    value = category,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Type of Clothing *") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryExpanded) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        .testTag("order_category_dropdown")
                )
                ExposedDropdownMenu(
                    expanded = categoryExpanded,
                    onDismissRequest = { categoryExpanded = false }
                ) {
                    ClothingCategory.allNames().forEach { catName ->
                        DropdownMenuItem(
                            text = { Text(catName) },
                            onClick = {
                                category = catName
                                categoryExpanded = false
                            }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = designDescription,
                onValueChange = { designDescription = it; errorMsg = null },
                label = { Text("Requested Design Description *") },
                placeholder = { Text("Neckline, embroidery, slit, pleating, fit details...") },
                minLines = 2,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("order_design_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = fabricType,
                    onValueChange = { fabricType = it; errorMsg = null },
                    label = { Text("Fabric Type *") },
                    placeholder = { Text("Cashmere, Silk, Lace") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("order_fabric_type_input")
                )
                OutlinedTextField(
                    value = fabricColor,
                    onValueChange = { fabricColor = it },
                    label = { Text("Fabric Colour") },
                    placeholder = { Text("Ivory, Navy") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("order_fabric_color_input")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = outfitCount,
                    onValueChange = { outfitCount = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Outfits") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.width(100.dp)
                )
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Customer supplied fabric",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = customerSuppliedFabric,
                        onCheckedChange = { customerSuppliedFabric = it }
                    )
                }
            }

            OutlinedTextField(
                value = additionalMaterials,
                onValueChange = { additionalMaterials = it },
                label = { Text("Additional Materials Required") },
                placeholder = { Text("Lining, buttons, interfacing, invisible zip...") },
                modifier = Modifier.fillMaxWidth()
            )

            AtelierCard {
                Text(
                    text = "PRICING & SCHEDULE",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.secondary
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = sewingCharge,
                    onValueChange = { sewingCharge = it; errorMsg = null },
                    label = { Text("Sewing Charge ($currencySymbol) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("order_charge_input")
                )

                if (existingOrder == null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = initialDeposit,
                            onValueChange = { initialDeposit = it; errorMsg = null },
                            label = { Text("Deposit Paid ($currencySymbol)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("order_deposit_input")
                        )
                        ExposedDropdownMenuBox(
                            expanded = methodExpanded,
                            onExpandedChange = { methodExpanded = it },
                            modifier = Modifier.weight(1f)
                        ) {
                            OutlinedTextField(
                                value = depositMethod,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Method") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = methodExpanded) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            )
                            ExposedDropdownMenu(
                                expanded = methodExpanded,
                                onDismissRequest = { methodExpanded = false }
                            ) {
                                PaymentMethod.allLabels().forEach { m ->
                                    DropdownMenuItem(
                                        text = { Text(m) },
                                        onClick = {
                                            depositMethod = m
                                            methodExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Outstanding Balance: ${Formatters.formatCurrency(previewBalance, currencySymbol)}",
                    style = MaterialTheme.typography.titleSmall,
                    color = if (previewBalance > 0) MaterialTheme.colorScheme.error else StitchProTheme.semanticColors.success
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { showOrderDatePicker = true },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Order: ${Formatters.formatDateShort(orderDate)}")
                    }
                    OutlinedButton(
                        onClick = { showDeliveryDatePicker = true },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Due: ${Formatters.formatDateShort(expectedDeliveryDate)}")
                    }
                }
            }

            OutlinedTextField(
                value = specialInstructions,
                onValueChange = { specialInstructions = it },
                label = { Text("Special Instructions") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            AtelierCard {
                PhotoStripEditor(
                    title = "Customer Fabric Photos",
                    photoPaths = fabricPhotos,
                    onAddPhoto = { uri -> viewModel.importLocalImage(uri, "orders/fabric") },
                    onPathsChanged = { fabricPhotos = it }
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
                PhotoStripEditor(
                    title = "Design Reference Photos",
                    photoPaths = referencePhotos,
                    onAddPhoto = { uri -> viewModel.importLocalImage(uri, "orders/reference") },
                    onPathsChanged = { referencePhotos = it }
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
                PhotoStripEditor(
                    title = "Sample Outfit Photos",
                    photoPaths = samplePhotos,
                    onAddPhoto = { uri -> viewModel.importLocalImage(uri, "orders/sample") },
                    onPathsChanged = { samplePhotos = it }
                )
            }

            if (errorMsg != null) {
                Text(
                    text = errorMsg!!,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Button(
                onClick = {
                    val count = outfitCount.toIntOrNull()?.coerceAtLeast(1) ?: 1
                    val charge = sewingCharge.toDoubleOrNull()
                    if (selectedCustomerId == 0L) {
                        errorMsg = "Please select a customer."
                        return@Button
                    }
                    if (designDescription.isBlank()) {
                        errorMsg = "Please describe the requested design."
                        return@Button
                    }
                    if (fabricType.isBlank()) {
                        errorMsg = "Please specify the fabric type."
                        return@Button
                    }
                    if (charge == null || charge <= 0.0) {
                        errorMsg = "Please enter a valid sewing charge."
                        return@Button
                    }
                    val dep = initialDeposit.toDoubleOrNull() ?: 0.0
                    if (existingOrder == null && dep > charge) {
                        errorMsg = "Initial deposit cannot exceed the sewing charge."
                        return@Button
                    }

                    val entity = (existingOrder ?: ClothingOrderEntity(
                        orderNumber = "",
                        customerId = selectedCustomerId,
                        clothingCategory = category,
                        designDescription = designDescription.trim(),
                        fabricType = fabricType.trim(),
                        fabricColor = fabricColor.trim().ifBlank { "Standard" },
                        sewingCharge = charge,
                        expectedDeliveryDate = expectedDeliveryDate
                    )).copy(
                        customerId = selectedCustomerId,
                        measurementProfileId = selectedMeasurementId,
                        clothingCategory = category,
                        designDescription = designDescription.trim(),
                        fabricType = fabricType.trim(),
                        fabricColor = fabricColor.trim().ifBlank { "Standard" },
                        outfitCount = count,
                        customerSuppliedFabric = customerSuppliedFabric,
                        additionalMaterials = additionalMaterials.trim().ifBlank { null },
                        sewingCharge = charge,
                        orderDate = orderDate,
                        expectedDeliveryDate = expectedDeliveryDate,
                        specialInstructions = specialInstructions.trim().ifBlank { null },
                        fabricPhotosJson = Formatters.toJsonStringList(fabricPhotos),
                        referencePhotosJson = Formatters.toJsonStringList(referencePhotos),
                        samplePhotosJson = Formatters.toJsonStringList(samplePhotos)
                    )

                    if (existingOrder == null) {
                        viewModel.createOrder(entity, dep, depositMethod) { savedId ->
                            onOrderSaved(savedId)
                        }
                    } else {
                        viewModel.updateOrder(entity) {
                            onOrderSaved(existingOrder.id)
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_order_button")
            ) {
                Icon(Icons.Default.Checkroom, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (existingOrder == null) "Register Order" else "Update Order")
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showOrderDatePicker) {
        StitchProDatePickerDialog(
            initialTimestamp = orderDate,
            onDateSelected = { orderDate = it },
            onDismiss = { showOrderDatePicker = false }
        )
    }
    if (showDeliveryDatePicker) {
        StitchProDatePickerDialog(
            initialTimestamp = expectedDeliveryDate,
            onDateSelected = { expectedDeliveryDate = it },
            onDismiss = { showDeliveryDatePicker = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OrderDetailScreen(
    orderId: Long,
    currencySymbol: String,
    viewModel: StitchProViewModel,
    onBack: () -> Unit,
    onEditOrder: (Long) -> Unit,
    onOpenCustomer: (Long) -> Unit,
    onOpenReceipt: (Long) -> Unit
) {
    BackHandler(onBack = onBack)

    val order by viewModel.observeOrder(orderId).collectAsStateWithLifecycle(initialValue = null)
    val customers by viewModel.customers.collectAsStateWithLifecycle()
    val measurements by viewModel.measurements.collectAsStateWithLifecycle()
    val payments by viewModel.observeOrderPayments(orderId).collectAsStateWithLifecycle(initialValue = emptyList())

    var showPaymentDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showCancelConfirm by remember { mutableStateOf(false) }

    val current = order
    if (current == null) {
        Column(modifier = Modifier.fillMaxSize()) {
            StitchProTopBar(title = "Order Details", onBack = onBack)
            EmptyAtelierState(title = "Order Not Found", message = "This order record may have been removed.")
        }
        return
    }

    val customer = customers.firstOrNull { it.id == current.customerId }
    val measurementProfile = measurements.firstOrNull { it.id == current.measurementProfileId }
    val status = OrderStatus.fromName(current.status)
    val isOverdue = status != OrderStatus.DELIVERED &&
        status != OrderStatus.CANCELLED &&
        Formatters.daysFromToday(current.expectedDeliveryDate) < 0

    val fabricPhotos = remember(current.fabricPhotosJson) { Formatters.parseStringList(current.fabricPhotosJson) }
    val refPhotos = remember(current.referencePhotosJson) { Formatters.parseStringList(current.referencePhotosJson) }
    val samplePhotos = remember(current.samplePhotosJson) { Formatters.parseStringList(current.samplePhotosJson) }

    Column(modifier = Modifier.fillMaxSize()) {
        StitchProTopBar(
            title = current.orderNumber,
            subtitle = current.clothingCategory,
            onBack = onBack,
            actions = {
                IconButton(onClick = { onEditOrder(current.id) }) {
                    Icon(Icons.Default.Edit, contentDescription = "Edit order")
                }
                IconButton(onClick = { showDeleteConfirm = true }) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete order")
                }
            }
        )

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                AtelierCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = customer?.fullName ?: "Customer",
                                style = MaterialTheme.typography.headlineSmall
                            )
                            Text(
                                text = customer?.phoneNumber ?: "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        OrderStatusBadge(status = status, isOverdue = isOverdue)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(current.designDescription, style = MaterialTheme.typography.bodyLarge)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Fabric: ${current.fabricType} (${current.fabricColor}) • ${current.outfitCount} outfit(s) • ${if (current.customerSuppliedFabric) "Customer fabric" else "Studio supplied"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (!current.additionalMaterials.isNullOrBlank()) {
                        Text(
                            text = "Materials: ${current.additionalMaterials}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (!current.specialInstructions.isNullOrBlank()) {
                        Text(
                            text = "Instructions: ${current.specialInstructions}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Ordered: ${Formatters.formatDate(current.orderDate)}",
                            style = MaterialTheme.typography.labelSmall
                        )
                        Text(
                            text = "Expected: ${Formatters.formatDate(current.expectedDeliveryDate)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isOverdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary
                        )
                    }
                    if (customer != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(onClick = { onOpenCustomer(customer.id) }) {
                            Text("View Customer Profile")
                        }
                    }
                }
            }

            if (measurementProfile != null) {
                item {
                    val u = MeasurementUnit.fromCode(measurementProfile.unit).shortLabel
                    AtelierCard {
                        Text(
                            text = "LINKED MEASUREMENTS • ${measurementProfile.profileName}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOfNotNull(
                                measurementProfile.shoulder?.let { "Shoulder ${Formatters.formatNumber(it)}$u" },
                                measurementProfile.bustChest?.let { "Bust/Chest ${Formatters.formatNumber(it)}$u" },
                                measurementProfile.waist?.let { "Waist ${Formatters.formatNumber(it)}$u" },
                                measurementProfile.hip?.let { "Hip ${Formatters.formatNumber(it)}$u" },
                                measurementProfile.sleeveLength?.let { "Sleeve ${Formatters.formatNumber(it)}$u" },
                                measurementProfile.trouserLength?.let { "Trouser ${Formatters.formatNumber(it)}$u" },
                                measurementProfile.fullGownLength?.let { "Gown ${Formatters.formatNumber(it)}$u" }
                            ).forEach { chip ->
                                FilterChip(
                                    selected = true,
                                    onClick = {},
                                    label = { Text(chip, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                    }
                }
            }

            // Progress Tracker Card
            item {
                AtelierCard {
                    Text(
                        text = "PRODUCTION PROGRESS TRACKER",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OrderProgressTracker(
                        currentStatus = status,
                        onSelectStage = { chosen ->
                            viewModel.updateOrderStatus(current.id, chosen)
                        }
                    )
                    if (status != OrderStatus.DELIVERED && status != OrderStatus.CANCELLED) {
                        Spacer(modifier = Modifier.height(12.dp))
                        val nextStage = OrderStatus.workflowSteps.firstOrNull { it.stepIndex == status.stepIndex + 1 }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (nextStage != null) {
                                Button(
                                    onClick = { viewModel.updateOrderStatus(current.id, nextStage) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("advance_order_stage_btn")
                                ) {
                                    Text("Next: ${nextStage.label}", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Icon(Icons.Default.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                            }
                            if (status != OrderStatus.READY_FOR_COLLECTION) {
                                FilledTonalButton(
                                    onClick = { viewModel.updateOrderStatus(current.id, OrderStatus.DELIVERED) },
                                    modifier = Modifier.testTag("mark_delivered_btn")
                                ) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Deliver")
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedButton(
                            onClick = { showCancelConfirm = true },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Cancel, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Cancel Order")
                        }
                    }
                }
            }

            // Financial Card
            item {
                AtelierCard {
                    Text(
                        text = "FINANCIAL SUMMARY",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    FinanceRow("Total Sewing Charge", Formatters.formatCurrency(current.sewingCharge, currencySymbol))
                    FinanceRow(
                        "Total Paid",
                        Formatters.formatCurrency(current.depositPaid, currencySymbol),
                        valueColor = StitchProTheme.semanticColors.success
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    FinanceRow(
                        "Outstanding Balance",
                        Formatters.formatCurrency(current.outstandingBalance, currencySymbol),
                        valueColor = if (current.outstandingBalance > 0) MaterialTheme.colorScheme.error else StitchProTheme.semanticColors.success,
                        bold = true
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = { showPaymentDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("order_record_payment_btn")
                    ) {
                        Icon(Icons.Default.Payments, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            if (current.outstandingBalance > 0) "Record Payment" else "Record Adjustment Payment"
                        )
                    }
                }
            }

            if (payments.isNotEmpty()) {
                item {
                    Text(
                        text = "Payment History (${payments.size})",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                items(payments, key = { "op_${it.id}" }) { payment ->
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
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = Formatters.formatCurrency(payment.amount, currencySymbol),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = StitchProTheme.semanticColors.success
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(
                                    Icons.Default.Receipt,
                                    contentDescription = "View receipt",
                                    tint = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                    }
                }
            }

            if (fabricPhotos.isNotEmpty() || refPhotos.isNotEmpty() || samplePhotos.isNotEmpty()) {
                item {
                    AtelierCard {
                        if (fabricPhotos.isNotEmpty()) {
                            PhotoStripEditor(
                                title = "Customer Fabric Photos",
                                photoPaths = fabricPhotos,
                                onAddPhoto = { null },
                                onPathsChanged = {},
                                editable = false
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                        }
                        if (refPhotos.isNotEmpty()) {
                            PhotoStripEditor(
                                title = "Design Reference Photos",
                                photoPaths = refPhotos,
                                onAddPhoto = { null },
                                onPathsChanged = {},
                                editable = false
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                        }
                        if (samplePhotos.isNotEmpty()) {
                            PhotoStripEditor(
                                title = "Sample Outfit Photos",
                                photoPaths = samplePhotos,
                                onAddPhoto = { null },
                                onPathsChanged = {},
                                editable = false
                            )
                        }
                    }
                }
            }
        }
    }

    if (showPaymentDialog) {
        RecordPaymentDialog(
            orders = listOf(OrderWithCustomer(current, customer)),
            initialOrderId = current.id,
            currencySymbol = currencySymbol,
            viewModel = viewModel,
            onDismiss = { showPaymentDialog = false },
            onRecorded = { paymentId ->
                showPaymentDialog = false
                onOpenReceipt(paymentId)
            }
        )
    }

    if (showDeleteConfirm) {
        StitchProConfirmDialog(
            title = "Delete Order?",
            message = "Delete ${current.orderNumber} and its payment receipts? This cannot be undone.",
            confirmLabel = "Delete",
            isDestructive = true,
            onConfirm = {
                showDeleteConfirm = false
                viewModel.deleteOrder(current, onDeleted = onBack)
            },
            onDismiss = { showDeleteConfirm = false }
        )
    }

    if (showCancelConfirm) {
        StitchProConfirmDialog(
            title = "Cancel Order?",
            message = "Mark ${current.orderNumber} as Cancelled?",
            confirmLabel = "Cancel Order",
            isDestructive = true,
            onConfirm = {
                showCancelConfirm = false
                viewModel.updateOrderStatus(current.id, OrderStatus.CANCELLED)
            },
            onDismiss = { showCancelConfirm = false }
        )
    }
}

@Composable
private fun FinanceRow(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface,
    bold: Boolean = false
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = if (bold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyLarge,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold,
            color = valueColor
        )
    }
}
