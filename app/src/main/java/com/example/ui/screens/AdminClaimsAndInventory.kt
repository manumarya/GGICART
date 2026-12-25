package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.Emergency
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.ReportProblem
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.ImageUtils
import com.example.data.Order
import com.example.data.Product
import com.example.data.ProductCategory
import com.example.data.SosAlert
import com.example.data.SosStatus
import com.example.ui.components.Base64PhotoView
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
fun AdminSosAlertCard(
    alert: SosAlert,
    onUpdateStatus: (SosStatus, String) -> Unit,
) {
    val context = LocalContext.current
    val status = alert.parsedStatus
    val bg = if (status == SosStatus.OPEN) HarvestCoralSoft else MaterialTheme.colorScheme.surface
    val borderColor = when (status) {
        SosStatus.OPEN -> HarvestCoral
        SosStatus.ASSISTED -> WarmAmber
        SosStatus.RESOLVED -> FreshEmerald
    }
    var adminNote by remember(alert.id, alert.adminNote) { mutableStateOf(alert.adminNote) }

    Surface(
        color = bg,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(if (status == SosStatus.OPEN) 2.dp else 1.dp, borderColor),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Emergency, contentDescription = "SOS Alert", tint = borderColor)
                    Column {
                        Text("${alert.alertNumber} • ${alert.driverName}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold))
                        Text(
                            "Vehicle: ${alert.vehicleNumber.ifBlank { "N/A" }} • ${alert.driverPhone.ifBlank { "No phone" }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Surface(color = borderColor, shape = RoundedCornerShape(8.dp)) {
                    Text(
                        text = status.label.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
            Text(alert.message, style = MaterialTheme.typography.bodyMedium)
            if (alert.hasLocation) {
                Text(
                    text = String.format(Locale.US, "GPS: %.5f, %.5f", alert.lat, alert.lng),
                    style = MaterialTheme.typography.labelSmall,
                    color = BrandCobalt,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (alert.driverPhone.isNotBlank()) {
                    OutlinedButton(
                        onClick = {
                            runCatching { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${alert.driverPhone}"))) }
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.height(48.dp),
                    ) {
                        Icon(Icons.Rounded.Phone, contentDescription = "Call rider", tint = HarvestCoral, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Call Rider", color = HarvestCoral)
                    }
                }
                OutlinedButton(
                    onClick = {
                        runCatching { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:108"))) }
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.height(48.dp),
                ) {
                    Text("Dial 108", color = BrandCobalt)
                }
            }
            if (status != SosStatus.RESOLVED) {
                OutlinedTextField(
                    value = adminNote,
                    onValueChange = { adminNote = it.take(300) },
                    label = { Text("Dispatch / Ambulance Note") },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onUpdateStatus(SosStatus.ASSISTED, adminNote.ifBlank { "Ambulance & nearby rider dispatched." }) },
                        colors = ButtonDefaults.buttonColors(containerColor = WarmAmber),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) { Text("Help Sent") }
                    Button(
                        onClick = { onUpdateStatus(SosStatus.RESOLVED, adminNote.ifBlank { "Rider safe & resolved." }) },
                        colors = ButtonDefaults.buttonColors(containerColor = FreshEmerald),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) { Text("Mark Resolved") }
                }
            }
        }
    }
}

@Composable
fun AdminOrderClaimCard(
    order: Order,
    isBusy: Boolean,
    onResolveClaim: (
        resolutionStatus: String,
        refundRs: Double,
        couponCode: String,
        couponRs: Double,
        driverFault: Boolean,
        driverChargeRs: Double,
        note: String,
    ) -> Unit,
) {
    var mode by remember(order.id) { mutableStateOf("REFUNDED") } // "REFUNDED" or "COUPON_ISSUED"
    var refundText by remember(order.id) { mutableStateOf(order.totalAmount.toInt().coerceAtLeast(1).toString()) }
    var couponCode by remember(order.id) { mutableStateOf("GGI${order.orderNumber.takeLast(3)}") }
    var couponRsText by remember(order.id) { mutableStateOf("50") }
    var driverFault by remember(order.id) { mutableStateOf(true) }
    var driverChargeText by remember(order.id) { mutableStateOf(order.totalAmount.toInt().coerceAtLeast(1).toString()) }
    var resolutionNote by remember(order.id) { mutableStateOf("") }

    val isOpen = order.issueStatus == "OPEN"
    val borderColor = if (isOpen) HarvestCoral else FreshEmerald

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(if (isOpen) 2.dp else 1.dp, borderColor),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.ReportProblem, contentDescription = null, tint = borderColor, modifier = Modifier.size(18.dp))
                        Text(
                            "${order.orderNumber} • ${order.issueType.ifBlank { "PROOF" }}",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        )
                    }
                    Text(
                        "${order.customerName} • Driver: ${order.deliveryPartnerName.ifBlank { "Unassigned" }}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Surface(
                    color = if (isOpen) HarvestCoralSoft else FreshEmeraldSoft,
                    shape = RoundedCornerShape(8.dp),
                ) {
                    Text(
                        text = order.issueStatus.ifBlank { "PHOTO ONLY" }.replace('_', ' '),
                        style = MaterialTheme.typography.labelSmall,
                        color = borderColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            if (order.issueItemName.isNotBlank()) {
                Text("Item: ${order.issueItemName}", style = MaterialTheme.typography.labelLarge)
            }
            if (order.issueNotes.isNotBlank()) {
                Text("Customer Note: ${order.issueNotes}", style = MaterialTheme.typography.bodySmall)
            }

            if (order.deliveryProofPhotoBase64.isNotBlank()) {
                Base64PhotoView(
                    photoBase64 = order.deliveryProofPhotoBase64,
                    contentDescription = "Customer uploaded received item photo",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                        .clip(RoundedCornerShape(12.dp)),
                )
            }

            if (order.refundAmount > 0.0 || (order.couponCode.isNotBlank() && order.couponAmount > 0.0)) {
                Surface(color = FreshEmeraldSoft, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = buildString {
                            if (order.refundAmount > 0.0) append("Refunded ₹${order.refundAmount.toInt()}")
                            if (order.couponCode.isNotBlank()) append("Coupon ${order.couponCode} (₹${order.couponAmount.toInt()})")
                            if (order.issueDriverFault) append(" • Driver Fault Logged")
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = FreshEmerald,
                        modifier = Modifier.padding(10.dp),
                    )
                }
            }

            if (isOpen) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = mode == "REFUNDED",
                        onClick = { mode = "REFUNDED" },
                        label = { Text("Manual Refund (₹)") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = FreshEmerald,
                            selectedLabelColor = Color.White,
                        ),
                    )
                    FilterChip(
                        selected = mode == "COUPON_ISSUED",
                        onClick = { mode = "COUPON_ISSUED" },
                        label = { Text("Offer Coupon (₹)") },
                        leadingIcon = { Icon(Icons.Rounded.ConfirmationNumber, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = BrandCobalt,
                            selectedLabelColor = Color.White,
                        ),
                    )
                }

                if (mode == "REFUNDED") {
                    OutlinedTextField(
                        value = refundText,
                        onValueChange = { refundText = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("Refund Amount (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = couponCode,
                            onValueChange = { couponCode = it.uppercase().take(20) },
                            label = { Text("Coupon Code") },
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = couponRsText,
                            onValueChange = { couponRsText = it.filter { c -> c.isDigit() || c == '.' } },
                            label = { Text("Value (₹)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                Surface(
                    color = WarmAmberSoft,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Driver Fault (2/day = Auto HOLD)", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                                Text("Adds product charge to driver's ID", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(checked = driverFault, onCheckedChange = { driverFault = it })
                        }
                        if (driverFault && order.deliveryPartnerId.isNotBlank()) {
                            OutlinedTextField(
                                value = driverChargeText,
                                onValueChange = { driverChargeText = it.filter { c -> c.isDigit() || c == '.' } },
                                label = { Text("Charge Driver Product Cost (₹)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = resolutionNote,
                    onValueChange = { resolutionNote = it.take(300) },
                    label = { Text("Note to Customer (optional)") },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { onResolveClaim("DISMISSED", 0.0, "", 0.0, false, 0.0, resolutionNote) },
                        enabled = !isBusy,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(0.7f).height(48.dp),
                    ) { Text("Dismiss") }
                    Button(
                        onClick = {
                            onResolveClaim(
                                mode,
                                refundText.toDoubleOrNull() ?: 0.0,
                                couponCode,
                                couponRsText.toDoubleOrNull() ?: 0.0,
                                driverFault,
                                driverChargeText.toDoubleOrNull() ?: 0.0,
                                resolutionNote,
                            )
                        },
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = if (mode == "REFUNDED") FreshEmerald else BrandCobalt),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1.3f)
                            .height(48.dp)
                            .testTag("admin_resolve_claim_${order.id}"),
                    ) {
                        Text(if (mode == "REFUNDED") "Refund ₹$refundText" else "Issue ₹$couponRsText Coupon")
                    }
                }
            }
        }
    }
}

@Composable
fun AdminSkuInventoryCard(
    products: List<Product>,
    isBusy: Boolean,
    onRestock: (productId: String, newStock: Long, sku: String?, photoBase64: String?) -> Unit,
    onAddInventoryProduct: (
        name: String,
        sku: String,
        category: ProductCategory,
        unit: String,
        price: Double,
        mrp: Double,
        stock: Long,
        photoBase64: String,
    ) -> Unit,
) {
    val context = LocalContext.current
    var skuInput by remember { mutableStateOf("") }
    var qtyText by remember { mutableStateOf("20") }
    var capturedPhoto by remember { mutableStateOf("") }
    var showAddNew by remember { mutableStateOf(false) }

    var newName by remember { mutableStateOf("") }
    var newCategory by remember { mutableStateOf(ProductCategory.GROCERY) }
    var newUnit by remember { mutableStateOf("1 pc") }
    var newPrice by remember { mutableStateOf("") }
    var newMrp by remember { mutableStateOf("") }

    val matchedProduct = remember(skuInput, products) {
        val q = skuInput.trim()
        if (q.isEmpty()) null
        else products.firstOrNull {
            it.sku.equals(q, ignoreCase = true) ||
                it.id.equals(q, ignoreCase = true) ||
                it.name.contains(q, ignoreCase = true)
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) {
            capturedPhoto = ImageUtils.bitmapToCompactBase64(bitmap)
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            ImageUtils.uriToCompactBase64(context, uri)?.let { capturedPhoto = it }
        }
    }

    Surface(
        color = BrandCobaltSoft.copy(alpha = 0.5f),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.5.dp, BrandCobalt),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.QrCodeScanner, contentDescription = null, tint = BrandCobalt)
                Column(modifier = Modifier.weight(1f)) {
                    Text("Scan SKU / Product ID → Store Inventory", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold), color = BrandCobalt)
                    Text("Find by SKU to restock or add a new item with photo", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = skuInput,
                    onValueChange = { skuInput = it.uppercase().take(40) },
                    label = { Text("Scan / Enter SKU or Product ID") },
                    placeholder = { Text("e.g., SKU-MILK-1L") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("admin_sku_input"),
                )
                OutlinedTextField(
                    value = qtyText,
                    onValueChange = { qtyText = it.filter { c -> c.isDigit() }.take(5) },
                    label = { Text("Qty") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.width(78.dp),
                )
            }

            if (capturedPhoto.isNotBlank()) {
                Base64PhotoView(
                    photoBase64 = capturedPhoto,
                    contentDescription = "Product photo ready",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp)
                        .clip(RoundedCornerShape(12.dp)),
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = { runCatching { cameraLauncher.launch(null) } },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f).height(48.dp),
                ) {
                    Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Camera Photo")
                }
                OutlinedButton(
                    onClick = {
                        galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f).height(48.dp),
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Gallery")
                }
            }

            if (matchedProduct != null) {
                Surface(
                    color = FreshEmeraldSoft,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, FreshEmerald),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            ProductPhotoView(
                                imageKey = matchedProduct.imageKey,
                                photoBase64 = matchedProduct.photoBase64,
                                contentDescription = matchedProduct.name,
                                modifier = Modifier.size(44.dp).clip(RoundedCornerShape(8.dp)),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Matched: ${matchedProduct.name}", style = MaterialTheme.typography.labelLarge, color = FreshEmerald)
                                Text("Current Stock: ${matchedProduct.stock} • SKU: ${matchedProduct.sku.ifBlank { "None" }}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        val addQty = qtyText.toLongOrNull() ?: 10L
                        Button(
                            onClick = {
                                onRestock(
                                    matchedProduct.id,
                                    matchedProduct.stock + addQty,
                                    skuInput.ifBlank { null },
                                    capturedPhoto.ifBlank { null },
                                )
                                capturedPhoto = ""
                                skuInput = ""
                            },
                            enabled = !isBusy && addQty > 0,
                            colors = ButtonDefaults.buttonColors(containerColor = FreshEmerald),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                        ) {
                            Text("Add +$addQty Stock${if (capturedPhoto.isNotBlank()) " & Save Photo" else ""}")
                        }
                    }
                }
            } else {
                OutlinedButton(
                    onClick = { showAddNew = !showAddNew },
                    border = BorderStroke(1.dp, BrandCobalt),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (showAddNew) "Hide New Product Form" else "Add New Product with SKU & Photo")
                }
            }

            if (showAddNew && matchedProduct == null) {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text("Product Name") },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    ProductCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = newCategory == cat,
                            onClick = { newCategory = cat },
                            label = { Text(cat.shortLabel) },
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newPrice,
                        onValueChange = { newPrice = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("Price (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = newMrp,
                        onValueChange = { newMrp = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("MRP (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = newUnit,
                        onValueChange = { newUnit = it },
                        label = { Text("Unit") },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f),
                    )
                }
                Button(
                    onClick = {
                        val p = newPrice.toDoubleOrNull() ?: 0.0
                        val m = newMrp.toDoubleOrNull() ?: p
                        val st = qtyText.toLongOrNull() ?: 10L
                        val finalSku = skuInput.ifBlank { "SKU-${(1000..9999).random()}" }
                        onAddInventoryProduct(newName, finalSku, newCategory, newUnit, p, m, st, capturedPhoto)
                        newName = ""
                        newPrice = ""
                        newMrp = ""
                        skuInput = ""
                        capturedPhoto = ""
                        showAddNew = false
                    },
                    enabled = !isBusy && newName.isNotBlank() && (newPrice.toDoubleOrNull() ?: 0.0) > 0,
                    colors = ButtonDefaults.buttonColors(containerColor = BrandCobalt),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                ) {
                    Text("Save Product to Store Stock")
                }
            }
        }
    }
}
