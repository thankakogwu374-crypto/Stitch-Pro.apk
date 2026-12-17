package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.InventoryItemEntity
import com.example.data.local.entity.InventoryLogEntity
import com.example.domain.model.InventoryCategory
import com.example.ui.StitchProViewModel
import com.example.ui.components.AtelierCard
import com.example.ui.components.AtelierSearchBar
import com.example.ui.components.EmptyAtelierState
import com.example.ui.components.StitchProConfirmDialog
import com.example.ui.components.StitchProTopBar
import com.example.ui.theme.StitchProTheme
import com.example.util.Formatters

@Composable
fun InventoryScreen(
    items: List<InventoryItemEntity>,
    logs: List<InventoryLogEntity>,
    currencySymbol: String,
    viewModel: StitchProViewModel,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    var selectedTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    var showLowStockOnly by remember { mutableStateOf(false) }

    var showItemDialog by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<InventoryItemEntity?>(null) }
    var adjustingItem by remember { mutableStateOf<Pair<InventoryItemEntity, Boolean>?>(null) } // item, isRestock
    var deletingItem by remember { mutableStateOf<InventoryItemEntity?>(null) }

    val lowStockCount = remember(items) { items.count { it.quantity <= it.lowStockThreshold } }
    val itemMap = remember(items) { items.associateBy { it.id } }

    val filteredItems = remember(items, searchQuery, selectedCategory, showLowStockOnly) {
        val q = searchQuery.trim().lowercase()
        items.filter { item ->
            val matchesCat = selectedCategory == "All" || item.category == selectedCategory
            val matchesLow = !showLowStockOnly || item.quantity <= item.lowStockThreshold
            val matchesQuery = q.isEmpty() || item.name.lowercase().contains(q)
            matchesCat && matchesLow && matchesQuery
        }
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingItem = null
                    showItemDialog = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("fab_add_inventory")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add inventory item")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            StitchProTopBar(
                title = "Inventory",
                subtitle = "${items.size} materials • $lowStockCount low stock",
                onBack = onBack
            )

            if (lowStockCount > 0) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Warning,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "$lowStockCount item(s) at or below low-stock threshold",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.surface
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Stock (${items.size})") }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("History (${logs.size})") }
                )
            }

            when (selectedTab) {
                0 -> {
                    Spacer(modifier = Modifier.height(10.dp))
                    AtelierSearchBar(
                        query = searchQuery,
                        onQueryChange = { searchQuery = it },
                        placeholder = "Search fabrics, threads, zips...",
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item {
                            FilterChip(
                                selected = showLowStockOnly,
                                onClick = { showLowStockOnly = !showLowStockOnly },
                                label = { Text("Low Stock ($lowStockCount)") }
                            )
                        }
                        item {
                            FilterChip(
                                selected = selectedCategory == "All",
                                onClick = { selectedCategory = "All" },
                                label = { Text("All") }
                            )
                        }
                        items(InventoryCategory.allLabels()) { cat ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = cat },
                                label = { Text(cat) }
                            )
                        }
                    }

                    if (filteredItems.isEmpty()) {
                        EmptyAtelierState(
                            title = "No Materials Found",
                            message = "Add fabrics, threads, buttons, zips, needles, linings, and interfacing to monitor your atelier stock.",
                            actionLabel = "Add Material",
                            onAction = {
                                editingItem = null
                                showItemDialog = true
                            }
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(filteredItems, key = { it.id }) { item ->
                                val isLow = item.quantity <= item.lowStockThreshold
                                AtelierCard(contentPadding = PaddingValues(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = item.category,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.secondary
                                            )
                                            Text(
                                                text = item.name,
                                                style = MaterialTheme.typography.titleMedium
                                            )
                                            Text(
                                                text = "Purchase Price: ${Formatters.formatCurrency(item.purchasePrice, currencySymbol)} / ${item.unit}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                text = "${Formatters.formatNumber(item.quantity)} ${item.unit}",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isLow) MaterialTheme.colorScheme.error else StitchProTheme.semanticColors.success
                                            )
                                            if (isLow) {
                                                Text(
                                                    text = "Low stock",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.error
                                                )
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedButton(
                                                onClick = { adjustingItem = item to true },
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                            ) {
                                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(14.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Restock", style = MaterialTheme.typography.labelSmall)
                                            }
                                            OutlinedButton(
                                                onClick = { adjustingItem = item to false },
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                            ) {
                                                Icon(Icons.Default.Remove, contentDescription = null, modifier = Modifier.size(14.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Use", style = MaterialTheme.typography.labelSmall)
                                            }
                                        }
                                        Row {
                                            IconButton(onClick = {
                                                editingItem = item
                                                showItemDialog = true
                                            }) {
                                                Icon(Icons.Default.Edit, contentDescription = "Edit item")
                                            }
                                            IconButton(onClick = { deletingItem = item }) {
                                                Icon(Icons.Default.Delete, contentDescription = "Delete item")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    if (logs.isEmpty()) {
                        EmptyAtelierState(
                            title = "No Inventory History",
                            message = "Stock additions, restocks, and material usage will appear here."
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(logs, key = { it.id }) { log ->
                                val item = itemMap[log.itemId]
                                val sign = if (log.changeAmount >= 0) "+" else ""
                                AtelierCard(contentPadding = PaddingValues(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = item?.name ?: "Material",
                                                style = MaterialTheme.typography.titleSmall
                                            )
                                            Text(
                                                text = "${log.actionType} • ${Formatters.formatDateTime(log.timestamp)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            if (!log.note.isNullOrBlank()) {
                                                Text(
                                                    text = log.note,
                                                    style = MaterialTheme.typography.bodySmall
                                                )
                                            }
                                        }
                                        Text(
                                            text = "$sign${Formatters.formatNumber(log.changeAmount)} ${item?.unit.orEmpty()}",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (log.changeAmount >= 0) StitchProTheme.semanticColors.success else MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showItemDialog) {
        InventoryFormDialog(
            initial = editingItem,
            currencySymbol = currencySymbol,
            onSave = { item ->
                viewModel.saveInventoryItem(item)
                showItemDialog = false
            },
            onDismiss = { showItemDialog = false }
        )
    }

    adjustingItem?.let { (item, isRestock) ->
        StockAdjustmentDialog(
            item = item,
            isRestock = isRestock,
            onConfirm = { delta, note ->
                viewModel.adjustInventoryStock(
                    itemId = item.id,
                    delta = if (isRestock) delta else -delta,
                    actionType = if (isRestock) "Restocked" else "Used",
                    note = note
                )
                adjustingItem = null
            },
            onDismiss = { adjustingItem = null }
        )
    }

    deletingItem?.let { item ->
        StitchProConfirmDialog(
            title = "Delete Material?",
            message = "Remove '${item.name}' and its stock history?",
            confirmLabel = "Delete",
            isDestructive = true,
            onConfirm = {
                viewModel.deleteInventoryItem(item)
                deletingItem = null
            },
            onDismiss = { deletingItem = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun InventoryFormDialog(
    initial: InventoryItemEntity?,
    currencySymbol: String,
    onSave: (InventoryItemEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var category by remember { mutableStateOf(initial?.category ?: InventoryCategory.FABRICS.label) }
    var catExpanded by remember { mutableStateOf(false) }
    var quantity by remember { mutableStateOf(initial?.quantity?.let { Formatters.formatNumber(it) } ?: "") }
    var unit by remember { mutableStateOf(initial?.unit ?: "yards") }
    var threshold by remember {
        mutableStateOf(initial?.lowStockThreshold?.let { Formatters.formatNumber(it) } ?: "5")
    }
    var price by remember {
        mutableStateOf(initial?.purchasePrice?.let { Formatters.formatNumber(it) } ?: "")
    }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add Material" else "Edit Material") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; errorMsg = null },
                    label = { Text("Item Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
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
                        InventoryCategory.allLabels().forEach { cat ->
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
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = quantity,
                        onValueChange = { quantity = it; errorMsg = null },
                        label = { Text("Quantity *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = unit,
                        onValueChange = { unit = it },
                        label = { Text("Unit") },
                        placeholder = { Text("yards, pcs") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = price,
                        onValueChange = { price = it },
                        label = { Text("Price ($currencySymbol)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = threshold,
                        onValueChange = { threshold = it },
                        label = { Text("Low Alert") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes") },
                    modifier = Modifier.fillMaxWidth()
                )
                if (errorMsg != null) {
                    Text(errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val qty = quantity.toDoubleOrNull()
                if (name.isBlank()) {
                    errorMsg = "Enter the material name."
                    return@Button
                }
                if (qty == null || qty < 0.0) {
                    errorMsg = "Enter a valid stock quantity."
                    return@Button
                }
                onSave(
                    (initial ?: InventoryItemEntity(
                        name = name.trim(),
                        category = category,
                        quantity = qty,
                        unit = unit.trim().ifBlank { "pcs" }
                    )).copy(
                        name = name.trim(),
                        category = category,
                        quantity = qty,
                        unit = unit.trim().ifBlank { "pcs" },
                        lowStockThreshold = threshold.toDoubleOrNull() ?: 5.0,
                        purchasePrice = price.toDoubleOrNull() ?: 0.0,
                        notes = notes.trim().ifBlank { null }
                    )
                )
            }) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun StockAdjustmentDialog(
    item: InventoryItemEntity,
    isRestock: Boolean,
    onConfirm: (Double, String) -> Unit,
    onDismiss: () -> Unit
) {
    var qtyText by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isRestock) "Restock ${item.name}" else "Record Usage: ${item.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Current stock: ${Formatters.formatNumber(item.quantity)} ${item.unit}",
                    style = MaterialTheme.typography.bodyMedium
                )
                OutlinedTextField(
                    value = qtyText,
                    onValueChange = { qtyText = it; errorMsg = null },
                    label = { Text("Quantity (${item.unit}) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Note / Order Ref (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (errorMsg != null) {
                    Text(errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val valNum = qtyText.toDoubleOrNull()
                if (valNum == null || valNum <= 0.0) {
                    errorMsg = "Enter a valid quantity greater than zero."
                    return@Button
                }
                if (!isRestock && valNum > item.quantity) {
                    errorMsg = "Cannot use more than current stock (${Formatters.formatNumber(item.quantity)} ${item.unit})."
                    return@Button
                }
                onConfirm(valNum, note)
            }) {
                Text(if (isRestock) "Add Stock" else "Deduct Stock")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
