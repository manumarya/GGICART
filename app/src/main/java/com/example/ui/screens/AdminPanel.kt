package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Emergency
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.BOOTSTRAPPED_ADMIN_EMAIL
import com.example.data.DriverApprovalStatus
import com.example.data.LocationPresets
import com.example.data.Order
import com.example.data.OrderStatus
import com.example.data.Product
import com.example.data.ProductCategory
import com.example.data.SosAlert
import com.example.data.SosStatus
import com.example.data.StoreConfig
import com.example.data.SupportStatus
import com.example.data.SupportTicket
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.UserRole
import com.example.ui.components.Base64PhotoView
import com.example.ui.components.EmptyStateBlock
import com.example.ui.components.LiveDeliveryTrackingMap
import com.example.ui.components.MetricStatCard
import com.example.ui.components.OrderStatusChip
import com.example.ui.components.PriceDisplay
import com.example.ui.components.ProductPhotoView
import com.example.ui.theme.BrandCobalt
import com.example.ui.theme.BrandCobaltSoft
import com.example.ui.theme.ExpressYellow
import com.example.ui.theme.FreshEmerald
import com.example.ui.theme.FreshEmeraldSoft
import com.example.ui.theme.HarvestCoral
import com.example.ui.theme.HarvestCoralSoft
import com.example.ui.theme.OnExpressYellow
import com.example.ui.theme.WarmAmber
import com.example.ui.theme.WarmAmberSoft
import java.util.Locale

@Composable
fun AdminPanel(
    isAdmin: Boolean,
    adminUsersState: UiState<List<UserProfile>>,
    productsState: UiState<List<Product>>,
    adminOrdersState: UiState<List<Order>>,
    adminSupportTicketsState: UiState<List<SupportTicket>>,
    sosAlertsState: UiState<List<SosAlert>>,
    storeConfig: StoreConfig,
    isBusy: Boolean,
    onToggleUserActive: (String, Boolean) -> Unit,
    onToggleCustomerBlocked: (String, Boolean) -> Unit,
    onToggleDriverActive: (String, Boolean) -> Unit,
    onTogglePickerActive: (String, Boolean) -> Unit,
    onToggleSellerActive: (String, Boolean) -> Unit,
    onCollectDriverCharge: (String, Double) -> Unit,
    onChangeUserRole: (String, UserRole) -> Unit,
    onApproveDriver: (String, Boolean) -> Unit,
    onApprovePicker: (String, Boolean) -> Unit,
    onToggleFeatured: (String, Boolean) -> Unit,
    onToggleProductActive: (String, Boolean) -> Unit,
    onRestockProduct: (String, Long, String?, String?) -> Unit,
    onAddInventoryProduct: (name: String, sku: String, category: ProductCategory, unit: String, price: Double, mrp: Double, stock: Long, photoBase64: String) -> Unit,
    onDeleteProduct: (String) -> Unit,
    onUpdateOrderStatus: (String, OrderStatus) -> Unit,
    onResolveOrderClaim: (Order, String, Double, String, Double, Boolean, Double, String) -> Unit,
    onUpdateSosAlert: (String, SosStatus, String) -> Unit,
    onReplySupportTicket: (String, SupportStatus, String) -> Unit,
    onSaveStoreConfig: (
        title: String,
        subtitle: String,
        minutes: Long,
        fee: Double,
        freeAbove: Double,
        open: Boolean,
        customerAppUrl: String,
        pickerAppUrl: String,
        driverAppUrl: String,
        partnerAppUrl: String,
        supportAppUrl: String,
        adminAppUrl: String,
    ) -> Unit,
) {
    if (!isAdmin) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            EmptyStateBlock(
                icon = Icons.Rounded.Lock,
                title = "Admin Access Protected",
                message = "User activation/deactivation, role control, recommended picks, and global store configuration are restricted to verified Admin ($BOOTSTRAPPED_ADMIN_EMAIL).",
            )
        }
        return
    }

    var activeTab by remember { mutableIntStateOf(0) } // 0=Users, 1=Products, 2=Orders, 3=Settings, 4=Live Map, 5=Support
    var userSearch by remember { mutableStateOf("") }

    val users = (adminUsersState as? UiState.Success)?.data.orEmpty()
    val pendingDriversCount = users.count { it.parsedDriverStatus == DriverApprovalStatus.PENDING }
    val pendingPickersCount = users.count { it.parsedPickerStatus == DriverApprovalStatus.PENDING }
    val approvedDrivers = remember(users) { users.filter { it.driverApproved } }
    val filteredUsers = remember(users, userSearch) {
        if (userSearch.isBlank()) users
        else users.filter {
            it.name.contains(userSearch, ignoreCase = true) ||
                it.email.contains(userSearch, ignoreCase = true) ||
                it.phone.contains(userSearch, ignoreCase = true) ||
                it.vehicleNumber.contains(userSearch, ignoreCase = true) ||
                it.pickerZone.contains(userSearch, ignoreCase = true)
        }
    }
    val products = (productsState as? UiState.Success)?.data.orEmpty()
    val orders = (adminOrdersState as? UiState.Success)?.data.orEmpty()
    val activeOrders = remember(orders) {
        orders.filter { it.parsedStatus != OrderStatus.DELIVERED && it.parsedStatus != OrderStatus.CANCELLED }
    }
    val claimOrders = remember(orders) {
        orders.filter { it.hasAnyClaim || it.deliveryProofPhotoBase64.isNotBlank() }
    }
    val openClaimsCount = claimOrders.count { it.hasOpenClaim }
    val sosAlerts = (sosAlertsState as? UiState.Success)?.data.orEmpty()
    val openSosCount = sosAlerts.count { it.parsedStatus == SosStatus.OPEN }
    val tickets = (adminSupportTicketsState as? UiState.Success)?.data.orEmpty()
    val openTicketsCount = tickets.count { it.parsedStatus != SupportStatus.RESOLVED }
    val totalGmv = orders.filter { it.parsedStatus != OrderStatus.CANCELLED }.sumOf { it.totalAmount }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Executive Command Banner
        item {
            Surface(
                color = Color(0xFF0F172A),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(color = ExpressYellow, shape = RoundedCornerShape(14.dp)) {
                        Icon(
                            Icons.Rounded.AdminPanelSettings,
                            contentDescription = null,
                            tint = OnExpressYellow,
                            modifier = Modifier
                                .padding(10.dp)
                                .size(28.dp),
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("GGI CART COMMAND CENTER", style = MaterialTheme.typography.labelSmall, color = ExpressYellow)
                        Text("Master Admin Control", style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold), color = Color.White)
                        Text("Real-time control over users, partners, riders & store rules", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.78f))
                    }
                }
            }
        }

        // KPI Grid
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricStatCard("Total GMV", "₹${totalGmv.toInt()}", "${orders.size} orders", Icons.Rounded.TrendingUp, FreshEmerald, Modifier.weight(1f))
                MetricStatCard("Users", "${users.size}", "${users.count { it.active }} active", Icons.Rounded.Group, BrandCobalt, Modifier.weight(1f))
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricStatCard("Catalog", "${products.size}", "${products.count { it.featured }} featured", Icons.Rounded.Inventory2, WarmAmber, Modifier.weight(1f))
                MetricStatCard("Live Drops", "${orders.count { it.parsedStatus != OrderStatus.DELIVERED && it.parsedStatus != OrderStatus.CANCELLED }}", "${storeConfig.deliveryMinutes}m SLA", Icons.Rounded.ReceiptLong, HarvestCoral, Modifier.weight(1f))
            }
        }

        // Tabs
        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(
                    Triple(4, if (openSosCount > 0) "Live Map (SOS $openSosCount)" else "Live Map (${activeOrders.size})", Icons.Rounded.MyLocation),
                    Triple(6, "Claims ($openClaimsCount)", Icons.Rounded.ReportProblem),
                    Triple(2, "Orders (${orders.size})", Icons.Rounded.ReceiptLong),
                    Triple(0, "Users", Icons.Rounded.Group),
                    Triple(1, "Inventory", Icons.Rounded.Inventory2),
                    Triple(5, "Support ($openTicketsCount)", Icons.Rounded.SupportAgent),
                    Triple(3, "Settings", Icons.Rounded.Settings),
                ).forEach { (idx, label, icon) ->
                    FilterChip(
                        selected = activeTab == idx,
                        onClick = { activeTab = idx },
                        label = { Text(label) },
                        leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = if (idx == 4 && openSosCount > 0) HarvestCoral else BrandCobalt,
                            selectedLabelColor = Color.White,
                            selectedLeadingIconColor = ExpressYellow,
                        ),
                    )
                }
            }
        }

        when (activeTab) {
            0 -> {
                // USERS: ACTIVATE / DEACTIVATE, ROLES, DRIVER & PICKER APPROVAL
                if (pendingDriversCount > 0 || pendingPickersCount > 0) {
                    item {
                        Surface(
                            color = WarmAmberSoft,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, WarmAmber),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(Icons.Rounded.LocalShipping, contentDescription = null, tint = WarmAmber)
                                Text(
                                    text = "Pending Approvals: $pendingDriversCount driver(s) • $pendingPickersCount picker(s)",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }
                item {
                    OutlinedTextField(
                        value = userSearch,
                        onValueChange = { userSearch = it },
                        placeholder = { Text("Filter users by name, email, mobile, or vehicle...") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (filteredUsers.isEmpty()) {
                    item {
                        EmptyStateBlock(
                            icon = Icons.Rounded.Group,
                            title = "No Users Found",
                            message = "Registered Google accounts appear here for instant activation, driver approval, and role assignment.",
                        )
                    }
                } else {
                    items(filteredUsers, key = { it.id }) { user ->
                        val dStatus = user.parsedDriverStatus
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, if (dStatus == DriverApprovalStatus.PENDING) WarmAmber else MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(user.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                            if (user.emailVerified) {
                                                Icon(Icons.Rounded.Verified, contentDescription = "Verified email", tint = FreshEmerald, modifier = Modifier.size(15.dp))
                                            }
                                        }
                                        Text(user.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        if (user.phone.isNotBlank()) {
                                            Text("Mobile: ${user.phone}", style = MaterialTheme.typography.bodySmall, color = BrandCobalt)
                                        }
                                        if (user.vehicleNumber.isNotBlank()) {
                                            Text("Vehicle: ${user.vehicleNumber}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                                        }
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Switch(
                                            checked = user.active,
                                            onCheckedChange = { onToggleUserActive(user.userId, it) },
                                            modifier = Modifier.testTag("admin_user_active_${user.userId}"),
                                        )
                                        Text(
                                            text = if (user.active) "ACTIVE" else "DEACTIVATED",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (user.active) FreshEmerald else HarvestCoral,
                                        )
                                    }
                                }

                                // Customer Allow / Block + Seller Active/Inactive Row
                                Surface(
                                    color = if (user.customerBlocked) HarvestCoralSoft else MaterialTheme.colorScheme.background,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = if (user.customerBlocked) "Customer: BLOCKED" else "Customer: ALLOWED",
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                color = if (user.customerBlocked) HarvestCoral else FreshEmerald,
                                            )
                                            if (user.walletRefundBalance > 0.0) {
                                                Text(
                                                    text = "Refund Wallet: ₹${user.walletRefundBalance.toInt()}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = BrandCobalt,
                                                )
                                            }
                                        }
                                        OutlinedButton(
                                            onClick = { onToggleCustomerBlocked(user.userId, !user.customerBlocked) },
                                            border = BorderStroke(1.dp, if (user.customerBlocked) FreshEmerald else HarvestCoral),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.testTag("admin_block_customer_${user.userId}"),
                                        ) {
                                            Icon(
                                                imageVector = if (user.customerBlocked) Icons.Rounded.Verified else Icons.Rounded.Block,
                                                contentDescription = null,
                                                tint = if (user.customerBlocked) FreshEmerald else HarvestCoral,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                text = if (user.customerBlocked) "Allow" else "Block",
                                                color = if (user.customerBlocked) FreshEmerald else HarvestCoral,
                                            )
                                        }
                                    }
                                }

                                // Seller Active / Inactive Row
                                Surface(
                                    color = if (user.sellerActive) MaterialTheme.colorScheme.background else WarmAmberSoft,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = "Seller Panel: ${if (user.sellerActive) "ACTIVE" else "INACTIVE"}",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = if (user.sellerActive) FreshEmerald else WarmAmber,
                                        )
                                        Switch(
                                            checked = user.sellerActive,
                                            onCheckedChange = { onToggleSellerActive(user.userId, it) },
                                            modifier = Modifier.testTag("admin_seller_active_${user.userId}"),
                                        )
                                    }
                                }

                                // Driver Authorization, Active/Inactive & 2-Mistake Hold / Charge Recovery
                                Surface(
                                    color = when {
                                        user.driverHeld -> HarvestCoralSoft
                                        user.driverApproved && user.driverActive -> FreshEmeraldSoft
                                        dStatus == DriverApprovalStatus.PENDING -> WarmAmberSoft
                                        dStatus == DriverApprovalStatus.REJECTED -> HarvestCoralSoft
                                        else -> MaterialTheme.colorScheme.background
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    border = if (user.driverHeld) BorderStroke(1.5.dp, HarvestCoral) else null,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "Driver Authorization • Mistakes Today: ${user.driverMistakesToday}/2",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                                Text(
                                                    text = when {
                                                        user.driverHeld -> "HELD (Charge Due ₹${user.driverPendingChargeRs.toInt()})"
                                                        user.driverApproved && user.driverActive -> "APPROVED & ACTIVE"
                                                        user.driverApproved -> "APPROVED • INACTIVE"
                                                        dStatus == DriverApprovalStatus.PENDING -> "PENDING APPROVAL"
                                                        dStatus == DriverApprovalStatus.REJECTED -> "REJECTED / REVOKED"
                                                        else -> "Not Applied"
                                                    },
                                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                    color = when {
                                                        user.driverHeld -> HarvestCoral
                                                        user.driverApproved && user.driverActive -> FreshEmerald
                                                        dStatus == DriverApprovalStatus.PENDING -> WarmAmber
                                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                                    },
                                                )
                                            }
                                            if (user.driverApproved) {
                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    Switch(
                                                        checked = user.driverActive && !user.driverHeld,
                                                        onCheckedChange = { onToggleDriverActive(user.userId, it) },
                                                        modifier = Modifier.testTag("admin_driver_active_${user.userId}"),
                                                    )
                                                    OutlinedButton(
                                                        onClick = { onApproveDriver(user.userId, false) },
                                                        border = BorderStroke(1.dp, HarvestCoral),
                                                        shape = RoundedCornerShape(10.dp),
                                                        modifier = Modifier.testTag("admin_revoke_driver_${user.userId}"),
                                                    ) {
                                                        Text("Revoke", color = HarvestCoral)
                                                    }
                                                }
                                            } else {
                                                Button(
                                                    onClick = { onApproveDriver(user.userId, true) },
                                                    colors = ButtonDefaults.buttonColors(containerColor = FreshEmerald),
                                                    shape = RoundedCornerShape(10.dp),
                                                    modifier = Modifier.testTag("admin_approve_driver_${user.userId}"),
                                                ) {
                                                    Text("Approve Driver")
                                                }
                                            }
                                        }
                                        if (user.driverHeld || user.driverPendingChargeRs > 0.0) {
                                            if (user.driverHoldReason.isNotBlank()) {
                                                Text(user.driverHoldReason, style = MaterialTheme.typography.bodySmall, color = HarvestCoral)
                                            }
                                            Button(
                                                onClick = { onCollectDriverCharge(user.userId, user.driverPendingChargeRs.coerceAtLeast(0.0)) },
                                                enabled = !isBusy,
                                                colors = ButtonDefaults.buttonColors(containerColor = FreshEmerald),
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(48.dp)
                                                    .testTag("admin_collect_charge_${user.userId}"),
                                            ) {
                                                Text("Collect ₹${user.driverPendingChargeRs.toInt()} & Reactivate Driver")
                                            }
                                        }
                                    }
                                }

                                // Picker Authorization & Active / Inactive Row
                                val pStatus = user.parsedPickerStatus
                                Surface(
                                    color = when {
                                        user.pickerApproved && user.pickerActive -> FreshEmeraldSoft
                                        pStatus == DriverApprovalStatus.PENDING -> WarmAmberSoft
                                        pStatus == DriverApprovalStatus.REJECTED -> HarvestCoralSoft
                                        else -> MaterialTheme.colorScheme.background
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Picker Authorization${if (user.pickerZone.isNotBlank()) " • ${user.pickerZone}" else ""}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                            Text(
                                                text = when {
                                                    user.pickerApproved && user.pickerActive -> "APPROVED & ACTIVE"
                                                    user.pickerApproved -> "APPROVED • INACTIVE"
                                                    pStatus == DriverApprovalStatus.PENDING -> "PENDING (${user.pickerShift.ifBlank { "Shift" }})"
                                                    pStatus == DriverApprovalStatus.REJECTED -> "REJECTED / REVOKED"
                                                    else -> "Not Applied"
                                                },
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                color = when {
                                                    user.pickerApproved && user.pickerActive -> FreshEmerald
                                                    pStatus == DriverApprovalStatus.PENDING -> WarmAmber
                                                    pStatus == DriverApprovalStatus.REJECTED -> HarvestCoral
                                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                                },
                                            )
                                        }
                                        if (user.pickerApproved) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Switch(
                                                    checked = user.pickerActive,
                                                    onCheckedChange = { onTogglePickerActive(user.userId, it) },
                                                    modifier = Modifier.testTag("admin_picker_active_${user.userId}"),
                                                )
                                                OutlinedButton(
                                                    onClick = { onApprovePicker(user.userId, false) },
                                                    border = BorderStroke(1.dp, HarvestCoral),
                                                    shape = RoundedCornerShape(10.dp),
                                                    modifier = Modifier.testTag("admin_revoke_picker_${user.userId}"),
                                                ) {
                                                    Text("Revoke", color = HarvestCoral)
                                                }
                                            }
                                        } else {
                                            Button(
                                                onClick = { onApprovePicker(user.userId, true) },
                                                colors = ButtonDefaults.buttonColors(containerColor = BrandCobalt),
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier.testTag("admin_approve_picker_${user.userId}"),
                                            ) {
                                                Text("Approve Picker")
                                            }
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    UserRole.entries.forEach { role ->
                                        FilterChip(
                                            selected = user.parsedRole == role,
                                            onClick = { onChangeUserRole(user.userId, role) },
                                            label = { Text(role.label) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = if (role == UserRole.ADMIN) ExpressYellow else BrandCobaltSoft,
                                                selectedLabelColor = if (role == UserRole.ADMIN) OnExpressYellow else BrandCobalt,
                                            ),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                // INVENTORY: SCAN SKU / PRODUCT ID, ADD PHOTO, RESTOCK & ADD ITEMS
                item {
                    AdminSkuInventoryCard(
                        products = products,
                        isBusy = isBusy,
                        onRestock = onRestockProduct,
                        onAddInventoryProduct = onAddInventoryProduct,
                    )
                }
                items(products, key = { it.id }) { product ->
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                ProductPhotoView(
                                    imageKey = product.imageKey,
                                    photoBase64 = product.photoBase64,
                                    contentDescription = product.name,
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(RoundedCornerShape(10.dp)),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(product.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        "SKU: ${product.sku.ifBlank { product.id.take(8).uppercase() }} • Stock: ${product.stock}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (product.stock <= 10) HarvestCoral else BrandCobalt,
                                    )
                                    PriceDisplay(price = product.price, mrp = product.mrp)
                                }
                                IconButton(onClick = { onToggleFeatured(product.id, !product.featured) }) {
                                    Icon(
                                        imageVector = if (product.featured) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                        contentDescription = "Toggle recommended pick",
                                        tint = if (product.featured) WarmAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Switch(
                                    checked = product.active,
                                    onCheckedChange = { onToggleProductActive(product.id, it) },
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { onRestockProduct(product.id, product.stock + 10L, null, null) },
                                    border = BorderStroke(1.dp, FreshEmerald),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f).height(48.dp),
                                ) {
                                    Text("+10 Stock", color = FreshEmerald)
                                }
                                OutlinedButton(
                                    onClick = { onDeleteProduct(product.id) },
                                    border = BorderStroke(1.dp, HarvestCoral),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.height(48.dp),
                                ) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete listing", tint = HarvestCoral)
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
                // ORDERS: GLOBAL OVERRIDE
                if (orders.isEmpty()) {
                    item {
                        EmptyStateBlock(
                            icon = Icons.Rounded.ReceiptLong,
                            title = "No Platform Orders Yet",
                            message = "All customer orders appear here with live Admin dispatch & status override controls.",
                        )
                    }
                } else {
                    items(orders, key = { it.id }) { order ->
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${order.orderNumber} • ₹${order.totalAmount.toInt()}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold))
                                        Text("${order.customerName} → ${order.areaName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    OrderStatusChip(status = order.parsedStatus)
                                }
                                Surface(
                                    color = MaterialTheme.colorScheme.background,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(3.dp),
                                    ) {
                                        Text(
                                            text = "Picker: ${order.pickerName.ifBlank { "Waiting for Online Picker" }} • Checked ${order.pickedItems.size}/${order.itemSummaries.size}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = BrandCobalt,
                                        )
                                        Text(
                                            text = "Driver: ${order.deliveryPartnerName.ifBlank { "Unassigned" }} • OTP ${order.deliveryCode}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        if (order.hasLiveDriverLocation) {
                                            Text(
                                                text = String.format(
                                                    Locale.US,
                                                    "Live GPS: %.5f, %.5f • %s",
                                                    order.driverLat,
                                                    order.driverLng,
                                                    LocationPresets.formatDistance(order.driverDistanceMeters),
                                                ),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = FreshEmerald,
                                            )
                                        }
                                        val badges = buildList {
                                            if (order.arrivedAtDoor || order.parsedStatus == OrderStatus.ARRIVED) add("Van Reached (~10m)")
                                            if (order.otpVerified) add("OTP Verified")
                                            if (order.paymentCollected && order.collectedMethod.isNotBlank()) add("Paid: ${order.collectedMethod}")
                                        }
                                        if (badges.isNotEmpty()) {
                                            Text(
                                                text = badges.joinToString(" • "),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = FreshEmerald,
                                            )
                                        }
                                        if (order.driverMessage.isNotBlank()) {
                                            Text(
                                                text = "Msg: ${order.driverMessage}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    OrderStatus.entries.forEach { target ->
                                        FilterChip(
                                            selected = order.parsedStatus == target,
                                            onClick = { onUpdateOrderStatus(order.id, target) },
                                            label = { Text(target.label) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = if (target == OrderStatus.CANCELLED) HarvestCoralSoft else FreshEmeraldSoft,
                                                selectedLabelColor = if (target == OrderStatus.CANCELLED) HarvestCoral else FreshEmerald,
                                            ),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            3 -> {
                // STORE SETTINGS
                item {
                    StoreSettingsEditor(
                        storeConfig = storeConfig,
                        isBusy = isBusy,
                        onSave = onSaveStoreConfig,
                    )
                }
            }

            4 -> {
                // LIVE MAP: SOS ACCIDENT ALERTS + REAL-TIME DRIVER FLEET & ACTIVE DELIVERIES
                if (sosAlerts.isNotEmpty()) {
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.Emergency, contentDescription = null, tint = HarvestCoral)
                            Text(
                                text = "Driver SOS Accident Alerts ($openSosCount active)",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (openSosCount > 0) HarvestCoral else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                    items(sosAlerts.take(5), key = { "sos_${it.id}" }) { alert ->
                        AdminSosAlertCard(
                            alert = alert,
                            onUpdateStatus = { st, note -> onUpdateSosAlert(alert.id, st, note) },
                        )
                    }
                }

                item {
                    Text(
                        text = "Approved Drivers & Live GPS (${approvedDrivers.size})",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    )
                }
                if (approvedDrivers.isEmpty()) {
                    item {
                        EmptyStateBlock(
                            icon = Icons.Rounded.LocalShipping,
                            title = "No Approved Drivers Yet",
                            message = "Approve registered drivers in the Users tab to monitor their live online status and GPS locations here.",
                        )
                    }
                } else {
                    items(approvedDrivers, key = { "drv_${it.id}" }) { driver ->
                        val assignedCount = activeOrders.count { it.deliveryPartnerId == driver.userId }
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, if (driver.deliveryOnline) FreshEmerald else MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Surface(
                                    color = if (driver.hasLiveDriverLocation) FreshEmeraldSoft else BrandCobaltSoft,
                                    shape = RoundedCornerShape(12.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.MyLocation,
                                        contentDescription = null,
                                        tint = if (driver.hasLiveDriverLocation) FreshEmerald else BrandCobalt,
                                        modifier = Modifier
                                            .padding(10.dp)
                                            .size(22.dp),
                                    )
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "${driver.name} • ${if (driver.deliveryOnline) "ONLINE" else "OFFLINE"}",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    )
                                    Text(
                                        text = "Vehicle: ${driver.vehicleNumber.ifBlank { "N/A" }} • Active Orders: $assignedCount",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text = if (driver.hasLiveDriverLocation) {
                                            String.format(Locale.US, "GPS: %.5f, %.5f", driver.driverLat, driver.driverLng)
                                        } else {
                                            "GPS: Waiting for driver to turn on Live GPS"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (driver.hasLiveDriverLocation) FreshEmerald else WarmAmber,
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    Text(
                        text = "Active Customer Deliveries (${activeOrders.size})",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    )
                }
                if (activeOrders.isEmpty()) {
                    item {
                        EmptyStateBlock(
                            icon = Icons.Rounded.FactCheck,
                            title = "No Active Deliveries Right Now",
                            message = "When customers place orders, live route progress, picker status, and driver GPS appear here automatically.",
                        )
                    }
                } else {
                    items(activeOrders, key = { "live_${it.id}" }) { order ->
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${order.orderNumber} • ${order.customerName}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold))
                                        Text(
                                            "Picker: ${order.pickerName.ifBlank { "Pending" }} • Driver: ${order.deliveryPartnerName.ifBlank { "Unassigned" }}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    OrderStatusChip(status = order.parsedStatus)
                                }
                                LiveDeliveryTrackingMap(order = order)
                            }
                        }
                    }
                }
            }

            5 -> {
                // SUPPORT: LIVE TICKETS DESK
                if (tickets.isEmpty()) {
                    item {
                        EmptyStateBlock(
                            icon = Icons.Rounded.SupportAgent,
                            title = "No Support Tickets",
                            message = "Tickets raised by customers, pickers, drivers, or partners appear here for real-time Admin reply.",
                        )
                    }
                } else {
                    items(tickets, key = { "adm_tkt_${it.id}" }) { ticket ->
                        SupportTicketCard(
                            ticket = ticket,
                            canAdminReply = true,
                            isBusy = isBusy,
                            onReply = { status, reply -> onReplySupportTicket(ticket.id, status, reply) },
                        )
                    }
                }
            }

            6 -> {
                // CLAIMS: CUSTOMER PHOTO PROOF, DAMAGE/MISSING, MANUAL REFUND / COUPON, DRIVER 2/DAY AUTO-HOLD
                if (claimOrders.isEmpty()) {
                    item {
                        EmptyStateBlock(
                            icon = Icons.Rounded.ReportProblem,
                            title = "No Damage / Missing Claims",
                            message = "When customers upload received product photos or report damaged/missing items after delivery, they appear here for Refund, Coupon, or Driver Hold action.",
                        )
                    }
                } else {
                    items(claimOrders, key = { "claim_${it.id}" }) { order ->
                        AdminOrderClaimCard(
                            order = order,
                            isBusy = isBusy,
                            onResolveClaim = { st, refRs, code, coupRs, fault, chgRs, note ->
                                onResolveOrderClaim(order, st, refRs, code, coupRs, fault, chgRs, note)
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StoreSettingsEditor(
    storeConfig: StoreConfig,
    isBusy: Boolean,
    onSave: (String, String, Long, Double, Double, Boolean, String, String, String, String, String, String) -> Unit,
) {
    var promoTitle by remember(storeConfig.promoTitle) { mutableStateOf(storeConfig.promoTitle) }
    var promoSubtitle by remember(storeConfig.promoSubtitle) { mutableStateOf(storeConfig.promoSubtitle) }
    var minutesText by remember(storeConfig.deliveryMinutes) { mutableStateOf(storeConfig.deliveryMinutes.toString()) }
    var feeText by remember(storeConfig.deliveryFee) { mutableStateOf(storeConfig.deliveryFee.toInt().toString()) }
    var freeAboveText by remember(storeConfig.freeDeliveryAbove) { mutableStateOf(storeConfig.freeDeliveryAbove.toInt().toString()) }
    var storeOpen by remember(storeConfig.storeOpen) { mutableStateOf(storeConfig.storeOpen) }
    var customerAppUrl by remember(storeConfig.customerAppUrl) { mutableStateOf(storeConfig.customerAppUrl) }
    var pickerAppUrl by remember(storeConfig.pickerAppUrl) { mutableStateOf(storeConfig.pickerAppUrl) }
    var driverAppUrl by remember(storeConfig.driverAppUrl) { mutableStateOf(storeConfig.driverAppUrl) }
    var partnerAppUrl by remember(storeConfig.partnerAppUrl) { mutableStateOf(storeConfig.partnerAppUrl) }
    var supportAppUrl by remember(storeConfig.supportAppUrl) { mutableStateOf(storeConfig.supportAppUrl) }
    var adminAppUrl by remember(storeConfig.adminAppUrl) { mutableStateOf(storeConfig.adminAppUrl) }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Column {
                    Text("Store Accepting Orders", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                    Text("Master switch for Customer checkout", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = storeOpen, onCheckedChange = { storeOpen = it })
            }

            OutlinedTextField(
                value = promoTitle,
                onValueChange = { promoTitle = it },
                label = { Text("Hero Banner Headline") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = promoSubtitle,
                onValueChange = { promoSubtitle = it },
                label = { Text("Hero Banner Subcopy") },
                maxLines = 2,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = minutesText,
                    onValueChange = { minutesText = it.filter { c -> c.isDigit() } },
                    label = { Text("SLA (Min)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = feeText,
                    onValueChange = { feeText = it.filter { c -> c.isDigit() } },
                    label = { Text("Fee (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = freeAboveText,
                    onValueChange = { freeAboveText = it.filter { c -> c.isDigit() } },
                    label = { Text("Free ₹+") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f),
                )
            }

            Text(
                text = "Separate App Download Links (Optional)",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = BrandCobalt,
            )
            Text(
                text = "Paste real APK / Play Store HTTPS links after exporting separate builds. If left blank, Onboarding & Apps Guide show the live working shared app link.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(
                value = customerAppUrl,
                onValueChange = { customerAppUrl = it.take(300) },
                label = { Text("Customer App URL (com.ggicart.customer)") },
                placeholder = { Text("https://...") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("admin_url_customer"),
            )
            OutlinedTextField(
                value = pickerAppUrl,
                onValueChange = { pickerAppUrl = it.take(300) },
                label = { Text("Picker App URL (com.ggicart.picker)") },
                placeholder = { Text("https://...") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("admin_url_picker"),
            )
            OutlinedTextField(
                value = driverAppUrl,
                onValueChange = { driverAppUrl = it.take(300) },
                label = { Text("Driver App URL (com.ggicart.driver)") },
                placeholder = { Text("https://...") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("admin_url_driver"),
            )
            OutlinedTextField(
                value = partnerAppUrl,
                onValueChange = { partnerAppUrl = it.take(300) },
                label = { Text("Partner Seller URL (com.ggicart.partner)") },
                placeholder = { Text("https://...") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("admin_url_partner"),
            )
            OutlinedTextField(
                value = supportAppUrl,
                onValueChange = { supportAppUrl = it.take(300) },
                label = { Text("Support & SOS URL (com.ggicart.support)") },
                placeholder = { Text("https://...") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("admin_url_support"),
            )
            OutlinedTextField(
                value = adminAppUrl,
                onValueChange = { adminAppUrl = it.take(300) },
                label = { Text("Admin App URL (com.ggicart.admin)") },
                placeholder = { Text("https://...") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("admin_url_admin"),
            )

            Button(
                onClick = {
                    onSave(
                        promoTitle,
                        promoSubtitle,
                        (minutesText.toLongOrNull() ?: 5L).coerceIn(1L, 60L),
                        feeText.toDoubleOrNull() ?: 15.0,
                        freeAboveText.toDoubleOrNull() ?: 199.0,
                        storeOpen,
                        customerAppUrl,
                        pickerAppUrl,
                        driverAppUrl,
                        partnerAppUrl,
                        supportAppUrl,
                        adminAppUrl,
                    )
                },
                enabled = !isBusy && promoTitle.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = BrandCobalt),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("admin_save_config_button"),
            ) {
                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (isBusy) "Syncing..." else "Publish Settings & App Links")
            }
        }
    }
}
