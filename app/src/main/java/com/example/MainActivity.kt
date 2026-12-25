package com.example

import android.content.Context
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.FactCheck
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.SupportAgent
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import com.example.data.AppWorkspace
import com.example.data.GgiCartRepository
import com.example.data.GpsState
import com.example.data.StoreConfig
import com.example.data.UiState
import com.example.data.hasLocationPermission
import com.example.data.isBootstrappedAdmin
import com.example.data.isLocationProviderEnabled
import com.example.data.observeDeviceLocation
import com.example.data.performSignOut
import com.example.ui.GgiCartViewModel
import com.example.ui.screens.AddressPinBottomSheet
import com.example.ui.screens.AdminPanel
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CustomerPanel
import com.example.ui.screens.DeliveryPanel
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.PartnerPanel
import com.example.ui.screens.PickerPanel
import com.example.ui.screens.ProfileBottomSheet
import com.example.ui.screens.SupportPanel
import com.example.ui.theme.BrandCobalt
import com.example.ui.theme.BrandCobaltSoft
import com.example.ui.theme.GgiCartTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            GgiCartTheme {
                GgiCartAppRoot()
            }
        }
    }
}

@Composable
private fun GgiCartAppRoot() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            val isAdmin = user.isBootstrappedAdmin()
            val vm: GgiCartViewModel = viewModel(
                key = user.uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) {
                            "APPLICATION_KEY missing from CreationExtras"
                        }
                        val databaseId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(databaseId)
                        GgiCartViewModel(
                            repository = GgiCartRepository(db),
                            currentUserId = user.uid,
                            isAdminUser = isAdmin,
                        )
                    }
                },
            )
            GgiCartWorkspaceShell(vm = vm)
        }
    }
}

@Composable
private fun GgiCartWorkspaceShell(vm: GgiCartViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val workspace by vm.workspace.collectAsStateWithLifecycle()
    val profileState by vm.userProfileState.collectAsStateWithLifecycle()
    val savedAddressesState by vm.savedAddressesState.collectAsStateWithLifecycle()
    val productsState by vm.productsState.collectAsStateWithLifecycle()
    val storeConfigState by vm.storeConfigState.collectAsStateWithLifecycle()
    val customerOrdersState by vm.customerOrdersState.collectAsStateWithLifecycle()
    val pickerQueueOrdersState by vm.pickerQueueOrdersState.collectAsStateWithLifecycle()
    val partnerOrdersState by vm.partnerOrdersState.collectAsStateWithLifecycle()
    val readyPickupOrdersState by vm.readyPickupOrdersState.collectAsStateWithLifecycle()
    val driverOrdersState by vm.driverOrdersState.collectAsStateWithLifecycle()
    val adminUsersState by vm.adminUsersState.collectAsStateWithLifecycle()
    val adminOrdersState by vm.adminOrdersState.collectAsStateWithLifecycle()
    val mySupportTicketsState by vm.mySupportTicketsState.collectAsStateWithLifecycle()
    val adminSupportTicketsState by vm.adminSupportTicketsState.collectAsStateWithLifecycle()
    val sosAlertsState by vm.sosAlertsState.collectAsStateWithLifecycle()
    val riderPresenceState by vm.riderPresenceState.collectAsStateWithLifecycle()
    val supportInitialTab by vm.supportInitialTab.collectAsStateWithLifecycle()
    val driverGpsSharing by vm.driverGpsSharing.collectAsStateWithLifecycle()
    val gpsState by vm.gpsState.collectAsStateWithLifecycle()
    val lastGpsFix by vm.lastGpsFix.collectAsStateWithLifecycle()
    val searchQuery by vm.searchQuery.collectAsStateWithLifecycle()
    val selectedCategory by vm.selectedCategory.collectAsStateWithLifecycle()
    val cartQuantities by vm.cartQuantities.collectAsStateWithLifecycle()
    val cartEntries by vm.cartEntries.collectAsStateWithLifecycle()
    val isBusy by vm.isBusy.collectAsStateWithLifecycle()

    val profile = (profileState as? UiState.Success)?.data
    val savedAddresses = (savedAddressesState as? UiState.Success)?.data.orEmpty()
    val storeConfig = (storeConfigState as? UiState.Success)?.data ?: StoreConfig()

    val prefs = remember(context) {
        context.getSharedPreferences("ggicart_prefs", Context.MODE_PRIVATE)
    }
    var showOnboarding by remember(vm.currentUserId) {
        mutableStateOf(!prefs.getBoolean("onboarding_done_${vm.currentUserId}", false))
    }

    var showAddressSheet by remember { mutableStateOf(false) }
    var showProfileSheet by remember { mutableStateOf(false) }

    LaunchedEffect(vm) {
        vm.messages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    // Stream real foreground Android GPS/Network location when driver enables Live GPS tracking
    LaunchedEffect(driverGpsSharing) {
        if (!driverGpsSharing) return@LaunchedEffect
        if (!context.hasLocationPermission()) {
            vm.updateGpsState(GpsState.PERMISSION_REQUIRED)
            return@LaunchedEffect
        }
        if (!context.isLocationProviderEnabled()) {
            vm.updateGpsState(GpsState.PROVIDER_DISABLED)
            return@LaunchedEffect
        }
        vm.updateGpsState(GpsState.WAITING_FOR_FIX)
        observeDeviceLocation(context).collect { fix ->
            vm.pushDriverLocation(fix)
        }
    }

    if (showOnboarding) {
        OnboardingScreen(
            storeConfig = storeConfig,
            initialWorkspace = workspace,
            onComplete = { chosenWorkspace ->
                prefs.edit().putBoolean("onboarding_done_${vm.currentUserId}", true).apply()
                showOnboarding = false
                vm.selectWorkspace(chosenWorkspace)
            },
        )
        return
    }

    if (workspace != AppWorkspace.CUSTOMER) {
        BackHandler { vm.selectWorkspace(AppWorkspace.CUSTOMER) }
    }

    val navItems = remember {
        listOf(
            Triple(AppWorkspace.CUSTOMER, Icons.Rounded.ShoppingBag, Icons.Outlined.ShoppingBag),
            Triple(AppWorkspace.PICKER, Icons.Rounded.FactCheck, Icons.Outlined.FactCheck),
            Triple(AppWorkspace.DELIVERY, Icons.Rounded.LocalShipping, Icons.Outlined.LocalShipping),
            Triple(AppWorkspace.PARTNER, Icons.Rounded.Storefront, Icons.Outlined.Storefront),
            Triple(AppWorkspace.SUPPORT, Icons.Rounded.SupportAgent, Icons.Outlined.SupportAgent),
            Triple(AppWorkspace.ADMIN, Icons.Rounded.AdminPanelSettings, Icons.Outlined.AdminPanelSettings),
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        navItems.forEach { (ws, selectedIcon, unselectedIcon) ->
                            val selected = workspace == ws
                            NavigationBarItem(
                                selected = selected,
                                onClick = { vm.selectWorkspace(ws) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) selectedIcon else unselectedIcon,
                                        contentDescription = ws.label,
                                    )
                                },
                                label = { Text(ws.label, maxLines = 1, softWrap = false) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = BrandCobalt,
                                    selectedTextColor = BrandCobalt,
                                    indicatorColor = BrandCobaltSoft,
                                ),
                                modifier = Modifier.testTag("nav_${ws.name.lowercase()}"),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.statusBarsPadding(),
                    ) {
                        navItems.forEach { (ws, selectedIcon, unselectedIcon) ->
                            val selected = workspace == ws
                            NavigationRailItem(
                                selected = selected,
                                onClick = { vm.selectWorkspace(ws) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) selectedIcon else unselectedIcon,
                                        contentDescription = ws.label,
                                    )
                                },
                                label = { Text(ws.label) },
                                modifier = Modifier.testTag("rail_${ws.name.lowercase()}"),
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    when (workspace) {
                        AppWorkspace.CUSTOMER -> CustomerPanel(
                            profile = profile,
                            storeConfig = storeConfig,
                            productsState = productsState,
                            customerOrdersState = customerOrdersState,
                            searchQuery = searchQuery,
                            selectedCategory = selectedCategory,
                            cartQuantities = cartQuantities,
                            cartEntries = cartEntries,
                            isBusy = isBusy,
                            onSearchChange = vm::updateSearch,
                            onSelectCategory = vm::selectCategory,
                            onIncrement = vm::incrementCart,
                            onDecrement = vm::decrementCart,
                            onOpenAddressPicker = { showAddressSheet = true },
                            onOpenProfile = { showProfileSheet = true },
                            onOpenSupport = { vm.selectWorkspace(AppWorkspace.SUPPORT) },
                            onSeedCatalog = {
                                vm.seedStarterCatalog(
                                    vendorName = profile?.storeName?.ifBlank { "GGI Farm Fresh" } ?: "GGI Farm Fresh",
                                    deliveryMinutes = storeConfig.deliveryMinutes,
                                )
                            },
                            onPlaceOrder = { payment, onDone ->
                                if (profile != null) {
                                    vm.placeOrder(profile, payment, storeConfig) { onDone() }
                                }
                            },
                            onCancelOrder = vm::cancelOrder,
                            onSubmitOrderProofAndIssue = vm::submitDeliveryProofAndIssue,
                        )

                        AppWorkspace.PICKER -> PickerPanel(
                            profile = profile,
                            isAdmin = vm.isAdminUser,
                            pickerQueueState = pickerQueueOrdersState,
                            isBusy = isBusy,
                            onApplyAsPicker = vm::applyAsPicker,
                            onToggleOnline = vm::togglePickerOnline,
                            onUpdateChecklist = { orderId, pickedItems, markReady ->
                                vm.pickerUpdateChecklist(
                                    orderId = orderId,
                                    pickerName = profile?.name?.ifBlank { "Online Picker" } ?: "Online Picker",
                                    pickedItems = pickedItems,
                                    markReady = markReady,
                                )
                            },
                        )

                        AppWorkspace.PARTNER -> PartnerPanel(
                            currentUserId = vm.currentUserId,
                            profile = profile,
                            storeConfig = storeConfig,
                            productsState = productsState,
                            partnerOrdersState = partnerOrdersState,
                            isAdmin = vm.isAdminUser,
                            isBusy = isBusy,
                            onSeedCatalog = {
                                vm.seedStarterCatalog(
                                    vendorName = profile?.storeName?.ifBlank { "GGI Farm Fresh" } ?: "GGI Farm Fresh",
                                    deliveryMinutes = storeConfig.deliveryMinutes,
                                )
                            },
                            onAddProduct = { name, cat, desc, unit, price, mrp, stock, imageKey, featured, onDone ->
                                vm.addProduct(
                                    vendorName = profile?.storeName?.ifBlank { "GGI Partner Store" } ?: "GGI Partner Store",
                                    name = name,
                                    category = cat,
                                    description = desc,
                                    unit = unit,
                                    price = price,
                                    mrp = mrp,
                                    stock = stock,
                                    imageKey = imageKey,
                                    deliveryMinutes = storeConfig.deliveryMinutes,
                                    featured = featured,
                                    onDone = onDone,
                                )
                            },
                            onUpdateProduct = { productId, name, price, mrp, stock, active, unit, onDone ->
                                vm.updateProduct(
                                    productId = productId,
                                    name = name,
                                    price = price,
                                    mrp = mrp,
                                    stock = stock,
                                    active = active,
                                    unit = unit,
                                    onDone = onDone,
                                )
                            },
                            onToggleActive = vm::toggleProductActive,
                            onDeleteProduct = vm::deleteProduct,
                        )

                        AppWorkspace.DELIVERY -> DeliveryPanel(
                            profile = profile,
                            isAdmin = vm.isAdminUser,
                            readyPickupOrdersState = readyPickupOrdersState,
                            driverOrdersState = driverOrdersState,
                            gpsSharingEnabled = driverGpsSharing,
                            gpsState = gpsState,
                            lastGpsFix = lastGpsFix,
                            isBusy = isBusy,
                            onApplyAsDriver = vm::applyAsDriver,
                            onToggleOnline = { online -> vm.toggleDeliveryOnline(online, profile) },
                            onToggleGpsSharing = vm::setDriverGpsSharing,
                            onAcceptPickup = { orderId ->
                                vm.acceptDelivery(orderId, profile?.name?.ifBlank { "GGI Driver" } ?: "GGI Driver")
                            },
                            onMarkArrived = vm::driverMarkArrived,
                            onSendMessage = vm::driverSendMessage,
                            onCompleteDelivery = vm::driverCompleteDelivery,
                            onOpenSos = vm::openSupportSos,
                        )

                        AppWorkspace.SUPPORT -> SupportPanel(
                            profile = profile,
                            storeConfig = storeConfig,
                            isAdmin = vm.isAdminUser,
                            initialTab = supportInitialTab,
                            onTabChange = vm::setSupportTab,
                            myTicketsState = mySupportTicketsState,
                            adminTicketsState = adminSupportTicketsState,
                            sosAlertsState = sosAlertsState,
                            riderPresenceState = riderPresenceState,
                            lastGpsFix = lastGpsFix,
                            isBusy = isBusy,
                            onSubmitTicket = { cat, orderNo, subj, msg, onDone ->
                                vm.createSupportTicket(profile, cat, orderNo, subj, msg, onDone)
                            },
                            onAdminReply = vm::adminReplySupportTicket,
                            onSaveEmergencyContact = vm::updateEmergencyContact,
                            onTriggerSos = { msg, onDone -> vm.triggerSosAlert(profile, msg, onDone) },
                            onAdminUpdateSos = vm::adminUpdateSosAlert,
                            onOpenOnboarding = { showOnboarding = true },
                            onOpenWorkspace = vm::selectWorkspace,
                        )

                        AppWorkspace.ADMIN -> AdminPanel(
                            isAdmin = vm.isAdminUser,
                            adminUsersState = adminUsersState,
                            productsState = productsState,
                            adminOrdersState = adminOrdersState,
                            adminSupportTicketsState = adminSupportTicketsState,
                            sosAlertsState = sosAlertsState,
                            storeConfig = storeConfig,
                            isBusy = isBusy,
                            onToggleUserActive = vm::adminToggleUserActive,
                            onToggleCustomerBlocked = vm::adminToggleCustomerBlocked,
                            onToggleDriverActive = vm::adminToggleDriverActive,
                            onTogglePickerActive = vm::adminTogglePickerActive,
                            onToggleSellerActive = vm::adminToggleSellerActive,
                            onCollectDriverCharge = vm::adminCollectDriverCharge,
                            onChangeUserRole = vm::adminChangeUserRole,
                            onApproveDriver = vm::adminApproveDriver,
                            onApprovePicker = vm::adminApprovePicker,
                            onToggleFeatured = vm::adminToggleFeatured,
                            onToggleProductActive = vm::toggleProductActive,
                            onRestockProduct = vm::restockProduct,
                            onAddInventoryProduct = { name, sku, category, unit, price, mrp, stock, photoBase64 ->
                                vm.addProduct(
                                    vendorName = "GGI Store Inventory",
                                    name = name,
                                    category = category,
                                    description = "Store inventory SKU $sku",
                                    unit = unit,
                                    price = price,
                                    mrp = mrp,
                                    stock = stock,
                                    imageKey = category.imageKey,
                                    deliveryMinutes = storeConfig.deliveryMinutes,
                                    featured = false,
                                    sku = sku,
                                    photoBase64 = photoBase64,
                                )
                            },
                            onDeleteProduct = vm::deleteProduct,
                            onUpdateOrderStatus = vm::adminUpdateOrderStatus,
                            onResolveOrderClaim = { order, resStatus, refundRs, couponCode, couponRs, driverFault, chargeRs, note ->
                                vm.adminResolveOrderClaim(order, resStatus, refundRs, couponCode, couponRs, driverFault, chargeRs, note)
                            },
                            onUpdateSosAlert = vm::adminUpdateSosAlert,
                            onReplySupportTicket = vm::adminReplySupportTicket,
                            onSaveStoreConfig = { title, subtitle, minutes, fee, freeAbove, open, cUrl, pUrl, dUrl, sUrl, hUrl, aUrl ->
                                vm.adminSaveStoreConfig(
                                    promoTitle = title,
                                    promoSubtitle = subtitle,
                                    deliveryMinutes = minutes,
                                    deliveryFee = fee,
                                    freeDeliveryAbove = freeAbove,
                                    storeOpen = open,
                                    customerAppUrl = cUrl,
                                    pickerAppUrl = pUrl,
                                    driverAppUrl = dUrl,
                                    partnerAppUrl = sUrl,
                                    supportAppUrl = hUrl,
                                    adminAppUrl = aUrl,
                                )
                            },
                        )
                    }
                }
            }
        }
    }

    if (showAddressSheet) {
        AddressPinBottomSheet(
            profile = profile,
            savedAddresses = savedAddresses,
            isBusy = isBusy,
            onDismiss = { showAddressSheet = false },
            onSaveAddress = { label, line, area, landmark, pinX, pinY ->
                vm.savePinnedAddress(label, line, area, landmark, pinX, pinY) {
                    showAddressSheet = false
                }
            },
            onDeleteAddress = vm::deleteAddress,
        )
    }

    if (showProfileSheet) {
        ProfileBottomSheet(
            profile = profile,
            isAdmin = vm.isAdminUser,
            isBusy = isBusy,
            onDismiss = { showProfileSheet = false },
            onSaveProfile = { name, phone, storeName ->
                vm.saveProfile(name, phone, storeName) {
                    showProfileSheet = false
                }
            },
            onSignOut = {
                showProfileSheet = false
                performSignOut(credentialManager = credentialManager, scope = scope)
            },
        )
    }
}
