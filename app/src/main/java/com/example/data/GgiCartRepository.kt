package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.random.Random

class GgiCartRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to continue.")

    private fun isCurrentUserAdmin(): Boolean =
        auth.currentUser.isBootstrappedAdmin()

    private fun <T> Flow<T>.logAndRethrow(operation: OperationType, path: String, expectedUid: String): Flow<T> =
        catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val exceptionToLog = firestoreError ?: (error as? Exception)
            if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
                handleFirestoreError(exceptionToLog, operation, path)
            }
            throw error
        }

    // --- USER PROFILE & ADDRESSES ---

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .logAndRethrow(OperationType.GET, path, userId)
        )
    }

    fun observeAllUsers(adminUid: String): Flow<List<UserProfile>> = flow {
        val path = "users"
        emitAll(
            db.collection("users")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(OperationType.LIST, path, adminUid)
        )
    }

    fun observeSavedAddresses(userId: String): Flow<List<SavedAddress>> = flow {
        val path = "users/$userId/addresses"
        emitAll(
            db.collection("users").document(userId).collection("addresses")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(SavedAddress::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .logAndRethrow(OperationType.LIST, path, userId)
        )
    }

    suspend fun ensureUserProfile(): Result<Unit> {
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("Not signed in"))
        val uid = user.uid
        val path = "users/$uid"
        return try {
            val docRef = db.collection("users").document(uid)
            val snapshot = docRef.get().await()
            if (!snapshot.exists()) {
                val safeName = (user.displayName?.takeIf { it.isNotBlank() } ?: "GGI Member").take(80)
                val isAdmin = user.isBootstrappedAdmin()
                val payload = mapOf(
                    "userId" to uid,
                    "name" to safeName,
                    "email" to (user.email ?: "").take(120),
                    "phone" to "",
                    "role" to if (isAdmin) UserRole.ADMIN.name else UserRole.CUSTOMER.name,
                    "active" to true,
                    "emailVerified" to user.isEmailVerified,
                    "phoneSaved" to false,
                    "addressLabel" to "Home",
                    "addressLine" to "",
                    "areaName" to "Indiranagar",
                    "landmark" to "",
                    "pinX" to 0.52,
                    "pinY" to 0.44,
                    "deliveryOnline" to false,
                    "pickerOnline" to false,
                    "driverApproved" to isAdmin,
                    "driverActive" to true,
                    "driverStatus" to if (isAdmin) DriverApprovalStatus.APPROVED.name else DriverApprovalStatus.NONE.name,
                    "vehicleNumber" to "",
                    "driverMistakesToday" to 0L,
                    "driverMistakeDate" to "",
                    "driverHeld" to false,
                    "driverHoldReason" to "",
                    "driverPendingChargeRs" to 0.0,
                    "pickerApproved" to isAdmin,
                    "pickerActive" to true,
                    "pickerStatus" to if (isAdmin) DriverApprovalStatus.APPROVED.name else DriverApprovalStatus.NONE.name,
                    "pickerShift" to if (isAdmin) "Full Day" else "",
                    "pickerZone" to if (isAdmin) "Indiranagar Hub" else "",
                    "sellerActive" to true,
                    "customerBlocked" to false,
                    "walletRefundBalance" to 0.0,
                    "emergencyContactName" to "",
                    "emergencyContactPhone" to "",
                    "driverLat" to 0.0,
                    "driverLng" to 0.0,
                    "storeName" to "$safeName Fresh Store".take(80),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfileDetails(name: String, phone: String, storeName: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val cleanName = name.trim().take(80)
            require(cleanName.isNotEmpty()) { "Name cannot be empty" }
            val cleanPhone = phone.trim().filter { it.isDigit() || it == '+' }.take(20)
            val cleanStore = storeName.trim().take(80)
            db.collection("users").document(uid).update(
                mapOf(
                    "name" to cleanName,
                    "phone" to cleanPhone,
                    "phoneSaved" to (cleanPhone.count { it.isDigit() } >= 10),
                    "storeName" to cleanStore,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun savePinnedAddress(
        label: String,
        addressLine: String,
        areaName: String,
        landmark: String,
        pinX: Double,
        pinY: Double,
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val userPath = "users/$uid"
        return try {
            val cleanLabel = label.trim().ifBlank { "Home" }.take(30)
            val cleanLine = addressLine.trim().take(200)
            val cleanArea = areaName.trim().ifBlank { "Indiranagar" }.take(80)
            val cleanLandmark = landmark.trim().take(100)
            require(cleanLine.isNotEmpty()) { "Please enter your flat / street address" }
            val clampedX = pinX.coerceIn(0.0, 1.0)
            val clampedY = pinY.coerceIn(0.0, 1.0)

            val batch = db.batch()
            val userRef = db.collection("users").document(uid)
            batch.update(
                userRef,
                mapOf(
                    "addressLabel" to cleanLabel,
                    "addressLine" to cleanLine,
                    "areaName" to cleanArea,
                    "landmark" to cleanLandmark,
                    "pinX" to clampedX,
                    "pinY" to clampedY,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            val addrRef = userRef.collection("addresses").document()
            batch.set(
                addrRef,
                mapOf(
                    "label" to cleanLabel,
                    "addressLine" to cleanLine,
                    "areaName" to cleanArea,
                    "landmark" to cleanLandmark,
                    "pinX" to clampedX,
                    "pinY" to clampedY,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, userPath)
            Result.failure(e)
        }
    }

    suspend fun toggleDeliveryOnline(online: Boolean, profile: UserProfile? = null): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val batch = db.batch()
            batch.update(
                db.collection("users").document(uid),
                mapOf("deliveryOnline" to online, "updatedAt" to FieldValue.serverTimestamp())
            )
            batch.set(
                db.collection("riderPresence").document(uid),
                mapOf(
                    "driverId" to uid,
                    "driverName" to (profile?.name?.ifBlank { "GGI Rider" } ?: "GGI Rider").take(80),
                    "phone" to (profile?.phone ?: "").take(20),
                    "vehicleNumber" to (profile?.vehicleNumber ?: "").take(30),
                    "online" to online,
                    "lat" to (profile?.driverLat ?: 0.0),
                    "lng" to (profile?.driverLng ?: 0.0),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun updateEmergencyContact(name: String, phone: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val cleanName = name.trim().take(80)
            val cleanPhone = phone.trim().filter { it.isDigit() || it == '+' }.take(20)
            require(cleanName.isNotEmpty()) { "Enter family contact name" }
            require(cleanPhone.count { it.isDigit() } >= 10) { "Enter a valid 10-digit emergency number" }
            db.collection("users").document(uid).update(
                mapOf(
                    "emergencyContactName" to cleanName,
                    "emergencyContactPhone" to cleanPhone,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun togglePickerOnline(online: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            db.collection("users").document(uid).update(
                mapOf("pickerOnline" to online, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun applyAsDriver(vehicleNumber: String, phone: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val cleanVehicle = vehicleNumber.trim().uppercase().take(30)
            val cleanPhone = phone.trim().filter { it.isDigit() || it == '+' }.take(20)
            require(cleanVehicle.length >= 4) { "Enter a valid vehicle number (e.g., KA-01-AB-1234)" }
            db.collection("users").document(uid).update(
                mapOf(
                    "driverStatus" to DriverApprovalStatus.PENDING.name,
                    "vehicleNumber" to cleanVehicle,
                    "phone" to cleanPhone,
                    "phoneSaved" to (cleanPhone.count { it.isDigit() } >= 10),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun applyAsPicker(shift: String, zone: String, phone: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val cleanShift = shift.trim().ifBlank { "Morning" }.take(40)
            val cleanZone = zone.trim().ifBlank { "Indiranagar Hub" }.take(60)
            val cleanPhone = phone.trim().filter { it.isDigit() || it == '+' }.take(20)
            require(cleanPhone.count { it.isDigit() } >= 10) { "Enter a valid 10-digit mobile number" }
            db.collection("users").document(uid).update(
                mapOf(
                    "pickerStatus" to DriverApprovalStatus.PENDING.name,
                    "pickerShift" to cleanShift,
                    "pickerZone" to cleanZone,
                    "phone" to cleanPhone,
                    "phoneSaved" to true,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun updateDriverLiveLocation(
        activeOrders: List<Order>,
        lat: Double,
        lng: Double,
        profile: UserProfile? = null,
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val clampedLat = lat.coerceIn(-90.0, 90.0)
            val clampedLng = lng.coerceIn(-180.0, 180.0)
            val batch = db.batch()
            batch.update(
                db.collection("users").document(uid),
                mapOf(
                    "driverLat" to clampedLat,
                    "driverLng" to clampedLng,
                    "driverLocUpdatedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.set(
                db.collection("riderPresence").document(uid),
                mapOf(
                    "driverId" to uid,
                    "driverName" to (profile?.name?.ifBlank { "GGI Rider" } ?: "GGI Rider").take(80),
                    "phone" to (profile?.phone ?: "").take(20),
                    "vehicleNumber" to (profile?.vehicleNumber ?: "").take(30),
                    "online" to (profile?.deliveryOnline ?: true),
                    "lat" to clampedLat,
                    "lng" to clampedLng,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            activeOrders.forEach { order ->
                val dist = LocationPresets.haversineMeters(clampedLat, clampedLng, order.destLat, order.destLng)
                    .coerceIn(0L, 500_000L)
                val eta = when {
                    dist <= 50L -> 0L
                    dist <= 500L -> 1L
                    dist <= 1500L -> 2L
                    dist <= 3000L -> 4L
                    else -> ((dist / 500L) + 1L).coerceIn(5L, 60L)
                }
                batch.update(
                    db.collection("orders").document(order.id),
                    mapOf(
                        "driverLat" to clampedLat,
                        "driverLng" to clampedLng,
                        "driverDistanceMeters" to dist,
                        "driverLocUpdatedAt" to FieldValue.serverTimestamp(),
                        "etaMinutes" to if (order.parsedStatus == OrderStatus.ARRIVED) 0L else eta,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun deleteSavedAddress(addressId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid/addresses/$addressId"
        return try {
            db.collection("users").document(uid).collection("addresses").document(addressId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- ADMIN USER & DRIVER APPROVAL CONTROLS ---

    suspend fun adminSetUserActive(targetUserId: String, active: Boolean): Result<Unit> =
        try {
            requireUserId()
            db.collection("users").document(targetUserId).update(
                mapOf("active" to active, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$targetUserId")
            Result.failure(e)
        }

    suspend fun adminSetUserRole(targetUserId: String, role: UserRole): Result<Unit> =
        try {
            requireUserId()
            db.collection("users").document(targetUserId).update(
                mapOf("role" to role.name, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$targetUserId")
            Result.failure(e)
        }

    suspend fun adminSetDriverApproval(
        targetUserId: String,
        approved: Boolean,
        status: DriverApprovalStatus,
    ): Result<Unit> =
        try {
            requireUserId()
            val updateMap = mutableMapOf<String, Any>(
                "driverApproved" to approved,
                "driverStatus" to status.name,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (approved) updateMap["role"] = UserRole.DELIVERY.name
            db.collection("users").document(targetUserId).update(updateMap).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$targetUserId")
            Result.failure(e)
        }

    suspend fun adminSetPickerApproval(
        targetUserId: String,
        approved: Boolean,
        status: DriverApprovalStatus,
    ): Result<Unit> =
        try {
            requireUserId()
            val updateMap = mutableMapOf<String, Any>(
                "pickerApproved" to approved,
                "pickerStatus" to status.name,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (approved) updateMap["role"] = UserRole.PICKER.name
            db.collection("users").document(targetUserId).update(updateMap).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$targetUserId")
            Result.failure(e)
        }

    suspend fun adminSetCustomerBlocked(targetUserId: String, blocked: Boolean): Result<Unit> =
        try {
            requireUserId()
            db.collection("users").document(targetUserId).update(
                mapOf("customerBlocked" to blocked, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$targetUserId")
            Result.failure(e)
        }

    suspend fun adminSetDriverActive(targetUserId: String, active: Boolean): Result<Unit> =
        try {
            requireUserId()
            db.collection("users").document(targetUserId).update(
                mapOf("driverActive" to active, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$targetUserId")
            Result.failure(e)
        }

    suspend fun adminSetPickerActive(targetUserId: String, active: Boolean): Result<Unit> =
        try {
            requireUserId()
            db.collection("users").document(targetUserId).update(
                mapOf("pickerActive" to active, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$targetUserId")
            Result.failure(e)
        }

    suspend fun adminSetSellerActive(targetUserId: String, active: Boolean): Result<Unit> =
        try {
            requireUserId()
            db.collection("users").document(targetUserId).update(
                mapOf("sellerActive" to active, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$targetUserId")
            Result.failure(e)
        }

    suspend fun adminCollectDriverChargeAndReactivate(
        targetUserId: String,
        collectedAmountRs: Double,
    ): Result<Unit> =
        try {
            requireUserId()
            val userRef = db.collection("users").document(targetUserId)
            val snap = userRef.get().await()
            val currentDue = snap.getDouble("driverPendingChargeRs") ?: 0.0
            val newDue = (currentDue - collectedAmountRs.coerceAtLeast(0.0)).coerceAtLeast(0.0)
            val clearHold = newDue <= 0.0
            val updates = mutableMapOf<String, Any>(
                "driverPendingChargeRs" to newDue,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (clearHold) {
                updates["driverHeld"] = false
                updates["driverHoldReason"] = ""
                updates["driverActive"] = true
                updates["driverMistakesToday"] = 0L
            }
            userRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$targetUserId")
            Result.failure(e)
        }

    // --- PRODUCTS ---

    fun observeProducts(currentUid: String): Flow<List<Product>> = flow {
        val path = "products"
        emitAll(
            db.collection("products")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Product::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareByDescending<Product> { it.featured }
                                .thenByDescending { it.createdAt?.seconds ?: 0L }
                        )
                }
                .logAndRethrow(OperationType.LIST, path, currentUid)
        )
    }

    suspend fun createProduct(
        vendorName: String,
        name: String,
        category: ProductCategory,
        description: String,
        unit: String,
        price: Double,
        mrp: Double,
        stock: Long,
        imageKey: String,
        deliveryMinutes: Long,
        featured: Boolean = false,
        sku: String = "",
        photoBase64: String = "",
    ): Result<Unit> =
        try {
            val uid = requireUserId()
            val cleanName = name.trim().take(80)
            require(cleanName.isNotEmpty()) { "Product name is required" }
            val safeMrp = maxOf(price, mrp).coerceIn(0.0, 50000.0)
            val cleanSku = sku.trim().uppercase().take(40)
            val payload = mutableMapOf<String, Any>(
                "vendorId" to uid,
                "vendorName" to vendorName.trim().ifBlank { "GGI Partner Store" }.take(80),
                "name" to cleanName,
                "sku" to cleanSku,
                "category" to category.name,
                "description" to description.trim().take(300),
                "unit" to unit.trim().ifBlank { "1 pc" }.take(30),
                "price" to price.coerceIn(0.0, 50000.0),
                "mrp" to safeMrp,
                "stock" to stock.coerceIn(0L, 100000L),
                "imageKey" to imageKey.trim().ifBlank { category.imageKey }.take(40),
                "active" to true,
                "featured" to (if (isCurrentUserAdmin()) featured else false),
                "deliveryMinutes" to deliveryMinutes.coerceIn(1L, 120L),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (photoBase64.isNotBlank() && photoBase64.length <= 150000) {
                payload["photoBase64"] = photoBase64
            }
            db.collection("products").document().set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "products")
            Result.failure(e)
        }

    suspend fun updateProductListing(
        productId: String,
        name: String,
        price: Double,
        mrp: Double,
        stock: Long,
        active: Boolean,
        unit: String,
        sku: String = "",
        photoBase64: String? = null,
    ): Result<Unit> =
        try {
            requireUserId()
            val cleanName = name.trim().take(80)
            require(cleanName.isNotEmpty()) { "Product name cannot be empty" }
            val safePrice = price.coerceIn(0.0, 50000.0)
            val updates = mutableMapOf<String, Any>(
                "name" to cleanName,
                "price" to safePrice,
                "mrp" to maxOf(safePrice, mrp).coerceIn(0.0, 50000.0),
                "stock" to stock.coerceIn(0L, 100000L),
                "active" to active,
                "unit" to unit.trim().ifBlank { "1 pc" }.take(30),
                "sku" to sku.trim().uppercase().take(40),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (photoBase64 != null && photoBase64.length <= 150000) {
                updates["photoBase64"] = photoBase64
            }
            db.collection("products").document(productId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "products/$productId")
            Result.failure(e)
        }

    suspend fun restockProductInventory(
        productId: String,
        newStock: Long,
        sku: String? = null,
        photoBase64: String? = null,
    ): Result<Unit> =
        try {
            requireUserId()
            val updates = mutableMapOf<String, Any>(
                "stock" to newStock.coerceIn(0L, 100000L),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (!sku.isNullOrBlank()) updates["sku"] = sku.trim().uppercase().take(40)
            if (!photoBase64.isNullOrBlank() && photoBase64.length <= 150000) {
                updates["photoBase64"] = photoBase64
            }
            db.collection("products").document(productId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "products/$productId")
            Result.failure(e)
        }

    suspend fun toggleProductActive(productId: String, active: Boolean): Result<Unit> =
        try {
            requireUserId()
            db.collection("products").document(productId).update(
                mapOf("active" to active, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "products/$productId")
            Result.failure(e)
        }

    suspend fun adminToggleProductFeatured(productId: String, featured: Boolean): Result<Unit> =
        try {
            requireUserId()
            db.collection("products").document(productId).update(
                mapOf("featured" to featured, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "products/$productId")
            Result.failure(e)
        }

    suspend fun deleteProduct(productId: String): Result<Unit> =
        try {
            requireUserId()
            db.collection("products").document(productId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "products/$productId")
            Result.failure(e)
        }

    suspend fun seedStarterCatalog(vendorName: String, deliveryMinutes: Long): Result<Int> =
        try {
            val uid = requireUserId()
            val canFeature = isCurrentUserAdmin()
            val batch = db.batch()
            val cleanVendor = vendorName.trim().ifBlank { "GGI Farm Fresh" }.take(80)
            StarterCatalog.items.forEach { spec ->
                batch.set(
                    db.collection("products").document(),
                    mapOf(
                        "vendorId" to uid,
                        "vendorName" to cleanVendor,
                        "name" to spec.name,
                        "category" to spec.category.name,
                        "description" to spec.description,
                        "unit" to spec.unit,
                        "price" to spec.price,
                        "mrp" to spec.mrp,
                        "stock" to spec.stock,
                        "imageKey" to spec.imageKey,
                        "active" to true,
                        "featured" to (canFeature && spec.featured),
                        "deliveryMinutes" to deliveryMinutes.coerceIn(1L, 60L),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }
            batch.commit().await()
            Result.success(StarterCatalog.items.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "products")
            Result.failure(e)
        }

    // --- ORDERS (CUSTOMER -> STORE ADMIN & ONLINE PICKER -> APPROVED DRIVER -> DELIVERED) ---

    fun observeCustomerOrders(customerUid: String): Flow<List<Order>> = flow {
        emitAll(
            db.collection("orders")
                .whereEqualTo("customerId", customerUid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Order::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(OperationType.LIST, "orders", customerUid)
        )
    }

    fun observePickerQueueOrders(pickerUid: String): Flow<List<Order>> = flow {
        emitAll(
            db.collection("orders")
                .whereIn("status", listOf(OrderStatus.PLACED.name, OrderStatus.PICKING.name))
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Order::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(OperationType.LIST, "orders", pickerUid)
        )
    }

    fun observePartnerOrders(vendorUid: String): Flow<List<Order>> = flow {
        emitAll(
            db.collection("orders")
                .whereArrayContains("vendorIds", vendorUid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Order::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(OperationType.LIST, "orders", vendorUid)
        )
    }

    fun observeReadyForPickupOrders(driverUid: String): Flow<List<Order>> = flow {
        emitAll(
            db.collection("orders")
                .whereEqualTo("status", OrderStatus.READY_FOR_PICKUP.name)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Order::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .logAndRethrow(OperationType.LIST, "orders", driverUid)
        )
    }

    fun observeDriverOrders(driverUid: String): Flow<List<Order>> = flow {
        emitAll(
            db.collection("orders")
                .whereEqualTo("deliveryPartnerId", driverUid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Order::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .logAndRethrow(OperationType.LIST, "orders", driverUid)
        )
    }

    fun observeAllOrdersAdmin(adminUid: String): Flow<List<Order>> = flow {
        emitAll(
            db.collection("orders")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Order::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(OperationType.LIST, "orders", adminUid)
        )
    }

    suspend fun placeOrder(
        profile: UserProfile,
        cartEntries: List<CartEntry>,
        paymentMethod: PaymentMethod,
        storeConfig: StoreConfig,
    ): Result<String> =
        try {
            val uid = requireUserId()
            require(profile.canCustomerOrder) {
                if (profile.customerBlocked) "Your account has been blocked by Admin."
                else "Your account is currently deactivated by Admin."
            }
            require(cartEntries.isNotEmpty()) { "Your cart is empty." }

            val addressSummary = buildString {
                append(profile.addressLine.ifBlank { profile.areaName.ifBlank { "Selected Pin Location" } })
                if (profile.landmark.isNotBlank()) append(", ${profile.landmark}")
                if (profile.areaName.isNotBlank() && !profile.addressLine.contains(profile.areaName, ignoreCase = true)) {
                    append(", ${profile.areaName}")
                }
            }.take(250)

            val (lat, lng) = LocationPresets.coordinatesForPin(profile.pinX.toFloat(), profile.pinY.toFloat())
            val subtotal = cartEntries.sumOf { it.product.price * it.quantity }
            val deliveryFee = if (subtotal >= storeConfig.freeDeliveryAbove) 0.0 else storeConfig.deliveryFee
            val totalAmount = subtotal + deliveryFee
            val totalItems = cartEntries.sumOf { it.quantity }.toLong().coerceIn(1L, 200L)
            val vendorIds = cartEntries.map { it.product.vendorId }.filter { it.isNotBlank() }.distinct().take(20)
                .ifEmpty { listOf(uid) }
            val itemSummaries = cartEntries.take(30).map { entry ->
                "${entry.quantity}x ${entry.product.name} • ₹${(entry.product.price * entry.quantity).toInt()}".take(120)
            }
            val code = Random.nextInt(1000, 9999).toString()
            val orderNumber = "GGI-$code"

            db.collection("orders").document().set(
                mapOf(
                    "orderNumber" to orderNumber,
                    "customerId" to uid,
                    "customerName" to profile.name.ifBlank { "GGI Customer" }.take(80),
                    "customerPhone" to profile.phone.take(20),
                    "addressSummary" to addressSummary,
                    "areaName" to profile.areaName.ifBlank { "Indiranagar" }.take(80),
                    "pinX" to profile.pinX.coerceIn(0.0, 1.0),
                    "pinY" to profile.pinY.coerceIn(0.0, 1.0),
                    "destLat" to lat,
                    "destLng" to lng,
                    "driverLat" to 0.0,
                    "driverLng" to 0.0,
                    "driverDistanceMeters" to -1L,
                    "vendorIds" to vendorIds,
                    "itemSummaries" to itemSummaries,
                    "pickedItems" to emptyList<String>(),
                    "pickerId" to "",
                    "pickerName" to "",
                    "totalItems" to totalItems,
                    "subtotal" to subtotal,
                    "deliveryFee" to deliveryFee,
                    "totalAmount" to totalAmount,
                    "paymentMethod" to paymentMethod.name,
                    "collectedMethod" to "",
                    "paymentCollected" to false,
                    "otpVerified" to false,
                    "arrivedAtDoor" to false,
                    "driverMessage" to "",
                    "status" to OrderStatus.PLACED.name,
                    "deliveryPartnerId" to "",
                    "deliveryPartnerName" to "",
                    "deliveryCode" to code,
                    "etaMinutes" to storeConfig.deliveryMinutes.coerceIn(1L, 180L),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(orderNumber)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "orders")
            Result.failure(e)
        }

    suspend fun cancelOrderByCustomer(orderId: String): Result<Unit> =
        try {
            requireUserId()
            db.collection("orders").document(orderId).update(
                mapOf("status" to OrderStatus.CANCELLED.name, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "orders/$orderId")
            Result.failure(e)
        }

    // --- PICKER ACTIONS ---

    suspend fun pickerUpdateChecklist(
        orderId: String,
        pickerName: String,
        pickedItems: List<String>,
        markReady: Boolean,
    ): Result<Unit> =
        try {
            val uid = requireUserId()
            val nextStatus = if (markReady) OrderStatus.READY_FOR_PICKUP else OrderStatus.PICKING
            val eta = if (markReady) 3L else 4L
            db.collection("orders").document(orderId).update(
                mapOf(
                    "status" to nextStatus.name,
                    "pickerId" to uid,
                    "pickerName" to pickerName.ifBlank { "Online Picker" }.take(80),
                    "pickedItems" to pickedItems.distinct().take(30),
                    "etaMinutes" to eta,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "orders/$orderId")
            Result.failure(e)
        }

    // --- ADMIN-AUTHORIZED DRIVER ACTIONS ---

    suspend fun acceptOrderForDelivery(orderId: String, driverName: String): Result<Unit> =
        try {
            val uid = requireUserId()
            db.collection("orders").document(orderId).update(
                mapOf(
                    "deliveryPartnerId" to uid,
                    "deliveryPartnerName" to driverName.ifBlank { "GGI Driver" }.take(80),
                    "status" to OrderStatus.OUT_FOR_DELIVERY.name,
                    "etaMinutes" to 3L,
                    "driverMessage" to "Driver picked up your bag & navigating via Google Maps.",
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "orders/$orderId")
            Result.failure(e)
        }

    suspend fun driverMarkArrived(orderId: String, message: String): Result<Unit> =
        try {
            requireUserId()
            db.collection("orders").document(orderId).update(
                mapOf(
                    "status" to OrderStatus.ARRIVED.name,
                    "arrivedAtDoor" to true,
                    "etaMinutes" to 0L,
                    "driverMessage" to message.ifBlank {
                        "Van reached (~10 mtrs from your location). Please share your 4-digit OTP!"
                    }.take(200),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "orders/$orderId")
            Result.failure(e)
        }

    suspend fun driverSendCustomerMessage(orderId: String, message: String): Result<Unit> =
        try {
            requireUserId()
            db.collection("orders").document(orderId).update(
                mapOf(
                    "driverMessage" to message.trim().take(200),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "orders/$orderId")
            Result.failure(e)
        }

    suspend fun driverCompleteDeliveryWithOtpAndPayment(
        orderId: String,
        collectedMethod: String, // "CASH" or "ONLINE"
    ): Result<Unit> =
        try {
            requireUserId()
            val safeMethod = if (collectedMethod == "ONLINE") "ONLINE" else "CASH"
            db.collection("orders").document(orderId).update(
                mapOf(
                    "status" to OrderStatus.DELIVERED.name,
                    "otpVerified" to true,
                    "paymentCollected" to true,
                    "collectedMethod" to safeMethod,
                    "etaMinutes" to 0L,
                    "driverMessage" to "Delivered after OTP check. Payment collected ($safeMethod).",
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "orders/$orderId")
            Result.failure(e)
        }

    suspend fun adminUpdateOrderStatus(orderId: String, status: OrderStatus, etaMinutes: Long): Result<Unit> =
        try {
            requireUserId()
            db.collection("orders").document(orderId).update(
                mapOf(
                    "status" to status.name,
                    "etaMinutes" to etaMinutes.coerceIn(0L, 180L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "orders/$orderId")
            Result.failure(e)
        }

    // --- POST-DELIVERY PHOTO PROOF, DAMAGE/MISSING CLAIMS & DRIVER 2-MISTAKE AUTO-HOLD ---

    suspend fun submitDeliveryProofAndIssue(
        orderId: String,
        photoBase64: String,
        issueType: String, // "", "DAMAGED", "MISSING"
        itemName: String,
        notes: String,
    ): Result<Unit> =
        try {
            requireUserId()
            require(photoBase64.length <= 150000) { "Photo is too large — try retaking." }
            val updates = mutableMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (photoBase64.isNotBlank()) updates["deliveryProofPhotoBase64"] = photoBase64
            if (issueType in listOf("DAMAGED", "MISSING")) {
                updates["issueType"] = issueType
                updates["issueItemName"] = itemName.trim().take(120)
                updates["issueNotes"] = notes.trim().take(500)
                updates["issueStatus"] = "OPEN"
            }
            db.collection("orders").document(orderId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "orders/$orderId")
            Result.failure(e)
        }

    suspend fun adminResolveOrderClaim(
        order: Order,
        resolutionStatus: String, // "REFUNDED", "COUPON_ISSUED", "DISMISSED"
        refundRs: Double,
        couponCode: String,
        couponRs: Double,
        driverFault: Boolean,
        driverChargeRs: Double,
        note: String,
    ): Result<String> =
        try {
            requireUserId()
            val today = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())
            val safeRefund = if (resolutionStatus == "REFUNDED") refundRs.coerceIn(0.0, 500000.0) else 0.0
            val safeCouponRs = if (resolutionStatus == "COUPON_ISSUED") couponRs.coerceIn(0.0, 500000.0) else 0.0
            val safeCouponCode = if (resolutionStatus == "COUPON_ISSUED") {
                couponCode.trim().uppercase().ifBlank { "GGI${Random.nextInt(100, 999)}" }.take(40)
            } else ""

            val batch = db.batch()
            batch.update(
                db.collection("orders").document(order.id),
                mapOf(
                    "issueStatus" to resolutionStatus,
                    "issueDriverFault" to driverFault,
                    "refundAmount" to safeRefund,
                    "couponCode" to safeCouponCode,
                    "couponAmount" to safeCouponRs,
                    "adminResolutionNote" to note.trim().take(300),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )

            // Credit customer refund wallet balance if refund issued
            if (safeRefund > 0.0 && order.customerId.isNotBlank()) {
                val custRef = db.collection("users").document(order.customerId)
                val custSnap = custRef.get().await()
                if (custSnap.exists()) {
                    val prevWallet = custSnap.getDouble("walletRefundBalance") ?: 0.0
                    batch.update(
                        custRef,
                        mapOf(
                            "walletRefundBalance" to (prevWallet + safeRefund).coerceIn(0.0, 500000.0),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                }
            }

            // Apply Driver Fault rule: 2 mistakes same day -> AUTO HOLD + pending product charge Rs
            var autoHeldMsg = ""
            if (driverFault && order.deliveryPartnerId.isNotBlank()) {
                val drvRef = db.collection("users").document(order.deliveryPartnerId)
                val drvSnap = drvRef.get().await()
                if (drvSnap.exists()) {
                    val prevDate = drvSnap.getString("driverMistakeDate").orEmpty()
                    val prevCount = if (prevDate == today) drvSnap.getLong("driverMistakesToday") ?: 0L else 0L
                    val nextCount = prevCount + 1L
                    val prevDue = drvSnap.getDouble("driverPendingChargeRs") ?: 0.0
                    val nextDue = (prevDue + driverChargeRs.coerceAtLeast(0.0)).coerceIn(0.0, 500000.0)
                    val shouldHold = nextCount >= 2L
                    val updates = mutableMapOf<String, Any>(
                        "driverMistakeDate" to today,
                        "driverMistakesToday" to nextCount,
                        "driverPendingChargeRs" to nextDue,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                    if (shouldHold) {
                        updates["driverHeld"] = true
                        updates["driverActive"] = false
                        updates["driverHoldReason"] = "$nextCount damage/missing mistakes on $today. Pay ₹${nextDue.toInt()} product charge to reactivate."
                        autoHeldMsg = " Driver AUTO-HELD ($nextCount mistakes today, ₹${nextDue.toInt()} charge due)."
                    } else {
                        autoHeldMsg = " Driver mistake recorded ($nextCount/2 today, ₹${nextDue.toInt()} due)."
                    }
                    batch.update(drvRef, updates)
                }
            }

            batch.commit().await()
            val summary = when (resolutionStatus) {
                "REFUNDED" -> "Refund ₹${safeRefund.toInt()} issued.$autoHeldMsg"
                "COUPON_ISSUED" -> "Coupon $safeCouponCode (₹${safeCouponRs.toInt()}) issued.$autoHeldMsg"
                else -> "Claim dismissed.$autoHeldMsg"
            }
            Result.success(summary)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "orders/${order.id}")
            Result.failure(e)
        }

    // --- DRIVER SOS ACCIDENT ALERTS & NEARBY RIDER PRESENCE ---

    fun observeSosAlerts(currentUid: String): Flow<List<SosAlert>> = flow {
        emitAll(
            db.collection("sosAlerts")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(SosAlert::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(OperationType.LIST, "sosAlerts", currentUid)
        )
    }

    fun observeRiderPresence(currentUid: String): Flow<List<RiderPresence>> = flow {
        emitAll(
            db.collection("riderPresence")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(RiderPresence::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.online }
                }
                .logAndRethrow(OperationType.LIST, "riderPresence", currentUid)
        )
    }

    suspend fun createSosAlert(
        profile: UserProfile?,
        message: String,
        lat: Double,
        lng: Double,
    ): Result<String> =
        try {
            val uid = requireUserId()
            val alertNumber = "SOS-${Random.nextInt(1000, 9999)}"
            val cleanMsg = message.trim().ifBlank { "Emergency accident alert! Please call ambulance / nearby rider immediately." }.take(400)
            db.collection("sosAlerts").document().set(
                mapOf(
                    "alertNumber" to alertNumber,
                    "driverId" to uid,
                    "driverName" to (profile?.name?.ifBlank { "GGI Rider" } ?: "GGI Rider").take(80),
                    "driverPhone" to (profile?.phone ?: "").take(20),
                    "vehicleNumber" to (profile?.vehicleNumber ?: "").take(30),
                    "message" to cleanMsg,
                    "lat" to lat.coerceIn(-90.0, 90.0),
                    "lng" to lng.coerceIn(-180.0, 180.0),
                    "status" to SosStatus.OPEN.name,
                    "adminNote" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(alertNumber)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "sosAlerts")
            Result.failure(e)
        }

    suspend fun adminUpdateSosAlert(
        alertId: String,
        status: SosStatus,
        adminNote: String,
    ): Result<Unit> =
        try {
            requireUserId()
            db.collection("sosAlerts").document(alertId).update(
                mapOf(
                    "status" to status.name,
                    "adminNote" to adminNote.trim().take(300),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "sosAlerts/$alertId")
            Result.failure(e)
        }

    // --- GLOBAL STORE CONFIG ---

    fun observeStoreConfig(currentUid: String): Flow<StoreConfig> = flow {
        emitAll(
            db.collection("config").document("store")
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(StoreConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?: StoreConfig()
                    } else StoreConfig()
                }
                .logAndRethrow(OperationType.GET, "config/store", currentUid)
        )
    }

    // --- CUSTOMER SUPPORT TICKETS ---

    fun observeMySupportTickets(userId: String): Flow<List<SupportTicket>> = flow {
        emitAll(
            db.collection("supportTickets")
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(SupportTicket::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .logAndRethrow(OperationType.LIST, "supportTickets", userId)
        )
    }

    fun observeAllSupportTicketsAdmin(adminUid: String): Flow<List<SupportTicket>> = flow {
        emitAll(
            db.collection("supportTickets")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(SupportTicket::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .logAndRethrow(OperationType.LIST, "supportTickets", adminUid)
        )
    }

    suspend fun createSupportTicket(
        profile: UserProfile?,
        category: SupportCategory,
        orderNumber: String,
        subject: String,
        message: String,
    ): Result<String> =
        try {
            val uid = requireUserId()
            val cleanSubject = subject.trim().take(100)
            val cleanMessage = message.trim().take(600)
            require(cleanSubject.isNotEmpty()) { "Please enter a short subject" }
            require(cleanMessage.isNotEmpty()) { "Please describe your issue" }
            val ticketNumber = "SUP-${Random.nextInt(1000, 9999)}"
            db.collection("supportTickets").document().set(
                mapOf(
                    "ticketNumber" to ticketNumber,
                    "userId" to uid,
                    "userName" to (profile?.name?.ifBlank { "GGI Member" } ?: "GGI Member").take(80),
                    "userEmail" to (profile?.email ?: auth.currentUser?.email ?: "").take(120),
                    "userPhone" to (profile?.phone ?: "").take(20),
                    "category" to category.name,
                    "orderNumber" to orderNumber.trim().take(30),
                    "subject" to cleanSubject,
                    "message" to cleanMessage,
                    "status" to SupportStatus.OPEN.name,
                    "adminReply" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(ticketNumber)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "supportTickets")
            Result.failure(e)
        }

    suspend fun adminReplySupportTicket(
        ticketId: String,
        status: SupportStatus,
        reply: String,
    ): Result<Unit> =
        try {
            requireUserId()
            db.collection("supportTickets").document(ticketId).update(
                mapOf(
                    "status" to status.name,
                    "adminReply" to reply.trim().take(600),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "supportTickets/$ticketId")
            Result.failure(e)
        }

    suspend fun adminSaveStoreConfig(
        promoTitle: String,
        promoSubtitle: String,
        deliveryMinutes: Long,
        deliveryFee: Double,
        freeDeliveryAbove: Double,
        storeOpen: Boolean,
        customerAppUrl: String = "",
        pickerAppUrl: String = "",
        driverAppUrl: String = "",
        partnerAppUrl: String = "",
        supportAppUrl: String = "",
        adminAppUrl: String = "",
    ): Result<Unit> =
        try {
            requireUserId()
            db.collection("config").document("store").set(
                mapOf(
                    "promoTitle" to promoTitle.trim().ifBlank { "Fresh in 5 Minutes" }.take(80),
                    "promoSubtitle" to promoSubtitle.trim().take(120),
                    "deliveryMinutes" to deliveryMinutes.coerceIn(1L, 60L),
                    "deliveryFee" to deliveryFee.coerceIn(0.0, 500.0),
                    "freeDeliveryAbove" to freeDeliveryAbove.coerceIn(0.0, 5000.0),
                    "storeOpen" to storeOpen,
                    "customerAppUrl" to customerAppUrl.trim().take(300),
                    "pickerAppUrl" to pickerAppUrl.trim().take(300),
                    "driverAppUrl" to driverAppUrl.trim().take(300),
                    "partnerAppUrl" to partnerAppUrl.trim().take(300),
                    "supportAppUrl" to supportAppUrl.trim().take(300),
                    "adminAppUrl" to adminAppUrl.trim().take(300),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "config/store")
            Result.failure(e)
        }
}
