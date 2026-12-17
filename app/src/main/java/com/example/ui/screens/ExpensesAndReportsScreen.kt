package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.ExpenseEntity
import com.example.domain.model.ExpenseCategory
import com.example.ui.BusinessReportSummary
import com.example.ui.StitchProViewModel
import com.example.ui.components.AtelierCard
import com.example.ui.components.EmptyAtelierState
import com.example.ui.components.MetricCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StitchProConfirmDialog
import com.example.ui.components.StitchProDatePickerDialog
import com.example.ui.components.StitchProTopBar
import com.example.ui.theme.StitchProTheme
import com.example.util.Formatters

@Composable
fun ExpensesScreen(
    expenses: List<ExpenseEntity>,
    reports: BusinessReportSummary,
    currencySymbol: String,
    showAddInitially: Boolean = false,
    onConsumeAddFlag: () -> Unit = {},
    viewModel: StitchProViewModel,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    var selectedCategory by remember { mutableStateOf("All") }
    var showExpenseDialog by remember { mutableStateOf(showAddInitially) }
    var editingExpense by remember { mutableStateOf<ExpenseEntity?>(null) }
    var deletingExpense by remember { mutableStateOf<ExpenseEntity?>(null) }

    if (showAddInitially && !showExpenseDialog) {
        showExpenseDialog = true
        onConsumeAddFlag()
    } else if (showAddInitially) {
        onConsumeAddFlag()
    }

    val filtered = remember(expenses, selectedCategory) {
        if (selectedCategory == "All") expenses
        else expenses.filter { it.category == selectedCategory }
    }

    val sem = StitchProTheme.semanticColors

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingExpense = null
                    showExpenseDialog = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("fab_add_expense")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add expense")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            StitchProTopBar(
                title = "Business Expenses",
                subtitle = "${expenses.size} recorded entries",
                onBack = onBack
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricCard(
                    label = "Total Expenses",
                    value = Formatters.formatCurrency(reports.totalExpenses, currencySymbol),
                    icon = Icons.Default.ReceiptLong,
                    accentColor = MaterialTheme.colorScheme.error,
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    label = "Est. Profit",
                    value = Formatters.formatCurrency(reports.estimatedProfit, currencySymbol),
                    icon = Icons.Default.TrendingUp,
                    accentColor = if (reports.estimatedProfit >= 0) sem.success else MaterialTheme.colorScheme.error,
                    modifier = Modifier.weight(1f)
                )
            }

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = selectedCategory == "All",
                        onClick = { selectedCategory = "All" },
                        label = { Text("All") }
                    )
                }
                items(ExpenseCategory.allLabels()) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat) }
                    )
                }
            }

            if (filtered.isEmpty()) {
                EmptyAtelierState(
                    title = "No Expenses Recorded",
                    message = "Log fabric purchases, threads, electricity, transport, rent, and staff payments to compute estimated profit.",
                    actionLabel = "Add Expense",
                    onAction = {
                        editingExpense = null
                        showExpenseDialog = true
                    }
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filtered, key = { it.id }) { exp ->
                        AtelierCard(contentPadding = PaddingValues(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = exp.category,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                    Text(
                                        text = exp.description,
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = Formatters.formatDate(exp.expenseDate),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = Formatters.formatCurrency(exp.amount, currencySymbol),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                    Row {
                                        IconButton(onClick = {
                                            editingExpense = exp
                                            showExpenseDialog = true
                                        }) {
                                            Icon(Icons.Default.Edit, contentDescription = "Edit expense")
                                        }
                                        IconButton(onClick = { deletingExpense = exp }) {
                                            Icon(Icons.Default.Delete, contentDescription = "Delete expense")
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

    if (showExpenseDialog) {
        ExpenseFormDialog(
            initial = editingExpense,
            currencySymbol = currencySymbol,
            onSave = { expense ->
                viewModel.saveExpense(expense)
                showExpenseDialog = false
            },
            onDismiss = { showExpenseDialog = false }
        )
    }

    deletingExpense?.let { exp ->
        StitchProConfirmDialog(
            title = "Delete Expense?",
            message = "Remove '${exp.description}' (${Formatters.formatCurrency(exp.amount, currencySymbol)})?",
            confirmLabel = "Delete",
            isDestructive = true,
            onConfirm = {
                viewModel.deleteExpense(exp)
                deletingExpense = null
            },
            onDismiss = { deletingExpense = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpenseFormDialog(
    initial: ExpenseEntity?,
    currencySymbol: String,
    onSave: (ExpenseEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var category by remember { mutableStateOf(initial?.category ?: ExpenseCategory.FABRIC_PURCHASES.label) }
    var catExpanded by remember { mutableStateOf(false) }
    var amount by remember { mutableStateOf(initial?.amount?.let { Formatters.formatNumber(it) } ?: "") }
    var description by remember { mutableStateOf(initial?.description ?: "") }
    var expenseDate by remember { mutableLongStateOf(initial?.expenseDate ?: System.currentTimeMillis()) }
    var showDatePicker by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Record Expense" else "Edit Expense") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ExposedDropdownMenuBox(
                    expanded = catExpanded,
                    onExpandedChange = { catExpanded = it }
                ) {
                    OutlinedTextField(
                        value = category,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Category") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = catExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = catExpanded,
                        onDismissRequest = { catExpanded = false }
                    ) {
                        ExpenseCategory.allLabels().forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(cat) },
                                onClick = {
                                    category = cat
                                    catExpanded = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it; errorMsg = null },
                    label = { Text("Amount ($currencySymbol) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("expense_amount_input")
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it; errorMsg = null },
                    label = { Text("Description *") },
                    minLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("expense_desc_input")
                )

                OutlinedButton(
                    onClick = { showDatePicker = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Date: ${Formatters.formatDate(expenseDate)}")
                }

                if (errorMsg != null) {
                    Text(errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amount.toDoubleOrNull()
                    if (amt == null || amt <= 0.0) {
                        errorMsg = "Enter a valid expense amount."
                        return@Button
                    }
                    if (description.isBlank()) {
                        errorMsg = "Enter a short description."
                        return@Button
                    }
                    onSave(
                        (initial ?: ExpenseEntity(
                            category = category,
                            amount = amt,
                            expenseDate = expenseDate,
                            description = description.trim()
                        )).copy(
                            category = category,
                            amount = amt,
                            expenseDate = expenseDate,
                            description = description.trim()
                        )
                    )
                },
                modifier = Modifier.testTag("save_expense_button")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )

    if (showDatePicker) {
        StitchProDatePickerDialog(
            initialTimestamp = expenseDate,
            onDateSelected = { expenseDate = it },
            onDismiss = { showDatePicker = false }
        )
    }
}

@Composable
fun ReportsScreen(
    reports: BusinessReportSummary,
    currencySymbol: String,
    onBack: () -> Unit,
    onOpenCustomer: (Long) -> Unit
) {
    BackHandler(onBack = onBack)

    val sem = StitchProTheme.semanticColors

    Column(modifier = Modifier.fillMaxSize()) {
        StitchProTopBar(
            title = "Business Reports",
            subtitle = "Calculated from local studio records",
            onBack = onBack
        )

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                SectionHeader(title = "Revenue Breakdown")
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricCard(
                        label = "Daily Revenue",
                        value = Formatters.formatCurrency(reports.dailyRevenue, currencySymbol),
                        icon = Icons.Default.AccountBalanceWallet,
                        accentColor = sem.success,
                        modifier = Modifier.weight(1f)
                    )
                    MetricCard(
                        label = "Weekly Revenue",
                        value = Formatters.formatCurrency(reports.weeklyRevenue, currencySymbol),
                        icon = Icons.Default.TrendingUp,
                        accentColor = sem.goldAccent,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricCard(
                        label = "Monthly Revenue",
                        value = Formatters.formatCurrency(reports.monthlyRevenue, currencySymbol),
                        icon = Icons.Default.AccountBalanceWallet,
                        accentColor = sem.success,
                        modifier = Modifier.weight(1f)
                    )
                    MetricCard(
                        label = "Completed Orders",
                        value = "${reports.completedOrders}",
                        icon = Icons.Default.CheckCircle,
                        accentColor = sem.success,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Revenue vs Expenses Visual Bar Chart
            item {
                val successColor = sem.success
                val errorColor = MaterialTheme.colorScheme.error
                val goldColor = sem.goldAccent
                val trackColor = MaterialTheme.colorScheme.surfaceVariant
                val maxVal = maxOf(reports.totalRevenue, reports.totalExpenses, reports.totalOutstanding, 1.0)

                AtelierCard {
                    Text(
                        text = "FINANCIAL HEALTH OVERVIEW",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(92.dp)
                    ) {
                        val barHeight = 20.dp.toPx()
                        val gap = 14.dp.toPx()
                        val entries = listOf(
                            reports.totalRevenue to successColor,
                            reports.totalExpenses to errorColor,
                            reports.totalOutstanding to goldColor
                        )
                        entries.forEachIndexed { idx, (value, color) ->
                            val y = idx * (barHeight + gap)
                            drawRoundRect(
                                color = trackColor,
                                topLeft = Offset(0f, y),
                                size = Size(size.width, barHeight),
                                cornerRadius = CornerRadius(barHeight / 2, barHeight / 2)
                            )
                            val w = ((value / maxVal).toFloat() * size.width).coerceIn(0f, size.width)
                            if (w > 0f) {
                                drawRoundRect(
                                    color = color,
                                    topLeft = Offset(0f, y),
                                    size = Size(w, barHeight),
                                    cornerRadius = CornerRadius(barHeight / 2, barHeight / 2)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    ReportLegendRow("Total Collected Revenue", Formatters.formatCurrency(reports.totalRevenue, currencySymbol), sem.success)
                    ReportLegendRow("Total Business Expenses", Formatters.formatCurrency(reports.totalExpenses, currencySymbol), MaterialTheme.colorScheme.error)
                    ReportLegendRow("Outstanding Customer Payments", Formatters.formatCurrency(reports.totalOutstanding, currencySymbol), sem.goldAccent)
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    ReportLegendRow(
                        "Estimated Net Profit",
                        Formatters.formatCurrency(reports.estimatedProfit, currencySymbol),
                        if (reports.estimatedProfit >= 0) sem.success else MaterialTheme.colorScheme.error,
                        bold = true
                    )
                }
            }

            // Best-Selling Clothing Categories
            item {
                AtelierCard {
                    Text(
                        text = "BEST-SELLING CLOTHING CATEGORIES",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    if (reports.topCategories.isEmpty()) {
                        Text(
                            text = "No order data recorded yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        val maxCatValue = reports.topCategories.maxOf { it.totalValue }.coerceAtLeast(1.0)
                        reports.topCategories.forEach { cat ->
                            Column(modifier = Modifier.padding(vertical = 6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${cat.category} (${cat.orderCount})",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = Formatters.formatCurrency(cat.totalValue, currencySymbol),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                LinearProgressIndicator(
                                    progress = { (cat.totalValue / maxCatValue).toFloat().coerceIn(0f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp),
                                    color = sem.goldAccent,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Customer Order History Summary
            item {
                SectionHeader(title = "Customer Order History")
            }
            if (reports.customerSummaries.isEmpty()) {
                item {
                    AtelierCard {
                        Text(
                            text = "No customer order history yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(reports.customerSummaries, key = { it.customer.id }) { summary ->
                    AtelierCard(
                        onClick = { onOpenCustomer(summary.customer.id) },
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(summary.customer.fullName, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "${summary.orderCount} order(s) • Paid ${Formatters.formatCurrency(summary.totalPaid, currencySymbol)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = Formatters.formatCurrency(summary.totalCharged, currencySymbol),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReportLegendRow(
    label: String,
    value: String,
    color: androidx.compose.ui.graphics.Color,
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
            style = if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium
        )
        Text(
            text = value,
            style = if (bold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = color
        )
    }
}
