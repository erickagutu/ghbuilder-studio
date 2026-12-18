package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import com.example.integrations.FareEstimator
import com.example.model.ParcelOrder
import com.example.model.PricingRule
import com.example.model.RideRequest
import com.example.model.UiState
import com.example.model.UserAccount
import com.example.ui.theme.MpesaGreen
import com.example.ui.theme.TembezaGoldContainer
import com.example.ui.theme.TembezaRed
import kotlin.math.roundToInt

@Composable
fun RideHailingScreen(
    user: UserAccount?,
    gpsLabel: String,
    pricingRules: List<PricingRule>,
    ridesState: UiState<List<RideRequest>>,
    onDetectLocation: (String) -> Unit,
    onRequestRide: (
        customerName: String,
        vehicleType: String,
        pickup: String,
        destination: String,
        distanceKm: Double,
        fareKes: Long,
        paymentMethod: String,
        mpesaPhone: String,
        scheduledTime: String?
    ) -> Unit,
    onCancelRide: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current

    var vehicleType by remember { mutableStateOf("boda") }
    var pickup by remember(gpsLabel) { mutableStateOf(gpsLabel) }
    var destination by remember { mutableStateOf("") }
    var distanceKm by remember { mutableFloatStateOf(5.0f) }
    var isPeakHour by remember { mutableStateOf(false) }
    var scheduledRide by remember { mutableStateOf(false) }
    var scheduledTime by remember { mutableStateOf("Today 17:30 EAT") }
    var paymentMethod by remember { mutableStateOf("mpesa") }
    var mpesaPhone by remember(user) { mutableStateOf(user?.phoneNumber?.ifBlank { "+254712345678" } ?: "+254712345678") }

    val estimatedFare = remember(vehicleType, distanceKm, pricingRules, isPeakHour) {
        FareEstimator.estimateRideFareKes(vehicleType, distanceKm.toDouble(), pricingRules, isPeakHour)
    }

    Scaffold(
        topBar = {
            TembezaModuleTopBar(
                title = "Ride-Hailing",
                subtitle = "Boda Boda & Car • Kenyan Shillings (KES)",
                onBack = onBack
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Select Ride Type", style = MaterialTheme.typography.titleMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            FilterChip(
                                selected = vehicleType == "boda",
                                onClick = { vehicleType = "boda" },
                                leadingIcon = { Icon(Icons.Default.TwoWheeler, contentDescription = null) },
                                label = { Text("Boda Boda") },
                                modifier = Modifier.weight(1f).testTag("ride_boda_chip")
                            )
                            FilterChip(
                                selected = vehicleType == "car",
                                onClick = { vehicleType = "car" },
                                leadingIcon = { Icon(Icons.Default.DirectionsCar, contentDescription = null) },
                                label = { Text("Tembeza Car") },
                                modifier = Modifier.weight(1f).testTag("ride_car_chip")
                            )
                        }

                        GpsLocationChip(currentLabel = gpsLabel, onLocationDetected = {
                            onDetectLocation(it)
                            pickup = it
                        })

                        OutlinedTextField(
                            value = pickup,
                            onValueChange = { pickup = it },
                            label = { Text("Pickup Location (Kenya)") },
                            modifier = Modifier.fillMaxWidth().testTag("ride_pickup_input"),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = destination,
                            onValueChange = { destination = it },
                            label = { Text("Destination (e.g. Kencom, Westlands, JKIA)") },
                            modifier = Modifier.fillMaxWidth().testTag("ride_destination_input"),
                            singleLine = true
                        )

                        Column {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Estimated Route Distance", style = MaterialTheme.typography.bodySmall)
                                Text("${((distanceKm * 10).roundToInt() / 10.0)} km", style = MaterialTheme.typography.labelLarge)
                            }
                            Slider(
                                value = distanceKm,
                                onValueChange = { distanceKm = it },
                                valueRange = 1f..45f
                            )
                        }

                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Peak-hour pricing simulation", style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = isPeakHour, onCheckedChange = { isPeakHour = it })
                        }

                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Schedule ride for later", style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = scheduledRide, onCheckedChange = { scheduledRide = it })
                        }
                        if (scheduledRide) {
                            OutlinedTextField(
                                value = scheduledTime,
                                onValueChange = { scheduledTime = it },
                                label = { Text("Scheduled Time (EAT)") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )
                        }

                        Text("Payment Method", style = MaterialTheme.typography.titleSmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("mpesa" to "M-Pesa", "cash" to "Cash", "wallet" to "Wallet").forEach { (key, label) ->
                                FilterChip(
                                    selected = paymentMethod == key,
                                    onClick = { paymentMethod = key },
                                    label = { Text(label) }
                                )
                            }
                        }
                        if (paymentMethod == "mpesa") {
                            OutlinedTextField(
                                value = mpesaPhone,
                                onValueChange = { mpesaPhone = it },
                                label = { Text("M-Pesa Phone (+254...)") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = TembezaGoldContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Estimated Fare", style = MaterialTheme.typography.titleSmall)
                                Text(formatKes(estimatedFare), style = MaterialTheme.typography.titleLarge, color = TembezaRed)
                            }
                        }

                        Button(
                            onClick = {
                                onRequestRide(
                                    user?.fullName ?: "Customer",
                                    vehicleType,
                                    pickup,
                                    destination,
                                    (distanceKm * 10).roundToInt() / 10.0,
                                    estimatedFare,
                                    paymentMethod,
                                    mpesaPhone,
                                    if (scheduledRide) scheduledTime else null
                                )
                            },
                            enabled = pickup.isNotBlank() && destination.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = TembezaRed),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("request_ride_button")
                        ) {
                            Text("Request ${if (vehicleType == "car") "Car" else "Boda Boda"} • ${formatKes(estimatedFare)}")
                        }
                    }
                }
            }

            item {
                Text("Your Rides & Live Tracking", style = MaterialTheme.typography.titleMedium)
            }

            when (ridesState) {
                is UiState.Loading -> item { Text("Loading rides...") }
                is UiState.Error -> item { Text(ridesState.message, color = MaterialTheme.colorScheme.error) }
                is UiState.Success -> {
                    val rides = ridesState.data
                    if (rides.isEmpty()) {
                        item {
                            Text(
                                "No ride bookings yet. Enter a destination above to request a ride.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        items(rides, key = { it.id }) { ride ->
                            Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text("${ride.vehicleType.uppercase()} • ${formatKes(ride.estimatedFareKes)}", style = MaterialTheme.typography.titleMedium)
                                        StatusPill(ride.status)
                                    }
                                    Text("From: ${ride.pickupAddress}", style = MaterialTheme.typography.bodySmall)
                                    Text("To: ${ride.destinationAddress}", style = MaterialTheme.typography.bodyMedium)
                                    if (ride.driverName.isNotBlank()) {
                                        Text("Driver: ${ride.driverName} (${ride.vehiclePlate})", style = MaterialTheme.typography.labelMedium, color = MpesaGreen)
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (ride.driverId.isNotBlank()) {
                                            OutlinedButton(onClick = { launchProtectedDialer(context, "+254700000000") }) {
                                                Icon(Icons.Default.Call, contentDescription = null)
                                                Spacer(Modifier.width(6.dp))
                                                Text("Call Driver")
                                            }
                                        }
                                        if (ride.status !in listOf("completed", "cancelled")) {
                                            OutlinedButton(onClick = { onCancelRide(ride.id) }) {
                                                Text("Cancel Ride")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ParcelDeliveryScreen(
    user: UserAccount?,
    gpsLabel: String,
    pricingRules: List<PricingRule>,
    parcelsState: UiState<List<ParcelOrder>>,
    onBookParcel: (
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
    ) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    var recipientName by remember { mutableStateOf("") }
    var recipientPhone by remember { mutableStateOf("+2547") }
    var pickup by remember(gpsLabel) { mutableStateOf(gpsLabel) }
    var destination by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Documents") }
    var description by remember { mutableStateOf("") }
    var weightKg by remember { mutableFloatStateOf(2.0f) }
    var urgency by remember { mutableStateOf("express") }
    var fragileOrOversized by remember { mutableStateOf(false) }
    var paymentMethod by remember { mutableStateOf("mpesa") }
    var mpesaPhone by remember(user) { mutableStateOf(user?.phoneNumber?.ifBlank { "+254712345678" } ?: "+254712345678") }
    var selectedPhotoName by remember { mutableStateOf<String?>(null) }
    var showProhibitedDialog by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            selectedPhotoName = uri.lastPathSegment ?: "parcel_photo.jpg"
        }
    }

    val fareKes = remember(weightKg, urgency, pricingRules) {
        FareEstimator.estimateParcelFareKes(6.5, urgency, weightKg.toDouble(), pricingRules)
    }

    if (showProhibitedDialog) {
        AlertDialog(
            onDismissRequest = { showProhibitedDialog = false },
            title = { Text("Prohibited Parcel Items Policy") },
            text = {
                Text(
                    "Tembeza Chap Chap strictly prohibits firearms, explosives, narcotics, hazardous chemicals, stolen goods, live animals, and undeclared currency. Fragile or oversized parcels require dispatcher approval."
                )
            },
            confirmButton = {
                TextButton(onClick = { showProhibitedDialog = false }) { Text("Understood") }
            }
        )
    }

    Scaffold(
        topBar = {
            TembezaModuleTopBar(
                title = "Parcel Delivery",
                subtitle = "On-Demand Boda Express • OTP Verified",
                onBack = onBack
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Send a Parcel", style = MaterialTheme.typography.titleMedium)
                            TextButton(onClick = { showProhibitedDialog = true }) {
                                Icon(Icons.Default.Info, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text("Prohibited Items")
                            }
                        }

                        OutlinedTextField(
                            value = recipientName,
                            onValueChange = { recipientName = it },
                            label = { Text("Recipient Name") },
                            modifier = Modifier.fillMaxWidth().testTag("parcel_recipient_input"),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = recipientPhone,
                            onValueChange = { recipientPhone = it },
                            label = { Text("Recipient Phone (+254...)") },
                            modifier = Modifier.fillMaxWidth().testTag("parcel_phone_input"),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = pickup,
                            onValueChange = { pickup = it },
                            label = { Text("Pickup Address") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = destination,
                            onValueChange = { destination = it },
                            label = { Text("Destination Address") },
                            modifier = Modifier.fillMaxWidth().testTag("parcel_dest_input"),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = description,
                            onValueChange = { description = it },
                            label = { Text("Parcel Description & Handling Notes") },
                            modifier = Modifier.fillMaxWidth()
                        )

                        Text("Urgency", style = MaterialTheme.typography.titleSmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("standard" to "Standard", "express" to "Express", "same_day" to "Same-Day").forEach { (key, label) ->
                                FilterChip(
                                    selected = urgency == key,
                                    onClick = { urgency = key },
                                    label = { Text(label) }
                                )
                            }
                        }

                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Weight: ${((weightKg * 10).roundToInt() / 10.0)} kg", style = MaterialTheme.typography.bodyMedium)
                            Text("Category: $category", style = MaterialTheme.typography.labelMedium)
                        }
                        Slider(value = weightKg, onValueChange = { weightKg = it }, valueRange = 0.5f..30f)

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = fragileOrOversized, onCheckedChange = { fragileOrOversized = it })
                            Text("Fragile or oversized (requires dispatch approval)", style = MaterialTheme.typography.bodySmall)
                        }

                        OutlinedButton(
                            onClick = {
                                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.PhotoLibrary, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(selectedPhotoName?.let { "Attached: $it" } ?: "Attach Parcel Photo (Android Photo Picker)")
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("mpesa" to "M-Pesa", "cash" to "Cash", "wallet" to "Wallet").forEach { (key, label) ->
                                FilterChip(selected = paymentMethod == key, onClick = { paymentMethod = key }, label = { Text(label) })
                            }
                        }

                        Button(
                            onClick = {
                                onBookParcel(
                                    user?.fullName ?: "Sender",
                                    recipientName,
                                    recipientPhone,
                                    pickup,
                                    destination,
                                    category,
                                    description,
                                    (weightKg * 10).roundToInt() / 10.0,
                                    urgency,
                                    fragileOrOversized,
                                    fareKes,
                                    paymentMethod,
                                    mpesaPhone
                                )
                            },
                            enabled = recipientName.length >= 2 && recipientPhone.length >= 7 && destination.length >= 2,
                            colors = ButtonDefaults.buttonColors(containerColor = TembezaRed),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("book_parcel_button")
                        ) {
                            Text("Book Parcel Delivery • ${formatKes(fareKes)}")
                        }
                    }
                }
            }

            item { Text("Recent Parcel Deliveries", style = MaterialTheme.typography.titleMedium) }
            when (parcelsState) {
                is UiState.Loading -> item { Text("Loading parcels...") }
                is UiState.Error -> item { Text(parcelsState.message, color = MaterialTheme.colorScheme.error) }
                is UiState.Success -> {
                    items(parcelsState.data, key = { it.id }) { parcel ->
                        Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("To: ${parcel.recipientName}", style = MaterialTheme.typography.titleSmall)
                                    StatusPill(parcel.status)
                                }
                                Text("${parcel.destinationAddress} • ${parcel.urgency.uppercase()}", style = MaterialTheme.typography.bodySmall)
                                Text("Delivery OTP: ${parcel.deliveryOtp} • ${formatKes(parcel.estimatedFareKes)}", style = MaterialTheme.typography.labelMedium, color = MpesaGreen)
                            }
                        }
                    }
                }
            }
        }
    }
}
