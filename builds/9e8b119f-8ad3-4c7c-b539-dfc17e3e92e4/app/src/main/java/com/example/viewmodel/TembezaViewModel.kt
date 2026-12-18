package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.ParsedShoppingPlan
import com.example.ai.TembezaAiAssistant
import com.example.data.TembezaCustomerRepository
import com.example.data.TembezaOperationsRepository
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
import com.example.model.RiderProfile
import com.example.model.ShoppingRequest
import com.example.model.SupportTicket
import com.example.model.UiState
import com.example.model.UserAccount
import com.example.model.Wallet
import com.example.model.WithdrawalRequest
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "TembezaVM"
private const val STOP_TIMEOUT_MS = 5_000L

class TembezaViewModel(
    private val customerRepo: TembezaCustomerRepository,
    private val opsRepo: TembezaOperationsRepository,
    private val aiAssistant: TembezaAiAssistant,
    val currentUserId: String,
    val isBootstrappedAdmin: Boolean
) : ViewModel() {

    private fun <T> Flow<T>.toUiState(label: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing $label", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "Failed to load $label"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val userAccount: StateFlow<UiState<UserAccount?>> =
        customerRepo.observeUserAccount(currentUserId).toUiState("user profile")

    val wallet: StateFlow<UiState<Wallet?>> =
        customerRepo.observeWallet(currentUserId).toUiState("wallet")

    val merchants: StateFlow<UiState<List<Merchant>>> =
        customerRepo.observeApprovedMerchants().toUiState("merchants")

    val myRides: StateFlow<UiState<List<RideRequest>>> =
        customerRepo.observeMyRides(currentUserId).toUiState("rides")

    val myFoodOrders: StateFlow<UiState<List<FoodOrder>>> =
        customerRepo.observeMyFoodOrders(currentUserId).toUiState("food orders")

    val myGroceryOrders: StateFlow<UiState<List<GroceryOrder>>> =
        customerRepo.observeMyGroceryOrders(currentUserId).toUiState("grocery orders")

    val myShoppingRequests: StateFlow<UiState<List<ShoppingRequest>>> =
        customerRepo.observeMyShoppingRequests(currentUserId).toUiState("shopping requests")

    val myParcels: StateFlow<UiState<List<ParcelOrder>>> =
        customerRepo.observeMyParcels(currentUserId).toUiState("parcels")

    val myCourierShipments: StateFlow<UiState<List<CourierShipment>>> =
        customerRepo.observeMyCourierShipments(currentUserId).toUiState("courier shipments")

    val myPayments: StateFlow<UiState<List<PaymentRecord>>> =
        customerRepo.observeMyPayments(currentUserId).toUiState("payments")

    val myNotifications: StateFlow<UiState<List<AppNotification>>> =
        customerRepo.observeMyNotifications(currentUserId).toUiState("notifications")

    val mySupportTickets: StateFlow<UiState<List<SupportTicket>>> =
        customerRepo.observeMySupportTickets(currentUserId).toUiState("support tickets")

    val pricingRules: StateFlow<UiState<List<PricingRule>>> =
        customerRepo.observePricingRules().toUiState("pricing rules")

    val promotions: StateFlow<UiState<List<Promotion>>> =
        customerRepo.observePromotions().toUiState("promotions")

    val myRiderProfile: StateFlow<UiState<RiderProfile?>> =
        opsRepo.observeMyRiderProfile(currentUserId).toUiState("rider profile")

    val availableRides: StateFlow<UiState<List<RideRequest>>> =
        opsRepo.observeAvailableRides().toUiState("available rides")

    val myAssignedRides: StateFlow<UiState<List<RideRequest>>> =
        opsRepo.observeMyAssignedRides(currentUserId).toUiState("assigned rides")

    val readyFoodDeliveries: StateFlow<UiState<List<FoodOrder>>> =
        opsRepo.observeReadyFoodDeliveries().toUiState("ready food deliveries")

    val availableParcels: StateFlow<UiState<List<ParcelOrder>>> =
        opsRepo.observeAvailableParcels().toUiState("available parcels")

    val myOwnedMerchants: StateFlow<UiState<List<Merchant>>> =
        opsRepo.observeMyMerchants(currentUserId).toUiState("owned merchants")

    val merchantOrders: StateFlow<UiState<List<FoodOrder>>> =
        opsRepo.observeMerchantOrders(currentUserId).toUiState("merchant orders")

    // Admin streams only active if user is bootstrapped admin
    val adminUsers: StateFlow<UiState<List<UserAccount>>>? =
        if (isBootstrappedAdmin) opsRepo.observeAllUsers().toUiState("all users") else null

    val adminRiders: StateFlow<UiState<List<RiderProfile>>>? =
        if (isBootstrappedAdmin) opsRepo.observeAllRiders().toUiState("all riders") else null

    val adminWithdrawals: StateFlow<UiState<List<WithdrawalRequest>>>? =
        if (isBootstrappedAdmin) opsRepo.observeAllWithdrawals().toUiState("withdrawals") else null

    val adminPayments: StateFlow<UiState<List<PaymentRecord>>>? =
        if (isBootstrappedAdmin) opsRepo.observeAllPayments().toUiState("all payments") else null

    // Local session UI state
    private val _selectedMerchantProducts = MutableStateFlow<UiState<List<CatalogProduct>>>(UiState.Success(emptyList()))
    val selectedMerchantProducts: StateFlow<UiState<List<CatalogProduct>>> = _selectedMerchantProducts.asStateFlow()

    private val _cartItems = MutableStateFlow<List<CartItem>>(emptyList())
    val cartItems: StateFlow<List<CartItem>> = _cartItems.asStateFlow()

    private val _gpsLocationLabel = MutableStateFlow("Westlands, Nairobi (GPS Ready)")
    val gpsLocationLabel: StateFlow<String> = _gpsLocationLabel.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _aiChatState = MutableStateFlow<UiState<String>>(UiState.Success("Karibu! Ask me about KES fares, Nairobi zones, M-Pesa payments, or delivery rules."))
    val aiChatState: StateFlow<UiState<String>> = _aiChatState.asStateFlow()

    private val _aiShoppingPlanState = MutableStateFlow<UiState<ParsedShoppingPlan?>>(UiState.Success(null))
    val aiShoppingPlanState: StateFlow<UiState<ParsedShoppingPlan?>> = _aiShoppingPlanState.asStateFlow()

    init {
        viewModelScope.launch {
            customerRepo.ensureUserProfileAndWallet().onFailure { e ->
                _statusBanner.value = e.localizedMessage ?: "Failed to initialize profile."
            }
        }
    }

    fun clearBanner() {
        _statusBanner.value = null
    }

    fun updateGpsLocationLabel(label: String) {
        _gpsLocationLabel.value = label
    }

    fun loadProductsForMerchant(merchantId: String) {
        viewModelScope.launch {
            _selectedMerchantProducts.value = UiState.Loading
            customerRepo.observeMerchantProducts(merchantId)
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    _selectedMerchantProducts.value = UiState.Error((fsErr ?: error).localizedMessage ?: "Failed to load catalog")
                }
                .collect { products ->
                    _selectedMerchantProducts.value = UiState.Success(products)
                }
        }
    }

    fun addToCart(product: CatalogProduct, merchant: Merchant) {
        val current = _cartItems.value.toMutableList()
        val idx = current.indexOfFirst { it.product.id == product.id && it.merchant.id == merchant.id }
        if (idx >= 0) {
            current[idx] = current[idx].copy(quantity = current[idx].quantity + 1)
        } else {
            current.add(CartItem(product, merchant, 1))
        }
        _cartItems.value = current
        _statusBanner.value = "Added ${product.title} to cart"
    }

    fun removeFromCart(productId: String) {
        _cartItems.value = _cartItems.value.filterNot { it.product.id == productId }
    }

    fun clearRestaurantCart() {
        _cartItems.value = _cartItems.value.filter { it.merchant.merchantType != "restaurant" }
    }

    fun clearGroceryCart() {
        _cartItems.value = _cartItems.value.filter { it.merchant.merchantType == "restaurant" }
    }

    fun updateProfile(fullName: String, phone: String, lang: String, city: String, activeRole: String) {
        viewModelScope.launch {
            customerRepo.updateProfilePreferences(fullName, phone, lang, city, activeRole)
                .onSuccess { _statusBanner.value = "Profile & role updated." }
                .onFailure { _statusBanner.value = it.localizedMessage }
        }
    }

    fun requestRide(
        customerName: String,
        vehicleType: String,
        pickup: String,
        destination: String,
        distanceKm: Double,
        fareKes: Long,
        paymentMethod: String,
        mpesaPhone: String,
        scheduledTime: String?
    ) {
        viewModelScope.launch {
            customerRepo.createRideRequest(
                customerName, vehicleType, pickup, destination, distanceKm, fareKes, paymentMethod, mpesaPhone, scheduledTime
            ).onSuccess {
                _statusBanner.value = "Ride requested! Searching nearby ${vehicleType.uppercase()} drivers."
            }.onFailure {
                _statusBanner.value = it.localizedMessage
            }
        }
    }

    fun cancelRide(rideId: String) {
        viewModelScope.launch {
            customerRepo.cancelRide(rideId)
                .onSuccess { _statusBanner.value = "Ride cancelled." }
                .onFailure { _statusBanner.value = it.localizedMessage }
        }
    }

    fun checkoutFoodOrders(customerName: String, address: String, instructions: String, paymentMethod: String, mpesaPhone: String) {
        viewModelScope.launch {
            customerRepo.placeMultiRestaurantFoodOrders(
                customerName, address, instructions, paymentMethod, mpesaPhone, _cartItems.value
            ).onSuccess { ids ->
                clearRestaurantCart()
                _statusBanner.value = "Created ${ids.size} separate restaurant order(s)!"
            }.onFailure {
                _statusBanner.value = it.localizedMessage
            }
        }
    }

    fun checkoutGroceryOrders(customerName: String, address: String, coupon: String, discountKes: Long, paymentMethod: String, mpesaPhone: String) {
        viewModelScope.launch {
            customerRepo.placeGroceryOrders(
                customerName, address, coupon, discountKes, paymentMethod, mpesaPhone, _cartItems.value
            ).onSuccess { ids ->
                clearGroceryCart()
                _statusBanner.value = "Placed ${ids.size} grocery order(s)!"
            }.onFailure {
                _statusBanner.value = it.localizedMessage
            }
        }
    }

    fun submitShoppingRequest(customerName: String, store: String, items: String, brands: String, capKes: Long, instructions: String) {
        viewModelScope.launch {
            customerRepo.createShoppingRequest(customerName, store, items, brands, capKes, instructions)
                .onSuccess { _statusBanner.value = "Personal shopper request posted (Cap: KES $capKes)." }
                .onFailure { _statusBanner.value = it.localizedMessage }
        }
    }

    fun respondToBudgetApproval(requestId: String, approve: Boolean) {
        viewModelScope.launch {
            customerRepo.respondToShoppingBudgetApproval(requestId, approve)
                .onSuccess { _statusBanner.value = if (approve) "Budget change approved." else "Request cancelled." }
                .onFailure { _statusBanner.value = it.localizedMessage }
        }
    }

    fun bookParcel(
        senderName: String,
        recipientName: String,
        recipientPhone: String,
        pickup: String,
        destination: String,
        category: String,
        description: String,
        weightKg: Double,
        urgency: String,
        fragile: Boolean,
        fareKes: Long,
        paymentMethod: String,
        mpesaPhone: String
    ) {
        viewModelScope.launch {
            customerRepo.createParcelOrder(
                senderName, recipientName, recipientPhone, pickup, destination,
                category, description, weightKg, urgency, fragile, fareKes, paymentMethod, mpesaPhone
            ).onSuccess {
                _statusBanner.value = "Parcel booked! OTP sent to your Activity tab."
            }.onFailure {
                _statusBanner.value = it.localizedMessage
            }
        }
    }

    fun bookCourierShipment(
        businessName: String,
        serviceKind: String,
        pickup: String,
        stopsSummary: String,
        stopCount: Int,
        billingMode: String,
        totalKes: Long,
        mpesaPhone: String
    ) {
        viewModelScope.launch {
            customerRepo.createCourierShipment(
                businessName, serviceKind, pickup, stopsSummary, stopCount, billingMode, totalKes, mpesaPhone
            ).onSuccess { tracking ->
                _statusBanner.value = "Courier shipment $tracking booked!"
            }.onFailure {
                _statusBanner.value = it.localizedMessage
            }
        }
    }

    fun submitTicket(name: String, category: String, orderId: String, description: String) {
        viewModelScope.launch {
            customerRepo.submitSupportTicket(name, category, orderId, description)
                .onSuccess { _statusBanner.value = "Support ticket opened." }
                .onFailure { _statusBanner.value = it.localizedMessage }
        }
    }

    fun markNotificationRead(id: String) {
        viewModelScope.launch { customerRepo.markNotificationRead(id) }
    }

    // AI Assistant actions
    fun askAiConcierge(prompt: String) {
        viewModelScope.launch {
            _aiChatState.value = UiState.Loading
            try {
                aiAssistant.askSupportStream(prompt).collect { reply ->
                    _aiChatState.value = UiState.Success(reply)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _aiChatState.value = UiState.Error(e.localizedMessage ?: "AI assistant unavailable.")
            }
        }
    }

    fun interpretShoppingNotesWithAi(rawNotes: String, store: String) {
        viewModelScope.launch {
            _aiShoppingPlanState.value = UiState.Loading
            aiAssistant.interpretShoppingList(rawNotes, store)
                .onSuccess { _aiShoppingPlanState.value = UiState.Success(it) }
                .onFailure { _aiShoppingPlanState.value = UiState.Error(it.localizedMessage ?: "Failed to parse shopping list.") }
        }
    }

    // Rider & Driver operations
    fun submitRiderApplication(
        fullName: String, phone: String, vehicleType: String, plate: String,
        model: String, nationalId: String, licence: String, insurance: String,
        nokName: String, nokPhone: String, mpesaPhone: String, zone: String
    ) {
        viewModelScope.launch {
            opsRepo.submitRiderOnboarding(
                fullName, phone, vehicleType, plate, model, nationalId, licence, insurance, nokName, nokPhone, mpesaPhone, zone
            ).onSuccess {
                _statusBanner.value = "Rider application submitted for admin verification."
            }.onFailure {
                _statusBanner.value = it.localizedMessage
            }
        }
    }

    fun toggleRiderOnline(online: Boolean, zone: String) {
        viewModelScope.launch {
            opsRepo.toggleRiderOnline(online, zone)
                .onSuccess { _statusBanner.value = if (online) "You are now ONLINE for dispatch." else "You are now OFFLINE." }
                .onFailure { _statusBanner.value = it.localizedMessage }
        }
    }

    fun acceptRideJob(rideId: String, driverName: String, plate: String) {
        viewModelScope.launch {
            opsRepo.acceptRide(rideId, driverName, plate)
                .onSuccess { _statusBanner.value = "Ride accepted! Navigate to pickup." }
                .onFailure { _statusBanner.value = it.localizedMessage }
        }
    }

    fun updateRideProgress(rideId: String, status: String) {
        viewModelScope.launch {
            opsRepo.updateRideStatus(rideId, status)
                .onSuccess { _statusBanner.value = "Ride marked $status." }
                .onFailure { _statusBanner.value = it.localizedMessage }
        }
    }

    fun acceptFoodJob(orderId: String) {
        viewModelScope.launch {
            opsRepo.acceptFoodDelivery(orderId)
                .onSuccess { _statusBanner.value = "Food delivery assigned to you." }
                .onFailure { _statusBanner.value = it.localizedMessage }
        }
    }

    fun acceptParcelJob(parcelId: String) {
        viewModelScope.launch {
            opsRepo.acceptParcel(parcelId)
                .onSuccess { _statusBanner.value = "Parcel job accepted." }
                .onFailure { _statusBanner.value = it.localizedMessage }
        }
    }

    fun requestWithdrawal(name: String, mpesaPhone: String, amountKes: Long) {
        viewModelScope.launch {
            opsRepo.requestRiderWithdrawal(name, mpesaPhone, amountKes)
                .onSuccess { _statusBanner.value = "Withdrawal request (KES $amountKes) sent for finance approval." }
                .onFailure { _statusBanner.value = it.localizedMessage }
        }
    }

    // Merchant operations
    fun registerMerchantStore(name: String, type: String, category: String, zone: String, hours: String, feeKes: Long, etaMins: Long) {
        viewModelScope.launch {
            opsRepo.registerMerchant(name, type, category, zone, hours, feeKes, etaMins)
                .onSuccess { _statusBanner.value = "Merchant store registered!" }
                .onFailure { _statusBanner.value = it.localizedMessage }
        }
    }

    fun addProductToStore(merchantId: String, title: String, desc: String, category: String, priceKes: Long, stock: Long) {
        viewModelScope.launch {
            opsRepo.addMerchantProduct(merchantId, title, desc, category, priceKes, stock)
                .onSuccess { _statusBanner.value = "Added $title to store catalog." }
                .onFailure { _statusBanner.value = it.localizedMessage }
        }
    }

    fun updateMerchantOrder(orderId: String, status: String, prepMinutes: Long) {
        viewModelScope.launch {
            opsRepo.updateMerchantOrderStatus(orderId, status, prepMinutes)
                .onSuccess { _statusBanner.value = "Order updated to $status." }
                .onFailure { _statusBanner.value = it.localizedMessage }
        }
    }

    // Admin operations
    fun adminInitializeMarketplace() {
        viewModelScope.launch {
            opsRepo.adminInitializeKenyanMarketplace()
                .onSuccess { _statusBanner.value = "Kenyan marketplace, menus & pricing rules seeded in Firestore!" }
                .onFailure { _statusBanner.value = it.localizedMessage }
        }
    }

    fun adminApproveRider(riderId: String, approve: Boolean) {
        viewModelScope.launch {
            opsRepo.adminApproveRider(riderId, approve)
                .onSuccess { _statusBanner.value = if (approve) "Rider approved!" else "Rider suspended." }
                .onFailure { _statusBanner.value = it.localizedMessage }
        }
    }

    fun adminSavePricingRule(
        serviceType: String, baseFare: Long, perKm: Long, minFare: Long, peak: Double, comm: Double, cancelFee: Long
    ) {
        viewModelScope.launch {
            opsRepo.adminUpdatePricingRule(serviceType, baseFare, perKm, minFare, peak, comm, cancelFee)
                .onSuccess { _statusBanner.value = "Pricing rule saved & logged to audit_logs." }
                .onFailure { _statusBanner.value = it.localizedMessage }
        }
    }

    fun adminCreatePromo(code: String, title: String, discountKes: Long, minOrderKes: Long) {
        viewModelScope.launch {
            opsRepo.adminCreatePromotion(code, title, discountKes, minOrderKes)
                .onSuccess { _statusBanner.value = "Promo $code published." }
                .onFailure { _statusBanner.value = it.localizedMessage }
        }
    }
}
