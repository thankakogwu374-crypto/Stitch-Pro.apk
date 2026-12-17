package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.Construction
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.OrderStatus
import com.example.ui.DashboardStats
import com.example.ui.OrderWithCustomer
import com.example.ui.StitchProViewModel
import com.example.ui.components.AtelierCard
import com.example.ui.components.EmptyAtelierState
import com.example.ui.components.MetricCard
import com.example.ui.components.OrderStatusBadge
import com.example.ui.components.SectionHeader
import com.example.ui.theme.StitchProTheme
import com.example.util.Formatters

@Composable
fun DashboardScreen(
    viewModel: StitchProViewModel,
    stats: DashboardStats,
    businessName: String,
    currencySymbol: String,
    hasDemoData: Boolean,
    isWideScreen: Boolean,
    onAddCustomer: () -> Unit,
    onNewOrder: () -> Unit,
    onRecordPayment: () -> Unit,
    onAddMeasurement: () -> Unit,
    onAddExpense: () -> Unit,
    onOpenOrder: (Long) -> Unit,
    onOpenOrdersTab: () -> Unit,
    onOpenCustomersTab: () -> Unit,
    onOpenCalendar: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sem = StitchProTheme.semanticColors

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("dashboard_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Editorial Hero Header
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(172.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(22.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_studio_hero),
                    contentDescription = "Fashion house studio banner",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    Color(0xF01C1B1A),
                                    Color(0xCC1C1B1A),
                                    Color(0x331C1B1A)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Surface(
                            color = Color(0x33D4B06A),
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = "STITCHPRO ATELIER",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFF5E6C4),
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = businessName,
                            style = MaterialTheme.typography.displaySmall,
                            color = Color(0xFFFAF6F0),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Your Fashion Business, Organised.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFD4B06A)
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${stats.inProgressOrders} active jobs",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFFFAF6F0)
                        )
                        Text(
                            text = "•",
                            color = Color(0xFFD4B06A)
                        )
                        Text(
                            text = "${stats.awaitingCollectionOrders} ready for pickup",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFFFAF6F0)
                        )
                    }
                }
            }
        }

        // Optional Demo Mode Banner
        if (stats.totalCustomers == 0 && stats.totalOrders == 0) {
            item {
                AtelierCard(containerColor = MaterialTheme.colorScheme.secondaryContainer) {
                    Text(
                        text = "Start Fresh or Explore Sample Studio Data",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Register your first customer and garment order right away, or load realistic sample records you can remove anytime.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = onAddCustomer,
                            modifier = Modifier.testTag("empty_add_customer")
                        ) {
                            Text("Add Customer")
                        }
                        OutlinedButton(
                            onClick = { viewModel.loadDemoData() },
                            modifier = Modifier.testTag("load_demo_button")
                        ) {
                            Text("Load Sample Data")
                        }
                    }
                }
            }
        } else if (hasDemoData) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Demo mode active with sample records",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                        FilledTonalButton(
                            onClick = { viewModel.removeDemoData() },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            modifier = Modifier.testTag("remove_demo_button")
                        ) {
                            Text("Remove Demo", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }

        // Quick Actions
        item {
            Column {
                SectionHeader(title = "Quick Actions")
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        QuickActionPill(
                            label = "Add Customer",
                            icon = Icons.Default.PersonAdd,
                            onClick = onAddCustomer,
                            testTag = "qa_add_customer"
                        )
                    }
                    item {
                        QuickActionPill(
                            label = "New Order",
                            icon = Icons.Default.Checkroom,
                            onClick = onNewOrder,
                            testTag = "qa_new_order"
                        )
                    }
                    item {
                        QuickActionPill(
                            label = "Record Payment",
                            icon = Icons.Default.Payments,
                            onClick = onRecordPayment,
                            testTag = "qa_record_payment"
                        )
                    }
                    item {
                        QuickActionPill(
                            label = "Add Measurement",
                            icon = Icons.Default.Straighten,
                            onClick = onAddMeasurement,
                            testTag = "qa_add_measurement"
                        )
                    }
                    item {
                        QuickActionPill(
                            label = "Add Expense",
                            icon = Icons.Default.ReceiptLong,
                            onClick = onAddExpense,
                            testTag = "qa_add_expense"
                        )
                    }
                }
            }
        }

        // Financial Highlight Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetricCard(
                    label = "Total Revenue",
                    value = Formatters.formatCurrency(stats.totalRevenue, currencySymbol),
                    icon = Icons.Default.AccountBalanceWallet,
                    accentColor = sem.success,
                    containerColor = sem.successContainer.copy(alpha = 0.45f),
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    label = "Outstanding Balances",
                    value = Formatters.formatCurrency(stats.outstandingBalances, currencySymbol),
                    icon = Icons.Default.Payments,
                    accentColor = if (stats.outstandingBalances > 0) sem.warning else sem.success,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Operational KPI Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionHeader(title = "Atelier Overview")
                val kpiRows = if (isWideScreen) 2 else 3
                if (kpiRows == 2) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MetricCard(
                            label = "Total Customers",
                            value = "${stats.totalCustomers}",
                            icon = Icons.Default.People,
                            modifier = Modifier.weight(1f),
                            onClick = onOpenCustomersTab
                        )
                        MetricCard(
                            label = "Total Orders",
                            value = "${stats.totalOrders}",
                            icon = Icons.Default.Checkroom,
                            modifier = Modifier.weight(1f),
                            onClick = onOpenOrdersTab
                        )
                        MetricCard(
                            label = "In Progress",
                            value = "${stats.inProgressOrders}",
                            icon = Icons.Default.Construction,
                            accentColor = sem.warning,
                            modifier = Modifier.weight(1f),
                            onClick = onOpenOrdersTab
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MetricCard(
                            label = "Completed",
                            value = "${stats.completedOrders}",
                            icon = Icons.Default.CheckCircle,
                            accentColor = sem.success,
                            modifier = Modifier.weight(1f),
                            onClick = onOpenOrdersTab
                        )
                        MetricCard(
                            label = "Awaiting Collection",
                            value = "${stats.awaitingCollectionOrders}",
                            icon = Icons.Default.EventAvailable,
                            accentColor = sem.goldAccent,
                            modifier = Modifier.weight(1f),
                            onClick = onOpenOrdersTab
                        )
                        MetricCard(
                            label = "Overdue Orders",
                            value = "${stats.overdueOrders}",
                            icon = Icons.Default.Warning,
                            accentColor = if (stats.overdueOrders > 0) MaterialTheme.colorScheme.error else sem.success,
                            modifier = Modifier.weight(1f),
                            onClick = onOpenCalendar
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MetricCard(
                            label = "Total Customers",
                            value = "${stats.totalCustomers}",
                            icon = Icons.Default.People,
                            modifier = Modifier.weight(1f),
                            onClick = onOpenCustomersTab
                        )
                        MetricCard(
                            label = "Total Orders",
                            value = "${stats.totalOrders}",
                            icon = Icons.Default.Checkroom,
                            modifier = Modifier.weight(1f),
                            onClick = onOpenOrdersTab
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MetricCard(
                            label = "In Progress",
                            value = "${stats.inProgressOrders}",
                            icon = Icons.Default.Construction,
                            accentColor = sem.warning,
                            modifier = Modifier.weight(1f),
                            onClick = onOpenOrdersTab
                        )
                        MetricCard(
                            label = "Completed",
                            value = "${stats.completedOrders}",
                            icon = Icons.Default.CheckCircle,
                            accentColor = sem.success,
                            modifier = Modifier.weight(1f),
                            onClick = onOpenOrdersTab
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MetricCard(
                            label = "Awaiting Collection",
                            value = "${stats.awaitingCollectionOrders}",
                            icon = Icons.Default.EventAvailable,
                            accentColor = sem.goldAccent,
                            modifier = Modifier.weight(1f),
                            onClick = onOpenOrdersTab
                        )
                        MetricCard(
                            label = "Overdue Orders",
                            value = "${stats.overdueOrders}",
                            icon = Icons.Default.Warning,
                            accentColor = if (stats.overdueOrders > 0) MaterialTheme.colorScheme.error else sem.success,
                            modifier = Modifier.weight(1f),
                            onClick = onOpenCalendar
                        )
                    }
                }
            }
        }

        // Upcoming Delivery Dates
        item {
            SectionHeader(
                title = "Upcoming Delivery Dates",
                actionLabel = "Calendar",
                onAction = onOpenCalendar
            )
        }

        if (stats.upcomingDeliveries.isEmpty()) {
            item {
                AtelierCard {
                    Text(
                        text = "No upcoming active deliveries scheduled.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(stats.upcomingDeliveries, key = { "due_${it.order.id}" }) { item ->
                UpcomingDeliveryRow(
                    item = item,
                    onClick = { onOpenOrder(item.order.id) }
                )
            }
        }

        // Recent Customer Orders
        item {
            SectionHeader(
                title = "Recent Customer Orders",
                actionLabel = "All Orders",
                onAction = onOpenOrdersTab
            )
        }

        if (stats.recentOrders.isEmpty()) {
            item {
                EmptyAtelierState(
                    title = "No Orders Yet",
                    message = "Register your first tailoring order to track fabric, measurements, and payments.",
                    actionLabel = "New Order",
                    onAction = onNewOrder
                )
            }
        } else {
            items(stats.recentOrders, key = { "recent_${it.order.id}" }) { item ->
                RecentOrderCard(
                    item = item,
                    currencySymbol = currencySymbol,
                    onClick = { onOpenOrder(item.order.id) }
                )
            }
        }
    }
}

@Composable
private fun QuickActionPill(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

@Composable
private fun UpcomingDeliveryRow(
    item: OrderWithCustomer,
    onClick: () -> Unit
) {
    val sem = StitchProTheme.semanticColors
    val days = Formatters.daysFromToday(item.order.expectedDeliveryDate)
    val badgeColor = when {
        days < 0 -> MaterialTheme.colorScheme.error
        days == 0 -> sem.warning
        else -> sem.goldAccent
    }
    AtelierCard(onClick = onClick, contentPadding = PaddingValues(14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(badgeColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Schedule,
                        contentDescription = null,
                        tint = badgeColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "${item.customer?.fullName ?: "Customer"} • ${item.order.orderNumber}",
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${item.order.clothingCategory} • ${Formatters.formatDate(item.order.expectedDeliveryDate)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = Formatters.relativeDueLabel(item.order.expectedDeliveryDate),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = badgeColor
            )
        }
    }
}

@Composable
private fun RecentOrderCard(
    item: OrderWithCustomer,
    currencySymbol: String,
    onClick: () -> Unit
) {
    val status = OrderStatus.fromName(item.order.status)
    AtelierCard(onClick = onClick, contentPadding = PaddingValues(14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.order.orderNumber,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
                Text(
                    text = item.customer?.fullName ?: "Unknown Customer",
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${item.order.clothingCategory} • ${item.order.fabricType}",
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
                text = "Charge: ${Formatters.formatCurrency(item.order.sewingCharge, currencySymbol)}",
                style = MaterialTheme.typography.labelMedium
            )
            Text(
                text = if (item.order.outstandingBalance > 0) {
                    "Bal: ${Formatters.formatCurrency(item.order.outstandingBalance, currencySymbol)}"
                } else {
                    "Fully Paid"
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
