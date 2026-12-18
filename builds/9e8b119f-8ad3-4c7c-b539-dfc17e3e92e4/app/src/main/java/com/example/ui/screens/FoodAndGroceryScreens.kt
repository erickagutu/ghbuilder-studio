package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ai.ParsedShoppingPlan
import com.example.core.formatKes
import com.example.model.CartItem
import com.example.model.CatalogProduct
import com.example.model.Merchant
import com.example.model.Promotion
import com.example.model.ShoppingRequest
import com.example.model.UiState
import com.example.model.UserAccount
import com.example.ui.theme.MpesaGreen
import com.example.ui.theme.TembezaGoldContainer
import com.example.ui.theme.TembezaRed

@Composable
fun FoodMarketplaceScreen(
    user: UserAccount?,
    gpsLabel: String,
    merchantsState: UiState<List<Merchant>>,
    selectedMerchant: Merchant?,
    productsState: UiState<List<CatalogProduct>>,
    cartItems: List<CartItem>,
    onSelectMerchant: (Merchant) -> Unit,
    onAddToCart: (CatalogProduct, Merchant) -> Unit,
    onRemoveFromCart: (String) -> Unit,
    onCheckoutFood: (customerName: String, address: String, instructions: String, paymentMethod: String, mpesaPhone: String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val restaurants = (merchantsState as? UiState.Success)?.data?.filter { it.merchantType == "restaurant" }.orEmpty()
    val activeRestaurant = selectedMerchant?.takeIf { it.merchantType == "restaurant" } ?: restaurants.firstOrNull()

    LaunchedEffect(activeRestaurant?.id) {
        if (activeRestaurant != null) {
            onSelectMerchant(activeRestaurant)
        }
    }

    val foodCart = cartItems.filter { it.merchant.merchantType == "restaurant" }
    val groupedByRestaurant = foodCart.groupBy { it.merchant }

    var deliveryAddress by remember(gpsLabel) { mutableStateOf(gpsLabel) }
    var instructions by remember { mutableStateOf("") }
    var paymentMethod by remember { mutableStateOf("mpesa") }
    var mpesaPhone by remember(user) { mutableStateOf(user?.phoneNumber?.ifBlank { "+254712345678" } ?: "+254712345678") }

    Scaffold(
        topBar = {
            TembezaModuleTopBar(
                title = "Food Delivery",
                subtitle = "Multi-Restaurant Marketplace • Separate Order Per Restaurant",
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
                Text("Select Restaurant", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                if (restaurants.isEmpty()) {
                    Text(
                        "No approved restaurants found yet. Ask admin to initialize the Kenyan marketplace.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        restaurants.forEach { r ->
                            FilterChip(
                                selected = activeRestaurant?.id == r.id,
                                onClick = { onSelectMerchant(r) },
                                leadingIcon = { Icon(Icons.Default.Restaurant, contentDescription = null) },
                                label = { Text(r.businessName) }
                            )
                        }
                    }
                }
            }

            if (activeRestaurant != null) {
                item {
                    Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(activeRestaurant.businessName, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${activeRestaurant.category} • ${activeRestaurant.zone} • ${activeRestaurant.openingHours}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                "Prep & Delivery: ~${activeRestaurant.etaMinutes} min • Fee ${formatKes(activeRestaurant.deliveryFeeKes)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MpesaGreen
                            )
                        }
                    }
                }

                when (productsState) {
                    is UiState.Loading -> item { CircularProgressIndicator() }
                    is UiState.Error -> item { Text(productsState.message, color = MaterialTheme.colorScheme.error) }
                    is UiState.Success -> {
                        items(productsState.data, key = { it.id }) { product ->
                            Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(product.title, style = MaterialTheme.typography.titleSmall)
                                        Text(product.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(formatKes(product.priceKes), style = MaterialTheme.typography.labelLarge, color = TembezaRed)
                                    }
                                    IconButton(
                                        onClick = { onAddToCart(product, activeRestaurant) },
                                        modifier = Modifier.testTag("add_food_${product.id}")
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = "Add ${product.title}")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Multi-Restaurant Split Checkout Card
            if (foodCart.isNotEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                "Checkout (${groupedByRestaurant.size} Separate Restaurant Order(s))",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                "Items from different restaurants create separate orders with individual prep times, delivery fees & tracking.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            groupedByRestaurant.forEach { (merchant, items) ->
                                val sub = items.sumOf { it.product.priceKes * it.quantity }
                                Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(merchant.businessName, style = MaterialTheme.typography.titleSmall, color = TembezaRed)
                                        items.forEach { ci ->
                                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                                Text("${ci.quantity}x ${ci.product.title} (${formatKes(ci.product.priceKes * ci.quantity)})", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                                IconButton(onClick = { onRemoveFromCart(ci.product.id) }) {
                                                    Icon(Icons.Default.Delete, contentDescription = "Remove ${ci.product.title}")
                                                }
                                            }
                                        }
                                        Text(
                                            "Subtotal ${formatKes(sub)} + Delivery ${formatKes(merchant.deliveryFeeKes)} = ${formatKes(sub + merchant.deliveryFeeKes)}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MpesaGreen
                                        )
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = deliveryAddress,
                                onValueChange = { deliveryAddress = it },
                                label = { Text("Delivery Address") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = instructions,
                                onValueChange = { instructions = it },
                                label = { Text("Special Preparation Instructions") },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("mpesa" to "M-Pesa", "cash" to "Cash", "card" to "Card", "wallet" to "Wallet").forEach { (key, label) ->
                                    FilterChip(selected = paymentMethod == key, onClick = { paymentMethod = key }, label = { Text(label) })
                                }
                            }
                            Button(
                                onClick = {
                                    onCheckoutFood(user?.fullName ?: "Customer", deliveryAddress, instructions, paymentMethod, mpesaPhone)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = TembezaRed),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("food_checkout_button")
                            ) {
                                Text("Place ${groupedByRestaurant.size} Restaurant Order(s)")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GroceryAndShopperScreen(
    user: UserAccount?,
    gpsLabel: String,
    merchantsState: UiState<List<Merchant>>,
    selectedMerchant: Merchant?,
    productsState: UiState<List<CatalogProduct>>,
    promotions: List<Promotion>,
    cartItems: List<CartItem>,
    shoppingRequestsState: UiState<List<ShoppingRequest>>,
    aiPlanState: UiState<ParsedShoppingPlan?>,
    onSelectMerchant: (Merchant) -> Unit,
    onAddToCart: (CatalogProduct, Merchant) -> Unit,
    onCheckoutGrocery: (customerName: String, address: String, coupon: String, discountKes: Long, paymentMethod: String, mpesaPhone: String) -> Unit,
    onParseWithAi: (notes: String, store: String) -> Unit,
    onSubmitPersonalShopping: (customerName: String, store: String, items: String, brands: String, capKes: Long, instructions: String) -> Unit,
    onRespondBudgetApproval: (requestId: String, approve: Boolean) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    var selectedTab by remember { mutableIntStateOf(0) }
    val stores = (merchantsState as? UiState.Success)?.data?.filter { it.merchantType != "restaurant" }.orEmpty()
    val activeStore = selectedMerchant?.takeIf { it.merchantType != "restaurant" } ?: stores.firstOrNull()

    LaunchedEffect(activeStore?.id, selectedTab) {
        if (selectedTab == 0 && activeStore != null) {
            onSelectMerchant(activeStore)
        }
    }

    val groceryCart = cartItems.filter { it.merchant.merchantType != "restaurant" }
    var deliveryAddress by remember(gpsLabel) { mutableStateOf(gpsLabel) }
    var couponCode by remember { mutableStateOf("") }
    var paymentMethod by remember { mutableStateOf("mpesa") }
    var mpesaPhone by remember(user) { mutableStateOf(user?.phoneNumber?.ifBlank { "+254712345678" } ?: "+254712345678") }

    // Personal Shopper state
    var preferredStore by remember { mutableStateOf("Naivas / Quickmart / Local Market") }
    var rawShoppingList by remember { mutableStateOf("") }
    var preferredBrands by remember { mutableStateOf("") }
    var spendingCapText by remember { mutableStateOf("2500") }
    var shopperInstructions by remember { mutableStateOf("") }
    var refPhotoLabel by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            refPhotoLabel = uri.lastPathSegment ?: "reference_photo.jpg"
        }
    }

    Scaffold(
        topBar = {
            TembezaModuleTopBar(
                title = "Grocery & Personal Shopper",
                subtitle = "Supermarkets, Fresh Markets & Custom Shopping Lists",
                onBack = onBack
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            TabRow(selectedTabIndex = selectedTab) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Supermarkets") })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Personal Shopper") })
            }

            if (selectedTab == 0) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        if (stores.isEmpty()) {
                            Text("No grocery stores verified yet.", style = MaterialTheme.typography.bodySmall)
                        } else {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                stores.forEach { store ->
                                    FilterChip(
                                        selected = activeStore?.id == store.id,
                                        onClick = { onSelectMerchant(store) },
                                        label = { Text(store.businessName) }
                                    )
                                }
                            }
                        }
                    }

                    if (activeStore != null) {
                        when (productsState) {
                            is UiState.Loading -> item { CircularProgressIndicator() }
                            is UiState.Error -> item { Text(productsState.message, color = MaterialTheme.colorScheme.error) }
                            is UiState.Success -> {
                                items(productsState.data, key = { it.id }) { product ->
                                    Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                                        Row(
                                            modifier = Modifier.padding(14.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(product.title, style = MaterialTheme.typography.titleSmall)
                                                Text("Stock: ${product.stockCount} • ${product.description}", style = MaterialTheme.typography.bodySmall)
                                                Text(formatKes(product.priceKes), style = MaterialTheme.typography.labelLarge, color = MpesaGreen)
                                            }
                                            IconButton(onClick = { onAddToCart(product, activeStore) }) {
                                                Icon(Icons.Default.Add, contentDescription = "Add ${product.title}")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (groceryCart.isNotEmpty()) {
                        val subtotal = groceryCart.sumOf { it.product.priceKes * it.quantity }
                        val promo = promotions.firstOrNull { it.active && it.code.equals(couponCode.trim(), ignoreCase = true) && subtotal >= it.minOrderKes }
                        val discount = promo?.discountKes ?: 0L
                        item {
                            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant), modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("Grocery Cart (${groceryCart.sumOf { it.quantity }} items)", style = MaterialTheme.typography.titleMedium)
                                    OutlinedTextField(
                                        value = deliveryAddress,
                                        onValueChange = { deliveryAddress = it },
                                        label = { Text("Delivery Address") },
                                        modifier = Modifier.fillMaxWidth(),
                                        singleLine = true
                                    )
                                    OutlinedTextField(
                                        value = couponCode,
                                        onValueChange = { couponCode = it },
                                        label = { Text("Coupon Code (e.g. KARIBU200)") },
                                        modifier = Modifier.fillMaxWidth(),
                                        singleLine = true
                                    )
                                    if (discount > 0L) {
                                        Text("Promo applied: -${formatKes(discount)}", color = MpesaGreen, style = MaterialTheme.typography.labelMedium)
                                    }
                                    Button(
                                        onClick = {
                                            onCheckoutGrocery(user?.fullName ?: "Customer", deliveryAddress, couponCode, discount, paymentMethod, mpesaPhone)
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = MpesaGreen),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("grocery_checkout_button")
                                    ) {
                                        Text("Checkout • ${formatKes((subtotal + (activeStore?.deliveryFeeKes ?: 120L) - discount).coerceAtLeast(1L))}")
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Custom Personal Shopping List", style = MaterialTheme.typography.titleMedium)
                                OutlinedTextField(
                                    value = preferredStore,
                                    onValueChange = { preferredStore = it },
                                    label = { Text("Preferred Store / Market") },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true
                                )
                                OutlinedTextField(
                                    value = rawShoppingList,
                                    onValueChange = { rawShoppingList = it },
                                    label = { Text("Items Needed (free text or quantities)") },
                                    modifier = Modifier.fillMaxWidth(),
                                    minLines = 3
                                )
                                OutlinedTextField(
                                    value = preferredBrands,
                                    onValueChange = { preferredBrands = it },
                                    label = { Text("Preferred Brands (optional)") },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = spendingCapText,
                                    onValueChange = { spendingCapText = it.filter { ch -> ch.isDigit() } },
                                    label = { Text("Spending Limit (KES)") },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true
                                )
                                OutlinedTextField(
                                    value = shopperInstructions,
                                    onValueChange = { shopperInstructions = it },
                                    label = { Text("Substitution & Receipt Instructions") },
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    OutlinedButton(
                                        onClick = { onParseWithAi(rawShoppingList, preferredStore) },
                                        enabled = rawShoppingList.isNotBlank(),
                                        modifier = Modifier.weight(1f).testTag("ai_parse_shopping_btn")
                                    ) {
                                        Icon(Icons.Default.AutoAwesome, contentDescription = null)
                                        Spacer(Modifier.width(6.dp))
                                        Text("AI Structure")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Default.PhotoLibrary, contentDescription = null)
                                        Spacer(Modifier.width(6.dp))
                                        Text(refPhotoLabel ?: "Ref Photo")
                                    }
                                }

                                when (aiPlanState) {
                                    is UiState.Loading -> Row(verticalAlignment = Alignment.CenterVertically) {
                                        CircularProgressIndicator(modifier = Modifier.height(18.dp).width(18.dp), strokeWidth = 2.dp)
                                        Spacer(Modifier.width(8.dp))
                                        Text("AI organizing Kenyan shopping list...")
                                    }
                                    is UiState.Error -> Text(aiPlanState.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                                    is UiState.Success -> aiPlanState.data?.let { plan ->
                                        Surface(shape = RoundedCornerShape(12.dp), color = TembezaGoldContainer, modifier = Modifier.fillMaxWidth()) {
                                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Text("AI Estimated Budget: ${formatKes(plan.estimatedBudgetKes)}", style = MaterialTheme.typography.titleSmall)
                                                Text("Suggested Brands: ${plan.suggestedBrands}", style = MaterialTheme.typography.bodySmall)
                                                Text("Tip: ${plan.shopperTip}", style = MaterialTheme.typography.bodySmall)
                                                Text(
                                                    "Tap to apply AI items & budget",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = TembezaRed,
                                                    modifier = Modifier.clickable {
                                                        rawShoppingList = plan.normalizedItems.joinToString("\n")
                                                        preferredBrands = plan.suggestedBrands
                                                        spendingCapText = plan.estimatedBudgetKes.toString()
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }

                                Button(
                                    onClick = {
                                        onSubmitPersonalShopping(
                                            user?.fullName ?: "Customer",
                                            preferredStore,
                                            rawShoppingList,
                                            preferredBrands,
                                            spendingCapText.toLongOrNull() ?: 1500L,
                                            shopperInstructions
                                        )
                                    },
                                    enabled = rawShoppingList.isNotBlank(),
                                    colors = ButtonDefaults.buttonColors(containerColor = TembezaRed),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("submit_shopper_button")
                                ) {
                                    Icon(Icons.Default.ShoppingBag, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Submit to Personal Shopper")
                                }
                            }
                        }
                    }

                    item { Text("Your Personal Shopping Requests", style = MaterialTheme.typography.titleMedium) }
                    when (shoppingRequestsState) {
                        is UiState.Loading -> item { Text("Loading requests...") }
                        is UiState.Error -> item { Text(shoppingRequestsState.message, color = MaterialTheme.colorScheme.error) }
                        is UiState.Success -> {
                            items(shoppingRequestsState.data, key = { it.id }) { req ->
                                Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text(req.preferredStore, style = MaterialTheme.typography.titleSmall)
                                            StatusPill(req.status)
                                        }
                                        Text("Budget Cap: ${formatKes(req.spendingLimitKes)}", style = MaterialTheme.typography.labelMedium)
                                        Text(req.itemsList, style = MaterialTheme.typography.bodySmall)
                                        if (req.budgetApprovalStatus == "approval_requested") {
                                            Text(
                                                "Shopper reported actual total ${formatKes(req.actualSpendKes)} exceeds cap. Approve?",
                                                color = TembezaRed,
                                                style = MaterialTheme.typography.labelMedium
                                            )
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Button(onClick = { onRespondBudgetApproval(req.id, true) }) { Text("Approve") }
                                                OutlinedButton(onClick = { onRespondBudgetApproval(req.id, false) }) { Text("Reject") }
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
