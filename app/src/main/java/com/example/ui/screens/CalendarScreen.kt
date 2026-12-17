package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.OrderStatus
import com.example.notifications.DeliveryReminderManager
import com.example.ui.OrderWithCustomer
import com.example.ui.StitchProViewModel
import com.example.ui.components.AtelierCard
import com.example.ui.components.AtelierSearchBar
import com.example.ui.components.EmptyAtelierState
import com.example.ui.components.MetricCard
import com.example.ui.components.OrderStatusBadge
import com.example.ui.components.StitchProTopBar
import com.example.ui.theme.StitchProTheme
import com.example.util.Formatters

enum class CalendarViewMode(val label: String) {
    ALL_ACTIVE("All Upcoming"),
    DAILY("Today"),
    WEEKLY("Next 7 Days"),
    MONTHLY("Next 30 Days"),
    OVERDUE("Overdue")
}

@Composable
fun DeliveryCalendarScreen(
    orders: List<OrderWithCustomer>,
    viewModel: StitchProViewModel,
    onBack: () -> Unit,
    onOpenOrder: (Long) -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    var viewMode by remember { mutableStateOf(CalendarViewMode.ALL_ACTIVE) }
    var customerSearch by remember { mutableStateOf("") }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.triggerDueDeliveryNotification()
        } else {
            viewModel.emitMessage("Notification permission denied. Enable in system settings to receive delivery alerts.")
        }
    }

    val activeOrders = remember(orders) {
        orders.filter {
            val st = OrderStatus.fromName(it.order.status)
            st != OrderStatus.DELIVERED && st != OrderStatus.CANCELLED
        }.sortedBy { it.order.expectedDeliveryDate }
    }

    val overdueCount = remember(activeOrders) { activeOrders.count { it.isOverdue } }
    val todayCount = remember(activeOrders) {
        activeOrders.count { Formatters.daysFromToday(it.order.expectedDeliveryDate) == 0 }
    }
    val weekCount = remember(activeOrders) {
        activeOrders.count {
            val d = Formatters.daysFromToday(it.order.expectedDeliveryDate)
            d in 0..7
        }
    }

    val filtered = remember(activeOrders, viewMode, customerSearch) {
        val q = customerSearch.trim().lowercase()
        activeOrders.filter { item ->
            val days = Formatters.daysFromToday(item.order.expectedDeliveryDate)
            val matchesTime = when (viewMode) {
                CalendarViewMode.ALL_ACTIVE -> true
                CalendarViewMode.DAILY -> days == 0
                CalendarViewMode.WEEKLY -> days in 0..7
                CalendarViewMode.MONTHLY -> days in 0..30
                CalendarViewMode.OVERDUE -> days < 0
            }
            val matchesSearch = if (q.isEmpty()) true else {
                (item.customer?.fullName?.lowercase()?.contains(q) == true) ||
                    item.order.orderNumber.lowercase().contains(q)
            }
            matchesTime && matchesSearch
        }
    }

    val sem = StitchProTheme.semanticColors

    Column(modifier = Modifier.fillMaxSize()) {
        StitchProTopBar(
            title = "Delivery Calendar",
            subtitle = "$todayCount due today • $weekCount within 7 days",
            onBack = onBack,
            actions = {
                IconButton(
                    onClick = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            !DeliveryReminderManager.hasNotificationPermission(context)
                        ) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            viewModel.triggerDueDeliveryNotification()
                        }
                    },
                    modifier = Modifier.testTag("send_due_reminder_btn")
                ) {
                    Icon(Icons.Default.NotificationsActive, contentDescription = "Send due delivery reminder")
                }
            }
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MetricCard(
                label = "Due Today",
                value = "$todayCount",
                icon = Icons.Default.EventAvailable,
                accentColor = sem.warning,
                modifier = Modifier.weight(1f),
                onClick = { viewMode = CalendarViewMode.DAILY }
            )
            MetricCard(
                label = "Next 7 Days",
                value = "$weekCount",
                icon = Icons.Default.Schedule,
                accentColor = sem.goldAccent,
                modifier = Modifier.weight(1f),
                onClick = { viewMode = CalendarViewMode.WEEKLY }
            )
            MetricCard(
                label = "Overdue",
                value = "$overdueCount",
                icon = Icons.Default.Warning,
                accentColor = if (overdueCount > 0) MaterialTheme.colorScheme.error else sem.success,
                modifier = Modifier.weight(1f),
                onClick = { viewMode = CalendarViewMode.OVERDUE }
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        AtelierSearchBar(
            query = customerSearch,
            onQueryChange = { customerSearch = it },
            placeholder = "Filter deliveries by customer name...",
            modifier = Modifier.padding(horizontal = 16.dp)
        )

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(CalendarViewMode.entries) { mode ->
                FilterChip(
                    selected = viewMode == mode,
                    onClick = { viewMode = mode },
                    label = { Text(mode.label) }
                )
            }
        }

        if (filtered.isEmpty()) {
            EmptyAtelierState(
                title = "No Scheduled Deliveries",
                message = "No active orders match this calendar window."
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filtered, key = { it.order.id }) { item ->
                    val status = OrderStatus.fromName(item.order.status)
                    val days = Formatters.daysFromToday(item.order.expectedDeliveryDate)
                    val dueColor = when {
                        days < 0 -> MaterialTheme.colorScheme.error
                        days == 0 -> sem.warning
                        else -> sem.goldAccent
                    }

                    AtelierCard(
                        onClick = { onOpenOrder(item.order.id) },
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${Formatters.formatDate(item.order.expectedDeliveryDate)} • ${Formatters.relativeDueLabel(item.order.expectedDeliveryDate)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = dueColor,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${item.customer?.fullName ?: "Customer"} (${item.order.orderNumber})",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "${item.order.clothingCategory} • ${item.order.fabricType}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            OrderStatusBadge(status = status, isOverdue = item.isOverdue)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (status != OrderStatus.READY_FOR_COLLECTION) {
                                OutlinedButton(
                                    onClick = {
                                        viewModel.updateOrderStatus(item.order.id, OrderStatus.READY_FOR_COLLECTION)
                                    },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                                ) {
                                    Text("Ready for Pickup", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            FilledTonalButton(
                                onClick = {
                                    viewModel.updateOrderStatus(item.order.id, OrderStatus.DELIVERED)
                                },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                            ) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Mark Delivered", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }
    }
}
