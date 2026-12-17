package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "customers",
    indices = [Index(value = ["customerCode"], unique = true)]
)
data class CustomerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val customerCode: String,
    val fullName: String,
    val phoneNumber: String,
    val email: String? = null,
    val address: String? = null,
    val photoPath: String? = null,
    val notes: String? = null,
    val isDemo: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "measurements",
    foreignKeys = [
        ForeignKey(
            entity = CustomerEntity::class,
            parentColumns = ["id"],
            childColumns = ["customerId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["customerId"])]
)
data class MeasurementProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val customerId: Long,
    val profileName: String,
    val unit: String = "IN",
    val recordedAt: Long = System.currentTimeMillis(),
    // Upper Body
    val shoulder: Double? = null,
    val bustChest: Double? = null,
    val underBust: Double? = null,
    val waist: Double? = null,
    val upperWaist: Double? = null,
    val hip: Double? = null,
    val armhole: Double? = null,
    val sleeveLength: Double? = null,
    val sleeveCircumference: Double? = null,
    val neck: Double? = null,
    val backLength: Double? = null,
    val frontLength: Double? = null,
    // Lower Body
    val trouserWaist: Double? = null,
    val lowerHip: Double? = null,
    val thigh: Double? = null,
    val knee: Double? = null,
    val trouserLength: Double? = null,
    val inseam: Double? = null,
    val crotch: Double? = null,
    val ankle: Double? = null,
    // Dress and Other
    val fullGownLength: Double? = null,
    val skirtLength: Double? = null,
    val blouseLength: Double? = null,
    val shoulderToBust: Double? = null,
    val shoulderToWaist: Double? = null,
    val shoulderToKnee: Double? = null,
    // Custom fields & notes
    val customFieldsJson: String = "[]",
    val notes: String? = null,
    val isDemo: Boolean = false
)

@Entity(
    tableName = "orders",
    foreignKeys = [
        ForeignKey(
            entity = CustomerEntity::class,
            parentColumns = ["id"],
            childColumns = ["customerId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = MeasurementProfileEntity::class,
            parentColumns = ["id"],
            childColumns = ["measurementProfileId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["orderNumber"], unique = true),
        Index(value = ["customerId"]),
        Index(value = ["measurementProfileId"])
    ]
)
data class ClothingOrderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val orderNumber: String,
    val customerId: Long,
    val measurementProfileId: Long? = null,
    val clothingCategory: String,
    val designDescription: String,
    val fabricType: String,
    val fabricColor: String,
    val outfitCount: Int = 1,
    val customerSuppliedFabric: Boolean = true,
    val additionalMaterials: String? = null,
    val sewingCharge: Double,
    val depositPaid: Double = 0.0,
    val orderDate: Long = System.currentTimeMillis(),
    val expectedDeliveryDate: Long,
    val deliveredAt: Long? = null,
    val status: String = "ORDER_RECEIVED",
    val specialInstructions: String? = null,
    val fabricPhotosJson: String = "[]",
    val referencePhotosJson: String = "[]",
    val samplePhotosJson: String = "[]",
    val isDemo: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
) {
    val outstandingBalance: Double
        get() = (sewingCharge - depositPaid).coerceAtLeast(0.0)
}

@Entity(
    tableName = "payments",
    foreignKeys = [
        ForeignKey(
            entity = ClothingOrderEntity::class,
            parentColumns = ["id"],
            childColumns = ["orderId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = CustomerEntity::class,
            parentColumns = ["id"],
            childColumns = ["customerId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["receiptNumber"], unique = true),
        Index(value = ["orderId"]),
        Index(value = ["customerId"])
    ]
)
data class PaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val receiptNumber: String,
    val orderId: Long,
    val customerId: Long,
    val amount: Double,
    val paymentMethod: String,
    val paymentType: String,
    val isAuthorizedAdjustment: Boolean = false,
    val notes: String? = null,
    val paymentDate: Long = System.currentTimeMillis(),
    val isDemo: Boolean = false
)

@Entity(tableName = "inventory_items")
data class InventoryItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val category: String,
    val quantity: Double,
    val unit: String,
    val lowStockThreshold: Double = 5.0,
    val purchasePrice: Double = 0.0,
    val notes: String? = null,
    val updatedAt: Long = System.currentTimeMillis(),
    val isDemo: Boolean = false
)

@Entity(
    tableName = "inventory_logs",
    foreignKeys = [
        ForeignKey(
            entity = InventoryItemEntity::class,
            parentColumns = ["id"],
            childColumns = ["itemId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["itemId"])]
)
data class InventoryLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val itemId: Long,
    val changeAmount: Double,
    val actionType: String,
    val note: String? = null,
    val timestamp: Long = System.currentTimeMillis(),
    val isDemo: Boolean = false
)

@Entity(tableName = "expenses")
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val category: String,
    val amount: Double,
    val expenseDate: Long = System.currentTimeMillis(),
    val description: String,
    val isDemo: Boolean = false
)
