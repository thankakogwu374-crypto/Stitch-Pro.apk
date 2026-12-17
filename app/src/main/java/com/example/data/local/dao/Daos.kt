package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entity.ClothingOrderEntity
import com.example.data.local.entity.CustomerEntity
import com.example.data.local.entity.ExpenseEntity
import com.example.data.local.entity.InventoryItemEntity
import com.example.data.local.entity.InventoryLogEntity
import com.example.data.local.entity.MeasurementProfileEntity
import com.example.data.local.entity.PaymentEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CustomerDao {
    @Query("SELECT * FROM customers ORDER BY fullName COLLATE NOCASE ASC")
    fun getAllCustomers(): Flow<List<CustomerEntity>>

    @Query("SELECT * FROM customers ORDER BY fullName COLLATE NOCASE ASC")
    suspend fun getAllCustomersOnce(): List<CustomerEntity>

    @Query("SELECT * FROM customers WHERE id = :id")
    fun observeCustomer(id: Long): Flow<CustomerEntity?>

    @Query("SELECT * FROM customers WHERE id = :id")
    suspend fun getCustomerById(id: Long): CustomerEntity?

    @Query("SELECT COUNT(*) FROM customers")
    suspend fun getCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(customer: CustomerEntity): Long

    @Update
    suspend fun update(customer: CustomerEntity)

    @Delete
    suspend fun delete(customer: CustomerEntity)

    @Query("DELETE FROM customers WHERE isDemo = 1")
    suspend fun deleteDemoCustomers()

    @Query("DELETE FROM customers")
    suspend fun deleteAll()
}

@Dao
interface MeasurementDao {
    @Query("SELECT * FROM measurements ORDER BY recordedAt DESC")
    fun getAllMeasurements(): Flow<List<MeasurementProfileEntity>>

    @Query("SELECT * FROM measurements ORDER BY recordedAt DESC")
    suspend fun getAllMeasurementsOnce(): List<MeasurementProfileEntity>

    @Query("SELECT * FROM measurements WHERE customerId = :customerId ORDER BY recordedAt DESC")
    fun getMeasurementsForCustomer(customerId: Long): Flow<List<MeasurementProfileEntity>>

    @Query("SELECT * FROM measurements WHERE id = :id")
    suspend fun getMeasurementById(id: Long): MeasurementProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(profile: MeasurementProfileEntity): Long

    @Update
    suspend fun update(profile: MeasurementProfileEntity)

    @Delete
    suspend fun delete(profile: MeasurementProfileEntity)

    @Query("DELETE FROM measurements WHERE isDemo = 1")
    suspend fun deleteDemoMeasurements()

    @Query("DELETE FROM measurements")
    suspend fun deleteAll()
}

@Dao
interface OrderDao {
    @Query("SELECT * FROM orders ORDER BY orderDate DESC")
    fun getAllOrders(): Flow<List<ClothingOrderEntity>>

    @Query("SELECT * FROM orders ORDER BY orderDate DESC")
    suspend fun getAllOrdersOnce(): List<ClothingOrderEntity>

    @Query("SELECT * FROM orders WHERE customerId = :customerId ORDER BY orderDate DESC")
    fun getOrdersForCustomer(customerId: Long): Flow<List<ClothingOrderEntity>>

    @Query("SELECT * FROM orders WHERE id = :id")
    fun observeOrder(id: Long): Flow<ClothingOrderEntity?>

    @Query("SELECT * FROM orders WHERE id = :id")
    suspend fun getOrderById(id: Long): ClothingOrderEntity?

    @Query("SELECT COUNT(*) FROM orders")
    suspend fun getCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(order: ClothingOrderEntity): Long

    @Update
    suspend fun update(order: ClothingOrderEntity)

    @Delete
    suspend fun delete(order: ClothingOrderEntity)

    @Query("DELETE FROM orders WHERE isDemo = 1")
    suspend fun deleteDemoOrders()

    @Query("DELETE FROM orders")
    suspend fun deleteAll()
}

@Dao
interface PaymentDao {
    @Query("SELECT * FROM payments ORDER BY paymentDate DESC")
    fun getAllPayments(): Flow<List<PaymentEntity>>

    @Query("SELECT * FROM payments ORDER BY paymentDate DESC")
    suspend fun getAllPaymentsOnce(): List<PaymentEntity>

    @Query("SELECT * FROM payments WHERE orderId = :orderId ORDER BY paymentDate DESC")
    fun getPaymentsForOrder(orderId: Long): Flow<List<PaymentEntity>>

    @Query("SELECT * FROM payments WHERE orderId = :orderId ORDER BY paymentDate DESC")
    suspend fun getPaymentsForOrderOnce(orderId: Long): List<PaymentEntity>

    @Query("SELECT * FROM payments WHERE customerId = :customerId ORDER BY paymentDate DESC")
    fun getPaymentsForCustomer(customerId: Long): Flow<List<PaymentEntity>>

    @Query("SELECT * FROM payments WHERE id = :id")
    suspend fun getPaymentById(id: Long): PaymentEntity?

    @Query("SELECT COUNT(*) FROM payments")
    suspend fun getCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(payment: PaymentEntity): Long

    @Delete
    suspend fun delete(payment: PaymentEntity)

    @Query("DELETE FROM payments WHERE isDemo = 1")
    suspend fun deleteDemoPayments()

    @Query("DELETE FROM payments")
    suspend fun deleteAll()
}

@Dao
interface InventoryDao {
    @Query("SELECT * FROM inventory_items ORDER BY name COLLATE NOCASE ASC")
    fun getAllItems(): Flow<List<InventoryItemEntity>>

    @Query("SELECT * FROM inventory_items ORDER BY name COLLATE NOCASE ASC")
    suspend fun getAllItemsOnce(): List<InventoryItemEntity>

    @Query("SELECT * FROM inventory_logs ORDER BY timestamp DESC")
    fun getAllLogs(): Flow<List<InventoryLogEntity>>

    @Query("SELECT * FROM inventory_logs ORDER BY timestamp DESC")
    suspend fun getAllLogsOnce(): List<InventoryLogEntity>

    @Query("SELECT * FROM inventory_logs WHERE itemId = :itemId ORDER BY timestamp DESC")
    fun getLogsForItem(itemId: Long): Flow<List<InventoryLogEntity>>

    @Query("SELECT * FROM inventory_items WHERE id = :id")
    suspend fun getItemById(id: Long): InventoryItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItem(item: InventoryItemEntity): Long

    @Update
    suspend fun updateItem(item: InventoryItemEntity)

    @Delete
    suspend fun deleteItem(item: InventoryItemEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: InventoryLogEntity): Long

    @Query("DELETE FROM inventory_logs WHERE isDemo = 1")
    suspend fun deleteDemoLogs()

    @Query("DELETE FROM inventory_items WHERE isDemo = 1")
    suspend fun deleteDemoItems()

    @Query("DELETE FROM inventory_logs")
    suspend fun deleteAllLogs()

    @Query("DELETE FROM inventory_items")
    suspend fun deleteAllItems()
}

@Dao
interface ExpenseDao {
    @Query("SELECT * FROM expenses ORDER BY expenseDate DESC")
    fun getAllExpenses(): Flow<List<ExpenseEntity>>

    @Query("SELECT * FROM expenses ORDER BY expenseDate DESC")
    suspend fun getAllExpensesOnce(): List<ExpenseEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(expense: ExpenseEntity): Long

    @Update
    suspend fun update(expense: ExpenseEntity)

    @Delete
    suspend fun delete(expense: ExpenseEntity)

    @Query("DELETE FROM expenses WHERE isDemo = 1")
    suspend fun deleteDemoExpenses()

    @Query("DELETE FROM expenses")
    suspend fun deleteAll()
}
