package com.example.data

import android.content.Context
import com.example.R
import com.example.model.BOOTSTRAPPED_ADMIN_EMAIL
import com.example.model.CartItem
import com.example.model.CustomerOrder
import com.example.model.DEFAULT_CITY
import com.example.model.DELIVERY_CHARGE_INR
import com.example.model.DefaultVegetables
import com.example.model.OrderStatus
import com.example.model.SavedAddress
import com.example.model.Vegetable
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

interface FreshSabjiDataSource {
    fun observeVegetables(): Flow<List<Vegetable>>
    fun observeCustomerOrders(userId: String): Flow<List<CustomerOrder>>
    fun observeAllOrdersAdmin(): Flow<List<CustomerOrder>>
    fun observeSavedAddresses(userId: String): Flow<List<SavedAddress>>
    fun observeIsAdmin(userId: String, email: String?, emailVerified: Boolean): Flow<Boolean>
    suspend fun seedDefaultVegetablesIfEmpty(): Result<Int>
    suspend fun saveVegetable(vegetable: Vegetable, isNew: Boolean): Result<Unit>
    suspend fun updateVegetablePriceAndStock(vegId: String, pricePerKg: Long, inStock: Boolean): Result<Unit>
    suspend fun deleteVegetable(vegId: String): Result<Unit>
    suspend fun placeOrder(
        customerName: String,
        phoneNumber: String,
        deliveryAddress: String,
        cartItems: List<CartItem>,
    ): Result<CustomerOrder>
    suspend fun markOrderWhatsappSent(orderId: String): Result<Unit>
    suspend fun cancelPendingOrder(orderId: String): Result<Unit>
    suspend fun updateOrderStatusAdmin(orderId: String, newStatus: OrderStatus): Result<Unit>
    suspend fun saveAddress(userId: String, address: SavedAddress): Result<Unit>
    suspend fun deleteAddress(userId: String, addressId: String): Result<Unit>
}

class FreshSabjiRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) : FreshSabjiDataSource {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("Please sign in with Google before continuing.")
        }
        return uid
    }

    override fun observeVegetables(): Flow<List<Vegetable>> = flow {
        val uid = requireUserId()
        val path = "vegetables"
        emitAll(
            db.collection(path)
                .whereEqualTo("catalogActive", true)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Vegetable::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(compareBy<Vegetable> { it.sortOrder }.thenBy { it.nameEn })
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    override fun observeCustomerOrders(userId: String): Flow<List<CustomerOrder>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val path = "orders"
        emitAll(
            db.collection(path)
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CustomerOrder::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    override fun observeAllOrdersAdmin(): Flow<List<CustomerOrder>> = flow {
        val uid = requireUserId()
        val path = "orders"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CustomerOrder::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    override fun observeSavedAddresses(userId: String): Flow<List<SavedAddress>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val path = "users/$userId/addresses"
        emitAll(
            db.collection("users")
                .document(userId)
                .collection("addresses")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SavedAddress::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareByDescending<SavedAddress> { it.defaultAddress }
                            .thenByDescending { it.updatedAt?.seconds ?: 0L }
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    override fun observeIsAdmin(userId: String, email: String?, emailVerified: Boolean): Flow<Boolean> = flow {
        if (emailVerified && email.equals(BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true)) {
            emit(true)
            return@flow
        }
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val path = "admins/$userId"
        emitAll(
            db.collection("admins")
                .document(userId)
                .snapshots()
                .map { snapshot -> snapshot.exists() }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.GET, path)
                    }
                    emit(false)
                }
        )
    }

    override suspend fun seedDefaultVegetablesIfEmpty(): Result<Int> {
        val path = "vegetables"
        return try {
            requireUserId()
            val existing = db.collection(path)
                .whereEqualTo("catalogActive", true)
                .limit(1)
                .get()
                .await()
            if (!existing.isEmpty) {
                return Result.success(0)
            }
            val batch = db.batch()
            DefaultVegetables.all.forEach { veg ->
                val docRef = db.collection(path).document(veg.id)
                val payload = mapOf(
                    "nameEn" to veg.nameEn,
                    "nameHi" to veg.nameHi,
                    "searchKeywords" to veg.searchKeywords,
                    "category" to veg.category,
                    "pricePerKg" to veg.pricePerKg,
                    "inStock" to veg.inStock,
                    "prepAvailable" to veg.prepAvailable,
                    "imageKey" to veg.imageKey,
                    "sortOrder" to veg.sortOrder,
                    "catalogActive" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                batch.set(docRef, payload)
            }
            batch.commit().await()
            Result.success(DefaultVegetables.all.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun saveVegetable(vegetable: Vegetable, isNew: Boolean): Result<Unit> {
        val vegId = vegetable.id.ifBlank {
            vegetable.nameEn.lowercase()
                .replace(Regex("[^a-z0-9]+"), "_")
                .trim('_')
                .ifBlank { "veg_${System.currentTimeMillis()}" }
        }
        val docPath = "vegetables/$vegId"
        return try {
            requireUserId()
            require(vegetable.nameEn.trim().length in 1..80) { "English name must be 1-80 characters" }
            require(vegetable.nameHi.trim().length in 1..80) { "Hindi name must be 1-80 characters" }
            require(vegetable.pricePerKg in 1L..10000L) { "Price per kg must be between ₹1 and ₹10,000" }
            val docRef = db.collection("vegetables").document(vegId)
            if (isNew) {
                val payload = mapOf(
                    "nameEn" to vegetable.nameEn.trim(),
                    "nameHi" to vegetable.nameHi.trim(),
                    "searchKeywords" to vegetable.searchKeywords.trim().take(200),
                    "category" to vegetable.category,
                    "pricePerKg" to vegetable.pricePerKg,
                    "inStock" to vegetable.inStock,
                    "prepAvailable" to vegetable.prepAvailable,
                    "imageKey" to vegetable.imageKey.ifBlank { "potato" },
                    "sortOrder" to vegetable.sortOrder.coerceIn(0L, 1000L),
                    "catalogActive" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.set(payload).await()
            } else {
                val updates = mapOf(
                    "nameEn" to vegetable.nameEn.trim(),
                    "nameHi" to vegetable.nameHi.trim(),
                    "searchKeywords" to vegetable.searchKeywords.trim().take(200),
                    "category" to vegetable.category,
                    "pricePerKg" to vegetable.pricePerKg,
                    "inStock" to vegetable.inStock,
                    "prepAvailable" to vegetable.prepAvailable,
                    "imageKey" to vegetable.imageKey.ifBlank { "potato" },
                    "sortOrder" to vegetable.sortOrder.coerceIn(0L, 1000L),
                    "catalogActive" to true,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(
                e,
                if (isNew) OperationType.CREATE else OperationType.UPDATE,
                docPath
            )
            Result.failure(e)
        }
    }

    override suspend fun updateVegetablePriceAndStock(
        vegId: String,
        pricePerKg: Long,
        inStock: Boolean,
    ): Result<Unit> {
        val docPath = "vegetables/$vegId"
        return try {
            requireUserId()
            require(vegId.isNotBlank()) { "Vegetable ID cannot be blank" }
            require(pricePerKg in 1L..10000L) { "Price per kg must be between ₹1 and ₹10,000" }
            db.collection("vegetables").document(vegId).update(
                mapOf(
                    "pricePerKg" to pricePerKg,
                    "inStock" to inStock,
                    "updatedAt" to FieldValue.serverTimestamp(),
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

    override suspend fun deleteVegetable(vegId: String): Result<Unit> {
        val docPath = "vegetables/$vegId"
        return try {
            requireUserId()
            require(vegId.isNotBlank()) { "Vegetable ID cannot be blank" }
            db.collection("vegetables").document(vegId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun placeOrder(
        customerName: String,
        phoneNumber: String,
        deliveryAddress: String,
        cartItems: List<CartItem>,
    ): Result<CustomerOrder> {
        var docPath = "orders"
        return try {
            val uid = requireUserId()
            val trimmedName = customerName.trim()
            val cleanPhone = phoneNumber.filter { it.isDigit() || it == '+' }
            val trimmedAddress = deliveryAddress.trim()

            require(trimmedName.length in 2..80) { "Please enter your name (2-80 characters)" }
            require(cleanPhone.length in 10..15) { "Please enter a valid 10-digit phone number" }
            require(trimmedAddress.length in 5..300) { "Please enter a complete delivery address" }
            require(cartItems.isNotEmpty() && cartItems.size <= 50) { "Cart must have 1 to 50 items" }

            val orderItems = cartItems.map { it.toOrderItem() }
            val subtotal = orderItems.sumOf { it.lineTotal }
            val totalAmount = subtotal + DELIVERY_CHARGE_INR

            val docRef = db.collection("orders").document()
            docPath = docRef.path

            val payload = mapOf(
                "userId" to uid,
                "customerName" to trimmedName,
                "phoneNumber" to cleanPhone,
                "deliveryAddress" to trimmedAddress,
                "deliveryCity" to DEFAULT_CITY,
                "items" to orderItems.map { it.toMap() },
                "subtotal" to subtotal,
                "deliveryCharge" to DELIVERY_CHARGE_INR,
                "totalAmount" to totalAmount,
                "status" to OrderStatus.PENDING.id,
                "whatsappSent" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()

            Result.success(
                CustomerOrder(
                    id = docRef.id,
                    userId = uid,
                    customerName = trimmedName,
                    phoneNumber = cleanPhone,
                    deliveryAddress = trimmedAddress,
                    deliveryCity = DEFAULT_CITY,
                    items = orderItems,
                    subtotal = subtotal,
                    deliveryCharge = DELIVERY_CHARGE_INR,
                    totalAmount = totalAmount,
                    status = OrderStatus.PENDING.id,
                    whatsappSent = false,
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun markOrderWhatsappSent(orderId: String): Result<Unit> {
        val docPath = "orders/$orderId"
        return try {
            requireUserId()
            require(orderId.isNotBlank())
            db.collection("orders").document(orderId).update(
                mapOf(
                    "whatsappSent" to true,
                    "updatedAt" to FieldValue.serverTimestamp(),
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

    override suspend fun cancelPendingOrder(orderId: String): Result<Unit> {
        val docPath = "orders/$orderId"
        return try {
            requireUserId()
            require(orderId.isNotBlank())
            db.collection("orders").document(orderId).update(
                mapOf(
                    "status" to OrderStatus.CANCELLED.id,
                    "updatedAt" to FieldValue.serverTimestamp(),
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

    override suspend fun updateOrderStatusAdmin(orderId: String, newStatus: OrderStatus): Result<Unit> {
        val docPath = "orders/$orderId"
        return try {
            requireUserId()
            require(orderId.isNotBlank())
            db.collection("orders").document(orderId).update(
                mapOf(
                    "status" to newStatus.id,
                    "updatedAt" to FieldValue.serverTimestamp(),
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

    override suspend fun saveAddress(userId: String, address: SavedAddress): Result<Unit> {
        val addressId = address.id.ifBlank { db.collection("users").document(userId).collection("addresses").document().id }
        val docPath = "users/$userId/addresses/$addressId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val trimmedRecipient = address.recipientName.trim()
            val cleanPhone = address.phoneNumber.filter { it.isDigit() || it == '+' }
            val trimmedStreet = address.streetAddress.trim()
            val trimmedLandmark = address.landmark.trim().take(120)
            val trimmedCity = address.city.trim().ifBlank { DEFAULT_CITY }
            val trimmedPincode = address.pincode.filter { it.isDigit() }.ifBlank { "442001" }

            require(address.label.trim().length in 1..30) { "Label must be 1-30 characters" }
            require(trimmedRecipient.length in 2..80) { "Recipient name must be 2-80 characters" }
            require(cleanPhone.length in 10..15) { "Phone number must be 10-15 digits" }
            require(trimmedStreet.length in 5..240) { "Street address must be 5-240 characters" }
            require(trimmedPincode.length in 6..10) { "PIN code must be at least 6 digits" }

            val docRef = db.collection("users").document(userId).collection("addresses").document(addressId)
            if (address.id.isBlank()) {
                docRef.set(
                    mapOf(
                        "label" to address.label.trim(),
                        "recipientName" to trimmedRecipient,
                        "phoneNumber" to cleanPhone,
                        "streetAddress" to trimmedStreet,
                        "landmark" to trimmedLandmark,
                        "city" to trimmedCity,
                        "pincode" to trimmedPincode,
                        "defaultAddress" to address.defaultAddress,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "label" to address.label.trim(),
                        "recipientName" to trimmedRecipient,
                        "phoneNumber" to cleanPhone,
                        "streetAddress" to trimmedStreet,
                        "landmark" to trimmedLandmark,
                        "city" to trimmedCity,
                        "pincode" to trimmedPincode,
                        "defaultAddress" to address.defaultAddress,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(
                e,
                if (address.id.isBlank()) OperationType.CREATE else OperationType.UPDATE,
                docPath
            )
            Result.failure(e)
        }
    }

    override suspend fun deleteAddress(userId: String, addressId: String): Result<Unit> {
        val docPath = "users/$userId/addresses/$addressId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            require(addressId.isNotBlank())
            db.collection("users").document(userId).collection("addresses").document(addressId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
