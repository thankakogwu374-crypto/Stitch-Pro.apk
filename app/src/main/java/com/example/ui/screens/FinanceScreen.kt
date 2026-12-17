package com.example.ui.screens

import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.PaymentEntity
import com.example.data.preferences.BusinessPreferences
import com.example.data.repository.PaymentResult
import com.example.domain.model.OrderStatus
import com.example.domain.model.PaymentMethod
import com.example.ui.BusinessReportSummary
import com.example.ui.OrderWithCustomer
import com.example.ui.PaymentWithDetails
import com.example.ui.StitchProViewModel
import com.example.ui.components.AtelierCard
import com.example.ui.components.EmptyAtelierState
import com.example.ui.components.MetricCard
import com.example.ui.components.StitchProConfirmDialog
import com.example.ui.components.StitchProDatePickerDialog
import com.example.ui.components.StitchProTopBar
import com.example.ui.theme.StitchProTheme
import com.example.util.Formatters
import com.example.util.ReceiptData
import com.example.util.ReceiptPdfGenerator
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun FinanceScreen(
    payments: List<PaymentWithDetails>,
    orders: List<OrderWithCustomer>,
    reports: BusinessReportSummary,
    currencySymbol: String,
    showRecordDialogInitially: Boolean = false,
    onConsumeRecordFlag: () -> Unit = {},
    viewModel: StitchProViewModel,
    onOpenReceipt: (Long) -> Unit,
    onOpenOrder: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var showPaymentDialog by remember { mutableStateOf(showRecordDialogInitially) }
    var selectedOrderIdForPayment by remember { mutableStateOf<Long?>(null) }
    var deletingPayment by remember { mutableStateOf<PaymentEntity?>(null) }

    if (showRecordDialogInitially && !showPaymentDialog) {
        showPaymentDialog = true
        onConsumeRecordFlag()
    } else if (showRecordDialogInitially) {
        onConsumeRecordFlag()
    }

    val pendingOrders = remember(orders) {
        orders.filter {
            OrderStatus.fromName(it.order.status) != OrderStatus.CANCELLED &&
                it.order.outstandingBalance > 0.0
        }
    }

    val sem = StitchProTheme.semanticColors

    Scaffold(
        modifier = modifier.fillMaxSize(),
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    selectedOrderIdForPayment = null
                    showPaymentDialog = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("fab_record_payment")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Record payment")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            StitchProTopBar(
                title = "Payments & Finance",
                subtitle = "Revenue, balances & official receipts"
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricCard(
                    label = "Total Revenue",
                    value = Formatters.formatCurrency(reports.totalRevenue, currencySymbol),
                    icon = Icons.Default.AccountBalanceWallet,
                    accentColor = sem.success,
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    label = "Outstanding",
                    value = Formatters.formatCurrency(reports.totalOutstanding, currencySymbol),
                    icon = Icons.Default.Payments,
                    accentColor = if (reports.totalOutstanding > 0) MaterialTheme.colorScheme.error else sem.success,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Payments (${payments.size})") }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Balances (${pendingOrders.size})") }
                )
            }

            when (selectedTab) {
                0 -> {
                    if (payments.isEmpty()) {
                        EmptyAtelierState(
                            title = "No Payments Recorded",
                            message = "Record deposits, part payments, and final balances to generate official PDF receipts.",
                            actionLabel = if (orders.isNotEmpty()) "Record Payment" else null,
                            onAction = if (orders.isNotEmpty()) {
                                {
                                    selectedOrderIdForPayment = null
                                    showPaymentDialog = true
                                }
                            } else null
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = 12.dp,
                                bottom = 88.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(payments, key = { it.payment.id }) { item ->
                                AtelierCard(
                                    onClick = { onOpenReceipt(item.payment.id) },
                                    contentPadding = PaddingValues(14.dp),
                                    modifier = Modifier.testTag("payment_card_${item.payment.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${item.payment.receiptNumber} • ${item.order?.orderNumber ?: "Order"}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.secondary
                                            )
                                            Text(
                                                text = item.customer?.fullName ?: "Customer",
                                                style = MaterialTheme.typography.titleMedium
                                            )
                                            Text(
                                                text = "${item.payment.paymentType} • ${item.payment.paymentMethod} • ${Formatters.formatDate(item.payment.paymentDate)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                text = Formatters.formatCurrency(item.payment.amount, currencySymbol),
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = sem.success
                                            )
                                            Row {
                                                IconButton(onClick = { onOpenReceipt(item.payment.id) }) {
                                                    Icon(Icons.Default.Receipt, contentDescription = "View receipt")
                                                }
                                                IconButton(onClick = { deletingPayment = item.payment }) {
                                                    Icon(Icons.Default.Delete, contentDescription = "Delete payment")
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    if (pendingOrders.isEmpty()) {
                        EmptyAtelierState(
                            title = "All Balances Settled",
                            message = "Every active order is fully paid."
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = 12.dp,
                                bottom = 88.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(pendingOrders, key = { it.order.id }) { item ->
                                AtelierCard(
                                    onClick = { onOpenOrder(item.order.id) },
                                    contentPadding = PaddingValues(14.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = item.order.orderNumber,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.secondary
                                            )
                                            Text(
                                                text = item.customer?.fullName ?: "Customer",
                                                style = MaterialTheme.typography.titleMedium
                                            )
                                            Text(
                                                text = "Charge: ${Formatters.formatCurrency(item.order.sewingCharge, currencySymbol)} • Paid: ${Formatters.formatCurrency(item.order.depositPaid, currencySymbol)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                text = Formatters.formatCurrency(item.order.outstandingBalance, currencySymbol),
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.error
                                            )
                                            Spacer(modifier = Modifier.height(6.dp))
                                            FilledTonalButton(
                                                onClick = {
                                                    selectedOrderIdForPayment = item.order.id
                                                    showPaymentDialog = true
                                                },
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                                            ) {
                                                Text("Pay", style = MaterialTheme.typography.labelSmall)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPaymentDialog) {
        RecordPaymentDialog(
            orders = orders.filter { OrderStatus.fromName(it.order.status) != OrderStatus.CANCELLED },
            initialOrderId = selectedOrderIdForPayment,
            currencySymbol = currencySymbol,
            viewModel = viewModel,
            onDismiss = { showPaymentDialog = false },
            onRecorded = { paymentId ->
                showPaymentDialog = false
                onOpenReceipt(paymentId)
            }
        )
    }

    deletingPayment?.let { p ->
        StitchProConfirmDialog(
            title = "Remove Payment?",
            message = "Delete ${p.receiptNumber} (${Formatters.formatCurrency(p.amount, currencySymbol)})? The order's outstanding balance will be recalculated.",
            confirmLabel = "Delete",
            isDestructive = true,
            onConfirm = {
                viewModel.deletePayment(p)
                deletingPayment = null
            },
            onDismiss = { deletingPayment = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordPaymentDialog(
    orders: List<OrderWithCustomer>,
    initialOrderId: Long?,
    currencySymbol: String,
    viewModel: StitchProViewModel,
    onDismiss: () -> Unit,
    onRecorded: (Long) -> Unit
) {
    val defaultOrder = orders.firstOrNull { it.order.id == initialOrderId }
        ?: orders.firstOrNull { it.order.outstandingBalance > 0 }
        ?: orders.firstOrNull()

    var selectedOrderId by remember { mutableLongStateOf(defaultOrder?.order?.id ?: 0L) }
    var orderExpanded by remember { mutableStateOf(false) }

    val selectedOrder = orders.firstOrNull { it.order.id == selectedOrderId }
    var amountText by remember(selectedOrderId) {
        mutableStateOf(
            selectedOrder?.order?.outstandingBalance?.takeIf { it > 0 }?.let {
                Formatters.formatNumber(it)
            } ?: ""
        )
    }
    var method by remember { mutableStateOf(PaymentMethod.CASH.label) }
    var methodExpanded by remember { mutableStateOf(false) }
    var notes by remember { mutableStateOf("") }
    var paymentDate by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var showDatePicker by remember { mutableStateOf(false) }
    var isAuthorizedAdjustment by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Record Payment", style = MaterialTheme.typography.headlineSmall) },
        text = {
            if (orders.isEmpty()) {
                Text("No active orders available to record a payment against.")
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ExposedDropdownMenuBox(
                        expanded = orderExpanded,
                        onExpandedChange = { orderExpanded = it }
                    ) {
                        OutlinedTextField(
                            value = selectedOrder?.let {
                                "${it.order.orderNumber} • ${it.customer?.fullName ?: "Customer"}"
                            } ?: "Select Order",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Order *") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = orderExpanded) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        )
                        ExposedDropdownMenu(
                            expanded = orderExpanded,
                            onDismissRequest = { orderExpanded = false }
                        ) {
                            orders.forEach { item ->
                                DropdownMenuItem(
                                    text = {
                                        Text("${item.order.orderNumber} • ${item.customer?.fullName ?: ""} (Bal: ${Formatters.formatCurrency(item.order.outstandingBalance, currencySymbol)})")
                                    },
                                    onClick = {
                                        selectedOrderId = item.order.id
                                        orderExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    selectedOrder?.let {
                        Text(
                            text = "Outstanding Balance: ${Formatters.formatCurrency(it.order.outstandingBalance, currencySymbol)}",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (it.order.outstandingBalance > 0) MaterialTheme.colorScheme.error else StitchProTheme.semanticColors.success
                        )
                    }

                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it; errorMsg = null },
                        label = { Text("Amount ($currencySymbol) *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("payment_amount_input")
                    )

                    ExposedDropdownMenuBox(
                        expanded = methodExpanded,
                        onExpandedChange = { methodExpanded = it }
                    ) {
                        OutlinedTextField(
                            value = method,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Payment Method") },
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
                                        method = m
                                        methodExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = { showDatePicker = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Payment Date: ${Formatters.formatDate(paymentDate)}")
                    }

                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Notes (Optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = isAuthorizedAdjustment,
                            onCheckedChange = { isAuthorizedAdjustment = it }
                        )
                        Text(
                            text = "Authorised adjustment (allow exceeding balance)",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }

                    if (errorMsg != null) {
                        Text(
                            text = errorMsg!!,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        },
        confirmButton = {
            if (orders.isNotEmpty()) {
                Button(
                    onClick = {
                        val amt = amountText.toDoubleOrNull()
                        if (amt == null || amt <= 0.0) {
                            errorMsg = "Enter a valid payment amount greater than zero."
                            return@Button
                        }
                        val outstanding = selectedOrder?.order?.outstandingBalance ?: 0.0
                        if (amt > outstanding + 0.001 && !isAuthorizedAdjustment) {
                            errorMsg = "Amount exceeds outstanding balance (${Formatters.formatCurrency(outstanding, currencySymbol)})."
                            return@Button
                        }
                        viewModel.recordPayment(
                            orderId = selectedOrderId,
                            amount = amt,
                            method = method,
                            notes = notes,
                            paymentDate = paymentDate,
                            isAuthorizedAdjustment = isAuthorizedAdjustment
                        ) { res ->
                            when (res) {
                                is PaymentResult.Success -> onRecorded(res.payment.id)
                                is PaymentResult.Error -> errorMsg = res.message
                            }
                        }
                    },
                    modifier = Modifier.testTag("confirm_payment_button")
                ) {
                    Text("Save Payment")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )

    if (showDatePicker) {
        StitchProDatePickerDialog(
            initialTimestamp = paymentDate,
            onDateSelected = { paymentDate = it },
            onDismiss = { showDatePicker = false }
        )
    }
}

@Composable
fun ReceiptPreviewScreen(
    paymentId: Long,
    payments: List<PaymentWithDetails>,
    business: BusinessPreferences,
    viewModel: StitchProViewModel,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val item = payments.firstOrNull { it.payment.id == paymentId }
    val payment = item?.payment
    val order = item?.order
    val customer = item?.customer

    if (payment == null || order == null || customer == null) {
        Column(modifier = Modifier.fillMaxSize()) {
            StitchProTopBar(title = "Receipt", onBack = onBack)
            EmptyAtelierState(title = "Receipt Unavailable", message = "Associated order or payment was not found.")
        }
        return
    }

    val receiptData = remember(payment, order, customer, business) {
        ReceiptData(payment = payment, order = order, customer = customer, business = business)
    }

    val savePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    ReceiptPdfGenerator.writePdfToUri(context, uri, receiptData)
                }.onSuccess {
                    viewModel.emitMessage("Receipt PDF saved successfully.")
                }.onFailure {
                    viewModel.emitMessage("Failed to save PDF: ${it.message}")
                }
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        StitchProTopBar(
            title = "Official Receipt",
            subtitle = payment.receiptNumber,
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Styled Atelier Receipt Card
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("receipt_card")
            ) {
                Column {
                    // Charcoal & Gold Header
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF1C1B1A))
                            .padding(20.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                if (business.businessLogoPath.isNotBlank() && File(business.businessLogoPath).exists()) {
                                    val bmp = remember(business.businessLogoPath) {
                                        BitmapFactory.decodeFile(business.businessLogoPath)
                                    }
                                    bmp?.let {
                                        Image(
                                            bitmap = it.asImageBitmap(),
                                            contentDescription = "Business logo",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                    }
                                }
                                Column {
                                    Text(
                                        text = business.businessName,
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = Color(0xFFFAF6F0)
                                    )
                                    if (business.businessPhone.isNotBlank()) {
                                        Text(
                                            text = business.businessPhone,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color(0xFFD4B06A)
                                        )
                                    }
                                    if (business.businessAddress.isNotBlank()) {
                                        Text(
                                            text = business.businessAddress,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color(0xFFBEB5A8)
                                        )
                                    }
                                }
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "RECEIPT",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color(0xFFD4B06A)
                                )
                                Text(
                                    text = payment.receiptNumber,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color(0xFFFAF6F0)
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("BILLED TO", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                                Text(customer.fullName, style = MaterialTheme.typography.titleMedium)
                                Text(customer.phoneNumber, style = MaterialTheme.typography.bodySmall)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("ORDER", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                                Text(order.orderNumber, style = MaterialTheme.typography.titleSmall)
                                Text(Formatters.formatDate(payment.paymentDate), style = MaterialTheme.typography.bodySmall)
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        Text("DESCRIPTION", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                        Text(
                            text = "${order.clothingCategory} (${order.outfitCount}x) • ${order.fabricType} (${order.fabricColor})",
                            style = MaterialTheme.typography.titleSmall
                        )
                        if (order.designDescription.isNotBlank()) {
                            Text(order.designDescription, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        ReceiptLine("Payment Type", payment.paymentType)
                        ReceiptLine("Payment Method", payment.paymentMethod)
                        ReceiptLine(
                            "Total Sewing Charge",
                            Formatters.formatCurrency(order.sewingCharge, business.currencySymbol)
                        )
                        ReceiptLine(
                            "Amount Paid (This Receipt)",
                            Formatters.formatCurrency(payment.amount, business.currencySymbol),
                            highlight = StitchProTheme.semanticColors.success
                        )
                        ReceiptLine(
                            "Total Paid to Date",
                            Formatters.formatCurrency(order.depositPaid, business.currencySymbol)
                        )

                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "OUTSTANDING BALANCE",
                                    style = MaterialTheme.typography.labelLarge
                                )
                                Text(
                                    text = Formatters.formatCurrency(order.outstandingBalance, business.currencySymbol),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (order.outstandingBalance > 0) MaterialTheme.colorScheme.error else StitchProTheme.semanticColors.success
                                )
                            }
                        }
                    }
                }
            }

            // Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        savePdfLauncher.launch("Receipt_${payment.receiptNumber}.pdf")
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("save_receipt_pdf_btn")
                ) {
                    Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Save PDF")
                }
                FilledTonalButton(
                    onClick = {
                        ReceiptPdfGenerator.printReceipt(context, receiptData)
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Print")
                }
            }

            OutlinedButton(
                onClick = {
                    scope.launch {
                        runCatching {
                            val pdfFile = ReceiptPdfGenerator.generatePdfToFile(context, receiptData)
                            ReceiptPdfGenerator.shareReceiptPdf(context, pdfFile, receiptData)
                        }.onFailure {
                            viewModel.emitMessage("Unable to share receipt: ${it.message}")
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("share_receipt_btn")
            ) {
                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Share Receipt PDF")
            }
        }
    }
}

@Composable
private fun ReceiptLine(
    label: String,
    value: String,
    highlight: Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.SemiBold,
            color = highlight
        )
    }
}
