package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.formatKes
import com.example.integrations.FareEstimator
import com.example.model.CourierShipment
import com.example.model.PricingRule
import com.example.model.UiState
import com.example.model.UserAccount
import com.example.ui.theme.MpesaGreen
import com.example.ui.theme.TembezaGoldContainer
import com.example.ui.theme.TembezaRed

@Composable
fun CourierLogisticsScreen(
    user: UserAccount?,
    gpsLabel: String,
    pricingRules: List<PricingRule>,
    shipmentsState: UiState<List<CourierShipment>>,
    onBookCourier: (
        businessName: String,
        serviceKind: String,
        pickup: String,
        stopsSummary: String,
        stopCount: Int,
        billingMode: String,
        totalKes: Long,
        mpesaPhone: String
    ) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    var businessName by remember(user) { mutableStateOf(user?.fullName ?: "Kenya SME Dispatch") }
    var serviceKind by remember { mutableStateOf("multi_stop") }
    var pickupLocation by remember(gpsLabel) { mutableStateOf(gpsLabel) }
    var stopsSummary by remember { mutableStateOf("1. Upper Hill Office\n2. Industrial Area Warehouse\n3. Mombasa Road Hub") }
    var stopCount by remember { mutableIntStateOf(3) }
    var billingMode by remember { mutableStateOf("mpesa") }
    var mpesaPhone by remember(user) { mutableStateOf(user?.phoneNumber?.ifBlank { "+254712345678" } ?: "+254712345678") }

    val serviceKinds = listOf(
        "document" to "Document",
        "small_parcel" to "Small Parcel",
        "bulk_parcel" to "Bulk Parcel",
        "b2b" to "B2B",
        "multi_stop" to "Multi-Stop",
        "recurring" to "Recurring",
        "dedicated_rider" to "Dedicated Rider"
    )

    val estimatedTotal = remember(stopCount, serviceKind, pricingRules) {
        FareEstimator.estimateCourierKes(stopCount, serviceKind, pricingRules)
    }

    Scaffold(
        topBar = {
            TembezaModuleTopBar(
                title = "Courier & Logistics",
                subtitle = "SMEs, Corporate Contracts & Multi-Stop Routing",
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
                        Text("Business Shipment Booking", style = MaterialTheme.typography.titleMedium)

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(serviceKinds) { (key, label) ->
                                FilterChip(
                                    selected = serviceKind == key,
                                    onClick = { serviceKind = key },
                                    label = { Text(label) }
                                )
                            }
                        }

                        OutlinedTextField(
                            value = businessName,
                            onValueChange = { businessName = it },
                            label = { Text("Business / Sender Name") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = pickupLocation,
                            onValueChange = { pickupLocation = it },
                            label = { Text("Primary Pickup Location") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = stopsSummary,
                            onValueChange = {
                                stopsSummary = it
                                stopCount = it.lines().count { line -> line.isNotBlank() }.coerceIn(1, 50)
                            },
                            label = { Text("Destinations / CSV Batch Rows (1 line per stop)") },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 3
                        )

                        Text("Billing Mode ($stopCount stops detected)", style = MaterialTheme.typography.titleSmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = billingMode == "mpesa",
                                onClick = { billingMode = "mpesa" },
                                label = { Text("M-Pesa Pay-As-You-Go") }
                            )
                            FilterChip(
                                selected = billingMode == "corporate_monthly_invoice",
                                onClick = { billingMode = "corporate_monthly_invoice" },
                                label = { Text("Monthly Corporate Invoice") }
                            )
                        }

                        Surface(shape = RoundedCornerShape(12.dp), color = TembezaGoldContainer, modifier = Modifier.fillMaxWidth()) {
                            Row(Modifier.padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Estimated Contract / Batch Fee", style = MaterialTheme.typography.titleSmall)
                                Text(formatKes(estimatedTotal), style = MaterialTheme.typography.titleMedium, color = TembezaRed)
                            }
                        }

                        Button(
                            onClick = {
                                onBookCourier(
                                    businessName,
                                    serviceKind,
                                    pickupLocation,
                                    stopsSummary,
                                    stopCount,
                                    billingMode,
                                    estimatedTotal,
                                    mpesaPhone
                                )
                            },
                            enabled = businessName.length >= 2 && stopsSummary.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = TembezaRed),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("book_courier_button")
                        ) {
                            Text("Book Courier Dispatch • ${formatKes(estimatedTotal)}")
                        }
                    }
                }
            }

            item { Text("Corporate & Business Shipments", style = MaterialTheme.typography.titleMedium) }
            when (shipmentsState) {
                is UiState.Loading -> item { Text("Loading shipments...") }
                is UiState.Error -> item { Text(shipmentsState.message, color = MaterialTheme.colorScheme.error) }
                is UiState.Success -> {
                    items(shipmentsState.data, key = { it.id }) { shipment ->
                        Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(shipment.trackingNumber, style = MaterialTheme.typography.titleSmall, color = TembezaRed)
                                    StatusPill(shipment.status)
                                }
                                Text("${shipment.businessName} • ${shipment.stopCount} stop(s) • ${shipment.serviceKind}", style = MaterialTheme.typography.bodySmall)
                                Text("OTP: ${shipment.recipientOtp} • ${formatKes(shipment.estimatedTotalKes)} (${shipment.billingMode})", style = MaterialTheme.typography.labelMedium, color = MpesaGreen)
                            }
                        }
                    }
                }
            }
        }
    }
}
