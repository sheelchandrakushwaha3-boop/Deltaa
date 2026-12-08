package com.example.data.firebase

import android.content.Context
import com.example.R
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

    private fun userDoc(uid: String) = db.collection("users").document(uid)
    private fun positionsCol(uid: String) = userDoc(uid).collection("positions")
    private fun ordersCol(uid: String) = userDoc(uid).collection("orders")
    private fun transactionsCol(uid: String) = userDoc(uid).collection("transactions")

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
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val path = "users/$uid/positions"
        emitAll(
            positionsCol(uid)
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
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val path = "users/$uid/orders"
        emitAll(
            ordersCol(uid)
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

    suspend fun ensureWalletInitialized(
        userId: String,
        displayName: String,
        mobileNumber: String? = null
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val safeName = displayName.trim().ifBlank { "Deltaa Trader" }.take(80)
            val cleanPhone = mobileNumber?.trim()?.take(20)
                ?.takeIf { it.length in 7..20 && it.count { c -> c.isDigit() } >= 10 }

            db.runTransaction { tx ->
                val ref = userDoc(uid)
                val snap = tx.get(ref)
                if (!snap.exists()) {
                    val payload = mutableMapOf<String, Any>(
                        "userId" to uid,
                        "displayName" to safeName,
                        "cashBalance" to 1000.0,
                        "totalDeposited" to 1000.0,
                        "totalPayout" to 0.0,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    if (cleanPhone != null) {
                        payload["kycPhone"] = cleanPhone
                    }
                    tx.set(ref, payload)

                    val welcomeTxRef = transactionsCol(uid).document()
                    tx.set(
                        welcomeTxRef,
                        mapOf(
                            "userId" to uid,
                            "type" to TransactionType.DEPOSIT.name,
                            "amount" to 1000.0,
                            "method" to "Starter Margin",
                            "destination" to "Deltaa Trading Wallet",
                            "referenceCode" to generateRefCode("WL"),
                            "status" to "COMPLETED",
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else if (cleanPhone != null && snap.getString("kycPhone").isNullOrBlank()) {
                    tx.update(
                        ref,
                        mapOf(
                            "kycPhone" to cleanPhone,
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
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveClientPhone(
        userId: String,
        phone: String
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

            db.runTransaction { tx ->
                val ref = userDoc(uid)
                val snap = tx.get(ref)
                if (!snap.exists()) {
                    tx.set(
                        ref,
                        mapOf(
                            "userId" to uid,
                            "displayName" to (auth.currentUser?.displayName?.take(80) ?: "Deltaa Trader"),
                            "cashBalance" to 1000.0,
                            "totalDeposited" to 1000.0,
                            "totalPayout" to 0.0,
                            "kycPhone" to cleanPhone,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    tx.update(
                        ref,
                        mapOf(
                            "kycPhone" to cleanPhone,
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
                            "cashBalance" to 1000.0,
                            "totalDeposited" to 1000.0,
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
                            "cashBalance" to 1000.0,
                            "totalDeposited" to 1000.0,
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
                            "cashBalance" to 1000.0,
                            "totalDeposited" to 1000.0,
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
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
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
                val walletRef = userDoc(uid)
                val walletSnap = tx.get(walletRef)
                if (!walletSnap.exists()) {
                    throw IllegalStateException("Wallet is initializing. Please wait a moment.")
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
                    positionsCol(uid).document(existingOpenPosition.id)
                } else null

                val matchingPosSnap = matchingPosRef?.let { tx.get(it) }

                tx.update(
                    walletRef,
                    mapOf(
                        "cashBalance" to max(0.0, currentBal - totalReserve),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                val orderRef = ordersCol(uid).document()
                tx.set(
                    orderRef,
                    mapOf(
                        "userId" to uid,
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
                        val posRef = positionsCol(uid).document()
                        tx.set(
                            posRef,
                            mapOf(
                                "userId" to uid,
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
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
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
                val orderRef = ordersCol(uid).document(order.id)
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

                val posRef = positionsCol(uid).document()
                tx.set(
                    posRef,
                    mapOf(
                        "userId" to uid,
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
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            require(order.id.isNotBlank()) { "Order ID required" }

            db.runTransaction { tx ->
                val orderRef = ordersCol(uid).document(order.id)
                val walletRef = userDoc(uid)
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
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            require(position.id.isNotBlank()) { "Position ID required" }
            require(markPrice > 0.0) { "Live mark price unavailable" }

            var netPnl = 0.0

            db.runTransaction { tx ->
                val posRef = positionsCol(uid).document(position.id)
                val walletRef = userDoc(uid)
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
                val orderRef = ordersCol(uid).document()
                tx.set(
                    orderRef,
                    mapOf(
                        "userId" to uid,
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
