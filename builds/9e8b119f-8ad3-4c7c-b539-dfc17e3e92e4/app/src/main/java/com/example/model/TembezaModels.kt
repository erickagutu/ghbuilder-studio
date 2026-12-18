package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class AppRole(val key: String, val label: String) {
    CUSTOMER("customer", "Customer"),
    RIDER("rider", "Boda Rider"),
    DRIVER("driver", "Car Driver"),
    MERCHANT("merchant", "Merchant / Restaurant"),
    SHOPPER("shopper", "Personal Shopper"),
    BUSINESS("business", "Business / SME"),
    ADMIN("admin", "Admin Console");

    companion object {
        fun fromKey(key: String): AppRole =
            entries.firstOrNull { it.key == key } ?: CUSTOMER
    }
}

@Keep
@IgnoreExtraProperties
data class UserAccount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val email: String = "",
    val phoneNumber: String = "",
    val preferredLanguage: String = "en",
    val activeRole: String = "customer",
    val approvedRoles: List<String> = listOf("customer"),
    val requestedRoles: List<String> = emptyList(),
    val accountStatus: String = "active",
    val city: String = "Nairobi",
    val consentAccepted: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RiderProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val phoneNumber: String = "",
    val vehicleType: String = "boda",
    val plateNumber: String = "",
    val vehicleModel: String = "",
    val nationalIdNumber: String = "",
    val drivingLicenceNumber: String = "",
    val insurancePolicy: String = "",
    val nextOfKinName: String = "",
    val nextOfKinPhone: String = "",
    val mpesaPayoutPhone: String = "",
    val onboardingStatus: String = "pending",
    val online: Boolean = false,
    val currentZone: String = "Westlands, Nairobi",
    val rating: Double = 5.0,
    val completedTrips: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Merchant(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val businessName: String = "",
    val merchantType: String = "restaurant",
    val category: String = "",
    val zone: String = "Nairobi",
    val openingHours: String = "08:00 - 22:00",
    val deliveryFeeKes: Long = 150L,
    val etaMinutes: Long = 30L,
    val rating: Double = 4.7,
    val storeOpen: Boolean = true,
    val verificationStatus: String = "pending",
    val commissionRatePct: Double = 15.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CatalogProduct(
    @DocumentId val id: String = "",
    val merchantId: String = "",
    val ownerId: String = "",
    val title: String = "",
    val description: String = "",
    val category: String = "",
    val priceKes: Long = 0L,
    val stockCount: Long = 0L,
    val available: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RideRequest(
    @DocumentId val id: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val driverId: String = "",
    val driverName: String = "",
    val vehiclePlate: String = "",
    val vehicleType: String = "boda",
    val pickupAddress: String = "",
    val destinationAddress: String = "",
    val distanceKm: Double = 1.0,
    val estimatedFareKes: Long = 120L,
    val paymentMethod: String = "mpesa",
    val paymentStatus: String = "pending",
    val scheduledTime: String = "",
    val status: String = "requested",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FoodOrder(
    @DocumentId val id: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val merchantId: String = "",
    val merchantName: String = "",
    val merchantOwnerId: String = "",
    val riderId: String = "",
    val deliveryAddress: String = "",
    val itemsSummary: String = "",
    val specialInstructions: String = "",
    val subtotalKes: Long = 0L,
    val deliveryFeeKes: Long = 0L,
    val totalKes: Long = 0L,
    val paymentMethod: String = "mpesa",
    val paymentStatus: String = "pending",
    val prepMinutes: Long = 20L,
    val otpCode: String = "",
    val status: String = "placed",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GroceryOrder(
    @DocumentId val id: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val merchantId: String = "",
    val merchantName: String = "",
    val merchantOwnerId: String = "",
    val riderId: String = "",
    val deliveryAddress: String = "",
    val itemsSummary: String = "",
    val couponCode: String = "",
    val discountKes: Long = 0L,
    val totalKes: Long = 0L,
    val paymentMethod: String = "mpesa",
    val paymentStatus: String = "pending",
    val status: String = "placed",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ShoppingRequest(
    @DocumentId val id: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val shopperId: String = "",
    val preferredStore: String = "",
    val itemsList: String = "",
    val preferredBrands: String = "",
    val spendingLimitKes: Long = 1000L,
    val actualSpendKes: Long = 0L,
    val budgetApprovalStatus: String = "within_limit",
    val instructions: String = "",
    val status: String = "open",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ParcelOrder(
    @DocumentId val id: String = "",
    val customerId: String = "",
    val senderName: String = "",
    val recipientName: String = "",
    val recipientPhone: String = "",
    val pickupAddress: String = "",
    val destinationAddress: String = "",
    val parcelCategory: String = "Documents",
    val parcelDescription: String = "",
    val weightKg: Double = 1.0,
    val urgency: String = "standard",
    val fragileOrOversized: Boolean = false,
    val estimatedFareKes: Long = 200L,
    val paymentMethod: String = "mpesa",
    val paymentStatus: String = "pending",
    val riderId: String = "",
    val deliveryOtp: String = "",
    val status: String = "requested",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CourierShipment(
    @DocumentId val id: String = "",
    val customerId: String = "",
    val businessName: String = "",
    val trackingNumber: String = "",
    val serviceKind: String = "document",
    val pickupLocation: String = "",
    val stopsSummary: String = "",
    val stopCount: Long = 1L,
    val billingMode: String = "mpesa",
    val estimatedTotalKes: Long = 500L,
    val riderId: String = "",
    val recipientOtp: String = "",
    val status: String = "booked",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Wallet(
    @DocumentId val id: String = "",
    val userId: String = "",
    val balanceKes: Long = 0L,
    val pendingPayoutKes: Long = 0L,
    val loyaltyPoints: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PaymentRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val orderId: String = "",
    val serviceModule: String = "",
    val method: String = "mpesa_stk",
    val amountKes: Long = 0L,
    val phoneNumber: String = "",
    val mpesaReference: String = "",
    val status: String = "initiated_awaiting_callback",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WithdrawalRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val requesterName: String = "",
    val mpesaPhone: String = "",
    val amountKes: Long = 0L,
    val status: String = "pending",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SupportTicket(
    @DocumentId val id: String = "",
    val userId: String = "",
    val reporterName: String = "",
    val category: String = "General",
    val relatedOrderId: String = "",
    val description: String = "",
    val aiSummary: String = "",
    val status: String = "open",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val body: String = "",
    val category: String = "system",
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PricingRule(
    @DocumentId val id: String = "",
    val serviceType: String = "",
    val baseFareKes: Long = 100L,
    val perKmKes: Long = 35L,
    val minimumFareKes: Long = 150L,
    val peakMultiplier: Double = 1.0,
    val platformCommissionPct: Double = 15.0,
    val cancellationFeeKes: Long = 50L,
    val updatedBy: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Promotion(
    @DocumentId val id: String = "",
    val code: String = "",
    val title: String = "",
    val discountKes: Long = 100L,
    val minOrderKes: Long = 500L,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AuditLog(
    @DocumentId val id: String = "",
    val actorUid: String = "",
    val actorEmail: String = "",
    val action: String = "",
    val targetPath: String = "",
    val summary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class CartItem(
    val product: CatalogProduct,
    val merchant: Merchant,
    val quantity: Int = 1
)
