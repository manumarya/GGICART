package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.ImageUtils
import com.example.data.LocationPresets
import com.example.data.Order
import com.example.data.OrderStatus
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
import kotlin.math.roundToInt

fun resolveProductDrawable(imageKey: String): Int = when (imageKey.lowercase()) {
    "vegetables", "veg" -> R.drawable.img_cat_vegetables_1798125259378
    "fruits", "fruit" -> R.drawable.img_cat_fruits_1798125261101
    "dairy", "milk", "bakery", "snacks" -> R.drawable.img_cat_dairy_grocery_1798125261552
    "hero", "grocery", "beverages", "drinks" -> R.drawable.img_hero_delivery_1798125260813
    else -> R.drawable.img_cat_vegetables_1798125259378
}

@Composable
fun GgiImage(
    drawableRes: Int,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
) {
    val previewPainter = if (LocalInspectionMode.current) painterResource(drawableRes) else null
    AsyncImage(
        model = drawableRes,
        contentDescription = contentDescription,
        placeholder = previewPainter,
        error = previewPainter,
        contentScale = contentScale,
        modifier = modifier,
    )
}

@Composable
fun ProductPhotoView(
    imageKey: String,
    photoBase64: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
) {
    val decoded = remember(photoBase64) { ImageUtils.decodeBase64Bitmap(photoBase64) }
    if (decoded != null) {
        Image(
            bitmap = decoded.asImageBitmap(),
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier,
        )
    } else {
        GgiImage(
            drawableRes = resolveProductDrawable(imageKey),
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier,
        )
    }
}

@Composable
fun Base64PhotoView(
    photoBase64: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
) {
    val decoded = remember(photoBase64) { ImageUtils.decodeBase64Bitmap(photoBase64) }
    if (decoded != null) {
        Image(
            bitmap = decoded.asImageBitmap(),
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier,
        )
    }
}

@Composable
fun GgiWordmark(
    modifier: Modifier = Modifier,
    lightOnDark: Boolean = false,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Surface(
            color = if (lightOnDark) ExpressYellow else BrandCobalt,
            shape = RoundedCornerShape(10.dp),
        ) {
            Box(
                modifier = Modifier.size(34.dp),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.ShoppingCart,
                    contentDescription = "GGI CART logo",
                    tint = if (lightOnDark) OnExpressYellow else Color.White,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "GGI ",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = if (lightOnDark) Color.White else MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = "CART",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = if (lightOnDark) ExpressYellow else BrandCobalt,
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Bolt,
                    contentDescription = null,
                    tint = if (lightOnDark) ExpressYellow else FreshEmerald,
                    modifier = Modifier.size(12.dp),
                )
                Text(
                    text = "5-MIN FRESH",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (lightOnDark) Color.White.copy(alpha = 0.85f) else FreshEmerald,
                )
            }
        }
    }
}

@Composable
fun ExpressMinutesPill(minutes: Int, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = ExpressYellow,
        shape = RoundedCornerShape(8.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Bolt,
                contentDescription = null,
                tint = OnExpressYellow,
                modifier = Modifier.size(13.dp),
            )
            Text(
                text = "$minutes MINS",
                style = MaterialTheme.typography.labelSmall,
                color = OnExpressYellow,
            )
        }
    }
}

@Composable
fun OrderStatusChip(status: OrderStatus, modifier: Modifier = Modifier) {
    val (bg, fg) = when (status) {
        OrderStatus.PLACED -> BrandCobaltSoft to BrandCobalt
        OrderStatus.PICKING -> WarmAmberSoft to WarmAmber
        OrderStatus.READY_FOR_PICKUP -> ExpressYellow to OnExpressYellow
        OrderStatus.OUT_FOR_DELIVERY -> BrandCobalt to Color.White
        OrderStatus.ARRIVED -> FreshEmerald to Color.White
        OrderStatus.DELIVERED -> FreshEmeraldSoft to FreshEmerald
        OrderStatus.CANCELLED -> HarvestCoralSoft to HarvestCoral
    }
    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(8.dp),
    ) {
        Text(
            text = status.label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}

@Composable
fun PriceDisplay(
    price: Double,
    mrp: Double,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = "₹${price.toInt()}",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
            color = MaterialTheme.colorScheme.onSurface,
        )
        if (mrp > price) {
            Text(
                text = "₹${mrp.toInt()}",
                style = MaterialTheme.typography.bodySmall.copy(textDecoration = TextDecoration.LineThrough),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun MetricStatCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun OrderProgressTimeline(
    status: OrderStatus,
    modifier: Modifier = Modifier,
) {
    if (status == OrderStatus.CANCELLED) {
        Surface(
            modifier = modifier.fillMaxWidth(),
            color = HarvestCoralSoft,
            shape = RoundedCornerShape(10.dp),
        ) {
            Text(
                text = "This order was cancelled",
                style = MaterialTheme.typography.labelMedium,
                color = HarvestCoral,
                modifier = Modifier.padding(10.dp),
            )
        }
        return
    }

    val steps = listOf("Placed", "Pick", "Ready", "Way", "10m", "Done")
    val activeIdx = status.stepIndex.coerceIn(0, steps.lastIndex)

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            steps.forEachIndexed { index, _ ->
                val done = index <= activeIdx
                val color = if (done) FreshEmerald else MaterialTheme.colorScheme.outline
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(if (done) color else Color.Transparent)
                        .border(2.dp, color, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    if (done) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
                if (index < steps.lastIndex) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(3.dp)
                            .background(
                                if (index < activeIdx) FreshEmerald else MaterialTheme.colorScheme.outline
                            )
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            steps.forEachIndexed { index, label ->
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (index <= activeIdx) FreshEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
fun EmptyStateBlock(
    icon: ImageVector,
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(BrandCobaltSoft),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = BrandCobalt,
                    modifier = Modifier.size(28.dp),
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (action != null) {
                Spacer(Modifier.height(6.dp))
                action()
            }
        }
    }
}

/**
 * Interactive drag-and-drop map pin selector with neighborhood zones, roads,
 * GGI Dark Store hub indicator, and live ETA/area snapping.
 */
@Composable
fun InteractivePinMap(
    pinX: Float,
    pinY: Float,
    onPinMoved: (Float, Float) -> Unit,
    modifier: Modifier = Modifier,
    interactive: Boolean = true,
) {
    var boxSize by remember { mutableStateOf(IntSize(1, 1)) }
    val nearest = remember(pinX, pinY) { LocationPresets.nearestArea(pinX, pinY) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(220.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFFEAF3FF), Color(0xFFE9F8F0), Color(0xFFF4F6FA))
                )
            )
            .border(1.5.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
            .onSizeChanged { boxSize = it }
            .then(
                if (interactive) {
                    Modifier
                        .pointerInput(boxSize) {
                            detectTapGestures { offset ->
                                val nx = (offset.x / boxSize.width.coerceAtLeast(1)).coerceIn(0.06f, 0.94f)
                                val ny = (offset.y / boxSize.height.coerceAtLeast(1)).coerceIn(0.08f, 0.92f)
                                onPinMoved(nx, ny)
                            }
                        }
                        .pointerInput(boxSize) {
                            detectDragGestures { change, _ ->
                                change.consume()
                                val nx = (change.position.x / boxSize.width.coerceAtLeast(1)).coerceIn(0.06f, 0.94f)
                                val ny = (change.position.y / boxSize.height.coerceAtLeast(1)).coerceIn(0.08f, 0.92f)
                                onPinMoved(nx, ny)
                            }
                        }
                } else {
                    Modifier
                }
            ),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Park / green zone shapes
            drawCircle(
                color = Color(0xFFCCF0DC),
                radius = w * 0.16f,
                center = Offset(w * 0.18f, h * 0.25f),
            )
            drawCircle(
                color = Color(0xFFCCF0DC),
                radius = w * 0.13f,
                center = Offset(w * 0.84f, h * 0.78f),
            )

            // Subtle city grid blocks
            val gridColor = Color(0xFFD5DFEE)
            for (i in 1..6) {
                val x = w * (i / 7f)
                drawLine(gridColor, Offset(x, 0f), Offset(x, h), strokeWidth = 1.5f)
            }
            for (j in 1..4) {
                val y = h * (j / 5f)
                drawLine(gridColor, Offset(0f, y), Offset(w, y), strokeWidth = 1.5f)
            }

            // Major arterial roads
            val roadPath = Path().apply {
                moveTo(0f, h * 0.62f)
                quadraticTo(w * 0.45f, h * 0.40f, w, h * 0.28f)
            }
            drawPath(
                roadPath,
                color = Color.White,
                style = Stroke(width = 16f, cap = StrokeCap.Round),
            )
            drawLine(
                Color.White,
                Offset(w * 0.22f, 0f),
                Offset(w * 0.58f, h),
                strokeWidth = 13f,
                cap = StrokeCap.Round,
            )

            // Route line from Dark Store Hub (0.5, 0.45) to selected pin
            val hubOffset = Offset(w * 0.5f, h * 0.45f)
            val pinOffset = Offset(w * pinX, h * pinY)
            drawLine(
                color = BrandCobalt,
                start = hubOffset,
                end = pinOffset,
                strokeWidth = 5f,
                cap = StrokeCap.Round,
            )

            // Hub ring
            drawCircle(color = BrandCobalt.copy(alpha = 0.2f), radius = 26f, center = hubOffset)
            drawCircle(color = BrandCobalt, radius = 10f, center = hubOffset)
        }

        // Hub label badge
        Surface(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(10.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Storefront,
                    contentDescription = null,
                    tint = BrandCobalt,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = "GGI Hub • ${nearest.etaMinutes} min ETA",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }

        // Nearest area pill
        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 10.dp),
            color = FreshEmerald,
            shape = RoundedCornerShape(20.dp),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Icon(
                    imageVector = if (interactive) Icons.Rounded.MyLocation else Icons.Rounded.LocalShipping,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = if (interactive) "Drag or tap pin • ${nearest.name}" else "Drop pin: ${nearest.name}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                )
            }
        }

        // Draggable delivery pin marker
        Box(
            modifier = Modifier
                .offset {
                    IntOffset(
                        x = ((boxSize.width * pinX) - 48f).roundToInt(),
                        y = ((boxSize.height * pinY) - 82f).roundToInt(),
                    )
                },
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Surface(
                    color = Color(0xFF0F172A),
                    shape = RoundedCornerShape(8.dp),
                ) {
                    Text(
                        text = "${nearest.etaMinutes} min",
                        style = MaterialTheme.typography.labelSmall,
                        color = ExpressYellow,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.LocationOn,
                    contentDescription = "Delivery pin",
                    tint = HarvestCoral,
                    modifier = Modifier.size(38.dp),
                )
            }
        }
    }
}

/**
 * Real-time delivery route map showing Store Hub -> Driver Van (live GPS position) -> Customer Pin.
 * When live GPS coordinates haven't arrived yet, shows an honest waiting indicator instead of fake coordinates.
 */
@Composable
fun LiveDeliveryTrackingMap(
    order: Order,
    modifier: Modifier = Modifier,
) {
    val hasGps = order.hasLiveDriverLocation
    val status = order.parsedStatus
    val distMeters = when {
        status == OrderStatus.ARRIVED || order.arrivedAtDoor -> 10L
        order.driverDistanceMeters >= 0L -> order.driverDistanceMeters
        hasGps -> LocationPresets.haversineMeters(order.driverLat, order.driverLng, order.destLat, order.destLng)
        else -> -1L
    }

    // Visual route progress along Store (0.14) -> Customer (0.86)
    val routeFraction = when {
        status == OrderStatus.DELIVERED -> 1.0f
        status == OrderStatus.ARRIVED || order.arrivedAtDoor -> 0.96f
        distMeters in 0L..50L -> 0.94f
        distMeters in 51L..5000L -> (1f - (distMeters / 5000f)).coerceIn(0.18f, 0.92f)
        status == OrderStatus.OUT_FOR_DELIVERY -> 0.45f
        else -> 0.05f
    }

    var boxSize by remember { mutableStateOf(IntSize(1, 1)) }

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, if (hasGps || status == OrderStatus.ARRIVED) FreshEmerald else MaterialTheme.colorScheme.outline),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFFEAF3FF), Color(0xFFE9F8F0), Color(0xFFF8FAFC))
                        )
                    )
                    .onSizeChanged { boxSize = it },
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val hub = Offset(w * 0.14f, h * 0.56f)
                    val dest = Offset(w * 0.86f, h * 0.56f)
                    val vanX = hub.x + (dest.x - hub.x) * routeFraction
                    val van = Offset(vanX, h * 0.56f)

                    // Subtle grid
                    val grid = Color(0xFFD5DFEE)
                    for (i in 1..5) {
                        val x = w * (i / 6f)
                        drawLine(grid, Offset(x, 0f), Offset(x, h), strokeWidth = 1f)
                    }
                    // Remaining route line
                    drawLine(
                        color = Color(0xFF94A3B8),
                        start = van,
                        end = dest,
                        strokeWidth = 6f,
                        cap = StrokeCap.Round,
                    )
                    // Completed route line
                    drawLine(
                        color = if (hasGps || status == OrderStatus.ARRIVED) FreshEmerald else BrandCobalt,
                        start = hub,
                        end = van,
                        strokeWidth = 8f,
                        cap = StrokeCap.Round,
                    )
                    // Hub dot
                    drawCircle(color = BrandCobalt.copy(alpha = 0.2f), radius = 22f, center = hub)
                    drawCircle(color = BrandCobalt, radius = 9f, center = hub)
                    // Customer pin dot
                    drawCircle(color = HarvestCoral.copy(alpha = 0.2f), radius = 22f, center = dest)
                    drawCircle(color = HarvestCoral, radius = 9f, center = dest)
                    // Driver halo
                    drawCircle(
                        color = (if (hasGps || status == OrderStatus.ARRIVED) FreshEmerald else WarmAmber).copy(alpha = 0.24f),
                        radius = 30f,
                        center = van,
                    )
                }

                // Live GPS status badge
                Surface(
                    color = if (hasGps || status == OrderStatus.ARRIVED) FreshEmerald else Color(0xFF0F172A),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MyLocation,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(12.dp),
                        )
                        Text(
                            text = when {
                                status == OrderStatus.ARRIVED || order.arrivedAtDoor -> "ARRIVED • ~10 m"
                                hasGps -> "LIVE GPS • ${LocationPresets.formatDistance(distMeters)}"
                                else -> "WAITING FOR DRIVER GPS"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                        )
                    }
                }

                // ETA badge
                Surface(
                    color = ExpressYellow,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp),
                ) {
                    Text(
                        text = if (order.etaMinutes <= 0L) "HERE" else "ETA ${order.etaMinutes}m",
                        style = MaterialTheme.typography.labelSmall,
                        color = OnExpressYellow,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }

                // Store label
                Text(
                    text = "GGI Hub",
                    style = MaterialTheme.typography.labelSmall,
                    color = BrandCobalt,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 12.dp, bottom = 10.dp),
                )

                // Customer label
                Text(
                    text = order.areaName.ifBlank { "Customer" },
                    style = MaterialTheme.typography.labelSmall,
                    color = HarvestCoral,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 12.dp, bottom = 10.dp),
                )

                // Driver Van marker
                val markerX = ((boxSize.width * (0.14f + 0.72f * routeFraction)) - 34f).roundToInt()
                val markerY = ((boxSize.height * 0.56f) - 34f).roundToInt()
                Surface(
                    color = if (hasGps || status == OrderStatus.ARRIVED) FreshEmerald else BrandCobalt,
                    shape = CircleShape,
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .offset { IntOffset(markerX, markerY) }
                        .size(28.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.LocalShipping,
                            contentDescription = "Driver live location",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }

            // Coordinate readout footer
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (hasGps) {
                        String.format(Locale.US, "Driver GPS: %.5f, %.5f", order.driverLat, order.driverLng)
                    } else {
                        "Driver hasn't enabled GPS sharing yet"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (hasGps) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (distMeters >= 0L) {
                    Text(
                        text = LocationPresets.formatDistance(distMeters),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = FreshEmerald,
                    )
                }
            }
        }
    }
}
