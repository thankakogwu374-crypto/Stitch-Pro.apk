package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.local.dao.CustomerDao
import com.example.data.local.dao.ExpenseDao
import com.example.data.local.dao.InventoryDao
import com.example.data.local.dao.MeasurementDao
import com.example.data.local.dao.OrderDao
import com.example.data.local.dao.PaymentDao
import com.example.data.local.entity.ClothingOrderEntity
import com.example.data.local.entity.CustomerEntity
import com.example.data.local.entity.ExpenseEntity
import com.example.data.local.entity.InventoryItemEntity
import com.example.data.local.entity.InventoryLogEntity
import com.example.data.local.entity.MeasurementProfileEntity
import com.example.data.local.entity.PaymentEntity

@Database(
    entities = [
        CustomerEntity::class,
        MeasurementProfileEntity::class,
        ClothingOrderEntity::class,
        PaymentEntity::class,
        InventoryItemEntity::class,
        InventoryLogEntity::class,
        ExpenseEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class StitchProDatabase : RoomDatabase() {
    abstract fun customerDao(): CustomerDao
    abstract fun measurementDao(): MeasurementDao
    abstract fun orderDao(): OrderDao
    abstract fun paymentDao(): PaymentDao
    abstract fun inventoryDao(): InventoryDao
    abstract fun expenseDao(): ExpenseDao

    companion object {
        @Volatile
        private var INSTANCE: StitchProDatabase? = null

        fun getInstance(context: Context): StitchProDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    StitchProDatabase::class.java,
                    "stitchpro_atelier.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
