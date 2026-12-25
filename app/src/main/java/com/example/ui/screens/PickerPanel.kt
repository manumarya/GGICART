package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.DriverApprovalStatus
import com.example.data.Order
import com.example.data.OrderStatus
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.components.EmptyStateBlock
import com.example.ui.components.MetricStatCard
import com.example.ui.components.OrderStatusChip
import com.example.ui.theme.BrandCobalt
import com.example.ui.theme.BrandCobaltDark
import com.example.ui.theme.BrandCobaltSoft
import com.example.ui.theme.ExpressYellow
import com.example.ui.theme.FreshEmerald
import com.example.ui.theme.FreshEmeraldSoft
import com.example.ui.theme.HarvestCoral
import com.example.ui.theme.HarvestCoralSoft
import com.example.ui.theme.OnExpressYellow
import com.example.ui.theme.WarmAmber
import com.example.ui.theme.WarmAmberSoft

@Composable
fun PickerPanel(
    profile: UserProfile?,
    isAdmin: Boolean,
    pickerQueueState: UiState<List<Order>>,
    isBusy: Boolean,
    onApplyAsPicker: (shift: String, zone: String, phone: String) -> Unit,
    onToggleOnline: (Boolean) -> Unit,
    onUpdateChecklist: (orderId: String, pickedItems: List<String>, markReady: Boolean) -> Unit,
) {
    val isApprovedPicker = isAdmin || (profile?.pickerApproved == true)
    val pickerStatus = profile?.parsedPickerStatus ?: DriverApprovalStatus.NONE

    if (!isApprovedPicker) {
        PickerApprovalGateScreen(
            profile = profile,
            status = pickerStatus,
            isBusy = isBusy,
            onApply = onApplyAsPicker,
        )
        return
    }

    val isOnline = profile?.pickerOnline ?: false
    val isPickerActive = isAdmin || (profile?.pickerActive != false)
    val queue = (pickerQueueState as? UiState.Success)?.data.orEmpty()
    val newCount = queue.count { it.parsedStatus == OrderStatus.PLACED }
    val pickingCount = queue.count { it.parsedStatus == OrderStatus.PICKING }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (!isPickerActive) {
            item {
                Surface(
                    color = HarvestCoralSoft,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.5.dp, HarvestCoral),
                    modifier = Modifier.fillMaxWidth().testTag("picker_inactive_banner"),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.WarningAmber, contentDescription = "Picker Inactive", tint = HarvestCoral, modifier = Modifier.size(22.dp))
                        Text(
                            text = "Picker account is set INACTIVE by Store Admin. Scanning and order dispatch are paused until reactivated.",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }

        // Online Picker Header
        item {
            Surface(
                color = if (!isPickerActive) HarvestCoral else if (isOnline) BrandCobaltDark else Color(0xFF1E293B),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = ExpressYellow, modifier = Modifier.size(14.dp))
                            Text(
                                text = if (!isPickerActive) "INACTIVE BY ADMIN" else "APPROVED ONLINE PICKER",
                                style = MaterialTheme.typography.labelSmall,
                                color = ExpressYellow,
                            )
                        }
                        Text(
                            text = when {
                                !isPickerActive -> "Picker Inactive"
                                isOnline -> "Picker Online & Receiving"
                                else -> "Picker Offline"
                            },
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color.White,
                        )
                        Text(
                            text = listOfNotNull(
                                profile?.pickerZone?.takeIf { it.isNotBlank() },
                                profile?.pickerShift?.takeIf { it.isNotBlank() },
                            ).joinToString(" • ").ifBlank { "Scan & tick every product to dispatch orders to authorized drivers." },
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.85f),
                        )
                    }
                    Switch(
                        checked = isOnline && isPickerActive,
                        enabled = isPickerActive,
                        onCheckedChange = onToggleOnline,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = OnExpressYellow,
                            checkedTrackColor = ExpressYellow,
                        ),
                        modifier = Modifier.testTag("picker_online_switch"),
                    )
                }
            }
        }

        // Picker Metrics
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricStatCard("New Orders", "$newCount", "auto-routed", Icons.Rounded.ReceiptLong, BrandCobalt, Modifier.weight(1f))
                MetricStatCard("Picking", "$pickingCount", "in progress", Icons.Rounded.FactCheck, WarmAmber, Modifier.weight(1f))
            }
        }

        if (queue.isEmpty()) {
            item {
                EmptyStateBlock(
                    icon = Icons.Rounded.QrCodeScanner,
                    title = "No Orders Waiting to Pick",
                    message = "As soon as a customer places an order, it moves to Store Admin and auto-routes right here for scanning & packing.",
                )
            }
        } else {
            items(queue, key = { it.id }) { order ->
                PickerOrderCard(
                    order = order,
                    isBusy = isBusy || !isPickerActive,
                    onUpdateChecklist = { picked, markReady ->
                        if (isPickerActive) {
                            onUpdateChecklist(order.id, picked, markReady)
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun PickerApprovalGateScreen(
    profile: UserProfile?,
    status: DriverApprovalStatus,
    isBusy: Boolean,
    onApply: (shift: String, zone: String, phone: String) -> Unit,
) {
    val shifts = listOf("Morning (6AM–2PM)", "Evening (2PM–10PM)", "Full Day")
    val zones = listOf("Indiranagar Hub", "Koramangala Hub", "HSR Layout Hub", "Whitefield Hub")
    var selectedShift by remember { mutableStateOf(profile?.pickerShift?.ifBlank { shifts.first() } ?: shifts.first()) }
    var selectedZone by remember { mutableStateOf(profile?.pickerZone?.ifBlank { zones.first() } ?: zones.first()) }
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
                            DriverApprovalStatus.PENDING -> "Picker App • Waiting for Admin"
                            DriverApprovalStatus.REJECTED -> "Picker Access Revoked"
                            else -> "Picker Registration App"
                        },
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                    )
                    Text(
                        text = when (status) {
                            DriverApprovalStatus.PENDING -> "Registered for ${profile?.pickerZone.orEmpty()} (${profile?.pickerShift.orEmpty()}). Ask Store Admin to click 'Approve Picker' in the Admin panel to unlock the scan queue."
                            DriverApprovalStatus.REJECTED -> "Your picker access is currently paused by Store Admin. You can update your shift and reapply below."
                            else -> "Register your shift, dark-store hub zone, and mobile number. Once Admin approves your picker account, customer orders route here automatically."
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
                        Text("Picker Registration Details", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        Text("Preferred Shift", style = MaterialTheme.typography.labelMedium)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            shifts.forEach { shift ->
                                FilterChip(
                                    selected = selectedShift == shift,
                                    onClick = { selectedShift = shift },
                                    label = { Text(shift) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = BrandCobaltSoft,
                                        selectedLabelColor = BrandCobalt,
                                    ),
                                )
                            }
                        }
                        Text("Dark Store Hub / Zone", style = MaterialTheme.typography.labelMedium)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            zones.forEach { zone ->
                                FilterChip(
                                    selected = selectedZone == zone,
                                    onClick = { selectedZone = zone },
                                    label = { Text(zone) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = FreshEmeraldSoft,
                                        selectedLabelColor = FreshEmerald,
                                    ),
                                )
                            }
                        }
                        OutlinedTextField(
                            value = phone,
                            onValueChange = { phone = it.filter { c -> c.isDigit() || c == '+' }.take(15) },
                            label = { Text("Picker Mobile Number") },
                            placeholder = { Text("10-digit mobile number") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("picker_phone_input"),
                        )
                        Button(
                            onClick = { onApply(selectedShift, selectedZone, phone) },
                            enabled = !isBusy && phone.count { it.isDigit() } >= 10,
                            colors = ButtonDefaults.buttonColors(containerColor = BrandCobalt),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("apply_picker_button"),
                        ) {
                            Text(if (isBusy) "Submitting..." else "Submit Picker Registration")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PickerOrderCard(
    order: Order,
    isBusy: Boolean,
    onUpdateChecklist: (List<String>, Boolean) -> Unit,
) {
    var pickedSet by remember(order.id, order.pickedItems) { mutableStateOf(order.pickedItems.toSet()) }
    val totalLines = order.itemSummaries.size.coerceAtLeast(1)
    val scannedCount = pickedSet.size.coerceAtMost(totalLines)
    val allScanned = scannedCount >= totalLines
    val progress = scannedCount.toFloat() / totalLines.toFloat()

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(if (allScanned) 2.dp else 1.dp, if (allScanned) FreshEmerald else MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "${order.orderNumber} • ${order.totalItems} units",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    )
                    Text(
                        "${order.customerName} • ${order.areaName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                OrderStatusChip(status = order.parsedStatus)
            }

            // Progress bar
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                    Text(
                        "Scanned & Ticked: $scannedCount / $totalLines",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (allScanned) FreshEmerald else BrandCobalt,
                    )
                    Text(
                        "${(progress * 100).toInt()}%",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (allScanned) FreshEmerald else BrandCobalt,
                    )
                }
                LinearProgressIndicator(
                    progress = { progress },
                    color = if (allScanned) FreshEmerald else BrandCobalt,
                    trackColor = MaterialTheme.colorScheme.background,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                )
            }

            // Interactive scan & tick checklist
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                order.itemSummaries.forEachIndexed { index, summary ->
                    val key = index.toString()
                    val isChecked = key in pickedSet
                    Surface(
                        color = if (isChecked) FreshEmeraldSoft else MaterialTheme.colorScheme.background,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, if (isChecked) FreshEmerald else MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val updated = if (isChecked) pickedSet - key else pickedSet + key
                                pickedSet = updated
                                onUpdateChecklist(updated.toList(), false)
                            }
                            .testTag("picker_item_${order.id}_$index"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(
                                checked = isChecked,
                                onCheckedChange = { checked ->
                                    val updated = if (checked) pickedSet + key else pickedSet - key
                                    pickedSet = updated
                                    onUpdateChecklist(updated.toList(), false)
                                },
                                colors = CheckboxDefaults.colors(checkedColor = FreshEmerald),
                            )
                            Text(
                                text = summary,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    textDecoration = if (isChecked) TextDecoration.LineThrough else TextDecoration.None,
                                    fontWeight = if (isChecked) FontWeight.Normal else FontWeight.SemiBold,
                                ),
                                color = if (isChecked) FreshEmerald else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                            Icon(
                                imageVector = if (isChecked) Icons.Rounded.CheckCircle else Icons.Rounded.QrCodeScanner,
                                contentDescription = if (isChecked) "Scanned" else "Tap to scan",
                                tint = if (isChecked) FreshEmerald else BrandCobalt,
                                modifier = Modifier
                                    .padding(end = 8.dp)
                                    .size(20.dp),
                            )
                        }
                    }
                }
            }

            // Quick Scan Next / Scan All button
            if (!allScanned) {
                OutlinedButton(
                    onClick = {
                        val nextIdx = (0 until totalLines).firstOrNull { it.toString() !in pickedSet } ?: 0
                        val updated = pickedSet + nextIdx.toString()
                        pickedSet = updated
                        onUpdateChecklist(updated.toList(), false)
                    },
                    enabled = !isBusy,
                    border = BorderStroke(1.5.dp, BrandCobalt),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("picker_scan_next_${order.id}"),
                ) {
                    Icon(Icons.Rounded.QrCodeScanner, contentDescription = null, tint = BrandCobalt, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Scan Next Item Barcode", color = BrandCobalt, style = MaterialTheme.typography.labelLarge)
                }
            }

            // Ready -> Auto-send to Admin-Authorized Driver App
            Button(
                onClick = {
                    val allKeys = (0 until totalLines).map { it.toString() }
                    onUpdateChecklist(allKeys, true)
                },
                enabled = !isBusy && allScanned,
                colors = ButtonDefaults.buttonColors(containerColor = FreshEmerald),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("picker_mark_ready_${order.id}"),
            ) {
                Icon(Icons.Rounded.LocalShipping, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (allScanned) "Ready • Send to Online Drivers" else "Scan All Items to Mark Ready",
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}
