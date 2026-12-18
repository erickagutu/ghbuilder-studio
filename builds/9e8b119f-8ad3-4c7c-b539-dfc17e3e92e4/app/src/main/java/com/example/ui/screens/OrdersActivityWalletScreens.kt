package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.formatKes
import com.example.model.AppNotification
import com.example.model.CourierShipment
import com.example.model.FoodOrder
import com.example.model.GroceryOrder
import com.example.model.ParcelOrder
import com.example.model.PaymentRecord
import com.example.model.Promotion
import com.example.model.RideRequest
import com.example.model.ShoppingRequest
import com.example.model.SupportTicket
import com.example.model.UiState
import com.example.model.UserAccount
import com.example.model.Wallet
import com.example.ui.theme.MpesaGreen
import com.example.ui.theme.TembezaBlack
import com.example.ui.theme.TembezaGold
import com.example.ui.theme.TembezaGoldContainer
import com.example.ui.theme.TembezaOnGoldContainer
import com.example.ui.theme.TembezaRed

@Composable
fun OrdersHubScreen(
    ridesState: UiState<List<RideRequest>>,
    foodOrdersState: UiState<List<FoodOrder>>,
    groceryOrdersState: UiState<List<GroceryOrder>>,
    shoppingRequestsState: UiState<List<ShoppingRequest>>,
    parcelsState: UiState<List<ParcelOrder>>,
    courierShipmentsState: UiState<List<CourierShipment>>,
    onCancelRide: (String) -> Unit,
    onRespondShoppingBudget: (requestId: String, approve: Boolean) -> Unit
) {
    val filters = listOf("All", "Rides", "Food", "Grocery", "Shopper", "Parcels", "Courier")
    var selectedFilter by remember { mutableStateOf("All") }

    val rides = (ridesState as? UiState.Success)?.data.orEmpty()
    val foodOrders = (foodOrdersState as? UiState.Success)?.data.orEmpty()
    val groceryOrders = (groceryOrdersState as? UiState.Success)?.data.orEmpty()
    val shopping = (shoppingRequestsState as? UiState.Success)?.data.orEmpty()
    val parcels = (parcelsState as? UiState.Success)?.data.orEmpty()
    val couriers = (courierShipmentsState as? UiState.Success)?.data.orEmpty()

    val isLoading = ridesState is UiState.Loading || foodOrdersState is UiState.Loading

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("My Orders & Live Tracking", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "Real-time Firestore updates across Rides, Food, Groceries, Shopper, Parcels & Courier",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(filters) { label ->
                    FilterChip(
                        selected = selectedFilter == label,
                        onClick = { selectedFilter = label },
                        label = { Text(label) },
                        modifier = Modifier.testTag("orders_filter_${label.lowercase()}")
                    )
                }
            }
        }

        if (isLoading) {
            item {
                Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
        }

        if (selectedFilter == "All" || selectedFilter == "Rides") {
            items(rides, key = { "ride_${it.id}" }) { ride ->
                Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("RIDE • ${ride.vehicleType.uppercase()}", style = MaterialTheme.typography.labelLarge, color = TembezaRed)
                            StatusPill(ride.status)
                        }
                        Text("${ride.pickupAddress} -> ${ride.destinationAddress}", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "${formatKes(ride.estimatedFareKes)} • ${ride.paymentMethod.uppercase()} (${ride.paymentStatus})",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (ride.driverName.isNotBlank()) {
                            Text("Driver: ${ride.driverName} (${ride.vehiclePlate})", style = MaterialTheme.typography.bodySmall, color = MpesaGreen)
                        }
                        if (ride.status == "requested") {
                            OutlinedButton(
                                onClick = { onCancelRide(ride.id) },
                                modifier = Modifier.testTag("orders_cancel_ride_${ride.id}")
                            ) { Text("Cancel Ride") }
                        }
                    }
                }
            }
        }

        if (selectedFilter == "All" || selectedFilter == "Food") {
            items(foodOrders, key = { "food_${it.id}" }) { order ->
                Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("FOOD • ${order.merchantName}", style = MaterialTheme.typography.labelLarge, color = TembezaRed)
                            StatusPill(order.status)
                        }
                        Text("Order #${order.id.take(6).uppercase()} • ${order.itemsSummary}", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Total ${formatKes(order.totalKes)} (Delivery ${formatKes(order.deliveryFeeKes)}) • Prep ${order.prepMinutes}m",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text("Delivery OTP: ${order.otpCode} • To: ${order.deliveryAddress}", style = MaterialTheme.typography.labelMedium, color = MpesaGreen)
                    }
                }
            }
        }

        if (selectedFilter == "All" || selectedFilter == "Grocery") {
            items(groceryOrders, key = { "grocery_${it.id}" }) { order ->
                Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("GROCERY • ${order.merchantName}", style = MaterialTheme.typography.labelLarge, color = MpesaGreen)
                            StatusPill(order.status)
                        }
                        Text(order.itemsSummary, style = MaterialTheme.typography.titleSmall)
                        Text("Total ${formatKes(order.totalKes)} • ${order.deliveryAddress}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        if (selectedFilter == "All" || selectedFilter == "Shopper") {
            items(shopping, key = { "shop_${it.id}" }) { req ->
                Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("PERSONAL SHOPPER • ${req.preferredStore}", style = MaterialTheme.typography.labelLarge)
                            StatusPill(req.status)
                        }
                        Text(req.itemsList, style = MaterialTheme.typography.bodyMedium)
                        Text("Budget Cap: ${formatKes(req.spendingLimitKes)} • ${req.budgetApprovalStatus}", style = MaterialTheme.typography.bodySmall)
                        if (req.budgetApprovalStatus == "approval_requested") {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { onRespondShoppingBudget(req.id, true) },
                                    colors = ButtonDefaults.buttonColors(containerColor = MpesaGreen)
                                ) { Text("Approve Over-Budget") }
                                OutlinedButton(onClick = { onRespondShoppingBudget(req.id, false) }) {
                                    Text("Reject")
                                }
                            }
                        }
                    }
                }
            }
        }

        if (selectedFilter == "All" || selectedFilter == "Parcels") {
            items(parcels, key = { "parcel_${it.id}" }) { parcel ->
                Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("PARCEL • ${parcel.parcelCategory}", style = MaterialTheme.typography.labelLarge)
                            StatusPill(parcel.status)
                        }
                        Text("To ${parcel.recipientName} (${parcel.recipientPhone})", style = MaterialTheme.typography.titleSmall)
                        Text("${parcel.pickupAddress} -> ${parcel.destinationAddress}", style = MaterialTheme.typography.bodySmall)
                        Text("${formatKes(parcel.estimatedFareKes)} • Delivery OTP: ${parcel.deliveryOtp}", style = MaterialTheme.typography.labelMedium, color = MpesaGreen)
                    }
                }
            }
        }

        if (selectedFilter == "All" || selectedFilter == "Courier") {
            items(couriers, key = { "courier_${it.id}" }) { ship ->
                Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(ship.trackingNumber, style = MaterialTheme.typography.labelLarge, color = TembezaRed)
                            StatusPill(ship.status)
                        }
                        Text("${ship.businessName} • ${ship.stopCount} stop(s)", style = MaterialTheme.typography.titleSmall)
                        Text("${formatKes(ship.estimatedTotalKes)} • Recipient OTP: ${ship.recipientOtp}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        val totalCount = rides.size + foodOrders.size + groceryOrders.size + shopping.size + parcels.size + couriers.size
        if (!isLoading && totalCount == 0) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("No orders or trips yet", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Book a Boda/Car ride, order Kenyan food or groceries, or send a parcel from the Home tab.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ActivitySupportScreen(
    user: UserAccount?,
    notificationsState: UiState<List<AppNotification>>,
    ticketsState: UiState<List<SupportTicket>>,
    onMarkNotificationRead: (String) -> Unit,
    onSubmitTicket: (name: String, category: String, orderId: String, description: String) -> Unit,
    onOpenAiConcierge: () -> Unit
) {
    val notifications = (notificationsState as? UiState.Success)?.data.orEmpty()
    val tickets = (ticketsState as? UiState.Success)?.data.orEmpty()

    var category by remember { mutableStateOf("Ride") }
    var orderId by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Activity & Support", style = MaterialTheme.typography.headlineSmall)
        }

        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = TembezaGoldContainer),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenAiConcierge)
                    .testTag("activity_ai_concierge_card")
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = TembezaOnGoldContainer)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("Ask Tembeza AI Concierge", style = MaterialTheme.typography.titleMedium, color = TembezaOnGoldContainer)
                            Text(
                                "Instant guidance on KES pricing, M-Pesa callbacks, parcels & policy.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TembezaOnGoldContainer
                            )
                        }
                    }
                }
            }
        }

        item {
            Text("Notifications (${notifications.count { !it.read }} unread)", style = MaterialTheme.typography.titleMedium)
        }

        if (notifications.isEmpty()) {
            item {
                Text(
                    "No notifications yet. Booking alerts and OTP codes appear here.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(notifications, key = { it.id }) { notif ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (notif.read) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { if (!notif.read) onMarkNotificationRead(notif.id) }
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (notif.read) Icons.Default.MarkEmailRead else Icons.Default.NotificationsActive,
                            contentDescription = null,
                            tint = if (notif.read) MaterialTheme.colorScheme.onSurfaceVariant else TembezaRed,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(notif.title, style = MaterialTheme.typography.titleSmall)
                            Text(notif.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        item {
            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.SupportAgent, contentDescription = null, tint = TembezaRed)
                        Spacer(Modifier.width(8.dp))
                        Text("Open Customer Support Ticket", style = MaterialTheme.typography.titleMedium)
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(listOf("Ride", "Food", "Grocery", "Parcel", "M-Pesa", "General")) { cat ->
                            FilterChip(
                                selected = category == cat,
                                onClick = { category = cat },
                                label = { Text(cat) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = orderId,
                        onValueChange = { orderId = it },
                        label = { Text("Related Order / Ride ID (Optional)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("Describe your issue") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2
                    )
                    Button(
                        onClick = {
                            onSubmitTicket(user?.fullName ?: "Member", category, orderId.trim(), description.trim())
                            description = ""
                            orderId = ""
                        },
                        enabled = description.trim().length >= 5,
                        colors = ButtonDefaults.buttonColors(containerColor = TembezaRed),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("submit_support_ticket_btn")
                    ) { Text("Submit Support Ticket") }
                }
            }
        }

        if (tickets.isNotEmpty()) {
            item { Text("My Support Tickets", style = MaterialTheme.typography.titleMedium) }
            items(tickets, key = { it.id }) { ticket ->
                Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(ticket.category, style = MaterialTheme.typography.labelLarge, color = TembezaRed)
                            StatusPill(ticket.status)
                        }
                        Text(ticket.description, style = MaterialTheme.typography.bodyMedium)
                        if (ticket.relatedOrderId.isNotBlank()) {
                            Text("Ref: ${ticket.relatedOrderId}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun WalletPaymentsScreen(
    walletState: UiState<Wallet?>,
    paymentsState: UiState<List<PaymentRecord>>,
    promotionsState: UiState<List<Promotion>>
) {
    val wallet = (walletState as? UiState.Success)?.data
    val payments = (paymentsState as? UiState.Success)?.data.orEmpty()
    val promos = (promotionsState as? UiState.Success)?.data.orEmpty().filter { it.active }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Wallet & M-Pesa Ledger", style = MaterialTheme.typography.headlineSmall)
        }

        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = TembezaBlack,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, tint = TembezaGold)
                        Spacer(Modifier.width(8.dp))
                        Text("Tembeza Chap Chap Wallet", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    }
                    Text(
                        text = formatKes(wallet?.balanceKes ?: 0L),
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            "Pending Payout: ${formatKes(wallet?.pendingPayoutKes ?: 0L)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.78f)
                        )
                        Text(
                            "Points: ${wallet?.loyaltyPoints ?: 0L}",
                            style = MaterialTheme.typography.labelMedium,
                            color = TembezaGold
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color.White.copy(alpha = 0.1f)
                    ) {
                        Text(
                            "Safaricom M-Pesa Daraja STK Push & Wallet balances are server-authoritative. Wallet credits update only after verified Cloud Run callbacks.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        }

        if (promos.isNotEmpty()) {
            item { Text("Active Kenya Promotions", style = MaterialTheme.typography.titleMedium) }
            items(promos, key = { it.id }) { promo ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = TembezaGoldContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.ConfirmationNumber, contentDescription = null, tint = TembezaOnGoldContainer)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("${promo.code} • Save ${formatKes(promo.discountKes)}", style = MaterialTheme.typography.titleSmall, color = TembezaOnGoldContainer)
                            Text("${promo.title} (Min ${formatKes(promo.minOrderKes)})", style = MaterialTheme.typography.bodySmall, color = TembezaOnGoldContainer)
                        }
                    }
                }
            }
        }

        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.ReceiptLong, contentDescription = null, tint = MpesaGreen)
                Spacer(Modifier.width(8.dp))
                Text("Payment Intent Ledger (${payments.size})", style = MaterialTheme.typography.titleMedium)
            }
        }

        if (payments.isEmpty()) {
            item {
                Text(
                    "No payment records yet. M-Pesa STK intents, card checkouts, and cash-due trips appear here.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(payments, key = { it.id }) { pay ->
                Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${pay.serviceModule.replace('_', ' ').uppercase()} • ${pay.method.uppercase()}", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${formatKes(pay.amountKes)}${if (pay.phoneNumber.isNotBlank()) " • ${pay.phoneNumber}" else ""}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        StatusPill(pay.status)
                    }
                }
            }
        }
    }
}
