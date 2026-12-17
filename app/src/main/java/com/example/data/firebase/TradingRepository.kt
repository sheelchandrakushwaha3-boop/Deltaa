package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.model.AdminPaymentConfig
import com.example.data.model.DepositRequest
import com.example.data.model.FundTransaction
import com.example.data.model.OrderSide
import com.example.data.model.OrderStatus
import com.example.data.model.OrderType
import com.example.data.model.Position
import com.example.data.model.PositionSide
import com.example.data.model.PositionStatus
import com.example.data.model.TradeOrder
import com.example.data.model.TransactionType
import com.example.data.model.UserWallet
import com.example.data.model.isAdminEmail
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.math.abs
import kotlin.math.max
import kotlin.random.Random

class TradingRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun isCurrentUserAdmin(): Boolean =
        isAdminEmail(auth.currentUser?.email)

    private fun requireSelfOrAdmin(targetUserId: String): String {
        val uid = requireUserId()
        check(uid == targetUserId || isCurrentUserAdmin()) { "Signed-in user mismatch" }
        return uid
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)
    private fun positionsCol(uid: String) = userDoc(uid).collection("positions")
    private fun ordersCol(uid: String) = userDoc(uid).collection("orders")
    private fun transactionsCol(uid: String) = userDoc(uid).collection("transactions")
    private fun adminPaymentDoc() = db.collection("app_config").document("payment")
    private fun depositRequestsCol() = db.collection("deposit_requests")

    fun observeAdminPaymentConfig(): Flow<AdminPaymentConfig?> = flow {
        requireUserId()
        val path = "app_config/payment"
        emitAll(
            adminPaymentDoc().snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(AdminPaymentConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser != null) {
                        handleFirestoreError(ex, OperationType.GET, path)
                    }
                    emit(null)
                }
        )
    }

    fun observeWallet(userId: String): Flow<UserWallet?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val path = "users/$uid"
        emitAll(
            userDoc(uid).snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserWallet::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observePositions(userId: String): Flow<List<Position>> = flow {
        val uid = requireSelfOrAdmin(userId)
        val path = "users/$userId/positions"
        emitAll(
            positionsCol(userId)
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Position::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeOrders(userId: String): Flow<List<TradeOrder>> = flow {
        val uid = requireSelfOrAdmin(userId)
        val path = "users/$userId/orders"
        emitAll(
            ordersCol(userId)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(100)
                .snapshots()
                .map { snap ->
                    snap.toObjects(TradeOrder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeTransactions(userId: String): Flow<List<FundTransaction>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val path = "users/$uid/transactions"
        emitAll(
            transactionsCol(uid)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(100)
                .snapshots()
                .map { snap ->
                    snap.toObjects(FundTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeMyDepositRequests(userId: String): Flow<List<DepositRequest>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val path = "deposit_requests"
        emitAll(
            depositRequestsCol()
                .whereEqualTo("userId", uid)
                .limit(50)
                .snapshots()
                .map { snap ->
                    snap.toObjects(DepositRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    emit(emptyList())
                }
        )
    }

    fun observeAllDepositRequests(): Flow<List<DepositRequest>> = flow {
        val currentUser = auth.currentUser
        if (currentUser == null || !isAdminEmail(currentUser.email)) {
            emit(emptyList())
            return@flow
        }
        val path = "deposit_requests"
        emitAll(
            depositRequestsCol()
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(50)
                .snapshots()
                .map { snap ->
                    snap.toObjects(DepositRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser != null) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    emit(emptyList())
                }
        )
    }

    fun observeAllClientWallets(): Flow<List<UserWallet>> = flow {
        val currentUser = auth.currentUser
        if (currentUser == null || !isAdminEmail(currentUser.email)) {
            emit(emptyList())
            return@flow
        }
        val path = "users"
        emitAll(
            db.collection("users")
                .limit(100)
                .snapshots()
                .map { snap ->
                    snap.toObjects(UserWallet::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser != null) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    emit(emptyList())
                }
        )
    }

    suspend fun ensureWalletInitialized(
        userId: String,
        displayName: String,
        mobileNumber: String? = null,
        email: String? = null,
        explicitContactEntry: Boolean = false
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val safeName = displayName.trim().ifBlank { "Deltaa Trader" }.take(80)
            val cleanPhone = mobileNumber?.trim()?.take(20)
                ?.takeIf { it.length in 7..20 && it.count { c -> c.isDigit() } >= 10 }
            val cleanEmail = email?.trim()?.take(120)
                ?.takeIf { it.length in 5..120 && it.contains("@") && it.contains(".") }

            db.runTransaction { tx ->
                val ref = userDoc(uid)
                val snap = tx.get(ref)
                if (!snap.exists()) {
                    val payload = mutableMapOf<String, Any>(
                        "userId" to uid,
                        "displayName" to safeName,
                        "cashBalance" to 0.0,
                        "totalDeposited" to 0.0,
                        "totalPayout" to 0.0,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    if (cleanPhone != null) {
                        payload["kycPhone"] = cleanPhone
                    }
                    if (cleanEmail != null) {
                        payload["kycEmail"] = cleanEmail
                    }
                    tx.set(ref, payload)
                } else {
                    val updates = mutableMapOf<String, Any>()
                    if (cleanPhone != null && (explicitContactEntry || snap.getString("kycPhone").isNullOrBlank())) {
                        updates["kycPhone"] = cleanPhone
                    }
                    if (cleanEmail != null && (explicitContactEntry || snap.getString("kycEmail").isNullOrBlank())) {
                        updates["kycEmail"] = cleanEmail
                    }
                    if (updates.isNotEmpty()) {
                        updates["updatedAt"] = FieldValue.serverTimestamp()
                        tx.update(ref, updates)
                    }
                }
                null
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveClientPhone(
        userId: String,
        phone: String,
        email: String? = null
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val cleanPhone = phone.trim().take(20)
            val digitCount = cleanPhone.count { it.isDigit() }
            require(cleanPhone.length in 7..20 && digitCount >= 10) {
                "Enter a valid 10-digit Mobile Number"
            }
            val cleanEmail = email?.trim()?.take(120)?.takeIf { it.isNotEmpty() }
            if (cleanEmail != null) {
                require(cleanEmail.length in 5..120 && cleanEmail.contains("@") && cleanEmail.contains(".")) {
                    "Enter a valid Mail ID"
                }
            }

            db.runTransaction { tx ->
                val ref = userDoc(uid)
                val snap = tx.get(ref)
                if (!snap.exists()) {
                    val payload = mutableMapOf<String, Any>(
                        "userId" to uid,
                        "displayName" to (auth.currentUser?.displayName?.take(80) ?: "Deltaa Trader"),
                        "cashBalance" to 0.0,
                        "totalDeposited" to 0.0,
                        "totalPayout" to 0.0,
                        "kycPhone" to cleanPhone,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    if (cleanEmail != null) {
                        payload["kycEmail"] = cleanEmail
                    }
                    tx.set(ref, payload)
                } else {
                    val updates = mutableMapOf<String, Any>(
                        "kycPhone" to cleanPhone,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    if (cleanEmail != null) {
                        updates["kycEmail"] = cleanEmail
                    }
                    tx.update(ref, updates)
                }
                null
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveUpiConfig(
        userId: String,
        upiId: String,
        payeeName: String
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val cleanUpi = upiId.trim().take(80)
            val cleanName = payeeName.trim().take(80).ifBlank { "Deltaa Trader" }
            require(cleanUpi.length in 3..80 && cleanUpi.contains("@")) {
                "Enter a valid UPI ID (e.g. name@okaxis)"
            }

            db.runTransaction { tx ->
                val ref = userDoc(uid)
                val snap = tx.get(ref)
                if (!snap.exists()) {
                    tx.set(
                        ref,
                        mapOf(
                            "userId" to uid,
                            "displayName" to cleanName,
                            "cashBalance" to 0.0,
                            "totalDeposited" to 0.0,
                            "totalPayout" to 0.0,
                            "upiId" to cleanUpi,
                            "upiPayeeName" to cleanName,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    tx.update(
                        ref,
                        mapOf(
                            "upiId" to cleanUpi,
                            "upiPayeeName" to cleanName,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                null
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveAdminPaymentConfig(
        userId: String,
        upiId: String,
        payeeName: String,
        qrImageBase64: String?
    ): Result<Unit> {
        val path = "app_config/payment"
        return try {
            val currentUser = auth.currentUser
                ?: throw IllegalStateException("User must be signed in with Google.")
            check(currentUser.uid == userId) { "Signed-in user mismatch" }
            require(isAdminEmail(currentUser.email)) {
                "Only Admin can configure payment UPI ID & QR."
            }
            val cleanUpi = upiId.trim().take(80)
            val cleanName = payeeName.trim().take(80).ifBlank { "Deltaa Exchange" }
            val cleanQr = qrImageBase64?.trim()?.take(250_000).orEmpty()
            val hasValidUpi = cleanUpi.length in 3..80 && cleanUpi.contains("@")
            val hasValidQr = cleanQr.length >= 20
            require(hasValidUpi || hasValidQr) {
                "Enter a valid UPI ID or upload a QR image"
            }

            val configPayload = mutableMapOf<String, Any>(
                "upiId" to cleanUpi,
                "upiPayeeName" to cleanName,
                "qrImageBase64" to cleanQr,
                "updatedAt" to FieldValue.serverTimestamp()
            )

            db.runTransaction { tx ->
                val configRef = adminPaymentDoc()
                val configSnap = tx.get(configRef)
                val userRef = userDoc(currentUser.uid)
                val userSnap = tx.get(userRef)

                if (!configSnap.exists()) {
                    tx.set(configRef, configPayload)
                } else {
                    tx.update(configRef, configPayload)
                }

                if (userSnap.exists()) {
                    if (hasValidUpi) {
                        tx.update(
                            userRef,
                            mapOf(
                                "upiId" to cleanUpi,
                                "upiPayeeName" to cleanName,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    } else {
                        tx.update(
                            userRef,
                            mapOf(
                                "upiId" to FieldValue.delete(),
                                "upiPayeeName" to FieldValue.delete(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }
                null
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAdminPaymentConfig(userId: String): Result<Unit> {
        val path = "app_config/payment"
        return try {
            val currentUser = auth.currentUser
                ?: throw IllegalStateException("User must be signed in with Google.")
            check(currentUser.uid == userId) { "Signed-in user mismatch" }
            require(isAdminEmail(currentUser.email)) {
                "Only Admin can delete payment UPI ID & QR."
            }

            db.runTransaction { tx ->
                val configRef = adminPaymentDoc()
                val configSnap = tx.get(configRef)
                val userRef = userDoc(currentUser.uid)
                val userSnap = tx.get(userRef)

                if (configSnap.exists()) {
                    tx.delete(configRef)
                }
                if (userSnap.exists()) {
                    tx.update(
                        userRef,
                        mapOf(
                            "upiId" to FieldValue.delete(),
                            "upiPayeeName" to FieldValue.delete(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                null
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveDownloadLink(
        userId: String,
        downloadLink: String
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val cleanLink = downloadLink.trim().take(300)
            require(
                cleanLink.length in 10..300 &&
                    (cleanLink.startsWith("https://") || cleanLink.startsWith("http://"))
            ) {
                "Enter a valid link starting with https:// or http://"
            }

            db.runTransaction { tx ->
                val ref = userDoc(uid)
                val snap = tx.get(ref)
                if (!snap.exists()) {
                    tx.set(
                        ref,
                        mapOf(
                            "userId" to uid,
                            "displayName" to (auth.currentUser?.displayName?.take(80) ?: "Deltaa Trader"),
                            "cashBalance" to 0.0,
                            "totalDeposited" to 0.0,
                            "totalPayout" to 0.0,
                            "downloadLink" to cleanLink,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    tx.update(
                        ref,
                        mapOf(
                            "downloadLink" to cleanLink,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                null
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveKycDetails(
        userId: String,
        email: String,
        phone: String,
        aadhaarAttached: Boolean,
        livePhotoAttached: Boolean
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val cleanEmail = email.trim().take(120)
            val cleanPhone = phone.trim().take(20)
            val digitCount = cleanPhone.count { it.isDigit() }
            require(cleanEmail.length in 5..120 && cleanEmail.contains("@") && cleanEmail.contains(".")) {
                "Enter a valid Mail ID"
            }
            require(cleanPhone.length in 7..20 && digitCount >= 10) {
                "Enter a valid 10-digit Mobile Number"
            }
            require(aadhaarAttached) {
                "Please attach your Aadhaar Card photo"
            }
            require(livePhotoAttached) {
                "Please capture your Live Photo"
            }

            db.runTransaction { tx ->
                val ref = userDoc(uid)
                val snap = tx.get(ref)
                if (!snap.exists()) {
                    tx.set(
                        ref,
                        mapOf(
                            "userId" to uid,
                            "displayName" to (auth.currentUser?.displayName?.take(80) ?: "Deltaa Trader"),
                            "cashBalance" to 0.0,
                            "totalDeposited" to 0.0,
                            "totalPayout" to 0.0,
                            "kycEmail" to cleanEmail,
                            "kycPhone" to cleanPhone,
                            "kycAadhaarAttached" to true,
                            "kycLivePhotoAttached" to true,
                            "kycStatus" to "SUBMITTED",
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    tx.update(
                        ref,
                        mapOf(
                            "kycEmail" to cleanEmail,
                            "kycPhone" to cleanPhone,
                            "kycAadhaarAttached" to true,
                            "kycLivePhotoAttached" to true,
                            "kycStatus" to "SUBMITTED",
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                null
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun markKycVerified(userId: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            db.runTransaction { tx ->
                val ref = userDoc(uid)
                val snap = tx.get(ref)
                if (snap.exists() && snap.getString("kycStatus") == "SUBMITTED") {
                    tx.update(
                        ref,
                        mapOf(
                            "kycStatus" to "VERIFIED",
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                null
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun depositFunds(
        userId: String,
        amount: Double,
        method: String,
        destination: String,
        customRefCode: String? = null
    ): Result<String> {
        val path = "users/$userId/transactions"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            require(amount in 1.0..10_000_000.0) { "Amount must be between $1 and $10,000,000" }
            val safeMethod = method.trim().take(40).ifBlank { "UPI Instant" }
            val safeDest = destination.trim().take(80).ifBlank { "Deltaa Wallet" }
            val refCode = customRefCode?.trim()?.take(32)?.takeIf { it.length >= 4 }
                ?: generateRefCode("DEP")

            db.runTransaction { tx ->
                val walletRef = userDoc(uid)
                val walletSnap = tx.get(walletRef)
                val currentBal = walletSnap.getDouble("cashBalance") ?: 0.0
                val currentDeposited = walletSnap.getDouble("totalDeposited") ?: 0.0

                if (!walletSnap.exists()) {
                    tx.set(
                        walletRef,
                        mapOf(
                            "userId" to uid,
                            "displayName" to (auth.currentUser?.displayName?.take(80) ?: "Deltaa Trader"),
                            "cashBalance" to amount,
                            "totalDeposited" to amount,
                            "totalPayout" to 0.0,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    tx.update(
                        walletRef,
                        mapOf(
                            "cashBalance" to (currentBal + amount),
                            "totalDeposited" to (currentDeposited + amount),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                val txRef = transactionsCol(uid).document()
                tx.set(
                    txRef,
                    mapOf(
                        "userId" to uid,
                        "type" to TransactionType.DEPOSIT.name,
                        "amount" to amount,
                        "method" to safeMethod,
                        "destination" to safeDest,
                        "referenceCode" to refCode,
                        "status" to "COMPLETED",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                null
            }.await()
            Result.success(refCode)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun submitDepositRequest(
        userId: String,
        clientName: String,
        clientEmail: String,
        clientPhone: String,
        amount: Double,
        method: String,
        destination: String,
        customRefCode: String? = null
    ): Result<String> {
        val path = "deposit_requests"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            require(amount in 1.0..10_000_000.0) { "Amount must be between $1 and $10,000,000" }
            val safeName = clientName.trim().ifBlank { "Deltaa Trader" }.take(80)
            val safeEmail = clientEmail.trim().take(120)
            val safePhone = clientPhone.trim().take(20)
            val safeMethod = method.trim().take(40).ifBlank { "UPI QR Scan" }
            val safeDest = destination.trim().take(80).ifBlank { "Admin UPI" }
            val refCode = customRefCode?.trim()?.take(32)?.takeIf { it.length >= 4 }
                ?: generateRefCode("REQ")

            db.runTransaction { tx ->
                val reqRef = depositRequestsCol().document()
                val walletSnap = tx.get(userDoc(uid))
                if (walletSnap.exists() && walletSnap.getString("accountStatus") == "SUSPENDED") {
                    throw IllegalStateException("Account is suspended by Admin. Contact support to reactivate.")
                }
                tx.set(
                    reqRef,
                    mapOf(
                        "userId" to uid,
                        "clientName" to safeName,
                        "clientEmail" to safeEmail,
                        "clientPhone" to safePhone,
                        "amount" to amount,
                        "method" to safeMethod,
                        "destination" to safeDest,
                        "referenceCode" to refCode,
                        "status" to "PENDING",
                        "creditedAmount" to 0.0,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                null
            }.await()
            Result.success(refCode)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun approveDepositRequestAndCreditClient(
        request: DepositRequest,
        creditAmount: Double
    ): Result<String> {
        val path = "deposit_requests/${request.id}"
        return try {
            val currentUser = auth.currentUser
                ?: throw IllegalStateException("Admin must be signed in.")
            require(isAdminEmail(currentUser.email)) { "Only Admin can transfer funds to clients." }
            require(request.id.isNotBlank() && request.userId.isNotBlank()) { "Invalid deposit request" }
            require(creditAmount in 1.0..10_000_000.0) { "Transfer amount must be between $1 and $10,000,000" }

            db.runTransaction { tx ->
                val reqRef = depositRequestsCol().document(request.id)
                val reqSnap = tx.get(reqRef)
                if (!reqSnap.exists() || reqSnap.getString("status") != "PENDING") {
                    throw IllegalStateException("Deposit request is already processed.")
                }

                val walletRef = userDoc(request.userId)
                val walletSnap = tx.get(walletRef)
                if (!walletSnap.exists()) {
                    throw IllegalStateException("Client wallet not initialized yet.")
                }
                val currentBal = walletSnap.getDouble("cashBalance") ?: 0.0
                val currentDep = walletSnap.getDouble("totalDeposited") ?: 0.0

                tx.update(
                    reqRef,
                    mapOf(
                        "status" to "APPROVED",
                        "creditedAmount" to creditAmount,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.update(
                    walletRef,
                    mapOf(
                        "cashBalance" to (currentBal + creditAmount),
                        "totalDeposited" to (currentDep + creditAmount),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                val txRef = transactionsCol(request.userId).document()
                tx.set(
                    txRef,
                    mapOf(
                        "userId" to request.userId,
                        "type" to TransactionType.DEPOSIT.name,
                        "amount" to creditAmount,
                        "method" to "Admin Transfer",
                        "destination" to request.method.ifBlank { "Admin Approved" }.take(80),
                        "referenceCode" to request.referenceCode.ifBlank { generateRefCode("ADM") }.take(32),
                        "status" to "COMPLETED",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                null
            }.await()
            Result.success(request.referenceCode)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun rejectDepositRequest(requestId: String): Result<Unit> {
        val path = "deposit_requests/$requestId"
        return try {
            val currentUser = auth.currentUser
                ?: throw IllegalStateException("Admin must be signed in.")
            require(isAdminEmail(currentUser.email)) { "Only Admin can reject deposit requests." }
            require(requestId.isNotBlank()) { "Invalid request ID" }

            depositRequestsCol().document(requestId).update(
                mapOf(
                    "status" to "REJECTED",
                    "creditedAmount" to 0.0,
                    "updatedAt" to FieldValue.serverTimestamp()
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

    suspend fun adminTransferFundsToClient(
        targetUserId: String,
        amount: Double,
        note: String = "Admin Transfer"
    ): Result<String> = adminAdjustClientFunds(
        targetUserId = targetUserId,
        amount = amount,
        isDebit = false,
        note = note
    )

    suspend fun adminAdjustClientFunds(
        targetUserId: String,
        amount: Double,
        isDebit: Boolean,
        note: String = if (isDebit) "Admin Balance Reduction" else "Admin Wallet Credit"
    ): Result<String> {
        val path = "users/$targetUserId"
        return try {
            val currentUser = auth.currentUser
                ?: throw IllegalStateException("Admin must be signed in.")
            require(isAdminEmail(currentUser.email)) { "Only Admin can adjust client funds." }
            require(targetUserId.isNotBlank()) { "Select a client wallet first." }
            require(amount in 1.0..10_000_000.0) { "Amount must be between $1 and $10,000,000" }
            val safeNote = note.trim().take(80).ifBlank {
                if (isDebit) "Admin Balance Reduction" else "Admin Wallet Credit"
            }
            val refCode = generateRefCode(if (isDebit) "ADJ" else "ADM")

            db.runTransaction { tx ->
                val walletRef = userDoc(targetUserId)
                val walletSnap = tx.get(walletRef)
                if (!walletSnap.exists()) {
                    throw IllegalStateException("Client wallet not found.")
                }
                val currentBal = walletSnap.getDouble("cashBalance") ?: 0.0
                val currentDep = walletSnap.getDouble("totalDeposited") ?: 0.0
                val currentPay = walletSnap.getDouble("totalPayout") ?: 0.0

                if (isDebit) {
                    if (currentBal + 1e-6 < amount) {
                        throw IllegalStateException(
                            "Client balance ($${String.format("%.2f", currentBal)}) is less than deduction amount."
                        )
                    }
                    val nextBal = max(0.0, currentBal - amount)
                    tx.update(
                        walletRef,
                        mapOf(
                            "cashBalance" to nextBal,
                            "totalPayout" to (currentPay + amount),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    tx.update(
                        walletRef,
                        mapOf(
                            "cashBalance" to (currentBal + amount),
                            "totalDeposited" to (currentDep + amount),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                val txRef = transactionsCol(targetUserId).document()
                tx.set(
                    txRef,
                    mapOf(
                        "userId" to targetUserId,
                        "type" to if (isDebit) TransactionType.PAYOUT.name else TransactionType.DEPOSIT.name,
                        "amount" to amount,
                        "method" to if (isDebit) "Admin Debit" else "Admin Transfer",
                        "destination" to safeNote,
                        "referenceCode" to refCode,
                        "status" to "COMPLETED",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                null
            }.await()
            Result.success(refCode)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun adminUpdateClientProfile(
        targetUserId: String,
        displayName: String,
        phone: String?,
        email: String?,
        kycStatus: String,
        accountStatus: String,
        upiId: String?,
        upiPayeeName: String?,
        clearUpi: Boolean,
        qrImageBase64: String? = null,
        clearQr: Boolean = false
    ): Result<Unit> {
        val path = "users/$targetUserId"
        return try {
            val currentUser = auth.currentUser
                ?: throw IllegalStateException("Admin must be signed in.")
            require(isAdminEmail(currentUser.email)) { "Only Admin can edit client details." }
            require(targetUserId.isNotBlank()) { "Select a client first." }

            val safeName = displayName.trim().take(80)
            require(safeName.isNotEmpty()) { "Client display name cannot be empty." }
            require(kycStatus in setOf("PENDING", "SUBMITTED", "VERIFIED")) { "Invalid KYC status" }
            require(accountStatus in setOf("ACTIVE", "SUSPENDED")) { "Invalid account status" }

            val cleanPhone = phone?.trim()?.take(20)?.takeIf { it.isNotEmpty() }
            if (cleanPhone != null) {
                require(cleanPhone.length in 7..20 && cleanPhone.count { it.isDigit() } >= 10) {
                    "Enter a valid 10-digit Mobile Number"
                }
            }
            val cleanEmail = email?.trim()?.take(120)?.takeIf { it.isNotEmpty() }
            if (cleanEmail != null) {
                require(cleanEmail.length in 5..120 && cleanEmail.contains("@") && cleanEmail.contains(".")) {
                    "Enter a valid Mail ID"
                }
            }

            val cleanUpi = upiId?.trim()?.take(80)?.takeIf { it.isNotEmpty() }
            if (!clearUpi && cleanUpi != null) {
                require(cleanUpi.length in 3..80 && cleanUpi.contains("@")) {
                    "Enter a valid UPI ID (e.g. name@okaxis)"
                }
            }
            val cleanPayee = upiPayeeName?.trim()?.take(80)?.takeIf { it.isNotEmpty() } ?: safeName
            val cleanQr = qrImageBase64?.trim()?.take(250_000)?.takeIf { it.length >= 20 }

            val updates = mutableMapOf<String, Any>(
                "displayName" to safeName,
                "kycStatus" to kycStatus,
                "accountStatus" to accountStatus,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (cleanPhone != null) {
                updates["kycPhone"] = cleanPhone
            }
            if (cleanEmail != null) {
                updates["kycEmail"] = cleanEmail
            }
            if (clearUpi) {
                updates["upiId"] = FieldValue.delete()
                updates["upiPayeeName"] = FieldValue.delete()
            } else if (cleanUpi != null) {
                updates["upiId"] = cleanUpi
                updates["upiPayeeName"] = cleanPayee
            }
            if (clearQr) {
                updates["qrImageBase64"] = FieldValue.delete()
            } else if (cleanQr != null) {
                updates["qrImageBase64"] = cleanQr
            }

            userDoc(targetUserId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun payoutFunds(
        userId: String,
        amount: Double,
        method: String,
        destination: String
    ): Result<String> {
        val path = "users/$userId/transactions"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            require(amount in 1.0..10_000_000.0) { "Payout amount must be between $1 and $10,000,000" }
            val safeMethod = method.trim().take(40)
            val safeDest = destination.trim().take(80)
            require(safeMethod.length >= 2 && safeDest.length >= 2) { "Please enter valid payout details" }
            val refCode = generateRefCode("PAY")

            db.runTransaction { tx ->
                val walletRef = userDoc(uid)
                val walletSnap = tx.get(walletRef)
                if (!walletSnap.exists()) {
                    throw IllegalStateException("Wallet not initialized.")
                }
                if (walletSnap.getString("accountStatus") == "SUSPENDED" && !isCurrentUserAdmin()) {
                    throw IllegalStateException("Account is suspended by Admin. Contact support to reactivate.")
                }
                val currentBal = walletSnap.getDouble("cashBalance") ?: 0.0
                val currentPayout = walletSnap.getDouble("totalPayout") ?: 0.0
                if (currentBal + 1e-6 < amount) {
                    throw IllegalStateException("Insufficient available balance for payout.")
                }

                val nextBal = max(0.0, currentBal - amount)
                tx.update(
                    walletRef,
                    mapOf(
                        "cashBalance" to nextBal,
                        "totalPayout" to (currentPayout + amount),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                val txRef = transactionsCol(uid).document()
                tx.set(
                    txRef,
                    mapOf(
                        "userId" to uid,
                        "type" to TransactionType.PAYOUT.name,
                        "amount" to amount,
                        "method" to safeMethod,
                        "destination" to safeDest,
                        "referenceCode" to refCode,
                        "status" to "COMPLETED",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                null
            }.await()
            Result.success(refCode)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun placeOrder(
        userId: String,
        symbol: String,
        baseAsset: String,
        side: OrderSide,
        orderType: OrderType,
        quantity: Double,
        executionPrice: Double,
        leverage: Int,
        existingOpenPosition: Position?
    ): Result<OrderStatus> {
        val path = "users/$userId/orders"
        return try {
            requireSelfOrAdmin(userId)
            require(symbol.length in 3..20 && baseAsset.length in 1..12) { "Invalid market pair" }
            require(quantity > 0.0 && executionPrice > 0.0) { "Quantity and price must be positive" }
            require(leverage in 1..50) { "Leverage must be between 1x and 50x" }

            val notional = quantity * executionPrice
            val marginRequired = notional / leverage
            val fee = notional * 0.0005 // 0.05% taker/maker fee
            val totalReserve = marginRequired + fee
            val targetPosSide = if (side == OrderSide.BUY) PositionSide.LONG else PositionSide.SHORT
            val orderStatus = if (orderType == OrderType.MARKET) OrderStatus.FILLED else OrderStatus.OPEN

            db.runTransaction { tx ->
                val walletRef = userDoc(userId)
                val walletSnap = tx.get(walletRef)
                if (!walletSnap.exists()) {
                    throw IllegalStateException("Wallet is initializing. Please wait a moment.")
                }
                if (walletSnap.getString("accountStatus") == "SUSPENDED" && !isCurrentUserAdmin()) {
                    throw IllegalStateException("Account is suspended by Admin. Contact support to reactivate.")
                }
                val currentBal = walletSnap.getDouble("cashBalance") ?: 0.0
                if (currentBal + 1e-6 < totalReserve) {
                    throw IllegalStateException("Insufficient margin balance. Tap Add Funds to top up.")
                }

                // Read existing position inside transaction if averaging into same side
                val matchingPosRef = if (
                    orderStatus == OrderStatus.FILLED &&
                    existingOpenPosition != null &&
                    existingOpenPosition.id.isNotBlank() &&
                    existingOpenPosition.symbol == symbol &&
                    existingOpenPosition.side == targetPosSide.name &&
                    existingOpenPosition.status == PositionStatus.OPEN.name
                ) {
                    positionsCol(userId).document(existingOpenPosition.id)
                } else null

                val matchingPosSnap = matchingPosRef?.let { tx.get(it) }

                tx.update(
                    walletRef,
                    mapOf(
                        "cashBalance" to max(0.0, currentBal - totalReserve),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                val orderRef = ordersCol(userId).document()
                tx.set(
                    orderRef,
                    mapOf(
                        "userId" to userId,
                        "symbol" to symbol,
                        "side" to side.name,
                        "orderType" to orderType.name,
                        "quantity" to quantity,
                        "price" to executionPrice,
                        "totalValue" to notional,
                        "leverage" to leverage,
                        "fee" to fee,
                        "realizedPnl" to 0.0,
                        "status" to orderStatus.name,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                if (orderStatus == OrderStatus.FILLED) {
                    if (matchingPosSnap != null && matchingPosSnap.exists() && matchingPosSnap.getString("status") == PositionStatus.OPEN.name) {
                        val oldQty = matchingPosSnap.getDouble("quantity") ?: 0.0
                        val oldEntry = matchingPosSnap.getDouble("entryPrice") ?: executionPrice
                        val oldMargin = matchingPosSnap.getDouble("marginUsed") ?: 0.0
                        val newQty = oldQty + quantity
                        val weightedEntry = ((oldQty * oldEntry) + (quantity * executionPrice)) / newQty
                        tx.update(
                            matchingPosRef,
                            mapOf(
                                "quantity" to newQty,
                                "entryPrice" to weightedEntry,
                                "leverage" to leverage,
                                "marginUsed" to (oldMargin + marginRequired),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    } else {
                        val posRef = positionsCol(userId).document()
                        tx.set(
                            posRef,
                            mapOf(
                                "userId" to userId,
                                "symbol" to symbol,
                                "baseAsset" to baseAsset,
                                "side" to targetPosSide.name,
                                "quantity" to quantity,
                                "entryPrice" to executionPrice,
                                "leverage" to leverage,
                                "marginUsed" to marginRequired,
                                "status" to PositionStatus.OPEN.name,
                                "realizedPnl" to 0.0,
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }
                null
            }.await()

            Result.success(orderStatus)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun fillLimitOrder(
        userId: String,
        order: TradeOrder,
        baseAsset: String,
        fillPrice: Double
    ): Result<Unit> {
        val path = "users/$userId/orders/${order.id}"
        return try {
            requireSelfOrAdmin(userId)
            require(order.id.isNotBlank()) { "Order ID required" }

            val targetPosSide = if (OrderSide.safeValueOf(order.side) == OrderSide.BUY) {
                PositionSide.LONG
            } else {
                PositionSide.SHORT
            }
            val notional = order.quantity * fillPrice
            val marginUsed = notional / order.leverage.coerceIn(1, 50)
            val fee = notional * 0.0005

            db.runTransaction { tx ->
                val orderRef = ordersCol(userId).document(order.id)
                val snap = tx.get(orderRef)
                if (!snap.exists() || snap.getString("status") != OrderStatus.OPEN.name) {
                    return@runTransaction null
                }

                tx.update(
                    orderRef,
                    mapOf(
                        "status" to OrderStatus.FILLED.name,
                        "price" to fillPrice,
                        "totalValue" to notional,
                        "fee" to fee,
                        "realizedPnl" to 0.0,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                val posRef = positionsCol(userId).document()
                tx.set(
                    posRef,
                    mapOf(
                        "userId" to userId,
                        "symbol" to order.symbol,
                        "baseAsset" to baseAsset,
                        "side" to targetPosSide.name,
                        "quantity" to order.quantity,
                        "entryPrice" to fillPrice,
                        "leverage" to order.leverage.coerceIn(1, 50),
                        "marginUsed" to marginUsed,
                        "status" to PositionStatus.OPEN.name,
                        "realizedPnl" to 0.0,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                null
            }.await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun cancelOpenOrder(userId: String, order: TradeOrder): Result<Unit> {
        val path = "users/$userId/orders/${order.id}"
        return try {
            requireSelfOrAdmin(userId)
            require(order.id.isNotBlank()) { "Order ID required" }

            db.runTransaction { tx ->
                val orderRef = ordersCol(userId).document(order.id)
                val walletRef = userDoc(userId)
                val orderSnap = tx.get(orderRef)
                val walletSnap = tx.get(walletRef)

                if (!orderSnap.exists() || orderSnap.getString("status") != OrderStatus.OPEN.name) {
                    throw IllegalStateException("Order is no longer open.")
                }

                val refund = (order.totalValue / order.leverage.coerceIn(1, 50)) + order.fee
                val currentBal = walletSnap.getDouble("cashBalance") ?: 0.0

                tx.update(
                    orderRef,
                    mapOf(
                        "status" to OrderStatus.CANCELLED.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.update(
                    walletRef,
                    mapOf(
                        "cashBalance" to (currentBal + refund),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                null
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun closePosition(userId: String, position: Position, markPrice: Double): Result<Double> {
        val path = "users/$userId/positions/${position.id}"
        return try {
            requireSelfOrAdmin(userId)
            require(position.id.isNotBlank()) { "Position ID required" }
            require(markPrice > 0.0) { "Live mark price unavailable" }

            var netPnl = 0.0

            db.runTransaction { tx ->
                val posRef = positionsCol(userId).document(position.id)
                val walletRef = userDoc(userId)
                val posSnap = tx.get(posRef)
                val walletSnap = tx.get(walletRef)

                if (!posSnap.exists() || posSnap.getString("status") != PositionStatus.OPEN.name) {
                    throw IllegalStateException("Position is already closed.")
                }

                val qty = posSnap.getDouble("quantity") ?: position.quantity
                val entry = posSnap.getDouble("entryPrice") ?: position.entryPrice
                val marginUsed = posSnap.getDouble("marginUsed") ?: position.marginUsed
                val lev = (posSnap.getLong("leverage") ?: position.leverage.toLong()).toInt().coerceIn(1, 50)
                val sideStr = posSnap.getString("side") ?: position.side
                val posSide = PositionSide.safeValueOf(sideStr)

                val grossPnl = if (posSide == PositionSide.LONG) {
                    (markPrice - entry) * qty
                } else {
                    (entry - markPrice) * qty
                }
                val closeNotional = qty * markPrice
                val closeFee = closeNotional * 0.0005
                netPnl = grossPnl - closeFee
                val returnedCash = max(0.0, marginUsed + netPnl)
                val currentBal = walletSnap.getDouble("cashBalance") ?: 0.0

                tx.update(
                    posRef,
                    mapOf(
                        "status" to PositionStatus.CLOSED.name,
                        "realizedPnl" to netPnl,
                        "closePrice" to markPrice,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                tx.update(
                    walletRef,
                    mapOf(
                        "cashBalance" to (currentBal + returnedCash),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                val closeSide = if (posSide == PositionSide.LONG) OrderSide.SELL else OrderSide.BUY
                val orderRef = ordersCol(userId).document()
                tx.set(
                    orderRef,
                    mapOf(
                        "userId" to userId,
                        "symbol" to position.symbol,
                        "side" to closeSide.name,
                        "orderType" to OrderType.MARKET.name,
                        "quantity" to qty,
                        "price" to markPrice,
                        "totalValue" to max(0.01, closeNotional),
                        "leverage" to lev,
                        "fee" to closeFee,
                        "realizedPnl" to netPnl,
                        "status" to OrderStatus.FILLED.name,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                null
            }.await()

            Result.success(netPnl)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private fun generateRefCode(prefix: String): String {
        val num = abs(Random.nextInt(100000, 999999))
        return "DLT-$prefix-$num"
    }
}
