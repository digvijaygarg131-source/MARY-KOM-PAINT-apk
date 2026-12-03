package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.RequestQuote
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.RequestQuote
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.authStateFlow
import com.example.auth.signOut
import com.example.data.repository.PaintOrderRepository
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CartCheckoutScreen
import com.example.ui.screens.InquiryScreen
import com.example.ui.screens.OrdersInquiriesScreen
import com.example.ui.screens.ShopScreen
import com.example.ui.theme.MaryKomPaintTheme
import com.example.ui.theme.NavyDeep
import com.example.ui.viewmodel.StoreViewModel
import com.example.util.DrawableBitmapCache
import com.example.util.OwnerDispatchHelper
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class StoreTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    SHOP("Shop", Icons.Filled.Storefront, Icons.Outlined.Storefront),
    CART("Cart", Icons.Filled.ShoppingCart, Icons.Outlined.ShoppingCart),
    INQUIRY("Inquiry", Icons.Filled.RequestQuote, Icons.Outlined.RequestQuote),
    ORDERS("Orders", Icons.Filled.ReceiptLong, Icons.Outlined.ReceiptLong)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val appCtx = applicationContext
        lifecycleScope.launch(Dispatchers.IO) {
            runCatching { Firebase.auth }
            runCatching {
                val databaseId = appCtx.getString(R.string.firestore_database_id)
                FirebaseFirestore.getInstance(databaseId)
            }
            DrawableBitmapCache.preloadDrawables(
                appCtx,
                R.drawable.img_launcher_logo,
                R.drawable.img_hero_banner,
                R.drawable.img_wood_coatings,
                R.drawable.img_paint_thinners,
                R.drawable.img_melamine_finishes
            )
        }
        setContent {
            MaryKomPaintTheme {
                AppNavigation()
            }
        }
    }
}

@Composable
fun AppNavigation(auth: FirebaseAuth? = null) {
    val resolvedAuth by produceState(initialValue = auth, key1 = auth) {
        if (value == null) {
            value = withContext(Dispatchers.IO) { Firebase.auth }
        }
    }
    val activeAuth = resolvedAuth
    if (activeAuth == null) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = NavyDeep
        ) {}
        return
    }

    val currentUser by activeAuth.authStateFlow().collectAsStateWithLifecycle(initialValue = activeAuth.currentUser)
    val user = currentUser

    if (user == null) {
        AuthScreen(onAuthSuccess = {})
    } else {
        val uid = user.uid
        val displayName = user.displayName ?: ""
        val isVerifiedAdmin = user.isEmailVerified &&
            user.email.equals("nitingarg148@gmail.com", ignoreCase = true)

        key(uid) {
            MainStoreScaffold(
                currentUserId = uid,
                userDisplayName = displayName,
                isVerifiedAdmin = isVerifiedAdmin
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainStoreScaffold(
    currentUserId: String,
    userDisplayName: String,
    isVerifiedAdmin: Boolean
) {
    val context = LocalContext.current
    val appCtx = context.applicationContext
    val databaseId = remember(appCtx) { appCtx.getString(R.string.firestore_database_id) }
    val firestoreDb by produceState<FirebaseFirestore?>(initialValue = null, key1 = databaseId) {
        value = withContext(Dispatchers.IO) {
            FirebaseFirestore.getInstance(databaseId)
        }
    }
    val readyDb = firestoreDb
    if (readyDb == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        )
        return
    }

    val scope = rememberCoroutineScope()
    val credentialManagerLazy = remember(context) { lazy { CredentialManager.create(context) } }
    val snackbarHostState = remember { SnackbarHostState() }

    val viewModel: StoreViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                StoreViewModel(
                    repository = PaintOrderRepository(readyDb, app),
                    currentUserId = currentUserId,
                    userDisplayName = userDisplayName,
                    isVerifiedAdmin = isVerifiedAdmin
                )
            }
        }
    )

    var activeTab by rememberSaveable { mutableStateOf(StoreTab.SHOP) }
    val saveableStateHolder = rememberSaveableStateHolder()

    LaunchedEffect(Unit) {
        DrawableBitmapCache.preloadDrawables(
            appCtx,
            R.drawable.img_hero_banner,
            R.drawable.img_wood_coatings,
            R.drawable.img_paint_thinners,
            R.drawable.img_melamine_finishes
        )
    }

    val products by viewModel.filteredProducts.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val cartItems by viewModel.cartItems.collectAsStateWithLifecycle()
    val cartTotalCount by viewModel.cartTotalCount.collectAsStateWithLifecycle()
    val cartTotalAmount by viewModel.cartTotalAmount.collectAsStateWithLifecycle()
    val cartTotalLitres by viewModel.cartTotalLitres.collectAsStateWithLifecycle()
    val checkoutForm by viewModel.checkoutForm.collectAsStateWithLifecycle()
    val inquiryForm by viewModel.inquiryForm.collectAsStateWithLifecycle()
    val ownerConfig by viewModel.ownerConfig.collectAsStateWithLifecycle()
    val lastPlacedOrder by viewModel.lastPlacedOrder.collectAsStateWithLifecycle()
    val lastSubmittedInquiry by viewModel.lastSubmittedInquiry.collectAsStateWithLifecycle()
    val ownerModeEnabled by viewModel.ownerModeEnabled.collectAsStateWithLifecycle()
    val actionError by viewModel.actionError.collectAsStateWithLifecycle()

    LaunchedEffect(actionError) {
        val msg = actionError
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearActionError()
        }
    }

    BackHandler(enabled = activeTab != StoreTab.SHOP) {
        activeTab = StoreTab.SHOP
    }

    val density = LocalDensity.current
    var useNavRail by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { size ->
                val widthDp = with(density) { size.width.toDp() }
                val shouldUseRail = widthDp >= 600.dp
                if (useNavRail != shouldUseRail) {
                    useNavRail = shouldUseRail
                }
            }
    ) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White
                            )
                            Text(
                                text = "${ownerConfig.shopLocation} • Owner: ${ownerConfig.ownerName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.82f)
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { OwnerDispatchHelper.dialOwner(context, ownerConfig.ownerPhone) },
                            modifier = Modifier.testTag("top_call_owner_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Call,
                                contentDescription = "Call Nitin Garg",
                                tint = MaterialTheme.colorScheme.secondary
                            )
                        }
                        IconButton(
                            onClick = { activeTab = StoreTab.CART },
                            modifier = Modifier.testTag("top_cart_button")
                        ) {
                            BadgedBox(
                                badge = {
                                    if (cartTotalCount > 0) {
                                        Badge(containerColor = MaterialTheme.colorScheme.secondary) {
                                            Text(cartTotalCount.toString(), color = Color.White)
                                        }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ShoppingCart,
                                    contentDescription = "Open Cart",
                                    tint = Color.White
                                )
                            }
                        }
                        IconButton(
                            onClick = {
                                signOut(credentialManager = credentialManagerLazy.value, scope = scope)
                            },
                            modifier = Modifier.testTag("sign_out_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Logout,
                                contentDescription = "Sign Out",
                                tint = Color.White
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    )
                )
            },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        StoreTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { activeTab = tab },
                                icon = {
                                    TabIconWithBadge(
                                        tab = tab,
                                        selected = selected,
                                        cartCount = cartTotalCount
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("bottom_nav_${tab.name.lowercase()}")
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
                if (useNavRail) {
                    NavigationRail(
                        modifier = Modifier.fillMaxHeight(),
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        StoreTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { activeTab = tab },
                                icon = {
                                    TabIconWithBadge(
                                        tab = tab,
                                        selected = selected,
                                        cartCount = cartTotalCount
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("rail_nav_${tab.name.lowercase()}")
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    saveableStateHolder.SaveableStateProvider(activeTab) {
                        when (activeTab) {
                            StoreTab.SHOP -> ShopScreen(
                                products = products,
                                searchQuery = searchQuery,
                                selectedCategory = selectedCategory,
                                ownerConfig = ownerConfig,
                                onSearchQueryChange = viewModel::updateSearchQuery,
                                onCategorySelected = viewModel::selectCategory,
                                onAddToCart = { product, unit, qty ->
                                    viewModel.addToCart(product, unit, qty)
                                    scope.launch {
                                        snackbarHostState.showSnackbar("Added ${product.name} (${qty} × ${unit.shortLabel}) to Cart")
                                    }
                                },
                                onBuyNow = { product, unit, qty ->
                                    viewModel.buyNow(product, unit, qty)
                                    activeTab = StoreTab.CART
                                },
                                onOpenInquiry = { activeTab = StoreTab.INQUIRY },
                                modifier = Modifier.fillMaxSize()
                            )

                            StoreTab.CART -> CartCheckoutScreen(
                                cartItems = cartItems,
                                totalAmount = cartTotalAmount,
                                totalLitres = cartTotalLitres,
                                formState = checkoutForm,
                                ownerConfig = ownerConfig,
                                lastPlacedOrder = lastPlacedOrder,
                                onUpdateQuantity = viewModel::updateCartItemQuantity,
                                onUpdateUnit = viewModel::updateCartItemUnit,
                                onRemoveItem = viewModel::removeCartItem,
                                onUpdateForm = viewModel::updateCheckoutForm,
                                onPlaceOrder = viewModel::placeOrder,
                                onDismissOrderDialog = viewModel::dismissPlacedOrderDialog,
                                onBrowseCatalog = { activeTab = StoreTab.SHOP },
                                onGoToOrders = { activeTab = StoreTab.ORDERS },
                                modifier = Modifier.fillMaxSize()
                            )

                            StoreTab.INQUIRY -> InquiryScreen(
                                formState = inquiryForm,
                                ownerConfig = ownerConfig,
                                lastSubmittedInquiry = lastSubmittedInquiry,
                                onUpdateForm = viewModel::updateInquiryForm,
                                onSubmitInquiry = viewModel::submitInquiry,
                                onDismissDialog = viewModel::dismissSubmittedInquiryDialog,
                                onViewInquiries = { activeTab = StoreTab.ORDERS },
                                modifier = Modifier.fillMaxSize()
                            )

                            StoreTab.ORDERS -> OrdersInquiriesScreen(
                                ordersStateFlow = viewModel.ordersState,
                                inquiriesStateFlow = viewModel.inquiriesState,
                                ownerConfig = ownerConfig,
                                isVerifiedAdmin = isVerifiedAdmin,
                                ownerModeEnabled = ownerModeEnabled,
                                onToggleOwnerMode = viewModel::toggleOwnerMode,
                                onUpdateOrderStatus = viewModel::updateOrderStatus,
                                onUpdateInquiryStatus = viewModel::updateInquiryStatus,
                                onUpdateOwnerConfig = viewModel::updateOwnerConfig,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TabIconWithBadge(
    tab: StoreTab,
    selected: Boolean,
    cartCount: Int
) {
    val icon = if (selected) tab.selectedIcon else tab.unselectedIcon
    if (tab == StoreTab.CART && cartCount > 0) {
        BadgedBox(
            badge = {
                Badge(containerColor = MaterialTheme.colorScheme.secondary) {
                    Text(cartCount.toString(), color = Color.White)
                }
            }
        ) {
            Icon(icon, contentDescription = tab.label, modifier = Modifier.size(22.dp))
        }
    } else {
        Icon(icon, contentDescription = tab.label, modifier = Modifier.size(22.dp))
    }
}
