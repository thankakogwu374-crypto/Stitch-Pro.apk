package com.example.ui.navigation

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.People
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.domain.model.ThemeMode
import com.example.ui.StitchProViewModel
import com.example.ui.screens.BackupAndRestoreScreen
import com.example.ui.screens.CustomerDetailScreen
import com.example.ui.screens.CustomersScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DeliveryCalendarScreen
import com.example.ui.screens.ExpensesScreen
import com.example.ui.screens.FinanceScreen
import com.example.ui.screens.InventoryScreen
import com.example.ui.screens.MeasurementEditorScreen
import com.example.ui.screens.MeasurementsDirectoryScreen
import com.example.ui.screens.MoreHubScreen
import com.example.ui.screens.OrderDetailScreen
import com.example.ui.screens.OrderFormScreen
import com.example.ui.screens.OrdersScreen
import com.example.ui.screens.ReceiptPreviewScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.StitchProTheme

object StitchProRoutes {
    const val DASHBOARD = "dashboard"
    const val CUSTOMERS = "customers"
    const val ORDERS = "orders"
    const val FINANCE = "finance"
    const val MORE = "more"

    const val CUSTOMER_DETAIL = "customer_detail/{customerId}"
    const val MEASUREMENTS = "measurements"
    const val MEASUREMENT_EDITOR = "measurement_editor?customerId={customerId}&measurementId={measurementId}"
    const val ORDER_FORM = "order_form?customerId={customerId}&orderId={orderId}"
    const val ORDER_DETAIL = "order_detail/{orderId}"
    const val RECEIPT = "receipt/{paymentId}"
    const val CALENDAR = "calendar"
    const val INVENTORY = "inventory"
    const val EXPENSES = "expenses"
    const val REPORTS = "reports"
    const val BACKUP = "backup"
    const val SETTINGS = "settings"

    fun customerDetail(id: Long) = "customer_detail/$id"
    fun measurementEditor(customerId: Long? = null, measurementId: Long? = null) =
        "measurement_editor?customerId=${customerId ?: -1L}&measurementId=${measurementId ?: -1L}"
    fun orderForm(customerId: Long? = null, orderId: Long? = null) =
        "order_form?customerId=${customerId ?: -1L}&orderId=${orderId ?: -1L}"
    fun orderDetail(id: Long) = "order_detail/$id"
    fun receipt(paymentId: Long) = "receipt/$paymentId"
}

private data class TopLevelDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val topLevelDestinations = listOf(
    TopLevelDestination(
        route = StitchProRoutes.DASHBOARD,
        label = "Dashboard",
        selectedIcon = Icons.Filled.Dashboard,
        unselectedIcon = Icons.Outlined.Dashboard,
        testTag = "nav_dashboard"
    ),
    TopLevelDestination(
        route = StitchProRoutes.CUSTOMERS,
        label = "Customers",
        selectedIcon = Icons.Filled.People,
        unselectedIcon = Icons.Outlined.People,
        testTag = "nav_customers"
    ),
    TopLevelDestination(
        route = StitchProRoutes.ORDERS,
        label = "Orders",
        selectedIcon = Icons.Filled.Checkroom,
        unselectedIcon = Icons.Outlined.Checkroom,
        testTag = "nav_orders"
    ),
    TopLevelDestination(
        route = StitchProRoutes.FINANCE,
        label = "Finance",
        selectedIcon = Icons.Filled.AccountBalanceWallet,
        unselectedIcon = Icons.Outlined.AccountBalanceWallet,
        testTag = "nav_finance"
    ),
    TopLevelDestination(
        route = StitchProRoutes.MORE,
        label = "More",
        selectedIcon = Icons.Filled.GridView,
        unselectedIcon = Icons.Outlined.GridView,
        testTag = "nav_more"
    )
)

@Composable
fun StitchProAppShell(viewModel: StitchProViewModel) {
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val customers by viewModel.customers.collectAsStateWithLifecycle()
    val measurements by viewModel.measurements.collectAsStateWithLifecycle()
    val orders by viewModel.orders.collectAsStateWithLifecycle()
    val ordersWithCustomers by viewModel.ordersWithCustomers.collectAsStateWithLifecycle()
    val paymentsWithDetails by viewModel.paymentsWithDetails.collectAsStateWithLifecycle()
    val inventoryItems by viewModel.inventoryItems.collectAsStateWithLifecycle()
    val inventoryLogs by viewModel.inventoryLogs.collectAsStateWithLifecycle()
    val expenses by viewModel.expenses.collectAsStateWithLifecycle()
    val dashboardStats by viewModel.dashboardStats.collectAsStateWithLifecycle()
    val reports by viewModel.businessReports.collectAsStateWithLifecycle()
    val hasDemoData by viewModel.hasDemoData.collectAsStateWithLifecycle()

    val isDark = when (preferences.themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    StitchProTheme(darkTheme = isDark) {
        val navController = rememberNavController()
        val snackbarHostState = remember { SnackbarHostState() }
        val backStackEntry by navController.currentBackStackEntryAsState()
        val currentDestination = backStackEntry?.destination

        var pendingAddCustomer by remember { mutableStateOf(false) }
        var pendingRecordPayment by remember { mutableStateOf(false) }
        var pendingAddExpense by remember { mutableStateOf(false) }

        LaunchedEffect(Unit) {
            viewModel.events.collect { msg ->
                snackbarHostState.showSnackbar(msg)
            }
        }

        val showBottomNav = currentDestination?.route in topLevelDestinations.map { it.route }

        fun navigateTopLevel(route: String) {
            navController.navigate(route) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWideScreen = maxWidth >= 600.dp

            Row(modifier = Modifier.fillMaxSize()) {
                if (isWideScreen && showBottomNav) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        topLevelDestinations.forEach { dest ->
                            val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopLevel(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label) },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }

                Scaffold(
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    bottomBar = {
                        if (!isWideScreen && showBottomNav) {
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface
                            ) {
                                topLevelDestinations.forEach { dest ->
                                    val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { navigateTopLevel(dest.route) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                contentDescription = dest.label
                                            )
                                        },
                                        label = { Text(dest.label, maxLines = 1) },
                                        modifier = Modifier.testTag(dest.testTag)
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        NavHost(
                            navController = navController,
                            startDestination = StitchProRoutes.DASHBOARD
                        ) {
                            composable(StitchProRoutes.DASHBOARD) {
                                DashboardScreen(
                                    viewModel = viewModel,
                                    stats = dashboardStats,
                                    businessName = preferences.businessName,
                                    currencySymbol = preferences.currencySymbol,
                                    hasDemoData = hasDemoData,
                                    isWideScreen = isWideScreen,
                                    onAddCustomer = {
                                        pendingAddCustomer = true
                                        navigateTopLevel(StitchProRoutes.CUSTOMERS)
                                    },
                                    onNewOrder = {
                                        navController.navigate(StitchProRoutes.orderForm())
                                    },
                                    onRecordPayment = {
                                        pendingRecordPayment = true
                                        navigateTopLevel(StitchProRoutes.FINANCE)
                                    },
                                    onAddMeasurement = {
                                        navController.navigate(StitchProRoutes.measurementEditor())
                                    },
                                    onAddExpense = {
                                        pendingAddExpense = true
                                        navController.navigate(StitchProRoutes.EXPENSES)
                                    },
                                    onOpenOrder = { orderId ->
                                        navController.navigate(StitchProRoutes.orderDetail(orderId))
                                    },
                                    onOpenOrdersTab = { navigateTopLevel(StitchProRoutes.ORDERS) },
                                    onOpenCustomersTab = { navigateTopLevel(StitchProRoutes.CUSTOMERS) },
                                    onOpenCalendar = { navController.navigate(StitchProRoutes.CALENDAR) }
                                )
                            }

                            composable(StitchProRoutes.CUSTOMERS) {
                                CustomersScreen(
                                    customers = customers,
                                    orders = orders,
                                    showAddDialogInitially = pendingAddCustomer,
                                    onConsumeAddFlag = { pendingAddCustomer = false },
                                    onOpenCustomerDetail = { id ->
                                        navController.navigate(StitchProRoutes.customerDetail(id))
                                    },
                                    viewModel = viewModel
                                )
                            }

                            composable(
                                route = StitchProRoutes.CUSTOMER_DETAIL,
                                arguments = listOf(navArgument("customerId") { type = NavType.LongType })
                            ) { entry ->
                                val customerId = entry.arguments?.getLong("customerId") ?: 0L
                                CustomerDetailScreen(
                                    customerId = customerId,
                                    currencySymbol = preferences.currencySymbol,
                                    viewModel = viewModel,
                                    onBack = { navController.popBackStack() },
                                    onNewOrderForCustomer = { cId ->
                                        navController.navigate(StitchProRoutes.orderForm(customerId = cId))
                                    },
                                    onAddMeasurementForCustomer = { cId ->
                                        navController.navigate(StitchProRoutes.measurementEditor(customerId = cId))
                                    },
                                    onEditMeasurement = { cId, mId ->
                                        navController.navigate(
                                            StitchProRoutes.measurementEditor(customerId = cId, measurementId = mId)
                                        )
                                    },
                                    onOpenOrder = { oId ->
                                        navController.navigate(StitchProRoutes.orderDetail(oId))
                                    },
                                    onOpenReceipt = { pId ->
                                        navController.navigate(StitchProRoutes.receipt(pId))
                                    }
                                )
                            }

                            composable(StitchProRoutes.MEASUREMENTS) {
                                MeasurementsDirectoryScreen(
                                    customers = customers,
                                    measurements = measurements,
                                    viewModel = viewModel,
                                    onBack = { navController.popBackStack() },
                                    onOpenEditor = { cId, mId ->
                                        navController.navigate(
                                            StitchProRoutes.measurementEditor(customerId = cId, measurementId = mId)
                                        )
                                    }
                                )
                            }

                            composable(
                                route = StitchProRoutes.MEASUREMENT_EDITOR,
                                arguments = listOf(
                                    navArgument("customerId") { type = NavType.LongType; defaultValue = -1L },
                                    navArgument("measurementId") { type = NavType.LongType; defaultValue = -1L }
                                )
                            ) { entry ->
                                val cId = entry.arguments?.getLong("customerId")?.takeIf { it > 0L }
                                val mId = entry.arguments?.getLong("measurementId")?.takeIf { it > 0L }
                                val existing = measurements.firstOrNull { it.id == mId }
                                MeasurementEditorScreen(
                                    customers = customers,
                                    initialCustomerId = cId,
                                    existingProfile = existing,
                                    defaultUnit = preferences.defaultMeasurementUnit,
                                    viewModel = viewModel,
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable(StitchProRoutes.ORDERS) {
                                OrdersScreen(
                                    orders = ordersWithCustomers,
                                    currencySymbol = preferences.currencySymbol,
                                    onOpenOrderDetail = { id ->
                                        navController.navigate(StitchProRoutes.orderDetail(id))
                                    },
                                    onNewOrder = {
                                        navController.navigate(StitchProRoutes.orderForm())
                                    }
                                )
                            }

                            composable(
                                route = StitchProRoutes.ORDER_FORM,
                                arguments = listOf(
                                    navArgument("customerId") { type = NavType.LongType; defaultValue = -1L },
                                    navArgument("orderId") { type = NavType.LongType; defaultValue = -1L }
                                )
                            ) { entry ->
                                val cId = entry.arguments?.getLong("customerId")?.takeIf { it > 0L }
                                val oId = entry.arguments?.getLong("orderId")?.takeIf { it > 0L }
                                val existing = orders.firstOrNull { it.id == oId }
                                OrderFormScreen(
                                    customers = customers,
                                    measurements = measurements,
                                    initialCustomerId = cId,
                                    existingOrder = existing,
                                    currencySymbol = preferences.currencySymbol,
                                    viewModel = viewModel,
                                    onBack = { navController.popBackStack() },
                                    onOrderSaved = { savedId ->
                                        navController.popBackStack()
                                        if (existing == null) {
                                            navController.navigate(StitchProRoutes.orderDetail(savedId))
                                        }
                                    }
                                )
                            }

                            composable(
                                route = StitchProRoutes.ORDER_DETAIL,
                                arguments = listOf(navArgument("orderId") { type = NavType.LongType })
                            ) { entry ->
                                val orderId = entry.arguments?.getLong("orderId") ?: 0L
                                OrderDetailScreen(
                                    orderId = orderId,
                                    currencySymbol = preferences.currencySymbol,
                                    viewModel = viewModel,
                                    onBack = { navController.popBackStack() },
                                    onEditOrder = { oId ->
                                        navController.navigate(StitchProRoutes.orderForm(orderId = oId))
                                    },
                                    onOpenCustomer = { cId ->
                                        navController.navigate(StitchProRoutes.customerDetail(cId))
                                    },
                                    onOpenReceipt = { pId ->
                                        navController.navigate(StitchProRoutes.receipt(pId))
                                    }
                                )
                            }

                            composable(StitchProRoutes.FINANCE) {
                                FinanceScreen(
                                    payments = paymentsWithDetails,
                                    orders = ordersWithCustomers,
                                    reports = reports,
                                    currencySymbol = preferences.currencySymbol,
                                    showRecordDialogInitially = pendingRecordPayment,
                                    onConsumeRecordFlag = { pendingRecordPayment = false },
                                    viewModel = viewModel,
                                    onOpenReceipt = { pId ->
                                        navController.navigate(StitchProRoutes.receipt(pId))
                                    },
                                    onOpenOrder = { oId ->
                                        navController.navigate(StitchProRoutes.orderDetail(oId))
                                    }
                                )
                            }

                            composable(
                                route = StitchProRoutes.RECEIPT,
                                arguments = listOf(navArgument("paymentId") { type = NavType.LongType })
                            ) { entry ->
                                val paymentId = entry.arguments?.getLong("paymentId") ?: 0L
                                ReceiptPreviewScreen(
                                    paymentId = paymentId,
                                    payments = paymentsWithDetails,
                                    business = preferences,
                                    viewModel = viewModel,
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable(StitchProRoutes.MORE) {
                                MoreHubScreen(
                                    businessName = preferences.businessName,
                                    onOpenMeasurements = { navController.navigate(StitchProRoutes.MEASUREMENTS) },
                                    onOpenCalendar = { navController.navigate(StitchProRoutes.CALENDAR) },
                                    onOpenInventory = { navController.navigate(StitchProRoutes.INVENTORY) },
                                    onOpenExpenses = { navController.navigate(StitchProRoutes.EXPENSES) },
                                    onOpenReports = { navController.navigate(StitchProRoutes.REPORTS) },
                                    onOpenBackup = { navController.navigate(StitchProRoutes.BACKUP) },
                                    onOpenSettings = { navController.navigate(StitchProRoutes.SETTINGS) }
                                )
                            }

                            composable(StitchProRoutes.CALENDAR) {
                                DeliveryCalendarScreen(
                                    orders = ordersWithCustomers,
                                    viewModel = viewModel,
                                    onBack = { navController.popBackStack() },
                                    onOpenOrder = { oId ->
                                        navController.navigate(StitchProRoutes.orderDetail(oId))
                                    }
                                )
                            }

                            composable(StitchProRoutes.INVENTORY) {
                                InventoryScreen(
                                    items = inventoryItems,
                                    logs = inventoryLogs,
                                    currencySymbol = preferences.currencySymbol,
                                    viewModel = viewModel,
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable(StitchProRoutes.EXPENSES) {
                                ExpensesScreen(
                                    expenses = expenses,
                                    reports = reports,
                                    currencySymbol = preferences.currencySymbol,
                                    showAddInitially = pendingAddExpense,
                                    onConsumeAddFlag = { pendingAddExpense = false },
                                    viewModel = viewModel,
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable(StitchProRoutes.REPORTS) {
                                ReportsScreen(
                                    reports = reports,
                                    currencySymbol = preferences.currencySymbol,
                                    onBack = { navController.popBackStack() },
                                    onOpenCustomer = { cId ->
                                        navController.navigate(StitchProRoutes.customerDetail(cId))
                                    }
                                )
                            }

                            composable(StitchProRoutes.BACKUP) {
                                BackupAndRestoreScreen(
                                    viewModel = viewModel,
                                    onBack = { navController.popBackStack() }
                                )
                            }

                            composable(StitchProRoutes.SETTINGS) {
                                SettingsScreen(
                                    preferences = preferences,
                                    hasDemoData = hasDemoData,
                                    viewModel = viewModel,
                                    onOpenBackup = { navController.navigate(StitchProRoutes.BACKUP) },
                                    onBack = { navController.popBackStack() }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
