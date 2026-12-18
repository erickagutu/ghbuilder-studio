package com.example.data

import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.model.AppNotification
import com.example.model.CartItem
import com.example.model.CatalogProduct
import com.example.model.CourierShipment
import com.example.model.FoodOrder
import com.example.model.GroceryOrder
import com.example.model.Merchant
import com.example.model.ParcelOrder
import com.example.model.PaymentRecord
import com.example.model.PricingRule
import com.example.model.Promotion
import com.example.model.RideRequest
import com.example.model.ShoppingRequest
import com.example.model.SupportTicket
import com.example.model.UserAccount
import com.example.model.Wallet
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class TembezaCustomerRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Please sign in with Google first.")

    private fun isBootstrappedAdminEmail(): Boolean =
        auth.currentUser?.email == "agootooz@gmail.com" && auth.currentUser?.isEmailVerified == true

    suspend fun ensureUserProfileAndWallet(): Result<UserAccount> =
        try {
            val user = auth.currentUser ?: error("User not authenticated")
            val uid = user.uid
            val userRef = db.collection("users").document(uid)
            val snap = userRef.get().await()
            val isAdminUser = isBootstrappedAdminEmail()
            val displayName = user.displayName?.takeIf { it.isNotBlank() } ?: "Tembeza Member"

            if (!snap.exists()) {
                val initialRoles = if (isAdminUser) {
                    listOf("customer", "rider", "driver", "merchant", "shopper", "business", "admin")
                } else {
                    listOf("customer")
                }
                val payload = mapOf(
                    "userId" to uid,
                    "fullName" to displayName.take(80),
                    "email" to (user.email ?: "").take(120),
                    "phoneNumber" to (user.phoneNumber ?: "").take(24),
                    "preferredLanguage" to "en",
                    "activeRole" to "customer",
                    "approvedRoles" to initialRoles,
                    "requestedRoles" to emptyList<String>(),
                    "accountStatus" to "active",
                    "city" to "Nairobi",
                    "consentAccepted" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                userRef.set(payload).await()
            }

            val walletRef = db.collection("wallets").document(uid)
            if (!walletRef.get().await().exists()) {
                walletRef.set(
                    mapOf(
                        "userId" to uid,
                        "balanceKes" to 0L,
                        "pendingPayoutKes" to 0L,
                        "loyaltyPoints" to 0L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            val refreshed = userRef.get().await()
                .toObject(UserAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: UserAccount(userId = uid, fullName = displayName)
            Result.success(refreshed)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/${auth.currentUser?.uid}")
            Result.failure(e)
        }

    fun observeUserAccount(uid: String): Flow<UserAccount?> =
        db.collection("users").document(uid).snapshots()
            .map { it.toObject(UserAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeWallet(uid: String): Flow<Wallet?> =
        db.collection("wallets").document(uid).snapshots()
            .map { it.toObject(Wallet::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeApprovedMerchants(): Flow<List<Merchant>> =
        db.collection("merchants")
            .whereEqualTo("verificationStatus", "approved")
            .snapshots()
            .map { it.toObjects(Merchant::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeMerchantProducts(merchantId: String): Flow<List<CatalogProduct>> =
        db.collection("merchants").document(merchantId).collection("products")
            .snapshots()
            .map { it.toObjects(CatalogProduct::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeMyRides(uid: String): Flow<List<RideRequest>> =
        db.collection("ride_requests").whereEqualTo("customerId", uid).snapshots()
            .map { it.toObjects(RideRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeMyFoodOrders(uid: String): Flow<List<FoodOrder>> =
        db.collection("food_orders").whereEqualTo("customerId", uid).snapshots()
            .map { it.toObjects(FoodOrder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeMyGroceryOrders(uid: String): Flow<List<GroceryOrder>> =
        db.collection("grocery_orders").whereEqualTo("customerId", uid).snapshots()
            .map { it.toObjects(GroceryOrder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeMyShoppingRequests(uid: String): Flow<List<ShoppingRequest>> =
        db.collection("shopping_requests").whereEqualTo("customerId", uid).snapshots()
            .map { it.toObjects(ShoppingRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeMyParcels(uid: String): Flow<List<ParcelOrder>> =
        db.collection("parcel_orders").whereEqualTo("customerId", uid).snapshots()
            .map { it.toObjects(ParcelOrder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeMyCourierShipments(uid: String): Flow<List<CourierShipment>> =
        db.collection("courier_shipments").whereEqualTo("customerId", uid).snapshots()
            .map { it.toObjects(CourierShipment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeMyPayments(uid: String): Flow<List<PaymentRecord>> =
        db.collection("payments").whereEqualTo("userId", uid).snapshots()
            .map { it.toObjects(PaymentRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeMyNotifications(uid: String): Flow<List<AppNotification>> =
        db.collection("notifications").whereEqualTo("userId", uid).snapshots()
            .map { it.toObjects(AppNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeMySupportTickets(uid: String): Flow<List<SupportTicket>> =
        db.collection("support_tickets").whereEqualTo("userId", uid).snapshots()
            .map { it.toObjects(SupportTicket::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observePricingRules(): Flow<List<PricingRule>> =
        db.collection("pricing_rules").snapshots()
            .map { it.toObjects(PricingRule::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observePromotions(): Flow<List<Promotion>> =
        db.collection("promotions").snapshots()
            .map { it.toObjects(Promotion::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    suspend fun updateProfilePreferences(
        fullName: String,
        phoneNumber: String,
        language: String,
        city: String,
        activeRole: String
    ): Result<Unit> = try {
        val uid = requireUserId()
        require(fullName.trim().length >= 2) { "Name must be at least 2 characters." }
        val payload = mapOf(
            "fullName" to fullName.trim().take(80),
            "phoneNumber" to phoneNumber.trim().take(24),
            "preferredLanguage" to if (language == "sw") "sw" else "en",
            "city" to city.trim().take(60),
            "activeRole" to activeRole,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        db.collection("users").document(uid).update(payload).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "users/${auth.currentUser?.uid}")
        Result.failure(e)
    }

    suspend fun createRideRequest(
        customerName: String,
        vehicleType: String,
        pickupAddress: String,
        destinationAddress: String,
        distanceKm: Double,
        estimatedFareKes: Long,
        paymentMethod: String,
        mpesaPhone: String,
        scheduledTime: String?
    ): Result<String> = try {
        val uid = requireUserId()
        require(pickupAddress.trim().length >= 2) { "Enter pickup location." }
        require(destinationAddress.trim().length >= 2) { "Enter destination." }

        val docRef = db.collection("ride_requests").document()
        val paymentStatus = if (paymentMethod == "cash") "cash_due" else "pending_verification"
        val payload = mapOf(
            "customerId" to uid,
            "customerName" to customerName.ifBlank { "Customer" }.take(80),
            "vehicleType" to if (vehicleType == "car") "car" else "boda",
            "pickupAddress" to pickupAddress.trim().take(200),
            "destinationAddress" to destinationAddress.trim().take(200),
            "distanceKm" to distanceKm.coerceIn(0.5, 500.0),
            "estimatedFareKes" to estimatedFareKes.coerceAtLeast(50L),
            "paymentMethod" to paymentMethod,
            "paymentStatus" to paymentStatus,
            "scheduledTime" to scheduledTime?.takeIf { it.isNotBlank() }?.take(60),
            "status" to "requested",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ).filterValues { it != null } as Map<String, Any>
        docRef.set(payload).await()

        recordPaymentIntent(uid, docRef.id, "ride_hailing", paymentMethod, estimatedFareKes, mpesaPhone)
        pushNotification(uid, "Ride Requested", "Searching for nearby ${vehicleType.uppercase()} driver for KES $estimatedFareKes.", "ride")
        Result.success(docRef.id)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "ride_requests")
        Result.failure(e)
    }

    suspend fun cancelRide(rideId: String): Result<Unit> = try {
        requireUserId()
        db.collection("ride_requests").document(rideId).update(
            mapOf("status" to "cancelled", "updatedAt" to FieldValue.serverTimestamp())
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "ride_requests/$rideId")
        Result.failure(e)
    }

    /**
     * Multi-Restaurant Requirement:
     * Automatically splits cart items by restaurant into separate `food_orders` documents
     * so each restaurant manages its own order, prep time, delivery fee, and rider tracking.
     */
    suspend fun placeMultiRestaurantFoodOrders(
        customerName: String,
        deliveryAddress: String,
        specialInstructions: String,
        paymentMethod: String,
        mpesaPhone: String,
        cartItems: List<CartItem>
    ): Result<List<String>> = try {
        val uid = requireUserId()
        require(deliveryAddress.trim().length >= 2) { "Enter delivery address." }
        val grouped = cartItems.filter { it.merchant.merchantType == "restaurant" }.groupBy { it.merchant.id }
        require(grouped.isNotEmpty()) { "Your restaurant cart is empty." }

        val createdOrderIds = mutableListOf<String>()
        for ((_, items) in grouped) {
            val merchant = items.first().merchant
            val subtotal = items.sumOf { it.product.priceKes * it.quantity }
            val deliveryFee = merchant.deliveryFeeKes
            val total = subtotal + deliveryFee
            val summary = items.joinToString(", ") { "${it.quantity}x ${it.product.title}" }.take(600)
            val otp = (1000..9999).random().toString()
            val docRef = db.collection("food_orders").document()
            val paymentStatus = if (paymentMethod == "cash") "cash_due" else "pending_verification"

            val payload = mapOf(
                "customerId" to uid,
                "customerName" to customerName.ifBlank { "Customer" }.take(80),
                "merchantId" to merchant.id,
                "merchantName" to merchant.businessName.take(100),
                "merchantOwnerId" to merchant.ownerId,
                "deliveryAddress" to deliveryAddress.trim().take(200),
                "itemsSummary" to summary,
                "specialInstructions" to specialInstructions.takeIf { it.isNotBlank() }?.take(300),
                "subtotalKes" to subtotal,
                "deliveryFeeKes" to deliveryFee,
                "totalKes" to total,
                "paymentMethod" to paymentMethod,
                "paymentStatus" to paymentStatus,
                "prepMinutes" to merchant.etaMinutes.coerceIn(5L, 180L),
                "otpCode" to otp,
                "status" to "placed",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>

            docRef.set(payload).await()
            createdOrderIds.add(docRef.id)
            recordPaymentIntent(uid, docRef.id, "food_delivery", paymentMethod, total, mpesaPhone)
            pushNotification(
                uid,
                "Order Sent to ${merchant.businessName}",
                "Separate restaurant order #${docRef.id.take(6)} (KES $total). Delivery OTP: $otp",
                "food"
            )
        }
        Result.success(createdOrderIds)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "food_orders")
        Result.failure(e)
    }

    suspend fun placeGroceryOrders(
        customerName: String,
        deliveryAddress: String,
        couponCode: String,
        discountKes: Long,
        paymentMethod: String,
        mpesaPhone: String,
        cartItems: List<CartItem>
    ): Result<List<String>> = try {
        val uid = requireUserId()
        require(deliveryAddress.trim().length >= 2) { "Enter delivery address." }
        val grouped = cartItems.filter { it.merchant.merchantType != "restaurant" }.groupBy { it.merchant.id }
        require(grouped.isNotEmpty()) { "Your grocery cart is empty." }

        val createdIds = mutableListOf<String>()
        for ((_, items) in grouped) {
            val merchant = items.first().merchant
            val subtotal = items.sumOf { it.product.priceKes * it.quantity }
            val total = (subtotal + merchant.deliveryFeeKes - discountKes).coerceAtLeast(1L)
            val summary = items.joinToString(", ") { "${it.quantity}x ${it.product.title}" }.take(600)
            val docRef = db.collection("grocery_orders").document()
            val paymentStatus = if (paymentMethod == "cash") "cash_due" else "pending_verification"

            val payload = mapOf(
                "customerId" to uid,
                "customerName" to customerName.ifBlank { "Customer" }.take(80),
                "merchantId" to merchant.id,
                "merchantName" to merchant.businessName.take(100),
                "merchantOwnerId" to merchant.ownerId,
                "deliveryAddress" to deliveryAddress.trim().take(200),
                "itemsSummary" to summary,
                "couponCode" to couponCode.takeIf { it.isNotBlank() }?.take(30),
                "discountKes" to discountKes.coerceAtLeast(0L),
                "totalKes" to total,
                "paymentMethod" to paymentMethod,
                "paymentStatus" to paymentStatus,
                "status" to "placed",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>

            docRef.set(payload).await()
            createdIds.add(docRef.id)
            recordPaymentIntent(uid, docRef.id, "grocery_delivery", paymentMethod, total, mpesaPhone)
            pushNotification(uid, "Grocery Order Placed", "${merchant.businessName} received your order (KES $total).", "grocery")
        }
        Result.success(createdIds)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "grocery_orders")
        Result.failure(e)
    }

    suspend fun createShoppingRequest(
        customerName: String,
        preferredStore: String,
        itemsList: String,
        preferredBrands: String,
        spendingLimitKes: Long,
        instructions: String
    ): Result<String> = try {
        val uid = requireUserId()
        require(preferredStore.trim().length >= 2) { "Specify store or market." }
        require(itemsList.trim().length >= 2) { "Enter items for your personal shopper." }
        val docRef = db.collection("shopping_requests").document()
        val payload = mapOf(
            "customerId" to uid,
            "customerName" to customerName.ifBlank { "Customer" }.take(80),
            "preferredStore" to preferredStore.trim().take(100),
            "itemsList" to itemsList.trim().take(1000),
            "preferredBrands" to preferredBrands.takeIf { it.isNotBlank() }?.take(200),
            "spendingLimitKes" to spendingLimitKes.coerceIn(100L, 500000L),
            "budgetApprovalStatus" to "within_limit",
            "instructions" to instructions.takeIf { it.isNotBlank() }?.take(300),
            "status" to "open",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ).filterValues { it != null } as Map<String, Any>
        docRef.set(payload).await()
        pushNotification(uid, "Personal Shopper Requested", "Budget cap KES $spendingLimitKes at $preferredStore.", "shopping")
        Result.success(docRef.id)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "shopping_requests")
        Result.failure(e)
    }

    suspend fun respondToShoppingBudgetApproval(requestId: String, approve: Boolean): Result<Unit> = try {
        requireUserId()
        val statusUpdate = if (approve) "approved" else "rejected"
        val orderStatus = if (approve) "delivering" else "cancelled"
        db.collection("shopping_requests").document(requestId).update(
            mapOf(
                "budgetApprovalStatus" to statusUpdate,
                "status" to orderStatus,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "shopping_requests/$requestId")
        Result.failure(e)
    }

    suspend fun createParcelOrder(
        senderName: String,
        recipientName: String,
        recipientPhone: String,
        pickupAddress: String,
        destinationAddress: String,
        parcelCategory: String,
        parcelDescription: String,
        weightKg: Double,
        urgency: String,
        fragileOrOversized: Boolean,
        estimatedFareKes: Long,
        paymentMethod: String,
        mpesaPhone: String
    ): Result<String> = try {
        val uid = requireUserId()
        require(recipientName.trim().length >= 2) { "Enter recipient name." }
        require(recipientPhone.trim().length >= 7) { "Enter valid recipient phone." }
        val otp = (1000..9999).random().toString()
        val docRef = db.collection("parcel_orders").document()
        val initialStatus = if (fragileOrOversized) "awaiting_approval" else "requested"
        val paymentStatus = if (paymentMethod == "cash") "cash_due" else "pending_verification"

        val payload = mapOf(
            "customerId" to uid,
            "senderName" to senderName.ifBlank { "Sender" }.take(80),
            "recipientName" to recipientName.trim().take(80),
            "recipientPhone" to recipientPhone.trim().take(24),
            "pickupAddress" to pickupAddress.trim().take(200),
            "destinationAddress" to destinationAddress.trim().take(200),
            "parcelCategory" to parcelCategory.trim().take(40),
            "parcelDescription" to parcelDescription.takeIf { it.isNotBlank() }?.take(300),
            "weightKg" to weightKg.coerceIn(0.1, 500.0),
            "urgency" to urgency,
            "fragileOrOversized" to fragileOrOversized,
            "estimatedFareKes" to estimatedFareKes.coerceAtLeast(100L),
            "paymentMethod" to paymentMethod,
            "paymentStatus" to paymentStatus,
            "deliveryOtp" to otp,
            "status" to initialStatus,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ).filterValues { it != null } as Map<String, Any>

        docRef.set(payload).await()
        recordPaymentIntent(uid, docRef.id, "parcel_delivery", paymentMethod, estimatedFareKes, mpesaPhone)
        pushNotification(uid, "Parcel Booked", "Delivery OTP: $otp. Status: $initialStatus.", "parcel")
        Result.success(docRef.id)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "parcel_orders")
        Result.failure(e)
    }

    suspend fun createCourierShipment(
        businessName: String,
        serviceKind: String,
        pickupLocation: String,
        stopsSummary: String,
        stopCount: Int,
        billingMode: String,
        estimatedTotalKes: Long,
        mpesaPhone: String
    ): Result<String> = try {
        val uid = requireUserId()
        require(businessName.trim().length >= 2) { "Enter business or sender name." }
        require(stopsSummary.trim().length >= 2) { "Enter at least one destination stop." }
        val tracking = "TCC-${(100000..999999).random()}"
        val otp = (1000..9999).random().toString()
        val docRef = db.collection("courier_shipments").document()

        val payload = mapOf(
            "customerId" to uid,
            "businessName" to businessName.trim().take(100),
            "trackingNumber" to tracking,
            "serviceKind" to serviceKind,
            "pickupLocation" to pickupLocation.trim().take(200),
            "stopsSummary" to stopsSummary.trim().take(1000),
            "stopCount" to stopCount.coerceIn(1, 50),
            "billingMode" to billingMode,
            "estimatedTotalKes" to estimatedTotalKes.coerceAtLeast(100L),
            "recipientOtp" to otp,
            "status" to "booked",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        docRef.set(payload).await()
        if (billingMode == "mpesa") {
            recordPaymentIntent(uid, docRef.id, "courier_logistics", "mpesa", estimatedTotalKes, mpesaPhone)
        }
        pushNotification(uid, "Courier Shipment $tracking", "$stopCount stop(s) booked ($billingMode).", "courier")
        Result.success(tracking)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "courier_shipments")
        Result.failure(e)
    }

    suspend fun submitSupportTicket(
        reporterName: String,
        category: String,
        relatedOrderId: String,
        description: String,
        aiSummary: String = ""
    ): Result<String> = try {
        val uid = requireUserId()
        require(description.trim().length >= 5) { "Please describe the issue (at least 5 characters)." }
        val docRef = db.collection("support_tickets").document()
        val payload = mapOf(
            "userId" to uid,
            "reporterName" to reporterName.ifBlank { "Member" }.take(80),
            "category" to category.take(60),
            "relatedOrderId" to relatedOrderId.takeIf { it.isNotBlank() }?.take(128),
            "description" to description.trim().take(1000),
            "aiSummary" to aiSummary.takeIf { it.isNotBlank() }?.take(1000),
            "status" to "open",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ).filterValues { it != null } as Map<String, Any>
        docRef.set(payload).await()
        Result.success(docRef.id)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "support_tickets")
        Result.failure(e)
    }

    suspend fun markNotificationRead(notificationId: String): Result<Unit> = try {
        requireUserId()
        db.collection("notifications").document(notificationId).update("read", true).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "notifications/$notificationId")
        Result.failure(e)
    }

    private suspend fun recordPaymentIntent(
        uid: String,
        orderId: String,
        serviceModule: String,
        method: String,
        amountKes: Long,
        phoneNumber: String
    ) {
        val mappedMethod = when (method) {
            "mpesa" -> "mpesa_stk"
            "card" -> "card"
            "wallet" -> "wallet"
            else -> "cash"
        }
        val status = if (mappedMethod == "cash") "cash_pending_reconciliation" else "initiated_awaiting_callback"
        val docRef = db.collection("payments").document()
        val payload = mapOf(
            "userId" to uid,
            "orderId" to orderId,
            "serviceModule" to serviceModule,
            "method" to mappedMethod,
            "amountKes" to amountKes.coerceAtLeast(1L),
            "phoneNumber" to phoneNumber.takeIf { it.isNotBlank() }?.take(24),
            "status" to status,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ).filterValues { it != null } as Map<String, Any>
        docRef.set(payload).await()
    }

    private suspend fun pushNotification(uid: String, title: String, body: String, category: String) {
        val docRef = db.collection("notifications").document()
        docRef.set(
            mapOf(
                "userId" to uid,
                "title" to title.take(120),
                "body" to body.take(400),
                "category" to category.take(40),
                "read" to false,
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }
}
