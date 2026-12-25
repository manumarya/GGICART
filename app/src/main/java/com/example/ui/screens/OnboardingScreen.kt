package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppLinksCatalog
import com.example.data.AppWorkspace
import com.example.data.SeparateAppSpec
import com.example.data.StoreConfig
import com.example.ui.components.GgiImage
import com.example.ui.components.GgiWordmark
import com.example.ui.theme.BrandCobalt
import com.example.ui.theme.BrandCobaltDark
import com.example.ui.theme.BrandCobaltSoft
import com.example.ui.theme.ExpressYellow
import com.example.ui.theme.FreshEmerald
import com.example.ui.theme.FreshEmeraldSoft
import com.example.ui.theme.OnExpressYellow
import com.example.ui.theme.WarmAmber

fun openSafeExternalLink(context: Context, rawUrl: String) {
    val trimmed = rawUrl.trim()
    val safeUrl = if (trimmed.startsWith("https://") || trimmed.startsWith("http://")) {
        trimmed
    } else {
        AppLinksCatalog.SHARED_WORKING_APP_URL
    }
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl)))
    }.onFailure {
        Toast.makeText(context, "Could not open link on this device", Toast.LENGTH_SHORT).show()
    }
}

fun copyLinkToClipboard(context: Context, label: String, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
    Toast.makeText(context, "$label copied!", Toast.LENGTH_SHORT).show()
}

fun shareAppLink(context: Context, title: String, url: String) {
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, title)
        putExtra(Intent.EXTRA_TEXT, "$title\nOpen working GGI CART app:\n$url")
    }
    runCatching {
        context.startActivity(Intent.createChooser(shareIntent, "Share $title"))
    }
}

fun workspaceIcon(workspace: AppWorkspace): ImageVector = when (workspace) {
    AppWorkspace.CUSTOMER -> Icons.Rounded.ShoppingBag
    AppWorkspace.PICKER -> Icons.Rounded.FactCheck
    AppWorkspace.DELIVERY -> Icons.Rounded.LocalShipping
    AppWorkspace.PARTNER -> Icons.Rounded.Storefront
    AppWorkspace.SUPPORT -> Icons.Rounded.SupportAgent
    AppWorkspace.ADMIN -> Icons.Rounded.AdminPanelSettings
}

fun workspaceAccent(workspace: AppWorkspace): Color = when (workspace) {
    AppWorkspace.CUSTOMER -> BrandCobalt
    AppWorkspace.PICKER -> WarmAmber
    AppWorkspace.DELIVERY -> FreshEmerald
    AppWorkspace.PARTNER -> Color(0xFF7C3AED)
    AppWorkspace.SUPPORT -> BrandCobaltDark
    AppWorkspace.ADMIN -> Color(0xFF0F172A)
}

@Composable
fun OnboardingScreen(
    storeConfig: StoreConfig,
    initialWorkspace: AppWorkspace = AppWorkspace.CUSTOMER,
    onComplete: (AppWorkspace) -> Unit,
) {
    val context = LocalContext.current
    var step by remember { mutableIntStateOf(0) } // 0 = Welcome, 1 = Choose Role App, 2 = Working App Link Hub
    var selectedWorkspace by remember { mutableStateOf(initialWorkspace) }
    val selectedSpec = remember(selectedWorkspace) {
        AppLinksCatalog.apps.first { it.workspace == selectedWorkspace }
    }
    val selectedCustomUrl = storeConfig.urlFor(selectedWorkspace).trim()
    val selectedWorkingUrl = AppLinksCatalog.resolvedUrl(storeConfig, selectedWorkspace)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Top header with step progress
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 640.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (step > 0) {
                        IconButton(
                            onClick = { step -= 1 },
                            modifier = Modifier.testTag("onboarding_back_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Previous step",
                            )
                        }
                    }
                    GgiWordmark(lightOnDark = false)
                }
                TextButton(
                    onClick = { onComplete(selectedWorkspace) },
                    modifier = Modifier.testTag("onboarding_skip_button"),
                ) {
                    Text(if (step == 2) "Enter App" else "Skip", color = BrandCobalt)
                }
            }
            LinearProgressIndicator(
                progress = { (step + 1) / 3f },
                color = BrandCobalt,
                trackColor = BrandCobaltSoft,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
            )
            Text(
                text = "Step ${step + 1} of 3 • " + when (step) {
                    0 -> "Welcome to the GGI CART Ecosystem"
                    1 -> "Choose Your Role App"
                    else -> "Onboarding Complete • Working App Links"
                },
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        // Scrollable step body
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            when (step) {
                0 -> {
                    item {
                        Surface(shape = RoundedCornerShape(22.dp), shadowElevation = 4.dp) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(210.dp),
                            ) {
                                GgiImage(
                                    drawableRes = R.drawable.img_hero_delivery_1798125260813,
                                    contentDescription = "GGI CART fresh groceries ready for 5 minute delivery",
                                    modifier = Modifier.fillMaxSize(),
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                colors = listOf(
                                                    Color.Transparent,
                                                    BrandCobaltDark.copy(alpha = 0.88f),
                                                )
                                            )
                                        )
                                )
                                Column(
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Surface(color = ExpressYellow, shape = RoundedCornerShape(8.dp)) {
                                        Text(
                                            text = "6 CONNECTED APPS • ONE CLOUD",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = OnExpressYellow,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        )
                                    }
                                    Text(
                                        text = "Onboard Once, Get Your Working App Link",
                                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = Color.White,
                                    )
                                }
                            }
                        }
                    }
                    item {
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
                                Text(
                                    text = "How GGI CART Connects Every Team",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                )
                                FlowStepRow("1", "Customer orders groceries with map pin & receives 4-digit OTP.")
                                FlowStepRow("2", "Order routes live to Store Admin and Online Picker for scanning.")
                                FlowStepRow("3", "Admin-approved Driver navigates via Google Maps, notifies 10m arrival & collects Cash/Online.")
                                FlowStepRow("4", "Post-delivery photo proof, claims, refunds, SKU stock scan & Driver Accident SOS stay synced live.")
                            }
                        }
                    }
                    item {
                        Surface(
                            color = BrandCobaltSoft,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "This app includes all 6 working panels right now. After completing Step 3, you get the working app link to open/share and separate package IDs for building standalone APKs.",
                                style = MaterialTheme.typography.bodySmall,
                                color = BrandCobaltDark,
                                modifier = Modifier.padding(14.dp),
                            )
                        }
                    }
                }

                1 -> {
                    item {
                        Text(
                            text = "Select the app you want to onboard for:",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                    items(AppLinksCatalog.apps, key = { it.workspace.name }) { spec ->
                        val isSelected = selectedWorkspace == spec.workspace
                        val accent = workspaceAccent(spec.workspace)
                        Surface(
                            color = if (isSelected) BrandCobaltSoft else MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) BrandCobalt else MaterialTheme.colorScheme.outline,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedWorkspace = spec.workspace }
                                .testTag("onboarding_role_${spec.workspace.name.lowercase()}"),
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Surface(
                                    color = accent.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(14.dp),
                                ) {
                                    Icon(
                                        imageVector = workspaceIcon(spec.workspace),
                                        contentDescription = spec.title,
                                        tint = accent,
                                        modifier = Modifier
                                            .padding(11.dp)
                                            .size(24.dp),
                                    )
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = spec.title,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    )
                                    Text(
                                        text = spec.packageId,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = accent,
                                    )
                                    Text(
                                        text = spec.summary,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = "Selected",
                                        tint = BrandCobalt,
                                        modifier = Modifier.size(24.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                else -> {
                    // STEP 3: WORKING APP LINK & SEPARATE APPS DOWNLOAD HUB
                    item {
                        Surface(
                            color = FreshEmeraldSoft,
                            shape = RoundedCornerShape(20.dp),
                            border = BorderStroke(1.5.dp, FreshEmerald),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = "Onboarding complete",
                                        tint = FreshEmerald,
                                        modifier = Modifier.size(26.dp),
                                    )
                                    Column {
                                        Text(
                                            text = "Onboarding Complete!",
                                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                            color = FreshEmerald,
                                        )
                                        Text(
                                            text = "Ready for ${selectedSpec.title}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                }
                                Text(
                                    text = "Checklist: ${selectedSpec.onboardingChecklist}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Surface(
                                    color = MaterialTheme.colorScheme.surface,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, FreshEmerald.copy(alpha = 0.5f)),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Text(
                                            text = if (selectedCustomUrl.isNotBlank()) {
                                                "DIRECT ${selectedSpec.shortTitle.uppercase()} APP DOWNLOAD LINK"
                                            } else {
                                                "WORKING SHARED APP LINK (ALL 6 PANELS)"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = BrandCobalt,
                                        )
                                        Text(
                                            text = selectedWorkingUrl,
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        if (selectedCustomUrl.isBlank()) {
                                            Text(
                                                text = "Tip: Admin can paste a separate APK/Play Store URL in Admin → Settings anytime.",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                                Button(
                                    onClick = { openSafeExternalLink(context, selectedWorkingUrl) },
                                    colors = ButtonDefaults.buttonColors(containerColor = FreshEmerald),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("onboarding_open_link_button"),
                                ) {
                                    Icon(
                                        imageVector = if (selectedCustomUrl.isNotBlank()) Icons.Rounded.Download else Icons.Rounded.OpenInNew,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        if (selectedCustomUrl.isNotBlank()) "Download ${selectedSpec.shortTitle} App"
                                        else "Open Working App Link",
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            copyLinkToClipboard(context, "${selectedSpec.shortTitle} app link", selectedWorkingUrl)
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("onboarding_copy_link_button"),
                                    ) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy link", modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Copy Link")
                                    }
                                    OutlinedButton(
                                        onClick = { shareAppLink(context, selectedSpec.title, selectedWorkingUrl) },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("onboarding_share_link_button"),
                                    ) {
                                        Icon(Icons.Rounded.Share, contentDescription = "Share link", modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Share")
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Text(
                            text = "All 6 Separate Apps & Working Links",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                    items(AppLinksCatalog.apps, key = { "link_${it.workspace.name}" }) { spec ->
                        SeparateAppLinkCard(
                            spec = spec,
                            customUrl = storeConfig.urlFor(spec.workspace),
                            onOpenPanel = { onComplete(spec.workspace) },
                        )
                    }
                }
            }
        }

        // Bottom CTA bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 6.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                contentAlignment = Alignment.Center,
            ) {
                Button(
                    onClick = {
                        if (step < 2) {
                            step += 1
                        } else {
                            onComplete(selectedWorkspace)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (step == 2) FreshEmerald else BrandCobalt,
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp)
                        .height(54.dp)
                        .testTag("onboarding_primary_cta"),
                ) {
                    Text(
                        text = when (step) {
                            0 -> "Choose Your Role App"
                            1 -> "Complete Onboarding & Get Link"
                            else -> "Enter ${selectedSpec.shortTitle} Panel Now"
                        },
                        style = MaterialTheme.typography.labelLarge,
                    )
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun FlowStepRow(number: String, text: String) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Surface(color = BrandCobaltSoft, shape = RoundedCornerShape(8.dp)) {
            Text(
                text = number,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = BrandCobalt,
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
fun SeparateAppLinkCard(
    spec: SeparateAppSpec,
    customUrl: String,
    onOpenPanel: () -> Unit,
) {
    val context = LocalContext.current
    val accent = workspaceAccent(spec.workspace)
    val hasCustomUrl = customUrl.trim().isNotBlank()
    val url = customUrl.trim().ifBlank { AppLinksCatalog.SHARED_WORKING_APP_URL }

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
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Surface(color = accent.copy(alpha = 0.14f), shape = RoundedCornerShape(12.dp)) {
                    Icon(
                        imageVector = workspaceIcon(spec.workspace),
                        contentDescription = spec.title,
                        tint = accent,
                        modifier = Modifier
                            .padding(10.dp)
                            .size(22.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(spec.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                    Text(
                        text = if (hasCustomUrl) "${spec.packageId} • Direct APK/Store Link" else "${spec.packageId} • Shared Working Link",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (hasCustomUrl) FreshEmerald else accent,
                    )
                    Text(spec.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = { openSafeExternalLink(context, url) },
                    colors = ButtonDefaults.buttonColors(containerColor = accent),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("download_link_${spec.workspace.name.lowercase()}"),
                ) {
                    Icon(
                        imageVector = if (hasCustomUrl) Icons.Rounded.Download else Icons.Rounded.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(if (hasCustomUrl) "Download" else "Open Link", style = MaterialTheme.typography.labelMedium)
                }
                OutlinedButton(
                    onClick = onOpenPanel,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("open_panel_${spec.workspace.name.lowercase()}"),
                ) {
                    Text("Use Here", style = MaterialTheme.typography.labelMedium)
                }
                IconButton(
                    onClick = { copyLinkToClipboard(context, "${spec.shortTitle} link", url) },
                    modifier = Modifier.testTag("copy_link_${spec.workspace.name.lowercase()}"),
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy ${spec.title} link", tint = BrandCobalt)
                }
            }
        }
    }
}
