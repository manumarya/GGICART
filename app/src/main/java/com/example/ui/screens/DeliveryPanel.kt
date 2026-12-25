package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DirectionsBike
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Message
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Sos
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.DriverApprovalStatus
import com.example.data.DriverLocationFix
import com.example.data.GpsState
import com.example.data.LocationPresets
import com.example.data.Order
import com.example.data.OrderStatus
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.hasLocationPermission
import com.example.ui.components.EmptyStateBlock
import com.example.ui.components.InteractivePinMap
import com.example.ui.components.MetricStatCard
import com.example.ui.components.OrderStatusChip
import com.example.ui.theme.BrandCobalt
import com.example.ui.theme.BrandCobaltSoft
import java.util.Locale
import com.example.ui.theme.ExpressYellow
import com.example.ui.theme.FreshEmerald
import com.example.ui.theme.FreshEmeraldDark
import com.example.ui.theme.FreshEmeraldSoft
import com.example.ui.theme.HarvestCoral
import com.example.ui.theme.HarvestCoralSoft
import com.example.ui.theme.OnExpressYellow
import com.example.ui.theme.WarmAmber
import com.example.ui.theme.WarmAmberSoft

private const val PAYOUT_PER_DROP = 35

private fun launchGoogleMapsDirections(context: Context, lat: Double, lng: Double, address: String) {
    val encodedAddress = Uri.encode(address)
    val navUri = Uri.parse("google.navigation:q=$lat,$lng")
    val navIntent = Intent(Intent.ACTION_VIEW, navUri).apply {
        setPackage("com.google.android.apps.maps")
    }
    try {
        context.startActivity(navIntent)
    } catch (_: Exception) {
        val fallbackUri = Uri.parse("https://www.google.com/maps/dir/?api=1&destination=$lat,$lng&query=$encodedAddress")
        context.startActivity(Intent(Intent.ACTION_VIEW, fallbackUri))
    }
}

private fun launchDialer(context: Context, phone: String) {
    if (phone.isBlank()) return
    context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone")))
}

private fun launchSms(context: Context, phone: String, message: String) {
    if (phone.isBlank()) return
    val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$phone")).apply {
        putExtra("sms_body", message)
    }
    try {
        context.startActivity(intent)
    } catch (_: Exception) {
        // Fallback silently if SMS app absent on emulator
    }
}

@Composable
fun DeliveryPanel(
    profile: UserProfile?,
    isAdmin: Boolean,
    readyPickupOrdersState: UiState<List<Order>>,
    driverOrdersState: UiState<List<Order>>,
    gpsSharingEnabled: Boolean,
    gpsState: GpsState,
    lastGpsFix: DriverLocationFix?,
    isBusy: Boolean,
    onApplyAsDriver: (vehicleNumber: String, phone: String) -> Unit,
    onToggleOnline: (Boolean) -> Unit,
    onToggleGpsSharing: (Boolean) -> Unit,
    onAcceptPickup: (String) -> Unit,
    onMarkArrived: (String, String) -> Unit,
    onSendMessage: (String, String) -> Unit,
    onCompleteDelivery: (String, String) -> Unit,
    onOpenSos: () -> Unit,
) {
    val context = LocalContext.current
    val isApprovedDriver = isAdmin || (profile?.driverApproved == true)
    val driverStatus = profile?.parsedDriverStatus ?: DriverApprovalStatus.NONE

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val granted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        onToggleGpsSharing(granted)
    }

    // Gate driver workspace behind Admin approval!
    if (!isApprovedDriver) {
        DriverApprovalGateScreen(
            profile = profile,
            status = driverStatus,
            isBusy = isBusy,
            onApply = onApplyAsDriver,
        )
        return
    }

    var activeTab by remember { mutableIntStateOf(0) } // 0 = Ready Pickups, 1 = My Drops
    val isOnline = profile?.deliveryOnline ?: false
    val isDriverHeld = !isAdmin && (profile?.driverHeld == true)
    val isDriverActive = isAdmin || (profile?.driverActive != false)
    val canWork = isAdmin || (profile?.canDriverWork == true)
    val mistakesToday = profile?.driverMistakesToday ?: 0L
    val pendingChargeRs = profile?.driverPendingChargeRs ?: 0.0

    val readyOrders = (readyPickupOrdersState as? UiState.Success)?.data.orEmpty()
        .filter { it.deliveryPartnerId.isBlank() }
    val myOrders = (driverOrdersState as? UiState.Success)?.data.orEmpty()
    val activeDrops = myOrders.filter {
        it.parsedStatus == OrderStatus.OUT_FOR_DELIVERY || it.parsedStatus == OrderStatus.ARRIVED
    }
    val completedDrops = myOrders.filter { it.parsedStatus == OrderStatus.DELIVERED }
    val earnings = completedDrops.size * PAYOUT_PER_DROP

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Account Held / Inactive Banners
        if (isDriverHeld) {
            item {
                Surface(
                    color = HarvestCoralSoft,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.5.dp, HarvestCoral),
                    modifier = Modifier.fillMaxWidth().testTag("driver_held_banner"),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Icon(Icons.Rounded.WarningAmber, contentDescription = "Driver ID Held", tint = HarvestCoral, modifier = Modifier.size(24.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "DRIVER ID ON HOLD ($mistakesToday/2 mistakes today)",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = HarvestCoral,
                            )
                            Text(
                                text = buildString {
                                    if (!profile?.driverHoldReason.isNullOrBlank()) {
                                        append(profile?.driverHoldReason)
                                        append(" • ")
                                    }
                                    append("Pending product charge: ₹${pendingChargeRs.toInt()}. ")
                                    append("Admin must record charge recovery and reactivate your ID before you can take orders.")
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }
        } else if (!isDriverActive) {
            item {
                Surface(
                    color = WarmAmberSoft,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, WarmAmber),
                    modifier = Modifier.fillMaxWidth().testTag("driver_inactive_banner"),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.WarningAmber, contentDescription = "Driver Inactive", tint = WarmAmber, modifier = Modifier.size(22.dp))
                        Text(
                            text = "Your driver account is set INACTIVE by Store Admin. Contact Admin or Help Center to reactivate.",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        } else if (mistakesToday > 0L) {
            item {
                Surface(
                    color = WarmAmberSoft,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, WarmAmber),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Safety notice: $mistakesToday / 2 mistakes recorded today. 2 mistakes in the same day puts your Driver ID on hold.",
                        style = MaterialTheme.typography.labelMedium,
                        color = WarmAmber,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }
        }

        // Authorized Driver Duty Banner
        item {
            Surface(
                color = if (!canWork) HarvestCoral else if (isOnline) FreshEmeraldDark else Color(0xFF1E293B),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = ExpressYellow, modifier = Modifier.size(14.dp))
                                Text(
                                    text = if (!canWork) "DUTY PAUSED BY ADMIN" else "ADMIN AUTHORIZED DRIVER",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ExpressYellow,
                                )
                            }
                            Text(
                                text = when {
                                    isDriverHeld -> "ID Held • Pay ₹${pendingChargeRs.toInt()}"
                                    !isDriverActive -> "Inactive by Admin"
                                    isOnline -> "Online • Ready for Dispatch"
                                    else -> "Currently Offline"
                                },
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = Color.White,
                            )
                            Text(
                                text = profile?.vehicleNumber?.takeIf { it.isNotBlank() }?.let { "Vehicle: $it • Receive picker-ready orders" }
                                    ?: "Toggle online to receive orders from Picker App",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.85f),
                            )
                        }
                        Switch(
                            checked = isOnline && canWork,
                            enabled = canWork,
                            onCheckedChange = onToggleOnline,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = OnExpressYellow,
                                checkedTrackColor = ExpressYellow,
                            ),
                            modifier = Modifier.testTag("delivery_online_switch"),
                        )
                    }
                    Button(
                        onClick = onOpenSos,
                        colors = ButtonDefaults.buttonColors(containerColor = HarvestCoral, contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("driver_sos_button"),
                    ) {
                        Icon(Icons.Rounded.Sos, contentDescription = "SOS Emergency", modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Accident SOS • Ambulance & Nearby Riders", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        // Real-Time GPS Location Sharing Card (streams live coordinates to Customer & Admin)
        item {
            val isLive = gpsSharingEnabled && gpsState == GpsState.LIVE
            Surface(
                color = if (isLive) FreshEmeraldSoft else MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, if (isLive) FreshEmerald else MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MyLocation,
                                contentDescription = "Live GPS tracking",
                                tint = if (isLive) FreshEmerald else BrandCobalt,
                                modifier = Modifier.size(22.dp),
                            )
                            Column {
                                Text(
                                    text = "Live GPS Location Tracking",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                )
                                Text(
                                    text = when (gpsState) {
                                        GpsState.LIVE -> lastGpsFix?.let {
                                            String.format(Locale.US, "Streaming • %.5f, %.5f (±%dm)", it.latitude, it.longitude, it.accuracyMeters.toInt())
                                        } ?: "Streaming live to Customer & Admin"
                                        GpsState.WAITING_FOR_FIX -> "GPS ON • waiting for satellite/network fix..."
                                        GpsState.PERMISSION_REQUIRED -> "Allow location permission to share live GPS"
                                        GpsState.PROVIDER_DISABLED -> "Turn on device Location (GPS) in Settings"
                                        GpsState.IDLE -> "Off • turn ON so Customer & Admin track you live"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isLive) FreshEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Switch(
                            checked = gpsSharingEnabled,
                            onCheckedChange = { wantOn ->
                                if (!wantOn) {
                                    onToggleGpsSharing(false)
                                } else if (context.hasLocationPermission()) {
                                    onToggleGpsSharing(true)
                                } else {
                                    permissionLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.ACCESS_FINE_LOCATION,
                                            Manifest.permission.ACCESS_COARSE_LOCATION,
                                        )
                                    )
                                }
                            },
                            modifier = Modifier.testTag("driver_gps_switch"),
                        )
                    }

                    if (gpsState == GpsState.PROVIDER_DISABLED) {
                        OutlinedButton(
                            onClick = {
                                runCatching { context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)) }
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("Open Device Location Settings")
                        }
                    } else if (lastGpsFix != null && activeDrops.isNotEmpty()) {
                        val firstDrop = activeDrops.first()
                        val meters = LocationPresets.haversineMeters(
                            lastGpsFix.latitude, lastGpsFix.longitude, firstDrop.destLat, firstDrop.destLng
                        )
                        Text(
                            text = "Distance to ${firstDrop.orderNumber}: ${LocationPresets.formatDistance(meters)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = BrandCobalt,
                        )
                    }
                }
            }
        }

        // KPI Row
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricStatCard("Earnings", "₹$earnings", "₹$PAYOUT_PER_DROP / drop", Icons.Rounded.AccountBalanceWallet, FreshEmerald, Modifier.weight(1f))
                MetricStatCard("Delivered", "${completedDrops.size}", "${activeDrops.size} active", Icons.Rounded.DirectionsBike, BrandCobalt, Modifier.weight(1f))
            }
        }

        // Tabs
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilterChip(
                    selected = activeTab == 0,
                    onClick = { activeTab = 0 },
                    label = { Text("Picker Ready (${readyOrders.size})") },
                    leadingIcon = { Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ExpressYellow,
                        selectedLabelColor = OnExpressYellow,
                        selectedLeadingIconColor = OnExpressYellow,
                    ),
                )
                FilterChip(
                    selected = activeTab == 1,
                    onClick = { activeTab = 1 },
                    label = { Text("My Drops (${activeDrops.size})") },
                    leadingIcon = { Icon(Icons.Rounded.LocalShipping, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = BrandCobalt,
                        selectedLabelColor = Color.White,
                        selectedLeadingIconColor = Color.White,
                    ),
                )
            }
        }

        if (activeTab == 0) {
            if (readyOrders.isEmpty()) {
                item {
                    EmptyStateBlock(
                        icon = Icons.Rounded.DirectionsBike,
                        title = "No Picker-Ready Orders Yet",
                        message = "Once the Online Picker scans & marks items Ready, orders appear here automatically for authorized drivers.",
                    )
                }
            } else {
                items(readyOrders, key = { it.id }) { order ->
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                Column {
                                    Text("${order.orderNumber} • Collect ₹${order.totalAmount.toInt()}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold))
                                    Text("${order.totalItems} items • Packed by ${order.pickerName.ifBlank { "Picker" }}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                OrderStatusChip(status = order.parsedStatus)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = HarvestCoral, modifier = Modifier.size(18.dp))
                                Text("${order.customerName} • ${order.areaName}", style = MaterialTheme.typography.titleSmall)
                            }
                            Text(order.addressSummary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Button(
                                onClick = {
                                    onAcceptPickup(order.id)
                                    activeTab = 1
                                },
                                enabled = !isBusy && canWork,
                                colors = ButtonDefaults.buttonColors(containerColor = FreshEmerald),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("accept_pickup_${order.id}"),
                            ) {
                                Icon(Icons.Rounded.DirectionsBike, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (canWork) "Accept & Navigate (+₹$PAYOUT_PER_DROP)" else "Blocked • Resolve Hold/Status",
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }
                        }
                    }
                }
            }
        } else {
            if (myOrders.isEmpty()) {
                item {
                    EmptyStateBlock(
                        icon = Icons.Rounded.LocalShipping,
                        title = "No Assigned Deliveries",
                        message = "Accept a Picker-ready order to launch Google Maps Directions, confirm 10m arrival, verify OTP, and collect payment.",
                    )
                }
            } else {
                items(myOrders, key = { it.id }) { order ->
                    DriverActiveOrderCard(
                        order = order,
                        isBusy = isBusy,
                        canWork = canWork,
                        onMarkArrived = { msg -> onMarkArrived(order.id, msg) },
                        onSendMessage = { msg -> onSendMessage(order.id, msg) },
                        onCompleteDelivery = { method -> onCompleteDelivery(order.id, method) },
                    )
                }
            }
        }
    }
}

@Composable
private fun DriverApprovalGateScreen(
    profile: UserProfile?,
    status: DriverApprovalStatus,
    isBusy: Boolean,
    onApply: (String, String) -> Unit,
) {
    var vehicleNumber by remember { mutableStateOf(profile?.vehicleNumber.orEmpty()) }
    var phone by remember { mutableStateOf(profile?.phone.orEmpty()) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Surface(
                color = when (status) {
                    DriverApprovalStatus.PENDING -> WarmAmberSoft
                    DriverApprovalStatus.REJECTED -> HarvestCoralSoft
                    else -> BrandCobaltSoft
                },
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.HourglassTop,
                        contentDescription = null,
                        tint = when (status) {
                            DriverApprovalStatus.PENDING -> WarmAmber
                            DriverApprovalStatus.REJECTED -> HarvestCoral
                            else -> BrandCobalt
                        },
                        modifier = Modifier.size(34.dp),
                    )
                    Text(
                        text = when (status) {
                            DriverApprovalStatus.PENDING -> "Driver App • Waiting for Admin"
                            DriverApprovalStatus.REJECTED -> "Driver Authorization Revoked"
                            else -> "Driver Registration App"
                        },
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                    )
                    Text(
                        text = when (status) {
                            DriverApprovalStatus.PENDING -> "Your driver request (${profile?.vehicleNumber.orEmpty()}) has been sent. Ask the Store Admin to click 'Approve Driver' in the Admin panel to unlock pickups."
                            DriverApprovalStatus.REJECTED -> "Your driver access is currently paused by Store Admin. You may resubmit your vehicle details below."
                            else -> "Submit your vehicle number and mobile number. Once the Store Admin approves your driver account, you'll receive Picker-ready orders automatically."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        if (status != DriverApprovalStatus.PENDING) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text("Driver Registration Details", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        OutlinedTextField(
                            value = vehicleNumber,
                            onValueChange = { vehicleNumber = it.uppercase().take(20) },
                            label = { Text("Vehicle Number") },
                            placeholder = { Text("e.g., KA-01-AB-1234") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("driver_vehicle_input"),
                        )
                        OutlinedTextField(
                            value = phone,
                            onValueChange = { phone = it.filter { c -> c.isDigit() || c == '+' }.take(15) },
                            label = { Text("Driver Mobile Number") },
                            placeholder = { Text("10-digit phone number") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Button(
                            onClick = { onApply(vehicleNumber, phone) },
                            enabled = !isBusy && vehicleNumber.trim().length >= 4,
                            colors = ButtonDefaults.buttonColors(containerColor = BrandCobalt),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("apply_driver_button"),
                        ) {
                            Text(if (isBusy) "Submitting..." else "Apply for Admin Driver Approval")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DriverActiveOrderCard(
    order: Order,
    isBusy: Boolean,
    canWork: Boolean,
    onMarkArrived: (String) -> Unit,
    onSendMessage: (String) -> Unit,
    onCompleteDelivery: (String) -> Unit,
) {
    val context = LocalContext.current
    val status = order.parsedStatus
    val isInProgress = status == OrderStatus.OUT_FOR_DELIVERY || status == OrderStatus.ARRIVED
    val hasArrived = status == OrderStatus.ARRIVED || order.arrivedAtDoor

    var enteredOtp by remember(order.id) { mutableStateOf("") }
    var otpVerified by remember(order.id, order.otpVerified) { mutableStateOf(order.otpVerified) }
    var selectedPayMethod by remember(order.id) {
        mutableStateOf(if (order.parsedPayment == com.example.data.PaymentMethod.COD) "CASH" else "ONLINE")
    }
    var customMsg by remember(order.id) { mutableStateOf("") }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(if (isInProgress) 2.dp else 1.dp, if (hasArrived) FreshEmerald else if (isInProgress) BrandCobalt else MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Column {
                    Text(order.orderNumber, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold))
                    Text(
                        "Collect ₹${order.totalAmount.toInt()} • ${order.parsedPayment.label}",
                        style = MaterialTheme.typography.bodySmall,
                        color = WarmAmber,
                    )
                }
                OrderStatusChip(status = status)
            }

            if (isInProgress) {
                InteractivePinMap(
                    pinX = order.pinX.toFloat().coerceIn(0.06f, 0.94f),
                    pinY = order.pinY.toFloat().coerceIn(0.08f, 0.92f),
                    onPinMoved = { _, _ -> },
                    interactive = false,
                    modifier = Modifier.height(150.dp),
                )

                Text(
                    "${order.customerName} • ${order.addressSummary}",
                    style = MaterialTheme.typography.bodyMedium,
                )

                // Step 1: Google Maps Directions + Call / SMS
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = {
                            launchGoogleMapsDirections(
                                context = context,
                                lat = order.destLat,
                                lng = order.destLng,
                                address = order.addressSummary,
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = BrandCobalt),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("google_maps_nav_${order.id}"),
                    ) {
                        Icon(Icons.Rounded.Navigation, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Google Maps", style = MaterialTheme.typography.labelLarge)
                    }
                    if (order.customerPhone.isNotBlank()) {
                        OutlinedButton(
                            onClick = { launchDialer(context, order.customerPhone) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.height(48.dp),
                        ) {
                            Icon(Icons.Rounded.Phone, contentDescription = "Call customer", tint = BrandCobalt)
                        }
                    }
                }

                // Step 2: Van Reached (~10 mtrs) & Customer Messaging
                if (!hasArrived) {
                    Button(
                        onClick = {
                            val arrivalMsg = "Van reached (~10 mtrs from your address pin). Please share your 4-digit OTP."
                            onMarkArrived(arrivalMsg)
                            launchSms(context, order.customerPhone, "GGI CART: $arrivalMsg")
                        },
                        enabled = !isBusy && canWork,
                        colors = ButtonDefaults.buttonColors(containerColor = ExpressYellow, contentColor = OnExpressYellow),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("van_reached_10m_${order.id}"),
                    ) {
                        Icon(Icons.Rounded.LocationOn, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Van Reached (~10 mtrs) • Notify Customer", style = MaterialTheme.typography.labelLarge)
                    }
                } else {
                    Surface(color = FreshEmeraldSoft, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                "Customer Notified: Van Reached (~10 mtrs)",
                                style = MaterialTheme.typography.labelLarge,
                                color = FreshEmerald,
                            )
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                listOf("I am at the gate", "Please share OTP", "Calling now").forEach { quick ->
                                    FilterChip(
                                        selected = false,
                                        onClick = { onSendMessage(quick) },
                                        label = { Text(quick) },
                                        leadingIcon = { Icon(Icons.Rounded.Message, contentDescription = null, modifier = Modifier.size(14.dp)) },
                                    )
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = customMsg,
                                    onValueChange = { customMsg = it },
                                    placeholder = { Text("Custom note to customer...") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f),
                                )
                                Button(
                                    onClick = {
                                        if (customMsg.isNotBlank()) {
                                            onSendMessage(customMsg)
                                            customMsg = ""
                                        }
                                    },
                                    enabled = customMsg.isNotBlank(),
                                    colors = ButtonDefaults.buttonColors(containerColor = BrandCobalt),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.height(48.dp),
                                ) { Text("Send") }
                            }
                        }
                    }

                    // Step 3: Mandatory OTP Verification
                    OutlinedTextField(
                        value = enteredOtp,
                        onValueChange = {
                            enteredOtp = it.filter { c -> c.isDigit() }.take(4)
                            if (enteredOtp == order.deliveryCode) {
                                otpVerified = true
                            } else {
                                otpVerified = false
                            }
                        },
                        label = { Text("Step 1: Verify Customer 4-Digit OTP") },
                        placeholder = { Text("Enter OTP from customer app (${order.deliveryCode})") },
                        trailingIcon = {
                            if (otpVerified) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = "OTP verified", tint = FreshEmerald)
                            }
                        },
                        isError = enteredOtp.length == 4 && !otpVerified,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("delivery_otp_input_${order.id}"),
                    )

                    // Step 4: Collect Payment (Online / Cash)
                    Text(
                        "Step 2: Collect Payment (₹${order.totalAmount.toInt()})",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FilterChip(
                            selected = selectedPayMethod == "CASH",
                            onClick = { selectedPayMethod = "CASH" },
                            label = { Text("Cash Collected") },
                            leadingIcon = { Icon(Icons.Rounded.Payments, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = FreshEmeraldSoft,
                                selectedLabelColor = FreshEmerald,
                                selectedLeadingIconColor = FreshEmerald,
                            ),
                        )
                        FilterChip(
                            selected = selectedPayMethod == "ONLINE",
                            onClick = { selectedPayMethod = "ONLINE" },
                            label = { Text("Online / UPI Paid") },
                            leadingIcon = { Icon(Icons.Rounded.QrCode2, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = BrandCobaltSoft,
                                selectedLabelColor = BrandCobalt,
                                selectedLeadingIconColor = BrandCobalt,
                            ),
                        )
                    }

                    // Step 5: Deliver Order (Unlocked ONLY after OTP verified!)
                    Button(
                        onClick = { onCompleteDelivery(selectedPayMethod) },
                        enabled = !isBusy && canWork && otpVerified,
                        colors = ButtonDefaults.buttonColors(containerColor = FreshEmerald),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("complete_delivery_${order.id}"),
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (otpVerified) "OTP Verified • Collect $selectedPayMethod & Deliver" else "Verify Customer OTP to Deliver",
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            } else {
                Text(
                    "Delivered • OTP Verified • Payment Collected (${order.collectedMethod.ifBlank { order.paymentMethod }})",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = FreshEmerald,
                )
            }
        }
    }
}
