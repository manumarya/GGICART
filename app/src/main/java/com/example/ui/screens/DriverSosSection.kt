package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.DirectionsBike
import androidx.compose.material.icons.rounded.Emergency
import androidx.compose.material.icons.rounded.FamilyRestroom
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.LocalPolice
import androidx.compose.material.icons.rounded.Message
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Sos
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.DriverLocationFix
import com.example.data.LocationPresets
import com.example.data.RiderPresence
import com.example.data.SosAlert
import com.example.data.SosStatus
import com.example.data.UserProfile
import com.example.ui.theme.BrandCobalt
import com.example.ui.theme.BrandCobaltSoft
import com.example.ui.theme.FreshEmerald
import com.example.ui.theme.FreshEmeraldSoft
import com.example.ui.theme.HarvestCoral
import com.example.ui.theme.HarvestCoralSoft
import com.example.ui.theme.WarmAmber
import com.example.ui.theme.WarmAmberSoft
import java.util.Locale

private fun openDialer(context: Context, number: String) {
    if (number.isBlank()) return
    runCatching {
        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number")))
    }
}

private fun openSms(context: Context, number: String, body: String) {
    if (number.isBlank()) return
    val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$number")).apply {
        putExtra("sms_body", body)
    }
    runCatching { context.startActivity(intent) }
}

private fun openMapPin(context: Context, lat: Double, lng: Double) {
    val uri = Uri.parse("https://www.google.com/maps/search/?api=1&query=$lat,$lng")
    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
}

@Composable
fun DriverSosEmergencyContent(
    profile: UserProfile?,
    isAdmin: Boolean,
    sosAlerts: List<SosAlert>,
    riders: List<RiderPresence>,
    lastGpsFix: DriverLocationFix?,
    isBusy: Boolean,
    onSaveEmergencyContact: (String, String) -> Unit,
    onTriggerSos: (String, () -> Unit) -> Unit,
    onAdminUpdateSos: (String, SosStatus, String) -> Unit,
) {
    val context = LocalContext.current
    val myLat = lastGpsFix?.latitude ?: (profile?.driverLat ?: 0.0)
    val myLng = lastGpsFix?.longitude ?: (profile?.driverLng ?: 0.0)
    val hasMyGps = myLat != 0.0 || myLng != 0.0

    var familyName by remember(profile?.emergencyContactName) {
        mutableStateOf(profile?.emergencyContactName.orEmpty())
    }
    var familyPhone by remember(profile?.emergencyContactPhone) {
        mutableStateOf(profile?.emergencyContactPhone.orEmpty())
    }
    var sosMessage by remember {
        mutableStateOf("Road accident / medical emergency — please send ambulance and nearby rider help.")
    }

    val nearbyRiders = remember(riders, profile?.userId, myLat, myLng, hasMyGps) {
        val others = riders.filter { it.online && it.driverId != profile?.userId }
        if (hasMyGps) {
            others.map { rider ->
                val dist: Long? = if (rider.hasLocation) {
                    LocationPresets.haversineMeters(myLat, myLng, rider.lat, rider.lng)
                } else null
                rider to dist
            }.sortedBy { it.second ?: Long.MAX_VALUE }
        } else {
            others.map { it to null }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // 1. One-tap Emergency Ambulance & Helplines (ACTION_DIAL only — Play Policy compliant)
        Surface(
            color = HarvestCoralSoft,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.5.dp, HarvestCoral),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Emergency, contentDescription = "Emergency numbers", tint = HarvestCoral, modifier = Modifier.size(24.dp))
                    Column {
                        Text(
                            text = "Driver Accident SOS & Ambulance",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = HarvestCoral,
                        )
                        Text(
                            text = "Tap any number to open your phone dialer instantly.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    EmergencyDialTile(
                        label = "Ambulance",
                        number = "108",
                        icon = Icons.Rounded.LocalHospital,
                        accent = HarvestCoral,
                        onClick = { openDialer(context, "108") },
                        modifier = Modifier.weight(1f).testTag("sos_dial_108"),
                    )
                    EmergencyDialTile(
                        label = "Emergency",
                        number = "112",
                        icon = Icons.Rounded.Emergency,
                        accent = Color(0xFFB91C1C),
                        onClick = { openDialer(context, "112") },
                        modifier = Modifier.weight(1f).testTag("sos_dial_112"),
                    )
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    EmergencyDialTile(
                        label = "Police",
                        number = "100",
                        icon = Icons.Rounded.LocalPolice,
                        accent = BrandCobalt,
                        onClick = { openDialer(context, "100") },
                        modifier = Modifier.weight(1f).testTag("sos_dial_100"),
                    )
                    EmergencyDialTile(
                        label = "Highway",
                        number = "1033",
                        icon = Icons.Rounded.Call,
                        accent = WarmAmber,
                        onClick = { openDialer(context, "1033") },
                        modifier = Modifier.weight(1f).testTag("sos_dial_1033"),
                    )
                }
            }
        }

        // 2. Family Emergency Contact
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.FamilyRestroom, contentDescription = "Family contact", tint = BrandCobalt)
                    Text(
                        text = "Family Emergency Contact",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    )
                }
                OutlinedTextField(
                    value = familyName,
                    onValueChange = { familyName = it.take(60) },
                    label = { Text("Family Member Name") },
                    placeholder = { Text("e.g., Father / Spouse / Brother") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("sos_family_name_input"),
                )
                OutlinedTextField(
                    value = familyPhone,
                    onValueChange = { familyPhone = it.filter { c -> c.isDigit() || c == '+' }.take(15) },
                    label = { Text("Family Mobile Number") },
                    placeholder = { Text("10-digit emergency number") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("sos_family_phone_input"),
                )
                Button(
                    onClick = { onSaveEmergencyContact(familyName, familyPhone) },
                    enabled = !isBusy && familyName.isNotBlank() && familyPhone.count { it.isDigit() } >= 10,
                    colors = ButtonDefaults.buttonColors(containerColor = BrandCobalt),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("sos_save_family_button"),
                ) {
                    Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Save Family Contact")
                }
                if (familyPhone.count { it.isDigit() } >= 10) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { openDialer(context, familyPhone) },
                            border = BorderStroke(1.dp, FreshEmerald),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("sos_call_family_button"),
                        ) {
                            Icon(Icons.Rounded.Call, contentDescription = "Call family", tint = FreshEmerald, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Call Family", color = FreshEmerald)
                        }
                        OutlinedButton(
                            onClick = {
                                val locText = if (hasMyGps) {
                                    "https://www.google.com/maps/search/?api=1&query=$myLat,$myLng"
                                } else "Location unavailable — please call me"
                                openSms(
                                    context,
                                    familyPhone,
                                    "SOS EMERGENCY (GGI CART Driver ${profile?.name.orEmpty()}): $sosMessage Location: $locText",
                                )
                            },
                            border = BorderStroke(1.dp, HarvestCoral),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("sos_sms_family_button"),
                        ) {
                            Icon(Icons.Rounded.Message, contentDescription = "SMS family", tint = HarvestCoral, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("SMS SOS", color = HarvestCoral)
                        }
                    }
                }
            }
        }

        // 3. Send Live Accident SOS Broadcast to Admin & Nearby Riders
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.5.dp, HarvestCoral),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Sos, contentDescription = "Live SOS broadcast", tint = HarvestCoral)
                    Column {
                        Text(
                            text = "Send Live SOS Alert",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        )
                        Text(
                            text = if (hasMyGps) {
                                String.format(Locale.US, "Attaching live GPS: %.5f, %.5f", myLat, myLng)
                            } else {
                                "Turn on Driver Live GPS for exact accident pin"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (hasMyGps) FreshEmerald else WarmAmber,
                        )
                    }
                }
                OutlinedTextField(
                    value = sosMessage,
                    onValueChange = { sosMessage = it.take(300) },
                    label = { Text("Emergency Details") },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("sos_message_input"),
                )
                Button(
                    onClick = { onTriggerSos(sosMessage) {} },
                    enabled = !isBusy && sosMessage.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = HarvestCoral),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("sos_send_alert_button"),
                ) {
                    Icon(Icons.Rounded.Sos, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (isBusy) "Sending SOS..." else "Broadcast SOS to Admin & Riders")
                }
            }
        }

        // 4. Nearby Online Riders Facility
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.DirectionsBike, contentDescription = "Nearby riders", tint = FreshEmerald)
                    Column {
                        Text(
                            text = "Nearby Online Riders (${nearbyRiders.size})",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        )
                        Text(
                            text = if (hasMyGps) "Sorted closest-first using live GPS" else "Showing online riders • enable GPS for distance sorting",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (nearbyRiders.isEmpty()) {
                    Surface(color = BrandCobaltSoft, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "No other riders are online right now. Use 108 Ambulance, 112 Emergency, or broadcast an SOS alert to Admin above.",
                            style = MaterialTheme.typography.bodySmall,
                            color = BrandCobalt,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                } else {
                    nearbyRiders.forEach { (rider, distMeters) ->
                        Surface(
                            color = FreshEmeraldSoft,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, FreshEmerald),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = rider.driverName.ifBlank { "Online Rider" },
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        )
                                        Text(
                                            text = buildString {
                                                if (rider.vehicleNumber.isNotBlank()) append("Vehicle: ${rider.vehicleNumber}")
                                                if (rider.phone.isNotBlank()) {
                                                    if (isNotEmpty()) append(" • ")
                                                    append(rider.phone)
                                                }
                                            }.ifBlank { "Online on duty" },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Surface(color = FreshEmerald, shape = RoundedCornerShape(8.dp)) {
                                        Text(
                                            text = distMeters?.let { LocationPresets.formatDistance(it) } ?: "ONLINE",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        )
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (rider.phone.isNotBlank()) {
                                        OutlinedButton(
                                            onClick = { openDialer(context, rider.phone) },
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.height(48.dp),
                                        ) {
                                            Icon(Icons.Rounded.Call, contentDescription = "Call rider", tint = FreshEmerald, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Call", color = FreshEmerald)
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                val loc = if (hasMyGps) "https://www.google.com/maps/search/?api=1&query=$myLat,$myLng" else "check GGI CART SOS panel"
                                                openSms(context, rider.phone, "GGI CART RIDER SOS: Need help! $sosMessage Location: $loc")
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.height(48.dp),
                                        ) {
                                            Icon(Icons.Rounded.Message, contentDescription = "SMS rider", tint = BrandCobalt, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("SMS", color = BrandCobalt)
                                        }
                                    }
                                    if (rider.hasLocation) {
                                        OutlinedButton(
                                            onClick = { openMapPin(context, rider.lat, rider.lng) },
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.height(48.dp),
                                        ) {
                                            Icon(Icons.Rounded.MyLocation, contentDescription = "View rider location", modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 5. Active SOS Alerts Feed
        if (sosAlerts.isNotEmpty()) {
            Text(
                text = "Live SOS Alerts (${sosAlerts.size})",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = HarvestCoral,
            )
            sosAlerts.forEach { alert ->
                if (isAdmin) {
                    AdminSosAlertCard(
                        alert = alert,
                        onUpdateStatus = { status, note -> onAdminUpdateSos(alert.id, status, note) },
                    )
                } else {
                    val status = alert.parsedStatus
                    val borderColor = when (status) {
                        SosStatus.OPEN -> HarvestCoral
                        SosStatus.ASSISTED -> WarmAmber
                        SosStatus.RESOLVED -> FreshEmerald
                    }
                    Surface(
                        color = if (status == SosStatus.OPEN) HarvestCoralSoft else MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, borderColor),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                                Text("${alert.alertNumber} • ${alert.driverName}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                Surface(color = borderColor, shape = RoundedCornerShape(8.dp)) {
                                    Text(status.label.uppercase(), style = MaterialTheme.typography.labelSmall, color = Color.White, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                                }
                            }
                            Text(alert.message, style = MaterialTheme.typography.bodySmall)
                            if (alert.adminNote.isNotBlank()) {
                                Text("Admin: ${alert.adminNote}", style = MaterialTheme.typography.labelMedium, color = FreshEmerald)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (alert.driverPhone.isNotBlank()) {
                                    OutlinedButton(onClick = { openDialer(context, alert.driverPhone) }, shape = RoundedCornerShape(10.dp), modifier = Modifier.height(48.dp)) {
                                        Icon(Icons.Rounded.Call, contentDescription = "Call driver", modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Call")
                                    }
                                }
                                if (alert.hasLocation) {
                                    OutlinedButton(onClick = { openMapPin(context, alert.lat, alert.lng) }, shape = RoundedCornerShape(10.dp), modifier = Modifier.height(48.dp)) {
                                        Icon(Icons.Rounded.MyLocation, contentDescription = "Open map", modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Map")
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

@Composable
private fun EmergencyDialTile(
    label: String,
    number: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.White),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier.height(58.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(icon, contentDescription = "$label $number", modifier = Modifier.size(20.dp))
            Column {
                Text(number, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold))
                Text(label, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}
