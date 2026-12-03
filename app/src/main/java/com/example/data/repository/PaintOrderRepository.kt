package com.example.data.repository

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.local.InquiryEntity
import com.example.data.local.OrderEntity
import com.example.data.local.PaintDatabase
import com.example.data.local.PaintStoreDao
import com.example.data.local.ShippingProfileEntity
import com.example.data.model.CartItem
import com.example.data.model.InquiryStatus
import com.example.data.model.OrderStatus
import com.example.data.model.PaintInquiry
import com.example.data.model.PaintOrder
import com.example.data.model.PaymentMethod
import com.example.data.model.ShippingProfile
import com.example.data.model.StoreOwnerConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID
import kotlin.random.Random

private val Context.storeDataStore by preferencesDataStore(name = "mary_kom_paint_prefs")

class PaintOrderRepository(
    private val dao: PaintStoreDao,
    private val appContext: Context
) {
    constructor(context: Context) : this(
        dao = PaintDatabase.getInstance(context).paintStoreDao(),
        appContext = context.applicationContext
    )

    private object PrefKeys {
        val OWNER_NAME = stringPreferencesKey("owner_name")
        val OWNER_PHONE = stringPreferencesKey("owner_phone")
    }

    fun observeOwnerConfig(): Flow<StoreOwnerConfig> = appContext.storeDataStore.data.map { prefs ->
        val default = StoreOwnerConfig()
        StoreOwnerConfig(
            ownerName = prefs[PrefKeys.OWNER_NAME]?.takeIf { it.isNotBlank() } ?: default.ownerName,
            ownerPhone = prefs[PrefKeys.OWNER_PHONE]?.takeIf { it.isNotBlank() } ?: default.ownerPhone,
            shopName = default.shopName,
            shopLocation = default.shopLocation,
            ownerAdminEmail = default.ownerAdminEmail
        )
    }

    suspend fun updateOwnerConfig(ownerName: String, ownerPhone: String): Result<Unit> = try {
        val cleanName = ownerName.trim().ifBlank { "Nitin Garg" }
        val cleanDigits = ownerPhone.filter { it.isDigit() }
        require(cleanDigits.length in 10..13) { "Enter a valid 10-digit owner mobile number." }
        appContext.storeDataStore.edit { prefs ->
            prefs[PrefKeys.OWNER_NAME] = cleanName
            prefs[PrefKeys.OWNER_PHONE] = cleanDigits.takeLast(10)
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    fun observeOrders(): Flow<List<PaintOrder>> =
        dao.observeOrders().map { entities -> entities.map { it.toDomain() } }

    fun observeInquiries(): Flow<List<PaintInquiry>> =
        dao.observeInquiries().map { entities -> entities.map { it.toDomain() } }

    suspend fun loadSavedShippingProfile(): ShippingProfile? {
        return try {
            dao.getDefaultShippingProfile()?.toDomain()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }

    suspend fun placeOrder(
        customerName: String,
        customerPhone: String,
        addressLine: String,
        city: String,
        state: String,
        pincode: String,
        cartItems: List<CartItem>,
        paymentMethod: PaymentMethod,
        notes: String?,
        saveAddress: Boolean
    ): Result<PaintOrder> {
        return try {
            val cleanName = customerName.trim()
            val cleanPhone = customerPhone.filter { it.isDigit() }
            val cleanAddress = addressLine.trim()
            val cleanCity = city.trim()
            val cleanState = state.trim()
            val cleanPin = pincode.filter { it.isDigit() }
            val cleanNotes = notes?.trim()?.takeIf { it.isNotBlank() }

            require(cleanName.length in 2..80) { "Enter customer name (2–80 characters)." }
            require(cleanPhone.length in 10..15) { "Enter valid 10-digit mobile number." }
            require(cleanAddress.length in 5..240) { "Enter complete delivery address." }
            require(cleanCity.length in 2..60) { "Enter delivery city." }
            require(cleanState.length in 2..60) { "Enter delivery state." }
            require(cleanPin.length == 6) { "Enter a valid 6-digit pincode." }
            require(cartItems.isNotEmpty() && cartItems.size <= 25) { "Cart must contain 1 to 25 items." }

            val now = System.currentTimeMillis()
            val orderId = UUID.randomUUID().toString()
            val orderNumber = "MKP-${Random.nextInt(1000, 9999)}"
            val itemsSummary = cartItems.joinToString(", ") {
                "${it.product.name} (${it.quantity} × ${it.unit.shortLabel})"
            }.take(1000)
            val totalLitres = cartItems.sumOf { it.totalLitres }.toDouble()
            val totalAmount = cartItems.sumOf { it.totalPrice }.toDouble()

            val entity = OrderEntity(
                id = orderId,
                orderNumber = orderNumber,
                customerName = cleanName,
                customerPhone = cleanPhone,
                addressLine = cleanAddress,
                city = cleanCity,
                state = cleanState,
                pincode = cleanPin,
                itemsSummary = itemsSummary,
                totalLitres = totalLitres,
                totalAmount = totalAmount,
                paymentMethod = paymentMethod.wireValue,
                status = OrderStatus.PENDING.wireValue,
                notes = cleanNotes,
                createdAtMillis = now,
                updatedAtMillis = now
            )
            dao.insertOrder(entity)

            if (saveAddress) {
                dao.saveShippingProfile(
                    ShippingProfileEntity(
                        id = "default",
                        customerName = cleanName,
                        customerPhone = cleanPhone,
                        addressLine = cleanAddress,
                        city = cleanCity,
                        state = cleanState,
                        pincode = cleanPin,
                        updatedAtMillis = now
                    )
                )
            }

            Result.success(entity.toDomain())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun submitInquiry(
        customerName: String,
        customerPhone: String,
        city: String,
        state: String,
        productInterest: String,
        estimatedQuantity: String,
        message: String
    ): Result<PaintInquiry> {
        return try {
            val cleanName = customerName.trim()
            val cleanPhone = customerPhone.filter { it.isDigit() }
            val cleanCity = city.trim()
            val cleanState = state.trim()
            val cleanProduct = productInterest.trim()
            val cleanQty = estimatedQuantity.trim()
            val cleanMessage = message.trim()

            require(cleanName.length in 2..80) { "Enter your name (2–80 characters)." }
            require(cleanPhone.length in 10..15) { "Enter valid 10-digit mobile number." }
            require(cleanCity.length in 2..60) { "Enter city name." }
            require(cleanState.length in 2..60) { "Enter state name." }
            require(cleanProduct.length in 2..120) { "Select or enter product name." }
            require(cleanQty.length in 1..80) { "Enter estimated quantity." }
            require(cleanMessage.length in 3..600) { "Enter inquiry message (at least 3 characters)." }

            val now = System.currentTimeMillis()
            val entity = InquiryEntity(
                id = UUID.randomUUID().toString(),
                inquiryNumber = "INQ-${Random.nextInt(1000, 9999)}",
                customerName = cleanName,
                customerPhone = cleanPhone,
                city = cleanCity,
                state = cleanState,
                productInterest = cleanProduct,
                estimatedQuantity = cleanQty,
                message = cleanMessage,
                status = InquiryStatus.NEW.wireValue,
                createdAtMillis = now,
                updatedAtMillis = now
            )
            dao.insertInquiry(entity)
            Result.success(entity.toDomain())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateOrderStatus(orderId: String, newStatus: OrderStatus): Result<Unit> = try {
        require(orderId.isNotBlank()) { "Invalid order ID" }
        dao.updateOrderStatus(orderId, newStatus.wireValue, System.currentTimeMillis())
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun updateInquiryStatus(inquiryId: String, newStatus: InquiryStatus): Result<Unit> = try {
        require(inquiryId.isNotBlank()) { "Invalid inquiry ID" }
        dao.updateInquiryStatus(inquiryId, newStatus.wireValue, System.currentTimeMillis())
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
}
