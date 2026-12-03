package com.example.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.PaintInquiry
import com.example.data.model.PaintOrder
import com.example.data.model.ShippingProfile
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "orders")
data class OrderEntity(
    @PrimaryKey val id: String,
    val orderNumber: String,
    val customerName: String,
    val customerPhone: String,
    val addressLine: String,
    val city: String,
    val state: String,
    val pincode: String,
    val itemsSummary: String,
    val totalLitres: Double,
    val totalAmount: Double,
    val paymentMethod: String,
    val status: String,
    val notes: String?,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
) {
    fun toDomain(): PaintOrder = PaintOrder(
        id = id,
        orderNumber = orderNumber,
        customerName = customerName,
        customerPhone = customerPhone,
        addressLine = addressLine,
        city = city,
        state = state,
        pincode = pincode,
        itemsSummary = itemsSummary,
        totalLitres = totalLitres,
        totalAmount = totalAmount,
        paymentMethod = paymentMethod,
        status = status,
        notes = notes,
        createdAtMillis = createdAtMillis,
        updatedAtMillis = updatedAtMillis
    )
}

@Entity(tableName = "inquiries")
data class InquiryEntity(
    @PrimaryKey val id: String,
    val inquiryNumber: String,
    val customerName: String,
    val customerPhone: String,
    val city: String,
    val state: String,
    val productInterest: String,
    val estimatedQuantity: String,
    val message: String,
    val status: String,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
) {
    fun toDomain(): PaintInquiry = PaintInquiry(
        id = id,
        inquiryNumber = inquiryNumber,
        customerName = customerName,
        customerPhone = customerPhone,
        city = city,
        state = state,
        productInterest = productInterest,
        estimatedQuantity = estimatedQuantity,
        message = message,
        status = status,
        createdAtMillis = createdAtMillis,
        updatedAtMillis = updatedAtMillis
    )
}

@Entity(tableName = "shipping_profile")
data class ShippingProfileEntity(
    @PrimaryKey val id: String = "default",
    val customerName: String,
    val customerPhone: String,
    val addressLine: String,
    val city: String,
    val state: String,
    val pincode: String,
    val updatedAtMillis: Long
) {
    fun toDomain(): ShippingProfile = ShippingProfile(
        id = id,
        customerName = customerName,
        customerPhone = customerPhone,
        addressLine = addressLine,
        city = city,
        state = state,
        pincode = pincode,
        updatedAtMillis = updatedAtMillis
    )
}

@Dao
interface PaintStoreDao {
    @Query("SELECT * FROM orders ORDER BY createdAtMillis DESC")
    fun observeOrders(): Flow<List<OrderEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrder(order: OrderEntity)

    @Query("UPDATE orders SET status = :status, updatedAtMillis = :updatedAtMillis WHERE id = :orderId")
    suspend fun updateOrderStatus(orderId: String, status: String, updatedAtMillis: Long)

    @Query("SELECT * FROM inquiries ORDER BY createdAtMillis DESC")
    fun observeInquiries(): Flow<List<InquiryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInquiry(inquiry: InquiryEntity)

    @Query("UPDATE inquiries SET status = :status, updatedAtMillis = :updatedAtMillis WHERE id = :inquiryId")
    suspend fun updateInquiryStatus(inquiryId: String, status: String, updatedAtMillis: Long)

    @Query("SELECT * FROM shipping_profile WHERE id = 'default' LIMIT 1")
    suspend fun getDefaultShippingProfile(): ShippingProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveShippingProfile(profile: ShippingProfileEntity)
}

@Database(
    entities = [OrderEntity::class, InquiryEntity::class, ShippingProfileEntity::class],
    version = 1,
    exportSchema = false
)
abstract class PaintDatabase : RoomDatabase() {
    abstract fun paintStoreDao(): PaintStoreDao

    companion object {
        @Volatile
        private var INSTANCE: PaintDatabase? = null

        fun getInstance(context: Context): PaintDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    PaintDatabase::class.java,
                    "mary_kom_paint_db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
