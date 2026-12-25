package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Message
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CartEntry
import com.example.data.ImageUtils
import com.example.data.Order
import com.example.data.OrderStatus
import com.example.data.PaymentMethod
import com.example.data.Product
import com.example.data.ProductCategory
import com.example.data.StoreConfig
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.components.Base64PhotoView
import com.example.ui.components.EmptyStateBlock
import com.example.ui.components.ExpressMinutesPill
import com.example.ui.components.GgiImage
import com.example.ui.components.LiveDeliveryTrackingMap
import com.example.ui.components.OrderProgressTimeline
import com.example.ui.components.OrderStatusChip
import com.example.ui.components.PriceDisplay
import com.example.ui.components.ProductPhotoView
import com.example.ui.components.resolveProductDrawable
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
fun CustomerPanel(
    profile: UserProfile?,
    storeConfig: StoreConfig,
    productsState: UiState<List<Product>>,
    customerOrdersState: UiState<List<Order>>,
    searchQuery: String,
    selectedCategory: ProductCategory?,
    cartQuantities: Map<String, Int>,
    cartEntries: List<CartEntry>,
    isBusy: Boolean,
    onSearchChange: (String) -> Unit,
    onSelectCategory: (ProductCategory?) -> Unit,
    onIncrement: (Product) -> Unit,
    onDecrement: (String) -> Unit,
    onOpenAddressPicker: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenSupport: () -> Unit,
    onSeedCatalog: () -> Unit,
    onPlaceOrder: (PaymentMethod, () -> Unit) -> Unit,
    onCancelOrder: (String) -> Unit,
    onSubmitOrderProofAndIssue: (orderId: String, photoBase64: String, issueType: String, itemName: String, notes: String) -> Unit,
) {
    var activeTab by remember { mutableIntStateOf(0) } // 0 = Shop, 1 = Orders
    var showCheckout by remember { mutableStateOf(false) }

    val cartItemCount = cartEntries.sumOf { it.quantity }
    val cartSubtotal = cartEntries.sumOf { it.product.price * it.quantity }
    val deliveryFee = if (cartSubtotal >= storeConfig.freeDeliveryAbove || cartSubtotal == 0.0) 0.0 else storeConfig.deliveryFee

    val allProducts = (productsState as? UiState.Success)?.data.orEmpty().filter { it.active }
    val filteredProducts = remember(allProducts, searchQuery, selectedCategory) {
        allProducts.filter { p ->
            val matchesCat = selectedCategory == null || p.parsedCategory == selectedCategory
            val matchesQuery = searchQuery.isBlank() ||
                p.name.contains(searchQuery, ignoreCase = true) ||
                p.category.contains(searchQuery, ignoreCase = true) ||
                p.vendorName.contains(searchQuery, ignoreCase = true)
            matchesCat && matchesQuery
        }
    }
    val featuredProducts = remember(allProducts) { allProducts.filter { it.featured } }
    val orders = (customerOrdersState as? UiState.Success)?.data.orEmpty()
    val liveOrdersCount = orders.count { it.parsedStatus != OrderStatus.DELIVERED && it.parsedStatus != OrderStatus.CANCELLED }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = if (cartItemCount > 0 && activeTab == 0) 96.dp else 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Sticky-feel Flipkart Minutes blue top header
            item {
                Surface(
                    color = BrandCobalt,
                    shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp),
                    shadowElevation = 4.dp,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onOpenAddressPicker() }
                                    .testTag("address_header_button"),
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    ExpressMinutesPill(minutes = storeConfig.deliveryMinutes.toInt())
                                    Text(
                                        text = if (storeConfig.storeOpen) "Express Hub Open" else "Store Paused",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White.copy(alpha = 0.9f),
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.LocationOn,
                                        contentDescription = null,
                                        tint = ExpressYellow,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "${profile?.addressLabel ?: "Home"} • ${profile?.areaName?.ifBlank { "Set Pin" } ?: "Set Pin"}",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = "Change delivery address",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }

                            IconButton(
                                onClick = onOpenProfile,
                                modifier = Modifier.testTag("open_profile_button"),
                            ) {
                                Surface(
                                    color = Color.White.copy(alpha = 0.18f),
                                    shape = CircleShape,
                                    modifier = Modifier.size(38.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.Person,
                                            contentDescription = "Open profile",
                                            tint = Color.White,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                            }
                        }

                        // Rounded Search Bar
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = {
                                activeTab = 0
                                onSearchChange(it)
                            },
                            placeholder = {
                                Text(
                                    "Search tomatoes, milk, fruits, atta...",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                            leadingIcon = {
                                Icon(Icons.Rounded.Search, contentDescription = null, tint = BrandCobalt)
                            },
                            trailingIcon = {
                                if (searchQuery.isNotBlank()) {
                                    IconButton(onClick = { onSearchChange("") }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = Color.White,
                                unfocusedContainerColor = Color.White,
                                focusedBorderColor = ExpressYellow,
                                unfocusedBorderColor = Color.Transparent,
                                focusedTextColor = Color(0xFF0F172A),
                                unfocusedTextColor = Color(0xFF0F172A),
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("product_search_input"),
                        )
                    }
                }
            }

            // Blocked / Deactivated account warning + Refund Wallet balance
            if (profile != null && !profile.canCustomerOrder) {
                item {
                    Surface(
                        color = HarvestCoralSoft,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, HarvestCoral),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                    ) {
                        Text(
                            text = if (profile.customerBlocked) {
                                "Your account has been blocked by Admin. New orders are disabled — contact Help Support if needed."
                            } else {
                                "Your account has been deactivated by Admin. Ordering is temporarily disabled."
                            },
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = HarvestCoral,
                            modifier = Modifier.padding(14.dp),
                        )
                    }
                }
            }
            if (profile != null && profile.walletRefundBalance > 0.0) {
                item {
                    Surface(
                        color = FreshEmeraldSoft,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, FreshEmerald),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = FreshEmerald, modifier = Modifier.size(18.dp))
                            Text(
                                text = "Refund Wallet Credit: ₹${profile.walletRefundBalance.toInt()} (added by Admin)",
                                style = MaterialTheme.typography.labelLarge,
                                color = FreshEmerald,
                            )
                        }
                    }
                }
            }

            // Shop vs My Orders switch row
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    FilterChip(
                        selected = activeTab == 0,
                        onClick = { activeTab = 0 },
                        label = { Text("Fresh Store") },
                        leadingIcon = {
                            Icon(Icons.Rounded.ShoppingBag, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = BrandCobalt,
                            selectedLabelColor = Color.White,
                            selectedLeadingIconColor = ExpressYellow,
                        ),
                        modifier = Modifier.testTag("customer_tab_shop"),
                    )
                    FilterChip(
                        selected = activeTab == 1,
                        onClick = { activeTab = 1 },
                        label = {
                            Text(if (liveOrdersCount > 0) "My Orders ($liveOrdersCount live)" else "My Orders")
                        },
                        leadingIcon = {
                            Icon(Icons.Rounded.ReceiptLong, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = FreshEmerald,
                            selectedLabelColor = Color.White,
                            selectedLeadingIconColor = Color.White,
                        ),
                        modifier = Modifier.testTag("customer_tab_orders"),
                    )
                }
            }

            if (activeTab == 0) {
                // Hero Express Banner
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .height(148.dp)
                            .clip(RoundedCornerShape(20.dp)),
                    ) {
                        GgiImage(
                            drawableRes = R.drawable.img_hero_delivery_1798125260813,
                            contentDescription = "GGI CART express grocery banner",
                            modifier = Modifier.fillMaxSize(),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            BrandCobaltDark.copy(alpha = 0.90f),
                                            BrandCobaltDark.copy(alpha = 0.42f),
                                            Color.Transparent,
                                        )
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .padding(18.dp)
                                .fillMaxWidth(0.65f),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Surface(color = ExpressYellow, shape = RoundedCornerShape(6.dp)) {
                                Text(
                                    text = "FREE DELIVERY ₹${storeConfig.freeDeliveryAbove.toInt()}+",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = OnExpressYellow,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                )
                            }
                            Text(
                                text = storeConfig.promoTitle,
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = Color.White,
                                maxLines = 2,
                            )
                            Text(
                                text = storeConfig.promoSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.88f),
                                maxLines = 2,
                            )
                        }
                    }
                }

                // Visual Category Strip
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Shop by Fresh Category",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            item {
                                VisualCategoryTile(
                                    label = "All",
                                    drawableRes = R.drawable.img_hero_delivery_1798125260813,
                                    selected = selectedCategory == null,
                                    onClick = { onSelectCategory(null) },
                                )
                            }
                            items(ProductCategory.entries) { category ->
                                VisualCategoryTile(
                                    label = category.shortLabel,
                                    drawableRes = resolveProductDrawable(category.imageKey),
                                    selected = selectedCategory == category,
                                    onClick = {
                                        onSelectCategory(if (selectedCategory == category) null else category)
                                    },
                                )
                            }
                        }
                    }
                }

                // Featured / Recommended Row (controlled by Admin)
                if (featuredProducts.isNotEmpty() && searchQuery.isBlank() && selectedCategory == null) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = FreshEmerald,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = "Admin Recommended Picks",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                )
                            }
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                items(featuredProducts, key = { "feat_${it.id}" }) { product ->
                                    ProductCard(
                                        product = product,
                                        quantity = cartQuantities[product.id] ?: 0,
                                        onIncrement = { onIncrement(product) },
                                        onDecrement = { onDecrement(product.id) },
                                        modifier = Modifier.width(166.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                // Catalog Grid / States
                when (productsState) {
                    is UiState.Loading -> {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(40.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                CircularProgressIndicator(color = BrandCobalt)
                            }
                        }
                    }

                    is UiState.Error -> {
                        item {
                            EmptyStateBlock(
                                icon = Icons.Rounded.ShoppingCart,
                                title = "Sync Issue",
                                message = productsState.message,
                                modifier = Modifier.padding(horizontal = 16.dp),
                            )
                        }
                    }

                    is UiState.Success -> {
                        if (allProducts.isEmpty()) {
                            item {
                                EmptyStateBlock(
                                    icon = Icons.Rounded.ShoppingBag,
                                    title = "Store Catalog Is Empty",
                                    message = "Load fresh vegetables, fruits, milk, and daily staples into GGI CART to start ordering live.",
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    action = {
                                        Button(
                                            onClick = onSeedCatalog,
                                            enabled = !isBusy,
                                            colors = ButtonDefaults.buttonColors(containerColor = BrandCobalt),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.testTag("seed_catalog_button"),
                                        ) {
                                            Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(if (isBusy) "Loading..." else "Load 16 Fresh Products")
                                        }
                                    },
                                )
                            }
                        } else if (filteredProducts.isEmpty()) {
                            item {
                                EmptyStateBlock(
                                    icon = Icons.Rounded.Search,
                                    title = "No matching items",
                                    message = "Try clearing your search or choosing another fresh category.",
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    action = {
                                        OutlinedButton(onClick = {
                                            onSearchChange("")
                                            onSelectCategory(null)
                                        }) {
                                            Text("Reset Filters")
                                        }
                                    },
                                )
                            }
                        } else {
                            item {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = selectedCategory?.label ?: "All Fresh Essentials",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    )
                                    Text(
                                        text = "${filteredProducts.size} items",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }

                            val rows = filteredProducts.chunked(2)
                            items(rows) { pair ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    ProductCard(
                                        product = pair[0],
                                        quantity = cartQuantities[pair[0].id] ?: 0,
                                        onIncrement = { onIncrement(pair[0]) },
                                        onDecrement = { onDecrement(pair[0].id) },
                                        modifier = Modifier.weight(1f),
                                    )
                                    if (pair.size > 1) {
                                        ProductCard(
                                            product = pair[1],
                                            quantity = cartQuantities[pair[1].id] ?: 0,
                                            onIncrement = { onIncrement(pair[1]) },
                                            onDecrement = { onDecrement(pair[1].id) },
                                            modifier = Modifier.weight(1f),
                                        )
                                    } else {
                                        Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // MY ORDERS LIVE TRACKING
                when (customerOrdersState) {
                    is UiState.Loading -> {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(40.dp),
                                contentAlignment = Alignment.Center,
                            ) { CircularProgressIndicator(color = BrandCobalt) }
                        }
                    }

                    is UiState.Error -> {
                        item {
                            EmptyStateBlock(
                                icon = Icons.Rounded.ReceiptLong,
                                title = "Unable to load orders",
                                message = customerOrdersState.message,
                                modifier = Modifier.padding(horizontal = 16.dp),
                            )
                        }
                    }

                    is UiState.Success -> {
                        if (orders.isEmpty()) {
                            item {
                                EmptyStateBlock(
                                    icon = Icons.Rounded.ReceiptLong,
                                    title = "No Orders Yet",
                                    message = "Place your first 5-minute grocery order and track Partner packing & Delivery live here.",
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    action = {
                                        Button(
                                            onClick = { activeTab = 0 },
                                            colors = ButtonDefaults.buttonColors(containerColor = BrandCobalt),
                                        ) { Text("Browse Groceries") }
                                    },
                                )
                            }
                        } else {
                            items(orders, key = { it.id }) { order ->
                                CustomerOrderCard(
                                    order = order,
                                    isBusy = isBusy,
                                    onCancel = { onCancelOrder(order.id) },
                                    onOpenSupport = onOpenSupport,
                                    onSubmitProofAndIssue = { photo, issueType, item, notes ->
                                        onSubmitOrderProofAndIssue(order.id, photo, issueType, item, notes)
                                    },
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Floating Cart Bar (Flipkart Minutes style)
        AnimatedVisibility(
            visible = cartItemCount > 0 && activeTab == 0,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Surface(
                color = FreshEmerald,
                shape = RoundedCornerShape(16.dp),
                shadowElevation = 8.dp,
                onClick = { showCheckout = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("floating_cart_button"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        Text(
                            text = "$cartItemCount ${if (cartItemCount == 1) "item" else "items"} • ₹${cartSubtotal.toInt()}",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color.White,
                        )
                        Text(
                            text = if (deliveryFee == 0.0) "FREE express delivery unlocked!" else "Add ₹${(storeConfig.freeDeliveryAbove - cartSubtotal).toInt()} more for FREE delivery",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.9f),
                        )
                    }
                    Surface(
                        color = ExpressYellow,
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = "View Cart",
                                style = MaterialTheme.typography.labelLarge,
                                color = OnExpressYellow,
                            )
                            Icon(
                                imageVector = Icons.Rounded.ShoppingCart,
                                contentDescription = null,
                                tint = OnExpressYellow,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCheckout && cartEntries.isNotEmpty()) {
        CheckoutBottomSheet(
            profile = profile,
            cartEntries = cartEntries,
            storeConfig = storeConfig,
            isBusy = isBusy,
            onDismiss = { showCheckout = false },
            onIncrement = onIncrement,
            onDecrement = onDecrement,
            onOpenAddressPicker = {
                showCheckout = false
                onOpenAddressPicker()
            },
            onPlaceOrder = { payment ->
                onPlaceOrder(payment) {
                    showCheckout = false
                    activeTab = 1
                }
            },
        )
    }
}

@Composable
private fun VisualCategoryTile(
    label: String,
    drawableRes: Int,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        color = if (selected) BrandCobaltSoft else MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) BrandCobalt else MaterialTheme.colorScheme.outline),
        modifier = Modifier.width(84.dp),
    ) {
        Column(
            modifier = Modifier.padding(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            GgiImage(
                drawableRes = drawableRes,
                contentDescription = label,
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(10.dp)),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) BrandCobalt else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ProductCard(
    product: Product,
    quantity: Int,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(112.dp)
                    .clip(RoundedCornerShape(12.dp)),
            ) {
                ProductPhotoView(
                    imageKey = product.imageKey,
                    photoBase64 = product.photoBase64,
                    contentDescription = product.name,
                    modifier = Modifier.fillMaxSize(),
                )
                if (product.discountPercent > 0) {
                    Surface(
                        color = BrandCobalt,
                        shape = RoundedCornerShape(bottomEnd = 10.dp),
                        modifier = Modifier.align(Alignment.TopStart),
                    ) {
                        Text(
                            text = "${product.discountPercent}% OFF",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                        )
                    }
                }
                if (product.featured) {
                    Surface(
                        color = ExpressYellow,
                        shape = CircleShape,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = "Recommended",
                            tint = OnExpressYellow,
                            modifier = Modifier
                                .padding(4.dp)
                                .size(12.dp),
                        )
                    }
                }
                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(6.dp),
                ) {
                    Text(
                        text = "⚡ ${product.deliveryMinutes}m",
                        style = MaterialTheme.typography.labelSmall,
                        color = FreshEmerald,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                    )
                }
            }

            Text(
                text = product.name,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.height(36.dp),
            )
            Text(
                text = "${product.unit} • ${product.vendorName}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PriceDisplay(price = product.price, mrp = product.mrp)
            }

            if (quantity <= 0) {
                OutlinedButton(
                    onClick = onIncrement,
                    enabled = product.stock > 0,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.5.dp, FreshEmerald),
                    contentPadding = PaddingValues(vertical = 0.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("add_product_${product.id}"),
                ) {
                    Text(
                        text = if (product.stock > 0) "ADD" else "OUT OF STOCK",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (product.stock > 0) FreshEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                Surface(
                    color = FreshEmerald,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(48.dp)
                                .clickable { onDecrement() },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.Remove, contentDescription = "Decrease quantity", tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                        Text(
                            text = quantity.toString(),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color.White,
                        )
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(48.dp)
                                .clickable { onIncrement() },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Increase quantity", tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomerOrderCard(
    order: Order,
    isBusy: Boolean,
    onCancel: () -> Unit,
    onOpenSupport: () -> Unit,
    onSubmitProofAndIssue: (photoBase64: String, issueType: String, itemName: String, notes: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val status = order.parsedStatus
    var showIssueForm by remember(order.id) { mutableStateOf(false) }
    var draftPhotoBase64 by remember(order.id, order.deliveryProofPhotoBase64) {
        mutableStateOf(order.deliveryProofPhotoBase64)
    }
    var selectedIssueType by remember(order.id) {
        mutableStateOf(order.issueType.ifBlank { "DAMAGED" })
    }
    var issueItemName by remember(order.id) {
        mutableStateOf(order.issueItemName.ifBlank { order.itemSummaries.firstOrNull().orEmpty() })
    }
    var issueNotes by remember(order.id) { mutableStateOf(order.issueNotes) }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) {
            val encoded = ImageUtils.bitmapToCompactBase64(bitmap)
            draftPhotoBase64 = encoded
            if (!showIssueForm) {
                onSubmitProofAndIssue(encoded, "", "", "")
            }
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val encoded = ImageUtils.uriToCompactBase64(context, uri)
            if (encoded != null) {
                draftPhotoBase64 = encoded
                if (!showIssueForm) {
                    onSubmitProofAndIssue(encoded, "", "", "")
                }
            }
        }
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, if (order.hasOpenClaim) HarvestCoral else MaterialTheme.colorScheme.outline),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(order.orderNumber, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold))
                    Text(
                        "${order.totalItems} items • ₹${order.totalAmount.toInt()} • ${order.parsedPayment.label}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                OrderStatusChip(status = status)
            }

            OrderProgressTimeline(status = status)

            if (status == OrderStatus.OUT_FOR_DELIVERY || status == OrderStatus.ARRIVED) {
                LiveDeliveryTrackingMap(order = order)
            }

            if (order.arrivedAtDoor || status == OrderStatus.ARRIVED) {
                Surface(
                    color = FreshEmeraldSoft,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, FreshEmerald),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocalShipping,
                            contentDescription = "Van arrived",
                            tint = FreshEmerald,
                            modifier = Modifier.size(22.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Van Reached (~10 mtrs from your pin)!",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = FreshEmerald,
                            )
                            Text(
                                text = order.driverMessage.ifBlank { "Please share your 4-digit Delivery OTP with the driver." },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            } else if (order.driverMessage.isNotBlank() && status != OrderStatus.CANCELLED) {
                Surface(
                    color = BrandCobaltSoft,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Message,
                            contentDescription = "Driver update",
                            tint = BrandCobalt,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = order.driverMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = BrandCobalt,
                        )
                    }
                }
            }

            // Ordered products breakdown (always visible, including after delivery)
            Surface(
                color = MaterialTheme.colorScheme.background,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = if (status == OrderStatus.DELIVERED) "Ordered & Delivered Products" else "Ordered Products",
                        style = MaterialTheme.typography.labelSmall,
                        color = BrandCobalt,
                    )
                    order.itemSummaries.forEach { summary ->
                        Text("• $summary", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        "Pin: ${order.areaName}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    if (order.pickerName.isNotBlank()) {
                        Text(
                            "Picker: ${order.pickerName} (${order.pickedItems.size}/${order.itemSummaries.size} checked)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (order.deliveryPartnerName.isNotBlank()) {
                        Text(
                            "Driver: ${order.deliveryPartnerName} • ${if (order.arrivedAtDoor || status == OrderStatus.ARRIVED) "Arrived (~10m)" else "ETA ${order.etaMinutes}m"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = BrandCobalt,
                        )
                    }
                }
                if (status != OrderStatus.DELIVERED && status != OrderStatus.CANCELLED) {
                    Surface(
                        color = ExpressYellow,
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text("DELIVERY OTP", style = MaterialTheme.typography.labelSmall, color = OnExpressYellow)
                            Text(
                                order.deliveryCode,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = OnExpressYellow,
                            )
                        }
                    }
                }
            }

            if (status == OrderStatus.DELIVERED) {
                Surface(
                    color = FreshEmeraldSoft,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = "Delivered",
                            tint = FreshEmerald,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = buildString {
                                append("Delivered")
                                if (order.otpVerified) append(" • OTP Verified")
                                if (order.paymentCollected && order.collectedMethod.isNotBlank()) {
                                    append(" • Paid (${order.collectedMethod})")
                                }
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = FreshEmerald,
                        )
                    }
                }

                // Received Product Photo Upload (Camera / Gallery)
                Surface(
                    color = MaterialTheme.colorScheme.background,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "Received Product Photo Proof",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        if (draftPhotoBase64.isNotBlank()) {
                            Base64PhotoView(
                                photoBase64 = draftPhotoBase64,
                                contentDescription = "Uploaded received product photo",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(140.dp)
                                    .clip(RoundedCornerShape(10.dp)),
                            )
                        } else {
                            Text(
                                text = "Capture a real photo of the delivered items using Camera or Gallery.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { runCatching { cameraLauncher.launch(null) } },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("order_camera_proof_${order.id}"),
                            ) {
                                Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Camera")
                            }
                            OutlinedButton(
                                onClick = {
                                    galleryLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("order_gallery_proof_${order.id}"),
                            ) {
                                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Gallery")
                            }
                        }
                    }
                }

                // Live Claim Resolution Status (Refund / Coupon / Open)
                if (order.hasAnyClaim) {
                    val claimBg = when (order.issueStatus) {
                        "REFUNDED", "COUPON_ISSUED" -> FreshEmeraldSoft
                        "OPEN" -> HarvestCoralSoft
                        else -> WarmAmberSoft
                    }
                    val claimFg = when (order.issueStatus) {
                        "REFUNDED", "COUPON_ISSUED" -> FreshEmerald
                        "OPEN" -> HarvestCoral
                        else -> WarmAmber
                    }
                    Surface(
                        color = claimBg,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, claimFg),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(
                                    imageVector = if (order.issueStatus == "COUPON_ISSUED") Icons.Rounded.ConfirmationNumber else Icons.Rounded.ReportProblem,
                                    contentDescription = null,
                                    tint = claimFg,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = "${order.issueType.ifBlank { "ISSUE" }} • ${order.issueStatus.replace('_', ' ')}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = claimFg,
                                )
                            }
                            if (order.issueItemName.isNotBlank()) {
                                Text("Item: ${order.issueItemName}", style = MaterialTheme.typography.bodySmall)
                            }
                            if (order.refundAmount > 0.0) {
                                Text(
                                    "Refund Issued: ₹${order.refundAmount.toInt()} added to your wallet!",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = FreshEmerald,
                                )
                            }
                            if (order.couponCode.isNotBlank() && order.couponAmount > 0.0) {
                                Text(
                                    "Coupon: ${order.couponCode} (₹${order.couponAmount.toInt()} OFF)",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = BrandCobalt,
                                )
                            }
                            if (order.adminResolutionNote.isNotBlank()) {
                                Text("Admin Note: ${order.adminResolutionNote}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }

                // Damage / Missing Complaint Form
                if (showIssueForm) {
                    Surface(
                        color = HarvestCoralSoft.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, HarvestCoral),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text("Report Damage / Missing Item", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = HarvestCoral)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("DAMAGED" to "Damaged", "MISSING" to "Missing").forEach { (key, label) ->
                                    FilterChip(
                                        selected = selectedIssueType == key,
                                        onClick = { selectedIssueType = key },
                                        label = { Text(label) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = HarvestCoral,
                                            selectedLabelColor = Color.White,
                                        ),
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = issueItemName,
                                onValueChange = { issueItemName = it.take(120) },
                                label = { Text("Affected Product") },
                                singleLine = true,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            OutlinedTextField(
                                value = issueNotes,
                                onValueChange = { issueNotes = it.take(500) },
                                label = { Text("Describe damage or missing item") },
                                minLines = 2,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { showIssueForm = false },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f).height(48.dp),
                                ) { Text("Cancel") }
                                Button(
                                    onClick = {
                                        onSubmitProofAndIssue(draftPhotoBase64, selectedIssueType, issueItemName, issueNotes)
                                        showIssueForm = false
                                    },
                                    enabled = !isBusy && issueItemName.isNotBlank(),
                                    colors = ButtonDefaults.buttonColors(containerColor = HarvestCoral),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("submit_issue_${order.id}"),
                                ) { Text("Submit Claim") }
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (status == OrderStatus.PLACED || status == OrderStatus.PICKING) {
                    OutlinedButton(
                        onClick = onCancel,
                        border = BorderStroke(1.dp, HarvestCoral),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Cancel Order", color = HarvestCoral)
                    }
                } else if (status == OrderStatus.DELIVERED && !order.hasOpenClaim && !showIssueForm) {
                    OutlinedButton(
                        onClick = { showIssueForm = true },
                        border = BorderStroke(1.dp, HarvestCoral),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("report_issue_${order.id}"),
                    ) {
                        Icon(Icons.Rounded.ReportProblem, contentDescription = null, tint = HarvestCoral, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Damage/Missing", color = HarvestCoral, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                OutlinedButton(
                    onClick = onOpenSupport,
                    border = BorderStroke(1.dp, BrandCobalt),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Rounded.SupportAgent, contentDescription = null, tint = BrandCobalt, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Need Help", color = BrandCobalt)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CheckoutBottomSheet(
    profile: UserProfile?,
    cartEntries: List<CartEntry>,
    storeConfig: StoreConfig,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onIncrement: (Product) -> Unit,
    onDecrement: (String) -> Unit,
    onOpenAddressPicker: () -> Unit,
    onPlaceOrder: (PaymentMethod) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var paymentMethod by remember { mutableStateOf(PaymentMethod.COD) }

    val subtotal = cartEntries.sumOf { it.product.price * it.quantity }
    val deliveryFee = if (subtotal >= storeConfig.freeDeliveryAbove) 0.0 else storeConfig.deliveryFee
    val total = subtotal + deliveryFee
    val progress = (subtotal / storeConfig.freeDeliveryAbove.coerceAtLeast(1.0)).toFloat().coerceIn(0f, 1f)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Checkout • ${storeConfig.deliveryMinutes} Min Delivery", style = MaterialTheme.typography.headlineSmall)
                IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, contentDescription = "Close cart") }
            }

            // Free delivery progress bar
            Surface(color = FreshEmeraldSoft, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = if (deliveryFee == 0.0) "Awesome! You unlocked FREE delivery" else "Add ₹${(storeConfig.freeDeliveryAbove - subtotal).toInt()} for FREE delivery",
                        style = MaterialTheme.typography.labelMedium,
                        color = FreshEmerald,
                    )
                    LinearProgressIndicator(
                        progress = { progress },
                        color = FreshEmerald,
                        trackColor = Color.White,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                    )
                }
            }

            // Items
            cartEntries.forEach { entry ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(entry.product.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${entry.product.unit} • ₹${entry.product.price.toInt()} each", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(onClick = { onDecrement(entry.product.id) }) {
                            Icon(Icons.Rounded.Remove, contentDescription = "Remove one")
                        }
                        Text("${entry.quantity}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        IconButton(onClick = { onIncrement(entry.product) }) {
                            Icon(Icons.Rounded.Add, contentDescription = "Add one")
                        }
                    }
                }
            }

            HorizontalDivider()

            // Address pin summary
            Surface(
                onClick = onOpenAddressPicker,
                color = MaterialTheme.colorScheme.background,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = HarvestCoral)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "${profile?.addressLabel ?: "Home"} • ${profile?.areaName?.ifBlank { "Indiranagar" } ?: "Indiranagar"}",
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            profile?.addressLine?.ifBlank { "Tap to drag pin & set flat address" } ?: "Tap to drag pin & set flat address",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text("Change", style = MaterialTheme.typography.labelMedium, color = BrandCobalt)
                }
            }

            // Payment method selector
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PaymentMethod.entries.forEach { method ->
                    FilterChip(
                        selected = paymentMethod == method,
                        onClick = { paymentMethod = method },
                        label = { Text(method.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = BrandCobaltSoft,
                            selectedLabelColor = BrandCobalt,
                        ),
                    )
                }
            }

            // Bill Breakdown
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                Text("Item Total", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("₹${subtotal.toInt()}", style = MaterialTheme.typography.bodyMedium)
            }
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                Text("Express Delivery Fee", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(if (deliveryFee == 0.0) "FREE" else "₹${deliveryFee.toInt()}", color = if (deliveryFee == 0.0) FreshEmerald else MaterialTheme.colorScheme.onSurface)
            }
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                Text("Total Payable", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold))
                Text("₹${total.toInt()}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = BrandCobalt)
            }

            Button(
                onClick = { onPlaceOrder(paymentMethod) },
                enabled = !isBusy && storeConfig.storeOpen && (profile?.canCustomerOrder != false),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = FreshEmerald),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("place_order_button"),
            ) {
                Text(
                    text = if (isBusy) "Placing Order..." else "Place Order • ₹${total.toInt()}",
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }
    }
}
