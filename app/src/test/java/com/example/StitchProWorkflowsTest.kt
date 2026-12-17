package com.example

import android.content.Context
import android.net.Uri
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.backup.BackupManager
import com.example.data.backup.RestoreMode
import com.example.data.local.StitchProDatabase
import com.example.data.local.entity.ClothingOrderEntity
import com.example.data.local.entity.CustomerEntity
import com.example.data.local.entity.ExpenseEntity
import com.example.data.local.entity.InventoryItemEntity
import com.example.data.local.entity.MeasurementProfileEntity
import com.example.data.preferences.BusinessPreferences
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.PaymentResult
import com.example.data.repository.StitchProRepository
import com.example.data.storage.LocalImageStorage
import com.example.domain.model.ClothingCategory
import com.example.domain.model.ExpenseCategory
import com.example.domain.model.InventoryCategory
import com.example.domain.model.MeasurementUnit
import com.example.domain.model.OrderStatus
import com.example.domain.model.PaymentMethod
import com.example.util.Formatters
import com.example.util.ReceiptData
import com.example.util.ReceiptPdfGenerator
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class StitchProWorkflowsTest {

    private lateinit var context: Context
    private lateinit var db: StitchProDatabase
    private lateinit var repo: StitchProRepository
    private lateinit var prefsRepo: UserPreferencesRepository
    private lateinit var imageStorage: LocalImageStorage

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, StitchProDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = StitchProRepository(db)
        prefsRepo = UserPreferencesRepository(context)
        imageStorage = LocalImageStorage(context)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `full fashion house business workflow from customer to receipt and backup restore`() = runBlocking {
        // 1. Register a customer
        val customerId = repo.saveCustomer(
            CustomerEntity(
                customerCode = "",
                fullName = "Ngozi Eze",
                phoneNumber = "+234 805 111 2233",
                email = "ngozi@example.com",
                address = "Victoria Island, Lagos"
            )
        )
        val savedCustomer = repo.customers.first().first { it.id == customerId }
        assertTrue(savedCustomer.customerCode.startsWith("CUST-"))

        // 2. Save customer measurements & verify unit conversion
        val convertedWaistCm = Formatters.convertMeasurement(28.0, MeasurementUnit.INCHES, MeasurementUnit.CENTIMETERS)
        assertEquals(71.12, convertedWaistCm!!, 0.01)

        val measId = repo.saveMeasurement(
            MeasurementProfileEntity(
                customerId = customerId,
                profileName = "Bridal Reception Gown",
                unit = MeasurementUnit.INCHES.code,
                shoulder = 15.0,
                bustChest = 36.0,
                waist = 28.0,
                hip = 40.0,
                fullGownLength = 61.0
            )
        )
        assertTrue(measId > 0L)

        // 3 & 4. Create a clothing order with initial deposit
        val orderId = repo.createOrder(
            order = ClothingOrderEntity(
                orderNumber = "",
                customerId = customerId,
                measurementProfileId = measId,
                clothingCategory = ClothingCategory.WEDDING.displayName,
                designDescription = "Ivory silk corseted reception dress",
                fabricType = "Silk Satin",
                fabricColor = "Ivory",
                outfitCount = 1,
                customerSuppliedFabric = true,
                sewingCharge = 50000.0,
                expectedDeliveryDate = System.currentTimeMillis() + 5L * 24L * 60L * 60L * 1000L
            ),
            initialDeposit = 20000.0,
            depositMethod = PaymentMethod.BANK_TRANSFER.label
        )
        val orderAfterDeposit = repo.observeOrder(orderId).first()!!
        assertEquals(30000.0, orderAfterDeposit.outstandingBalance, 0.01)
        assertEquals("₦50,000", Formatters.formatCurrency(orderAfterDeposit.sewingCharge, "₦"))

        // 5. Update sewing progress
        repo.updateOrderStatus(orderId, OrderStatus.SEWING_IN_PROGRESS)
        assertEquals(OrderStatus.SEWING_IN_PROGRESS.name, repo.observeOrder(orderId).first()!!.status)

        // 6. Prevent overpayment without authorised adjustment, then record valid remaining payment
        val overpayResult = repo.recordPayment(
            orderId = orderId,
            amount = 35000.0,
            method = PaymentMethod.CASH.label,
            notes = "Too high",
            isAuthorizedAdjustment = false
        )
        assertTrue(overpayResult is PaymentResult.Error)

        val finalPayResult = repo.recordPayment(
            orderId = orderId,
            amount = 30000.0,
            method = PaymentMethod.POS.label,
            notes = "Balance settled"
        )
        assertTrue(finalPayResult is PaymentResult.Success)
        val finalPayment = (finalPayResult as PaymentResult.Success).payment
        val settledOrder = repo.observeOrder(orderId).first()!!
        assertEquals(0.0, settledOrder.outstandingBalance, 0.01)

        // 7. Generate PDF receipt
        val pdfFile = ReceiptPdfGenerator.generatePdfToFile(
            context,
            ReceiptData(
                payment = finalPayment,
                order = settledOrder,
                customer = savedCustomer,
                business = BusinessPreferences(businessName = "Ngozi Couture House")
            )
        )
        assertTrue(pdfFile.exists() && pdfFile.length() > 100)

        // 8. Mark order as delivered
        repo.updateOrderStatus(orderId, OrderStatus.DELIVERED)
        val deliveredOrder = repo.observeOrder(orderId).first()!!
        assertEquals(OrderStatus.DELIVERED.name, deliveredOrder.status)
        assertNotNull(deliveredOrder.deliveredAt)

        // Inventory & Expense check
        val invId = repo.saveInventoryItem(
            InventoryItemEntity(
                name = "Gold Thread",
                category = InventoryCategory.THREADS.label,
                quantity = 10.0,
                unit = "spools",
                purchasePrice = 1500.0
            )
        )
        repo.adjustInventoryStock(invId, -2.0, "Used", "Reception dress")
        assertEquals(8.0, repo.inventoryItems.first().first { it.id == invId }.quantity, 0.01)

        repo.saveExpense(
            ExpenseEntity(
                category = ExpenseCategory.ELECTRICITY.label,
                amount = 5000.0,
                description = "Workshop power"
            )
        )

        // 10. Export backup ZIP & restore into fresh database
        val backupManager = BackupManager(context, db, prefsRepo, imageStorage)
        val backupFile = File(context.cacheDir, "test_backup.zip")
        val backupUri = Uri.fromFile(backupFile)
        val exportRes = backupManager.exportBackup(backupUri)
        assertTrue(exportRes.isSuccess)

        val inspectRes = backupManager.inspectBackup(backupUri)
        assertTrue(inspectRes.isSuccess)
        assertEquals(1, inspectRes.getOrThrow().customerCount)
        assertEquals(1, inspectRes.getOrThrow().orderCount)
        assertEquals(2, inspectRes.getOrThrow().paymentCount)

        // Restore into a brand-new database instance (simulating clean install/reopen)
        val freshDb = Room.inMemoryDatabaseBuilder(context, StitchProDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val freshBackupManager = BackupManager(context, freshDb, prefsRepo, imageStorage)
        val restoreRes = freshBackupManager.restoreBackup(backupUri, RestoreMode.REPLACE_ALL)
        assertTrue(restoreRes.isSuccess)
        assertEquals(1, freshDb.customerDao().getCount())
        assertEquals(1, freshDb.orderDao().getCount())
        assertEquals(2, freshDb.paymentDao().getCount())
        freshDb.close()
    }
}
