package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.automirrored.outlined.ShowChart
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CandlestickChart
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.CandlestickChart
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.firebase.TradingRepository
import com.example.data.model.OrderSide
import com.example.data.model.UserWallet
import com.example.data.model.isAdminEmail
import com.example.data.remote.LiveMarketDataSource
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.clearPendingClientProfile
import com.example.ui.auth.getPendingClientEmail
import com.example.ui.auth.getPendingClientName
import com.example.ui.auth.getPendingClientPhone
import com.example.ui.auth.signOut
import com.example.ui.components.KycVerificationSheet
import com.example.ui.components.ManageUpiQrSheet
import com.example.ui.components.ShareDownloadSheet
import com.example.ui.components.recordKycSubmittedTime
import com.example.ui.components.resolveKycDisplayState
import com.example.ui.components.shareApkFileWithClient
import com.example.ui.screens.AddFundsSheet
import com.example.ui.screens.AdminManageClientSheet
import com.example.ui.screens.MarketsScreen
import com.example.ui.screens.OptionChainScreen
import com.example.ui.screens.PayoutSheet
import com.example.ui.screens.PositionsScreen
import com.example.ui.screens.TradeScreen
import com.example.ui.screens.WalletScreen
import com.example.ui.theme.DeltaCrimson
import com.example.ui.theme.DeltaMint
import com.example.ui.theme.DeltaMintContainer
import com.example.ui.theme.DeltaOrange
import com.example.ui.theme.DeltaOrangeContainer
import com.example.ui.theme.OnDeltaOrange
import com.example.ui.theme.DeltaaExchangeTheme
import com.example.ui.theme.IconSecondary
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.OnDeltaMint
import com.example.ui.theme.TerminalBorder
import com.example.ui.theme.TerminalCard
import com.example.ui.theme.TerminalSurface
import com.example.ui.viewmodel.TradingViewModel
import com.example.ui.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class MainTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    MARKETS("Home", Icons.AutoMirrored.Filled.ShowChart, Icons.AutoMirrored.Outlined.ShowChart, "nav_markets"),
    TRADE("Trade", Icons.Filled.CandlestickChart, Icons.Outlined.CandlestickChart, "nav_trade"),
    OPTIONS("Options", Icons.Filled.TableChart, Icons.Outlined.TableChart, "nav_options"),
    POSITIONS("Positions", Icons.Filled.Layers, Icons.Outlined.Layers, "nav_positions"),
    WALLET("Portfolio", Icons.Filled.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet, "nav_wallet")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DeltaaExchangeTheme {
                AppContent()
            }
        }
    }
}

@Composable
fun AppContent() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        val uid = user.uid
        val displayName = user.displayName ?: "Deltaa Trader"
        val email = user.email ?: ""
        key(uid) {
            DeltaaTradingTerminal(
                currentUserId = uid,
                userName = displayName,
                userEmail = email
            )
        }
    }
}

@Composable
private fun DeltaaTradingTerminal(
    currentUserId: String,
    userName: String,
    userEmail: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val pendingPhone = remember(currentUserId) { getPendingClientPhone(context) }
    val pendingEmail = remember(currentUserId) { getPendingClientEmail(context) }
    val pendingName = remember(currentUserId) { getPendingClientName(context) }
    val effectiveUserName = pendingName ?: userName

    val viewModel: TradingViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                val repository = TradingRepository(db)
                val marketDataSource = LiveMarketDataSource()
                TradingViewModel(
                    repository = repository,
                    marketDataSource = marketDataSource,
                    currentUserId = currentUserId,
                    currentUserName = effectiveUserName,
                    currentUserEmail = userEmail,
                    initialClientPhone = pendingPhone,
                    initialClientEmail = pendingEmail
                )
            }
        }
    )

    LaunchedEffect(currentUserId, pendingPhone, pendingEmail, pendingName) {
        if (pendingPhone != null || pendingEmail != null || pendingName != null) {
            clearPendingClientProfile(context)
        }
    }

    var activeTab by remember { mutableStateOf(MainTab.MARKETS) }
    var selectedOrderSide by remember { mutableStateOf(OrderSide.BUY) }
    var showAddFundsSheet by remember { mutableStateOf(false) }
    var showPayoutSheet by remember { mutableStateOf(false) }
    var showManageUpiQrSheet by remember { mutableStateOf(false) }
    var showShareAppSheet by remember { mutableStateOf(false) }
    var showKycSheet by remember { mutableStateOf(false) }
    var showMobileSetupSheet by remember { mutableStateOf(false) }
    var selectedClientUserId by remember { mutableStateOf<String?>(null) }
    var mobilePromptHandled by remember(currentUserId) { mutableStateOf(false) }
    var qrRefreshKey by remember { mutableIntStateOf(0) }
    var kycRefreshKey by remember { mutableIntStateOf(0) }
    var openHistorySignal by remember { mutableIntStateOf(0) }
    var submittedPayoutRef by remember { mutableStateOf<String?>(null) }
    var kycNowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    val instruments by viewModel.instruments.collectAsStateWithLifecycle()
    val activeInstrument by viewModel.activeInstrument.collectAsStateWithLifecycle()
    val activeTimeframe by viewModel.activeTimeframe.collectAsStateWithLifecycle()
    val candles by viewModel.candles.collectAsStateWithLifecycle()
    val orderBook by viewModel.orderBook.collectAsStateWithLifecycle()
    val recentTrades by viewModel.recentTrades.collectAsStateWithLifecycle()
    val connectionStatus by viewModel.connectionStatus.collectAsStateWithLifecycle()
    val walletState by viewModel.walletState.collectAsStateWithLifecycle()
    val positionsState by viewModel.positionsState.collectAsStateWithLifecycle()
    val ordersState by viewModel.ordersState.collectAsStateWithLifecycle()
    val transactionsState by viewModel.transactionsState.collectAsStateWithLifecycle()
    val portfolio by viewModel.portfolioSummary.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    val isAdmin = remember(userEmail) { isAdminEmail(userEmail) }
    val adminPaymentConfig by viewModel.adminPaymentConfig.collectAsStateWithLifecycle()
    val myDepositRequests by viewModel.myDepositRequests.collectAsStateWithLifecycle()
    val adminDepositRequests by viewModel.adminDepositRequests.collectAsStateWithLifecycle()
    val adminClientWallets by viewModel.adminClientWallets.collectAsStateWithLifecycle()
    val managedClientPositions by viewModel.managedClientPositions.collectAsStateWithLifecycle()
    val managedClientOrders by viewModel.managedClientOrders.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(selectedClientUserId) {
        viewModel.selectManagedClient(selectedClientUserId)
    }

    LaunchedEffect(walletState, pendingPhone, pendingEmail, isAdmin) {
        val loaded = (walletState as? UiState.Success)?.data
        if (!mobilePromptHandled && walletState is UiState.Success && loaded != null) {
            mobilePromptHandled = true
            val missingPhone = loaded.kycPhone.isNullOrBlank() && pendingPhone.isNullOrBlank()
            val missingEmail = loaded.kycEmail.isNullOrBlank() && pendingEmail.isNullOrBlank() && userEmail.isBlank()
            if (!isAdmin && (missingPhone || missingEmail)) {
                showMobileSetupSheet = true
            }
        }
    }

    val kycState = remember(
        currentUserId,
        portfolio.kycStatus,
        portfolio.kycUpdatedAtMillis,
        kycNowMillis
    ) {
        resolveKycDisplayState(
            context = context,
            userId = currentUserId,
            kycStatus = portfolio.kycStatus,
            kycUpdatedAtMillis = portfolio.kycUpdatedAtMillis,
            nowMillis = kycNowMillis
        )
    }

    LaunchedEffect(portfolio.kycStatus, portfolio.kycUpdatedAtMillis, currentUserId) {
        if (portfolio.kycStatus == "SUBMITTED") {
            while (true) {
                val now = System.currentTimeMillis()
                kycNowMillis = now
                val current = resolveKycDisplayState(
                    context = context,
                    userId = currentUserId,
                    kycStatus = portfolio.kycStatus,
                    kycUpdatedAtMillis = portfolio.kycUpdatedAtMillis,
                    nowMillis = now
                )
                if (current.isVerified) {
                    viewModel.markKycVerifiedAfterDelay()
                    break
                }
                delay(1000L)
            }
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.feedback.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    if (activeTab != MainTab.MARKETS) {
        BackHandler {
            activeTab = MainTab.MARKETS
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = ObsidianBg,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = TerminalCard,
                        contentColor = InkPrimary,
                        actionColor = DeltaMint
                    )
                }
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(containerColor = TerminalSurface) {
                        MainTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { activeTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                        fontSize = androidx.compose.ui.unit.TextUnit(11f, androidx.compose.ui.unit.TextUnitType.Sp)
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = DeltaOrange,
                                    selectedTextColor = DeltaOrange,
                                    indicatorColor = DeltaOrangeContainer,
                                    unselectedIconColor = IconSecondary,
                                    unselectedTextColor = InkSecondary
                                ),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = TerminalSurface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        MainTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { activeTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = DeltaOrange,
                                    selectedTextColor = DeltaOrange,
                                    indicatorColor = DeltaOrangeContainer,
                                    unselectedIconColor = IconSecondary,
                                    unselectedTextColor = InkSecondary
                                ),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    when (activeTab) {
                        MainTab.MARKETS -> MarketsScreen(
                            instruments = instruments,
                            portfolio = portfolio,
                            connectionStatus = connectionStatus,
                            isAdmin = isAdmin,
                            isKycVerified = kycState.isVerified,
                            kycRemainingMillis = kycState.remainingMillis,
                            onSelectMarket = { symbol ->
                                viewModel.selectMarket(symbol)
                                activeTab = MainTab.TRADE
                            },
                            onTradeCoin = { symbol, side ->
                                viewModel.selectMarket(symbol)
                                selectedOrderSide = side
                                activeTab = MainTab.TRADE
                            },
                            onOpenOptions = { symbol ->
                                viewModel.selectMarket(symbol)
                                activeTab = MainTab.OPTIONS
                            },
                            onRefresh = { viewModel.refreshMarket() },
                            onOpenAddFunds = { showAddFundsSheet = true },
                            onOpenPayout = {
                                submittedPayoutRef = null
                                showPayoutSheet = true
                            },
                            onOpenShareApp = { if (isAdmin) showShareAppSheet = true },
                            onOpenKyc = { showKycSheet = true },
                            onOpenWallet = { activeTab = MainTab.WALLET },
                            onOpenManageUpiQr = {
                                if (isAdmin) showManageUpiQrSheet = true else showAddFundsSheet = true
                            },
                            onEditMobileNumber = { showMobileSetupSheet = true }
                        )

                        MainTab.TRADE -> TradeScreen(
                            instruments = instruments,
                            activeInstrument = activeInstrument,
                            activeTimeframe = activeTimeframe,
                            candles = candles,
                            orderBook = orderBook,
                            recentTrades = recentTrades,
                            ordersState = ordersState,
                            connectionStatus = connectionStatus,
                            availableBalance = portfolio.availableBalance,
                            selectedOrderSide = selectedOrderSide,
                            isBusy = isBusy,
                            onSelectSymbol = { viewModel.selectMarket(it) },
                            onOrderSideChange = { selectedOrderSide = it },
                            onSelectTimeframe = { viewModel.selectTimeframe(it) },
                            onExecuteTrade = { side, type, margin, lev, limitPrice ->
                                viewModel.executeTrade(side, type, margin, lev, limitPrice)
                            },
                            onOpenAddFunds = { showAddFundsSheet = true },
                            onViewFullHistory = {
                                openHistorySignal++
                                activeTab = MainTab.POSITIONS
                            }
                        )

                        MainTab.OPTIONS -> OptionChainScreen(
                            instruments = instruments,
                            activeInstrument = activeInstrument,
                            availableBalance = portfolio.availableBalance,
                            isBusy = isBusy,
                            onSelectUnderlying = { viewModel.selectMarket(it) },
                            onExecuteOptionOrder = { contract, side, marginUsd, leverage ->
                                viewModel.executeOptionOrder(contract, side, marginUsd, leverage)
                            },
                            onOpenAddFunds = { showAddFundsSheet = true }
                        )

                        MainTab.POSITIONS -> PositionsScreen(
                            positionsState = positionsState,
                            ordersState = ordersState,
                            instruments = instruments,
                            portfolio = portfolio,
                            isBusy = isBusy,
                            openHistorySignal = openHistorySignal,
                            onClosePosition = { viewModel.closePosition(it) },
                            onCancelOrder = { viewModel.cancelOrder(it) },
                            onGoToTrade = { activeTab = MainTab.TRADE }
                        )

                        MainTab.WALLET -> WalletScreen(
                            userId = currentUserId,
                            userName = effectiveUserName,
                            userEmail = portfolio.kycEmail?.takeIf { it.isNotBlank() } ?: userEmail,
                            isAdmin = isAdmin,
                            adminPaymentConfig = adminPaymentConfig,
                            myDepositRequests = myDepositRequests,
                            adminDepositRequests = adminDepositRequests,
                            adminClientWallets = adminClientWallets,
                            portfolio = portfolio,
                            isKycVerified = kycState.isVerified,
                            kycRemainingMillis = kycState.remainingMillis,
                            qrRefreshKey = qrRefreshKey,
                            kycRefreshKey = kycRefreshKey,
                            transactionsState = transactionsState,
                            positionsState = positionsState,
                            ordersState = ordersState,
                            onOpenAddFunds = { showAddFundsSheet = true },
                            onOpenPayout = {
                                submittedPayoutRef = null
                                showPayoutSheet = true
                            },
                            onManageUpiQr = { if (isAdmin) showManageUpiQrSheet = true },
                            onOpenKyc = { showKycSheet = true },
                            onEditMobileNumber = { showMobileSetupSheet = true },
                            onOpenShareApp = { if (isAdmin) showShareAppSheet = true },
                            onShareApkDirect = {
                                if (isAdmin) {
                                    scope.launch {
                                        val res = shareApkFileWithClient(
                                            context = context,
                                            downloadUrl = portfolio.downloadLink.orEmpty(),
                                            whatsappPreferred = true
                                        )
                                        res.onFailure {
                                            viewModel.emitFeedback("Direct APK share failed; opening Link / QR options")
                                            showShareAppSheet = true
                                        }
                                    }
                                }
                            },
                            onApproveDepositRequest = { req, amt ->
                                if (isAdmin) viewModel.approveDepositRequest(req, amt)
                            },
                            onRejectDepositRequest = { req ->
                                if (isAdmin) viewModel.rejectDepositRequest(req)
                            },
                            onOpenTransferToClient = { client ->
                                if (isAdmin) selectedClientUserId = client.userId
                            },
                            onGoToPositions = { activeTab = MainTab.POSITIONS },
                            onGoToTrade = { activeTab = MainTab.TRADE },
                            onSignOut = {
                                signOut(credentialManager = credentialManager, scope = scope)
                            }
                        )
                    }
                }
            }
        }
    }

    if (showAddFundsSheet) {
        AddFundsSheet(
            userId = currentUserId,
            isAdmin = isAdmin,
            adminPaymentConfig = adminPaymentConfig,
            savedUpiId = portfolio.upiId,
            savedPayeeName = if (isAdmin) portfolio.upiPayeeName ?: userName else portfolio.upiPayeeName,
            savedQrBase64 = portfolio.qrImageBase64,
            qrRefreshKey = qrRefreshKey,
            isBusy = isBusy,
            onDismiss = { showAddFundsSheet = false },
            onOpenManageUpiQr = { if (isAdmin) showManageUpiQrSheet = true },
            onConfirmDeposit = { amount, method, destination, utrRef ->
                viewModel.addFunds(amount, method, destination, utrRef) {
                    showAddFundsSheet = false
                }
            }
        )
    }

    if (showPayoutSheet) {
        PayoutSheet(
            availableBalance = portfolio.availableBalance,
            savedUpiId = portfolio.upiId,
            isBusy = isBusy,
            submittedRefCode = submittedPayoutRef,
            onDismiss = {
                submittedPayoutRef = null
                showPayoutSheet = false
            },
            onConfirmPayout = { amount, method, destination ->
                viewModel.payoutFunds(amount, method, destination) { refCode ->
                    submittedPayoutRef = refCode
                }
            }
        )
    }

    if (isAdmin && showManageUpiQrSheet) {
        ManageUpiQrSheet(
            userId = currentUserId,
            initialUpiId = adminPaymentConfig?.upiId?.takeIf { it.isNotBlank() } ?: portfolio.upiId,
            initialPayeeName = adminPaymentConfig?.upiPayeeName?.takeIf { it.isNotBlank() }
                ?: (portfolio.upiPayeeName ?: userName),
            initialQrBase64 = adminPaymentConfig?.qrImageBase64,
            isBusy = isBusy,
            onDismiss = { showManageUpiQrSheet = false },
            onSaveUpiConfig = { upiId, payeeName, qrBase64 ->
                viewModel.saveAdminUpiConfig(upiId, payeeName, qrBase64) {
                    showManageUpiQrSheet = false
                }
            },
            onDeleteUpiConfig = {
                viewModel.deleteAdminUpiConfig {
                    qrRefreshKey++
                    showManageUpiQrSheet = false
                }
            },
            onQrUpdated = { qrRefreshKey++ }
        )
    }

    if (isAdmin && showShareAppSheet) {
        ShareDownloadSheet(
            savedDownloadLink = portfolio.downloadLink,
            isBusy = isBusy,
            onDismiss = { showShareAppSheet = false },
            onSaveDownloadLink = { link ->
                viewModel.saveDownloadLink(link)
            }
        )
    }

    if (showKycSheet) {
        KycVerificationSheet(
            userId = currentUserId,
            defaultEmail = userEmail,
            initialKycEmail = portfolio.kycEmail,
            initialKycPhone = portfolio.kycPhone,
            initialKycStatus = portfolio.kycStatus,
            isKycVerified = kycState.isVerified,
            kycRemainingMillis = kycState.remainingMillis,
            isBusy = isBusy,
            onDismiss = { showKycSheet = false },
            onKycFilesUpdated = { kycRefreshKey++ },
            onSubmitKyc = { email, phone, aadhaarAttached, livePhotoAttached ->
                viewModel.saveKycDetails(
                    email = email,
                    phone = phone,
                    aadhaarAttached = aadhaarAttached,
                    livePhotoAttached = livePhotoAttached
                ) {
                    recordKycSubmittedTime(context, currentUserId)
                    kycNowMillis = System.currentTimeMillis()
                    kycRefreshKey++
                    showKycSheet = false
                }
            }
        )
    }

    if (showMobileSetupSheet) {
        ClientMobileNumberSheet(
            initialPhone = portfolio.kycPhone.orEmpty(),
            initialEmail = portfolio.kycEmail?.takeIf { it.isNotBlank() } ?: userEmail,
            isBusy = isBusy,
            onDismiss = { showMobileSetupSheet = false },
            onSaveContact = { phone, mail ->
                viewModel.saveClientPhone(phone = phone, email = mail) {
                    showMobileSetupSheet = false
                }
            }
        )
    }

    val targetClient = remember(selectedClientUserId, adminClientWallets) {
        adminClientWallets.firstOrNull { it.userId == selectedClientUserId }
    }
    if (isAdmin && targetClient != null) {
        AdminManageClientSheet(
            client = targetClient,
            instruments = instruments,
            clientPositions = managedClientPositions,
            clientOrders = managedClientOrders,
            isBusy = isBusy,
            onDismiss = { selectedClientUserId = null },
            onAdjustFunds = { amount, isDebit, note ->
                viewModel.adjustClientFunds(targetClient, amount, isDebit, note)
            },
            onPlaceTrade = { inst, side, orderType, marginUsd, leverage, limitPrice ->
                viewModel.adminPlaceClientTrade(targetClient, inst, side, orderType, marginUsd, leverage, limitPrice)
            },
            onClosePosition = { pos ->
                viewModel.adminCloseClientPosition(targetClient, pos)
            },
            onCancelOrder = { ord ->
                viewModel.adminCancelClientOrder(targetClient, ord)
            },
            onSaveProfile = { displayName, phone, email, kycStatus, accountStatus, upiId, payeeName, clearUpi, qrBase64, clearQr ->
                viewModel.updateClientProfile(
                    client = targetClient,
                    displayName = displayName,
                    phone = phone,
                    email = email,
                    kycStatus = kycStatus,
                    accountStatus = accountStatus,
                    upiId = upiId,
                    upiPayeeName = payeeName,
                    clearUpi = clearUpi,
                    qrImageBase64 = qrBase64,
                    clearQr = clearQr
                )
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ClientMobileNumberSheet(
    initialPhone: String,
    initialEmail: String,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSaveContact: (String, String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var phoneInput by remember(initialPhone) { mutableStateOf(initialPhone) }
    var emailInput by remember(initialEmail) { mutableStateOf(initialEmail) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = TerminalSurface,
        contentColor = InkPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Client Mobile & Mail ID",
                style = MaterialTheme.typography.headlineSmall,
                color = InkPrimary
            )
            Text(
                text = "Apna 10-digit Mobile Number aur Mail ID link karein taaki aapka personal trading wallet aur profile verified rahe.",
                style = MaterialTheme.typography.bodySmall,
                color = InkSecondary
            )

            OutlinedTextField(
                value = phoneInput,
                onValueChange = { phoneInput = it; errorMsg = null },
                label = { Text("Mobile Number", color = InkSecondary) },
                placeholder = { Text("+91 9876543210", color = InkSecondary.copy(alpha = 0.6f)) },
                leadingIcon = {
                    Icon(Icons.Default.PhoneAndroid, contentDescription = "Mobile Number", tint = DeltaMint)
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = DeltaMint,
                    unfocusedBorderColor = TerminalBorder,
                    focusedTextColor = InkPrimary,
                    unfocusedTextColor = InkPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("client_mobile_setup_input")
            )

            OutlinedTextField(
                value = emailInput,
                onValueChange = { emailInput = it; errorMsg = null },
                label = { Text("Mail ID (Email)", color = InkSecondary) },
                placeholder = { Text("client@gmail.com", color = InkSecondary.copy(alpha = 0.6f)) },
                leadingIcon = {
                    Icon(Icons.Default.Email, contentDescription = "Mail ID", tint = DeltaMint)
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = DeltaMint,
                    unfocusedBorderColor = TerminalBorder,
                    focusedTextColor = InkPrimary,
                    unfocusedTextColor = InkPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("client_email_setup_input")
            )

            if (errorMsg != null) {
                Text(errorMsg ?: "", color = DeltaCrimson, style = MaterialTheme.typography.bodySmall)
            }

            Button(
                onClick = {
                    val cleanPhone = phoneInput.trim()
                    val cleanEmail = emailInput.trim()
                    if (cleanPhone.count { it.isDigit() } < 10 || cleanPhone.length > 20) {
                        errorMsg = "Enter a valid 10-digit Mobile Number"
                    } else if (cleanEmail.length !in 5..120 || !cleanEmail.contains("@") || !cleanEmail.contains(".")) {
                        errorMsg = "Enter a valid Mail ID"
                    } else {
                        onSaveContact(cleanPhone, cleanEmail)
                    }
                },
                enabled = !isBusy,
                colors = ButtonDefaults.buttonColors(containerColor = DeltaOrange, contentColor = OnDeltaOrange),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("save_client_mobile_button")
            ) {
                Text("Save Mobile & Mail", fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}
