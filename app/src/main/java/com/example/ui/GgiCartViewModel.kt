package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppWorkspace
import com.example.data.CartEntry
import com.example.data.DriverApprovalStatus
import com.example.data.DriverLocationFix
import com.example.data.GgiCartRepository
import com.example.data.GpsState
import com.example.data.Order
import com.example.data.OrderStatus
import com.example.data.PaymentMethod
import com.example.data.Product
import com.example.data.ProductCategory
import com.example.data.RiderPresence
import com.example.data.SavedAddress
import com.example.data.SosAlert
import com.example.data.SosStatus
import com.example.data.StoreConfig
import com.example.data.SupportCategory
import com.example.data.SupportStatus
import com.example.data.SupportTicket
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.UserRole
import com.example.data.unwrapFirestoreError
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class GgiCartViewModel(
    private val repository: GgiCartRepository,
    val currentUserId: String,
    val isAdminUser: Boolean,
) : ViewModel() {

    private fun <T> Flow<T>.toUiStateFlow(initial: UiState<T> = UiState.Loading): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val rootError = error.unwrapFirestoreError()
                emit(UiState.Error(rootError.message ?: "Unable to sync with GGI CART cloud"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = initial,
            )

    private val _workspace = MutableStateFlow(AppWorkspace.CUSTOMER)
    val workspace: StateFlow<AppWorkspace> = _workspace.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow<ProductCategory?>(null)
    val selectedCategory: StateFlow<ProductCategory?> = _selectedCategory.asStateFlow()

    private val _cartQuantities = MutableStateFlow<Map<String, Int>>(emptyMap())
    val cartQuantities: StateFlow<Map<String, Int>> = _cartQuantities.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    val userProfileState: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId).toUiStateFlow()

    val savedAddressesState: StateFlow<UiState<List<SavedAddress>>> =
        repository.observeSavedAddresses(currentUserId).toUiStateFlow()

    val productsState: StateFlow<UiState<List<Product>>> =
        repository.observeProducts(currentUserId).toUiStateFlow()

    val storeConfigState: StateFlow<UiState<StoreConfig>> =
        repository.observeStoreConfig(currentUserId).toUiStateFlow(UiState.Success(StoreConfig()))

    val customerOrdersState: StateFlow<UiState<List<Order>>> =
        repository.observeCustomerOrders(currentUserId).toUiStateFlow()

    val pickerQueueOrdersState: StateFlow<UiState<List<Order>>> =
        repository.observePickerQueueOrders(currentUserId).toUiStateFlow()

    val partnerOrdersState: StateFlow<UiState<List<Order>>> =
        repository.observePartnerOrders(currentUserId).toUiStateFlow()

    val readyPickupOrdersState: StateFlow<UiState<List<Order>>> =
        repository.observeReadyForPickupOrders(currentUserId).toUiStateFlow()

    val driverOrdersState: StateFlow<UiState<List<Order>>> =
        repository.observeDriverOrders(currentUserId).toUiStateFlow()

    val adminUsersState: StateFlow<UiState<List<UserProfile>>> =
        if (isAdminUser) repository.observeAllUsers(currentUserId).toUiStateFlow()
        else MutableStateFlow<UiState<List<UserProfile>>>(UiState.Success(emptyList())).asStateFlow()

    val adminOrdersState: StateFlow<UiState<List<Order>>> =
        if (isAdminUser) repository.observeAllOrdersAdmin(currentUserId).toUiStateFlow()
        else MutableStateFlow<UiState<List<Order>>>(UiState.Success(emptyList())).asStateFlow()

    val mySupportTicketsState: StateFlow<UiState<List<SupportTicket>>> =
        repository.observeMySupportTickets(currentUserId).toUiStateFlow()

    val adminSupportTicketsState: StateFlow<UiState<List<SupportTicket>>> =
        if (isAdminUser) repository.observeAllSupportTicketsAdmin(currentUserId).toUiStateFlow()
        else MutableStateFlow<UiState<List<SupportTicket>>>(UiState.Success(emptyList())).asStateFlow()

    val sosAlertsState: StateFlow<UiState<List<SosAlert>>> =
        repository.observeSosAlerts(currentUserId).toUiStateFlow()

    val riderPresenceState: StateFlow<UiState<List<RiderPresence>>> =
        repository.observeRiderPresence(currentUserId).toUiStateFlow()

    private val _supportInitialTab = MutableStateFlow(0)
    val supportInitialTab: StateFlow<Int> = _supportInitialTab.asStateFlow()

    private val _driverGpsSharing = MutableStateFlow(false)
    val driverGpsSharing: StateFlow<Boolean> = _driverGpsSharing.asStateFlow()

    private val _gpsState = MutableStateFlow(GpsState.IDLE)
    val gpsState: StateFlow<GpsState> = _gpsState.asStateFlow()

    private val _lastGpsFix = MutableStateFlow<DriverLocationFix?>(null)
    val lastGpsFix: StateFlow<DriverLocationFix?> = _lastGpsFix.asStateFlow()

    val cartEntries: StateFlow<List<CartEntry>> = combine(productsState, _cartQuantities) { prodState, qtyMap ->
        val products = (prodState as? UiState.Success)?.data ?: emptyList()
        qtyMap.entries.mapNotNull { (productId, qty) ->
            val product = products.firstOrNull { it.id == productId && it.active }
            if (product != null && qty > 0) CartEntry(product, qty) else null
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    init {
        viewModelScope.launch { repository.ensureUserProfile() }
    }

    fun selectWorkspace(target: AppWorkspace) { _workspace.value = target }
    fun openSupportSos() {
        _supportInitialTab.value = 1 // 1 = Driver SOS tab
        _workspace.value = AppWorkspace.SUPPORT
    }
    fun setSupportTab(tab: Int) { _supportInitialTab.value = tab }
    fun updateSearch(query: String) { _searchQuery.value = query }
    fun selectCategory(category: ProductCategory?) { _selectedCategory.value = category }

    fun incrementCart(product: Product) {
        _cartQuantities.update { current ->
            val existingQty = current[product.id] ?: 0
            val maxQty = product.stock.toInt().coerceAtLeast(1).coerceAtMost(20)
            if (existingQty >= maxQty) {
                _messages.tryEmit("Only $maxQty available right now")
                current
            } else current + (product.id to (existingQty + 1))
        }
    }

    fun decrementCart(productId: String) {
        _cartQuantities.update { current ->
            val existingQty = current[productId] ?: 0
            if (existingQty <= 1) current - productId else current + (productId to (existingQty - 1))
        }
    }

    fun clearCart() { _cartQuantities.value = emptyMap() }

    fun saveProfile(name: String, phone: String, storeName: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.updateProfileDetails(name, phone, storeName)
                .onSuccess { _messages.emit("Profile updated"); onDone() }
                .onFailure { _messages.emit(it.message ?: "Failed to save profile") }
            _isBusy.value = false
        }
    }

    fun savePinnedAddress(label: String, addressLine: String, areaName: String, landmark: String, pinX: Float, pinY: Float, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.savePinnedAddress(label, addressLine, areaName, landmark, pinX.toDouble(), pinY.toDouble())
                .onSuccess { _messages.emit("Delivery pin saved for $areaName"); onDone() }
                .onFailure { _messages.emit(it.message ?: "Could not save address pin") }
            _isBusy.value = false
        }
    }

    fun deleteAddress(addressId: String) {
        viewModelScope.launch {
            repository.deleteSavedAddress(addressId)
                .onFailure { _messages.emit(it.message ?: "Could not remove address") }
        }
    }

    fun placeOrder(profile: UserProfile, paymentMethod: PaymentMethod, storeConfig: StoreConfig, onSuccess: (String) -> Unit) {
        val entries = cartEntries.value
        if (entries.isEmpty()) {
            _messages.tryEmit("Add groceries to your cart first")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            repository.placeOrder(profile, entries, paymentMethod, storeConfig)
                .onSuccess { orderNo ->
                    clearCart()
                    _messages.emit("Order $orderNo sent to Store Admin & Online Picker!")
                    onSuccess(orderNo)
                }
                .onFailure { _messages.emit(it.message ?: "Order failed") }
            _isBusy.value = false
        }
    }

    fun cancelOrder(orderId: String) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.cancelOrderByCustomer(orderId)
                .onSuccess { _messages.emit("Order cancelled") }
                .onFailure { _messages.emit(it.message ?: "Could not cancel order") }
            _isBusy.value = false
        }
    }

    // --- PICKER ACTIONS ---

    fun applyAsPicker(shift: String, zone: String, phone: String) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.applyAsPicker(shift, zone, phone)
                .onSuccess { _messages.emit("Picker registration sent to Admin for approval") }
                .onFailure { _messages.emit(it.message ?: "Could not submit picker registration") }
            _isBusy.value = false
        }
    }

    fun togglePickerOnline(online: Boolean) {
        viewModelScope.launch {
            repository.togglePickerOnline(online)
                .onSuccess { _messages.emit(if (online) "Picker Online — receiving new orders" else "Picker Offline") }
                .onFailure { _messages.emit(it.message ?: "Could not update picker status") }
        }
    }

    fun pickerUpdateChecklist(orderId: String, pickerName: String, pickedItems: List<String>, markReady: Boolean) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.pickerUpdateChecklist(orderId, pickerName, pickedItems, markReady)
                .onSuccess {
                    _messages.emit(
                        if (markReady) "All items ready! Moved to Admin-Approved Drivers"
                        else "Item scan saved (${pickedItems.size} checked)"
                    )
                }
                .onFailure { _messages.emit(it.message ?: "Could not update picker checklist") }
            _isBusy.value = false
        }
    }

    // --- PARTNER ACTIONS ---

    fun seedStarterCatalog(vendorName: String, deliveryMinutes: Long) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.seedStarterCatalog(vendorName, deliveryMinutes)
                .onSuccess { count -> _messages.emit("Added $count fresh grocery items to GGI CART") }
                .onFailure { _messages.emit(it.message ?: "Failed to load catalog") }
            _isBusy.value = false
        }
    }

    fun submitDeliveryProofAndIssue(
        orderId: String,
        photoBase64: String,
        issueType: String,
        itemName: String,
        notes: String,
        onDone: () -> Unit = {},
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.submitDeliveryProofAndIssue(orderId, photoBase64, issueType, itemName, notes)
                .onSuccess {
                    _messages.emit(
                        if (issueType.isNotBlank()) "Complaint & photo sent to Admin for review!"
                        else "Delivery photo saved!"
                    )
                    onDone()
                }
                .onFailure { _messages.emit(it.message ?: "Could not upload photo / complaint") }
            _isBusy.value = false
        }
    }

    fun addProduct(
        vendorName: String,
        name: String,
        category: ProductCategory,
        description: String,
        unit: String,
        price: Double,
        mrp: Double,
        stock: Long,
        imageKey: String,
        deliveryMinutes: Long,
        featured: Boolean,
        sku: String = "",
        photoBase64: String = "",
        onDone: () -> Unit = {},
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.createProduct(vendorName, name, category, description, unit, price, mrp, stock, imageKey, deliveryMinutes, featured, sku, photoBase64)
                .onSuccess { _messages.emit("$name added to inventory!"); onDone() }
                .onFailure { _messages.emit(it.message ?: "Failed to list product") }
            _isBusy.value = false
        }
    }

    fun updateProduct(
        productId: String,
        name: String,
        price: Double,
        mrp: Double,
        stock: Long,
        active: Boolean,
        unit: String,
        sku: String = "",
        photoBase64: String? = null,
        onDone: () -> Unit = {},
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.updateProductListing(productId, name, price, mrp, stock, active, unit, sku, photoBase64)
                .onSuccess { _messages.emit("Listing updated"); onDone() }
                .onFailure { _messages.emit(it.message ?: "Could not update listing") }
            _isBusy.value = false
        }
    }

    fun restockProduct(productId: String, newStock: Long, sku: String? = null, photoBase64: String? = null) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.restockProductInventory(productId, newStock, sku, photoBase64)
                .onSuccess { _messages.emit("Stock updated to $newStock units") }
                .onFailure { _messages.emit(it.message ?: "Could not update stock") }
            _isBusy.value = false
        }
    }

    fun toggleProductActive(productId: String, active: Boolean) {
        viewModelScope.launch {
            repository.toggleProductActive(productId, active)
                .onSuccess { _messages.emit(if (active) "Product is now Live" else "Product Paused") }
                .onFailure { _messages.emit(it.message ?: "Failed to update status") }
        }
    }

    fun deleteProduct(productId: String) {
        viewModelScope.launch {
            repository.deleteProduct(productId)
                .onSuccess { _messages.emit("Listing removed") }
                .onFailure { _messages.emit(it.message ?: "Could not delete product") }
        }
    }

    // --- DRIVER (DELIVERY PARTNER) ACTIONS ---

    fun applyAsDriver(vehicleNumber: String, phone: String) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.applyAsDriver(vehicleNumber, phone)
                .onSuccess { _messages.emit("Driver application sent to Admin for approval") }
                .onFailure { _messages.emit(it.message ?: "Could not submit driver application") }
            _isBusy.value = false
        }
    }

    fun toggleDeliveryOnline(online: Boolean, profile: UserProfile? = null) {
        viewModelScope.launch {
            repository.toggleDeliveryOnline(online, profile)
                .onSuccess { _messages.emit(if (online) "Driver Online for pickups" else "Driver Offline") }
                .onFailure { _messages.emit(it.message ?: "Could not update availability") }
        }
    }

    fun updateEmergencyContact(name: String, phone: String) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.updateEmergencyContact(name, phone)
                .onSuccess { _messages.emit("Family emergency contact saved!") }
                .onFailure { _messages.emit(it.message ?: "Could not save contact") }
            _isBusy.value = false
        }
    }

    fun triggerSosAlert(profile: UserProfile?, message: String, onDone: () -> Unit = {}) {
        val fix = _lastGpsFix.value
        val lat = fix?.latitude ?: profile?.driverLat ?: 0.0
        val lng = fix?.longitude ?: profile?.driverLng ?: 0.0
        viewModelScope.launch {
            _isBusy.value = true
            repository.createSosAlert(profile, message, lat, lng)
                .onSuccess { alertNo ->
                    _messages.emit("SOS $alertNo sent to Admin & Nearby Riders!")
                    onDone()
                }
                .onFailure { _messages.emit(it.message ?: "Could not send SOS alert") }
            _isBusy.value = false
        }
    }

    fun setDriverGpsSharing(enabled: Boolean) {
        _driverGpsSharing.value = enabled
        if (!enabled) _gpsState.value = GpsState.IDLE
    }

    fun updateGpsState(state: GpsState) {
        _gpsState.value = state
    }

    fun pushDriverLocation(fix: DriverLocationFix) {
        _lastGpsFix.value = fix
        _gpsState.value = GpsState.LIVE
        val activeOrders = (driverOrdersState.value as? UiState.Success)?.data.orEmpty()
            .filter { it.parsedStatus == OrderStatus.OUT_FOR_DELIVERY || it.parsedStatus == OrderStatus.ARRIVED }
        val profile = (userProfileState.value as? UiState.Success)?.data
        viewModelScope.launch {
            repository.updateDriverLiveLocation(activeOrders, fix.latitude, fix.longitude, profile)
        }
    }

    fun acceptDelivery(orderId: String, driverName: String) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.acceptOrderForDelivery(orderId, driverName)
                .onSuccess { _messages.emit("Order accepted! Tap Google Maps Directions") }
                .onFailure { _messages.emit(it.message ?: "Requires Admin Driver Approval or order taken") }
            _isBusy.value = false
        }
    }

    fun driverMarkArrived(orderId: String, message: String) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.driverMarkArrived(orderId, message)
                .onSuccess { _messages.emit("Customer notified: Van reached (~10 mtrs)!") }
                .onFailure { _messages.emit(it.message ?: "Could not send arrival alert") }
            _isBusy.value = false
        }
    }

    fun driverSendMessage(orderId: String, message: String) {
        viewModelScope.launch {
            repository.driverSendCustomerMessage(orderId, message)
                .onSuccess { _messages.emit("Message sent to customer") }
                .onFailure { _messages.emit(it.message ?: "Could not send message") }
        }
    }

    fun driverCompleteDelivery(orderId: String, collectedMethod: String) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.driverCompleteDeliveryWithOtpAndPayment(orderId, collectedMethod)
                .onSuccess { _messages.emit("Delivered! Payment ($collectedMethod) collected (+₹35)") }
                .onFailure { _messages.emit(it.message ?: "Could not complete delivery") }
            _isBusy.value = false
        }
    }

    // --- ADMIN ACTIONS ---

    fun adminToggleUserActive(targetUserId: String, active: Boolean) {
        viewModelScope.launch {
            repository.adminSetUserActive(targetUserId, active)
                .onSuccess { _messages.emit(if (active) "User activated" else "User deactivated") }
                .onFailure { _messages.emit(it.message ?: "Admin action failed") }
        }
    }

    fun adminChangeUserRole(targetUserId: String, role: UserRole) {
        viewModelScope.launch {
            repository.adminSetUserRole(targetUserId, role)
                .onSuccess { _messages.emit("Role updated to ${role.label}") }
                .onFailure { _messages.emit(it.message ?: "Could not update role") }
        }
    }

    fun adminApproveDriver(targetUserId: String, approved: Boolean) {
        viewModelScope.launch {
            val status = if (approved) DriverApprovalStatus.APPROVED else DriverApprovalStatus.REJECTED
            repository.adminSetDriverApproval(targetUserId, approved, status)
                .onSuccess { _messages.emit(if (approved) "Driver approved & authorized!" else "Driver access revoked") }
                .onFailure { _messages.emit(it.message ?: "Could not update driver approval") }
        }
    }

    fun adminApprovePicker(targetUserId: String, approved: Boolean) {
        viewModelScope.launch {
            val status = if (approved) DriverApprovalStatus.APPROVED else DriverApprovalStatus.REJECTED
            repository.adminSetPickerApproval(targetUserId, approved, status)
                .onSuccess { _messages.emit(if (approved) "Picker approved & authorized!" else "Picker access revoked") }
                .onFailure { _messages.emit(it.message ?: "Could not update picker approval") }
        }
    }

    fun adminToggleCustomerBlocked(targetUserId: String, blocked: Boolean) {
        viewModelScope.launch {
            repository.adminSetCustomerBlocked(targetUserId, blocked)
                .onSuccess { _messages.emit(if (blocked) "Customer BLOCKED from ordering" else "Customer ALLOWED to order") }
                .onFailure { _messages.emit(it.message ?: "Could not update customer status") }
        }
    }

    fun adminToggleDriverActive(targetUserId: String, active: Boolean) {
        viewModelScope.launch {
            repository.adminSetDriverActive(targetUserId, active)
                .onSuccess { _messages.emit(if (active) "Driver set ACTIVE" else "Driver set INACTIVE") }
                .onFailure { _messages.emit(it.message ?: "Could not update driver active state") }
        }
    }

    fun adminTogglePickerActive(targetUserId: String, active: Boolean) {
        viewModelScope.launch {
            repository.adminSetPickerActive(targetUserId, active)
                .onSuccess { _messages.emit(if (active) "Picker set ACTIVE" else "Picker set INACTIVE") }
                .onFailure { _messages.emit(it.message ?: "Could not update picker active state") }
        }
    }

    fun adminToggleSellerActive(targetUserId: String, active: Boolean) {
        viewModelScope.launch {
            repository.adminSetSellerActive(targetUserId, active)
                .onSuccess { _messages.emit(if (active) "Seller set ACTIVE" else "Seller set INACTIVE") }
                .onFailure { _messages.emit(it.message ?: "Could not update seller active state") }
        }
    }

    fun adminCollectDriverCharge(targetUserId: String, paidRs: Double) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.adminCollectDriverChargeAndReactivate(targetUserId, paidRs)
                .onSuccess { _messages.emit("Charge ₹${paidRs.toInt()} recorded! Driver status updated.") }
                .onFailure { _messages.emit(it.message ?: "Could not collect driver charge") }
            _isBusy.value = false
        }
    }

    fun adminResolveOrderClaim(
        order: Order,
        resolutionStatus: String,
        refundRs: Double,
        couponCode: String,
        couponRs: Double,
        driverFault: Boolean,
        driverChargeRs: Double,
        note: String,
        onDone: () -> Unit = {},
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.adminResolveOrderClaim(order, resolutionStatus, refundRs, couponCode, couponRs, driverFault, driverChargeRs, note)
                .onSuccess { msg ->
                    _messages.emit(msg)
                    onDone()
                }
                .onFailure { _messages.emit(it.message ?: "Could not resolve claim") }
            _isBusy.value = false
        }
    }

    fun adminUpdateSosAlert(alertId: String, status: SosStatus, note: String) {
        viewModelScope.launch {
            repository.adminUpdateSosAlert(alertId, status, note)
                .onSuccess { _messages.emit("SOS alert updated to ${status.label}") }
                .onFailure { _messages.emit(it.message ?: "Could not update SOS alert") }
        }
    }

    // --- CUSTOMER SUPPORT ACTIONS ---

    fun createSupportTicket(
        profile: UserProfile?,
        category: SupportCategory,
        orderNumber: String,
        subject: String,
        message: String,
        onDone: () -> Unit = {},
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.createSupportTicket(profile, category, orderNumber, subject, message)
                .onSuccess { ticketNo ->
                    _messages.emit("Support ticket $ticketNo submitted!")
                    onDone()
                }
                .onFailure { _messages.emit(it.message ?: "Could not submit support ticket") }
            _isBusy.value = false
        }
    }

    fun adminReplySupportTicket(ticketId: String, status: SupportStatus, reply: String) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.adminReplySupportTicket(ticketId, status, reply)
                .onSuccess { _messages.emit("Reply sent (${status.label})") }
                .onFailure { _messages.emit(it.message ?: "Could not update ticket") }
            _isBusy.value = false
        }
    }

    fun adminToggleFeatured(productId: String, featured: Boolean) {
        viewModelScope.launch {
            repository.adminToggleProductFeatured(productId, featured)
                .onSuccess { _messages.emit(if (featured) "Added to Recommended" else "Removed from Recommended") }
                .onFailure { _messages.emit(it.message ?: "Could not update recommendation") }
        }
    }

    fun adminUpdateOrderStatus(orderId: String, status: OrderStatus) {
        viewModelScope.launch {
            val eta = when (status) {
                OrderStatus.DELIVERED, OrderStatus.CANCELLED, OrderStatus.ARRIVED -> 0L
                OrderStatus.OUT_FOR_DELIVERY -> 2L
                OrderStatus.READY_FOR_PICKUP -> 3L
                else -> 5L
            }
            repository.adminUpdateOrderStatus(orderId, status, eta)
                .onSuccess { _messages.emit("Order set to ${status.label}") }
                .onFailure { _messages.emit(it.message ?: "Failed to update order") }
        }
    }

    fun adminSaveStoreConfig(
        promoTitle: String,
        promoSubtitle: String,
        deliveryMinutes: Long,
        deliveryFee: Double,
        freeDeliveryAbove: Double,
        storeOpen: Boolean,
        customerAppUrl: String = "",
        pickerAppUrl: String = "",
        driverAppUrl: String = "",
        partnerAppUrl: String = "",
        supportAppUrl: String = "",
        adminAppUrl: String = "",
        onDone: () -> Unit = {},
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.adminSaveStoreConfig(
                promoTitle = promoTitle,
                promoSubtitle = promoSubtitle,
                deliveryMinutes = deliveryMinutes,
                deliveryFee = deliveryFee,
                freeDeliveryAbove = freeDeliveryAbove,
                storeOpen = storeOpen,
                customerAppUrl = customerAppUrl,
                pickerAppUrl = pickerAppUrl,
                driverAppUrl = driverAppUrl,
                partnerAppUrl = partnerAppUrl,
                supportAppUrl = supportAppUrl,
                adminAppUrl = adminAppUrl,
            )
                .onSuccess { _messages.emit("Store settings & app links synced live"); onDone() }
                .onFailure { _messages.emit(it.message ?: "Could not save store settings") }
            _isBusy.value = false
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
