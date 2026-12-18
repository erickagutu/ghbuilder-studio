package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingBasket
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.TembezaStrings
import com.example.core.formatKes
import com.example.model.AppNotification
import com.example.model.FoodOrder
import com.example.model.Merchant
import com.example.model.Promotion
import com.example.model.RideRequest
import com.example.model.UiState
import com.example.model.UserAccount
import com.example.model.Wallet
import com.example.ui.theme.MpesaGreen
import com.example.ui.theme.TembezaBlack
import com.example.ui.theme.TembezaFlame
import com.example.ui.theme.TembezaGold
import com.example.ui.theme.TembezaRed

enum class ServiceDestination(val route: String) {
    RIDE("module_ride"),
    FOOD("module_food"),
    GROCERY("module_grocery"),
    PARCEL("module_parcel"),
    COURIER("module_courier")
}

@Composable
fun CustomerHomeScreen(
    strings: TembezaStrings,
    user: UserAccount?,
    walletState: UiState<Wallet?>,
    merchantsState: UiState<List<Merchant>>,
    promotionsState: UiState<List<Promotion>>,
    ridesState: UiState<List<RideRequest>>,
    foodOrdersState: UiState<List<FoodOrder>>,
    notificationsState: UiState<List<AppNotification>>,
    gpsLabel: String,
    isAdmin: Boolean,
    onDetectLocation: (String) -> Unit,
    onOpenService: (ServiceDestination) -> Unit,
    onOpenMerchant: (Merchant) -> Unit,
    onOpenWallet: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenAiConcierge: () -> Unit,
    onSeedMarketplace: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    val unreadCount = (notificationsState as? UiState.Success)?.data?.count { !it.read } ?: 0
    val walletBalance = (walletState as? UiState.Success)?.data?.balanceKes ?: 0L

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Branded Top Bar with Official Logo, Greeting, GPS & Notifications
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White,
                        shadowElevation = 2.dp,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Image(
                            painter = painterResource(R.drawable.tembeza_logo),
                            contentDescription = stringResource(R.string.cd_brand_logo),
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.padding(4.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "${strings.greetingPrefix}, ${user?.fullName?.substringBefore(' ') ?: "Karibu"}",
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        GpsLocationChip(
                            currentLabel = gpsLabel,
                            onLocationDetected = onDetectLocation
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onOpenAiConcierge,
                        modifier = Modifier.testTag("home_ai_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = stringResource(R.string.cd_ai_assistant),
                            tint = TembezaRed
                        )
                    }
                    IconButton(
                        onClick = onOpenNotifications,
                        modifier = Modifier.testTag("home_notifications_button")
                    ) {
                        BadgedBox(
                            badge = {
                                if (unreadCount > 0) {
                                    Badge(containerColor = TembezaRed) {
                                        Text(unreadCount.toString(), color = Color.White)
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Notifications,
                                contentDescription = stringResource(R.string.cd_notifications)
                            )
                        }
                    }
                }
            }
        }

        // Wallet Strip + Search Bar
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = TembezaBlack,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenWallet)
                    .testTag("home_wallet_card")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.AccountBalanceWallet,
                            contentDescription = null,
                            tint = TembezaGold,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = strings.walletLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.75f)
                            )
                            Text(
                                text = formatKes(walletBalance),
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MpesaGreen
                    ) {
                        Text(
                            text = "M-PESA READY",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(strings.searchHint) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                shape = RoundedCornerShape(16.dp),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_search_input")
            )
        }

        // 5 Core Service Category Tiles
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Tembeza Chap Chap Services",
                    style = MaterialTheme.typography.titleMedium
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ServiceCategoryCard(
                        title = strings.serviceRide,
                        subtitle = "Boda & Car",
                        icon = Icons.Default.DirectionsCar,
                        accent = TembezaRed,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("service_ride_card"),
                        onClick = { onOpenService(ServiceDestination.RIDE) }
                    )
                    ServiceCategoryCard(
                        title = strings.serviceFood,
                        subtitle = "Restaurants",
                        icon = Icons.Default.Restaurant,
                        accent = TembezaFlame,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("service_food_card"),
                        onClick = { onOpenService(ServiceDestination.FOOD) }
                    )
                    ServiceCategoryCard(
                        title = strings.serviceGrocery,
                        subtitle = "Shop & List",
                        icon = Icons.Default.ShoppingBasket,
                        accent = MpesaGreen,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("service_grocery_card"),
                        onClick = { onOpenService(ServiceDestination.GROCERY) }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ServiceCategoryCard(
                        title = strings.serviceParcel,
                        subtitle = "Boda Express",
                        icon = Icons.Default.Inventory2,
                        accent = TembezaGold,
                        iconTint = TembezaBlack,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("service_parcel_card"),
                        onClick = { onOpenService(ServiceDestination.PARCEL) }
                    )
                    ServiceCategoryCard(
                        title = strings.serviceCourier,
                        subtitle = "B2B & Bulk",
                        icon = Icons.Default.LocalShipping,
                        accent = TembezaBlack,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("service_courier_card"),
                        onClick = { onOpenService(ServiceDestination.COURIER) }
                    )
                }
            }
        }

        // Promotional Banner from Firestore
        item {
            val promos = (promotionsState as? UiState.Success)?.data.orEmpty().filter { it.active }
            val activePromo = promos.firstOrNull()
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(TembezaRed, Color(0xFFB71419), TembezaFlame)
                        )
                    )
                    .padding(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = activePromo?.code ?: "TEMBEZA CHAP CHAP",
                        style = MaterialTheme.typography.labelLarge,
                        color = TembezaGold
                    )
                    Text(
                        text = activePromo?.title ?: strings.tagline,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                    Text(
                        text = if (activePromo != null) {
                            "Save ${formatKes(activePromo.discountKes)} on orders above ${formatKes(activePromo.minOrderKes)}"
                        } else {
                            "Fast Nairobi, Mombasa, Kisumu & Eldoret dispatch in KES"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                }
            }
        }

        // Nearby Merchants (Restaurants & Grocery Stores) from Firestore
        item {
            when (merchantsState) {
                is UiState.Loading -> Box(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    contentAlignment = Alignment.Center
                ) { CircularProgressIndicator() }

                is UiState.Error -> Text(
                    text = merchantsState.message,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium
                )

                is UiState.Success -> {
                    val filtered = merchantsState.data.filter {
                        searchQuery.isBlank() ||
                            it.businessName.contains(searchQuery, ignoreCase = true) ||
                            it.category.contains(searchQuery, ignoreCase = true)
                    }
                    val restaurants = filtered.filter { it.merchantType == "restaurant" }
                    val groceries = filtered.filter { it.merchantType != "restaurant" }

                    if (filtered.isEmpty()) {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Storefront, contentDescription = null, tint = TembezaRed)
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        "No verified merchants published yet",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                }
                                Text(
                                    "Register a store in the Merchant Portal or initialize the Kenyan marketplace catalog as an administrator.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (isAdmin) {
                                    Button(
                                        onClick = onSeedMarketplace,
                                        colors = ButtonDefaults.buttonColors(containerColor = TembezaRed),
                                        modifier = Modifier.testTag("admin_seed_marketplace_btn")
                                    ) {
                                        Text("Initialize Kenyan Merchants & Pricing")
                                    }
                                }
                            }
                        }
                    } else {
                        if (restaurants.isNotEmpty()) {
                            Text(strings.nearbyRestaurants, style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(8.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                items(restaurants, key = { it.id }) { merchant ->
                                    MerchantShowcaseCard(merchant = merchant, onClick = { onOpenMerchant(merchant) })
                                }
                            }
                            Spacer(Modifier.height(14.dp))
                        }
                        if (groceries.isNotEmpty()) {
                            Text(strings.groceryStores, style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(8.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                items(groceries, key = { it.id }) { merchant ->
                                    MerchantShowcaseCard(merchant = merchant, onClick = { onOpenMerchant(merchant) })
                                }
                            }
                        }
                    }
                }
            }
        }

        // Recent Orders & Rides
        item {
            val recentRides = (ridesState as? UiState.Success)?.data.orEmpty().take(2)
            val recentFood = (foodOrdersState as? UiState.Success)?.data.orEmpty().take(2)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(strings.recentOrders, style = MaterialTheme.typography.titleMedium)
                if (recentRides.isEmpty() && recentFood.isEmpty()) {
                    Text(
                        "Your booked rides, meals, groceries, and parcels will appear here in real time.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    recentRides.forEach { ride ->
                        Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${ride.vehicleType.uppercase()} • ${ride.destinationAddress}", style = MaterialTheme.typography.titleSmall)
                                    Text(formatKes(ride.estimatedFareKes), style = MaterialTheme.typography.bodySmall)
                                }
                                StatusPill(ride.status)
                            }
                        }
                    }
                    recentFood.forEach { order ->
                        Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(order.merchantName, style = MaterialTheme.typography.titleSmall)
                                    Text("${formatKes(order.totalKes)} • OTP ${order.otpCode}", style = MaterialTheme.typography.bodySmall)
                                }
                                StatusPill(order.status)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ServiceCategoryCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    iconTint: Color = Color.White,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = accent,
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = title, tint = iconTint, modifier = Modifier.size(22.dp))
                }
            }
            Text(title, style = MaterialTheme.typography.titleSmall, maxLines = 1)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun MerchantShowcaseCard(
    merchant: Merchant,
    onClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .width(220.dp)
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    merchant.merchantType.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = TembezaRed
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Star, contentDescription = null, tint = TembezaGold, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(2.dp))
                    Text(merchant.rating.toString(), style = MaterialTheme.typography.labelSmall)
                }
            }
            Text(
                merchant.businessName,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                "${merchant.zone} • ${merchant.etaMinutes} min",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                "Delivery ${formatKes(merchant.deliveryFeeKes)}",
                style = MaterialTheme.typography.labelMedium,
                color = MpesaGreen
            )
        }
    }
}
