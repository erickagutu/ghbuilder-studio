package com.example.data

import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.integrations.FareEstimator
import com.example.model.AuditLog
import com.example.model.CourierShipment
import com.example.model.FoodOrder
import com.example.model.Merchant
import com.example.model.ParcelOrder
import com.example.model.PaymentRecord
import com.example.model.RideRequest
import com.example.model.RiderProfile
import com.example.model.ShoppingRequest
import com.example.model.SupportTicket
import com.example.model.UserAccount
import com.example.model.WithdrawalRequest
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

class TembezaOperationsRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Please sign in with Google first.")

    // Rider & Driver streams
    fun observeMyRiderProfile(uid: String): Flow<RiderProfile?> =
        db.collection("rider_profiles").document(uid).snapshots()
            .map { it.toObject(RiderProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeAvailableRides(): Flow<List<RideRequest>> =
        db.collection("ride_requests").whereEqualTo("status", "requested").snapshots()
            .map { it.toObjects(RideRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeMyAssignedRides(driverId: String): Flow<List<RideRequest>> =
        db.collection("ride_requests").whereEqualTo("driverId", driverId).snapshots()
            .map { it.toObjects(RideRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeReadyFoodDeliveries(): Flow<List<FoodOrder>> =
        db.collection("food_orders").whereEqualTo("status", "preparing").snapshots()
            .map { it.toObjects(FoodOrder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeAvailableParcels(): Flow<List<ParcelOrder>> =
        db.collection("parcel_orders").whereEqualTo("status", "requested").snapshots()
            .map { it.toObjects(ParcelOrder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeOpenShoppingRequests(): Flow<List<ShoppingRequest>> =
        db.collection("shopping_requests").whereEqualTo("status", "open").snapshots()
            .map { it.toObjects(ShoppingRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeAvailableCourierShipments(): Flow<List<CourierShipment>> =
        db.collection("courier_shipments").whereEqualTo("status", "booked").snapshots()
            .map { it.toObjects(CourierShipment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    // Merchant streams
    fun observeMyMerchants(ownerId: String): Flow<List<Merchant>> =
        db.collection("merchants").whereEqualTo("ownerId", ownerId).snapshots()
            .map { it.toObjects(Merchant::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeMerchantOrders(ownerId: String): Flow<List<FoodOrder>> =
        db.collection("food_orders").whereEqualTo("merchantOwnerId", ownerId).snapshots()
            .map { it.toObjects(FoodOrder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    // Admin streams (requires bootstrapped admin agootooz@gmail.com or /admins)
    fun observeAllUsers(): Flow<List<UserAccount>> =
        db.collection("users").snapshots()
            .map { it.toObjects(UserAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeAllRiders(): Flow<List<RiderProfile>> =
        db.collection("rider_profiles").snapshots()
            .map { it.toObjects(RiderProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeAllWithdrawals(): Flow<List<WithdrawalRequest>> =
        db.collection("withdrawal_requests").snapshots()
            .map { it.toObjects(WithdrawalRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeAllSupportTickets(): Flow<List<SupportTicket>> =
        db.collection("support_tickets").snapshots()
            .map { it.toObjects(SupportTicket::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeAllPayments(): Flow<List<PaymentRecord>> =
        db.collection("payments").snapshots()
            .map { it.toObjects(PaymentRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeAuditLogs(): Flow<List<AuditLog>> =
        db.collection("audit_logs").snapshots()
            .map { it.toObjects(AuditLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    // Rider onboarding & availability
    suspend fun submitRiderOnboarding(
        fullName: String,
        phoneNumber: String,
        vehicleType: String,
        plateNumber: String,
        vehicleModel: String,
        nationalIdNumber: String,
        drivingLicenceNumber: String,
        insurancePolicy: String,
        nextOfKinName: String,
        nextOfKinPhone: String,
        mpesaPayoutPhone: String,
        currentZone: String
    ): Result<Unit> = try {
        val uid = requireUserId()
        require(fullName.trim().length >= 2) { "Full name is required." }
        require(plateNumber.trim().length >= 3) { "Vehicle registration plate is required." }
        val payload = mapOf(
            "userId" to uid,
            "fullName" to fullName.trim().take(80),
            "phoneNumber" to phoneNumber.trim().take(24),
            "vehicleType" to vehicleType,
            "plateNumber" to plateNumber.trim().uppercase().take(20),
            "vehicleModel" to vehicleModel.takeIf { it.isNotBlank() }?.take(60),
            "nationalIdNumber" to nationalIdNumber.takeIf { it.isNotBlank() }?.take(30),
            "drivingLicenceNumber" to drivingLicenceNumber.takeIf { it.isNotBlank() }?.take(30),
            "insurancePolicy" to insurancePolicy.takeIf { it.isNotBlank() }?.take(40),
            "nextOfKinName" to nextOfKinName.takeIf { it.isNotBlank() }?.take(80),
            "nextOfKinPhone" to nextOfKinPhone.takeIf { it.isNotBlank() }?.take(24),
            "mpesaPayoutPhone" to mpesaPayoutPhone.takeIf { it.isNotBlank() }?.take(24),
            "onboardingStatus" to "pending",
            "online" to false,
            "currentZone" to currentZone.take(60),
            "rating" to 5.0,
            "completedTrips" to 0L,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ).filterValues { it != null } as Map<String, Any>

        db.collection("rider_profiles").document(uid).set(payload).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "rider_profiles/${auth.currentUser?.uid}")
        Result.failure(e)
    }

    suspend fun toggleRiderOnline(online: Boolean, zone: String): Result<Unit> = try {
        val uid = requireUserId()
        db.collection("rider_profiles").document(uid).update(
            mapOf(
                "online" to online,
                "currentZone" to zone.take(60),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "rider_profiles/${auth.currentUser?.uid}")
        Result.failure(e)
    }

    suspend fun acceptRide(rideId: String, driverName: String, vehiclePlate: String): Result<Unit> = try {
        val uid = requireUserId()
        db.collection("ride_requests").document(rideId).update(
            mapOf(
                "driverId" to uid,
                "driverName" to driverName.ifBlank { "Tembeza Driver" }.take(80),
                "vehiclePlate" to vehiclePlate.ifBlank { "KMFA 001A" }.take(20),
                "status" to "matched",
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "ride_requests/$rideId")
        Result.failure(e)
    }

    suspend fun updateRideStatus(rideId: String, newStatus: String): Result<Unit> = try {
        requireUserId()
        val updates = mutableMapOf<String, Any>(
            "status" to newStatus,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (newStatus == "completed") {
            updates["paymentStatus"] = "verified"
        }
        db.collection("ride_requests").document(rideId).update(updates).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "ride_requests/$rideId")
        Result.failure(e)
    }

    suspend fun acceptFoodDelivery(orderId: String): Result<Unit> = try {
        val uid = requireUserId()
        db.collection("food_orders").document(orderId).update(
            mapOf(
                "riderId" to uid,
                "status" to "rider_assigned",
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "food_orders/$orderId")
        Result.failure(e)
    }

    suspend fun acceptParcel(parcelId: String): Result<Unit> = try {
        val uid = requireUserId()
        db.collection("parcel_orders").document(parcelId).update(
            mapOf(
                "riderId" to uid,
                "status" to "assigned",
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "parcel_orders/$parcelId")
        Result.failure(e)
    }

    suspend fun requestRiderWithdrawal(requesterName: String, mpesaPhone: String, amountKes: Long): Result<String> = try {
        val uid = requireUserId()
        require(amountKes in 100L..500000L) { "Withdrawal must be between KES 100 and KES 500,000." }
        val docRef = db.collection("withdrawal_requests").document()
        docRef.set(
            mapOf(
                "userId" to uid,
                "requesterName" to requesterName.ifBlank { "Rider" }.take(80),
                "mpesaPhone" to mpesaPhone.trim().take(24),
                "amountKes" to amountKes,
                "status" to "pending",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(docRef.id)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "withdrawal_requests")
        Result.failure(e)
    }

    // Merchant registration & menu operations
    suspend fun registerMerchant(
        businessName: String,
        merchantType: String,
        category: String,
        zone: String,
        openingHours: String,
        deliveryFeeKes: Long,
        etaMinutes: Long
    ): Result<String> = try {
        val uid = requireUserId()
        val isBootstrappedAdmin = auth.currentUser?.email == "agootooz@gmail.com" && auth.currentUser?.isEmailVerified == true
        val docRef = db.collection("merchants").document()
        docRef.set(
            mapOf(
                "ownerId" to uid,
                "businessName" to businessName.trim().take(100),
                "merchantType" to merchantType,
                "category" to category.take(50),
                "zone" to zone.trim().take(60),
                "openingHours" to openingHours.take(60),
                "deliveryFeeKes" to deliveryFeeKes.coerceIn(0L, 5000L),
                "etaMinutes" to etaMinutes.coerceIn(5L, 180L),
                "rating" to 4.8,
                "storeOpen" to true,
                "verificationStatus" to if (isBootstrappedAdmin) "approved" else "pending",
                "commissionRatePct" to 15.0,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(docRef.id)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "merchants")
        Result.failure(e)
    }

    suspend fun addMerchantProduct(
        merchantId: String,
        title: String,
        description: String,
        category: String,
        priceKes: Long,
        stockCount: Long
    ): Result<String> = try {
        val uid = requireUserId()
        val docRef = db.collection("merchants").document(merchantId).collection("products").document()
        docRef.set(
            mapOf(
                "merchantId" to merchantId,
                "ownerId" to uid,
                "title" to title.trim().take(100),
                "description" to description.take(300),
                "category" to category.take(50),
                "priceKes" to priceKes.coerceAtLeast(1L),
                "stockCount" to stockCount.coerceAtLeast(0L),
                "available" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(docRef.id)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "merchants/$merchantId/products")
        Result.failure(e)
    }

    suspend fun updateMerchantOrderStatus(orderId: String, status: String, prepMinutes: Long): Result<Unit> = try {
        requireUserId()
        db.collection("food_orders").document(orderId).update(
            mapOf(
                "status" to status,
                "prepMinutes" to prepMinutes.coerceIn(5L, 180L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "food_orders/$orderId")
        Result.failure(e)
    }

    // Admin actions with immutable AuditLog
    suspend fun adminApproveRider(riderId: String, approve: Boolean): Result<Unit> = try {
        val uid = requireUserId()
        val newStatus = if (approve) "approved" else "suspended"
        db.collection("rider_profiles").document(riderId).update(
            mapOf("onboardingStatus" to newStatus, "updatedAt" to FieldValue.serverTimestamp())
        ).await()
        if (approve) {
            db.collection("users").document(riderId).update(
                mapOf(
                    "approvedRoles" to FieldValue.arrayUnion("rider", "driver", "shopper"),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
        writeAuditLog(uid, "rider_approval_$newStatus", "rider_profiles/$riderId", "Admin set rider status to $newStatus")
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "rider_profiles/$riderId")
        Result.failure(e)
    }

    suspend fun adminUpdatePricingRule(
        serviceType: String,
        baseFareKes: Long,
        perKmKes: Long,
        minimumFareKes: Long,
        peakMultiplier: Double,
        commissionPct: Double,
        cancellationFeeKes: Long
    ): Result<Unit> = try {
        val uid = requireUserId()
        db.collection("pricing_rules").document(serviceType).set(
            mapOf(
                "serviceType" to serviceType,
                "baseFareKes" to baseFareKes,
                "perKmKes" to perKmKes,
                "minimumFareKes" to minimumFareKes,
                "peakMultiplier" to peakMultiplier,
                "platformCommissionPct" to commissionPct,
                "cancellationFeeKes" to cancellationFeeKes,
                "updatedBy" to uid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        writeAuditLog(uid, "update_pricing", "pricing_rules/$serviceType", "Updated $serviceType base=KES $baseFareKes, perKm=KES $perKmKes, peak=${peakMultiplier}x")
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "pricing_rules/$serviceType")
        Result.failure(e)
    }

    suspend fun adminCreatePromotion(code: String, title: String, discountKes: Long, minOrderKes: Long): Result<Unit> = try {
        val uid = requireUserId()
        val cleanCode = code.trim().uppercase().take(24)
        db.collection("promotions").document(cleanCode).set(
            mapOf(
                "code" to cleanCode,
                "title" to title.trim().take(120),
                "discountKes" to discountKes.coerceAtLeast(10L),
                "minOrderKes" to minOrderKes.coerceAtLeast(0L),
                "active" to true,
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
        writeAuditLog(uid, "create_promo", "promotions/$cleanCode", "Created promo $cleanCode (KES $discountKes off)")
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "promotions/$code")
        Result.failure(e)
    }

    /**
     * Admin-only marketplace initializer: populates live Kenyan merchants, menus, and pricing rules
     * into Cloud Firestore so real multi-restaurant and grocery workflows operate against Firestore.
     */
    suspend fun adminInitializeKenyanMarketplace(): Result<Unit> = try {
        val uid = requireUserId()
        for (rule in FareEstimator.defaultRules()) {
            db.collection("pricing_rules").document(rule.id).set(
                mapOf(
                    "serviceType" to rule.serviceType,
                    "baseFareKes" to rule.baseFareKes,
                    "perKmKes" to rule.perKmKes,
                    "minimumFareKes" to rule.minimumFareKes,
                    "peakMultiplier" to rule.peakMultiplier,
                    "platformCommissionPct" to rule.platformCommissionPct,
                    "cancellationFeeKes" to rule.cancellationFeeKes,
                    "updatedBy" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

        val seedMerchants = listOf(
            Triple("nyama_mama_westlands", "Nyama Mama Express", "restaurant") to listOf(
                Triple("Nyama Choma Platter", "Charcoal-grilled goat ribs with kachumbari", 1150L),
                Triple("Pilau & Beef Stew", "Coastal spiced pilau rice with tender beef", 650L),
                Triple("Chapati & Ndengu", "2 layered chapatis with coconut green grams", 380L)
            ),
            Triple("kilimanjaro_cbd", "Kilimanjaro Jamia Kitchen", "restaurant") to listOf(
                Triple("Chicken Biryani", "Aromatic Nairobi biryani with raita", 750L),
                Triple("Ugali & Tilapia Fry", "Whole Lake Victoria tilapia & sukuma wiki", 890L),
                Triple("Samosa Trio & Masala Chai", "Crispy beef samosas with Kenyan chai", 320L)
            ),
            Triple("naivas_westlands", "Naivas Fresh Market", "supermarket") to listOf(
                Triple("Pembe Maize Meal 2kg", "Fortified Kenyan white sifted maize meal", 195L),
                Triple("Brookside Fresh Milk 1L", "Pasteurized whole milk", 145L),
                Triple("Keringet Water 5L", "Natural Kenyan highland spring water", 220L)
            ),
            Triple("kileleshwa_greens", "Kileleshwa Organic Grocer", "grocery") to listOf(
                Triple("Hass Avocados (4 Pack)", "Ripe Murang'a export-grade avocados", 180L),
                Triple("Fresh Sukuma & Spinach Bundle", "Farm-fresh Nairobi greens", 90L),
                Triple("Kienyeji Eggs (Tray of 30)", "Free-range Kenyan farm eggs", 620L)
            )
        )

        for ((merchantMeta, products) in seedMerchants) {
            val (mId, name, type) = merchantMeta
            db.collection("merchants").document(mId).set(
                mapOf(
                    "ownerId" to uid,
                    "businessName" to name,
                    "merchantType" to type,
                    "category" to if (type == "restaurant") "Kenyan & Grill" else "Fresh & Essentials",
                    "zone" to "Nairobi",
                    "openingHours" to "07:00 - 22:30",
                    "deliveryFeeKes" to if (type == "restaurant") 150L else 120L,
                    "etaMinutes" to if (type == "restaurant") 30L else 35L,
                    "rating" to 4.8,
                    "storeOpen" to true,
                    "verificationStatus" to "approved",
                    "commissionRatePct" to 15.0,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            products.forEachIndexed { idx, (pTitle, pDesc, pPrice) ->
                val pId = "${mId}_item_$idx"
                db.collection("merchants").document(mId).collection("products").document(pId).set(
                    mapOf(
                        "merchantId" to mId,
                        "ownerId" to uid,
                        "title" to pTitle,
                        "description" to pDesc,
                        "category" to if (type == "restaurant") "Meals" else "Pantry",
                        "priceKes" to pPrice,
                        "stockCount" to 40L,
                        "available" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        }

        db.collection("promotions").document("KARIBU200").set(
            mapOf(
                "code" to "KARIBU200",
                "title" to "KES 200 off your first Nairobi grocery or food order",
                "discountKes" to 200L,
                "minOrderKes" to 600L,
                "active" to true,
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()

        writeAuditLog(uid, "seed_kenyan_marketplace", "merchants/*", "Initialized Kenyan restaurants, groceries, pricing rules & promos")
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "merchants")
        Result.failure(e)
    }

    private suspend fun writeAuditLog(actorUid: String, action: String, targetPath: String, summary: String) {
        db.collection("audit_logs").document().set(
            mapOf(
                "actorUid" to actorUid,
                "actorEmail" to (auth.currentUser?.email ?: "").take(120),
                "action" to action.take(80),
                "targetPath" to targetPath.take(160),
                "summary" to summary.take(500),
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }
}
