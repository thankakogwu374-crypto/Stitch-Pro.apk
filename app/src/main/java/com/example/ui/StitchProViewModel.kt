package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.StitchProApp
import com.example.data.backup.BackupSummary
import com.example.data.backup.RestoreMode
import com.example.data.local.entity.ClothingOrderEntity
import com.example.data.local.entity.CustomerEntity
import com.example.data.local.entity.ExpenseEntity
import com.example.data.local.entity.InventoryItemEntity
import com.example.data.local.entity.InventoryLogEntity
import com.example.data.local.entity.MeasurementProfileEntity
import com.example.data.local.entity.PaymentEntity
import com.example.data.preferences.BusinessPreferences
import com.example.data.repository.PaymentResult
import com.example.domain.model.MeasurementUnit
import com.example.domain.model.OrderStatus
import com.example.domain.model.ThemeMode
import com.example.notifications.DeliveryReminderManager
import com.example.util.Formatters
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class OrderWithCustomer(
    val order: ClothingOrderEntity,
    val customer: CustomerEntity?
) {
    val isOverdue: Boolean
        get() {
            val st = OrderStatus.fromName(order.status)
            return st != OrderStatus.DELIVERED &&
                st != OrderStatus.CANCELLED &&
                Formatters.daysFromToday(order.expectedDeliveryDate) < 0
        }
}

data class PaymentWithDetails(
    val payment: PaymentEntity,
    val order: ClothingOrderEntity?,
    val customer: CustomerEntity?
)

data class DashboardStats(
    val totalCustomers: Int = 0,
    val totalOrders: Int = 0,
    val inProgressOrders: Int = 0,
    val completedOrders: Int = 0,
    val awaitingCollectionOrders: Int = 0,
    val overdueOrders: Int = 0,
    val totalRevenue: Double = 0.0,
    val outstandingBalances: Double = 0.0,
    val recentOrders: List<OrderWithCustomer> = emptyList(),
    val upcomingDeliveries: List<OrderWithCustomer> = emptyList()
)

data class CategorySales(
    val category: String,
    val orderCount: Int,
    val totalValue: Double
)

data class CustomerRevenueSummary(
    val customer: CustomerEntity,
    val orderCount: Int,
    val totalCharged: Double,
    val totalPaid: Double
)

data class BusinessReportSummary(
    val dailyRevenue: Double = 0.0,
    val weeklyRevenue: Double = 0.0,
    val monthlyRevenue: Double = 0.0,
    val totalRevenue: Double = 0.0,
    val totalOutstanding: Double = 0.0,
    val completedOrders: Int = 0,
    val totalExpenses: Double = 0.0,
    val estimatedProfit: Double = 0.0,
    val topCategories: List<CategorySales> = emptyList(),
    val customerSummaries: List<CustomerRevenueSummary> = emptyList()
)

class StitchProViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as StitchProApp
    val repository = app.repository
    val preferencesRepository = app.preferencesRepository
    val imageStorage = app.imageStorage
    val backupManager = app.backupManager

    private val _events = MutableSharedFlow<String>()
    val events: SharedFlow<String> = _events.asSharedFlow()

    val preferences: StateFlow<BusinessPreferences> = preferencesRepository.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), BusinessPreferences())

    val customers: StateFlow<List<CustomerEntity>> = repository.customers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val measurements: StateFlow<List<MeasurementProfileEntity>> = repository.measurements
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val orders: StateFlow<List<ClothingOrderEntity>> = repository.orders
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val payments: StateFlow<List<PaymentEntity>> = repository.payments
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val inventoryItems: StateFlow<List<InventoryItemEntity>> = repository.inventoryItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val inventoryLogs: StateFlow<List<InventoryLogEntity>> = repository.inventoryLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val expenses: StateFlow<List<ExpenseEntity>> = repository.expenses
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val hasDemoData: StateFlow<Boolean> = repository.hasDemoData
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val ordersWithCustomers: StateFlow<List<OrderWithCustomer>> =
        combine(orders, customers) { orderList, customerList ->
            val customerMap = customerList.associateBy { it.id }
            orderList.map { OrderWithCustomer(it, customerMap[it.customerId]) }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val paymentsWithDetails: StateFlow<List<PaymentWithDetails>> =
        combine(payments, orders, customers) { paymentList, orderList, customerList ->
            val orderMap = orderList.associateBy { it.id }
            val customerMap = customerList.associateBy { it.id }
            paymentList.map { p ->
                PaymentWithDetails(p, orderMap[p.orderId], customerMap[p.customerId])
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val dashboardStats: StateFlow<DashboardStats> =
        combine(customers, ordersWithCustomers, payments) { customerList, orderItems, paymentList ->
            val activeOrders = orderItems.filter {
                val st = OrderStatus.fromName(it.order.status)
                st != OrderStatus.DELIVERED && st != OrderStatus.CANCELLED
            }
            val inProgress = orderItems.count {
                val st = OrderStatus.fromName(it.order.status)
                st.isActiveProgress && st != OrderStatus.READY_FOR_COLLECTION
            }
            val completed = orderItems.count {
                OrderStatus.fromName(it.order.status) == OrderStatus.DELIVERED
            }
            val awaiting = orderItems.count {
                OrderStatus.fromName(it.order.status) == OrderStatus.READY_FOR_COLLECTION
            }
            val overdue = orderItems.count { it.isOverdue }
            val revenue = paymentList.sumOf { it.amount }
            val outstanding = orderItems
                .filter { OrderStatus.fromName(it.order.status) != OrderStatus.CANCELLED }
                .sumOf { it.order.outstandingBalance }

            val upcoming = activeOrders
                .sortedBy { it.order.expectedDeliveryDate }
                .take(5)

            DashboardStats(
                totalCustomers = customerList.size,
                totalOrders = orderItems.size,
                inProgressOrders = inProgress,
                completedOrders = completed,
                awaitingCollectionOrders = awaiting,
                overdueOrders = overdue,
                totalRevenue = revenue,
                outstandingBalances = outstanding,
                recentOrders = orderItems.take(5),
                upcomingDeliveries = upcoming
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardStats())

    val businessReports: StateFlow<BusinessReportSummary> =
        combine(customers, orders, payments, expenses) { customerList, orderList, paymentList, expenseList ->
            val now = System.currentTimeMillis()
            val todayStart = Formatters.startOfDay(now)
            val weekStart = todayStart - 6L * 24L * 60L * 60L * 1000L
            val monthStart = todayStart - 29L * 24L * 60L * 60L * 1000L

            val dailyRev = paymentList.filter { it.paymentDate >= todayStart }.sumOf { it.amount }
            val weeklyRev = paymentList.filter { it.paymentDate >= weekStart }.sumOf { it.amount }
            val monthlyRev = paymentList.filter { it.paymentDate >= monthStart }.sumOf { it.amount }
            val totalRev = paymentList.sumOf { it.amount }
            val totalExp = expenseList.sumOf { it.amount }
            val totalOutstanding = orderList
                .filter { OrderStatus.fromName(it.status) != OrderStatus.CANCELLED }
                .sumOf { it.outstandingBalance }
            val completedCount = orderList.count {
                OrderStatus.fromName(it.status) == OrderStatus.DELIVERED
            }

            val topCats = orderList
                .filter { OrderStatus.fromName(it.status) != OrderStatus.CANCELLED }
                .groupBy { it.clothingCategory }
                .map { (cat, list) ->
                    CategorySales(
                        category = cat,
                        orderCount = list.size,
                        totalValue = list.sumOf { it.sewingCharge }
                    )
                }
                .sortedByDescending { it.totalValue }

            val ordersByCustomer = orderList.groupBy { it.customerId }
            val custSummaries = customerList.map { c ->
                val cOrders = ordersByCustomer[c.id].orEmpty()
                CustomerRevenueSummary(
                    customer = c,
                    orderCount = cOrders.size,
                    totalCharged = cOrders.sumOf { it.sewingCharge },
                    totalPaid = cOrders.sumOf { it.depositPaid }
                )
            }.filter { it.orderCount > 0 }.sortedByDescending { it.totalCharged }

            BusinessReportSummary(
                dailyRevenue = dailyRev,
                weeklyRevenue = weeklyRev,
                monthlyRevenue = monthlyRev,
                totalRevenue = totalRev,
                totalOutstanding = totalOutstanding,
                completedOrders = completedCount,
                totalExpenses = totalExp,
                estimatedProfit = totalRev - totalExp,
                topCategories = topCats,
                customerSummaries = custSummaries
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), BusinessReportSummary())

    fun observeCustomer(id: Long): Flow<CustomerEntity?> = repository.observeCustomer(id)
    fun observeCustomerMeasurements(id: Long): Flow<List<MeasurementProfileEntity>> =
        repository.observeCustomerMeasurements(id)
    fun observeCustomerOrders(id: Long): Flow<List<ClothingOrderEntity>> =
        repository.observeCustomerOrders(id)
    fun observeCustomerPayments(id: Long): Flow<List<PaymentEntity>> =
        repository.observeCustomerPayments(id)
    fun observeOrder(id: Long): Flow<ClothingOrderEntity?> = repository.observeOrder(id)
    fun observeOrderPayments(id: Long): Flow<List<PaymentEntity>> =
        repository.observeOrderPayments(id)
    fun observeInventoryLogs(itemId: Long): Flow<List<InventoryLogEntity>> =
        repository.observeInventoryLogs(itemId)

    suspend fun importLocalImage(uri: Uri, folder: String): String? {
        return imageStorage.saveImageFromUri(uri, folder)
    }

    fun emitMessage(message: String) {
        viewModelScope.launch { _events.emit(message) }
    }

    fun saveCustomer(customer: CustomerEntity, onSaved: (Long) -> Unit = {}) {
        viewModelScope.launch {
            val id = repository.saveCustomer(customer)
            _events.emit(if (customer.id == 0L) "Customer registered" else "Customer updated")
            onSaved(id)
        }
    }

    fun deleteCustomer(customer: CustomerEntity, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            imageStorage.deleteImage(customer.photoPath)
            repository.deleteCustomer(customer)
            _events.emit("Customer deleted")
            onDeleted()
        }
    }

    fun saveMeasurement(profile: MeasurementProfileEntity, onSaved: (Long) -> Unit = {}) {
        viewModelScope.launch {
            val id = repository.saveMeasurement(profile)
            _events.emit(if (profile.id == 0L) "Measurement profile saved" else "Measurements updated")
            onSaved(id)
        }
    }

    fun deleteMeasurement(profile: MeasurementProfileEntity) {
        viewModelScope.launch {
            repository.deleteMeasurement(profile)
            _events.emit("Measurement profile deleted")
        }
    }

    fun createOrder(
        order: ClothingOrderEntity,
        initialDeposit: Double,
        depositMethod: String,
        onSaved: (Long) -> Unit = {}
    ) {
        viewModelScope.launch {
            val id = repository.createOrder(order, initialDeposit, depositMethod)
            val savedOrder = repository.observeOrder(id)
            val customer = customers.value.firstOrNull { it.id == order.customerId }
            val prefs = preferences.value
            DeliveryReminderManager.scheduleOrderReminder(
                context = app,
                order = order.copy(id = id),
                customerName = customer?.fullName ?: "Customer",
                daysBefore = prefs.reminderDaysBefore,
                enabled = prefs.notificationsEnabled
            )
            _events.emit("Order registered")
            onSaved(id)
        }
    }

    fun updateOrder(order: ClothingOrderEntity, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            repository.updateOrder(order)
            val customer = customers.value.firstOrNull { it.id == order.customerId }
            val prefs = preferences.value
            DeliveryReminderManager.scheduleOrderReminder(
                context = app,
                order = order,
                customerName = customer?.fullName ?: "Customer",
                daysBefore = prefs.reminderDaysBefore,
                enabled = prefs.notificationsEnabled
            )
            _events.emit("Order updated")
            onSaved()
        }
    }

    fun updateOrderStatus(orderId: Long, status: OrderStatus) {
        viewModelScope.launch {
            repository.updateOrderStatus(orderId, status)
            orders.value.firstOrNull { it.id == orderId }?.let { order ->
                val customer = customers.value.firstOrNull { it.id == order.customerId }
                val prefs = preferences.value
                DeliveryReminderManager.scheduleOrderReminder(
                    context = app,
                    order = order.copy(status = status.name),
                    customerName = customer?.fullName ?: "Customer",
                    daysBefore = prefs.reminderDaysBefore,
                    enabled = prefs.notificationsEnabled
                )
            }
            _events.emit("Status updated to ${status.label}")
        }
    }

    fun deleteOrder(order: ClothingOrderEntity, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            (Formatters.parseStringList(order.fabricPhotosJson) +
                Formatters.parseStringList(order.referencePhotosJson) +
                Formatters.parseStringList(order.samplePhotosJson)).forEach {
                imageStorage.deleteImage(it)
            }
            repository.deleteOrder(order)
            _events.emit("Order deleted")
            onDeleted()
        }
    }

    fun recordPayment(
        orderId: Long,
        amount: Double,
        method: String,
        notes: String?,
        paymentDate: Long = System.currentTimeMillis(),
        isAuthorizedAdjustment: Boolean = false,
        onResult: (PaymentResult) -> Unit = {}
    ) {
        viewModelScope.launch {
            val result = repository.recordPayment(
                orderId = orderId,
                amount = amount,
                method = method,
                notes = notes,
                paymentDate = paymentDate,
                isAuthorizedAdjustment = isAuthorizedAdjustment
            )
            when (result) {
                is PaymentResult.Success -> _events.emit("Payment recorded • ${result.payment.receiptNumber}")
                is PaymentResult.Error -> _events.emit(result.message)
            }
            onResult(result)
        }
    }

    fun deletePayment(payment: PaymentEntity) {
        viewModelScope.launch {
            repository.deletePayment(payment)
            _events.emit("Payment removed and balance recalculated")
        }
    }

    fun saveInventoryItem(item: InventoryItemEntity, note: String? = null) {
        viewModelScope.launch {
            repository.saveInventoryItem(item, note)
            _events.emit(if (item.id == 0L) "Inventory item added" else "Inventory updated")
        }
    }

    fun adjustInventoryStock(itemId: Long, delta: Double, actionType: String, note: String?) {
        viewModelScope.launch {
            repository.adjustInventoryStock(itemId, delta, actionType, note)
            _events.emit("Stock $actionType")
        }
    }

    fun deleteInventoryItem(item: InventoryItemEntity) {
        viewModelScope.launch {
            repository.deleteInventoryItem(item)
            _events.emit("Inventory item deleted")
        }
    }

    fun saveExpense(expense: ExpenseEntity) {
        viewModelScope.launch {
            repository.saveExpense(expense)
            _events.emit(if (expense.id == 0L) "Expense recorded" else "Expense updated")
        }
    }

    fun deleteExpense(expense: ExpenseEntity) {
        viewModelScope.launch {
            repository.deleteExpense(expense)
            _events.emit("Expense deleted")
        }
    }

    fun updateBusinessProfile(name: String, phone: String, address: String, logoPath: String) {
        viewModelScope.launch {
            preferencesRepository.updateBusinessProfile(name, phone, address, logoPath)
            _events.emit("Business profile saved")
        }
    }

    fun updateCurrency(symbol: String, code: String) {
        viewModelScope.launch {
            preferencesRepository.updateCurrency(symbol, code)
            _events.emit("Currency set to $code ($symbol)")
        }
    }

    fun updateDefaultUnit(unit: MeasurementUnit) {
        viewModelScope.launch {
            preferencesRepository.updateDefaultUnit(unit)
            _events.emit("Default measurement unit: ${unit.label}")
        }
    }

    fun updateThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            preferencesRepository.updateThemeMode(mode)
        }
    }

    fun updateNotificationSettings(enabled: Boolean, daysBefore: Int) {
        viewModelScope.launch {
            preferencesRepository.updateNotificationSettings(enabled, daysBefore)
            _events.emit(if (enabled) "Delivery reminders enabled" else "Delivery reminders paused")
        }
    }

    fun triggerDueDeliveryNotification() {
        val active = ordersWithCustomers.value.filter {
            val st = OrderStatus.fromName(it.order.status)
            st != OrderStatus.DELIVERED && st != OrderStatus.CANCELLED
        }
        val overdue = active.count { it.isOverdue }
        val dueToday = active.count { Formatters.daysFromToday(it.order.expectedDeliveryDate) == 0 }
        if (overdue == 0 && dueToday == 0) {
            emitMessage("No orders are due today or overdue.")
        } else {
            DeliveryReminderManager.sendDueSummaryNotification(app, dueToday, overdue)
            emitMessage("Delivery reminder sent ($dueToday due today, $overdue overdue).")
        }
    }

    fun loadDemoData() {
        viewModelScope.launch {
            repository.loadDemoData()
            _events.emit("Sample fashion house records loaded")
        }
    }

    fun removeDemoData() {
        viewModelScope.launch {
            repository.removeDemoData()
            _events.emit("Demo records removed")
        }
    }

    fun exportBackup(uri: Uri, onComplete: (Result<BackupSummary>) -> Unit) {
        viewModelScope.launch {
            val res = backupManager.exportBackup(uri)
            res.onSuccess {
                _events.emit("Backup exported (${it.customerCount} customers, ${it.orderCount} orders)")
            }.onFailure {
                _events.emit("Backup failed: ${it.message}")
            }
            onComplete(res)
        }
    }

    fun inspectBackup(uri: Uri, onResult: (Result<BackupSummary>) -> Unit) {
        viewModelScope.launch {
            onResult(backupManager.inspectBackup(uri))
        }
    }

    fun restoreBackup(uri: Uri, mode: RestoreMode, onComplete: (Result<BackupSummary>) -> Unit) {
        viewModelScope.launch {
            val res = backupManager.restoreBackup(uri, mode)
            res.onSuccess {
                _events.emit("Backup restored (${it.customerCount} customers, ${it.orderCount} orders)")
            }.onFailure {
                _events.emit("Restore failed: ${it.message}")
            }
            onComplete(res)
        }
    }
}
