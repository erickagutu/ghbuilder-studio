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
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.formatKes
import com.example.integrations.IntegrationState
import com.example.integrations.KenyanIntegrationsCatalog
import com.example.model.PaymentRecord
import com.example.model.PricingRule
import com.example.model.RiderProfile
import com.example.model.UiState
import com.example.model.UserAccount
import com.example.model.WithdrawalRequest
import com.example.ui.theme.InfoBlue
import com.example.ui.theme.InfoBlueContainer
import com.example.ui.theme.MpesaGreen
import com.example.ui.theme.MpesaGreenContainer
import com.example.ui.theme.TembezaRed
import com.example.ui.theme.TembezaRedContainer
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberContainer

@Composable
fun AdminAndIntegrationsScreen(
    adminUsersState: UiState<List<UserAccount>>?,
    adminRidersState: UiState<List<RiderProfile>>?,
    adminWithdrawalsState: UiState<List<WithdrawalRequest>>?,
    adminPaymentsState: UiState<List<PaymentRecord>>?,
    pricingRules: List<PricingRule>,
    onInitializeMarketplace: () -> Unit,
    onApproveRider: (riderId: String, approve: Boolean) -> Unit,
    onSavePricingRule: (
        serviceType: String, baseFare: Long, perKm: Long, minFare: Long,
        peak: Double, comm: Double, cancelFee: Long
    ) -> Unit,
    onCreatePromo: (code: String, title: String, discountKes: Long, minOrderKes: Long) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val users = (adminUsersState as? UiState.Success)?.data.orEmpty()
    val riders = (adminRidersState as? UiState.Success)?.data.orEmpty()
    val withdrawals = (adminWithdrawalsState as? UiState.Success)?.data.orEmpty()
    val payments = (adminPaymentsState as? UiState.Success)?.data.orEmpty()

    var selectedService by remember { mutableStateOf("boda_ride") }
    val activeRule = pricingRules.firstOrNull { it.serviceType == selectedService }
    var baseFare by remember(selectedService, activeRule) { mutableStateOf((activeRule?.baseFareKes ?: 80L).toString()) }
    var perKm by remember(selectedService, activeRule) { mutableStateOf((activeRule?.perKmKes ?: 35L).toString()) }
    var minFare by remember(selectedService, activeRule) { mutableStateOf((activeRule?.minimumFareKes ?: 120L).toString()) }
    var peakMult by remember(selectedService, activeRule) { mutableStateOf((activeRule?.peakMultiplier ?: 1.0).toString()) }
    var commPct by remember(selectedService, activeRule) { mutableStateOf((activeRule?.platformCommissionPct ?: 15.0).toString()) }

    var promoCode by remember { mutableStateOf("CHAP50") }
    var promoTitle by remember { mutableStateOf("KES 50 off Nairobi rides") }
    var promoDiscount by remember { mutableStateOf("50") }

    Scaffold(
        topBar = {
            TembezaModuleTopBar(
                title = "Admin & Readiness Console",
                subtitle = "agootooz@gmail.com • Live Governance & External Integrations",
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
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AdminKpiCard("Users", users.size.toString(), Modifier.weight(1f))
                    AdminKpiCard("Riders", riders.size.toString(), Modifier.weight(1f))
                    AdminKpiCard("Payments", payments.size.toString(), Modifier.weight(1f))
                    AdminKpiCard("Payouts", withdrawals.size.toString(), Modifier.weight(1f))
                }
            }

            item {
                Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Kenyan Marketplace Bootstrap", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Seed verified Kenyan restaurants, supermarkets, menus, KES pricing rules, and KARIBU200 promo in Firestore.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = onInitializeMarketplace,
                            colors = ButtonDefaults.buttonColors(containerColor = TembezaRed),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("admin_initialize_marketplace_btn")
                        ) { Text("Initialize Kenyan Marketplace & Pricing") }
                    }
                }
            }

            if (riders.isNotEmpty()) {
                item { Text("Rider & Driver KYC Queue (${riders.size})", style = MaterialTheme.typography.titleMedium) }
                items(riders, key = { it.id }) { rider ->
                    Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("${rider.fullName} • ${rider.plateNumber}", style = MaterialTheme.typography.titleSmall)
                                StatusPill(rider.onboardingStatus)
                            }
                            Text("${rider.vehicleType.uppercase()} • ID: ${rider.nationalIdNumber} • Licence: ${rider.drivingLicenceNumber}", style = MaterialTheme.typography.bodySmall)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { onApproveRider(rider.id, true) },
                                    colors = ButtonDefaults.buttonColors(containerColor = MpesaGreen)
                                ) { Text("Approve") }
                                OutlinedButton(onClick = { onApproveRider(rider.id, false) }) {
                                    Text("Suspend")
                                }
                            }
                        }
                    }
                }
            }

            item {
                Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("KES Dynamic Pricing & Commission Editor", style = MaterialTheme.typography.titleMedium)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(listOf("boda_ride", "car_ride", "parcel_boda", "courier_logistics")) { svc ->
                                FilterChip(selected = selectedService == svc, onClick = { selectedService = svc }, label = { Text(svc) })
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = baseFare, onValueChange = { baseFare = it.filter(Char::isDigit) }, label = { Text("Base KES") }, modifier = Modifier.weight(1f), singleLine = true)
                            OutlinedTextField(value = perKm, onValueChange = { perKm = it.filter(Char::isDigit) }, label = { Text("Per Km KES") }, modifier = Modifier.weight(1f), singleLine = true)
                            OutlinedTextField(value = minFare, onValueChange = { minFare = it.filter(Char::isDigit) }, label = { Text("Min KES") }, modifier = Modifier.weight(1f), singleLine = true)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = peakMult, onValueChange = { peakMult = it }, label = { Text("Peak x") }, modifier = Modifier.weight(1f), singleLine = true)
                            OutlinedTextField(value = commPct, onValueChange = { commPct = it }, label = { Text("Commission %") }, modifier = Modifier.weight(1f), singleLine = true)
                        }
                        Button(
                            onClick = {
                                onSavePricingRule(
                                    selectedService,
                                    baseFare.toLongOrNull() ?: 80L,
                                    perKm.toLongOrNull() ?: 35L,
                                    minFare.toLongOrNull() ?: 120L,
                                    peakMult.toDoubleOrNull()?.coerceIn(1.0, 5.0) ?: 1.0,
                                    commPct.toDoubleOrNull()?.coerceIn(0.0, 50.0) ?: 15.0,
                                    50L
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = TembezaRed),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) { Text("Save Pricing Rule & Audit Log") }
                    }
                }
            }

            item {
                Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Publish Promotion Code", style = MaterialTheme.typography.titleMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = promoCode, onValueChange = { promoCode = it }, label = { Text("Code") }, modifier = Modifier.weight(1f), singleLine = true)
                            OutlinedTextField(value = promoDiscount, onValueChange = { promoDiscount = it.filter(Char::isDigit) }, label = { Text("Off (KES)") }, modifier = Modifier.weight(1f), singleLine = true)
                        }
                        OutlinedTextField(value = promoTitle, onValueChange = { promoTitle = it }, label = { Text("Promo Title") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                        Button(
                            onClick = { onCreatePromo(promoCode, promoTitle, promoDiscount.toLongOrNull() ?: 50L, 400L) },
                            enabled = promoCode.trim().length >= 3,
                            colors = ButtonDefaults.buttonColors(containerColor = MpesaGreen),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) { Text("Publish Promo") }
                    }
                }
            }

            item {
                Text("External Provider Onboarding & Integration Checklist", style = MaterialTheme.typography.titleMedium)
            }

            items(KenyanIntegrationsCatalog.statuses, key = { it.id }) { status ->
                val (bg, fg) = when (status.state) {
                    IntegrationState.COMPLETED -> MpesaGreenContainer to MpesaGreen
                    IntegrationState.AWAITING_CREDENTIALS -> WarningAmberContainer to WarningAmber
                    IntegrationState.IN_DEVELOPMENT -> InfoBlueContainer to InfoBlue
                    IntegrationState.BLOCKED_EXTERNAL -> TembezaRedContainer to TembezaRed
                }
                Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(status.provider, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            Surface(shape = RoundedCornerShape(8.dp), color = bg) {
                                Text(
                                    status.state.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = fg,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Text("Portal: ${status.portalUrl}", style = MaterialTheme.typography.labelMedium, color = InfoBlue)
                        Text("Required: ${status.requiredCredentials}", style = MaterialTheme.typography.bodySmall)
                        Text(status.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            if (withdrawals.isNotEmpty()) {
                item { Text("Withdrawal Requests (${withdrawals.size})", style = MaterialTheme.typography.titleMedium) }
                items(withdrawals, key = { it.id }) { req ->
                    Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${req.requesterName} • ${formatKes(req.amountKes)}", style = MaterialTheme.typography.titleSmall)
                                Text("M-Pesa: ${req.mpesaPhone}", style = MaterialTheme.typography.bodySmall)
                            }
                            StatusPill(req.status)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminKpiCard(title: String, value: String, modifier: Modifier = Modifier) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
