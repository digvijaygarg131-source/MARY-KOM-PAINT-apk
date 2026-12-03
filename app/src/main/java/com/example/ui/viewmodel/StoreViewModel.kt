package com.example.ui.viewmodel

import android.util.Log
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.CartItem
import com.example.data.model.InquiryStatus
import com.example.data.model.OrderStatus
import com.example.data.model.PackUnit
import com.example.data.model.PaintCategory
import com.example.data.model.PaintInquiry
import com.example.data.model.PaintOrder
import com.example.data.model.PaintProduct
import com.example.data.model.PaymentMethod
import com.example.data.model.ProductCatalog
import com.example.data.model.ShippingProfile
import com.example.data.model.StoreOwnerConfig
import com.example.data.model.UiState
import com.example.data.repository.PaintOrderRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Immutable
data class CheckoutFormState(
    val customerName: String = "",
    val customerPhone: String = "",
    val addressLine: String = "",
    val city: String = "",
    val state: String = "",
    val pincode: String = "",
    val notes: String = "",
    val paymentMethod: PaymentMethod = PaymentMethod.COD,
    val saveAddress: Boolean = true,
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null
)

@Immutable
data class InquiryFormState(
    val customerName: String = "",
    val customerPhone: String = "",
    val city: String = "",
    val state: String = "",
    val productInterest: String = ProductCatalog.products.first().name,
    val estimatedQuantity: String = "",
    val message: String = "",
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class StoreViewModel(
    private val repository: PaintOrderRepository,
    private val currentUserId: String,
    private val userDisplayName: String,
    val isVerifiedAdmin: Boolean
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow(PaintCategory.ALL)
    val selectedCategory: StateFlow<PaintCategory> = _selectedCategory.asStateFlow()

    val filteredProducts: StateFlow<List<PaintProduct>> = combine(
        _searchQuery,
        _selectedCategory
    ) { query, category ->
        val trimmed = query.trim().lowercase()
        ProductCatalog.products.filter { product ->
            val matchesCat = category == PaintCategory.ALL || product.category == category
            val matchesQuery = trimmed.isEmpty() ||
                product.name.lowercase().contains(trimmed) ||
                product.category.title.lowercase().contains(trimmed) ||
                product.finishType.lowercase().contains(trimmed) ||
                product.description.lowercase().contains(trimmed)
            matchesCat && matchesQuery
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = ProductCatalog.products
    )

    private val _cartItems = MutableStateFlow<List<CartItem>>(emptyList())
    val cartItems: StateFlow<List<CartItem>> = _cartItems.asStateFlow()

    val cartTotalCount: StateFlow<Int> = _cartItems
        .map { items -> items.sumOf { it.quantity } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), 0)

    val cartTotalAmount: StateFlow<Int> = _cartItems
        .map { items -> items.sumOf { it.totalPrice } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), 0)

    val cartTotalLitres: StateFlow<Int> = _cartItems
        .map { items -> items.sumOf { it.totalLitres } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), 0)

    private val _checkoutForm = MutableStateFlow(
        CheckoutFormState(customerName = userDisplayName)
    )
    val checkoutForm: StateFlow<CheckoutFormState> = _checkoutForm.asStateFlow()

    private val _inquiryForm = MutableStateFlow(
        InquiryFormState(customerName = userDisplayName)
    )
    val inquiryForm: StateFlow<InquiryFormState> = _inquiryForm.asStateFlow()

    private val _lastPlacedOrder = MutableStateFlow<PaintOrder?>(null)
    val lastPlacedOrder: StateFlow<PaintOrder?> = _lastPlacedOrder.asStateFlow()

    private val _lastSubmittedInquiry = MutableStateFlow<PaintInquiry?>(null)
    val lastSubmittedInquiry: StateFlow<PaintInquiry?> = _lastSubmittedInquiry.asStateFlow()

    private val _ownerModeEnabled = MutableStateFlow(isVerifiedAdmin)
    val ownerModeEnabled: StateFlow<Boolean> = _ownerModeEnabled.asStateFlow()

    private val _actionError = MutableStateFlow<String?>(null)
    val actionError: StateFlow<String?> = _actionError.asStateFlow()

    val ownerConfig: StateFlow<StoreOwnerConfig> = repository.observeOwnerConfig()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = StoreOwnerConfig()
        )

    val ordersState: StateFlow<UiState<List<PaintOrder>>> = _ownerModeEnabled
        .flatMapLatest { adminView ->
            repository.observeOrders(currentUserId, isAdminView = isVerifiedAdmin && adminView)
                .map<List<PaintOrder>, UiState<List<PaintOrder>>> { UiState.Success(it) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val rootError = firestoreError ?: error
                    Log.w(TAG, "Error observing orders", rootError)
                    emit(UiState.Error(rootError.localizedMessage ?: "Failed to load orders"))
                }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val inquiriesState: StateFlow<UiState<List<PaintInquiry>>> = _ownerModeEnabled
        .flatMapLatest { adminView ->
            repository.observeInquiries(currentUserId, isAdminView = isVerifiedAdmin && adminView)
                .map<List<PaintInquiry>, UiState<List<PaintInquiry>>> { UiState.Success(it) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val rootError = firestoreError ?: error
                    Log.w(TAG, "Error observing inquiries", rootError)
                    emit(UiState.Error(rootError.localizedMessage ?: "Failed to load inquiries"))
                }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    init {
        loadSavedProfile()
    }

    private fun loadSavedProfile() {
        viewModelScope.launch {
            val saved: ShippingProfile? = repository.loadSavedShippingProfile(currentUserId)
            if (saved != null) {
                _checkoutForm.update { form ->
                    form.copy(
                        customerName = saved.customerName.ifBlank { form.customerName },
                        customerPhone = saved.customerPhone,
                        addressLine = saved.addressLine,
                        city = saved.city,
                        state = saved.state,
                        pincode = saved.pincode
                    )
                }
                _inquiryForm.update { form ->
                    form.copy(
                        customerName = saved.customerName.ifBlank { form.customerName },
                        customerPhone = saved.customerPhone,
                        city = saved.city,
                        state = saved.state
                    )
                }
            }
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectCategory(category: PaintCategory) {
        _selectedCategory.value = category
    }

    fun addToCart(product: PaintProduct, unit: PackUnit, quantity: Int = 1) {
        if (quantity <= 0) return
        _cartItems.update { current ->
            val key = "${product.id}_${unit.name}"
            val existing = current.firstOrNull { it.lineKey == key }
            if (existing != null) {
                current.map {
                    if (it.lineKey == key) it.copy(quantity = (it.quantity + quantity).coerceAtMost(999))
                    else it
                }
            } else {
                if (current.size >= 25) current else current + CartItem(product, unit, quantity)
            }
        }
    }

    fun buyNow(product: PaintProduct, unit: PackUnit, quantity: Int = 1) {
        val key = "${product.id}_${unit.name}"
        val alreadyInCart = _cartItems.value.any { it.lineKey == key }
        if (!alreadyInCart) {
            addToCart(product, unit, quantity)
        }
    }

    fun updateCartItemQuantity(lineKey: String, newQuantity: Int) {
        _cartItems.update { current ->
            if (newQuantity <= 0) {
                current.filterNot { it.lineKey == lineKey }
            } else {
                current.map {
                    if (it.lineKey == lineKey) it.copy(quantity = newQuantity.coerceAtMost(999))
                    else it
                }
            }
        }
    }

    fun updateCartItemUnit(lineKey: String, newUnit: PackUnit) {
        _cartItems.update { current ->
            val target = current.firstOrNull { it.lineKey == lineKey } ?: return@update current
            if (target.unit == newUnit) return@update current
            val withoutTarget = current.filterNot { it.lineKey == lineKey }
            val mergedKey = "${target.product.id}_${newUnit.name}"
            val existingNew = withoutTarget.firstOrNull { it.lineKey == mergedKey }
            if (existingNew != null) {
                withoutTarget.map {
                    if (it.lineKey == mergedKey) it.copy(quantity = (it.quantity + target.quantity).coerceAtMost(999))
                    else it
                }
            } else {
                withoutTarget + target.copy(unit = newUnit)
            }
        }
    }

    fun removeCartItem(lineKey: String) {
        _cartItems.update { current -> current.filterNot { it.lineKey == lineKey } }
    }

    fun clearCart() {
        _cartItems.value = emptyList()
    }

    fun updateCheckoutForm(transform: (CheckoutFormState) -> CheckoutFormState) {
        _checkoutForm.update { transform(it).copy(errorMessage = null) }
    }

    fun updateInquiryForm(transform: (InquiryFormState) -> InquiryFormState) {
        _inquiryForm.update { transform(it).copy(errorMessage = null) }
    }

    fun placeOrder() {
        val items = _cartItems.value
        val form = _checkoutForm.value
        if (items.isEmpty()) {
            _checkoutForm.update { it.copy(errorMessage = "Your cart is empty. Add products first.") }
            return
        }
        val cleanPhone = form.customerPhone.filter { it.isDigit() }
        val cleanPin = form.pincode.filter { it.isDigit() }
        val validationError = when {
            form.customerName.trim().length < 2 -> "Please enter customer full name."
            cleanPhone.length !in 10..15 -> "Please enter a valid 10-digit mobile number."
            form.addressLine.trim().length < 5 -> "Please enter complete delivery address."
            form.city.trim().length < 2 -> "Please enter delivery city."
            form.state.trim().length < 2 -> "Please enter delivery state."
            cleanPin.length != 6 -> "Please enter a valid 6-digit Indian pincode."
            else -> null
        }
        if (validationError != null) {
            _checkoutForm.update { it.copy(errorMessage = validationError) }
            return
        }

        _checkoutForm.update { it.copy(isSubmitting = true, errorMessage = null) }
        viewModelScope.launch {
            val result = repository.placeOrder(
                customerName = form.customerName,
                customerPhone = cleanPhone,
                addressLine = form.addressLine,
                city = form.city,
                state = form.state,
                pincode = cleanPin,
                cartItems = items,
                paymentMethod = form.paymentMethod,
                notes = form.notes,
                saveAddress = form.saveAddress
            )
            result.onSuccess { placed ->
                _cartItems.value = emptyList()
                _checkoutForm.update { it.copy(isSubmitting = false, notes = "", errorMessage = null) }
                _lastPlacedOrder.value = placed
            }.onFailure { err ->
                _checkoutForm.update {
                    it.copy(
                        isSubmitting = false,
                        errorMessage = err.localizedMessage ?: "Failed to place order. Please retry."
                    )
                }
            }
        }
    }

    fun dismissPlacedOrderDialog() {
        _lastPlacedOrder.value = null
    }

    fun submitInquiry() {
        val form = _inquiryForm.value
        val cleanPhone = form.customerPhone.filter { it.isDigit() }
        val validationError = when {
            form.customerName.trim().length < 2 -> "Please enter your name."
            cleanPhone.length !in 10..15 -> "Please enter a valid 10-digit mobile number."
            form.city.trim().length < 2 -> "Please enter your city."
            form.state.trim().length < 2 -> "Please enter your state."
            form.productInterest.trim().length < 2 -> "Please select a product."
            form.estimatedQuantity.trim().isEmpty() -> "Please enter estimated quantity (Litre / Bucket / Drum)."
            form.message.trim().length < 3 -> "Please enter your inquiry message."
            else -> null
        }
        if (validationError != null) {
            _inquiryForm.update { it.copy(errorMessage = validationError) }
            return
        }

        _inquiryForm.update { it.copy(isSubmitting = true, errorMessage = null) }
        viewModelScope.launch {
            val result = repository.submitInquiry(
                customerName = form.customerName,
                customerPhone = cleanPhone,
                city = form.city,
                state = form.state,
                productInterest = form.productInterest,
                estimatedQuantity = form.estimatedQuantity,
                message = form.message
            )
            result.onSuccess { created ->
                _inquiryForm.update {
                    it.copy(
                        isSubmitting = false,
                        estimatedQuantity = "",
                        message = "",
                        errorMessage = null
                    )
                }
                _lastSubmittedInquiry.value = created
            }.onFailure { err ->
                _inquiryForm.update {
                    it.copy(
                        isSubmitting = false,
                        errorMessage = err.localizedMessage ?: "Failed to submit inquiry."
                    )
                }
            }
        }
    }

    fun dismissSubmittedInquiryDialog() {
        _lastSubmittedInquiry.value = null
    }

    fun toggleOwnerMode(enabled: Boolean) {
        if (isVerifiedAdmin) {
            _ownerModeEnabled.value = enabled
        }
    }

    fun updateOrderStatus(orderId: String, status: OrderStatus) {
        viewModelScope.launch {
            repository.updateOrderStatus(orderId, status).onFailure { err ->
                _actionError.value = err.localizedMessage ?: "Could not update order status."
            }
        }
    }

    fun updateInquiryStatus(inquiryId: String, status: InquiryStatus) {
        viewModelScope.launch {
            repository.updateInquiryStatus(inquiryId, status).onFailure { err ->
                _actionError.value = err.localizedMessage ?: "Could not update inquiry status."
            }
        }
    }

    fun updateOwnerConfig(ownerName: String, ownerPhone: String, onDone: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            val res = repository.updateOwnerConfig(ownerName, ownerPhone)
            onDone(res)
        }
    }

    fun clearActionError() {
        _actionError.value = null
    }

    private companion object {
        const val TAG = "StoreViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
