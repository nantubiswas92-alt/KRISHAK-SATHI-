package com.example.data.remote

import android.content.Context
import android.util.Log
import com.example.R
import com.example.data.local.AppDatabase
import com.example.data.local.entity.NurseryCartEntity
import com.example.data.local.session.UserSessionManager
import com.example.data.model.AppLanguage
import com.example.data.model.DeliveryAssignmentStatus
import com.example.data.model.DeliveryPartnerProfile
import com.example.data.model.FulfillmentMode
import com.example.data.model.NurseryCartItem
import com.example.data.model.NurseryOrder
import com.example.data.model.NurseryOrderItem
import com.example.data.model.NurseryOrderStatus
import com.example.data.model.NurseryProduct
import com.example.data.model.OrderOtpUtil
import com.example.data.model.PaymentStatus
import com.example.data.model.SellerDashboardMetrics
import com.example.data.notification.OrderNotificationManager
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray

private const val TAG = "NurseryProductRepo"

class NurseryProductRepository(private val context: Context) {

    private val db: FirebaseFirestore? by lazy {
        try {
            val dbId = context.getString(R.string.firestore_database_id)
            FirebaseFirestore.getInstance(dbId)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to get Firestore: ${e.message}")
            null
        }
    }

    private val cartDao by lazy { AppDatabase.getInstance(context).nurseryMarketplaceDao() }
    private val notifManager by lazy { OrderNotificationManager(context) }
    private val prefs = context.applicationContext.getSharedPreferences("krishak_sathi_nursery_products", Context.MODE_PRIVATE)
    private val otpPrefs = context.applicationContext.getSharedPreferences("krishak_sathi_nursery_otp_private", Context.MODE_PRIVATE)

    private val _productsFlow = MutableStateFlow<List<NurseryProduct>>(emptyList())
    val allProductsFlow: Flow<List<NurseryProduct>> = _productsFlow.asStateFlow()

    private val _ordersFlow = MutableStateFlow<List<NurseryOrder>>(emptyList())
    val allOrdersFlow: Flow<List<NurseryOrder>> = _ordersFlow.asStateFlow()

    init {
        loadDataFromDisk()
    }

    private fun loadDataFromDisk() {
        try {
            val prodRaw = prefs.getString("cached_products", null)
            if (!prodRaw.isNullOrBlank()) {
                val array = JSONArray(prodRaw)
                val list = mutableListOf<NurseryProduct>()
                for (i in 0 until array.length()) {
                    list.add(NurseryRepositorySupport.jsonToProduct(array.getJSONObject(i)))
                }
                _productsFlow.value = list
            } else {
                val seedProducts = NurseryRepositorySupport.createStarterCatalogProducts()
                _productsFlow.value = seedProducts
                saveProductsToDisk(seedProducts)
            }

            val ordersRaw = prefs.getString("cached_orders", null)
            if (!ordersRaw.isNullOrBlank()) {
                val array = JSONArray(ordersRaw)
                val list = mutableListOf<NurseryOrder>()
                for (i in 0 until array.length()) {
                    list.add(NurseryRepositorySupport.jsonToOrder(array.getJSONObject(i)))
                }
                _ordersFlow.value = list
            } else {
                // No fake seeded orders — real orders are persisted upon customer checkout
                _ordersFlow.value = emptyList()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error loading nursery product data: ${e.message}")
        }
    }

    // -------------------------------------------------------------
    // Queries & Real-Time Firestore Listeners
    // -------------------------------------------------------------

    fun observeProductsBySeller(sellerUserId: String): Flow<List<NurseryProduct>> {
        val cleanId = sellerUserId.trim()
        return _productsFlow.asStateFlow().map { list ->
            if (cleanId.isBlank()) emptyList()
            else list.filter { it.sellerUserId == cleanId }
        }
    }

    fun observeApprovedMarketplaceProducts(): Flow<List<NurseryProduct>> {
        return _productsFlow.asStateFlow().map { list ->
            list.filter { it.isApproved && it.status != "ARCHIVED" }
        }
    }

    fun observeOrdersForSeller(sellerUserId: String): Flow<List<NurseryOrder>> {
        val cleanId = sellerUserId.trim()
        return _ordersFlow.asStateFlow().map { list ->
            if (cleanId.isBlank()) emptyList()
            else list.filter { it.sellerUserId == cleanId }.sortedByDescending { it.updatedDateMillis }
        }
    }

    fun observeOrdersForCustomer(customerId: String): Flow<List<NurseryOrder>> {
        val cleanId = customerId.trim()
        return _ordersFlow.asStateFlow().map { list ->
            if (cleanId.isBlank()) emptyList()
            else list.filter { it.customerId == cleanId }.sortedByDescending { it.updatedDateMillis }
        }
    }

    fun observeCartForUser(userId: String): Flow<List<NurseryCartItem>> {
        val cleanId = userId.trim()
        if (cleanId.isBlank()) return MutableStateFlow(emptyList())
        return cartDao.observeCartForUser(cleanId).map { entities ->
            entities.map { it.toDomain() }
        }
    }

    fun observeLiveOrdersRealtime(userId: String, isAdmin: Boolean): Flow<List<NurseryOrder>> {
        val cleanUid = userId.trim()
        val firestore = db
        val authUser = runCatching { Firebase.auth.currentUser }.getOrNull()
        if (firestore == null || authUser == null || cleanUid.isBlank()) {
            return _ordersFlow.asStateFlow()
        }
        return callbackFlow {
            val orderDocs = mutableMapOf<String, DocumentSnapshot>()
            val regs = mutableListOf<ListenerRegistration>()

            fun emitMerged() {
                val parsed = orderDocs.values.mapNotNull { NurseryRepositorySupport.docToOrder(it) }
                val merged = _ordersFlow.value.associateBy { it.id }.toMutableMap()
                parsed.forEach { merged[it.id] = it }
                val finalOrders = merged.values.sortedByDescending { it.updatedDateMillis }
                _ordersFlow.value = finalOrders
                saveOrdersToDisk(finalOrders)
                trySend(finalOrders)
            }

            if (isAdmin && isCurrentFirebaseAdmin()) {
                regs += firestore.collection("nursery_orders").addSnapshotListener { snap, err ->
                    if (err != null) return@addSnapshotListener
                    snap?.documents?.forEach { orderDocs[it.id] = it }
                    emitMerged()
                }
            } else {
                regs += firestore.collection("nursery_orders")
                    .whereEqualTo("customerId", authUser.uid)
                    .addSnapshotListener { snap, err ->
                        if (err != null) return@addSnapshotListener
                        snap?.documents?.forEach { orderDocs[it.id] = it }
                        emitMerged()
                    }
                regs += firestore.collection("nursery_orders")
                    .whereEqualTo("sellerUserId", cleanUid)
                    .addSnapshotListener { snap, err ->
                        if (err != null) return@addSnapshotListener
                        snap?.documents?.forEach { orderDocs[it.id] = it }
                        emitMerged()
                    }
            }
            awaitClose { regs.forEach { it.remove() } }
        }
    }

    fun getMetricsForSeller(sellerUserId: String): Flow<SellerDashboardMetrics> {
        val cleanId = sellerUserId.trim()
        return combine(_productsFlow.asStateFlow(), _ordersFlow.asStateFlow()) { products, allOrders ->
            if (cleanId.isBlank()) return@combine SellerDashboardMetrics()
            val sellerProducts = products.filter { it.sellerUserId == cleanId }
            val orders = allOrders.filter { it.sellerUserId == cleanId }

            val totalProducts = sellerProducts.size
            val activeProducts = sellerProducts.count { it.status == "ACTIVE" && it.freeStock > 0 }
            val outOfStock = sellerProducts.count { it.status == "OUT_OF_STOCK" || it.freeStock == 0 }

            val newOrders = orders.count { it.normalizedStatus == NurseryOrderStatus.ORDER_PLACED }
            val acceptedOrders = orders.count {
                it.normalizedStatus in setOf(
                    NurseryOrderStatus.SELLER_ACCEPTED,
                    NurseryOrderStatus.PACKING,
                    NurseryOrderStatus.READY_FOR_DISPATCH,
                    NurseryOrderStatus.PICKED_UP,
                    NurseryOrderStatus.OUT_FOR_DELIVERY
                )
            }
            val completedOrders = orders.count { it.normalizedStatus == NurseryOrderStatus.DELIVERED }
            val totalSales = orders.filter {
                it.normalizedStatus in setOf(
                    NurseryOrderStatus.SELLER_ACCEPTED,
                    NurseryOrderStatus.PACKING,
                    NurseryOrderStatus.READY_FOR_DISPATCH,
                    NurseryOrderStatus.PICKED_UP,
                    NurseryOrderStatus.OUT_FOR_DELIVERY,
                    NurseryOrderStatus.DELIVERED
                )
            }.sumOf { it.totalAmount }

            SellerDashboardMetrics(
                totalProducts = totalProducts,
                activeProducts = activeProducts,
                outOfStockProducts = outOfStock,
                newOrdersCount = newOrders,
                acceptedOrdersCount = acceptedOrders,
                completedOrdersCount = completedOrders,
                totalSalesAmount = totalSales
            )
        }
    }

    private fun isCurrentFirebaseAdmin(): Boolean {
        return runCatching {
            Firebase.auth.currentUser?.email?.trim()?.equals(UserSessionManager.ADMIN_EMAIL, ignoreCase = true) == true
        }.getOrDefault(false)
    }

    // -------------------------------------------------------------
    // Cart Persistence (Room + Firestore users/{uid}/nursery_cart)
    // -------------------------------------------------------------

    suspend fun addToCart(userId: String, product: NurseryProduct, quantity: Int): Result<Unit> {
        return try {
            val cleanUid = userId.trim()
            if (cleanUid.isBlank()) return Result.failure(SecurityException("Sign in required"))
            if (!product.isActuallyInStock || quantity <= 0 || quantity > product.freeStock) {
                return Result.failure(IllegalArgumentException("Requested quantity unavailable in stock"))
            }
            val existing = cartDao.getCartForUser(cleanUid).firstOrNull { it.productId == product.id }
            val mergedQty = ((existing?.quantity ?: 0) + quantity).coerceAtMost(product.freeStock)
            val cartItem = NurseryCartItem(
                userId = cleanUid,
                productId = product.id,
                nurseryId = product.nurseryId,
                sellerUserId = product.sellerUserId,
                nurseryName = product.nurseryName,
                productName = product.productName,
                category = product.category,
                imageUrl = product.images.firstOrNull { it.startsWith("https://") }.orEmpty(),
                unitPrice = product.effectivePrice,
                quantity = mergedQty,
                deliveryCharge = product.deliveryCharge,
                deliveryAvailable = product.deliveryAvailable,
                serviceAreasCsv = product.serviceAreasCsv,
                maxAvailableStock = product.freeStock,
                addedAtMillis = System.currentTimeMillis()
            )
            cartDao.upsertCartItem(NurseryCartEntity.fromDomain(cartItem))
            syncCartItemToCloud(cartItem)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateCartQuantity(userId: String, productId: String, newQuantity: Int): Result<Unit> {
        return try {
            val cleanUid = userId.trim()
            if (cleanUid.isBlank()) return Result.failure(SecurityException("Sign in required"))
            if (newQuantity <= 0) {
                return removeCartItem(cleanUid, productId)
            }
            val existing = cartDao.getCartForUser(cleanUid).firstOrNull { it.productId == productId }
                ?: return Result.failure(NoSuchElementException("Cart item not found"))
            val liveProd = _productsFlow.value.firstOrNull { it.id == productId }
            val cap = liveProd?.freeStock ?: existing.maxAvailableStock
            if (newQuantity > cap) {
                return Result.failure(IllegalStateException("Only $cap available in stock"))
            }
            val updated = existing.copy(quantity = newQuantity, maxAvailableStock = cap)
            cartDao.upsertCartItem(updated)
            syncCartItemToCloud(updated.toDomain())
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun removeCartItem(userId: String, productId: String): Result<Unit> {
        return try {
            val cleanUid = userId.trim()
            cartDao.removeCartItem(cleanUid, productId)
            val firestore = db
            val authUser = runCatching { Firebase.auth.currentUser }.getOrNull()
            if (firestore != null && authUser != null && authUser.uid == cleanUid) {
                runCatching {
                    firestore.collection("users").document(cleanUid)
                        .collection("nursery_cart").document(productId)
                        .delete().await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun syncCartItemToCloud(item: NurseryCartItem) {
        val firestore = db ?: return
        val authUser = runCatching { Firebase.auth.currentUser }.getOrNull() ?: return
        if (authUser.uid != item.userId) return
        val payload = hashMapOf<String, Any>(
            "userId" to item.userId,
            "productId" to item.productId,
            "nurseryId" to item.nurseryId,
            "sellerUserId" to item.sellerUserId,
            "nurseryName" to item.nurseryName,
            "productName" to item.productName,
            "category" to item.category,
            "quantity" to item.quantity,
            "unitPrice" to item.unitPrice,
            "updatedAtMillis" to System.currentTimeMillis()
        )
        runCatching {
            firestore.collection("users").document(item.userId)
                .collection("nursery_cart").document(item.productId)
                .set(payload).await()
        }.onFailure {
            Log.w(TAG, "Cart cloud mirror skipped: ${it.message}")
        }
    }

    // -------------------------------------------------------------
    // Product Management (CRUD & Stock Operations)
    // -------------------------------------------------------------

    suspend fun addProduct(
        product: NurseryProduct,
        sellerUserId: String,
        lang: AppLanguage = AppLanguage.BENGALI,
        isApprovedPartner: Boolean = true
    ): Result<String> {
        return try {
            if (!isApprovedPartner) {
                val msg = when (lang) {
                    AppLanguage.BENGALI -> "শুধুমাত্র অনুমোদিত নার্সারি পার্টনাররাই বাণিজ্যিক গাছের তালিকা প্রকাশ করতে পারবেন"
                    AppLanguage.HINDI -> "केवल स्वीकृत नर्सरी पार्टनर ही व्यावसायिक पौधों की लिस्टिंग प्रकाशित कर सकते हैं"
                    AppLanguage.ENGLISH -> "Only approved nursery partners can publish commercial plant listings"
                }
                return Result.failure(SecurityException(msg))
            }
            if (sellerUserId.isBlank()) return Result.failure(SecurityException("Seller account required"))
            if (product.productName.isBlank()) return Result.failure(IllegalArgumentException("Product name is required"))
            if (product.regularPrice <= 0.0) return Result.failure(IllegalArgumentException("Please enter a valid regular price"))
            if (product.discountPrice != null && (product.discountPrice <= 0.0 || product.discountPrice > product.regularPrice)) {
                return Result.failure(IllegalArgumentException("Discount price must be between 0 and regular price"))
            }

            val finalId = if (product.id.isNotBlank()) product.id else "prod_${System.currentTimeMillis()}"
            val finalProduct = product.copy(
                id = finalId,
                sellerUserId = sellerUserId,
                isApproved = true,
                status = if (product.availableStock > 0) "ACTIVE" else "OUT_OF_STOCK",
                createdAtMillis = System.currentTimeMillis(),
                updatedAtMillis = System.currentTimeMillis()
            )

            val previousList = _productsFlow.value
            val currentList = previousList.toMutableList()
            currentList.add(0, finalProduct)
            _productsFlow.value = currentList
            saveProductsToDisk(currentList)

            val syncRes = syncProductToFirestore(finalProduct)
            if (syncRes.isFailure) {
                _productsFlow.value = previousList
                saveProductsToDisk(previousList)
                return Result.failure(syncRes.exceptionOrNull() ?: IllegalStateException("Cloud sync failed"))
            }
            Result.success(finalId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateProduct(product: NurseryProduct, sellerUserId: String, lang: AppLanguage = AppLanguage.BENGALI): Result<Unit> {
        return try {
            val previousList = _productsFlow.value
            val currentList = previousList.toMutableList()
            val index = currentList.indexOfFirst { it.id == product.id }
            if (index < 0) return Result.failure(NoSuchElementException("Product not found"))

            val existing = currentList[index]
            if (existing.sellerUserId != sellerUserId && !isCurrentFirebaseAdmin()) {
                return Result.failure(SecurityException("Not authorized to edit another nursery's product"))
            }
            val updated = product.copy(
                sellerUserId = existing.sellerUserId,
                nurseryId = existing.nurseryId,
                nurseryName = existing.nurseryName,
                status = if (product.availableStock > 0) "ACTIVE" else "OUT_OF_STOCK",
                updatedAtMillis = System.currentTimeMillis()
            )
            currentList[index] = updated
            _productsFlow.value = currentList
            saveProductsToDisk(currentList)

            val syncRes = syncProductToFirestore(updated)
            if (syncRes.isFailure) {
                _productsFlow.value = previousList
                saveProductsToDisk(previousList)
                return Result.failure(syncRes.exceptionOrNull() ?: IllegalStateException("Cloud sync failed"))
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteProduct(productId: String, sellerUserId: String, lang: AppLanguage = AppLanguage.BENGALI): Result<Unit> {
        return try {
            val previousList = _productsFlow.value
            val currentList = previousList.toMutableList()
            val index = currentList.indexOfFirst { it.id == productId }
            if (index < 0) return Result.failure(NoSuchElementException("Product not found"))

            val existing = currentList[index]
            if (existing.sellerUserId != sellerUserId && !isCurrentFirebaseAdmin()) {
                return Result.failure(SecurityException("Permission denied"))
            }
            currentList.removeAt(index)
            _productsFlow.value = currentList
            saveProductsToDisk(currentList)

            val firestore = db
            val authUser = runCatching { Firebase.auth.currentUser }.getOrNull()
            if (firestore != null && authUser != null) {
                firestore.collection("nursery_products").document(productId).delete().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updatePriceAndStock(
        productId: String,
        sellerUserId: String,
        regularPrice: Double,
        discountPrice: Double?,
        newStock: Int
    ): Result<Unit> {
        return try {
            if (regularPrice <= 0.0 || newStock < 0) {
                return Result.failure(IllegalArgumentException("Price must be > 0 and stock cannot be negative"))
            }
            if (discountPrice != null && (discountPrice <= 0.0 || discountPrice > regularPrice)) {
                return Result.failure(IllegalArgumentException("Discount price must be > 0 and <= regular price"))
            }
            val previousList = _productsFlow.value
            val currentList = previousList.toMutableList()
            val index = currentList.indexOfFirst { it.id == productId }
            if (index < 0) return Result.failure(NoSuchElementException("Product not found"))
            val existing = currentList[index]
            if (existing.sellerUserId != sellerUserId && !isCurrentFirebaseAdmin()) {
                return Result.failure(SecurityException("Not authorized to update another nursery's stock"))
            }
            val updated = existing.copy(
                regularPrice = regularPrice,
                discountPrice = discountPrice,
                availableStock = newStock,
                status = if (newStock > 0) "ACTIVE" else "OUT_OF_STOCK",
                updatedAtMillis = System.currentTimeMillis()
            )
            currentList[index] = updated
            _productsFlow.value = currentList
            saveProductsToDisk(currentList)

            val syncRes = syncProductToFirestore(updated)
            if (syncRes.isFailure) {
                _productsFlow.value = previousList
                saveProductsToDisk(previousList)
                return Result.failure(syncRes.exceptionOrNull() ?: IllegalStateException("Cloud sync failed"))
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun toggleStockStatus(productId: String, sellerUserId: String, isOutOfStock: Boolean): Result<Unit> {
        return try {
            val previousList = _productsFlow.value
            val currentList = previousList.toMutableList()
            val index = currentList.indexOfFirst { it.id == productId }
            if (index < 0) return Result.failure(NoSuchElementException("Product not found"))
            val existing = currentList[index]
            if (existing.sellerUserId != sellerUserId && !isCurrentFirebaseAdmin()) {
                return Result.failure(SecurityException("Not authorized to change another nursery's product status"))
            }
            val updated = existing.copy(
                status = if (isOutOfStock) "OUT_OF_STOCK" else "ACTIVE",
                updatedAtMillis = System.currentTimeMillis()
            )
            currentList[index] = updated
            _productsFlow.value = currentList
            saveProductsToDisk(currentList)

            val syncRes = syncProductToFirestore(updated)
            if (syncRes.isFailure) {
                _productsFlow.value = previousList
                saveProductsToDisk(previousList)
                return Result.failure(syncRes.exceptionOrNull() ?: IllegalStateException("Cloud sync failed"))
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // -------------------------------------------------------------
    // Atomic Cart Checkout, Stock Reservation & Private OTP Generation
    // -------------------------------------------------------------

    suspend fun placeCustomerOrderFromCart(
        customerId: String,
        customerName: String,
        customerPhone: String,
        deliveryAddress: String,
        fulfillmentMode: FulfillmentMode,
        cartItemsForNursery: List<NurseryCartItem>,
        deliveryCharge: Double,
        notes: String = "",
        lang: AppLanguage = AppLanguage.BENGALI,
        customerLat: Double? = null,
        customerLon: Double? = null,
        nurseryLat: Double? = null,
        nurseryLon: Double? = null
    ): Result<Pair<NurseryOrder, String>> {
        if (cartItemsForNursery.isEmpty()) {
            return Result.failure(IllegalArgumentException("Cart is empty"))
        }
        val distinctNurseries = cartItemsForNursery.map { it.nurseryId }.distinct()
        if (distinctNurseries.size > 1) {
            return Result.failure(IllegalArgumentException("Checkout items must belong to one nursery per order"))
        }
        if (customerPhone.trim().length < 6) {
            return Result.failure(IllegalArgumentException("Valid contact phone number is required"))
        }
        val cleanAddress = if (fulfillmentMode == FulfillmentMode.SELF_PICKUP) {
            deliveryAddress.trim().ifBlank { "Self-Pickup at Nursery" }
        } else {
            deliveryAddress.trim().also {
                if (it.length < 3) return Result.failure(IllegalArgumentException("Delivery address is required"))
            }
        }
        val first = cartItemsForNursery.first()
        val effectiveFee = if (fulfillmentMode == FulfillmentMode.HOME_DELIVERY) deliveryCharge.coerceAtLeast(0.0) else 0.0
        val orderItems = cartItemsForNursery.map {
            NurseryOrderItem(
                productId = it.productId,
                productName = it.productName,
                category = it.category,
                quantity = it.quantity,
                unitPrice = it.unitPrice,
                totalPrice = it.lineSubtotal
            )
        }
        val subtotal = orderItems.sumOf { it.totalPrice }
        val orderId = OrderOtpUtil.generateOrderId()
        val orderNumber = OrderOtpUtil.generateOrderNumber()
        val otpCode = OrderOtpUtil.generateSixDigitOtp()
        val otpHash = OrderOtpUtil.hashOtp(orderId, otpCode)
        val now = System.currentTimeMillis()

        val newOrder = NurseryOrder(
            id = orderId,
            orderNumber = orderNumber,
            nurseryId = first.nurseryId,
            nurseryName = first.nurseryName,
            sellerUserId = first.sellerUserId,
            customerId = customerId,
            customerName = customerName.ifBlank { "Customer" },
            customerPhone = customerPhone.trim(),
            deliveryAddress = cleanAddress,
            fulfillmentMode = fulfillmentMode.code,
            items = orderItems,
            subtotalAmount = subtotal,
            deliveryCharge = effectiveFee,
            totalAmount = subtotal + effectiveFee,
            status = NurseryOrderStatus.ORDER_PLACED.code,
            paymentMethod = "CASH_ON_DELIVERY",
            paymentStatus = PaymentStatus.COD_PENDING.code,
            deliveryOtpHash = otpHash,
            customerLatitude = customerLat,
            customerLongitude = customerLon,
            nurseryLatitude = nurseryLat,
            nurseryLongitude = nurseryLon,
            orderDateMillis = now,
            updatedDateMillis = now,
            notes = notes.trim()
        )

        val placeRes = placeCustomerOrderInternal(newOrder, otpCode, lang)
        if (placeRes.isSuccess) {
            saveLocalCustomerOtp(orderId, otpCode)
            runCatching {
                cartDao.clearNurseryFromCart(customerId, first.nurseryId)
                val firestore = db
                val authUser = runCatching { Firebase.auth.currentUser }.getOrNull()
                if (firestore != null && authUser != null && authUser.uid == customerId) {
                    cartItemsForNursery.forEach { ci ->
                        firestore.collection("users").document(customerId)
                            .collection("nursery_cart").document(ci.productId)
                            .delete().await()
                    }
                }
            }
            return Result.success(placeRes.getOrThrow() to otpCode)
        }
        return Result.failure(placeRes.exceptionOrNull() ?: IllegalStateException("Order placement failed"))
    }

    suspend fun placeCustomerOrder(order: NurseryOrder, lang: AppLanguage = AppLanguage.BENGALI): Result<NurseryOrder> {
        val orderId = if (order.id.isNotBlank()) order.id else OrderOtpUtil.generateOrderId()
        val otpCode = OrderOtpUtil.generateSixDigitOtp()
        val otpHash = order.deliveryOtpHash.ifBlank { OrderOtpUtil.hashOtp(orderId, otpCode) }
        val subtotal = if (order.subtotalAmount > 0.0) order.subtotalAmount else order.items.sumOf { it.totalPrice }.ifZero(order.totalAmount)
        val fee = order.deliveryCharge.coerceAtLeast(0.0)
        val normalized = order.copy(
            id = orderId,
            subtotalAmount = subtotal,
            deliveryCharge = fee,
            totalAmount = if (order.totalAmount > 0.0) order.totalAmount else (subtotal + fee),
            status = NurseryOrderStatus.ORDER_PLACED.code,
            paymentMethod = "CASH_ON_DELIVERY",
            paymentStatus = PaymentStatus.COD_PENDING.code,
            deliveryOtpHash = otpHash
        )
        val res = placeCustomerOrderInternal(normalized, otpCode, lang)
        if (res.isSuccess) saveLocalCustomerOtp(orderId, otpCode)
        return res
    }

    private fun Double.ifZero(fallback: Double): Double = if (this > 0.0) this else fallback

    private suspend fun placeCustomerOrderInternal(
        order: NurseryOrder,
        otpCode: String,
        lang: AppLanguage
    ): Result<NurseryOrder> {
        val firestore = db
        val authUser = runCatching { Firebase.auth.currentUser }.getOrNull()

        // Cloud atomic Firestore transaction when signed in
        if (firestore != null && authUser != null) {
            return try {
                val now = System.currentTimeMillis()
                val committedProducts = mutableListOf<Pair<String, Int>>()
                val orderPayload = NurseryRepositorySupport.orderToFirestoreMap(order, authUser.uid)
                val otpPayload = hashMapOf<String, Any>(
                    "customerId" to authUser.uid,
                    "otpCode" to otpCode,
                    "otpHash" to order.deliveryOtpHash,
                    "createdAt" to FieldValue.serverTimestamp()
                )
                val notifId = "${order.id}_ORDER_PLACED_${order.sellerUserId}"
                val (notifTitle, notifBody) = notifManager.buildStatusTitleAndBody(
                    orderNumber = order.orderNumber,
                    status = NurseryOrderStatus.ORDER_PLACED,
                    lang = lang
                )

                firestore.runTransaction { tx ->
                    val snapshots = order.items.map { item ->
                        val ref = firestore.collection("nursery_products").document(item.productId)
                        item to tx.get(ref)
                    }
                    committedProducts.clear()
                    for ((item, snap) in snapshots) {
                        val currentStock = (snap.get("availableStock") as? Number)?.toInt() ?: 0
                        val reserved = (snap.get("reservedStock") as? Number)?.toInt() ?: 0
                        val status = snap.getString("status") ?: "OUT_OF_STOCK"
                        val free = (currentStock - reserved).coerceAtLeast(0)
                        if (!snap.exists() || status != "ACTIVE" || free < item.quantity) {
                            throw IllegalStateException("Insufficient live stock for ${item.productName} (available: $free)")
                        }
                        val nextStock = (currentStock - item.quantity).coerceAtLeast(0)
                        val nextStatus = if (nextStock == 0) "OUT_OF_STOCK" else "ACTIVE"
                        tx.update(
                            snap.reference,
                            mapOf(
                                "availableStock" to nextStock,
                                "reservedStock" to reserved,
                                "status" to nextStatus,
                                "lastOrderId" to order.id,
                                "updatedAtMillis" to now,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                        committedProducts += item.productId to nextStock
                    }

                    val orderRef = firestore.collection("nursery_orders").document(order.id)
                    tx.set(orderRef, orderPayload)
                    tx.set(orderRef.collection("verification").document("otp"), otpPayload)
                    if (order.sellerUserId.isNotBlank()) {
                        tx.set(
                            firestore.collection("nursery_order_notifications").document(notifId),
                            hashMapOf<String, Any>(
                                "orderId" to order.id,
                                "recipientUserId" to order.sellerUserId,
                                "eventType" to "ORDER_PLACED",
                                "title" to notifTitle,
                                "body" to notifBody,
                                "isRead" to false,
                                "createdAtMillis" to now,
                                "createdAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                    null
                }.await()

                updateLocalStateAfterOrderCreate(order, committedProducts.toMap(), now)
                Result.success(order.copy(updatedDateMillis = now))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Cloud atomic order placement failed: ${e.message}")
                Result.failure(e)
            }
        }

        // Offline / JVM Robolectric local atomic path (only when Firebase auth session is absent)
        val previousProducts = _productsFlow.value
        val previousOrders = _ordersFlow.value
        val now = System.currentTimeMillis()
        val finalOrder: NurseryOrder = synchronized(this) {
            val productsList = previousProducts.toMutableList()
            for (item in order.items) {
                val pIndex = productsList.indexOfFirst { it.id == item.productId }
                if (pIndex < 0) return Result.failure(IllegalArgumentException("Product '${item.productName}' not found"))
                val prod = productsList[pIndex]
                if (prod.freeStock < item.quantity) {
                    val dispName = prod.getDisplayName(lang)
                    val msg = when (lang) {
                        AppLanguage.BENGALI -> "দুঃখিত, '$dispName'-এর পর্যাপ্ত স্টক নেই। উপলব্ধ: ${prod.freeStock}"
                        AppLanguage.HINDI -> "क्षमा करें, '$dispName' का पर्याप्त स्टॉक नहीं है। उपलब्ध: ${prod.freeStock}"
                        AppLanguage.ENGLISH -> "Sorry, insufficient stock for '$dispName'. Available: ${prod.freeStock}"
                    }
                    return Result.failure(IllegalStateException(msg))
                }
            }
            for (item in order.items) {
                val pIndex = productsList.indexOfFirst { it.id == item.productId }
                if (pIndex >= 0) {
                    val prod = productsList[pIndex]
                    val newAvailable = (prod.availableStock - item.quantity).coerceAtLeast(0)
                    productsList[pIndex] = prod.copy(
                        availableStock = newAvailable,
                        status = if (newAvailable == 0) "OUT_OF_STOCK" else "ACTIVE",
                        lastOrderId = order.id,
                        updatedAtMillis = now
                    )
                }
            }
            _productsFlow.value = productsList
            saveProductsToDisk(productsList)

            val committed = order.copy(orderDateMillis = now, updatedDateMillis = now)
            val ordersList = previousOrders.toMutableList()
            ordersList.add(0, committed)
            _ordersFlow.value = ordersList
            saveOrdersToDisk(ordersList)
            committed
        }
        return Result.success(finalOrder)
    }

    private fun updateLocalStateAfterOrderCreate(
        order: NurseryOrder,
        stockMap: Map<String, Int>,
        now: Long
    ) {
        val nextProducts = _productsFlow.value.map { p ->
            val updatedStock = stockMap[p.id]
            if (updatedStock != null) {
                p.copy(
                    availableStock = updatedStock,
                    status = if (updatedStock == 0) "OUT_OF_STOCK" else "ACTIVE",
                    lastOrderId = order.id,
                    updatedAtMillis = now
                )
            } else p
        }
        _productsFlow.value = nextProducts
        saveProductsToDisk(nextProducts)

        val nextOrders = (_ordersFlow.value.filterNot { it.id == order.id } + order.copy(updatedDateMillis = now))
            .sortedByDescending { it.updatedDateMillis }
        _ordersFlow.value = nextOrders
        saveOrdersToDisk(nextOrders)
    }

    // -------------------------------------------------------------
    // Order State Transitions (Seller, Customer, Delivery)
    // -------------------------------------------------------------

    suspend fun acceptOrder(orderId: String, sellerUserId: String, lang: AppLanguage = AppLanguage.BENGALI): Result<Unit> =
        transitionSellerOrderStatus(
            orderId = orderId,
            sellerUserId = sellerUserId,
            allowedFrom = setOf(NurseryOrderStatus.ORDER_PLACED),
            targetStatus = NurseryOrderStatus.SELLER_ACCEPTED,
            lang = lang
        )

    suspend fun markOrderPacking(orderId: String, sellerUserId: String, lang: AppLanguage = AppLanguage.BENGALI): Result<Unit> =
        transitionSellerOrderStatus(
            orderId = orderId,
            sellerUserId = sellerUserId,
            allowedFrom = setOf(NurseryOrderStatus.SELLER_ACCEPTED),
            targetStatus = NurseryOrderStatus.PACKING,
            lang = lang
        )

    suspend fun markOrderReadyForDispatch(orderId: String, sellerUserId: String, lang: AppLanguage = AppLanguage.BENGALI): Result<Unit> =
        transitionSellerOrderStatus(
            orderId = orderId,
            sellerUserId = sellerUserId,
            allowedFrom = setOf(NurseryOrderStatus.PACKING),
            targetStatus = NurseryOrderStatus.READY_FOR_DISPATCH,
            lang = lang
        )

    suspend fun completeOrder(orderId: String, sellerUserId: String): Result<Unit> {
        return try {
            val ordersList = _ordersFlow.value.toMutableList()
            val index = ordersList.indexOfFirst { it.id == orderId }
            if (index < 0) return Result.failure(NoSuchElementException("Order not found"))
            val existing = ordersList[index]
            if (existing.sellerUserId != sellerUserId && !isCurrentFirebaseAdmin()) {
                return Result.failure(SecurityException("Not authorized to complete another seller's order"))
            }
            if (existing.normalizedStatus !in setOf(
                    NurseryOrderStatus.ORDER_PLACED,
                    NurseryOrderStatus.SELLER_ACCEPTED,
                    NurseryOrderStatus.PACKING,
                    NurseryOrderStatus.READY_FOR_DISPATCH,
                    NurseryOrderStatus.OUT_FOR_DELIVERY
                )
            ) {
                return Result.failure(IllegalStateException("Order cannot be completed from status ${existing.status}"))
            }
            val now = System.currentTimeMillis()
            val updated = existing.copy(
                status = NurseryOrderStatus.DELIVERED.code,
                paymentStatus = PaymentStatus.COLLECTED.code,
                deliveredAtMillis = now,
                updatedDateMillis = now
            )
            ordersList[index] = updated
            _ordersFlow.value = ordersList
            saveOrdersToDisk(ordersList)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun transitionSellerOrderStatus(
        orderId: String,
        sellerUserId: String,
        allowedFrom: Set<NurseryOrderStatus>,
        targetStatus: NurseryOrderStatus,
        lang: AppLanguage
    ): Result<Unit> {
        return try {
            val previousOrders = _ordersFlow.value
            val ordersList = previousOrders.toMutableList()
            val index = ordersList.indexOfFirst { it.id == orderId }
            if (index < 0) return Result.failure(NoSuchElementException("Order not found"))
            val existing = ordersList[index]
            if (existing.sellerUserId != sellerUserId && !isCurrentFirebaseAdmin()) {
                return Result.failure(SecurityException("Not authorized for another seller's order"))
            }
            if (existing.normalizedStatus !in allowedFrom) {
                return Result.failure(IllegalStateException("Cannot move order from ${existing.status} to ${targetStatus.code}"))
            }
            val now = System.currentTimeMillis()
            val updated = existing.copy(status = targetStatus.code, updatedDateMillis = now)
            ordersList[index] = updated
            _ordersFlow.value = ordersList
            saveOrdersToDisk(ordersList)

            val firestore = db
            val authUser = runCatching { Firebase.auth.currentUser }.getOrNull()
            if (firestore != null && authUser != null) {
                try {
                    firestore.collection("nursery_orders").document(orderId).update(
                        mapOf(
                            "status" to targetStatus.code,
                            "updatedDateMillis" to now,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    _ordersFlow.value = previousOrders
                    saveOrdersToDisk(previousOrders)
                    return Result.failure(e)
                }
            }
            val (t, b) = notifManager.buildStatusTitleAndBody(existing.orderNumber, targetStatus, lang)
            notifManager.publishOrderEventNotification(orderId, existing.customerId, targetStatus.code, t, b)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun assignDeliveryPartner(
        orderId: String,
        sellerUserId: String,
        partner: DeliveryPartnerProfile,
        lang: AppLanguage = AppLanguage.BENGALI
    ): Result<Unit> {
        return try {
            if (!partner.isApproved || partner.userId.isBlank()) {
                return Result.failure(IllegalArgumentException("Only approved delivery partners can be assigned"))
            }
            val previousOrders = _ordersFlow.value
            val ordersList = previousOrders.toMutableList()
            val index = ordersList.indexOfFirst { it.id == orderId }
            if (index < 0) return Result.failure(NoSuchElementException("Order not found"))
            val existing = ordersList[index]
            if (existing.sellerUserId != sellerUserId && !isCurrentFirebaseAdmin()) {
                return Result.failure(SecurityException("Not authorized"))
            }
            if (existing.normalizedStatus !in setOf(
                    NurseryOrderStatus.SELLER_ACCEPTED,
                    NurseryOrderStatus.PACKING,
                    NurseryOrderStatus.READY_FOR_DISPATCH
                )
            ) {
                return Result.failure(IllegalStateException("Accept order before assigning a delivery partner"))
            }
            val now = System.currentTimeMillis()
            val updated = existing.copy(
                deliveryPartnerId = partner.userId,
                deliveryPartnerName = partner.fullName,
                deliveryPartnerPhone = partner.phone,
                deliveryAssignmentStatus = DeliveryAssignmentStatus.ASSIGNED.code,
                updatedDateMillis = now
            )
            ordersList[index] = updated
            _ordersFlow.value = ordersList
            saveOrdersToDisk(ordersList)

            val firestore = db
            val authUser = runCatching { Firebase.auth.currentUser }.getOrNull()
            if (firestore != null && authUser != null) {
                try {
                    firestore.collection("nursery_orders").document(orderId).update(
                        mapOf(
                            "deliveryPartnerId" to partner.userId,
                            "deliveryPartnerName" to partner.fullName,
                            "deliveryPartnerPhone" to partner.phone,
                            "deliveryAssignmentStatus" to DeliveryAssignmentStatus.ASSIGNED.code,
                            "updatedDateMillis" to now,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    _ordersFlow.value = previousOrders
                    saveOrdersToDisk(previousOrders)
                    return Result.failure(e)
                }
            }
            val title = when (lang) {
                AppLanguage.BENGALI -> "নতুন ডেলিভারি অ্যাসাইনমেন্ট #${existing.orderNumber}"
                AppLanguage.HINDI -> "नया डिलीवरी असाइनमेंट #${existing.orderNumber}"
                AppLanguage.ENGLISH -> "Delivery Assigned #${existing.orderNumber}"
            }
            notifManager.publishOrderEventNotification(
                orderId = orderId,
                recipientUserId = partner.userId,
                eventType = "DELIVERY_ASSIGNED",
                title = title,
                body = "${existing.nurseryName} -> ${existing.deliveryAddress}"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun verifySelfPickupWithOtp(
        orderId: String,
        sellerUserId: String,
        enteredOtp: String,
        lang: AppLanguage = AppLanguage.BENGALI
    ): Result<Unit> {
        return try {
            val previousOrders = _ordersFlow.value
            val ordersList = previousOrders.toMutableList()
            val index = ordersList.indexOfFirst { it.id == orderId }
            if (index < 0) return Result.failure(NoSuchElementException("Order not found"))
            val existing = ordersList[index]
            if (existing.sellerUserId != sellerUserId && !isCurrentFirebaseAdmin()) {
                return Result.failure(SecurityException("Not authorized"))
            }
            if (existing.normalizedFulfillment != FulfillmentMode.SELF_PICKUP) {
                return Result.failure(IllegalStateException("Self-pickup verification applies only to SELF_PICKUP orders"))
            }
            if (existing.normalizedStatus != NurseryOrderStatus.READY_FOR_DISPATCH) {
                return Result.failure(IllegalStateException("Order must be READY_FOR_DISPATCH before handover"))
            }
            val cleanOtp = enteredOtp.trim()
            if (cleanOtp.length != 6) return Result.failure(IllegalArgumentException("Enter 6-digit handover OTP"))
            val computedHash = OrderOtpUtil.hashOtp(orderId, cleanOtp)
            if (existing.deliveryOtpHash.isNotBlank() && computedHash != existing.deliveryOtpHash) {
                return Result.failure(IllegalArgumentException("Incorrect 6-digit OTP"))
            }
            val now = System.currentTimeMillis()
            val updated = existing.copy(
                status = NurseryOrderStatus.DELIVERED.code,
                paymentStatus = PaymentStatus.COLLECTED.code,
                verifiedOtpHash = computedHash,
                deliveredAtMillis = now,
                updatedDateMillis = now
            )
            ordersList[index] = updated
            _ordersFlow.value = ordersList
            saveOrdersToDisk(ordersList)

            val firestore = db
            val authUser = runCatching { Firebase.auth.currentUser }.getOrNull()
            if (firestore != null && authUser != null) {
                try {
                    firestore.collection("nursery_orders").document(orderId).update(
                        mapOf(
                            "status" to NurseryOrderStatus.DELIVERED.code,
                            "paymentStatus" to PaymentStatus.COLLECTED.code,
                            "verifiedOtpHash" to computedHash,
                            "deliveredAtMillis" to now,
                            "updatedDateMillis" to now,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    _ordersFlow.value = previousOrders
                    saveOrdersToDisk(previousOrders)
                    return Result.failure(e)
                }
            }
            val (t, b) = notifManager.buildStatusTitleAndBody(existing.orderNumber, NurseryOrderStatus.DELIVERED, lang)
            notifManager.publishOrderEventNotification(orderId, existing.customerId, "DELIVERED", t, b)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun rejectOrderBySeller(
        orderId: String,
        sellerUserId: String,
        reason: String,
        lang: AppLanguage = AppLanguage.BENGALI
    ): Result<Unit> = cancelOrRejectWithAtomicStockRestore(
        orderId = orderId,
        targetStatus = NurseryOrderStatus.REJECTED_BY_SELLER,
        reason = reason.ifBlank { "Rejected by seller" },
        lang = lang,
        actorUserId = sellerUserId
    )

    suspend fun cancelOrderAndRestoreStock(
        orderId: String,
        reason: String = "",
        lang: AppLanguage = AppLanguage.BENGALI,
        actorUserId: String = ""
    ): Result<Unit> = cancelOrRejectWithAtomicStockRestore(
        orderId = orderId,
        targetStatus = NurseryOrderStatus.CANCELLED_BY_CUSTOMER,
        reason = reason.ifBlank { "Cancelled by user" },
        lang = lang,
        actorUserId = actorUserId
    )

    private suspend fun cancelOrRejectWithAtomicStockRestore(
        orderId: String,
        targetStatus: NurseryOrderStatus,
        reason: String,
        lang: AppLanguage,
        actorUserId: String
    ): Result<Unit> {
        val previousProducts = _productsFlow.value
        val previousOrders = _ordersFlow.value
        val targetOrder = previousOrders.firstOrNull { it.id == orderId }
            ?: return Result.failure(NoSuchElementException("Order not found"))

        if (actorUserId.isNotBlank() &&
            targetOrder.sellerUserId != actorUserId &&
            targetOrder.customerId != actorUserId &&
            !isCurrentFirebaseAdmin()
        ) {
            return Result.failure(SecurityException("Not authorized to cancel this order"))
        }
        val currentStatus = targetOrder.normalizedStatus
        if (currentStatus == NurseryOrderStatus.DELIVERED || currentStatus == NurseryOrderStatus.FAILED_DELIVERY || currentStatus == NurseryOrderStatus.DISPUTED) {
            return Result.failure(IllegalStateException("Completed or terminal orders cannot be cancelled"))
        }
        if (currentStatus == NurseryOrderStatus.CANCELLED_BY_CUSTOMER || currentStatus == NurseryOrderStatus.REJECTED_BY_SELLER) {
            return Result.success(Unit)
        }
        if (!currentStatus.canCustomerCancel && !isCurrentFirebaseAdmin()) {
            return Result.failure(IllegalStateException("Order is already picked up or in transit"))
        }

        val now = System.currentTimeMillis()
        val firestore = db
        val authUser = runCatching { Firebase.auth.currentUser }.getOrNull()

        if (firestore != null && authUser != null) {
            return try {
                val restoredStockMap = mutableMapOf<String, Int>()
                firestore.runTransaction { tx ->
                    val orderRef = firestore.collection("nursery_orders").document(orderId)
                    val orderSnap = tx.get(orderRef)
                    val prodSnaps = targetOrder.items.map { item ->
                        item to tx.get(firestore.collection("nursery_products").document(item.productId))
                    }
                    if (!orderSnap.exists()) throw NoSuchElementException("Order not found in cloud")

                    tx.update(
                        orderRef,
                        mapOf(
                            "status" to targetStatus.code,
                            "cancellationReason" to reason.take(400),
                            "updatedDateMillis" to now,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    restoredStockMap.clear()
                    for ((item, pSnap) in prodSnaps) {
                        if (pSnap.exists()) {
                            val curr = (pSnap.get("availableStock") as? Number)?.toInt() ?: 0
                            val reserved = (pSnap.get("reservedStock") as? Number)?.toInt() ?: 0
                            val restored = curr + item.quantity
                            tx.update(
                                pSnap.reference,
                                mapOf(
                                    "availableStock" to restored,
                                    "reservedStock" to reserved,
                                    "status" to if (restored > 0) "ACTIVE" else "OUT_OF_STOCK",
                                    "lastOrderId" to orderId,
                                    "updatedAtMillis" to now,
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            )
                            restoredStockMap[item.productId] = restored
                        }
                    }
                    null
                }.await()

                applyLocalCancelRestore(targetOrder, targetStatus, reason, restoredStockMap, now)
                notifyCancelParties(targetOrder, targetStatus, lang)
                Result.success(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Cloud cancel/restore failed: ${e.message}")
                Result.failure(e)
            }
        }

        // Local/Robolectric atomic fallback
        synchronized(this) {
            val stockMap = mutableMapOf<String, Int>()
            for (item in targetOrder.items) {
                val prod = previousProducts.firstOrNull { it.id == item.productId }
                if (prod != null) stockMap[prod.id] = prod.availableStock + item.quantity
            }
            applyLocalCancelRestore(targetOrder, targetStatus, reason, stockMap, now)
        }
        return Result.success(Unit)
    }

    private fun applyLocalCancelRestore(
        targetOrder: NurseryOrder,
        targetStatus: NurseryOrderStatus,
        reason: String,
        restoredStockMap: Map<String, Int>,
        now: Long
    ) {
        val nextProducts = _productsFlow.value.map { p ->
            val nextStock = restoredStockMap[p.id]
            if (nextStock != null) {
                p.copy(
                    availableStock = nextStock,
                    status = if (nextStock > 0) "ACTIVE" else "OUT_OF_STOCK",
                    lastOrderId = targetOrder.id,
                    updatedAtMillis = now
                )
            } else p
        }
        _productsFlow.value = nextProducts
        saveProductsToDisk(nextProducts)

        val nextOrders = _ordersFlow.value.map { ord ->
            if (ord.id == targetOrder.id) {
                ord.copy(
                    status = targetStatus.code,
                    paymentStatus = PaymentStatus.NOT_APPLICABLE.code,
                    cancellationReason = reason,
                    notes = if (reason.isNotBlank()) reason else ord.notes,
                    updatedDateMillis = now
                )
            } else ord
        }
        _ordersFlow.value = nextOrders
        saveOrdersToDisk(nextOrders)
    }

    private suspend fun notifyCancelParties(order: NurseryOrder, targetStatus: NurseryOrderStatus, lang: AppLanguage) {
        val (t, b) = notifManager.buildStatusTitleAndBody(order.orderNumber, targetStatus, lang)
        val recipient = if (targetStatus == NurseryOrderStatus.REJECTED_BY_SELLER) order.customerId else order.sellerUserId
        notifManager.publishOrderEventNotification(order.id, recipient, targetStatus.code, t, b)
    }

    suspend fun fileOrderDispute(
        orderId: String,
        customerId: String,
        reason: String,
        lang: AppLanguage = AppLanguage.BENGALI
    ): Result<Unit> {
        return try {
            val cleanReason = reason.trim()
            if (cleanReason.length < 3) return Result.failure(IllegalArgumentException("Please describe the issue"))
            val previousOrders = _ordersFlow.value
            val target = previousOrders.firstOrNull { it.id == orderId }
                ?: return Result.failure(NoSuchElementException("Order not found"))
            if (target.customerId != customerId && !isCurrentFirebaseAdmin()) {
                return Result.failure(SecurityException("Only order customer can file a dispute"))
            }
            if (target.normalizedStatus !in setOf(NurseryOrderStatus.DELIVERED, NurseryOrderStatus.FAILED_DELIVERY)) {
                return Result.failure(IllegalStateException("Disputes can only be filed after delivery attempt or completion"))
            }
            val now = System.currentTimeMillis()
            val updated = target.copy(status = NurseryOrderStatus.DISPUTED.code, disputeReason = cleanReason, updatedDateMillis = now)
            val next = previousOrders.map { if (it.id == orderId) updated else it }
            _ordersFlow.value = next
            saveOrdersToDisk(next)

            val firestore = db
            val authUser = runCatching { Firebase.auth.currentUser }.getOrNull()
            if (firestore != null && authUser != null) {
                firestore.collection("nursery_orders").document(orderId).update(
                    mapOf(
                        "status" to NurseryOrderStatus.DISPUTED.code,
                        "disputeReason" to cleanReason,
                        "updatedDateMillis" to now,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            val (t, b) = notifManager.buildStatusTitleAndBody(target.orderNumber, NurseryOrderStatus.DISPUTED, lang)
            notifManager.publishOrderEventNotification(orderId, target.sellerUserId, "DISPUTED", t, b)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun adminResolveDispute(
        orderId: String,
        resolvedAsDelivered: Boolean,
        resolutionNote: String,
        lang: AppLanguage = AppLanguage.BENGALI
    ): Result<Unit> {
        return try {
            if (!UserSessionManager.isAdmin(context) && !isCurrentFirebaseAdmin()) {
                return Result.failure(SecurityException("Admin authorization required"))
            }
            val cleanNote = resolutionNote.trim()
            if (cleanNote.length < 3) {
                return Result.failure(IllegalArgumentException("Please enter resolution note"))
            }
            val prevOrders = _ordersFlow.value
            val target = prevOrders.firstOrNull { it.id == orderId }
                ?: return Result.failure(NoSuchElementException("Order not found"))

            if (!resolvedAsDelivered) {
                return cancelOrRejectWithAtomicStockRestore(
                    orderId = orderId,
                    targetStatus = NurseryOrderStatus.CANCELLED_BY_CUSTOMER,
                    reason = "Admin Dispute Resolution: $cleanNote",
                    lang = lang,
                    actorUserId = target.sellerUserId
                )
            }

            val now = System.currentTimeMillis()
            val updated = target.copy(
                status = NurseryOrderStatus.DELIVERED.code,
                disputeReason = "${target.disputeReason.ifBlank { "Dispute" }} [Admin: $cleanNote]",
                updatedDateMillis = now
            )
            val next = prevOrders.map { if (it.id == orderId) updated else it }
            _ordersFlow.value = next
            saveOrdersToDisk(next)

            val firestore = db
            val authUser = runCatching { Firebase.auth.currentUser }.getOrNull()
            if (firestore != null && authUser != null) {
                firestore.collection("nursery_orders").document(orderId).update(
                    mapOf(
                        "status" to NurseryOrderStatus.DELIVERED.code,
                        "disputeReason" to updated.disputeReason,
                        "updatedDateMillis" to now,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            val (t, b) = notifManager.buildStatusTitleAndBody(target.orderNumber, NurseryOrderStatus.DELIVERED, lang)
            notifManager.publishOrderEventNotification(orderId, target.customerId, "ADMIN_RESOLVED", t, cleanNote)
            notifManager.publishOrderEventNotification(orderId, target.sellerUserId, "ADMIN_RESOLVED_SELLER", t, cleanNote)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // -------------------------------------------------------------
    // Private Customer OTP Retrieval (Customer-only)
    // -------------------------------------------------------------

    fun getLocalCustomerOtp(orderId: String): String? =
        otpPrefs.getString("otp_$orderId", null)?.takeIf { it.length == 6 }

    private fun saveLocalCustomerOtp(orderId: String, otpCode: String) {
        otpPrefs.edit().putString("otp_$orderId", otpCode).apply()
    }

    suspend fun fetchCustomerOtp(orderId: String, customerId: String): Result<String> {
        val local = getLocalCustomerOtp(orderId)
        val firestore = db
        val authUser = runCatching { Firebase.auth.currentUser }.getOrNull()
        if (firestore == null || authUser == null) {
            return if (local != null) Result.success(local)
            else Result.failure(NoSuchElementException("OTP not found locally"))
        }
        return try {
            val snap = firestore.collection("nursery_orders").document(orderId)
                .collection("verification").document("otp")
                .get().await()
            val ownerId = snap.getString("customerId").orEmpty()
            val code = snap.getString("otpCode").orEmpty()
            if (ownerId.isNotBlank() && ownerId != customerId && !isCurrentFirebaseAdmin()) {
                return Result.failure(SecurityException("Only the customer may read this delivery OTP"))
            }
            if (code.length == 6) {
                saveLocalCustomerOtp(orderId, code)
                Result.success(code)
            } else if (local != null) {
                Result.success(local)
            } else {
                Result.failure(NoSuchElementException("Delivery OTP unavailable"))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (local != null) Result.success(local) else Result.failure(e)
        }
    }

    // -------------------------------------------------------------
    // Firestore Bidirectional Sync
    // -------------------------------------------------------------

    suspend fun pullFromFirestore(sellerUserId: String = "", isAdmin: Boolean = false): Result<Int> {
        val firestore = db ?: return Result.failure(IllegalStateException("Firestore unavailable"))
        val authUser = runCatching { Firebase.auth.currentUser }.getOrNull()
            ?: return Result.failure(IllegalStateException("Google Sign-In required for cloud sync"))
        return try {
            var syncedCount = 0

            val productDocs = mutableMapOf<String, DocumentSnapshot>()
            firestore.collection("nursery_products")
                .whereEqualTo("isApproved", true)
                .get().await()
                .documents.forEach { productDocs[it.id] = it }

            val targetSellerId = sellerUserId.trim().ifBlank { authUser.uid }
            if (targetSellerId.isNotBlank()) {
                runCatching {
                    firestore.collection("nursery_products")
                        .whereEqualTo("sellerUserId", targetSellerId)
                        .get().await()
                        .documents.forEach { productDocs[it.id] = it }
                }
            }
            if (productDocs.isNotEmpty()) {
                val mergedProducts = _productsFlow.value.associateBy { it.id }.toMutableMap()
                productDocs.values.forEach { doc ->
                    NurseryRepositorySupport.docToProduct(doc)?.let { prod ->
                        mergedProducts[prod.id] = prod
                        syncedCount++
                    }
                }
                val finalProducts = mergedProducts.values.sortedByDescending { it.updatedAtMillis }
                _productsFlow.value = finalProducts
                saveProductsToDisk(finalProducts)
            }

            val orderDocs = mutableMapOf<String, DocumentSnapshot>()
            if (isAdmin && isCurrentFirebaseAdmin()) {
                firestore.collection("nursery_orders").get().await().documents.forEach { orderDocs[it.id] = it }
            } else {
                if (targetSellerId.isNotBlank()) {
                    runCatching {
                        firestore.collection("nursery_orders")
                            .whereEqualTo("sellerUserId", targetSellerId)
                            .get().await()
                            .documents.forEach { orderDocs[it.id] = it }
                    }
                }
                runCatching {
                    firestore.collection("nursery_orders")
                        .whereEqualTo("customerId", authUser.uid)
                        .get().await()
                        .documents.forEach { orderDocs[it.id] = it }
                }
            }

            if (orderDocs.isNotEmpty()) {
                val mergedOrders = _ordersFlow.value.associateBy { it.id }.toMutableMap()
                orderDocs.values.forEach { doc ->
                    NurseryRepositorySupport.docToOrder(doc)?.let { ord ->
                        mergedOrders[ord.id] = ord
                        syncedCount++
                    }
                }
                val finalOrders = mergedOrders.values.sortedByDescending { it.updatedDateMillis }
                _ordersFlow.value = finalOrders
                saveOrdersToDisk(finalOrders)
            }

            Result.success(syncedCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Firestore pullFromFirestore failed: ${e.message}")
            Result.failure(e)
        }
    }

    internal suspend fun updateOrderFromDeliveryAction(updated: NurseryOrder) {
        val next = (_ordersFlow.value.filterNot { it.id == updated.id } + updated)
            .sortedByDescending { it.updatedDateMillis }
        _ordersFlow.value = next
        saveOrdersToDisk(next)
    }

    private suspend fun syncProductToFirestore(p: NurseryProduct): Result<Unit> {
        val firestore = db ?: return Result.success(Unit)
        val authUser = runCatching { Firebase.auth.currentUser }.getOrNull()
            ?: return Result.success(Unit)
        return try {
            val payload = NurseryRepositorySupport.productToFirestoreMap(p, authUser.uid)
            payload["updatedAt"] = FieldValue.serverTimestamp()
            firestore.collection("nursery_products").document(p.id).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Firestore sync product error: ${e.message}")
            Result.failure(e)
        }
    }

    private fun saveProductsToDisk(list: List<NurseryProduct>) {
        val array = JSONArray()
        list.forEach { array.put(NurseryRepositorySupport.productToJson(it)) }
        prefs.edit().putString("cached_products", array.toString()).apply()
    }

    private fun saveOrdersToDisk(list: List<NurseryOrder>) {
        val array = JSONArray()
        list.forEach { array.put(NurseryRepositorySupport.orderToJson(it)) }
        prefs.edit().putString("cached_orders", array.toString()).apply()
    }
}
