package com.example.data.repository

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.CartItem
import com.example.data.model.InquiryStatus
import com.example.data.model.OrderStatus
import com.example.data.model.PaintInquiry
import com.example.data.model.PaintOrder
import com.example.data.model.PaymentMethod
import com.example.data.model.ShippingProfile
import com.example.data.model.StoreOwnerConfig
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.random.Random

private val Context.storeDataStore by preferencesDataStore(name = "mary_kom_paint_prefs")

class PaintOrderRepository(
    private val db: FirebaseFirestore,
    private val appContext: Context,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        appContext = context.applicationContext
    )

    private object PrefKeys {
        val OWNER_NAME = stringPreferencesKey("owner_name")
        val OWNER_PHONE = stringPreferencesKey("owner_phone")
    }

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Please sign in with Google before accessing orders.")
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

    fun observeOrders(userId: String, isAdminView: Boolean): Flow<List<PaintOrder>> = flow {
        val uid = userId.takeIf { it.isNotBlank() } ?: requireUserId()
        val path = "orders"
        val query = if (isAdminView) {
            db.collection(path)
        } else {
            db.collection(path).whereEqualTo("userId", uid)
        }
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        PaintOrder::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeInquiries(userId: String, isAdminView: Boolean): Flow<List<PaintInquiry>> = flow {
        val uid = userId.takeIf { it.isNotBlank() } ?: requireUserId()
        val path = "inquiries"
        val query = if (isAdminView) {
            db.collection(path)
        } else {
            db.collection(path).whereEqualTo("userId", uid)
        }
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        PaintInquiry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun loadSavedShippingProfile(userId: String): ShippingProfile? {
        val uid = userId.takeIf { it.isNotBlank() } ?: return null
        val path = "users/$uid/shipping/default"
        return try {
            db.collection("users").document(uid)
                .collection("shipping").document("default")
                .get()
                .await()
                .toObject(ShippingProfile::class.java)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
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
        var docPath = "orders"
        return try {
            val uid = requireUserId()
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

            val docRef = db.collection("orders").document()
            docPath = docRef.path
            val orderNumber = "MKP-${Random.nextInt(1000, 9999)}"
            val itemsSummary = cartItems.joinToString(", ") {
                "${it.product.name} (${it.quantity} × ${it.unit.shortLabel})"
            }.take(1000)
            val lineItems = cartItems.map { it.toLineItemWire() }
            val totalLitres = cartItems.sumOf { it.totalLitres }.toDouble()
            val totalAmount = cartItems.sumOf { it.totalPrice }.toDouble()

            val payload = buildMap<String, Any> {
                put("userId", uid)
                put("orderNumber", orderNumber)
                put("customerName", cleanName)
                put("customerPhone", cleanPhone)
                put("addressLine", cleanAddress)
                put("city", cleanCity)
                put("state", cleanState)
                put("pincode", cleanPin)
                put("itemsSummary", itemsSummary)
                put("lineItems", lineItems)
                put("itemCount", cartItems.size.toLong())
                put("totalLitres", totalLitres)
                put("totalAmount", totalAmount)
                put("paymentMethod", paymentMethod.wireValue)
                put("status", OrderStatus.PENDING.wireValue)
                if (cleanNotes != null) {
                    put("notes", cleanNotes.take(400))
                }
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }

            docRef.set(payload).await()

            if (saveAddress) {
                val shippingPayload = mapOf(
                    "userId" to uid,
                    "customerName" to cleanName,
                    "customerPhone" to cleanPhone,
                    "addressLine" to cleanAddress,
                    "city" to cleanCity,
                    "state" to cleanState,
                    "pincode" to cleanPin,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                db.collection("users").document(uid)
                    .collection("shipping").document("default")
                    .set(shippingPayload)
                    .await()
            }

            Result.success(
                PaintOrder(
                    id = docRef.id,
                    userId = uid,
                    orderNumber = orderNumber,
                    customerName = cleanName,
                    customerPhone = cleanPhone,
                    addressLine = cleanAddress,
                    city = cleanCity,
                    state = cleanState,
                    pincode = cleanPin,
                    itemsSummary = itemsSummary,
                    lineItems = lineItems,
                    itemCount = cartItems.size.toLong(),
                    totalLitres = totalLitres,
                    totalAmount = totalAmount,
                    paymentMethod = paymentMethod.wireValue,
                    status = OrderStatus.PENDING.wireValue,
                    notes = cleanNotes
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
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
        var docPath = "inquiries"
        return try {
            val uid = requireUserId()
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

            val docRef = db.collection("inquiries").document()
            docPath = docRef.path
            val inquiryNumber = "INQ-${Random.nextInt(1000, 9999)}"

            val payload = mapOf(
                "userId" to uid,
                "inquiryNumber" to inquiryNumber,
                "customerName" to cleanName,
                "customerPhone" to cleanPhone,
                "city" to cleanCity,
                "state" to cleanState,
                "productInterest" to cleanProduct,
                "estimatedQuantity" to cleanQty,
                "message" to cleanMessage,
                "status" to InquiryStatus.NEW.wireValue,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()

            Result.success(
                PaintInquiry(
                    id = docRef.id,
                    userId = uid,
                    inquiryNumber = inquiryNumber,
                    customerName = cleanName,
                    customerPhone = cleanPhone,
                    city = cleanCity,
                    state = cleanState,
                    productInterest = cleanProduct,
                    estimatedQuantity = cleanQty,
                    message = cleanMessage,
                    status = InquiryStatus.NEW.wireValue
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateOrderStatus(orderId: String, newStatus: OrderStatus): Result<Unit> {
        val docPath = "orders/$orderId"
        return try {
            requireUserId()
            require(orderId.isNotBlank()) { "Invalid order ID" }
            db.collection("orders").document(orderId)
                .update(
                    mapOf(
                        "status" to newStatus.wireValue,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateInquiryStatus(inquiryId: String, newStatus: InquiryStatus): Result<Unit> {
        val docPath = "inquiries/$inquiryId"
        return try {
            requireUserId()
            require(inquiryId.isNotBlank()) { "Invalid inquiry ID" }
            db.collection("inquiries").document(inquiryId)
                .update(
                    mapOf(
                        "status" to newStatus.wireValue,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }
}
