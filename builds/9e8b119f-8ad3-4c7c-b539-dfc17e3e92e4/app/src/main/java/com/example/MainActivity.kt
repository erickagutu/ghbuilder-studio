package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.TembezaAiAssistant
import com.example.core.TembezaStrings
import com.example.core.configureAppCheck
import com.example.data.TembezaCustomerRepository
import com.example.data.TembezaOperationsRepository
import com.example.data.authStateFlow
import com.example.data.signOutTembeza
import com.example.model.Merchant
import com.example.model.UiState
import com.example.ui.screens.ActivitySupportScreen
import com.example.ui.screens.AdminAndIntegrationsScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CourierLogisticsScreen
import com.example.ui.screens.CustomerHomeScreen
import com.example.ui.screens.FoodMarketplaceScreen
import com.example.ui.screens.GroceryAndShopperScreen
import com.example.ui.screens.MerchantPortalScreen
import com.example.ui.screens.OrdersHubScreen
import com.example.ui.screens.ParcelDeliveryScreen
import com.example.ui.screens.ProfileAndRolesScreen
import com.example.ui.screens.RideHailingScreen
import com.example.ui.screens.RiderDriverConsoleScreen
import com.example.ui.screens.ServiceDestination
import com.example.ui.screens.TembezaAiAssistantSheet
import com.example.ui.screens.WalletPaymentsScreen
import com.example.ui.theme.TembezaChapChapTheme
import com.example.viewmodel.TembezaViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private enum class MainTab(val route: String, val icon: ImageVector) {
    HOME("tab_home", Icons.Default.Home),
    ORDERS("tab_orders", Icons.Default.ReceiptLong),
    ACTIVITY("tab_activity", Icons.Default.Notifications),
    WALLET("tab_wallet", Icons.Default.AccountBalanceWallet),
    PROFILE("tab_profile", Icons.Default.Person)
}

private enum class ActiveSubScreen {
    NONE,
    RIDE,
    FOOD,
    GROCERY,
    PARCEL,
    COURIER,
    RIDER_CONSOLE,
    MERCHANT_PORTAL,
    ADMIN_CONSOLE
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            TembezaChapChapTheme {
                TembezaAppRoot()
            }
        }
    }
}

@Composable
private fun TembezaAppRoot() {
    val authFlow = remember { Firebase.auth.authStateFlow() }
    val currentUser by authFlow.collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = {})
    } else {
        key(user.uid) {
            val isBootstrappedAdmin = user.email == "agootooz@gmail.com" && user.isEmailVerified
            val vm: TembezaViewModel = viewModel(
                key = user.uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY])
                        val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                        TembezaViewModel(
                            customerRepo = TembezaCustomerRepository(db),
                            opsRepo = TembezaOperationsRepository(db),
                            aiAssistant = TembezaAiAssistant(),
                            currentUserId = user.uid,
                            isBootstrappedAdmin = isBootstrappedAdmin
                        )
                    }
                }
            )
            AuthenticatedSuperAppShell(vm = vm)
        }
    }
}

@Composable
private fun AuthenticatedSuperAppShell(vm: TembezaViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    // Request POST_NOTIFICATIONS on Android 13+ when signed in
    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    val userState by vm.userAccount.collectAsStateWithLifecycle()
    val walletState by vm.wallet.collectAsStateWithLifecycle()
    val merchantsState by vm.merchants.collectAsStateWithLifecycle()
    val myRidesState by vm.myRides.collectAsStateWithLifecycle()
    val myFoodOrdersState by vm.myFoodOrders.collectAsStateWithLifecycle()
    val myGroceryOrdersState by vm.myGroceryOrders.collectAsStateWithLifecycle()
    val myShoppingState by vm.myShoppingRequests.collectAsStateWithLifecycle()
    val myParcelsState by vm.myParcels.collectAsStateWithLifecycle()
    val myCourierState by vm.myCourierShipments.collectAsStateWithLifecycle()
    val myPaymentsState by vm.myPayments.collectAsStateWithLifecycle()
    val myNotificationsState by vm.myNotifications.collectAsStateWithLifecycle()
    val myTicketsState by vm.mySupportTickets.collectAsStateWithLifecycle()
    val pricingRulesState by vm.pricingRules.collectAsStateWithLifecycle()
    val promotionsState by vm.promotions.collectAsStateWithLifecycle()

    val riderProfileState by vm.myRiderProfile.collectAsStateWithLifecycle()
    val availableRidesState by vm.availableRides.collectAsStateWithLifecycle()
    val assignedRidesState by vm.myAssignedRides.collectAsStateWithLifecycle()
    val readyFoodState by vm.readyFoodDeliveries.collectAsStateWithLifecycle()
    val availableParcelsState by vm.availableParcels.collectAsStateWithLifecycle()
    val ownedMerchantsState by vm.myOwnedMerchants.collectAsStateWithLifecycle()
    val merchantOrdersState by vm.merchantOrders.collectAsStateWithLifecycle()

    val adminUsersState = vm.adminUsers?.collectAsStateWithLifecycle()?.value
    val adminRidersState = vm.adminRiders?.collectAsStateWithLifecycle()?.value
    val adminWithdrawalsState = vm.adminWithdrawals?.collectAsStateWithLifecycle()?.value
    val adminPaymentsState = vm.adminPayments?.collectAsStateWithLifecycle()?.value

    val selectedProductsState by vm.selectedMerchantProducts.collectAsStateWithLifecycle()
    val cartItems by vm.cartItems.collectAsStateWithLifecycle()
    val gpsLabel by vm.gpsLocationLabel.collectAsStateWithLifecycle()
    val statusBanner by vm.statusBanner.collectAsStateWithLifecycle()
    val aiChatState by vm.aiChatState.collectAsStateWithLifecycle()
    val aiShoppingPlanState by vm.aiShoppingPlanState.collectAsStateWithLifecycle()

    LaunchedEffect(statusBanner) {
        val msg = statusBanner
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            vm.clearBanner()
        }
    }

    val user = (userState as? UiState.Success)?.data
    val strings = remember(user?.preferredLanguage) {
        TembezaStrings.forLanguage(user?.preferredLanguage ?: "en")
    }
    val pricingRules = (pricingRulesState as? UiState.Success)?.data.orEmpty()
    val promotions = (promotionsState as? UiState.Success)?.data.orEmpty()

    var currentTab by remember { mutableStateOf(MainTab.HOME) }
    var subScreen by remember { mutableStateOf(ActiveSubScreen.NONE) }
    var selectedMerchant by remember { mutableStateOf<Merchant?>(null) }
    var showAiSheet by remember { mutableStateOf(false) }

    val openService: (ServiceDestination) -> Unit = { dest ->
        subScreen = when (dest) {
            ServiceDestination.RIDE -> ActiveSubScreen.RIDE
            ServiceDestination.FOOD -> ActiveSubScreen.FOOD
            ServiceDestination.GROCERY -> ActiveSubScreen.GROCERY
            ServiceDestination.PARCEL -> ActiveSubScreen.PARCEL
            ServiceDestination.COURIER -> ActiveSubScreen.COURIER
        }
    }

    val tabLabels = mapOf(
        MainTab.HOME to strings.navHome,
        MainTab.ORDERS to strings.navOrders,
        MainTab.ACTIVITY to strings.navActivity,
        MainTab.WALLET to strings.navWallet,
        MainTab.PROFILE to strings.navProfile
    )

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useRail && subScreen == ActiveSubScreen.NONE) {
                    NavigationBar {
                        MainTab.entries.forEach { tab ->
                            NavigationBarItem(
                                selected = currentTab == tab,
                                onClick = { currentTab = tab },
                                icon = { Icon(tab.icon, contentDescription = tabLabels[tab]) },
                                label = { Text(tabLabels[tab] ?: tab.name) },
                                modifier = Modifier.testTag("nav_${tab.route}")
                            )
                        }
                    }
                }
            }
        ) { paddingValues ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                if (useRail && subScreen == ActiveSubScreen.NONE) {
                    NavigationRail {
                        MainTab.entries.forEach { tab ->
                            NavigationRailItem(
                                selected = currentTab == tab,
                                onClick = { currentTab = tab },
                                icon = { Icon(tab.icon, contentDescription = tabLabels[tab]) },
                                label = { Text(tabLabels[tab] ?: tab.name) }
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    when (subScreen) {
                        ActiveSubScreen.RIDE -> RideHailingScreen(
                            user = user,
                            gpsLabel = gpsLabel,
                            pricingRules = pricingRules,
                            ridesState = myRidesState,
                            onDetectLocation = vm::updateGpsLocationLabel,
                            onRequestRide = vm::requestRide,
                            onCancelRide = vm::cancelRide,
                            onBack = { subScreen = ActiveSubScreen.NONE }
                        )

                        ActiveSubScreen.FOOD -> FoodMarketplaceScreen(
                            user = user,
                            gpsLabel = gpsLabel,
                            merchantsState = merchantsState,
                            selectedMerchant = selectedMerchant,
                            productsState = selectedProductsState,
                            cartItems = cartItems,
                            onSelectMerchant = { merchant ->
                                selectedMerchant = merchant
                                vm.loadProductsForMerchant(merchant.id)
                            },
                            onAddToCart = vm::addToCart,
                            onRemoveFromCart = vm::removeFromCart,
                            onCheckoutFood = vm::checkoutFoodOrders,
                            onBack = { subScreen = ActiveSubScreen.NONE }
                        )

                        ActiveSubScreen.GROCERY -> GroceryAndShopperScreen(
                            user = user,
                            gpsLabel = gpsLabel,
                            merchantsState = merchantsState,
                            selectedMerchant = selectedMerchant,
                            productsState = selectedProductsState,
                            promotions = promotions,
                            cartItems = cartItems,
                            shoppingRequestsState = myShoppingState,
                            aiPlanState = aiShoppingPlanState,
                            onSelectMerchant = { merchant ->
                                selectedMerchant = merchant
                                vm.loadProductsForMerchant(merchant.id)
                            },
                            onAddToCart = vm::addToCart,
                            onCheckoutGrocery = vm::checkoutGroceryOrders,
                            onParseWithAi = vm::interpretShoppingNotesWithAi,
                            onSubmitPersonalShopping = vm::submitShoppingRequest,
                            onRespondBudgetApproval = vm::respondToBudgetApproval,
                            onBack = { subScreen = ActiveSubScreen.NONE }
                        )

                        ActiveSubScreen.PARCEL -> ParcelDeliveryScreen(
                            user = user,
                            gpsLabel = gpsLabel,
                            pricingRules = pricingRules,
                            parcelsState = myParcelsState,
                            onBookParcel = vm::bookParcel,
                            onBack = { subScreen = ActiveSubScreen.NONE }
                        )

                        ActiveSubScreen.COURIER -> CourierLogisticsScreen(
                            user = user,
                            gpsLabel = gpsLabel,
                            pricingRules = pricingRules,
                            shipmentsState = myCourierState,
                            onBookCourier = vm::bookCourierShipment,
                            onBack = { subScreen = ActiveSubScreen.NONE }
                        )

                        ActiveSubScreen.RIDER_CONSOLE -> RiderDriverConsoleScreen(
                            user = user,
                            gpsLabel = gpsLabel,
                            riderProfileState = riderProfileState,
                            availableRidesState = availableRidesState,
                            assignedRidesState = assignedRidesState,
                            readyFoodState = readyFoodState,
                            availableParcelsState = availableParcelsState,
                            onSubmitApplication = vm::submitRiderApplication,
                            onToggleOnline = vm::toggleRiderOnline,
                            onAcceptRide = vm::acceptRideJob,
                            onUpdateRideProgress = vm::updateRideProgress,
                            onAcceptFood = vm::acceptFoodJob,
                            onAcceptParcel = vm::acceptParcelJob,
                            onRequestWithdrawal = vm::requestWithdrawal,
                            onBack = { subScreen = ActiveSubScreen.NONE }
                        )

                        ActiveSubScreen.MERCHANT_PORTAL -> MerchantPortalScreen(
                            gpsLabel = gpsLabel,
                            ownedMerchantsState = ownedMerchantsState,
                            merchantOrdersState = merchantOrdersState,
                            onRegisterMerchant = vm::registerMerchantStore,
                            onAddProduct = vm::addProductToStore,
                            onUpdateOrderStatus = vm::updateMerchantOrder,
                            onBack = { subScreen = ActiveSubScreen.NONE }
                        )

                        ActiveSubScreen.ADMIN_CONSOLE -> AdminAndIntegrationsScreen(
                            adminUsersState = adminUsersState,
                            adminRidersState = adminRidersState,
                            adminWithdrawalsState = adminWithdrawalsState,
                            adminPaymentsState = adminPaymentsState,
                            pricingRules = pricingRules,
                            onInitializeMarketplace = vm::adminInitializeMarketplace,
                            onApproveRider = vm::adminApproveRider,
                            onSavePricingRule = vm::adminSavePricingRule,
                            onCreatePromo = vm::adminCreatePromo,
                            onBack = { subScreen = ActiveSubScreen.NONE }
                        )

                        ActiveSubScreen.NONE -> when (currentTab) {
                            MainTab.HOME -> CustomerHomeScreen(
                                strings = strings,
                                user = user,
                                walletState = walletState,
                                merchantsState = merchantsState,
                                promotionsState = promotionsState,
                                ridesState = myRidesState,
                                foodOrdersState = myFoodOrdersState,
                                notificationsState = myNotificationsState,
                                gpsLabel = gpsLabel,
                                isAdmin = vm.isBootstrappedAdmin,
                                onDetectLocation = vm::updateGpsLocationLabel,
                                onOpenService = openService,
                                onOpenMerchant = { merchant ->
                                    selectedMerchant = merchant
                                    vm.loadProductsForMerchant(merchant.id)
                                    subScreen = if (merchant.merchantType == "restaurant") {
                                        ActiveSubScreen.FOOD
                                    } else {
                                        ActiveSubScreen.GROCERY
                                    }
                                },
                                onOpenWallet = { currentTab = MainTab.WALLET },
                                onOpenNotifications = { currentTab = MainTab.ACTIVITY },
                                onOpenAiConcierge = { showAiSheet = true },
                                onSeedMarketplace = vm::adminInitializeMarketplace
                            )

                            MainTab.ORDERS -> OrdersHubScreen(
                                ridesState = myRidesState,
                                foodOrdersState = myFoodOrdersState,
                                groceryOrdersState = myGroceryOrdersState,
                                shoppingRequestsState = myShoppingState,
                                parcelsState = myParcelsState,
                                courierShipmentsState = myCourierState,
                                onCancelRide = vm::cancelRide,
                                onRespondShoppingBudget = vm::respondToBudgetApproval
                            )

                            MainTab.ACTIVITY -> ActivitySupportScreen(
                                user = user,
                                notificationsState = myNotificationsState,
                                ticketsState = myTicketsState,
                                onMarkNotificationRead = vm::markNotificationRead,
                                onSubmitTicket = vm::submitTicket,
                                onOpenAiConcierge = { showAiSheet = true }
                            )

                            MainTab.WALLET -> WalletPaymentsScreen(
                                walletState = walletState,
                                paymentsState = myPaymentsState,
                                promotionsState = promotionsState
                            )

                            MainTab.PROFILE -> ProfileAndRolesScreen(
                                user = user,
                                isBootstrappedAdmin = vm.isBootstrappedAdmin,
                                onSaveProfile = vm::updateProfile,
                                onSubmitDeletionRequest = vm::submitTicket,
                                onOpenRiderConsole = { subScreen = ActiveSubScreen.RIDER_CONSOLE },
                                onOpenMerchantPortal = { subScreen = ActiveSubScreen.MERCHANT_PORTAL },
                                onOpenAdminConsole = { subScreen = ActiveSubScreen.ADMIN_CONSOLE },
                                onSignOut = { signOutTembeza(credentialManager, scope) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAiSheet) {
        TembezaAiAssistantSheet(
            aiState = aiChatState,
            onAsk = vm::askAiConcierge,
            onDismiss = { showAiSheet = false }
        )
    }
}
