package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.FreshSabjiDataSource
import com.example.model.AppLanguage
import com.example.model.CartItem
import com.example.model.CustomerOrder
import com.example.model.DEFAULT_CITY
import com.example.model.DELIVERY_CHARGE_INR
import com.example.model.DefaultVegetables
import com.example.model.OrderStatus
import com.example.model.PrepOption
import com.example.model.SavedAddress
import com.example.model.Vegetable
import com.example.model.VegetableCategory
import com.example.model.WeightOption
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
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@OptIn(ExperimentalCoroutinesApi::class)
class FreshSabjiViewModel(
    private val repository: FreshSabjiDataSource,
    val currentUserId: String,
    val userEmail: String? = null,
    val isEmailVerified: Boolean = false,
    val userDisplayName: String? = null,
) : ViewModel() {

    private val _language = MutableStateFlow(AppLanguage.EN)
    val language: StateFlow<AppLanguage> = _language.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow(VegetableCategory.ALL)
    val selectedCategory: StateFlow<VegetableCategory> = _selectedCategory.asStateFlow()

    private val _cartItems = MutableStateFlow<List<CartItem>>(emptyList())
    val cartItems: StateFlow<List<CartItem>> = _cartItems.asStateFlow()

    private val _isPlacingOrder = MutableStateFlow(false)
    val isPlacingOrder: StateFlow<Boolean> = _isPlacingOrder.asStateFlow()

    private val _lastPlacedOrder = MutableStateFlow<CustomerOrder?>(null)
    val lastPlacedOrder: StateFlow<CustomerOrder?> = _lastPlacedOrder.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private var hasAttemptedAutoSeed = false

    val isAdmin: StateFlow<Boolean> = repository.observeIsAdmin(
        userId = currentUserId,
        email = userEmail,
        emailVerified = isEmailVerified
    )
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Admin check failed", error)
            emit(false)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = isEmailVerified && userEmail.equals("vaishalikumre60@gmail.com", ignoreCase = true)
        )

    val catalogState: StateFlow<UiState<List<Vegetable>>> = combine(
        repository.observeVegetables(),
        isAdmin
    ) { remoteVegetables, admin ->
        if (remoteVegetables.isEmpty()) {
            if (admin && !hasAttemptedAutoSeed) {
                hasAttemptedAutoSeed = true
                viewModelScope.launch {
                    repository.seedDefaultVegetablesIfEmpty()
                }
            }
            DefaultVegetables.all
        } else {
            remoteVegetables
        }
    }
        .map<List<Vegetable>, UiState<List<Vegetable>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing vegetables", rootError)
            emit(UiState.Error(rootError.message ?: "Unable to load vegetable prices"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val filteredVegetables: StateFlow<UiState<List<Vegetable>>> = combine(
        catalogState,
        _searchQuery,
        _selectedCategory
    ) { state, query, category ->
        when (state) {
            is UiState.Loading -> UiState.Loading
            is UiState.Error -> state
            is UiState.Success -> {
                val trimmed = query.trim().lowercase()
                val filtered = state.data.filter { veg ->
                    val matchesCategory = category == VegetableCategory.ALL || veg.category == category.id
                    val matchesQuery = trimmed.isBlank() ||
                        veg.nameEn.lowercase().contains(trimmed) ||
                        veg.nameHi.lowercase().contains(trimmed) ||
                        veg.searchKeywords.lowercase().contains(trimmed)
                    matchesCategory && matchesQuery
                }
                UiState.Success(filtered)
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading
    )

    val customerOrdersState: StateFlow<UiState<List<CustomerOrder>>> =
        repository.observeCustomerOrders(currentUserId)
            .map<List<CustomerOrder>, UiState<List<CustomerOrder>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing customer orders", rootError)
                emit(UiState.Error(rootError.message ?: "Unable to load your orders"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val adminOrdersState: StateFlow<UiState<List<CustomerOrder>>> = isAdmin
        .flatMapLatest { admin ->
            if (!admin) {
                flowOf<UiState<List<CustomerOrder>>>(UiState.Success(emptyList()))
            } else {
                repository.observeAllOrdersAdmin()
                    .map<List<CustomerOrder>, UiState<List<CustomerOrder>>> { UiState.Success(it) }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val rootError = firestoreError ?: error
                        Log.w(TAG, "Error observing admin orders", rootError)
                        emit(UiState.Error(rootError.message ?: "Unable to load store orders"))
                    }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val savedAddressesState: StateFlow<UiState<List<SavedAddress>>> =
        repository.observeSavedAddresses(currentUserId)
            .map<List<SavedAddress>, UiState<List<SavedAddress>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing saved addresses", rootError)
                emit(UiState.Error(rootError.message ?: "Unable to load saved addresses"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val cartSubtotal: StateFlow<Int> = _cartItems
        .map { items -> items.sumOf { it.lineTotal } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    val cartTotalWithDelivery: StateFlow<Int> = cartSubtotal
        .map { subtotal -> if (subtotal > 0) subtotal + DELIVERY_CHARGE_INR.toInt() else 0 }
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    fun toggleLanguage() {
        _language.update { if (it == AppLanguage.EN) AppLanguage.HI else AppLanguage.EN }
    }

    fun setLanguage(lang: AppLanguage) {
        _language.value = lang
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectCategory(category: VegetableCategory) {
        _selectedCategory.value = category
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun clearLastPlacedOrder() {
        _lastPlacedOrder.value = null
    }

    fun addToCart(
        vegetable: Vegetable,
        weightOption: WeightOption,
        prepOption: PrepOption,
    ) {
        if (!vegetable.inStock) {
            _snackbarMessage.value = if (_language.value == AppLanguage.HI) {
                "${vegetable.nameHi} अभी स्टॉक में नहीं है"
            } else {
                "${vegetable.nameEn} is currently out of stock"
            }
            return
        }
        val effectivePrep = if (vegetable.prepAvailable) prepOption else PrepOption.WHOLE
        val key = "${vegetable.id}_${weightOption.name}_${effectivePrep.name}"
        _cartItems.update { current ->
            val existingIndex = current.indexOfFirst { it.cartKey == key }
            if (existingIndex >= 0) {
                current.toMutableList().also { list ->
                    val existing = list[existingIndex]
                    list[existingIndex] = existing.copy(
                        pricePerKg = vegetable.pricePerKg,
                        quantity = (existing.quantity + 1).coerceAtMost(25)
                    )
                }
            } else {
                current + CartItem(
                    vegId = vegetable.id,
                    nameEn = vegetable.nameEn,
                    nameHi = vegetable.nameHi,
                    imageKey = vegetable.imageKey,
                    pricePerKg = vegetable.pricePerKg,
                    weightOption = weightOption,
                    prepOption = effectivePrep,
                    quantity = 1,
                )
            }
        }
    }

    fun decrementCartItem(cartKey: String) {
        _cartItems.update { current ->
            val existing = current.firstOrNull { it.cartKey == cartKey } ?: return@update current
            if (existing.quantity <= 1) {
                current.filterNot { it.cartKey == cartKey }
            } else {
                current.map {
                    if (it.cartKey == cartKey) it.copy(quantity = it.quantity - 1) else it
                }
            }
        }
    }

    fun incrementCartItem(cartKey: String) {
        _cartItems.update { current ->
            current.map {
                if (it.cartKey == cartKey) it.copy(quantity = (it.quantity + 1).coerceAtMost(25)) else it
            }
        }
    }

    fun removeFromCart(cartKey: String) {
        _cartItems.update { current -> current.filterNot { it.cartKey == cartKey } }
    }

    fun clearCart() {
        _cartItems.value = emptyList()
    }

    fun placeOrder(
        customerName: String,
        phoneNumber: String,
        deliveryAddress: String,
        saveAddressForFuture: Boolean,
        addressLabel: String = "Home",
        landmark: String = "",
        pincode: String = "442001",
        onOrderSuccess: (CustomerOrder) -> Unit = {},
    ) {
        val itemsSnapshot = _cartItems.value
        if (itemsSnapshot.isEmpty()) {
            _snackbarMessage.value = "Your cart is empty"
            return
        }
        viewModelScope.launch {
            _isPlacingOrder.value = true
            val result = repository.placeOrder(
                customerName = customerName,
                phoneNumber = phoneNumber,
                deliveryAddress = deliveryAddress,
                cartItems = itemsSnapshot
            )
            _isPlacingOrder.value = false
            result.onSuccess { order ->
                _lastPlacedOrder.value = order
                _cartItems.value = emptyList()
                if (saveAddressForFuture) {
                    repository.saveAddress(
                        userId = currentUserId,
                        address = SavedAddress(
                            label = addressLabel.ifBlank { "Home" },
                            recipientName = customerName.trim(),
                            phoneNumber = phoneNumber.filter { it.isDigit() || it == '+' },
                            streetAddress = deliveryAddress.trim(),
                            landmark = landmark.trim(),
                            city = DEFAULT_CITY,
                            pincode = pincode.filter { it.isDigit() }.ifBlank { "442001" },
                            defaultAddress = true,
                        )
                    )
                }
                onOrderSuccess(order)
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Failed to place order"
            }
        }
    }

    fun markOrderWhatsappSent(orderId: String) {
        if (orderId.isBlank()) return
        viewModelScope.launch {
            repository.markOrderWhatsappSent(orderId)
        }
    }

    fun cancelPendingOrder(orderId: String) {
        viewModelScope.launch {
            repository.cancelPendingOrder(orderId)
                .onSuccess {
                    _snackbarMessage.value = if (_language.value == AppLanguage.HI) {
                        "ऑर्डर रद्द कर दिया गया"
                    } else {
                        "Order cancelled"
                    }
                }
                .onFailure { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "Could not cancel order"
                }
        }
    }

    fun saveAddress(address: SavedAddress, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            repository.saveAddress(currentUserId, address)
                .onSuccess {
                    _snackbarMessage.value = if (_language.value == AppLanguage.HI) {
                        "पता सहेजा गया"
                    } else {
                        "Delivery address saved"
                    }
                    onSuccess()
                }
                .onFailure { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "Could not save address"
                }
        }
    }

    fun deleteAddress(addressId: String) {
        viewModelScope.launch {
            repository.deleteAddress(currentUserId, addressId)
                .onSuccess {
                    _snackbarMessage.value = if (_language.value == AppLanguage.HI) {
                        "पता हटाया गया"
                    } else {
                        "Address removed"
                    }
                }
                .onFailure { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "Could not remove address"
                }
        }
    }

    // --- Admin Actions ---

    fun seedCatalogAdmin() {
        viewModelScope.launch {
            repository.seedDefaultVegetablesIfEmpty()
                .onSuccess { count ->
                    _snackbarMessage.value = if (count > 0) {
                        "Synced $count Wardha vegetables to Firestore"
                    } else {
                        "Catalog already synced in Firestore"
                    }
                }
                .onFailure { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "Failed to sync catalog"
                }
        }
    }

    fun saveVegetableAdmin(vegetable: Vegetable, isNew: Boolean, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            repository.saveVegetable(vegetable, isNew)
                .onSuccess {
                    _snackbarMessage.value = if (isNew) {
                        "${vegetable.nameEn} added"
                    } else {
                        "${vegetable.nameEn} updated"
                    }
                    onSuccess()
                }
                .onFailure { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "Failed to save vegetable"
                }
        }
    }

    fun updatePriceAndStockAdmin(veg: Vegetable, newPricePerKg: Long, inStock: Boolean) {
        viewModelScope.launch {
            repository.updateVegetablePriceAndStock(veg.id, newPricePerKg, inStock)
                .onSuccess {
                    _snackbarMessage.value = "${veg.nameEn}: ₹$newPricePerKg/kg • " +
                        if (inStock) "In Stock" else "Out of Stock"
                }
                .onFailure { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "Failed to update ${veg.nameEn}"
                }
        }
    }

    fun deleteVegetableAdmin(veg: Vegetable) {
        viewModelScope.launch {
            repository.deleteVegetable(veg.id)
                .onSuccess {
                    _snackbarMessage.value = "${veg.nameEn} removed from catalog"
                }
                .onFailure { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "Failed to remove ${veg.nameEn}"
                }
        }
    }

    fun updateOrderStatusAdmin(orderId: String, newStatus: OrderStatus) {
        viewModelScope.launch {
            repository.updateOrderStatusAdmin(orderId, newStatus)
                .onSuccess {
                    _snackbarMessage.value = "Order updated to ${newStatus.labelEn}"
                }
                .onFailure { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "Failed to update order status"
                }
        }
    }

    private companion object {
        const val TAG = "FreshSabjiVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
