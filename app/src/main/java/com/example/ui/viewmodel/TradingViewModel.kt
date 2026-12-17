package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.TradingRepository
import com.example.data.model.AdminPaymentConfig
import com.example.data.model.Candle
import com.example.data.model.DepositRequest
import com.example.data.model.FeedConnectionStatus
import com.example.data.model.FundTransaction
import com.example.data.model.LiveMarketTrade
import com.example.data.model.MarketInstrument
import com.example.data.model.OptionContract
import com.example.data.model.OptionPricingEngine
import com.example.data.model.OrderBookSnapshot
import com.example.data.model.OrderSide
import com.example.data.model.OrderStatus
import com.example.data.model.OrderType
import com.example.data.model.Position
import com.example.data.model.PositionStatus
import com.example.data.model.Timeframe
import com.example.data.model.TradeOrder
import com.example.data.model.UserWallet
import com.example.data.model.isAdminEmail
import com.example.data.remote.LiveMarketDataSource
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class PortfolioSummary(
    val availableBalance: Double = 0.0,
    val usedMargin: Double = 0.0,
    val unrealizedPnl: Double = 0.0,
    val totalEquity: Double = 0.0,
    val totalDeposited: Double = 0.0,
    val totalPayout: Double = 0.0,
    val upiId: String? = null,
    val upiPayeeName: String? = null,
    val qrImageBase64: String? = null,
    val downloadLink: String? = null,
    val kycEmail: String? = null,
    val kycPhone: String? = null,
    val kycAadhaarAttached: Boolean = false,
    val kycLivePhotoAttached: Boolean = false,
    val kycStatus: String? = null,
    val kycUpdatedAtMillis: Long? = null,
    val accountStatus: String = "ACTIVE"
)

class TradingViewModel(
    private val repository: TradingRepository,
    private val marketDataSource: LiveMarketDataSource,
    private val currentUserId: String,
    private val currentUserName: String,
    private val currentUserEmail: String = "",
    private val initialClientPhone: String? = null,
    private val initialClientEmail: String? = null
) : ViewModel() {

    private val isAdmin: Boolean = isAdminEmail(currentUserEmail)

    val instruments: StateFlow<List<MarketInstrument>> = marketDataSource.instruments
    val activeSymbol: StateFlow<String> = marketDataSource.activeSymbol
    val activeTimeframe: StateFlow<Timeframe> = marketDataSource.activeTimeframe
    val candles: StateFlow<List<Candle>> = marketDataSource.candles
    val orderBook: StateFlow<OrderBookSnapshot> = marketDataSource.orderBook
    val recentTrades: StateFlow<List<LiveMarketTrade>> = marketDataSource.recentTrades
    val connectionStatus: StateFlow<FeedConnectionStatus> = marketDataSource.connectionStatus

    val activeInstrument: StateFlow<MarketInstrument> = combine(
        instruments,
        activeSymbol
    ) { list, sym ->
        list.firstOrNull { it.symbol == sym } ?: list.first()
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = instruments.value.first()
    )

    val walletState: StateFlow<UiState<UserWallet?>> = repository.observeWallet(currentUserId)
        .map<UserWallet?, UiState<UserWallet?>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            Log.w(TAG, "Error observing wallet", root)
            emit(UiState.Error(root.message ?: "Failed to load wallet"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val positionsState: StateFlow<UiState<List<Position>>> = repository.observePositions(currentUserId)
        .map<List<Position>, UiState<List<Position>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            Log.w(TAG, "Error observing positions", root)
            emit(UiState.Error(root.message ?: "Failed to load positions"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val ordersState: StateFlow<UiState<List<TradeOrder>>> = repository.observeOrders(currentUserId)
        .map<List<TradeOrder>, UiState<List<TradeOrder>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            Log.w(TAG, "Error observing orders", root)
            emit(UiState.Error(root.message ?: "Failed to load orders"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val transactionsState: StateFlow<UiState<List<FundTransaction>>> = repository.observeTransactions(currentUserId)
        .map<List<FundTransaction>, UiState<List<FundTransaction>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            Log.w(TAG, "Error observing transactions", root)
            emit(UiState.Error(root.message ?: "Failed to load transactions"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val adminPaymentConfig: StateFlow<AdminPaymentConfig?> = repository.observeAdminPaymentConfig()
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing admin payment config", firestoreError ?: error)
            emit(null)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = null
        )

    val myDepositRequests: StateFlow<List<DepositRequest>> = repository.observeMyDepositRequests(currentUserId)
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing client deposit requests", firestoreError ?: error)
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList()
        )

    val adminDepositRequests: StateFlow<List<DepositRequest>> = repository.observeAllDepositRequests()
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing admin deposit requests", firestoreError ?: error)
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList()
        )

    val adminClientWallets: StateFlow<List<UserWallet>> = repository.observeAllClientWallets()
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing client wallets", firestoreError ?: error)
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList()
        )

    private val _managedClientId = MutableStateFlow<String?>(null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val managedClientPositions: StateFlow<List<Position>> = _managedClientId
        .flatMapLatest { clientId ->
            if (!isAdmin || clientId.isNullOrBlank()) {
                flowOf(emptyList())
            } else {
                repository.observePositions(clientId)
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        Log.w(TAG, "Error observing managed client positions", firestoreError ?: error)
                        emit(emptyList())
                    }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList()
        )

    @OptIn(ExperimentalCoroutinesApi::class)
    val managedClientOrders: StateFlow<List<TradeOrder>> = _managedClientId
        .flatMapLatest { clientId ->
            if (!isAdmin || clientId.isNullOrBlank()) {
                flowOf(emptyList())
            } else {
                repository.observeOrders(clientId)
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        Log.w(TAG, "Error observing managed client orders", firestoreError ?: error)
                        emit(emptyList())
                    }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = emptyList()
        )

    fun selectManagedClient(userId: String?) {
        _managedClientId.value = userId
    }

    val portfolioSummary: StateFlow<PortfolioSummary> = combine(
        walletState,
        positionsState,
        instruments
    ) { walletUi, posUi, instList ->
        val wallet = (walletUi as? UiState.Success)?.data
        val positions = (posUi as? UiState.Success)?.data.orEmpty()
            .filter { it.status == PositionStatus.OPEN.name }
        val priceBySymbol = instList.associateBy({ it.symbol }, { it.lastPrice })

        val usedMargin = positions.sumOf { it.marginUsed }
        val unrealized = positions.sumOf { pos ->
            val mark = priceBySymbol[pos.symbol]?.takeIf { it > 0.0 }
                ?: OptionPricingEngine.markPriceForSymbol(pos.symbol, instList)
                ?: pos.entryPrice
            pos.unrealizedPnl(mark)
        }
        val available = wallet?.cashBalance ?: 0.0
        PortfolioSummary(
            availableBalance = available,
            usedMargin = usedMargin,
            unrealizedPnl = unrealized,
            totalEquity = available + usedMargin + unrealized,
            totalDeposited = wallet?.totalDeposited ?: 0.0,
            totalPayout = wallet?.totalPayout ?: 0.0,
            upiId = wallet?.upiId,
            upiPayeeName = wallet?.upiPayeeName,
            qrImageBase64 = wallet?.qrImageBase64,
            downloadLink = wallet?.downloadLink,
            kycEmail = wallet?.kycEmail,
            kycPhone = wallet?.kycPhone,
            kycAadhaarAttached = wallet?.kycAadhaarAttached ?: false,
            kycLivePhotoAttached = wallet?.kycLivePhotoAttached ?: false,
            kycStatus = wallet?.kycStatus,
            kycUpdatedAtMillis = wallet?.updatedAt?.toDate()?.time,
            accountStatus = wallet?.accountStatus ?: "ACTIVE"
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = PortfolioSummary()
    )

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _feedback = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val feedback: SharedFlow<String> = _feedback.asSharedFlow()

    private val fillingLimitOrderIds = mutableSetOf<String>()
    private var kycVerifyTriggered = false

    init {
        viewModelScope.launch {
            val effectiveEmail = initialClientEmail?.takeIf { it.isNotBlank() } ?: currentUserEmail
            repository.ensureWalletInitialized(
                userId = currentUserId,
                displayName = currentUserName,
                mobileNumber = initialClientPhone,
                email = effectiveEmail,
                explicitContactEntry = !initialClientPhone.isNullOrBlank() || !initialClientEmail.isNullOrBlank()
            )
        }
        observeAndTriggerLimitOrders()
    }

    private fun observeAndTriggerLimitOrders() {
        viewModelScope.launch {
            combine(ordersState, instruments) { ordUi, instList ->
                val openOrders = (ordUi as? UiState.Success)?.data.orEmpty()
                    .filter { it.status == OrderStatus.OPEN.name && it.orderType == OrderType.LIMIT.name }
                val priceMap = instList.associateBy { it.symbol }
                openOrders to priceMap
            }.collect { (openOrders, priceMap) ->
                for (order in openOrders) {
                    if (order.id.isBlank() || fillingLimitOrderIds.contains(order.id)) continue
                    val inst = priceMap[order.symbol] ?: continue
                    val livePrice = inst.lastPrice
                    if (livePrice <= 0.0) continue

                    val shouldFill = if (OrderSide.safeValueOf(order.side) == OrderSide.BUY) {
                        livePrice <= order.price
                    } else {
                        livePrice >= order.price
                    }
                    if (shouldFill) {
                        fillingLimitOrderIds.add(order.id)
                        val res = repository.fillLimitOrder(
                            userId = currentUserId,
                            order = order,
                            baseAsset = inst.baseAsset,
                            fillPrice = livePrice
                        )
                        if (res.isSuccess) {
                            _feedback.tryEmit("Limit ${order.side} filled: ${order.symbol} @ $${String.format("%.2f", livePrice)}")
                        } else {
                            fillingLimitOrderIds.remove(order.id)
                        }
                    }
                }
            }
        }
    }

    fun selectMarket(symbol: String, timeframe: Timeframe = activeTimeframe.value) {
        marketDataSource.selectMarket(symbol, timeframe)
    }

    fun selectTimeframe(timeframe: Timeframe) {
        marketDataSource.selectMarket(activeSymbol.value, timeframe)
    }

    fun refreshMarket() {
        marketDataSource.refreshNow()
    }

    fun executeTrade(
        side: OrderSide,
        orderType: OrderType,
        marginUsd: Double,
        leverage: Int,
        limitPrice: Double?
    ) {
        val inst = activeInstrument.value
        val livePrice = inst.lastPrice
        val execPrice = if (orderType == OrderType.LIMIT) (limitPrice ?: 0.0) else livePrice

        if (execPrice <= 0.0) {
            _feedback.tryEmit("Waiting for live market price...")
            return
        }
        if (marginUsd < 5.0) {
            _feedback.tryEmit("Minimum order margin is $5.00")
            return
        }

        val notional = marginUsd * leverage
        val quantity = notional / execPrice
        val openPositions = (positionsState.value as? UiState.Success)?.data.orEmpty()
        val matchingOpen = openPositions.firstOrNull {
            it.symbol == inst.symbol &&
                it.status == PositionStatus.OPEN.name &&
                ((side == OrderSide.BUY && it.side == "LONG") || (side == OrderSide.SELL && it.side == "SHORT"))
        }

        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.placeOrder(
                userId = currentUserId,
                symbol = inst.symbol,
                baseAsset = inst.baseAsset,
                side = side,
                orderType = orderType,
                quantity = quantity,
                executionPrice = execPrice,
                leverage = leverage,
                existingOpenPosition = matchingOpen
            )
            _isBusy.value = false
            result.onSuccess { status ->
                val actionLabel = if (side == OrderSide.BUY) "BUY / LONG" else "SELL / SHORT"
                val msg = if (status == OrderStatus.FILLED) {
                    "$actionLabel ${inst.baseAsset} filled @ $${formatCompactPrice(execPrice)}"
                } else {
                    "Limit $actionLabel placed @ $${formatCompactPrice(execPrice)}"
                }
                _feedback.tryEmit(msg)
            }.onFailure { err ->
                _feedback.tryEmit(err.message ?: "Order failed")
            }
        }
    }

    fun executeOptionOrder(
        contract: OptionContract,
        side: OrderSide,
        marginUsd: Double,
        leverage: Int
    ) {
        val execPrice = if (side == OrderSide.BUY) contract.askPrice else contract.bidPrice
        if (execPrice <= 0.0) {
            _feedback.tryEmit("Waiting for live option quote...")
            return
        }
        if (marginUsd < 5.0) {
            _feedback.tryEmit("Minimum option margin is $5.00")
            return
        }
        val notional = marginUsd * leverage
        val quantity = notional / execPrice
        val openPositions = (positionsState.value as? UiState.Success)?.data.orEmpty()
        val matchingOpen = openPositions.firstOrNull {
            it.symbol == contract.contractSymbol &&
                it.status == PositionStatus.OPEN.name &&
                ((side == OrderSide.BUY && it.side == "LONG") || (side == OrderSide.SELL && it.side == "SHORT"))
        }

        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.placeOrder(
                userId = currentUserId,
                symbol = contract.contractSymbol,
                baseAsset = contract.baseAsset,
                side = side,
                orderType = OrderType.MARKET,
                quantity = quantity,
                executionPrice = execPrice,
                leverage = leverage,
                existingOpenPosition = matchingOpen
            )
            _isBusy.value = false
            result.onSuccess {
                val sideLabel = if (side == OrderSide.BUY) "BUY" else "SELL"
                _feedback.tryEmit("$sideLabel ${contract.contractSymbol} filled @ $${formatCompactPrice(execPrice)}")
            }.onFailure { err ->
                _feedback.tryEmit(err.message ?: "Option order failed")
            }
        }
    }

    fun closePosition(position: Position) {
        val inst = instruments.value.firstOrNull { it.symbol == position.symbol }
        val markPrice = inst?.lastPrice?.takeIf { it > 0.0 }
            ?: OptionPricingEngine.markPriceForSymbol(position.symbol, instruments.value)
            ?: position.entryPrice
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.closePosition(currentUserId, position, markPrice)
            _isBusy.value = false
            result.onSuccess { pnl ->
                val sign = if (pnl >= 0) "+" else "-"
                _feedback.tryEmit("Closed ${position.symbol} ($sign$${String.format("%.2f", kotlin.math.abs(pnl))})")
            }.onFailure { err ->
                _feedback.tryEmit(err.message ?: "Failed to close position")
            }
        }
    }

    fun cancelOrder(order: TradeOrder) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.cancelOpenOrder(currentUserId, order)
            _isBusy.value = false
            result.onSuccess {
                _feedback.tryEmit("Cancelled limit order for ${order.symbol}")
            }.onFailure { err ->
                _feedback.tryEmit(err.message ?: "Failed to cancel order")
            }
        }
    }

    fun saveUpiConfig(upiId: String, payeeName: String, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.saveUpiConfig(currentUserId, upiId, payeeName)
            _isBusy.value = false
            result.onSuccess {
                _feedback.tryEmit("UPI ID & QR saved: ${upiId.trim()}")
                onComplete()
            }.onFailure { err ->
                _feedback.tryEmit(err.message ?: "Failed to save UPI ID")
            }
        }
    }

    fun saveAdminUpiConfig(
        upiId: String,
        payeeName: String,
        qrBase64: String?,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.saveAdminPaymentConfig(currentUserId, upiId, payeeName, qrBase64)
            _isBusy.value = false
            result.onSuccess {
                val label = upiId.trim().ifBlank { "Custom QR" }
                _feedback.tryEmit("Admin Payment UPI/QR saved for all clients: $label")
                onComplete()
            }.onFailure { err ->
                _feedback.tryEmit(err.message ?: "Failed to save Admin UPI/QR")
            }
        }
    }

    fun deleteAdminUpiConfig(onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.deleteAdminPaymentConfig(currentUserId)
            _isBusy.value = false
            result.onSuccess {
                _feedback.tryEmit("Admin UPI ID & QR deleted")
                onComplete()
            }.onFailure { err ->
                _feedback.tryEmit(err.message ?: "Failed to delete Admin UPI/QR")
            }
        }
    }

    fun saveDownloadLink(downloadLink: String, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.saveDownloadLink(currentUserId, downloadLink)
            _isBusy.value = false
            result.onSuccess {
                _feedback.tryEmit("Client download link saved")
                onComplete()
            }.onFailure { err ->
                _feedback.tryEmit(err.message ?: "Failed to save download link")
            }
        }
    }

    fun saveClientPhone(
        phone: String,
        email: String? = null,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.saveClientPhone(currentUserId, phone, email)
            _isBusy.value = false
            result.onSuccess {
                _feedback.tryEmit("Contact saved: ${phone.trim()}")
                onComplete()
            }.onFailure { err ->
                _feedback.tryEmit(err.message ?: "Failed to save contact details")
            }
        }
    }

    fun emitFeedback(message: String) {
        _feedback.tryEmit(message)
    }

    fun saveKycDetails(
        email: String,
        phone: String,
        aadhaarAttached: Boolean,
        livePhotoAttached: Boolean,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.saveKycDetails(
                userId = currentUserId,
                email = email,
                phone = phone,
                aadhaarAttached = aadhaarAttached,
                livePhotoAttached = livePhotoAttached
            )
            _isBusy.value = false
            result.onSuccess {
                kycVerifyTriggered = false
                _feedback.tryEmit("KYC submitted! 10 minutes baad KYC VERIFIED show hoga.")
                onComplete()
            }.onFailure { err ->
                _feedback.tryEmit(err.message ?: "Failed to save KYC details")
            }
        }
    }

    fun markKycVerifiedAfterDelay() {
        if (kycVerifyTriggered) return
        kycVerifyTriggered = true
        viewModelScope.launch {
            val result = repository.markKycVerified(currentUserId)
            result.onSuccess {
                _feedback.tryEmit("KYC Verified! Aapka account ab verified ho gaya hai.")
            }.onFailure {
                kycVerifyTriggered = false
            }
        }
    }

    fun addFunds(
        amount: Double,
        method: String,
        destination: String,
        utrReference: String? = null,
        onComplete: (String) -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            if (isAdmin) {
                val result = repository.depositFunds(currentUserId, amount, method, destination, utrReference)
                _isBusy.value = false
                result.onSuccess { refCode ->
                    _feedback.tryEmit("Added $${String.format("%.2f", amount)} • Ref $refCode")
                    onComplete(refCode)
                }.onFailure { err ->
                    _feedback.tryEmit(err.message ?: "Deposit failed")
                }
            } else {
                val wallet = (walletState.value as? UiState.Success)?.data
                val result = repository.submitDepositRequest(
                    userId = currentUserId,
                    clientName = wallet?.displayName?.takeIf { it.isNotBlank() } ?: currentUserName,
                    clientEmail = wallet?.kycEmail?.takeIf { it.isNotBlank() }
                        ?: initialClientEmail?.takeIf { it.isNotBlank() }
                        ?: currentUserEmail,
                    clientPhone = wallet?.kycPhone ?: initialClientPhone.orEmpty(),
                    amount = amount,
                    method = method,
                    destination = destination,
                    customRefCode = utrReference
                )
                _isBusy.value = false
                result.onSuccess { refCode ->
                    _feedback.tryEmit(
                        "Deposit request $${String.format("%.2f", amount)} sent • Admin verify karke wallet mein add karega"
                    )
                    onComplete(refCode)
                }.onFailure { err ->
                    _feedback.tryEmit(err.message ?: "Deposit request failed")
                }
            }
        }
    }

    fun approveDepositRequest(
        request: DepositRequest,
        transferAmount: Double
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.approveDepositRequestAndCreditClient(request, transferAmount)
            _isBusy.value = false
            result.onSuccess {
                _feedback.tryEmit(
                    "Transferred $${String.format("%.2f", transferAmount)} to ${request.clientName}'s wallet"
                )
            }.onFailure { err ->
                _feedback.tryEmit(err.message ?: "Transfer failed")
            }
        }
    }

    fun rejectDepositRequest(request: DepositRequest) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.rejectDepositRequest(request.id)
            _isBusy.value = false
            result.onSuccess {
                _feedback.tryEmit("Rejected deposit request from ${request.clientName}")
            }.onFailure { err ->
                _feedback.tryEmit(err.message ?: "Failed to reject request")
            }
        }
    }

    fun transferFundsToClient(
        client: UserWallet,
        amount: Double,
        note: String,
        onComplete: () -> Unit = {}
    ) = adjustClientFunds(client, amount, isDebit = false, note = note, onComplete = onComplete)

    fun adjustClientFunds(
        client: UserWallet,
        amount: Double,
        isDebit: Boolean,
        note: String,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.adminAdjustClientFunds(client.userId, amount, isDebit, note)
            _isBusy.value = false
            result.onSuccess { refCode ->
                val verb = if (isDebit) "Reduced" else "Transferred"
                _feedback.tryEmit(
                    "$verb $${String.format("%.2f", amount)} ${if (isDebit) "from" else "to"} ${client.displayName} • Ref $refCode"
                )
                onComplete()
            }.onFailure { err ->
                _feedback.tryEmit(err.message ?: "Client balance update failed")
            }
        }
    }

    fun updateClientProfile(
        client: UserWallet,
        displayName: String,
        phone: String?,
        email: String?,
        kycStatus: String,
        accountStatus: String,
        upiId: String?,
        upiPayeeName: String?,
        clearUpi: Boolean,
        qrImageBase64: String? = null,
        clearQr: Boolean = false,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.adminUpdateClientProfile(
                targetUserId = client.userId,
                displayName = displayName,
                phone = phone,
                email = email,
                kycStatus = kycStatus,
                accountStatus = accountStatus,
                upiId = upiId,
                upiPayeeName = upiPayeeName,
                clearUpi = clearUpi,
                qrImageBase64 = qrImageBase64,
                clearQr = clearQr
            )
            _isBusy.value = false
            result.onSuccess {
                val extra = buildList {
                    if (clearUpi) add("UPI deleted")
                    if (clearQr) add("QR deleted")
                }.joinToString(", ")
                val suffix = if (extra.isNotEmpty()) " ($extra)" else " ($accountStatus)"
                _feedback.tryEmit("Updated ${displayName.trim()}$suffix")
                onComplete()
            }.onFailure { err ->
                _feedback.tryEmit(err.message ?: "Failed to update client account")
            }
        }
    }

    fun adminPlaceClientTrade(
        client: UserWallet,
        instrument: MarketInstrument,
        side: OrderSide,
        orderType: OrderType,
        marginUsd: Double,
        leverage: Int,
        limitPrice: Double?,
        onComplete: () -> Unit = {}
    ) {
        val execPrice = if (orderType == OrderType.LIMIT) (limitPrice ?: 0.0) else instrument.lastPrice
        if (execPrice <= 0.0) {
            _feedback.tryEmit("Waiting for live market price...")
            return
        }
        if (marginUsd < 5.0) {
            _feedback.tryEmit("Minimum trade margin is $5.00")
            return
        }
        val notional = marginUsd * leverage
        val quantity = notional / execPrice
        val matchingOpen = managedClientPositions.value.firstOrNull {
            it.symbol == instrument.symbol &&
                it.status == PositionStatus.OPEN.name &&
                ((side == OrderSide.BUY && it.side == "LONG") || (side == OrderSide.SELL && it.side == "SHORT"))
        }

        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.placeOrder(
                userId = client.userId,
                symbol = instrument.symbol,
                baseAsset = instrument.baseAsset,
                side = side,
                orderType = orderType,
                quantity = quantity,
                executionPrice = execPrice,
                leverage = leverage,
                existingOpenPosition = matchingOpen
            )
            _isBusy.value = false
            result.onSuccess { status ->
                val sideLabel = if (side == OrderSide.BUY) "BUY" else "SELL"
                val suffix = if (status == OrderStatus.FILLED) "filled" else "limit placed"
                _feedback.tryEmit("${client.displayName}: $sideLabel ${instrument.baseAsset} $suffix @ $${formatCompactPrice(execPrice)}")
                onComplete()
            }.onFailure { err ->
                _feedback.tryEmit(err.message ?: "Client trade failed")
            }
        }
    }

    fun adminCloseClientPosition(client: UserWallet, position: Position) {
        val inst = instruments.value.firstOrNull { it.symbol == position.symbol }
        val markPrice = inst?.lastPrice?.takeIf { it > 0.0 }
            ?: OptionPricingEngine.markPriceForSymbol(position.symbol, instruments.value)
            ?: position.entryPrice
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.closePosition(client.userId, position, markPrice)
            _isBusy.value = false
            result.onSuccess { pnl ->
                val sign = if (pnl >= 0) "+" else "-"
                _feedback.tryEmit("${client.displayName}: Closed ${position.symbol} ($sign$${String.format("%.2f", kotlin.math.abs(pnl))})")
            }.onFailure { err ->
                _feedback.tryEmit(err.message ?: "Failed to close client position")
            }
        }
    }

    fun adminCancelClientOrder(client: UserWallet, order: TradeOrder) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.cancelOpenOrder(client.userId, order)
            _isBusy.value = false
            result.onSuccess {
                _feedback.tryEmit("${client.displayName}: Cancelled limit order for ${order.symbol}")
            }.onFailure { err ->
                _feedback.tryEmit(err.message ?: "Failed to cancel client order")
            }
        }
    }

    fun payoutFunds(amount: Double, method: String, destination: String, onComplete: (String) -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.payoutFunds(currentUserId, amount, method, destination)
            _isBusy.value = false
            result.onSuccess { refCode ->
                _feedback.tryEmit(
                    "Withdrawal $${String.format("%.2f", amount)} submitted • Ref $refCode • Payout within 24 hours"
                )
                onComplete(refCode)
            }.onFailure { err ->
                _feedback.tryEmit(err.message ?: "Payout failed")
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        marketDataSource.close()
    }

    private fun formatCompactPrice(p: Double): String =
        if (p >= 1000.0) String.format("%.2f", p) else if (p >= 1.0) String.format("%.3f", p) else String.format("%.4f", p)

    private companion object {
        const val TAG = "TradingViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
