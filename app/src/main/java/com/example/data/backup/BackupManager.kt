package com.example.data.backup

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.example.data.local.StitchProDatabase
import com.example.data.local.entity.ClothingOrderEntity
import com.example.data.local.entity.CustomerEntity
import com.example.data.local.entity.ExpenseEntity
import com.example.data.local.entity.InventoryItemEntity
import com.example.data.local.entity.InventoryLogEntity
import com.example.data.local.entity.MeasurementProfileEntity
import com.example.data.local.entity.PaymentEntity
import com.example.data.preferences.BusinessPreferences
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.storage.LocalImageStorage
import com.example.domain.model.MeasurementUnit
import com.example.domain.model.ThemeMode
import com.example.util.Formatters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

enum class RestoreMode {
    MERGE_KEEP_EXISTING,
    REPLACE_ALL
}

data class BackupSummary(
    val formatVersion: Int,
    val exportedAt: Long,
    val businessName: String,
    val customerCount: Int,
    val measurementCount: Int,
    val orderCount: Int,
    val paymentCount: Int,
    val inventoryCount: Int,
    val expenseCount: Int,
    val photoCount: Int
)

class BackupManager(
    private val context: Context,
    private val db: StitchProDatabase,
    private val prefsRepo: UserPreferencesRepository,
    private val imageStorage: LocalImageStorage
) {
    companion object {
        private const val FORMAT_VERSION = 1
        private const val APP_SIGNATURE = "StitchProBackup"
        private const val MANIFEST_ENTRY = "manifest.json"
        private const val DATA_ENTRY = "data.json"
    }

    suspend fun exportBackup(destinationUri: Uri): Result<BackupSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val customers = db.customerDao().getAllCustomersOnce()
            val measurements = db.measurementDao().getAllMeasurementsOnce()
            val orders = db.orderDao().getAllOrdersOnce()
            val payments = db.paymentDao().getAllPaymentsOnce()
            val inventoryItems = db.inventoryDao().getAllItemsOnce()
            val inventoryLogs = db.inventoryDao().getAllLogsOnce()
            val expenses = db.expenseDao().getAllExpensesOnce()
            val prefs = prefsRepo.getPreferencesOnce()

            val imageFilesToZip = linkedMapOf<String, File>() // zipPath -> localFile
            fun registerPhoto(absPath: String?): String {
                if (absPath.isNullOrBlank()) return ""
                val file = File(absPath)
                if (!file.exists()) return ""
                val rel = imageStorage.getRelativeImagePath(absPath) ?: return ""
                val zipPath = "images/$rel"
                imageFilesToZip[zipPath] = file
                return zipPath
            }

            fun registerPhotoList(json: String): JSONArray {
                val arr = JSONArray()
                Formatters.parseStringList(json).forEach { path ->
                    val zp = registerPhoto(path)
                    if (zp.isNotBlank()) arr.put(zp)
                }
                return arr
            }

            val rootJson = JSONObject()
            val logoZipPath = registerPhoto(prefs.businessLogoPath)
            rootJson.put("preferences", JSONObject().apply {
                put("businessName", prefs.businessName)
                put("businessPhone", prefs.businessPhone)
                put("businessAddress", prefs.businessAddress)
                put("businessLogoZipPath", logoZipPath)
                put("currencySymbol", prefs.currencySymbol)
                put("currencyCode", prefs.currencyCode)
                put("defaultMeasurementUnit", prefs.defaultMeasurementUnit.code)
                put("themeMode", prefs.themeMode.code)
                put("notificationsEnabled", prefs.notificationsEnabled)
                put("reminderDaysBefore", prefs.reminderDaysBefore)
            })

            rootJson.put("customers", JSONArray().apply {
                customers.forEach { c ->
                    put(JSONObject().apply {
                        put("id", c.id)
                        put("customerCode", c.customerCode)
                        put("fullName", c.fullName)
                        put("phoneNumber", c.phoneNumber)
                        put("email", c.email ?: "")
                        put("address", c.address ?: "")
                        put("photoZipPath", registerPhoto(c.photoPath))
                        put("notes", c.notes ?: "")
                        put("isDemo", c.isDemo)
                        put("createdAt", c.createdAt)
                        put("updatedAt", c.updatedAt)
                    })
                }
            })

            rootJson.put("measurements", JSONArray().apply {
                measurements.forEach { m ->
                    put(JSONObject().apply {
                        put("id", m.id)
                        put("customerId", m.customerId)
                        put("profileName", m.profileName)
                        put("unit", m.unit)
                        put("recordedAt", m.recordedAt)
                        putOpt("shoulder", m.shoulder)
                        putOpt("bustChest", m.bustChest)
                        putOpt("underBust", m.underBust)
                        putOpt("waist", m.waist)
                        putOpt("upperWaist", m.upperWaist)
                        putOpt("hip", m.hip)
                        putOpt("armhole", m.armhole)
                        putOpt("sleeveLength", m.sleeveLength)
                        putOpt("sleeveCircumference", m.sleeveCircumference)
                        putOpt("neck", m.neck)
                        putOpt("backLength", m.backLength)
                        putOpt("frontLength", m.frontLength)
                        putOpt("trouserWaist", m.trouserWaist)
                        putOpt("lowerHip", m.lowerHip)
                        putOpt("thigh", m.thigh)
                        putOpt("knee", m.knee)
                        putOpt("trouserLength", m.trouserLength)
                        putOpt("inseam", m.inseam)
                        putOpt("crotch", m.crotch)
                        putOpt("ankle", m.ankle)
                        putOpt("fullGownLength", m.fullGownLength)
                        putOpt("skirtLength", m.skirtLength)
                        putOpt("blouseLength", m.blouseLength)
                        putOpt("shoulderToBust", m.shoulderToBust)
                        putOpt("shoulderToWaist", m.shoulderToWaist)
                        putOpt("shoulderToKnee", m.shoulderToKnee)
                        put("customFieldsJson", m.customFieldsJson)
                        put("notes", m.notes ?: "")
                        put("isDemo", m.isDemo)
                    })
                }
            })

            rootJson.put("orders", JSONArray().apply {
                orders.forEach { o ->
                    put(JSONObject().apply {
                        put("id", o.id)
                        put("orderNumber", o.orderNumber)
                        put("customerId", o.customerId)
                        if (o.measurementProfileId != null) put("measurementProfileId", o.measurementProfileId)
                        put("clothingCategory", o.clothingCategory)
                        put("designDescription", o.designDescription)
                        put("fabricType", o.fabricType)
                        put("fabricColor", o.fabricColor)
                        put("outfitCount", o.outfitCount)
                        put("customerSuppliedFabric", o.customerSuppliedFabric)
                        put("additionalMaterials", o.additionalMaterials ?: "")
                        put("sewingCharge", o.sewingCharge)
                        put("depositPaid", o.depositPaid)
                        put("orderDate", o.orderDate)
                        put("expectedDeliveryDate", o.expectedDeliveryDate)
                        if (o.deliveredAt != null) put("deliveredAt", o.deliveredAt)
                        put("status", o.status)
                        put("specialInstructions", o.specialInstructions ?: "")
                        put("fabricPhotos", registerPhotoList(o.fabricPhotosJson))
                        put("referencePhotos", registerPhotoList(o.referencePhotosJson))
                        put("samplePhotos", registerPhotoList(o.samplePhotosJson))
                        put("isDemo", o.isDemo)
                        put("updatedAt", o.updatedAt)
                    })
                }
            })

            rootJson.put("payments", JSONArray().apply {
                payments.forEach { p ->
                    put(JSONObject().apply {
                        put("id", p.id)
                        put("receiptNumber", p.receiptNumber)
                        put("orderId", p.orderId)
                        put("customerId", p.customerId)
                        put("amount", p.amount)
                        put("paymentMethod", p.paymentMethod)
                        put("paymentType", p.paymentType)
                        put("isAuthorizedAdjustment", p.isAuthorizedAdjustment)
                        put("notes", p.notes ?: "")
                        put("paymentDate", p.paymentDate)
                        put("isDemo", p.isDemo)
                    })
                }
            })

            rootJson.put("inventoryItems", JSONArray().apply {
                inventoryItems.forEach { item ->
                    put(JSONObject().apply {
                        put("id", item.id)
                        put("name", item.name)
                        put("category", item.category)
                        put("quantity", item.quantity)
                        put("unit", item.unit)
                        put("lowStockThreshold", item.lowStockThreshold)
                        put("purchasePrice", item.purchasePrice)
                        put("notes", item.notes ?: "")
                        put("updatedAt", item.updatedAt)
                        put("isDemo", item.isDemo)
                    })
                }
            })

            rootJson.put("inventoryLogs", JSONArray().apply {
                inventoryLogs.forEach { log ->
                    put(JSONObject().apply {
                        put("id", log.id)
                        put("itemId", log.itemId)
                        put("changeAmount", log.changeAmount)
                        put("actionType", log.actionType)
                        put("note", log.note ?: "")
                        put("timestamp", log.timestamp)
                        put("isDemo", log.isDemo)
                    })
                }
            })

            rootJson.put("expenses", JSONArray().apply {
                expenses.forEach { e ->
                    put(JSONObject().apply {
                        put("id", e.id)
                        put("category", e.category)
                        put("amount", e.amount)
                        put("expenseDate", e.expenseDate)
                        put("description", e.description)
                        put("isDemo", e.isDemo)
                    })
                }
            })

            val exportedAt = System.currentTimeMillis()
            val summary = BackupSummary(
                formatVersion = FORMAT_VERSION,
                exportedAt = exportedAt,
                businessName = prefs.businessName,
                customerCount = customers.size,
                measurementCount = measurements.size,
                orderCount = orders.size,
                paymentCount = payments.size,
                inventoryCount = inventoryItems.size,
                expenseCount = expenses.size,
                photoCount = imageFilesToZip.size
            )

            val manifestJson = JSONObject().apply {
                put("signature", APP_SIGNATURE)
                put("formatVersion", FORMAT_VERSION)
                put("exportedAt", exportedAt)
                put("businessName", prefs.businessName)
                put("customerCount", summary.customerCount)
                put("measurementCount", summary.measurementCount)
                put("orderCount", summary.orderCount)
                put("paymentCount", summary.paymentCount)
                put("inventoryCount", summary.inventoryCount)
                put("expenseCount", summary.expenseCount)
                put("photoCount", summary.photoCount)
            }

            val outputStream = context.contentResolver.openOutputStream(destinationUri)
                ?: throw IllegalStateException("Cannot write to selected backup file.")

            ZipOutputStream(BufferedOutputStream(outputStream)).use { zip ->
                zip.putNextEntry(ZipEntry(MANIFEST_ENTRY))
                zip.write(manifestJson.toString(2).toByteArray(Charsets.UTF_8))
                zip.closeEntry()

                zip.putNextEntry(ZipEntry(DATA_ENTRY))
                zip.write(rootJson.toString().toByteArray(Charsets.UTF_8))
                zip.closeEntry()

                imageFilesToZip.forEach { (zipPath, file) ->
                    zip.putNextEntry(ZipEntry(zipPath))
                    FileInputStream(file).use { input -> input.copyTo(zip) }
                    zip.closeEntry()
                }
            }
            summary
        }
    }

    suspend fun inspectBackup(sourceUri: Uri): Result<BackupSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val entries = readZipEntries(sourceUri)
            val manifestBytes = entries[MANIFEST_ENTRY]
                ?: throw IllegalArgumentException("Invalid backup: missing manifest.")
            val dataBytes = entries[DATA_ENTRY]
                ?: throw IllegalArgumentException("Invalid backup: missing database records.")

            val manifest = JSONObject(String(manifestBytes, Charsets.UTF_8))
            if (manifest.optString("signature") != APP_SIGNATURE) {
                throw IllegalArgumentException("This file is not a valid StitchPro backup.")
            }
            val version = manifest.optInt("formatVersion", 0)
            if (version <= 0 || version > FORMAT_VERSION) {
                throw IllegalArgumentException("Unsupported backup version ($version).")
            }

            val data = JSONObject(String(dataBytes, Charsets.UTF_8))
            if (!data.has("customers") || !data.has("orders")) {
                throw IllegalArgumentException("Backup data structure is incomplete or corrupted.")
            }

            BackupSummary(
                formatVersion = version,
                exportedAt = manifest.optLong("exportedAt", 0L),
                businessName = manifest.optString("businessName", "StitchPro Atelier"),
                customerCount = data.optJSONArray("customers")?.length() ?: 0,
                measurementCount = data.optJSONArray("measurements")?.length() ?: 0,
                orderCount = data.optJSONArray("orders")?.length() ?: 0,
                paymentCount = data.optJSONArray("payments")?.length() ?: 0,
                inventoryCount = data.optJSONArray("inventoryItems")?.length() ?: 0,
                expenseCount = data.optJSONArray("expenses")?.length() ?: 0,
                photoCount = entries.keys.count { it.startsWith("images/") }
            )
        }
    }

    suspend fun restoreBackup(sourceUri: Uri, mode: RestoreMode): Result<BackupSummary> =
        withContext(Dispatchers.IO) {
            runCatching {
                val summary = inspectBackup(sourceUri).getOrThrow()
                val entries = readZipEntries(sourceUri)
                val data = JSONObject(String(entries[DATA_ENTRY]!!, Charsets.UTF_8))

                // Extract photos safely
                val restoredImageMap = mutableMapOf<String, String>() // zipPath -> absolutePath
                entries.forEach { (key, bytes) ->
                    if (key.startsWith("images/") && bytes.isNotEmpty()) {
                        val rel = key.removePrefix("images/")
                        val targetFile = imageStorage.resolveRelativeImagePath(rel)
                        targetFile.outputStream().use { it.write(bytes) }
                        restoredImageMap[key] = targetFile.absolutePath
                    }
                }

                db.withTransaction {
                    val customerDao = db.customerDao()
                    val measurementDao = db.measurementDao()
                    val orderDao = db.orderDao()
                    val paymentDao = db.paymentDao()
                    val inventoryDao = db.inventoryDao()
                    val expenseDao = db.expenseDao()

                    if (mode == RestoreMode.REPLACE_ALL) {
                        paymentDao.deleteAll()
                        orderDao.deleteAll()
                        measurementDao.deleteAll()
                        customerDao.deleteAll()
                        inventoryDao.deleteAllLogs()
                        inventoryDao.deleteAllItems()
                        expenseDao.deleteAll()
                    }

                    val existingCustomersByCode = customerDao.getAllCustomersOnce()
                        .associateBy { it.customerCode }.toMutableMap()
                    val existingOrdersByNumber = orderDao.getAllOrdersOnce()
                        .associateBy { it.orderNumber }.toMutableMap()
                    val existingReceipts = paymentDao.getAllPaymentsOnce()
                        .map { it.receiptNumber }.toMutableSet()

                    val customerIdMap = mutableMapOf<Long, Long>()
                    val measurementIdMap = mutableMapOf<Long, Long>()
                    val orderIdMap = mutableMapOf<Long, Long>()
                    val inventoryIdMap = mutableMapOf<Long, Long>()

                    val customersArr = data.optJSONArray("customers") ?: JSONArray()
                    for (i in 0 until customersArr.length()) {
                        val obj = customersArr.getJSONObject(i)
                        val oldId = obj.getLong("id")
                        val code = obj.getString("customerCode")
                        val existing = existingCustomersByCode[code]
                        if (existing != null && mode == RestoreMode.MERGE_KEEP_EXISTING) {
                            customerIdMap[oldId] = existing.id
                        } else {
                            val zipPhoto = obj.optString("photoZipPath")
                            val newId = customerDao.insert(
                                CustomerEntity(
                                    customerCode = code,
                                    fullName = obj.getString("fullName"),
                                    phoneNumber = obj.getString("phoneNumber"),
                                    email = obj.optString("email").ifBlank { null },
                                    address = obj.optString("address").ifBlank { null },
                                    photoPath = restoredImageMap[zipPhoto],
                                    notes = obj.optString("notes").ifBlank { null },
                                    isDemo = obj.optBoolean("isDemo", false),
                                    createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                                    updatedAt = obj.optLong("updatedAt", System.currentTimeMillis())
                                )
                            )
                            customerIdMap[oldId] = newId
                        }
                    }

                    val measArr = data.optJSONArray("measurements") ?: JSONArray()
                    for (i in 0 until measArr.length()) {
                        val obj = measArr.getJSONObject(i)
                        val oldId = obj.getLong("id")
                        val mappedCustomerId = customerIdMap[obj.getLong("customerId")] ?: continue
                        val newId = measurementDao.insert(
                            MeasurementProfileEntity(
                                customerId = mappedCustomerId,
                                profileName = obj.getString("profileName"),
                                unit = obj.optString("unit", "IN"),
                                recordedAt = obj.optLong("recordedAt", System.currentTimeMillis()),
                                shoulder = obj.optDoubleOrNull("shoulder"),
                                bustChest = obj.optDoubleOrNull("bustChest"),
                                underBust = obj.optDoubleOrNull("underBust"),
                                waist = obj.optDoubleOrNull("waist"),
                                upperWaist = obj.optDoubleOrNull("upperWaist"),
                                hip = obj.optDoubleOrNull("hip"),
                                armhole = obj.optDoubleOrNull("armhole"),
                                sleeveLength = obj.optDoubleOrNull("sleeveLength"),
                                sleeveCircumference = obj.optDoubleOrNull("sleeveCircumference"),
                                neck = obj.optDoubleOrNull("neck"),
                                backLength = obj.optDoubleOrNull("backLength"),
                                frontLength = obj.optDoubleOrNull("frontLength"),
                                trouserWaist = obj.optDoubleOrNull("trouserWaist"),
                                lowerHip = obj.optDoubleOrNull("lowerHip"),
                                thigh = obj.optDoubleOrNull("thigh"),
                                knee = obj.optDoubleOrNull("knee"),
                                trouserLength = obj.optDoubleOrNull("trouserLength"),
                                inseam = obj.optDoubleOrNull("inseam"),
                                crotch = obj.optDoubleOrNull("crotch"),
                                ankle = obj.optDoubleOrNull("ankle"),
                                fullGownLength = obj.optDoubleOrNull("fullGownLength"),
                                skirtLength = obj.optDoubleOrNull("skirtLength"),
                                blouseLength = obj.optDoubleOrNull("blouseLength"),
                                shoulderToBust = obj.optDoubleOrNull("shoulderToBust"),
                                shoulderToWaist = obj.optDoubleOrNull("shoulderToWaist"),
                                shoulderToKnee = obj.optDoubleOrNull("shoulderToKnee"),
                                customFieldsJson = obj.optString("customFieldsJson", "[]"),
                                notes = obj.optString("notes").ifBlank { null },
                                isDemo = obj.optBoolean("isDemo", false)
                            )
                        )
                        measurementIdMap[oldId] = newId
                    }

                    fun mapZipPhotoArray(arr: JSONArray?): String {
                        if (arr == null) return "[]"
                        val paths = mutableListOf<String>()
                        for (j in 0 until arr.length()) {
                            val zp = arr.optString(j)
                            restoredImageMap[zp]?.let { paths.add(it) }
                        }
                        return Formatters.toJsonStringList(paths)
                    }

                    val ordersArr = data.optJSONArray("orders") ?: JSONArray()
                    for (i in 0 until ordersArr.length()) {
                        val obj = ordersArr.getJSONObject(i)
                        val oldId = obj.getLong("id")
                        val orderNum = obj.getString("orderNumber")
                        val existing = existingOrdersByNumber[orderNum]
                        if (existing != null && mode == RestoreMode.MERGE_KEEP_EXISTING) {
                            orderIdMap[oldId] = existing.id
                        } else {
                            val mappedCustomerId = customerIdMap[obj.getLong("customerId")] ?: continue
                            val mappedMeasId = if (obj.has("measurementProfileId")) {
                                measurementIdMap[obj.optLong("measurementProfileId")]
                            } else null
                            val newId = orderDao.insert(
                                ClothingOrderEntity(
                                    orderNumber = orderNum,
                                    customerId = mappedCustomerId,
                                    measurementProfileId = mappedMeasId,
                                    clothingCategory = obj.getString("clothingCategory"),
                                    designDescription = obj.optString("designDescription"),
                                    fabricType = obj.optString("fabricType"),
                                    fabricColor = obj.optString("fabricColor"),
                                    outfitCount = obj.optInt("outfitCount", 1),
                                    customerSuppliedFabric = obj.optBoolean("customerSuppliedFabric", true),
                                    additionalMaterials = obj.optString("additionalMaterials").ifBlank { null },
                                    sewingCharge = obj.getDouble("sewingCharge"),
                                    depositPaid = obj.optDouble("depositPaid", 0.0),
                                    orderDate = obj.optLong("orderDate", System.currentTimeMillis()),
                                    expectedDeliveryDate = obj.optLong("expectedDeliveryDate", System.currentTimeMillis()),
                                    deliveredAt = if (obj.has("deliveredAt")) obj.optLong("deliveredAt") else null,
                                    status = obj.optString("status", "ORDER_RECEIVED"),
                                    specialInstructions = obj.optString("specialInstructions").ifBlank { null },
                                    fabricPhotosJson = mapZipPhotoArray(obj.optJSONArray("fabricPhotos")),
                                    referencePhotosJson = mapZipPhotoArray(obj.optJSONArray("referencePhotos")),
                                    samplePhotosJson = mapZipPhotoArray(obj.optJSONArray("samplePhotos")),
                                    isDemo = obj.optBoolean("isDemo", false),
                                    updatedAt = obj.optLong("updatedAt", System.currentTimeMillis())
                                )
                            )
                            orderIdMap[oldId] = newId
                        }
                    }

                    val paymentsArr = data.optJSONArray("payments") ?: JSONArray()
                    for (i in 0 until paymentsArr.length()) {
                        val obj = paymentsArr.getJSONObject(i)
                        val receiptNo = obj.getString("receiptNumber")
                        if (receiptNo in existingReceipts && mode == RestoreMode.MERGE_KEEP_EXISTING) continue
                        val mappedOrderId = orderIdMap[obj.getLong("orderId")] ?: continue
                        val mappedCustomerId = customerIdMap[obj.getLong("customerId")] ?: continue
                        paymentDao.insert(
                            PaymentEntity(
                                receiptNumber = receiptNo,
                                orderId = mappedOrderId,
                                customerId = mappedCustomerId,
                                amount = obj.getDouble("amount"),
                                paymentMethod = obj.getString("paymentMethod"),
                                paymentType = obj.getString("paymentType"),
                                isAuthorizedAdjustment = obj.optBoolean("isAuthorizedAdjustment", false),
                                notes = obj.optString("notes").ifBlank { null },
                                paymentDate = obj.optLong("paymentDate", System.currentTimeMillis()),
                                isDemo = obj.optBoolean("isDemo", false)
                            )
                        )
                        existingReceipts.add(receiptNo)
                    }

                    val invArr = data.optJSONArray("inventoryItems") ?: JSONArray()
                    for (i in 0 until invArr.length()) {
                        val obj = invArr.getJSONObject(i)
                        val oldId = obj.getLong("id")
                        val newId = inventoryDao.insertItem(
                            InventoryItemEntity(
                                name = obj.getString("name"),
                                category = obj.getString("category"),
                                quantity = obj.getDouble("quantity"),
                                unit = obj.getString("unit"),
                                lowStockThreshold = obj.optDouble("lowStockThreshold", 5.0),
                                purchasePrice = obj.optDouble("purchasePrice", 0.0),
                                notes = obj.optString("notes").ifBlank { null },
                                updatedAt = obj.optLong("updatedAt", System.currentTimeMillis()),
                                isDemo = obj.optBoolean("isDemo", false)
                            )
                        )
                        inventoryIdMap[oldId] = newId
                    }

                    val logArr = data.optJSONArray("inventoryLogs") ?: JSONArray()
                    for (i in 0 until logArr.length()) {
                        val obj = logArr.getJSONObject(i)
                        val mappedItemId = inventoryIdMap[obj.getLong("itemId")] ?: continue
                        inventoryDao.insertLog(
                            InventoryLogEntity(
                                itemId = mappedItemId,
                                changeAmount = obj.getDouble("changeAmount"),
                                actionType = obj.getString("actionType"),
                                note = obj.optString("note").ifBlank { null },
                                timestamp = obj.optLong("timestamp", System.currentTimeMillis()),
                                isDemo = obj.optBoolean("isDemo", false)
                            )
                        )
                    }

                    val expArr = data.optJSONArray("expenses") ?: JSONArray()
                    for (i in 0 until expArr.length()) {
                        val obj = expArr.getJSONObject(i)
                        expenseDao.insert(
                            ExpenseEntity(
                                category = obj.getString("category"),
                                amount = obj.getDouble("amount"),
                                expenseDate = obj.optLong("expenseDate", System.currentTimeMillis()),
                                description = obj.optString("description"),
                                isDemo = obj.optBoolean("isDemo", false)
                            )
                        )
                    }
                }

                data.optJSONObject("preferences")?.let { prefObj ->
                    val logoZip = prefObj.optString("businessLogoZipPath")
                    prefsRepo.restorePreferences(
                        BusinessPreferences(
                            businessName = prefObj.optString("businessName", "StitchPro Atelier"),
                            businessPhone = prefObj.optString("businessPhone", ""),
                            businessAddress = prefObj.optString("businessAddress", ""),
                            businessLogoPath = restoredImageMap[logoZip] ?: "",
                            currencySymbol = prefObj.optString("currencySymbol", "₦"),
                            currencyCode = prefObj.optString("currencyCode", "NGN"),
                            defaultMeasurementUnit = MeasurementUnit.fromCode(prefObj.optString("defaultMeasurementUnit")),
                            themeMode = ThemeMode.fromCode(prefObj.optString("themeMode")),
                            notificationsEnabled = prefObj.optBoolean("notificationsEnabled", true),
                            reminderDaysBefore = prefObj.optInt("reminderDaysBefore", 1)
                        )
                    )
                }

                summary
            }
        }

    private fun readZipEntries(uri: Uri): Map<String, ByteArray> {
        val inputStream = context.contentResolver.openInputStream(uri)
            ?: throw IllegalStateException("Unable to read selected backup file.")
        val result = mutableMapOf<String, ByteArray>()
        ZipInputStream(BufferedInputStream(inputStream)).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                if (!entry.isDirectory) {
                    val name = entry.name
                    // Guard against zip slip
                    if (!name.contains("..")) {
                        val buffer = ByteArrayOutputStream()
                        zip.copyTo(buffer)
                        result[name] = buffer.toByteArray()
                    }
                }
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }
        return result
    }

    private fun JSONObject.putOpt(key: String, value: Double?) {
        if (value != null) put(key, value)
    }

    private fun JSONObject.optDoubleOrNull(key: String): Double? {
        return if (has(key) && !isNull(key)) optDouble(key) else null
    }
}
