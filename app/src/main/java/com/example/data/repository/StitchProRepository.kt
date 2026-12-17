package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.StitchProDatabase
import com.example.data.local.entity.ClothingOrderEntity
import com.example.data.local.entity.CustomerEntity
import com.example.data.local.entity.ExpenseEntity
import com.example.data.local.entity.InventoryItemEntity
import com.example.data.local.entity.InventoryLogEntity
import com.example.data.local.entity.MeasurementProfileEntity
import com.example.data.local.entity.PaymentEntity
import com.example.domain.model.ClothingCategory
import com.example.domain.model.ExpenseCategory
import com.example.domain.model.InventoryCategory
import com.example.domain.model.OrderStatus
import com.example.domain.model.PaymentMethod
import com.example.domain.model.PaymentType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.util.Calendar

sealed class PaymentResult {
    data class Success(val payment: PaymentEntity) : PaymentResult()
    data class Error(val message: String) : PaymentResult()
}

class StitchProRepository(private val db: StitchProDatabase) {
    private val customerDao = db.customerDao()
    private val measurementDao = db.measurementDao()
    private val orderDao = db.orderDao()
    private val paymentDao = db.paymentDao()
    private val inventoryDao = db.inventoryDao()
    private val expenseDao = db.expenseDao()

    val customers: Flow<List<CustomerEntity>> = customerDao.getAllCustomers()
    val measurements: Flow<List<MeasurementProfileEntity>> = measurementDao.getAllMeasurements()
    val orders: Flow<List<ClothingOrderEntity>> = orderDao.getAllOrders()
    val payments: Flow<List<PaymentEntity>> = paymentDao.getAllPayments()
    val inventoryItems: Flow<List<InventoryItemEntity>> = inventoryDao.getAllItems()
    val inventoryLogs: Flow<List<InventoryLogEntity>> = inventoryDao.getAllLogs()
    val expenses: Flow<List<ExpenseEntity>> = expenseDao.getAllExpenses()

    val hasDemoData: Flow<Boolean> = combine(customers, orders, inventoryItems, expenses) { c, o, i, e ->
        c.any { it.isDemo } || o.any { it.isDemo } || i.any { it.isDemo } || e.any { it.isDemo }
    }

    fun observeCustomer(id: Long): Flow<CustomerEntity?> = customerDao.observeCustomer(id)
    fun observeCustomerMeasurements(customerId: Long): Flow<List<MeasurementProfileEntity>> =
        measurementDao.getMeasurementsForCustomer(customerId)
    fun observeCustomerOrders(customerId: Long): Flow<List<ClothingOrderEntity>> =
        orderDao.getOrdersForCustomer(customerId)
    fun observeCustomerPayments(customerId: Long): Flow<List<PaymentEntity>> =
        paymentDao.getPaymentsForCustomer(customerId)
    fun observeOrder(orderId: Long): Flow<ClothingOrderEntity?> = orderDao.observeOrder(orderId)
    fun observeOrderPayments(orderId: Long): Flow<List<PaymentEntity>> =
        paymentDao.getPaymentsForOrder(orderId)
    fun observeInventoryLogs(itemId: Long): Flow<List<InventoryLogEntity>> =
        inventoryDao.getLogsForItem(itemId)

    suspend fun generateNextCustomerCode(): String {
        val existing = customerDao.getAllCustomersOnce()
        val maxNum = existing.mapNotNull {
            it.customerCode.removePrefix("CUST-").toIntOrNull()
        }.maxOrNull() ?: 1000
        return "CUST-${maxNum + 1}"
    }

    suspend fun generateNextOrderNumber(): String {
        val year = Calendar.getInstance().get(Calendar.YEAR)
        val prefix = "SP-$year-"
        val existing = orderDao.getAllOrdersOnce()
        val maxNum = existing.mapNotNull {
            if (it.orderNumber.startsWith(prefix)) it.orderNumber.removePrefix(prefix).toIntOrNull()
            else null
        }.maxOrNull() ?: 0
        return "$prefix${(maxNum + 1).toString().padStart(3, '0')}"
    }

    suspend fun generateNextReceiptNumber(): String {
        val year = Calendar.getInstance().get(Calendar.YEAR)
        val prefix = "RCP-$year-"
        val existing = paymentDao.getAllPaymentsOnce()
        val maxNum = existing.mapNotNull {
            if (it.receiptNumber.startsWith(prefix)) it.receiptNumber.removePrefix(prefix).toIntOrNull()
            else null
        }.maxOrNull() ?: 0
        return "$prefix${(maxNum + 1).toString().padStart(4, '0')}"
    }

    suspend fun saveCustomer(customer: CustomerEntity): Long {
        val now = System.currentTimeMillis()
        return if (customer.id == 0L) {
            val code = customer.customerCode.ifBlank { generateNextCustomerCode() }
            customerDao.insert(customer.copy(customerCode = code, createdAt = now, updatedAt = now))
        } else {
            customerDao.update(customer.copy(updatedAt = now))
            customer.id
        }
    }

    suspend fun deleteCustomer(customer: CustomerEntity) {
        customerDao.delete(customer)
    }

    suspend fun saveMeasurement(profile: MeasurementProfileEntity): Long {
        return if (profile.id == 0L) {
            measurementDao.insert(profile)
        } else {
            measurementDao.update(profile)
            profile.id
        }
    }

    suspend fun deleteMeasurement(profile: MeasurementProfileEntity) {
        measurementDao.delete(profile)
    }

    suspend fun createOrder(
        order: ClothingOrderEntity,
        initialDeposit: Double,
        depositMethod: String
    ): Long {
        return db.withTransaction {
            val orderNo = order.orderNumber.ifBlank { generateNextOrderNumber() }
            val safeDeposit = initialDeposit.coerceIn(0.0, order.sewingCharge)
            val savedId = orderDao.insert(
                order.copy(
                    orderNumber = orderNo,
                    depositPaid = safeDeposit,
                    updatedAt = System.currentTimeMillis()
                )
            )
            if (safeDeposit > 0.0) {
                val receiptNo = generateNextReceiptNumber()
                paymentDao.insert(
                    PaymentEntity(
                        receiptNumber = receiptNo,
                        orderId = savedId,
                        customerId = order.customerId,
                        amount = safeDeposit,
                        paymentMethod = depositMethod,
                        paymentType = if (safeDeposit >= order.sewingCharge) {
                            PaymentType.FULL_PAYMENT.label
                        } else {
                            PaymentType.DEPOSIT.label
                        },
                        notes = "Initial deposit on order registration",
                        paymentDate = order.orderDate,
                        isDemo = order.isDemo
                    )
                )
            }
            savedId
        }
    }

    suspend fun updateOrder(order: ClothingOrderEntity) {
        orderDao.update(order.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun updateOrderStatus(orderId: Long, newStatus: OrderStatus) {
        val order = orderDao.getOrderById(orderId) ?: return
        val deliveredAt = if (newStatus == OrderStatus.DELIVERED) {
            order.deliveredAt ?: System.currentTimeMillis()
        } else {
            null
        }
        orderDao.update(
            order.copy(
                status = newStatus.name,
                deliveredAt = deliveredAt,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteOrder(order: ClothingOrderEntity) {
        orderDao.delete(order)
    }

    suspend fun recordPayment(
        orderId: Long,
        amount: Double,
        method: String,
        notes: String?,
        paymentDate: Long = System.currentTimeMillis(),
        isAuthorizedAdjustment: Boolean = false
    ): PaymentResult {
        if (amount <= 0.0) {
            return PaymentResult.Error("Payment amount must be greater than zero.")
        }
        return db.withTransaction {
            val order = orderDao.getOrderById(orderId)
                ?: return@withTransaction PaymentResult.Error("Order not found.")
            val outstanding = order.outstandingBalance
            if (amount > outstanding + 0.001 && !isAuthorizedAdjustment) {
                return@withTransaction PaymentResult.Error(
                    "Payment exceeds the outstanding balance. Enable Authorised Adjustment to override."
                )
            }

            val totalPaidNow = order.depositPaid + amount
            val type = when {
                isAuthorizedAdjustment && amount > outstanding -> PaymentType.AUTHORISED_ADJUSTMENT.label
                totalPaidNow >= order.sewingCharge - 0.001 -> PaymentType.FULL_PAYMENT.label
                order.depositPaid <= 0.0 -> PaymentType.DEPOSIT.label
                else -> PaymentType.PART_PAYMENT.label
            }
            val receiptNo = generateNextReceiptNumber()
            val payment = PaymentEntity(
                receiptNumber = receiptNo,
                orderId = order.id,
                customerId = order.customerId,
                amount = amount,
                paymentMethod = method,
                paymentType = type,
                isAuthorizedAdjustment = isAuthorizedAdjustment,
                notes = notes?.takeIf { it.isNotBlank() },
                paymentDate = paymentDate
            )
            val paymentId = paymentDao.insert(payment)
            orderDao.update(
                order.copy(
                    depositPaid = totalPaidNow,
                    updatedAt = System.currentTimeMillis()
                )
            )
            PaymentResult.Success(payment.copy(id = paymentId))
        }
    }

    suspend fun deletePayment(payment: PaymentEntity) {
        db.withTransaction {
            paymentDao.delete(payment)
            val order = orderDao.getOrderById(payment.orderId)
            if (order != null) {
                val remainingPayments = paymentDao.getPaymentsForOrderOnce(order.id)
                val newPaid = remainingPayments.sumOf { it.amount }
                orderDao.update(
                    order.copy(
                        depositPaid = newPaid,
                        updatedAt = System.currentTimeMillis()
                    )
                )
            }
        }
    }

    suspend fun saveInventoryItem(item: InventoryItemEntity, logNote: String? = null): Long {
        return db.withTransaction {
            val now = System.currentTimeMillis()
            if (item.id == 0L) {
                val id = inventoryDao.insertItem(item.copy(updatedAt = now))
                inventoryDao.insertLog(
                    InventoryLogEntity(
                        itemId = id,
                        changeAmount = item.quantity,
                        actionType = "Added",
                        note = logNote ?: "Initial stock added",
                        timestamp = now,
                        isDemo = item.isDemo
                    )
                )
                id
            } else {
                val old = inventoryDao.getItemById(item.id)
                inventoryDao.updateItem(item.copy(updatedAt = now))
                val diff = item.quantity - (old?.quantity ?: item.quantity)
                if (diff != 0.0) {
                    inventoryDao.insertLog(
                        InventoryLogEntity(
                            itemId = item.id,
                            changeAmount = diff,
                            actionType = if (diff > 0) "Restocked" else "Used",
                            note = logNote ?: "Stock updated",
                            timestamp = now,
                            isDemo = item.isDemo
                        )
                    )
                }
                item.id
            }
        }
    }

    suspend fun adjustInventoryStock(
        itemId: Long,
        delta: Double,
        actionType: String,
        note: String?
    ): Boolean {
        return db.withTransaction {
            val item = inventoryDao.getItemById(itemId) ?: return@withTransaction false
            val newQty = (item.quantity + delta).coerceAtLeast(0.0)
            val actualDelta = newQty - item.quantity
            inventoryDao.updateItem(item.copy(quantity = newQty, updatedAt = System.currentTimeMillis()))
            inventoryDao.insertLog(
                InventoryLogEntity(
                    itemId = item.id,
                    changeAmount = actualDelta,
                    actionType = actionType,
                    note = note?.takeIf { it.isNotBlank() },
                    timestamp = System.currentTimeMillis()
                )
            )
            true
        }
    }

    suspend fun deleteInventoryItem(item: InventoryItemEntity) {
        inventoryDao.deleteItem(item)
    }

    suspend fun saveExpense(expense: ExpenseEntity): Long {
        return if (expense.id == 0L) {
            expenseDao.insert(expense)
        } else {
            expenseDao.update(expense)
            expense.id
        }
    }

    suspend fun deleteExpense(expense: ExpenseEntity) {
        expenseDao.delete(expense)
    }

    suspend fun loadDemoData() {
        db.withTransaction {
            // Avoid duplicating demo data if already loaded
            if (customerDao.getAllCustomersOnce().any { it.isDemo }) return@withTransaction

            val now = System.currentTimeMillis()
            val dayMs = 24L * 60L * 60L * 1000L

            val c1 = customerDao.insert(
                CustomerEntity(
                    customerCode = generateNextCustomerCode(),
                    fullName = "Amaka Okafor",
                    phoneNumber = "+234 803 451 9821",
                    email = "amaka.okafor@example.com",
                    address = "14 Admiralty Way, Lekki Phase 1, Lagos",
                    notes = "Prefers structured shoulders and silk lining",
                    isDemo = true,
                    createdAt = now - 15 * dayMs,
                    updatedAt = now - 2 * dayMs
                )
            )
            val c2 = customerDao.insert(
                CustomerEntity(
                    customerCode = generateNextCustomerCode(),
                    fullName = "Chinedu Adeyemi",
                    phoneNumber = "+234 809 224 7710",
                    email = "chinedu.a@example.com",
                    address = "28 Maitama Crescent, Abuja",
                    notes = "Regular Senator & Agbada VIP client",
                    isDemo = true,
                    createdAt = now - 12 * dayMs,
                    updatedAt = now - 1 * dayMs
                )
            )
            val c3 = customerDao.insert(
                CustomerEntity(
                    customerCode = generateNextCustomerCode(),
                    fullName = "Zainab Bello",
                    phoneNumber = "+234 812 663 4409",
                    address = "7B Isaac John Street, Ikeja GRA",
                    notes = "Bridal party lead",
                    isDemo = true,
                    createdAt = now - 8 * dayMs,
                    updatedAt = now
                )
            )

            val m1 = measurementDao.insert(
                MeasurementProfileEntity(
                    customerId = c1,
                    profileName = "Evening & Bridal Fit",
                    unit = "IN",
                    recordedAt = now - 14 * dayMs,
                    shoulder = 15.5, bustChest = 37.0, underBust = 31.5, waist = 29.5,
                    upperWaist = 28.5, hip = 41.0, armhole = 16.5, sleeveLength = 23.0,
                    sleeveCircumference = 12.5, neck = 14.0, backLength = 16.0, frontLength = 16.5,
                    fullGownLength = 60.0, skirtLength = 42.0, blouseLength = 24.0,
                    shoulderToBust = 10.5, shoulderToWaist = 16.0, shoulderToKnee = 39.0,
                    notes = "Add 1 inch heel allowance on full gowns",
                    isDemo = true
                )
            )
            val m2 = measurementDao.insert(
                MeasurementProfileEntity(
                    customerId = c2,
                    profileName = "Senator & Agbada Block",
                    unit = "IN",
                    recordedAt = now - 12 * dayMs,
                    shoulder = 18.5, bustChest = 42.0, waist = 36.0, hip = 41.5,
                    armhole = 19.0, sleeveLength = 25.0, sleeveCircumference = 14.5,
                    neck = 16.5, backLength = 31.0, frontLength = 31.5,
                    trouserWaist = 36.0, lowerHip = 41.5, thigh = 25.0, knee = 18.5,
                    trouserLength = 42.5, inseam = 31.0, crotch = 12.5, ankle = 14.0,
                    notes = "Slim-tapered trouser finish",
                    isDemo = true
                )
            )
            val m3 = measurementDao.insert(
                MeasurementProfileEntity(
                    customerId = c3,
                    profileName = "Bespoke Gown",
                    unit = "IN",
                    recordedAt = now - 7 * dayMs,
                    shoulder = 14.5, bustChest = 35.0, underBust = 29.5, waist = 27.0,
                    hip = 38.5, armhole = 15.5, sleeveLength = 22.0, neck = 13.5,
                    fullGownLength = 58.0, shoulderToBust = 10.0, shoulderToWaist = 15.0,
                    isDemo = true
                )
            )

            val o1 = orderDao.insert(
                ClothingOrderEntity(
                    orderNumber = generateNextOrderNumber(),
                    customerId = c2,
                    measurementProfileId = m2,
                    clothingCategory = ClothingCategory.AGBADA.displayName,
                    designDescription = "3-piece Champagne Gold Embroidered Agbada with inner Senator top",
                    fabricType = "Cashmere Wool",
                    fabricColor = "Ivory Cream",
                    outfitCount = 1,
                    customerSuppliedFabric = true,
                    additionalMaterials = "Gold bullion embroidery thread, bone buttons",
                    sewingCharge = 120000.0,
                    depositPaid = 70000.0,
                    orderDate = now - 10 * dayMs,
                    expectedDeliveryDate = now + 2 * dayMs,
                    status = OrderStatus.SEWING_IN_PROGRESS.name,
                    specialInstructions = "Monogram initials C.A inside collar",
                    isDemo = true
                )
            )
            val o2 = orderDao.insert(
                ClothingOrderEntity(
                    orderNumber = generateNextOrderNumber(),
                    customerId = c1,
                    measurementProfileId = m1,
                    clothingCategory = ClothingCategory.DRESSES.displayName,
                    designDescription = "Corseted Aso-Oke & Silk Evening Gown with draped train",
                    fabricType = "Silk Satin & Lace",
                    fabricColor = "Champagne & Burgundy",
                    outfitCount = 1,
                    customerSuppliedFabric = false,
                    additionalMaterials = "Boning, invisible zip, silk lining",
                    sewingCharge = 85000.0,
                    depositPaid = 85000.0,
                    orderDate = now - 14 * dayMs,
                    expectedDeliveryDate = now,
                    status = OrderStatus.READY_FOR_COLLECTION.name,
                    specialInstructions = "Steam press before customer pickup",
                    isDemo = true
                )
            )
            val o3 = orderDao.insert(
                ClothingOrderEntity(
                    orderNumber = generateNextOrderNumber(),
                    customerId = c3,
                    measurementProfileId = m3,
                    clothingCategory = ClothingCategory.WEDDING.displayName,
                    designDescription = "Beaded reception mermaid dress with detachable cape",
                    fabricType = "French Lace",
                    fabricColor = "Pearl Ivory",
                    outfitCount = 1,
                    customerSuppliedFabric = true,
                    additionalMaterials = "Pearl trim, horsehair braid",
                    sewingCharge = 150000.0,
                    depositPaid = 50000.0,
                    orderDate = now - 9 * dayMs,
                    expectedDeliveryDate = now - 1 * dayMs, // 1 overdue sample
                    status = OrderStatus.FINISHING.name,
                    isDemo = true
                )
            )
            val o4 = orderDao.insert(
                ClothingOrderEntity(
                    orderNumber = generateNextOrderNumber(),
                    customerId = c2,
                    measurementProfileId = m2,
                    clothingCategory = ClothingCategory.SENATOR.displayName,
                    designDescription = "Midnight Black tailored Senator suit with cufflinks",
                    fabricType = "Italian Wool",
                    fabricColor = "Charcoal Black",
                    outfitCount = 2,
                    customerSuppliedFabric = false,
                    sewingCharge = 70000.0,
                    depositPaid = 70000.0,
                    orderDate = now - 20 * dayMs,
                    expectedDeliveryDate = now - 5 * dayMs,
                    deliveredAt = now - 5 * dayMs,
                    status = OrderStatus.DELIVERED.name,
                    isDemo = true
                )
            )

            paymentDao.insert(
                PaymentEntity(
                    receiptNumber = generateNextReceiptNumber(),
                    orderId = o1,
                    customerId = c2,
                    amount = 70000.0,
                    paymentMethod = PaymentMethod.BANK_TRANSFER.label,
                    paymentType = PaymentType.DEPOSIT.label,
                    notes = "Initial deposit for Agbada",
                    paymentDate = now - 10 * dayMs,
                    isDemo = true
                )
            )
            paymentDao.insert(
                PaymentEntity(
                    receiptNumber = generateNextReceiptNumber(),
                    orderId = o2,
                    customerId = c1,
                    amount = 50000.0,
                    paymentMethod = PaymentMethod.POS.label,
                    paymentType = PaymentType.DEPOSIT.label,
                    paymentDate = now - 14 * dayMs,
                    isDemo = true
                )
            )
            paymentDao.insert(
                PaymentEntity(
                    receiptNumber = generateNextReceiptNumber(),
                    orderId = o2,
                    customerId = c1,
                    amount = 35000.0,
                    paymentMethod = PaymentMethod.BANK_TRANSFER.label,
                    paymentType = PaymentType.FULL_PAYMENT.label,
                    notes = "Balance settled prior to fitting",
                    paymentDate = now - 2 * dayMs,
                    isDemo = true
                )
            )
            paymentDao.insert(
                PaymentEntity(
                    receiptNumber = generateNextReceiptNumber(),
                    orderId = o3,
                    customerId = c3,
                    amount = 50000.0,
                    paymentMethod = PaymentMethod.CASH.label,
                    paymentType = PaymentType.DEPOSIT.label,
                    paymentDate = now - 9 * dayMs,
                    isDemo = true
                )
            )
            paymentDao.insert(
                PaymentEntity(
                    receiptNumber = generateNextReceiptNumber(),
                    orderId = o4,
                    customerId = c2,
                    amount = 70000.0,
                    paymentMethod = PaymentMethod.BANK_TRANSFER.label,
                    paymentType = PaymentType.FULL_PAYMENT.label,
                    paymentDate = now - 6 * dayMs,
                    isDemo = true
                )
            )

            val inv1 = inventoryDao.insertItem(
                InventoryItemEntity(
                    name = "Egyptian Cotton Lining (Cream)",
                    category = InventoryCategory.LININGS.label,
                    quantity = 24.0,
                    unit = "yards",
                    lowStockThreshold = 8.0,
                    purchasePrice = 3500.0,
                    isDemo = true
                )
            )
            val inv2 = inventoryDao.insertItem(
                InventoryItemEntity(
                    name = "Gold Embroidery Thread Spools",
                    category = InventoryCategory.THREADS.label,
                    quantity = 3.0,
                    unit = "spools",
                    lowStockThreshold = 5.0,
                    purchasePrice = 2200.0,
                    notes = "Low stock - reorder needed",
                    isDemo = true
                )
            )
            val inv3 = inventoryDao.insertItem(
                InventoryItemEntity(
                    name = "Invisible Dress Zippers (22 inch)",
                    category = InventoryCategory.ZIPS.label,
                    quantity = 18.0,
                    unit = "pcs",
                    lowStockThreshold = 6.0,
                    purchasePrice = 600.0,
                    isDemo = true
                )
            )
            inventoryDao.insertLog(
                InventoryLogEntity(
                    itemId = inv1,
                    changeAmount = 24.0,
                    actionType = "Added",
                    note = "Opening atelier stock",
                    timestamp = now - 10 * dayMs,
                    isDemo = true
                )
            )
            inventoryDao.insertLog(
                InventoryLogEntity(
                    itemId = inv2,
                    changeAmount = 3.0,
                    actionType = "Added",
                    note = "Opening atelier stock",
                    timestamp = now - 10 * dayMs,
                    isDemo = true
                )
            )
            inventoryDao.insertLog(
                InventoryLogEntity(
                    itemId = inv3,
                    changeAmount = 18.0,
                    actionType = "Added",
                    note = "Opening atelier stock",
                    timestamp = now - 10 * dayMs,
                    isDemo = true
                )
            )

            expenseDao.insert(
                ExpenseEntity(
                    category = ExpenseCategory.ELECTRICITY.label,
                    amount = 18500.0,
                    expenseDate = now - 6 * dayMs,
                    description = "Prepaid meter & generator fuel for workshop",
                    isDemo = true
                )
            )
            expenseDao.insert(
                ExpenseEntity(
                    category = ExpenseCategory.FABRIC_PURCHASES.label,
                    amount = 42000.0,
                    expenseDate = now - 11 * dayMs,
                    description = "Silk satin & bridal lace bundle",
                    isDemo = true
                )
            )
            expenseDao.insert(
                ExpenseEntity(
                    category = ExpenseCategory.STAFF_PAYMENTS.label,
                    amount = 65000.0,
                    expenseDate = now - 3 * dayMs,
                    description = "Senior tailor & beading apprentice weekly pay",
                    isDemo = true
                )
            )
        }
    }

    suspend fun removeDemoData() {
        db.withTransaction {
            paymentDao.deleteDemoPayments()
            orderDao.deleteDemoOrders()
            measurementDao.deleteDemoMeasurements()
            customerDao.deleteDemoCustomers()
            inventoryDao.deleteDemoLogs()
            inventoryDao.deleteDemoItems()
            expenseDao.deleteDemoExpenses()
        }
    }
}
