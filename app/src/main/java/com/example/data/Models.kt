package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class UserRole(val label: String) {
    CUSTOMER("Customer"),
    PICKER("Picker"),
    PARTNER("Partner"),
    DELIVERY("Driver"),
    ADMIN("Admin");

    companion object {
        fun fromRaw(raw: String?): UserRole =
            entries.firstOrNull { it.name == raw } ?: CUSTOMER
    }
}

enum class DriverApprovalStatus(val label: String) {
    NONE("Not Applied"),
    PENDING("Pending Admin"),
    APPROVED("Approved"),
    REJECTED("Rejected");

    companion object {
        fun fromRaw(raw: String?): DriverApprovalStatus =
            entries.firstOrNull { it.name == raw } ?: NONE
    }
}

enum class AppWorkspace(val label: String) {
    CUSTOMER("Shop"),
    PICKER("Pick"),
    DELIVERY("Drive"),
    PARTNER("Sell"),
    SUPPORT("Help"),
    ADMIN("Admin"),
}

enum class SupportCategory(val label: String) {
    ORDER_ISSUE("Order Issue"),
    DELIVERY("Delivery / GPS"),
    PAYMENT_OTP("Payment & OTP"),
    DRIVER_PICKER_APP("Driver / Picker App"),
    OTHER("Other");

    companion object {
        fun fromRaw(raw: String?): SupportCategory =
            entries.firstOrNull { it.name == raw } ?: ORDER_ISSUE
    }
}

enum class SupportStatus(val label: String) {
    OPEN("Open"),
    IN_PROGRESS("In Progress"),
    RESOLVED("Resolved");

    companion object {
        fun fromRaw(raw: String?): SupportStatus =
            entries.firstOrNull { it.name == raw } ?: OPEN
    }
}

enum class ProductCategory(val label: String, val shortLabel: String, val imageKey: String) {
    VEGETABLES("Fresh Vegetables", "Veggies", "vegetables"),
    FRUITS("Seasonal Fruits", "Fruits", "fruits"),
    DAIRY("Milk & Dairy", "Dairy", "dairy"),
    GROCERY("Daily Grocery", "Grocery", "grocery"),
    SNACKS("Snacks & Bakery", "Snacks", "snacks"),
    BEVERAGES("Drinks & Juices", "Drinks", "beverages");

    companion object {
        fun fromRaw(raw: String?): ProductCategory =
            entries.firstOrNull { it.name == raw } ?: GROCERY
    }
}

enum class OrderStatus(val label: String, val stepIndex: Int) {
    PLACED("Placed", 0),
    PICKING("Picking", 1),
    READY_FOR_PICKUP("Ready", 2),
    OUT_FOR_DELIVERY("On Way", 3),
    ARRIVED("10m Arrived", 4),
    DELIVERED("Delivered", 5),
    CANCELLED("Cancelled", -1);

    companion object {
        fun fromRaw(raw: String?): OrderStatus =
            entries.firstOrNull { it.name == raw } ?: PLACED
    }
}

enum class PaymentMethod(val label: String) {
    COD("Cash on Delivery"),
    UPI_PAY_ON_DELIVERY("Online / UPI on Delivery");

    companion object {
        fun fromRaw(raw: String?): PaymentMethod =
            entries.firstOrNull { it.name == raw } ?: COD
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val email: String = "",
    val phone: String = "",
    val role: String = UserRole.CUSTOMER.name,
    val active: Boolean = true,
    val emailVerified: Boolean = false,
    val phoneSaved: Boolean = false,
    val addressLabel: String = "Home",
    val addressLine: String = "",
    val areaName: String = "Indiranagar",
    val landmark: String = "",
    val pinX: Double = 0.52,
    val pinY: Double = 0.44,
    val deliveryOnline: Boolean = false,
    val pickerOnline: Boolean = false,
    val driverApproved: Boolean = false,
    val driverActive: Boolean = true,
    val driverStatus: String = DriverApprovalStatus.NONE.name,
    val vehicleNumber: String = "",
    val driverMistakesToday: Long = 0L,
    val driverMistakeDate: String = "",
    val driverHeld: Boolean = false,
    val driverHoldReason: String = "",
    val driverPendingChargeRs: Double = 0.0,
    val pickerApproved: Boolean = false,
    val pickerActive: Boolean = true,
    val pickerStatus: String = DriverApprovalStatus.NONE.name,
    val pickerShift: String = "",
    val pickerZone: String = "",
    val sellerActive: Boolean = true,
    val customerBlocked: Boolean = false,
    val walletRefundBalance: Double = 0.0,
    val emergencyContactName: String = "",
    val emergencyContactPhone: String = "",
    val driverLat: Double = 0.0,
    val driverLng: Double = 0.0,
    val driverLocUpdatedAt: Timestamp? = null,
    val storeName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val parsedRole: UserRole get() = UserRole.fromRaw(role)
    val parsedDriverStatus: DriverApprovalStatus get() = DriverApprovalStatus.fromRaw(driverStatus)
    val parsedPickerStatus: DriverApprovalStatus get() = DriverApprovalStatus.fromRaw(pickerStatus)
    val hasLiveDriverLocation: Boolean get() = driverLat != 0.0 || driverLng != 0.0
    val canCustomerOrder: Boolean get() = active && !customerBlocked
    val canDriverWork: Boolean get() = active && driverApproved && driverActive && !driverHeld
    val canPickerWork: Boolean get() = active && pickerApproved && pickerActive
    val canSellerList: Boolean get() = active && sellerActive
}

@Keep
@IgnoreExtraProperties
data class SavedAddress(
    @DocumentId val id: String = "",
    val label: String = "Home",
    val addressLine: String = "",
    val areaName: String = "",
    val landmark: String = "",
    val pinX: Double = 0.5,
    val pinY: Double = 0.5,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Product(
    @DocumentId val id: String = "",
    val vendorId: String = "",
    val vendorName: String = "",
    val name: String = "",
    val sku: String = "",
    val photoBase64: String = "",
    val category: String = ProductCategory.GROCERY.name,
    val description: String = "",
    val unit: String = "1 pc",
    val price: Double = 0.0,
    val mrp: Double = 0.0,
    val stock: Long = 0L,
    val imageKey: String = "grocery",
    val active: Boolean = true,
    val featured: Boolean = false,
    val deliveryMinutes: Long = 5L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val parsedCategory: ProductCategory get() = ProductCategory.fromRaw(category)
    val discountPercent: Int
        get() = if (mrp > price && mrp > 0) (((mrp - price) / mrp) * 100).toInt() else 0
}

@Keep
@IgnoreExtraProperties
data class Order(
    @DocumentId val id: String = "",
    val orderNumber: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val addressSummary: String = "",
    val areaName: String = "",
    val pinX: Double = 0.52,
    val pinY: Double = 0.44,
    val destLat: Double = 12.9784,
    val destLng: Double = 77.6408,
    val driverLat: Double = 0.0,
    val driverLng: Double = 0.0,
    val driverDistanceMeters: Long = -1L,
    val driverLocUpdatedAt: Timestamp? = null,
    val vendorIds: List<String> = emptyList(),
    val itemSummaries: List<String> = emptyList(),
    val pickedItems: List<String> = emptyList(),
    val pickerId: String = "",
    val pickerName: String = "",
    val totalItems: Long = 0L,
    val subtotal: Double = 0.0,
    val deliveryFee: Double = 0.0,
    val totalAmount: Double = 0.0,
    val paymentMethod: String = PaymentMethod.COD.name,
    val collectedMethod: String = "",
    val paymentCollected: Boolean = false,
    val otpVerified: Boolean = false,
    val arrivedAtDoor: Boolean = false,
    val deliveryProofPhotoBase64: String = "",
    val issueType: String = "", // "", "DAMAGED", "MISSING"
    val issueItemName: String = "",
    val issueNotes: String = "",
    val issueStatus: String = "", // "", "OPEN", "REFUNDED", "COUPON_ISSUED", "DISMISSED"
    val issueDriverFault: Boolean = false,
    val refundAmount: Double = 0.0,
    val couponCode: String = "",
    val couponAmount: Double = 0.0,
    val adminResolutionNote: String = "",
    val driverMessage: String = "",
    val status: String = OrderStatus.PLACED.name,
    val deliveryPartnerId: String = "",
    val deliveryPartnerName: String = "",
    val deliveryCode: String = "",
    val etaMinutes: Long = 5L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val parsedStatus: OrderStatus get() = OrderStatus.fromRaw(status)
    val parsedPayment: PaymentMethod get() = PaymentMethod.fromRaw(paymentMethod)
    val hasLiveDriverLocation: Boolean get() = driverLat != 0.0 || driverLng != 0.0
    val hasOpenClaim: Boolean get() = issueStatus == "OPEN"
    val hasAnyClaim: Boolean get() = issueType.isNotBlank() || issueStatus.isNotBlank()
}

enum class SosStatus(val label: String) {
    OPEN("SOS Active"),
    ASSISTED("Help Sent"),
    RESOLVED("Resolved");

    companion object {
        fun fromRaw(raw: String?): SosStatus =
            entries.firstOrNull { it.name == raw } ?: OPEN
    }
}

@Keep
@IgnoreExtraProperties
data class SosAlert(
    @DocumentId val id: String = "",
    val alertNumber: String = "",
    val driverId: String = "",
    val driverName: String = "",
    val driverPhone: String = "",
    val vehicleNumber: String = "",
    val message: String = "",
    val lat: Double = 0.0,
    val lng: Double = 0.0,
    val status: String = SosStatus.OPEN.name,
    val adminNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val parsedStatus: SosStatus get() = SosStatus.fromRaw(status)
    val hasLocation: Boolean get() = lat != 0.0 || lng != 0.0
}

@Keep
@IgnoreExtraProperties
data class RiderPresence(
    @DocumentId val id: String = "",
    val driverId: String = "",
    val driverName: String = "",
    val phone: String = "",
    val vehicleNumber: String = "",
    val online: Boolean = false,
    val lat: Double = 0.0,
    val lng: Double = 0.0,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val hasLocation: Boolean get() = lat != 0.0 || lng != 0.0
}

@Keep
@IgnoreExtraProperties
data class SupportTicket(
    @DocumentId val id: String = "",
    val ticketNumber: String = "",
    val userId: String = "",
    val userName: String = "",
    val userEmail: String = "",
    val userPhone: String = "",
    val category: String = SupportCategory.ORDER_ISSUE.name,
    val orderNumber: String = "",
    val subject: String = "",
    val message: String = "",
    val status: String = SupportStatus.OPEN.name,
    val adminReply: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val parsedCategory: SupportCategory get() = SupportCategory.fromRaw(category)
    val parsedStatus: SupportStatus get() = SupportStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class StoreConfig(
    @DocumentId val id: String = "",
    val promoTitle: String = "Fresh in 5 Minutes",
    val promoSubtitle: String = "Farm veggies, chilled milk & seasonal fruits",
    val deliveryMinutes: Long = 5L,
    val deliveryFee: Double = 15.0,
    val freeDeliveryAbove: Double = 199.0,
    val storeOpen: Boolean = true,
    val customerAppUrl: String = "",
    val pickerAppUrl: String = "",
    val driverAppUrl: String = "",
    val partnerAppUrl: String = "",
    val supportAppUrl: String = "",
    val adminAppUrl: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun urlFor(workspace: AppWorkspace): String = when (workspace) {
        AppWorkspace.CUSTOMER -> customerAppUrl
        AppWorkspace.PICKER -> pickerAppUrl
        AppWorkspace.DELIVERY -> driverAppUrl
        AppWorkspace.PARTNER -> partnerAppUrl
        AppWorkspace.SUPPORT -> supportAppUrl
        AppWorkspace.ADMIN -> adminAppUrl
    }
}

data class SeparateAppSpec(
    val workspace: AppWorkspace,
    val title: String,
    val shortTitle: String,
    val packageId: String,
    val summary: String,
    val onboardingChecklist: String,
)

object AppLinksCatalog {
    const val SHARED_WORKING_APP_URL =
        "https://ais-pre-tqwzcqggj6bv2t7lylmuuu-657884209045.asia-east1.run.app"

    val apps = listOf(
        SeparateAppSpec(
            workspace = AppWorkspace.CUSTOMER,
            title = "GGI CART Customer App",
            shortTitle = "Customer",
            packageId = "com.ggicart.customer",
            summary = "Browse groceries, pin address, order in 5 min, track driver GPS, share OTP, upload photo proof & raise claims.",
            onboardingChecklist = "Sign in with Google → Save mobile number → Drag map pin to save delivery address.",
        ),
        SeparateAppSpec(
            workspace = AppWorkspace.PICKER,
            title = "GGI CART Picker App",
            shortTitle = "Picker",
            packageId = "com.ggicart.picker",
            summary = "Register shift & dark-store hub, receive customer orders automatically, scan/tick every product & dispatch to drivers.",
            onboardingChecklist = "Apply in Picker tab → Wait for Admin approval → Toggle Online to receive orders.",
        ),
        SeparateAppSpec(
            workspace = AppWorkspace.DELIVERY,
            title = "GGI CART Driver App",
            shortTitle = "Driver",
            packageId = "com.ggicart.driver",
            summary = "Admin-authorized riders accept picker-ready drops, navigate via Google Maps, notify 10m arrival, verify OTP & collect Cash/Online.",
            onboardingChecklist = "Submit vehicle & mobile → Wait for Admin authorization → Enable Live GPS & go Online.",
        ),
        SeparateAppSpec(
            workspace = AppWorkspace.PARTNER,
            title = "GGI CART Partner Seller App",
            shortTitle = "Partner",
            packageId = "com.ggicart.partner",
            summary = "List vegetables, fruits, milk & groceries with SKU, price, MRP & stock; track incoming partner orders live.",
            onboardingChecklist = "Save your Store Name in Profile → Add products with real photos & stock quantity.",
        ),
        SeparateAppSpec(
            workspace = AppWorkspace.SUPPORT,
            title = "GGI CART Support & SOS App",
            shortTitle = "Support",
            packageId = "com.ggicart.support",
            summary = "24/7 customer support tickets plus Driver Accident SOS (108/112/100/1033 dialers, family contact & nearby online riders).",
            onboardingChecklist = "Save Family Emergency Contact in Driver SOS tab → Raise tickets or dial help anytime.",
        ),
        SeparateAppSpec(
            workspace = AppWorkspace.ADMIN,
            title = "GGI CART Store Admin App",
            shortTitle = "Admin",
            packageId = "com.ggicart.admin",
            summary = "Full control: allow/block users, approve drivers & pickers, live fleet map, SKU inventory scan, refunds/coupons & 2-mistake auto-hold.",
            onboardingChecklist = "Sign in with verified Admin Google account → Configure fees, links & team approvals.",
        ),
    )

    fun resolvedUrl(storeConfig: StoreConfig, workspace: AppWorkspace): String =
        storeConfig.urlFor(workspace).trim().ifBlank { SHARED_WORKING_APP_URL }
}

data class AreaSuggestion(
    val name: String,
    val addressHint: String,
    val pinX: Float,
    val pinY: Float,
    val etaMinutes: Int,
    val lat: Double,
    val lng: Double,
)

object LocationPresets {
    val suggestions = listOf(
        AreaSuggestion("Indiranagar", "100 Feet Road, Near Metro Station", 0.52f, 0.44f, 5, 12.9784, 77.6408),
        AreaSuggestion("Koramangala", "4th Block, Near BDA Complex", 0.36f, 0.68f, 6, 12.9352, 77.6245),
        AreaSuggestion("HSR Layout", "Sector 2, 27th Main Road", 0.66f, 0.72f, 7, 12.9121, 77.6446),
        AreaSuggestion("Whitefield", "ITPL Main Road, Brookefield", 0.80f, 0.30f, 8, 12.9698, 77.7500),
        AreaSuggestion("Jayanagar", "4th Block, Near Cool Joint", 0.24f, 0.50f, 6, 12.9250, 77.5938),
        AreaSuggestion("MG Road", "Church Street, Central Business District", 0.46f, 0.26f, 5, 12.9756, 77.6066),
    )

    fun nearestArea(pinX: Float, pinY: Float): AreaSuggestion =
        suggestions.minByOrNull { suggestion ->
            val dx = suggestion.pinX - pinX
            val dy = suggestion.pinY - pinY
            dx * dx + dy * dy
        } ?: suggestions.first()

    fun coordinatesForPin(pinX: Float, pinY: Float): Pair<Double, Double> {
        val lat = 13.02 - (pinY.coerceIn(0f, 1f) * 0.14)
        val lng = 77.56 + (pinX.coerceIn(0f, 1f) * 0.22)
        return lat to lng
    }

    fun haversineMeters(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Long {
        val earthRadius = 6_371_000.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLng = Math.toRadians(lng2 - lng1)
        val a = kotlin.math.sin(dLat / 2) * kotlin.math.sin(dLat / 2) +
            kotlin.math.cos(Math.toRadians(lat1)) * kotlin.math.cos(Math.toRadians(lat2)) *
            kotlin.math.sin(dLng / 2) * kotlin.math.sin(dLng / 2)
        val c = 2 * kotlin.math.atan2(kotlin.math.sqrt(a), kotlin.math.sqrt(1 - a))
        return (earthRadius * c).toLong().coerceAtLeast(0L)
    }

    fun formatDistance(meters: Long): String = when {
        meters < 0L -> "Waiting for GPS"
        meters < 1000L -> "$meters m"
        else -> String.format(java.util.Locale.US, "%.2f km", meters / 1000.0)
    }
}

data class CartEntry(
    val product: Product,
    val quantity: Int,
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
