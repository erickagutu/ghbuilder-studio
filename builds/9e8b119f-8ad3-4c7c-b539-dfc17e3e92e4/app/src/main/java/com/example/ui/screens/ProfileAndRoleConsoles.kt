package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Emergency
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Store
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.formatKes
import com.example.model.AppRole
import com.example.model.FoodOrder
import com.example.model.Merchant
import com.example.model.ParcelOrder
import com.example.model.RideRequest
import com.example.model.RiderProfile
import com.example.model.UiState
import com.example.model.UserAccount
import com.example.ui.theme.MpesaGreen
import com.example.ui.theme.TembezaRed
import com.example.ui.theme.TembezaRedContainer

@Composable
fun ProfileAndRolesScreen(
    user: UserAccount?,
    isBootstrappedAdmin: Boolean,
    onSaveProfile: (fullName: String, phone: String, lang: String, city: String, activeRole: String) -> Unit,
    onSubmitDeletionRequest: (name: String, category: String, orderId: String, description: String) -> Unit,
    onOpenRiderConsole: () -> Unit,
    onOpenMerchantPortal: () -> Unit,
    onOpenAdminConsole: () -> Unit,
    onSignOut: () -> Unit
) {
    var fullName by remember(user) { mutableStateOf(user?.fullName ?: "") }
    var phone by remember(user) { mutableStateOf(user?.phoneNumber ?: "+2547") }
    var city by remember(user) { mutableStateOf(user?.city ?: "Nairobi") }
    var lang by remember(user) { mutableStateOf(user?.preferredLanguage ?: "en") }
    var activeRole by remember(user) { mutableStateOf(user?.activeRole ?: "customer") }
    var showLegalDialog by remember { mutableStateOf(false) }

    val approvedRoles = user?.approvedRoles ?: listOf("customer")
    val showAdminCard = isBootstrappedAdmin || "admin" in approvedRoles

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Profile & Role Switcher", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "${user?.email ?: ""} • Status: ${user?.accountStatus ?: "active"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Active Role Mode", style = MaterialTheme.typography.titleMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(AppRole.entries) { role ->
                            val isApproved = role.key in approvedRoles || (role == AppRole.ADMIN && isBootstrappedAdmin)
                            FilterChip(
                                selected = activeRole == role.key,
                                enabled = isApproved,
                                onClick = {
                                    activeRole = role.key
                                    onSaveProfile(fullName, phone, lang, city, role.key)
                                },
                                label = { Text(if (isApproved) role.label else "${role.label} (Locked)") }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { fullName = it },
                        label = { Text("Full Name") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("Kenyan Mobile (+254...)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = city,
                        onValueChange = { city = it },
                        label = { Text("Operating City") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = lang == "en", onClick = { lang = "en" }, label = { Text("English") })
                        FilterChip(selected = lang == "sw", onClick = { lang = "sw" }, label = { Text("Kiswahili") })
                    }
                    Button(
                        onClick = { onSaveProfile(fullName, phone, lang, city, activeRole) },
                        enabled = fullName.trim().length >= 2,
                        colors = ButtonDefaults.buttonColors(containerColor = TembezaRed),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("save_profile_btn")
                    ) { Text("Save Profile & Language") }
                }
            }
        }

        item {
            Text("Operational Consoles", style = MaterialTheme.typography.titleMedium)
        }

        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenRiderConsole).testTag("open_rider_console_card")
            ) {
                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.TwoWheeler, contentDescription = null, tint = TembezaRed)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Rider & Driver Console", style = MaterialTheme.typography.titleSmall)
                        Text("KYC onboarding, online dispatch, active trips & M-Pesa payouts", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenMerchantPortal).testTag("open_merchant_portal_card")
            ) {
                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Store, contentDescription = null, tint = MpesaGreen)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Merchant & Restaurant Portal", style = MaterialTheme.typography.titleSmall)
                        Text("Register Kenyan store, publish products & accept incoming orders", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        if (showAdminCard) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = TembezaRedContainer),
                    modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenAdminConsole).testTag("open_admin_console_card")
                ) {
                    Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = TembezaRed)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Admin & Integrations Console", style = MaterialTheme.typography.titleSmall, color = TembezaRed)
                            Text("Approve riders, edit KES pricing rules, view audit logs & external provider status", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().clickable { showLegalDialog = true }.testTag("open_legal_dpa_card")
            ) {
                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Gavel, contentDescription = null)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Kenya DPA 2019 & Legal Policies", style = MaterialTheme.typography.titleSmall)
                        Text("Terms, Privacy, Rider/Merchant Agreements, Prohibited Items & Account Deletion", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        item {
            OutlinedButton(
                onClick = onSignOut,
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Sign Out")
            }
        }
    }

    if (showLegalDialog) {
        AlertDialog(
            onDismissRequest = { showLegalDialog = false },
            title = { Text("Legal, Compliance & Kenya DPA 2019") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("• Terms of Service & Cancellation Policy: Customers may cancel unaccepted rides without fee; verified cancellations follow KES pricing rules.", style = MaterialTheme.typography.bodySmall)
                    Text("• Privacy (Kenya Data Protection Act, 2019): Personal phone, ID & GPS records are encrypted in transit and processed strictly for dispatch, M-Pesa verification & regulatory compliance.", style = MaterialTheme.typography.bodySmall)
                    Text("• Rider & Merchant Agreements: Verification KYC (National ID, NTSA Licence, Insurance) is mandatory before dispatch.", style = MaterialTheme.typography.bodySmall)
                    Text("• Prohibited Items: Weapons, explosives, narcotics, cash bulk currency, and illegal goods are strictly banned.", style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                TextButton(onClick = { showLegalDialog = false }) { Text("Close") }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        onSubmitDeletionRequest(
                            user?.fullName ?: "Member",
                            "General",
                            "",
                            "Request account deactivation & Kenya DPA 2019 personal data deletion review."
                        )
                        showLegalDialog = false
                    }
                ) { Text("Request Account Deletion", color = TembezaRed) }
            }
        )
    }
}

@Composable
fun RiderDriverConsoleScreen(
    user: UserAccount?,
    gpsLabel: String,
    riderProfileState: UiState<RiderProfile?>,
    availableRidesState: UiState<List<RideRequest>>,
    assignedRidesState: UiState<List<RideRequest>>,
    readyFoodState: UiState<List<FoodOrder>>,
    availableParcelsState: UiState<List<ParcelOrder>>,
    onSubmitApplication: (
        fullName: String, phone: String, vehicleType: String, plate: String, model: String,
        nationalId: String, licence: String, insurance: String, nokName: String, nokPhone: String,
        mpesaPhone: String, zone: String
    ) -> Unit,
    onToggleOnline: (Boolean, String) -> Unit,
    onAcceptRide: (rideId: String, driverName: String, plate: String) -> Unit,
    onUpdateRideProgress: (rideId: String, status: String) -> Unit,
    onAcceptFood: (String) -> Unit,
    onAcceptParcel: (String) -> Unit,
    onRequestWithdrawal: (name: String, mpesaPhone: String, amountKes: Long) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val riderProfile = (riderProfileState as? UiState.Success)?.data

    var fullName by remember(user) { mutableStateOf(user?.fullName ?: "") }
    var phone by remember(user) { mutableStateOf(user?.phoneNumber?.ifBlank { "+254712345678" } ?: "+254712345678") }
    var vehicleType by remember { mutableStateOf("boda") }
    var plateNumber by remember { mutableStateOf("") }
    var vehicleModel by remember { mutableStateOf("") }
    var nationalId by remember { mutableStateOf("") }
    var licence by remember { mutableStateOf("") }
    var insurance by remember { mutableStateOf("") }
    var nokName by remember { mutableStateOf("") }
    var nokPhone by remember { mutableStateOf("") }
    var mpesaPayout by remember(user) { mutableStateOf(user?.phoneNumber?.ifBlank { "+254712345678" } ?: "+254712345678") }
    var withdrawAmount by remember { mutableStateOf("500") }

    Scaffold(
        topBar = {
            TembezaModuleTopBar(
                title = "Rider & Driver Console",
                subtitle = "Nairobi Dispatch, KYC & M-Pesa B2C Payouts",
                onBack = onBack
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                OutlinedButton(
                    onClick = { launchProtectedDialer(context, "999") },
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Default.Emergency, contentDescription = null, tint = TembezaRed)
                    Spacer(Modifier.width(8.dp))
                    Text("SOS Emergency Support (Dial 999)", color = TembezaRed)
                }
            }

            if (riderProfile == null) {
                item {
                    Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Rider / Driver KYC Onboarding", style = MaterialTheme.typography.titleMedium)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(selected = vehicleType == "boda", onClick = { vehicleType = "boda" }, label = { Text("Boda") })
                                FilterChip(selected = vehicleType == "car", onClick = { vehicleType = "car" }, label = { Text("Car") })
                                FilterChip(selected = vehicleType == "van", onClick = { vehicleType = "van" }, label = { Text("Van") })
                            }
                            OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("Full Legal Name") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                            OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone (+254...)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                            OutlinedTextField(value = plateNumber, onValueChange = { plateNumber = it }, label = { Text("Number Plate (e.g., KMFA 123B)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                            OutlinedTextField(value = vehicleModel, onValueChange = { vehicleModel = it }, label = { Text("Vehicle Make & Model") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                            OutlinedTextField(value = nationalId, onValueChange = { nationalId = it }, label = { Text("Kenya National ID") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                            OutlinedTextField(value = licence, onValueChange = { licence = it }, label = { Text("NTSA Driving Licence") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                            OutlinedTextField(value = insurance, onValueChange = { insurance = it }, label = { Text("PSV / Comprehensive Insurance") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                            OutlinedTextField(value = nokName, onValueChange = { nokName = it }, label = { Text("Next of Kin Name") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                            OutlinedTextField(value = nokPhone, onValueChange = { nokPhone = it }, label = { Text("Next of Kin Phone") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                            OutlinedTextField(value = mpesaPayout, onValueChange = { mpesaPayout = it }, label = { Text("M-Pesa Payout Phone") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                            Button(
                                onClick = {
                                    onSubmitApplication(
                                        fullName, phone, vehicleType, plateNumber, vehicleModel,
                                        nationalId, licence, insurance, nokName, nokPhone, mpesaPayout, gpsLabel
                                    )
                                },
                                enabled = fullName.trim().length >= 2 && phone.trim().length >= 7 && plateNumber.trim().length >= 3,
                                colors = ButtonDefaults.buttonColors(containerColor = TembezaRed),
                                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("submit_rider_kyc_btn")
                            ) { Text("Submit KYC Application") }
                        }
                    }
                }
            } else {
                item {
                    Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.padding(16.dp).fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${riderProfile.fullName} • ${riderProfile.plateNumber}", style = MaterialTheme.typography.titleMedium)
                                Text("Verification: ${riderProfile.onboardingStatus.uppercase()} • ${riderProfile.currentZone}", style = MaterialTheme.typography.bodySmall)
                            }
                            Switch(
                                checked = riderProfile.online,
                                enabled = riderProfile.onboardingStatus == "approved",
                                onCheckedChange = { onToggleOnline(it, gpsLabel) }
                            )
                        }
                    }
                }

                val assigned = (assignedRidesState as? UiState.Success)?.data.orEmpty().filter { it.status !in listOf("completed", "cancelled") }
                if (assigned.isNotEmpty()) {
                    item { Text("My Active Assigned Rides", style = MaterialTheme.typography.titleMedium) }
                    items(assigned, key = { "my_ride_${it.id}" }) { ride ->
                        Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${ride.customerName} • ${formatKes(ride.estimatedFareKes)}", style = MaterialTheme.typography.titleSmall)
                                    StatusPill(ride.status)
                                }
                                Text("${ride.pickupAddress} -> ${ride.destinationAddress}", style = MaterialTheme.typography.bodySmall)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (ride.status == "matched") {
                                        OutlinedButton(onClick = { onUpdateRideProgress(ride.id, "arrived") }) { Text("Arrived") }
                                    }
                                    if (ride.status == "arrived" || ride.status == "matched") {
                                        Button(onClick = { onUpdateRideProgress(ride.id, "in_progress") }) { Text("Start Trip") }
                                    }
                                    if (ride.status == "in_progress") {
                                        Button(
                                            onClick = { onUpdateRideProgress(ride.id, "completed") },
                                            colors = ButtonDefaults.buttonColors(containerColor = MpesaGreen)
                                        ) { Text("Complete") }
                                    }
                                }
                            }
                        }
                    }
                }

                val availRides = (availableRidesState as? UiState.Success)?.data.orEmpty()
                item { Text("Open Ride Requests (${availRides.size})", style = MaterialTheme.typography.titleMedium) }
                items(availRides, key = { "open_ride_${it.id}" }) { ride ->
                    Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${ride.vehicleType.uppercase()} • ${formatKes(ride.estimatedFareKes)}", style = MaterialTheme.typography.titleSmall)
                                Text("${ride.pickupAddress} -> ${ride.destinationAddress}", style = MaterialTheme.typography.bodySmall)
                            }
                            Button(
                                onClick = { onAcceptRide(ride.id, riderProfile.fullName, riderProfile.plateNumber) },
                                enabled = riderProfile.onboardingStatus == "approved",
                                colors = ButtonDefaults.buttonColors(containerColor = TembezaRed)
                            ) { Text("Accept") }
                        }
                    }
                }

                val readyFood = (readyFoodState as? UiState.Success)?.data.orEmpty()
                if (readyFood.isNotEmpty()) {
                    item { Text("Ready Food Deliveries (${readyFood.size})", style = MaterialTheme.typography.titleMedium) }
                    items(readyFood, key = { "food_job_${it.id}" }) { order ->
                        Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${order.merchantName} -> ${order.deliveryAddress}", style = MaterialTheme.typography.titleSmall)
                                    Text("Delivery Fee ${formatKes(order.deliveryFeeKes)}", style = MaterialTheme.typography.bodySmall)
                                }
                                Button(
                                    onClick = { onAcceptFood(order.id) },
                                    enabled = riderProfile.onboardingStatus == "approved"
                                ) { Text("Deliver") }
                            }
                        }
                    }
                }

                val openParcels = (availableParcelsState as? UiState.Success)?.data.orEmpty()
                if (openParcels.isNotEmpty()) {
                    item { Text("Open Parcel Jobs (${openParcels.size})", style = MaterialTheme.typography.titleMedium) }
                    items(openParcels, key = { "parcel_job_${it.id}" }) { parcel ->
                        Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${parcel.parcelCategory} • ${formatKes(parcel.estimatedFareKes)}", style = MaterialTheme.typography.titleSmall)
                                    Text("${parcel.pickupAddress} -> ${parcel.destinationAddress}", style = MaterialTheme.typography.bodySmall)
                                }
                                Button(
                                    onClick = { onAcceptParcel(parcel.id) },
                                    enabled = riderProfile.onboardingStatus == "approved"
                                ) { Text("Accept") }
                            }
                        }
                    }
                }

                item {
                    Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Request M-Pesa B2C Payout", style = MaterialTheme.typography.titleMedium)
                            OutlinedTextField(
                                value = withdrawAmount,
                                onValueChange = { withdrawAmount = it.filter(Char::isDigit) },
                                label = { Text("Amount (KES)") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )
                            Button(
                                onClick = {
                                    val amt = withdrawAmount.toLongOrNull() ?: 500L
                                    onRequestWithdrawal(riderProfile.fullName, riderProfile.mpesaPayoutPhone.ifBlank { phone }, amt)
                                },
                                enabled = (withdrawAmount.toLongOrNull() ?: 0L) in 100L..500000L,
                                colors = ButtonDefaults.buttonColors(containerColor = MpesaGreen),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) { Text("Submit Withdrawal Request") }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MerchantPortalScreen(
    gpsLabel: String,
    ownedMerchantsState: UiState<List<Merchant>>,
    merchantOrdersState: UiState<List<FoodOrder>>,
    onRegisterMerchant: (name: String, type: String, category: String, zone: String, hours: String, feeKes: Long, etaMins: Long) -> Unit,
    onAddProduct: (merchantId: String, title: String, desc: String, category: String, priceKes: Long, stock: Long) -> Unit,
    onUpdateOrderStatus: (orderId: String, status: String, prepMins: Long) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val ownedMerchants = (ownedMerchantsState as? UiState.Success)?.data.orEmpty()
    val incomingOrders = (merchantOrdersState as? UiState.Success)?.data.orEmpty()

    var storeName by remember { mutableStateOf("") }
    var storeType by remember { mutableStateOf("restaurant") }
    var storeCategory by remember { mutableStateOf("Kenyan Grill & Dishes") }
    var storeZone by remember(gpsLabel) { mutableStateOf(gpsLabel.take(40)) }
    var deliveryFee by remember { mutableStateOf("150") }

    var selectedStoreId by remember(ownedMerchants) { mutableStateOf(ownedMerchants.firstOrNull()?.id ?: "") }
    var prodTitle by remember { mutableStateOf("") }
    var prodDesc by remember { mutableStateOf("") }
    var prodPrice by remember { mutableStateOf("450") }

    Scaffold(
        topBar = {
            TembezaModuleTopBar(
                title = "Merchant & Restaurant Portal",
                subtitle = "Catalog Management & Incoming Orders",
                onBack = onBack
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Register Kenyan Store", style = MaterialTheme.typography.titleMedium)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(listOf("restaurant", "supermarket", "grocery", "pharmacy", "retail")) { t ->
                                FilterChip(selected = storeType == t, onClick = { storeType = t }, label = { Text(t.uppercase()) })
                            }
                        }
                        OutlinedTextField(value = storeName, onValueChange = { storeName = it }, label = { Text("Business Name") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        OutlinedTextField(value = storeCategory, onValueChange = { storeCategory = it }, label = { Text("Category") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        OutlinedTextField(value = storeZone, onValueChange = { storeZone = it }, label = { Text("Zone / Neighbourhood") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        OutlinedTextField(value = deliveryFee, onValueChange = { deliveryFee = it.filter(Char::isDigit) }, label = { Text("Delivery Fee (KES)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        Button(
                            onClick = {
                                onRegisterMerchant(storeName, storeType, storeCategory, storeZone, "08:00 - 22:00", deliveryFee.toLongOrNull() ?: 150L, 30L)
                                storeName = ""
                            },
                            enabled = storeName.trim().length >= 2,
                            colors = ButtonDefaults.buttonColors(containerColor = TembezaRed),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) { Text("Register Store") }
                    }
                }
            }

            if (ownedMerchants.isNotEmpty()) {
                item {
                    Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Add Menu / Product Item", style = MaterialTheme.typography.titleMedium)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(ownedMerchants, key = { it.id }) { m ->
                                    FilterChip(
                                        selected = selectedStoreId == m.id,
                                        onClick = { selectedStoreId = m.id },
                                        label = { Text("${m.businessName} (${m.verificationStatus})") }
                                    )
                                }
                            }
                            OutlinedTextField(value = prodTitle, onValueChange = { prodTitle = it }, label = { Text("Item Title") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                            OutlinedTextField(value = prodDesc, onValueChange = { prodDesc = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = prodPrice, onValueChange = { prodPrice = it.filter(Char::isDigit) }, label = { Text("Price (KES)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                            Button(
                                onClick = {
                                    onAddProduct(selectedStoreId, prodTitle, prodDesc, "Featured", prodPrice.toLongOrNull() ?: 300L, 25L)
                                    prodTitle = ""
                                    prodDesc = ""
                                },
                                enabled = selectedStoreId.isNotBlank() && prodTitle.trim().length >= 2,
                                colors = ButtonDefaults.buttonColors(containerColor = MpesaGreen),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) { Text("Publish Item to Store") }
                        }
                    }
                }
            }

            item { Text("Incoming Food Orders (${incomingOrders.size})", style = MaterialTheme.typography.titleMedium) }
            items(incomingOrders, key = { it.id }) { order ->
                Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${order.merchantName} • ${formatKes(order.totalKes)}", style = MaterialTheme.typography.titleSmall)
                            StatusPill(order.status)
                        }
                        Text("${order.customerName}: ${order.itemsSummary}", style = MaterialTheme.typography.bodySmall)
                        if (order.status == "placed" || order.status == "accepted") {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (order.status == "placed") {
                                    Button(onClick = { onUpdateOrderStatus(order.id, "accepted", 20L) }) { Text("Accept") }
                                    OutlinedButton(onClick = { onUpdateOrderStatus(order.id, "rejected", 20L) }) { Text("Reject") }
                                }
                                Button(
                                    onClick = { onUpdateOrderStatus(order.id, "preparing", 20L) },
                                    colors = ButtonDefaults.buttonColors(containerColor = MpesaGreen)
                                ) { Text("Ready / Preparing") }
                            }
                        }
                    }
                }
            }
        }
    }
}
