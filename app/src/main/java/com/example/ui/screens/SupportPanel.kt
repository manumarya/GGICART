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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Sos
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.unit.dp
import com.example.data.AppLinksCatalog
import com.example.data.AppWorkspace
import com.example.data.DriverLocationFix
import com.example.data.RiderPresence
import com.example.data.SosAlert
import com.example.data.SosStatus
import com.example.data.StoreConfig
import com.example.data.SupportCategory
import com.example.data.SupportStatus
import com.example.data.SupportTicket
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.components.EmptyStateBlock
import com.example.ui.theme.BrandCobalt
import com.example.ui.theme.BrandCobaltDark
import com.example.ui.theme.BrandCobaltSoft
import com.example.ui.theme.ExpressYellow
import com.example.ui.theme.FreshEmerald
import com.example.ui.theme.FreshEmeraldSoft
import com.example.ui.theme.HarvestCoral
import com.example.ui.theme.OnExpressYellow
import com.example.ui.theme.WarmAmber
import com.example.ui.theme.WarmAmberSoft

@Composable
fun SupportPanel(
    profile: UserProfile?,
    storeConfig: StoreConfig,
    isAdmin: Boolean,
    initialTab: Int,
    onTabChange: (Int) -> Unit,
    myTicketsState: UiState<List<SupportTicket>>,
    adminTicketsState: UiState<List<SupportTicket>>,
    sosAlertsState: UiState<List<SosAlert>>,
    riderPresenceState: UiState<List<RiderPresence>>,
    lastGpsFix: DriverLocationFix?,
    isBusy: Boolean,
    onSubmitTicket: (SupportCategory, String, String, String, () -> Unit) -> Unit,
    onAdminReply: (String, SupportStatus, String) -> Unit,
    onSaveEmergencyContact: (String, String) -> Unit,
    onTriggerSos: (String, () -> Unit) -> Unit,
    onAdminUpdateSos: (String, SosStatus, String) -> Unit,
    onOpenOnboarding: () -> Unit,
    onOpenWorkspace: (AppWorkspace) -> Unit,
) {
    val context = LocalContext.current
    var activeTab by remember { mutableIntStateOf(initialTab.coerceIn(0, 2)) } // 0 = Tickets, 1 = Driver SOS, 2 = Apps Guide
    LaunchedEffect(initialTab) { activeTab = initialTab.coerceIn(0, 2) }
    var selectedCategory by remember { mutableStateOf(SupportCategory.ORDER_ISSUE) }
    var orderNumber by remember { mutableStateOf("") }
    var subject by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }

    val myTickets = (myTicketsState as? UiState.Success)?.data.orEmpty()
    val allTickets = (adminTicketsState as? UiState.Success)?.data.orEmpty()
    val visibleTickets = if (isAdmin) allTickets else myTickets
    val sosAlerts = (sosAlertsState as? UiState.Success)?.data.orEmpty()
    val openSosCount = sosAlerts.count { it.parsedStatus == SosStatus.OPEN }
    val riders = (riderPresenceState as? UiState.Success)?.data.orEmpty()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Support Hero Banner
        item {
            Surface(
                color = BrandCobaltDark,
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
                            imageVector = Icons.Rounded.SupportAgent,
                            contentDescription = "Customer Support",
                            tint = OnExpressYellow,
                            modifier = Modifier
                                .padding(10.dp)
                                .size(28.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("CUSTOMER SUPPORT & APPS HUB", style = MaterialTheme.typography.labelSmall, color = ExpressYellow)
                        Text(
                            text = if (isAdmin) "Support Desk (Admin View)" else "24/7 Help & App Guide",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color.White,
                        )
                        Text(
                            text = "Raise order/GPS tickets or see how to separate & download each GGI CART panel.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.85f),
                        )
                    }
                }
            }
        }

        // Tabs
        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = activeTab == 0,
                    onClick = { activeTab = 0; onTabChange(0) },
                    label = { Text("Support (${visibleTickets.size})") },
                    leadingIcon = { Icon(Icons.Rounded.SupportAgent, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = BrandCobalt,
                        selectedLabelColor = Color.White,
                        selectedLeadingIconColor = ExpressYellow,
                    ),
                    modifier = Modifier.testTag("support_tab_tickets"),
                )
                FilterChip(
                    selected = activeTab == 1,
                    onClick = { activeTab = 1; onTabChange(1) },
                    label = { Text(if (openSosCount > 0) "Driver SOS ($openSosCount!)" else "Driver SOS") },
                    leadingIcon = { Icon(Icons.Rounded.Sos, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = HarvestCoral,
                        selectedLabelColor = Color.White,
                        selectedLeadingIconColor = Color.White,
                    ),
                    modifier = Modifier.testTag("support_tab_sos"),
                )
                FilterChip(
                    selected = activeTab == 2,
                    onClick = { activeTab = 2; onTabChange(2) },
                    label = { Text("Apps Guide") },
                    leadingIcon = { Icon(Icons.Rounded.Apps, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = FreshEmerald,
                        selectedLabelColor = Color.White,
                        selectedLeadingIconColor = Color.White,
                    ),
                    modifier = Modifier.testTag("support_tab_guide"),
                )
            }
        }

        if (activeTab == 0) {
            // New Support Ticket Form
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
                            text = "Raise a Support Request",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            SupportCategory.entries.forEach { cat ->
                                FilterChip(
                                    selected = selectedCategory == cat,
                                    onClick = { selectedCategory = cat },
                                    label = { Text(cat.label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = BrandCobaltSoft,
                                        selectedLabelColor = BrandCobalt,
                                    ),
                                )
                            }
                        }
                        OutlinedTextField(
                            value = orderNumber,
                            onValueChange = { orderNumber = it.uppercase().take(20) },
                            label = { Text("Order # (optional)") },
                            placeholder = { Text("e.g., GGI-4821") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = subject,
                            onValueChange = { subject = it.take(100) },
                            label = { Text("Subject") },
                            placeholder = { Text("Short summary of your issue") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("support_subject_input"),
                        )
                        OutlinedTextField(
                            value = message,
                            onValueChange = { message = it.take(600) },
                            label = { Text("Message") },
                            placeholder = { Text("Share details so our team can resolve it fast") },
                            minLines = 3,
                            maxLines = 5,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("support_message_input"),
                        )
                        Button(
                            onClick = {
                                onSubmitTicket(selectedCategory, orderNumber, subject, message) {
                                    orderNumber = ""
                                    subject = ""
                                    message = ""
                                }
                            },
                            enabled = !isBusy && subject.isNotBlank() && message.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = FreshEmerald),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("support_submit_button"),
                        ) {
                            Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(if (isBusy) "Sending..." else "Submit Ticket to Admin Support")
                        }
                    }
                }
            }

            // Live Ticket List
            if (visibleTickets.isEmpty()) {
                item {
                    EmptyStateBlock(
                        icon = Icons.Rounded.SupportAgent,
                        title = "No Support Tickets Yet",
                        message = "Submit a question above to get real-time status updates and replies from the GGI CART Admin Support Desk.",
                    )
                }
            } else {
                items(visibleTickets, key = { it.id }) { ticket ->
                    SupportTicketCard(
                        ticket = ticket,
                        canAdminReply = isAdmin,
                        isBusy = isBusy,
                        onReply = { status, reply -> onAdminReply(ticket.id, status, reply) },
                    )
                }
            }
        } else if (activeTab == 1) {
            item {
                DriverSosEmergencyContent(
                    profile = profile,
                    isAdmin = isAdmin,
                    sosAlerts = sosAlerts,
                    riders = riders,
                    lastGpsFix = lastGpsFix,
                    isBusy = isBusy,
                    onSaveEmergencyContact = onSaveEmergencyContact,
                    onTriggerSos = onTriggerSos,
                    onAdminUpdateSos = onAdminUpdateSos,
                )
            }
        } else {
            // HOW TO SEPARATE, DOWNLOAD & USE EACH PANEL + WORKING LINKS
            item {
                Surface(
                    color = FreshEmeraldSoft,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, FreshEmerald),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Download, contentDescription = null, tint = FreshEmerald)
                            Text(
                                text = "Onboarding & Working App Download Links",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = FreshEmerald,
                            )
                        }
                        Text(
                            text = "1. Open AI Studio Settings → Export APK/AAB (or push to GitHub) to download the complete Android app.\n" +
                                "2. To publish 6 separate standalone apps, build each package ID below with the same Firebase project & Database ID.\n" +
                                "3. Admin can paste direct APK / Play Store links inside Admin → Settings so every onboarded user gets the live download URL automatically.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Button(
                            onClick = onOpenOnboarding,
                            colors = ButtonDefaults.buttonColors(containerColor = BrandCobalt),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("open_onboarding_hub_button"),
                        ) {
                            Icon(Icons.Rounded.Apps, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Open Onboarding & Links Hub")
                        }
                        Button(
                            onClick = { openSafeExternalLink(context, AppLinksCatalog.SHARED_WORKING_APP_URL) },
                            colors = ButtonDefaults.buttonColors(containerColor = FreshEmerald),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("open_shared_working_link_button"),
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Open Shared Working App Link")
                        }
                    }
                }
            }

            items(AppLinksCatalog.apps, key = { "guide_${it.workspace.name}" }) { spec ->
                SeparateAppLinkCard(
                    spec = spec,
                    customUrl = storeConfig.urlFor(spec.workspace),
                    onOpenPanel = { onOpenWorkspace(spec.workspace) },
                )
            }
        }
    }
}

@Composable
private fun PanelGuideCard(
    icon: ImageVector,
    accent: Color,
    title: String,
    packageHint: String,
    steps: String,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Surface(color = accent.copy(alpha = 0.14f), shape = RoundedCornerShape(12.dp)) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier
                        .padding(10.dp)
                        .size(22.dp),
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                Text(packageHint, style = MaterialTheme.typography.labelSmall, color = accent)
                Text(steps, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun SupportTicketCard(
    ticket: SupportTicket,
    canAdminReply: Boolean,
    isBusy: Boolean,
    onReply: (SupportStatus, String) -> Unit,
) {
    val status = ticket.parsedStatus
    val (badgeBg, badgeFg) = when (status) {
        SupportStatus.OPEN -> WarmAmberSoft to WarmAmber
        SupportStatus.IN_PROGRESS -> BrandCobaltSoft to BrandCobalt
        SupportStatus.RESOLVED -> FreshEmeraldSoft to FreshEmerald
    }
    var draftReply by remember(ticket.id, ticket.adminReply) { mutableStateOf(ticket.adminReply) }
    var draftStatus by remember(ticket.id, ticket.status) { mutableStateOf(status) }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, if (status == SupportStatus.OPEN) WarmAmber else MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${ticket.ticketNumber} • ${ticket.parsedCategory.label}",
                        style = MaterialTheme.typography.labelMedium,
                        color = BrandCobalt,
                    )
                    Text(ticket.subject, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                }
                Surface(color = badgeBg, shape = RoundedCornerShape(8.dp)) {
                    Text(
                        text = status.label.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = badgeFg,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            Text(
                text = buildString {
                    append(ticket.userName)
                    if (ticket.orderNumber.isNotBlank()) append(" • Order ${ticket.orderNumber}")
                    if (ticket.userPhone.isNotBlank()) append(" • ${ticket.userPhone}")
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(ticket.message, style = MaterialTheme.typography.bodyMedium)

            if (ticket.adminReply.isNotBlank() && !canAdminReply) {
                Surface(
                    color = FreshEmeraldSoft,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = FreshEmerald, modifier = Modifier.size(16.dp))
                        Column {
                            Text("Admin Support Reply", style = MaterialTheme.typography.labelSmall, color = FreshEmerald)
                            Text(ticket.adminReply, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }

            if (canAdminReply) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    SupportStatus.entries.forEach { target ->
                        FilterChip(
                            selected = draftStatus == target,
                            onClick = { draftStatus = target },
                            label = { Text(target.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = BrandCobaltSoft,
                                selectedLabelColor = BrandCobalt,
                            ),
                        )
                    }
                }
                OutlinedTextField(
                    value = draftReply,
                    onValueChange = { draftReply = it.take(600) },
                    label = { Text("Admin Reply") },
                    placeholder = { Text("Type live update for customer...") },
                    maxLines = 3,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                Button(
                    onClick = { onReply(draftStatus, draftReply) },
                    enabled = !isBusy,
                    colors = ButtonDefaults.buttonColors(containerColor = BrandCobalt),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("admin_reply_ticket_${ticket.id}"),
                ) {
                    Text("Save Reply & Status (${draftStatus.label})")
                }
            }
        }
    }
}
