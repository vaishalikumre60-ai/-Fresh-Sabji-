package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.AuthScreen
import com.example.auth.authStateFlow
import com.example.auth.signOutUser
import com.example.data.FreshSabjiRepository
import com.example.model.AppLanguage
import com.example.model.biText
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.CartCheckoutSheet
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.OrdersAndAddressesScreen
import com.example.ui.screens.launchWhatsAppOrder
import com.example.ui.theme.FreshSabjiTheme
import com.example.ui.viewmodel.FreshSabjiViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

enum class MainTab {
    SHOP,
    ORDERS,
    ADMIN,
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FreshSabjiTheme {
                FreshSabjiApp()
            }
        }
    }
}

@Composable
fun FreshSabjiApp() {
    val auth = remember { Firebase.auth }
    var currentUser by remember { mutableStateOf(auth.currentUser) }
    val userStream by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    LaunchedEffect(userStream) {
        currentUser = userStream
    }

    var authLanguage by rememberSaveable { mutableStateOf(AppLanguage.EN) }

    val activeUser = currentUser
    if (activeUser == null) {
        AuthScreen(
            language = authLanguage,
            onToggleLanguage = {
                authLanguage = if (authLanguage == AppLanguage.EN) AppLanguage.HI else AppLanguage.EN
            },
            onAuthSuccess = { currentUser = auth.currentUser }
        )
    } else {
        key(activeUser.uid) {
            FreshSabjiSignedInShell(
                user = activeUser,
                initialLanguage = authLanguage,
                onSignedOut = { currentUser = null }
            )
        }
    }
}

@Composable
private fun FreshSabjiSignedInShell(
    user: FirebaseUser,
    initialLanguage: AppLanguage,
    onSignedOut: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: FreshSabjiViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                FreshSabjiViewModel(
                    repository = FreshSabjiRepository(db),
                    currentUserId = user.uid,
                    userEmail = user.email,
                    isEmailVerified = user.isEmailVerified,
                    userDisplayName = user.displayName,
                )
            }
        }
    )

    LaunchedEffect(initialLanguage) {
        viewModel.setLanguage(initialLanguage)
    }

    FreshSabjiMainContent(
        viewModel = viewModel,
        onSignOut = {
            signOutUser(credentialManager, scope, onSignOutComplete = onSignedOut)
        }
    )
}

@Composable
fun FreshSabjiMainContent(
    viewModel: FreshSabjiViewModel,
    onSignOut: () -> Unit,
) {
    val context = LocalContext.current
    val language by viewModel.language.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val filteredVegetables by viewModel.filteredVegetables.collectAsStateWithLifecycle()
    val allCatalog by viewModel.catalogState.collectAsStateWithLifecycle()
    val cartItems by viewModel.cartItems.collectAsStateWithLifecycle()
    val cartSubtotal by viewModel.cartSubtotal.collectAsStateWithLifecycle()
    val savedAddresses by viewModel.savedAddressesState.collectAsStateWithLifecycle()
    val customerOrders by viewModel.customerOrdersState.collectAsStateWithLifecycle()
    val adminOrders by viewModel.adminOrdersState.collectAsStateWithLifecycle()
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val isPlacingOrder by viewModel.isPlacingOrder.collectAsStateWithLifecycle()
    val lastPlacedOrder by viewModel.lastPlacedOrder.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    var currentTab by rememberSaveable { mutableStateOf(MainTab.SHOP) }
    var showCartSheet by rememberSaveable { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    // Return to Shop on hardware Back from secondary tabs
    BackHandler(enabled = currentTab != MainTab.SHOP) {
        currentTab = MainTab.SHOP
    }

    val totalCartCount = remember(cartItems) { cartItems.sumOf { it.quantity } }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideScreen = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!isWideScreen) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 4.dp
                    ) {
                        NavigationBarItem(
                            selected = currentTab == MainTab.SHOP,
                            onClick = { currentTab = MainTab.SHOP },
                            icon = {
                                Icon(
                                    imageVector = if (currentTab == MainTab.SHOP) Icons.Filled.Storefront else Icons.Outlined.Storefront,
                                    contentDescription = "Shop"
                                )
                            },
                            label = { Text(biText("Shop", "दुकान", language)) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer
                            ),
                            modifier = Modifier.testTag("nav_tab_shop")
                        )
                        NavigationBarItem(
                            selected = showCartSheet,
                            onClick = { showCartSheet = true },
                            icon = {
                                BadgedBox(
                                    badge = {
                                        if (totalCartCount > 0) {
                                            Badge { Text("$totalCartCount") }
                                        }
                                    }
                                ) {
                                    Icon(Icons.Filled.ShoppingCart, contentDescription = "Cart")
                                }
                            },
                            label = { Text(biText("Cart", "कार्ट", language)) },
                            modifier = Modifier.testTag("nav_tab_cart")
                        )
                        NavigationBarItem(
                            selected = currentTab == MainTab.ORDERS,
                            onClick = { currentTab = MainTab.ORDERS },
                            icon = {
                                Icon(
                                    imageVector = if (currentTab == MainTab.ORDERS) Icons.AutoMirrored.Filled.ReceiptLong else Icons.AutoMirrored.Outlined.ReceiptLong,
                                    contentDescription = "Orders"
                                )
                            },
                            label = { Text(biText("Orders", "ऑर्डर", language)) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer
                            ),
                            modifier = Modifier.testTag("nav_tab_orders")
                        )
                        if (isAdmin) {
                            NavigationBarItem(
                                selected = currentTab == MainTab.ADMIN,
                                onClick = { currentTab = MainTab.ADMIN },
                                icon = {
                                    Icon(
                                        imageVector = if (currentTab == MainTab.ADMIN) Icons.Filled.AdminPanelSettings else Icons.Outlined.AdminPanelSettings,
                                        contentDescription = "Admin"
                                    )
                                },
                                label = { Text(biText("Admin", "एडमिन", language)) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                ),
                                modifier = Modifier.testTag("nav_tab_admin")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isWideScreen) {
                    NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                        NavigationRailItem(
                            selected = currentTab == MainTab.SHOP,
                            onClick = { currentTab = MainTab.SHOP },
                            icon = { Icon(Icons.Filled.Storefront, contentDescription = "Shop") },
                            label = { Text(biText("Shop", "दुकान", language)) }
                        )
                        NavigationRailItem(
                            selected = showCartSheet,
                            onClick = { showCartSheet = true },
                            icon = {
                                BadgedBox(badge = { if (totalCartCount > 0) Badge { Text("$totalCartCount") } }) {
                                    Icon(Icons.Filled.ShoppingCart, contentDescription = "Cart")
                                }
                            },
                            label = { Text(biText("Cart", "कार्ट", language)) }
                        )
                        NavigationRailItem(
                            selected = currentTab == MainTab.ORDERS,
                            onClick = { currentTab = MainTab.ORDERS },
                            icon = { Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = "Orders") },
                            label = { Text(biText("Orders", "ऑर्डर", language)) }
                        )
                        if (isAdmin) {
                            NavigationRailItem(
                                selected = currentTab == MainTab.ADMIN,
                                onClick = { currentTab = MainTab.ADMIN },
                                icon = { Icon(Icons.Filled.AdminPanelSettings, contentDescription = "Admin") },
                                label = { Text(biText("Admin", "एडमिन", language)) }
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    when (currentTab) {
                        MainTab.SHOP -> HomeScreen(
                            vegetablesState = filteredVegetables,
                            cartItems = cartItems,
                            cartSubtotal = cartSubtotal,
                            searchQuery = searchQuery,
                            selectedCategory = selectedCategory,
                            language = language,
                            userDisplayName = viewModel.userDisplayName,
                            onSearchChange = viewModel::updateSearchQuery,
                            onSelectCategory = viewModel::selectCategory,
                            onToggleLanguage = viewModel::toggleLanguage,
                            onAddToCart = viewModel::addToCart,
                            onIncrementCart = viewModel::incrementCartItem,
                            onDecrementCart = viewModel::decrementCartItem,
                            onOpenCart = { showCartSheet = true },
                            onSignOutClick = onSignOut
                        )

                        MainTab.ORDERS -> OrdersAndAddressesScreen(
                            ordersState = customerOrders,
                            addressesState = savedAddresses,
                            defaultName = viewModel.userDisplayName.orEmpty(),
                            language = language,
                            onSaveAddress = viewModel::saveAddress,
                            onDeleteAddress = viewModel::deleteAddress,
                            onCancelOrder = viewModel::cancelPendingOrder,
                            onWhatsAppSent = viewModel::markOrderWhatsappSent
                        )

                        MainTab.ADMIN -> AdminDashboardScreen(
                            isAdmin = isAdmin,
                            vegetablesState = allCatalog,
                            adminOrdersState = adminOrders,
                            language = language,
                            onSeedDefaults = viewModel::seedCatalogAdmin,
                            onSaveVegetable = viewModel::saveVegetableAdmin,
                            onQuickUpdatePriceStock = viewModel::updatePriceAndStockAdmin,
                            onDeleteVegetable = viewModel::deleteVegetableAdmin,
                            onUpdateOrderStatus = viewModel::updateOrderStatusAdmin
                        )
                    }
                }
            }
        }
    }

    if (showCartSheet) {
        val addresses = (savedAddresses as? com.example.ui.viewmodel.UiState.Success)?.data.orEmpty()
        CartCheckoutSheet(
            cartItems = cartItems,
            cartSubtotal = cartSubtotal,
            savedAddresses = addresses,
            defaultCustomerName = viewModel.userDisplayName.orEmpty(),
            language = language,
            isPlacingOrder = isPlacingOrder,
            lastPlacedOrder = lastPlacedOrder,
            onIncrement = viewModel::incrementCartItem,
            onDecrement = viewModel::decrementCartItem,
            onRemove = viewModel::removeFromCart,
            onPlaceOrder = { name, phone, address, saveAddr, label ->
                viewModel.placeOrder(
                    customerName = name,
                    phoneNumber = phone,
                    deliveryAddress = address,
                    saveAddressForFuture = saveAddr,
                    addressLabel = label,
                    onOrderSuccess = { order ->
                        viewModel.markOrderWhatsappSent(order.id)
                        launchWhatsAppOrder(context, order, language)
                    }
                )
            },
            onOrderWhatsAppLaunched = viewModel::markOrderWhatsappSent,
            onDismiss = {
                viewModel.clearLastPlacedOrder()
                showCartSheet = false
            }
        )
    }
}
