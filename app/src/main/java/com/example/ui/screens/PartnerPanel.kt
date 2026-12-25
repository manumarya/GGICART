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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import com.example.data.Order
import com.example.data.OrderStatus
import com.example.data.Product
import com.example.data.ProductCategory
import com.example.data.StoreConfig
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.components.EmptyStateBlock
import com.example.ui.components.MetricStatCard
import com.example.ui.components.OrderStatusChip
import com.example.ui.components.PriceDisplay
import com.example.ui.components.ProductPhotoView
import com.example.ui.theme.BrandCobalt
import com.example.ui.theme.BrandCobaltSoft
import com.example.ui.theme.ExpressYellow
import com.example.ui.theme.FreshEmerald
import com.example.ui.theme.HarvestCoral
import com.example.ui.theme.HarvestCoralSoft
import com.example.ui.theme.OnExpressYellow
import com.example.ui.theme.WarmAmber

@Composable
fun PartnerPanel(
    currentUserId: String,
    profile: UserProfile?,
    storeConfig: StoreConfig,
    productsState: UiState<List<Product>>,
    partnerOrdersState: UiState<List<Order>>,
    isAdmin: Boolean,
    isBusy: Boolean,
    onSeedCatalog: () -> Unit,
    onAddProduct: (name: String, category: ProductCategory, desc: String, unit: String, price: Double, mrp: Double, stock: Long, imageKey: String, featured: Boolean, onDone: () -> Unit) -> Unit,
    onUpdateProduct: (productId: String, name: String, price: Double, mrp: Double, stock: Long, active: Boolean, unit: String, onDone: () -> Unit) -> Unit,
    onToggleActive: (String, Boolean) -> Unit,
    onDeleteProduct: (String) -> Unit,
) {
    var activeTab by remember { mutableIntStateOf(0) } // 0 = Listings, 1 = Orders
    var showAddSheet by remember { mutableStateOf(false) }
    var editingProduct by remember { mutableStateOf<Product?>(null) }

    val isSellerActive = isAdmin || (profile?.sellerActive != false)

    val allProducts = (productsState as? UiState.Success)?.data.orEmpty()
    val myProducts = remember(allProducts, currentUserId, isAdmin) {
        if (isAdmin) allProducts else allProducts.filter { it.vendorId == currentUserId }
    }
    val partnerOrders = (partnerOrdersState as? UiState.Success)?.data.orEmpty()
    val pendingCount = partnerOrders.count { it.parsedStatus == OrderStatus.PLACED || it.parsedStatus == OrderStatus.PICKING }
    val lowStockCount = myProducts.count { it.stock <= 10 }
    val salesRevenue = partnerOrders.filter { it.parsedStatus != OrderStatus.CANCELLED }.sumOf { it.subtotal }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (!isSellerActive) {
            item {
                Surface(
                    color = HarvestCoralSoft,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.5.dp, HarvestCoral),
                    modifier = Modifier.fillMaxWidth().testTag("seller_inactive_banner"),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.WarningAmber, contentDescription = "Seller Inactive", tint = HarvestCoral, modifier = Modifier.size(22.dp))
                        Text(
                            text = "Your seller account is set INACTIVE by Store Admin. Listing new products and toggling items are paused.",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }

        // Partner Header Banner
        item {
            Surface(
                color = if (!isSellerActive) HarvestCoral else BrandCobalt,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = if (!isSellerActive) "SELLER INACTIVE BY ADMIN" else "PARTNER LISTING HUB",
                            style = MaterialTheme.typography.labelSmall,
                            color = ExpressYellow,
                        )
                        Text(
                            text = profile?.storeName?.ifBlank { "My Fresh Store" } ?: "My Fresh Store",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "List items directly to GGI CART Customer App",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.85f),
                        )
                    }
                    Button(
                        onClick = { showAddSheet = true },
                        enabled = isSellerActive,
                        colors = ButtonDefaults.buttonColors(containerColor = ExpressYellow, contentColor = OnExpressYellow),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("partner_add_product_button"),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("List Item", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        // KPI Row
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricStatCard("Listings", "${myProducts.size}", "${myProducts.count { it.active }} live", Icons.Rounded.Inventory2, BrandCobalt, Modifier.weight(1f))
                MetricStatCard("Orders", "$pendingCount", "need packing", Icons.Rounded.ReceiptLong, WarmAmber, Modifier.weight(1f))
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricStatCard("Low Stock", "$lowStockCount", "≤ 10 units", Icons.Rounded.WarningAmber, HarvestCoral, Modifier.weight(1f))
                MetricStatCard("Sales", "₹${salesRevenue.toInt()}", "gross volume", Icons.Rounded.TrendingUp, FreshEmerald, Modifier.weight(1f))
            }
        }

        // Sub-tabs
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                FilterChip(
                    selected = activeTab == 0,
                    onClick = { activeTab = 0 },
                    label = { Text("My Listings (${myProducts.size})") },
                    leadingIcon = { Icon(Icons.Rounded.Storefront, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = BrandCobalt,
                        selectedLabelColor = Color.White,
                        selectedLeadingIconColor = ExpressYellow,
                    ),
                )
                FilterChip(
                    selected = activeTab == 1,
                    onClick = { activeTab = 1 },
                    label = { Text("Incoming Orders ($pendingCount)") },
                    leadingIcon = { Icon(Icons.Rounded.LocalShipping, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = FreshEmerald,
                        selectedLabelColor = Color.White,
                        selectedLeadingIconColor = Color.White,
                    ),
                )
            }
        }

        if (activeTab == 0) {
            if (myProducts.isEmpty()) {
                item {
                    EmptyStateBlock(
                        icon = Icons.Rounded.Storefront,
                        title = "Start Listing Your Products",
                        message = "Add vegetables, milk, fruits, or grocery packs, or load the ready 16-item fresh catalog.",
                        action = {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Button(
                                    onClick = { showAddSheet = true },
                                    enabled = isSellerActive,
                                    colors = ButtonDefaults.buttonColors(containerColor = BrandCobalt),
                                    shape = RoundedCornerShape(12.dp),
                                ) { Text("Add First Product") }
                                OutlinedButton(
                                    onClick = onSeedCatalog,
                                    enabled = !isBusy && isSellerActive,
                                    shape = RoundedCornerShape(12.dp),
                                ) {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Seed 16 Fresh Items")
                                }
                            }
                        },
                    )
                }
            } else {
                items(myProducts, key = { it.id }) { product ->
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            ProductPhotoView(
                                imageKey = product.imageKey,
                                photoBase64 = product.photoBase64,
                                contentDescription = product.name,
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(12.dp)),
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(product.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (product.sku.isNotBlank()) {
                                    Text("SKU: ${product.sku}", style = MaterialTheme.typography.labelSmall, color = BrandCobalt)
                                }
                                Text("${product.parsedCategory.shortLabel} • ${product.unit} • Stock: ${product.stock}", style = MaterialTheme.typography.bodySmall, color = if (product.stock <= 10) HarvestCoral else MaterialTheme.colorScheme.onSurfaceVariant)
                                PriceDisplay(price = product.price, mrp = product.mrp)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Switch(
                                    checked = product.active,
                                    enabled = isSellerActive,
                                    onCheckedChange = { onToggleActive(product.id, it) },
                                )
                                Row {
                                    IconButton(onClick = { editingProduct = product }, enabled = isSellerActive) {
                                        Icon(Icons.Rounded.Edit, contentDescription = "Edit product", tint = if (isSellerActive) BrandCobalt else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = { onDeleteProduct(product.id) }, enabled = isSellerActive) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete product", tint = if (isSellerActive) HarvestCoral else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            if (partnerOrders.isEmpty()) {
                item {
                    EmptyStateBlock(
                        icon = Icons.Rounded.ReceiptLong,
                        title = "No Partner Orders Yet",
                        message = "When a customer orders your listed items, they appear here in real time for packing & rider handoff.",
                    )
                }
            } else {
                items(partnerOrders, key = { it.id }) { order ->
                    val status = order.parsedStatus
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column {
                                    Text("${order.orderNumber} • ₹${order.subtotal.toInt()}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                                    Text("${order.customerName} • ${order.areaName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                OrderStatusChip(status = status)
                            }
                            order.itemSummaries.forEach { Text(it, style = MaterialTheme.typography.bodySmall) }

                            Surface(
                                color = BrandCobaltSoft,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = buildString {
                                        append("Stage: ${status.label}")
                                        if (order.pickerName.isNotBlank()) append(" • Picker: ${order.pickerName}")
                                        if (order.deliveryPartnerName.isNotBlank()) append(" • Driver: ${order.deliveryPartnerName}")
                                        if (status == OrderStatus.PLACED) append(" (auto-sent to Online Picker)")
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = BrandCobalt,
                                    modifier = Modifier.padding(10.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddSheet || editingProduct != null) {
        ProductEditorBottomSheet(
            existing = editingProduct,
            isAdmin = isAdmin,
            isBusy = isBusy,
            onDismiss = {
                showAddSheet = false
                editingProduct = null
            },
            onSave = { name, cat, desc, unit, price, mrp, stock, imageKey, featured ->
                val target = editingProduct
                if (target == null) {
                    onAddProduct(name, cat, desc, unit, price, mrp, stock, imageKey, featured) {
                        showAddSheet = false
                    }
                } else {
                    onUpdateProduct(target.id, name, price, mrp, stock, target.active, unit) {
                        editingProduct = null
                    }
                }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProductEditorBottomSheet(
    existing: Product?,
    isAdmin: Boolean,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, ProductCategory, String, String, Double, Double, Long, String, Boolean) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember { mutableStateOf(existing?.name.orEmpty()) }
    var category by remember { mutableStateOf(existing?.parsedCategory ?: ProductCategory.VEGETABLES) }
    var description by remember { mutableStateOf(existing?.description.orEmpty()) }
    var unit by remember { mutableStateOf(existing?.unit ?: "500 g") }
    var priceText by remember { mutableStateOf(existing?.price?.toInt()?.toString().orEmpty()) }
    var mrpText by remember { mutableStateOf(existing?.mrp?.toInt()?.toString().orEmpty()) }
    var stockText by remember { mutableStateOf(existing?.stock?.toString() ?: "40") }
    var featured by remember { mutableStateOf(existing?.featured ?: false) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = MaterialTheme.colorScheme.surface) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Text(if (existing == null) "List New Product" else "Edit Product", style = MaterialTheme.typography.headlineSmall)
                IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, contentDescription = "Close editor") }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Product Name") },
                placeholder = { Text("e.g., Fresh Farm Tomatoes") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("partner_product_name_input"),
            )

            if (existing == null) {
                Text("Category", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ProductCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.shortLabel) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = BrandCobaltSoft,
                                selectedLabelColor = BrandCobalt,
                            ),
                        )
                    }
                }
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("Price (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = mrpText,
                    onValueChange = { mrpText = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("MRP (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f),
                )
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = unit,
                    onValueChange = { unit = it },
                    label = { Text("Pack Size") },
                    placeholder = { Text("500 g / 1 L") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = stockText,
                    onValueChange = { stockText = it.filter { c -> c.isDigit() } },
                    label = { Text("Stock Qty") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f),
                )
            }

            if (existing == null) {
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Short Freshness Details") },
                    maxLines = 2,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            if (isAdmin && existing == null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Mark as Recommended Pick", style = MaterialTheme.typography.titleSmall)
                    Switch(checked = featured, onCheckedChange = { featured = it })
                }
            }

            Button(
                onClick = {
                    val price = priceText.toDoubleOrNull() ?: 0.0
                    val mrp = mrpText.toDoubleOrNull() ?: price
                    val stock = stockText.toLongOrNull() ?: 10L
                    onSave(name, category, description, unit, price, mrp, stock, category.imageKey, featured)
                },
                enabled = !isBusy && name.isNotBlank() && (priceText.toDoubleOrNull() ?: 0.0) > 0,
                colors = ButtonDefaults.buttonColors(containerColor = BrandCobalt),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("partner_save_product_button"),
            ) {
                Text(if (isBusy) "Saving..." else if (existing == null) "Publish Live Listing" else "Save Changes")
            }
        }
    }
}
