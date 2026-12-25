package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.LocationPresets
import com.example.data.SavedAddress
import com.example.data.UserProfile
import com.example.ui.components.InteractivePinMap
import com.example.ui.theme.BrandCobalt
import com.example.ui.theme.BrandCobaltSoft
import com.example.ui.theme.FreshEmerald
import com.example.ui.theme.FreshEmeraldSoft
import com.example.ui.theme.HarvestCoral

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddressPinBottomSheet(
    profile: UserProfile?,
    savedAddresses: List<SavedAddress>,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSaveAddress: (label: String, line: String, area: String, landmark: String, pinX: Float, pinY: Float) -> Unit,
    onDeleteAddress: (String) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var pinX by remember { mutableFloatStateOf((profile?.pinX ?: 0.52).toFloat().coerceIn(0.06f, 0.94f)) }
    var pinY by remember { mutableFloatStateOf((profile?.pinY ?: 0.44).toFloat().coerceIn(0.08f, 0.92f)) }
    var areaQuery by remember { mutableStateOf("") }
    var selectedArea by remember { mutableStateOf(profile?.areaName?.ifBlank { "Indiranagar" } ?: "Indiranagar") }
    var addressLine by remember { mutableStateOf(profile?.addressLine.orEmpty()) }
    var landmark by remember { mutableStateOf(profile?.landmark.orEmpty()) }
    var label by remember { mutableStateOf(profile?.addressLabel?.ifBlank { "Home" } ?: "Home") }

    val matchingSuggestions = remember(areaQuery) {
        if (areaQuery.isBlank()) LocationPresets.suggestions
        else LocationPresets.suggestions.filter {
            it.name.contains(areaQuery, ignoreCase = true) ||
                it.addressHint.contains(areaQuery, ignoreCase = true)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text("Pin Delivery Address", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        "Drag or tap the map pin for exact 5-minute doorstep delivery",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close address picker")
                }
            }

            // Area suggestion search
            OutlinedTextField(
                value = areaQuery,
                onValueChange = { areaQuery = it },
                placeholder = { Text("Search area or street suggestion...") },
                leadingIcon = { Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = BrandCobalt) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("address_search_input"),
            )

            // Quick suggestion chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                matchingSuggestions.forEach { preset ->
                    val isSelected = selectedArea.equals(preset.name, ignoreCase = true)
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            selectedArea = preset.name
                            pinX = preset.pinX
                            pinY = preset.pinY
                            if (addressLine.isBlank()) {
                                addressLine = preset.addressHint
                            }
                        },
                        label = { Text("${preset.name} • ${preset.etaMinutes}m") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = BrandCobaltSoft,
                            selectedLabelColor = BrandCobalt,
                        ),
                    )
                }
            }

            // Drag & Drop Pin Map
            InteractivePinMap(
                pinX = pinX,
                pinY = pinY,
                onPinMoved = { nx, ny ->
                    pinX = nx
                    pinY = ny
                    selectedArea = LocationPresets.nearestArea(nx, ny).name
                },
            )

            // Address Label Picker
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Home" to Icons.Rounded.Home, "Work" to Icons.Rounded.Work, "Other" to Icons.Rounded.Place)
                    .forEach { (option, icon) ->
                        FilterChip(
                            selected = label == option,
                            onClick = { label = option },
                            label = { Text(option) },
                            leadingIcon = {
                                Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = FreshEmeraldSoft,
                                selectedLabelColor = FreshEmerald,
                            ),
                        )
                    }
            }

            OutlinedTextField(
                value = addressLine,
                onValueChange = { addressLine = it },
                label = { Text("House / Flat / Street Address") },
                placeholder = { Text("e.g., Flat 4B, Green Park Residency") },
                singleLine = false,
                maxLines = 2,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("address_line_input"),
            )

            OutlinedTextField(
                value = landmark,
                onValueChange = { landmark = it },
                label = { Text("Nearby Landmark (Optional)") },
                placeholder = { Text("e.g., Near Metro Gate 2") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            Button(
                onClick = {
                    val effectiveLine = addressLine.ifBlank {
                        LocationPresets.nearestArea(pinX, pinY).addressHint
                    }
                    onSaveAddress(label, effectiveLine, selectedArea, landmark, pinX, pinY)
                },
                enabled = !isBusy,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = BrandCobalt),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_pin_address_button"),
            ) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (isBusy) "Saving Pin..." else "Confirm Pin & Save Address",
                    style = MaterialTheme.typography.labelLarge,
                )
            }

            if (savedAddresses.isNotEmpty()) {
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                Text("Saved Locations", style = MaterialTheme.typography.titleSmall)
                savedAddresses.forEach { saved ->
                    Surface(
                        color = MaterialTheme.colorScheme.background,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        onClick = {
                            label = saved.label
                            addressLine = saved.addressLine
                            selectedArea = saved.areaName
                            landmark = saved.landmark
                            pinX = saved.pinX.toFloat()
                            pinY = saved.pinY.toFloat()
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = BrandCobalt)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "${saved.label} • ${saved.areaName}",
                                    style = MaterialTheme.typography.titleSmall,
                                )
                                Text(
                                    saved.addressLine,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconButton(onClick = { onDeleteAddress(saved.id) }) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete saved address",
                                    tint = HarvestCoral,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileBottomSheet(
    profile: UserProfile?,
    isAdmin: Boolean,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSaveProfile: (name: String, phone: String, storeName: String) -> Unit,
    onSignOut: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember { mutableStateOf(profile?.name.orEmpty()) }
    var phone by remember { mutableStateOf(profile?.phone.orEmpty()) }
    var storeName by remember { mutableStateOf(profile?.storeName.orEmpty()) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Account & Partner Profile", style = MaterialTheme.typography.headlineSmall)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close profile")
                }
            }

            // Verification status summary
            Surface(
                color = FreshEmeraldSoft,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(Icons.Rounded.Verified, contentDescription = null, tint = FreshEmerald)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isAdmin) "Verified Admin Account" else "Google Verified Member",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = FreshEmerald,
                        )
                        Text(
                            text = profile?.email.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Surface(
                        color = if (profile?.active != false) FreshEmerald else HarvestCoral,
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Text(
                            text = if (profile?.active != false) "ACTIVE" else "PAUSED",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Full Name") },
                leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_name_input"),
            )

            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it.filter { ch -> ch.isDigit() || ch == '+' }.take(15) },
                label = { Text("Mobile Number") },
                placeholder = { Text("10-digit contact number for delivery") },
                leadingIcon = { Icon(Icons.Rounded.Phone, contentDescription = null) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_phone_input"),
            )

            OutlinedTextField(
                value = storeName,
                onValueChange = { storeName = it },
                label = { Text("Partner Store Name") },
                placeholder = { Text("Displayed on your product listings") },
                leadingIcon = { Icon(Icons.Rounded.Storefront, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            Button(
                onClick = { onSaveProfile(name, phone, storeName) },
                enabled = !isBusy && name.isNotBlank(),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = BrandCobalt),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_profile_button"),
            ) {
                Text(if (isBusy) "Saving..." else "Save Profile Details", style = MaterialTheme.typography.labelLarge)
            }

            HorizontalDivider()

            TextButton(
                onClick = onSignOut,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("sign_out_button"),
            ) {
                Text("Sign Out", color = HarvestCoral, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
