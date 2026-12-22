package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PersonSearch
import androidx.compose.material.icons.filled.Send
import com.example.data.model.AdminPaymentConfig
import com.example.data.model.DepositRequest
import com.example.data.model.FundTransaction
import com.example.data.model.Position
import com.example.data.model.PositionStatus
import com.example.data.model.TradeOrder
import com.example.data.model.TransactionType
import com.example.data.model.UserWallet
import com.example.ui.components.Formatters
import com.example.ui.components.KycDocType
import com.example.ui.components.USDT_TO_INR_RATE
import com.example.ui.components.buildUpiPaymentUri
import com.example.ui.components.decodeBase64QrBitmap
import com.example.ui.components.formatKycRemainingTime
import com.example.ui.components.generateUpiQrBitmap
import com.example.ui.components.launchUpiPaymentApp
import com.example.ui.components.loadCustomQrBitmap
import com.example.ui.components.loadKycBitmap
import com.example.ui.theme.DeltaAmber
import com.example.ui.theme.DeltaAmberContainer
import com.example.ui.theme.DeltaCrimson
import com.example.ui.theme.DeltaCrimsonContainer
import com.example.ui.theme.DeltaMint
import com.example.ui.theme.DeltaMintContainer
import com.example.ui.theme.DeltaOrange
import com.example.ui.theme.DeltaOrangeContainer
import com.example.ui.theme.OnDeltaOrange
import com.example.ui.theme.IconSecondary
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MonoPriceStyle
import com.example.ui.theme.OnDeltaMint
import com.example.ui.theme.TerminalBorder
import com.example.ui.theme.TerminalCard
import com.example.ui.theme.TerminalElevated
import com.example.ui.theme.TerminalSurface
import com.example.ui.viewmodel.PortfolioSummary
import com.example.ui.viewmodel.UiState
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WalletScreen(
    userId: String,
    userName: String,
    userEmail: String,
    isAdmin: Boolean = false,
    adminPaymentConfig: AdminPaymentConfig? = null,
    myDepositRequests: List<DepositRequest> = emptyList(),
    adminDepositRequests: List<DepositRequest> = emptyList(),
    adminClientWallets: List<UserWallet> = emptyList(),
    portfolio: PortfolioSummary,
    isKycVerified: Boolean = false,
    kycRemainingMillis: Long = 0L,
    qrRefreshKey: Int,
    kycRefreshKey: Int,
    transactionsState: UiState<List<FundTransaction>>,
    positionsState: UiState<List<Position>> = UiState.Success(emptyList()),
    ordersState: UiState<List<TradeOrder>> = UiState.Success(emptyList()),
    onOpenAddFunds: () -> Unit,
    onOpenPayout: () -> Unit,
    onManageUpiQr: () -> Unit,
    onOpenKyc: () -> Unit,
    onEditMobileNumber: () -> Unit,
    onOpenShareApp: () -> Unit,
    onShareApkDirect: () -> Unit = {},
    onApproveDepositRequest: (DepositRequest, Double) -> Unit = { _, _ -> },
    onRejectDepositRequest: (DepositRequest) -> Unit = {},
    onOpenTransferToClient: (UserWallet) -> Unit = {},
    onGoToPositions: () -> Unit = {},
    onGoToTrade: () -> Unit = {},
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val customQrBitmap = remember(userId, qrRefreshKey, adminPaymentConfig?.qrImageBase64) {
        loadCustomQrBitmap(context, userId) ?: decodeBase64QrBitmap(adminPaymentConfig?.qrImageBase64)
    }
    val kycVerified = isKycVerified || portfolio.kycStatus == "VERIFIED"
    val kycPending = !kycVerified && portfolio.kycStatus == "SUBMITTED"
    val adminUpiId = adminPaymentConfig?.upiId?.takeIf { it.isNotBlank() } ?: portfolio.upiId
    val adminPayee = adminPaymentConfig?.upiPayeeName?.takeIf { it.isNotBlank() } ?: (portfolio.upiPayeeName ?: userName)
    val generatedPreview = remember(adminUpiId, adminPayee) {
        val id = adminUpiId?.trim().orEmpty()
        if (id.contains("@") && id.length >= 3) {
            generateUpiQrBitmap(buildUpiPaymentUri(id, adminPayee), 220)
        } else null
    }
    val previewQr = customQrBitmap ?: generatedPreview

    var selectedSubTab by remember { mutableStateOf(PortfolioSubTab.BALANCES) }
    var balancesVisible by remember { mutableStateOf(true) }
    var showAccountMenu by remember { mutableStateOf(false) }
    var showPnlAnalytics by remember { mutableStateOf(false) }
    var showHistorySheet by remember { mutableStateOf(false) }
    var showFeeVoucherInfo by remember { mutableStateOf(false) }
    var clientSearchQuery by remember { mutableStateOf("") }

    val pendingAdminRequests = remember(adminDepositRequests) {
        adminDepositRequests.filter { it.status == "PENDING" }
    }
    val clientWalletsOnly = remember(adminClientWallets, userId, clientSearchQuery) {
        val q = clientSearchQuery.trim().lowercase()
        adminClientWallets
            .filter { it.userId != userId }
            .filter { w ->
                q.isEmpty() ||
                    w.displayName.lowercase().contains(q) ||
                    w.kycPhone.orEmpty().lowercase().contains(q) ||
                    w.kycEmail.orEmpty().lowercase().contains(q) ||
                    w.userId.lowercase().contains(q)
            }
    }

    val openPositions = remember(positionsState) {
        (positionsState as? UiState.Success)?.data?.filter { it.status == PositionStatus.OPEN.name }.orEmpty()
    }
    val allOrders = remember(ordersState) {
        (ordersState as? UiState.Success)?.data.orEmpty()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Top Header: Main [Isolated] ... v
        PortfolioTopBar(onOpenAccountMenu = { showAccountMenu = true })

        // Olive/Gold KYC Banner (matches screenshot when KYC not verified)
        if (!kycVerified) {
            PortfolioKycBanner(
                isPending = kycPending,
                remainingMillis = kycRemainingMillis,
                onCompleteKyc = onOpenKyc
            )
        }

        // Scrollable Sub-Tabs + History Icon
        PortfolioSubTabBar(
            selectedTab = selectedSubTab,
            onSelectTab = { selectedSubTab = it },
            onOpenHistory = { showHistorySheet = true }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!isAdmin && portfolio.accountStatus == "SUSPENDED") {
                item {
                    Surface(
                        color = DeltaCrimsonContainer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, DeltaCrimson.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
                            .testTag("client_account_suspended_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Default.Block, contentDescription = "Suspended", tint = DeltaCrimson)
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "ACCOUNT SUSPENDED BY ADMIN",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = DeltaCrimson,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Trading aur deposits/payouts abhi temporarily paused hain. Admin se contact karein.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkPrimary
                                )
                            }
                        }
                    }
                }
            }

            when (selectedSubTab) {
                PortfolioSubTab.BALANCES -> {
                    item {
                        AccountValueCard(
                            portfolio = portfolio,
                            balancesVisible = balancesVisible,
                            onToggleVisibility = { balancesVisible = !balancesVisible },
                            onOpenPnlAnalytics = { showPnlAnalytics = true },
                            onWithdraw = onOpenPayout,
                            onAddFunds = onOpenAddFunds
                        )
                    }

                    item {
                        FnoWalletCard(
                            portfolio = portfolio,
                            balancesVisible = balancesVisible
                        )
                    }

                    item {
                        SimpleWalletRowCard(
                            title = "Spot Wallet",
                            usdAmount = 0.0,
                            balancesVisible = balancesVisible,
                            showArrow = true,
                            onClick = onOpenAddFunds
                        )
                    }

                    item {
                        SimpleWalletRowCard(
                            title = "Fee Voucher",
                            usdAmount = 0.0,
                            balancesVisible = balancesVisible,
                            showArrow = false,
                            onClick = { showFeeVoucherInfo = true }
                        )
                    }

                    item {
                        ConversionRateFooter()
                    }

                    // Admin Panel (scrolled neatly below first screen fold so screenshot matches same-to-same)
                    if (isAdmin) {
                        item {
                            Spacer(modifier = Modifier.height(6.dp))
                            Surface(
                                color = TerminalCard,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, TerminalBorder, RoundedCornerShape(16.dp))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(54.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(if (previewQr != null) Color.White else TerminalElevated)
                                                .border(1.dp, TerminalBorder, RoundedCornerShape(10.dp))
                                                .padding(4.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (previewQr != null) {
                                                Image(
                                                    bitmap = previewQr.asImageBitmap(),
                                                    contentDescription = "Saved UPI QR",
                                                    modifier = Modifier.fillMaxSize(),
                                                    contentScale = ContentScale.Fit
                                                )
                                            } else {
                                                Icon(
                                                    imageVector = Icons.Default.QrCode2,
                                                    contentDescription = "UPI QR Setup",
                                                    tint = DeltaMint,
                                                    modifier = Modifier.size(28.dp)
                                                )
                                            }
                                        }

                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = "ADMIN UPI ID & QR PAYMENT",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = DeltaMint
                                            )
                                            Text(
                                                text = adminUpiId?.takeIf { it.isNotBlank() } ?: "No UPI ID added yet",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = InkPrimary
                                            )
                                            Text(
                                                text = if (customQrBitmap != null) {
                                                    "Custom QR photo synced to clients"
                                                } else if (!adminUpiId.isNullOrBlank()) {
                                                    "Scannable UPI QR ready for clients"
                                                } else {
                                                    "Add Admin UPI ID or upload QR for client deposits"
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = InkSecondary
                                            )
                                        }
                                    }

                                    OutlinedButton(
                                        onClick = onManageUpiQr,
                                        border = BorderStroke(1.dp, DeltaOrange.copy(alpha = 0.7f)),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = DeltaOrange),
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                        modifier = Modifier.testTag("manage_upi_qr_button")
                                    ) {
                                        Text(if (adminUpiId.isNullOrBlank() && customQrBitmap == null) "Add UPI/QR" else "Edit / Delete")
                                    }
                                }
                            }
                        }

                        item {
                            Surface(
                                color = TerminalCard,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, TerminalBorder, RoundedCornerShape(16.dp))
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(46.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(DeltaMintContainer)
                                                .border(1.dp, DeltaMint.copy(alpha = 0.4f), RoundedCornerShape(10.dp)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Share,
                                                contentDescription = "Share App & Download Link",
                                                tint = DeltaMint,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = "CLIENT SHARE & WHATSAPP APK",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = DeltaMint
                                            )
                                            Text(
                                                text = "Share Deltaa Exchange APK with Clients",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = InkPrimary
                                            )
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Button(
                                            onClick = onShareApkDirect,
                                            colors = ButtonDefaults.buttonColors(containerColor = DeltaOrange, contentColor = OnDeltaOrange),
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("wallet_share_apk_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Android,
                                                contentDescription = "Send APK on WhatsApp",
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("WhatsApp APK", fontWeight = FontWeight.Bold)
                                        }
                                        OutlinedButton(
                                            onClick = onOpenShareApp,
                                            border = BorderStroke(1.dp, DeltaOrange.copy(alpha = 0.7f)),
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = DeltaOrange),
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("wallet_share_app_button")
                                        ) {
                                            Text("Link / QR", fontWeight = FontWeight.SemiBold)
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            Text(
                                text = "ADMIN: CLIENT DEPOSIT REQUESTS (${pendingAdminRequests.size})",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (pendingAdminRequests.isNotEmpty()) DeltaAmber else InkMuted,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                        }

                        if (pendingAdminRequests.isEmpty()) {
                            item {
                                Surface(
                                    color = TerminalCard,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, TerminalBorder, RoundedCornerShape(14.dp))
                                ) {
                                    Text(
                                        text = "No pending client deposit requests right now.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = InkSecondary,
                                        modifier = Modifier.padding(14.dp)
                                    )
                                }
                            }
                        } else {
                            items(pendingAdminRequests, key = { "req_${it.id}" }) { req ->
                                AdminDepositRequestCard(
                                    request = req,
                                    onApprove = { amt -> onApproveDepositRequest(req, amt) },
                                    onReject = { onRejectDepositRequest(req) }
                                )
                            }
                        }

                        item {
                            Text(
                                text = "ADMIN: MANAGE CLIENT IDS (${clientWalletsOnly.size})",
                                style = MaterialTheme.typography.labelSmall,
                                color = DeltaMint,
                                modifier = Modifier.padding(top = 4.dp, start = 4.dp, end = 4.dp)
                            )
                        }

                        item {
                            OutlinedTextField(
                                value = clientSearchQuery,
                                onValueChange = { clientSearchQuery = it },
                                placeholder = {
                                    Text("Search client by mobile, name or email...", color = InkMuted)
                                },
                                leadingIcon = {
                                    Icon(Icons.Default.PersonSearch, contentDescription = "Search Clients", tint = DeltaMint)
                                },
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
                                    .testTag("admin_client_search_input")
                            )
                        }

                        if (clientWalletsOnly.isEmpty()) {
                            item {
                                Surface(
                                    color = TerminalCard,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, TerminalBorder, RoundedCornerShape(14.dp))
                                ) {
                                    Text(
                                        text = "Clients who sign in via your shared link appear here with $0.00 balance ready for fund transfer.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = InkSecondary,
                                        modifier = Modifier.padding(14.dp)
                                    )
                                }
                            }
                        } else {
                            items(clientWalletsOnly, key = { "client_${it.userId}" }) { client ->
                                AdminClientWalletRow(
                                    client = client,
                                    onTransferClick = { onOpenTransferToClient(client) }
                                )
                            }
                        }
                    } else if (myDepositRequests.isNotEmpty()) {
                        item {
                            Text(
                                text = "MY DEPOSIT REQUESTS",
                                style = MaterialTheme.typography.labelSmall,
                                color = DeltaAmber,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                        }
                        items(myDepositRequests, key = { "myreq_${it.id}" }) { req ->
                            ClientDepositRequestRow(request = req)
                        }
                    }
                }

                PortfolioSubTab.POSITIONS -> {
                    if (openPositions.isEmpty()) {
                        item {
                            EmptyPortfolioSubTabCard(
                                title = "No Open Positions",
                                subtitle = "Place a Buy or Sell order to see live positions here.",
                                buttonLabel = "Start Trading",
                                onAction = onGoToTrade
                            )
                        }
                    } else {
                        items(openPositions, key = { "ppos_${it.id}" }) { pos ->
                            val isBuy = pos.side == "LONG" || pos.side == "BUY"
                            Surface(
                                color = TerminalCard,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, TerminalBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onGoToPositions() }
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(pos.symbol, color = InkPrimary, fontWeight = FontWeight.Bold)
                                        Text(
                                            text = "${pos.side} • ${pos.leverage}x",
                                            color = if (isBuy) DeltaMint else DeltaCrimson,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = Formatters.formatUsd(pos.marginUsed),
                                            style = MonoPriceStyle.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold),
                                            color = InkPrimary
                                        )
                                        Text(
                                            text = "Entry $${Formatters.formatPrice(pos.entryPrice)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = InkSecondary
                                        )
                                    }
                                }
                            }
                        }
                        item {
                            OutlinedButton(
                                onClick = onGoToPositions,
                                border = BorderStroke(1.dp, DeltaOrange),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = DeltaOrange),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Manage All Positions", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                PortfolioSubTab.ORDERS -> {
                    if (allOrders.isEmpty() && myDepositRequests.isEmpty()) {
                        item {
                            EmptyPortfolioSubTabCard(
                                title = "No Orders Yet",
                                subtitle = "Your active and filled trades will appear here.",
                                buttonLabel = "Trade Now",
                                onAction = onGoToTrade
                            )
                        }
                    } else {
                        items(allOrders.take(20), key = { "pord_${it.id}" }) { ord ->
                            val isBuy = ord.side == "BUY"
                            Surface(
                                color = TerminalCard,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, TerminalBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(ord.symbol, color = InkPrimary, fontWeight = FontWeight.Bold)
                                        Text(
                                            text = "${ord.side} • ${ord.orderType} • ${ord.status}",
                                            color = if (isBuy) DeltaMint else DeltaCrimson,
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                    Text(
                                        text = Formatters.formatUsd(ord.totalValue),
                                        style = MonoPriceStyle.copy(fontSize = 14.sp, fontWeight = FontWeight.Bold),
                                        color = InkPrimary
                                    )
                                }
                            }
                        }
                    }
                }

                PortfolioSubTab.STOP_ORDERS -> {
                    item {
                        EmptyPortfolioSubTabCard(
                            title = "No Stop Orders",
                            subtitle = "Manage risk with market or limit orders from the Trade screen.",
                            buttonLabel = "Open Trade",
                            onAction = onGoToTrade
                        )
                    }
                }

                PortfolioSubTab.AUTOMATIONS -> {
                    item {
                        EmptyPortfolioSubTabCard(
                            title = "No Active Automations",
                            subtitle = "Automated strategies will appear here when enabled.",
                            buttonLabel = "Explore Markets",
                            onAction = onGoToTrade
                        )
                    }
                }
            }
        }
    }

    if (showAccountMenu) {
        PortfolioAccountMenuSheet(
            userName = userName,
            userEmail = userEmail,
            phoneNumber = portfolio.kycPhone,
            isAdmin = isAdmin,
            isKycVerified = kycVerified,
            onEditMobileNumber = onEditMobileNumber,
            onOpenKyc = onOpenKyc,
            onManageUpiQr = onManageUpiQr,
            onOpenShareApp = onOpenShareApp,
            onShareApkDirect = onShareApkDirect,
            onSignOut = onSignOut,
            onDismiss = { showAccountMenu = false }
        )
    }

    if (showPnlAnalytics) {
        PnlAnalyticsSheet(
            portfolio = portfolio,
            onDismiss = { showPnlAnalytics = false }
        )
    }

    if (showHistorySheet) {
        PortfolioHistorySheet(
            transactionsState = transactionsState,
            onRenderRow = { tx -> TransactionRow(tx = tx) },
            onDismiss = { showHistorySheet = false }
        )
    }

    if (showFeeVoucherInfo) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showFeeVoucherInfo = false },
            sheetState = sheetState,
            containerColor = TerminalSurface,
            contentColor = InkPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Fee Voucher", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = InkPrimary)
                Text(
                    text = "Aapka current fee voucher balance ₹0.00 ($0.00) hai. Promotional closing fee discounts automatically apply hote hain.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkSecondary
                )
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = { showFeeVoucherInfo = false },
                    colors = ButtonDefaults.buttonColors(containerColor = DeltaOrange, contentColor = Color.White),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Got it", fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun EmptyPortfolioSubTabCard(
    title: String,
    subtitle: String,
    buttonLabel: String,
    onAction: () -> Unit
) {
    Surface(
        color = TerminalCard,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, TerminalBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Default.AccountBalanceWallet,
                contentDescription = title,
                tint = DeltaMint,
                modifier = Modifier.size(34.dp)
            )
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = InkPrimary)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = InkSecondary,
                textAlign = TextAlign.Center
            )
            Button(
                onClick = onAction,
                colors = ButtonDefaults.buttonColors(containerColor = DeltaOrange, contentColor = Color.White),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(buttonLabel, fontWeight = FontWeight.Bold)
            }
        }
    }
}


@Composable
private fun WalletStat(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.bodySmall, color = InkMuted)
        Text(
            text = value,
            style = MonoPriceStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
            color = InkPrimary
        )
    }
}

@Composable
private fun TransactionRow(tx: FundTransaction) {
    val isDeposit = TransactionType.safeValueOf(tx.type) == TransactionType.DEPOSIT
    val icon = if (isDeposit) Icons.Default.ArrowDownward else Icons.Default.ArrowUpward
    val accent = if (isDeposit) DeltaMint else DeltaCrimson
    val bg = if (isDeposit) DeltaMintContainer else DeltaCrimsonContainer

    Surface(
        color = TerminalCard,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, TerminalBorder, RoundedCornerShape(14.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(bg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = tx.type,
                        tint = accent,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column {
                    Text(
                        text = "${if (isDeposit) "Fund Added" else "Withdrawal Requested"} • ${tx.method}",
                        style = MaterialTheme.typography.titleSmall,
                        color = InkPrimary
                    )
                    Text(
                        text = if (isDeposit) {
                            "${tx.destination} • ${tx.referenceCode}"
                        } else {
                            "Payout within 24 hours • ${tx.destination} • ${tx.referenceCode}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isDeposit) InkSecondary else DeltaAmber
                    )
                    Text(
                        text = Formatters.formatTimestamp(tx.createdAt),
                        style = MaterialTheme.typography.bodySmall,
                        color = InkMuted
                    )
                }
            }

            Text(
                text = "${if (isDeposit) "+" else "-"}${Formatters.formatUsd(tx.amount)}",
                style = MonoPriceStyle.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold),
                color = accent
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddFundsSheet(
    userId: String,
    isAdmin: Boolean = false,
    adminPaymentConfig: AdminPaymentConfig? = null,
    savedUpiId: String?,
    savedPayeeName: String?,
    savedQrBase64: String? = null,
    qrRefreshKey: Int,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onOpenManageUpiQr: () -> Unit,
    onConfirmDeposit: (amount: Double, method: String, destination: String, utrRef: String?) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val effectiveSavedUpi = if (isAdmin) {
        adminPaymentConfig?.upiId?.takeIf { it.isNotBlank() } ?: savedUpiId
    } else {
        savedUpiId?.takeIf { it.isNotBlank() } ?: adminPaymentConfig?.upiId?.takeIf { it.isNotBlank() }
    }
    val effectivePayeeName = if (isAdmin) {
        adminPaymentConfig?.upiPayeeName?.takeIf { it.isNotBlank() } ?: savedPayeeName
    } else {
        savedPayeeName?.takeIf { it.isNotBlank() }
            ?: adminPaymentConfig?.upiPayeeName?.takeIf { it.isNotBlank() }
            ?: "Deltaa Exchange"
    }

    var amountText by remember { mutableStateOf(if (isAdmin) "100" else "1000") }
    var selectedMethod by remember { mutableStateOf("UPI QR Scan") }
    var upiInput by remember(effectiveSavedUpi) { mutableStateOf(effectiveSavedUpi ?: "") }
    var destinationText by remember { mutableStateOf("HDFC / IMPS Bank") }
    var utrText by remember { mutableStateOf("") }
    var infoMsg by remember { mutableStateOf<String?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val methods = listOf("UPI QR Scan", "UPI Instant", "IMPS / NEFT Bank", "USDT TRC-20")
    val isUpiFlow = selectedMethod == "UPI QR Scan" || selectedMethod == "UPI Instant"

    val amountUsdt = amountText.toDoubleOrNull() ?: 0.0
    val amountInr = amountUsdt * USDT_TO_INR_RATE

    val customQrBitmap = remember(userId, qrRefreshKey, isAdmin, savedQrBase64, adminPaymentConfig?.qrImageBase64) {
        if (isAdmin) {
            loadCustomQrBitmap(context, userId) ?: decodeBase64QrBitmap(adminPaymentConfig?.qrImageBase64)
        } else {
            decodeBase64QrBitmap(savedQrBase64) ?: decodeBase64QrBitmap(adminPaymentConfig?.qrImageBase64)
        }
    }
    val activeUpi = if (isAdmin) {
        upiInput.trim().ifBlank { effectiveSavedUpi?.trim().orEmpty() }
    } else {
        effectiveSavedUpi?.trim().orEmpty()
    }
    val activePayee = effectivePayeeName?.trim().orEmpty().ifBlank { "Deltaa Exchange" }
    val upiUri = remember(activeUpi, activePayee, amountInr) {
        if (activeUpi.contains("@") && activeUpi.length >= 3) {
            buildUpiPaymentUri(activeUpi, activePayee, amountInr.takeIf { it > 0.0 })
        } else ""
    }
    val generatedQrBitmap = remember(upiUri) {
        if (upiUri.isNotBlank()) generateUpiQrBitmap(upiUri, 440) else null
    }
    val displayQr = if (selectedMethod == "UPI QR Scan") {
        customQrBitmap ?: generatedQrBitmap
    } else {
        generatedQrBitmap ?: customQrBitmap
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = TerminalSurface,
        contentColor = InkPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Add Funds to Wallet", style = MaterialTheme.typography.headlineSmall, color = InkPrimary)
                if (isAdmin) {
                    TextButton(onClick = onOpenManageUpiQr) {
                        Text("Setup UPI / QR", color = DeltaOrange, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            if (!isAdmin) {
                Surface(
                    color = DeltaMintContainer,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, DeltaMint.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                ) {
                    Text(
                        text = "Pay karke UTR/Ref submit karein — Admin verify karke turant aapke wallet mein balance transfer karega.",
                        style = MaterialTheme.typography.bodySmall,
                        color = DeltaMint,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it; errorMsg = null },
                label = { Text("Deposit Amount (USDT)", color = InkSecondary) },
                supportingText = {
                    if (amountUsdt > 0.0) {
                        Text(
                            text = "Approx. ₹${String.format(Locale.US, "%,.2f", amountInr)} INR (1 USDT ≈ ₹$USDT_TO_INR_RATE)",
                            color = DeltaMint
                        )
                    }
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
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
                    .testTag("deposit_amount_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("100", "500", "1000", "5000").forEach { preset ->
                    Surface(
                        color = TerminalElevated,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, TerminalBorder),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { amountText = preset; errorMsg = null }
                    ) {
                        Text(
                            text = "+$$preset",
                            style = MaterialTheme.typography.labelMedium,
                            color = DeltaOrange,
                            modifier = Modifier.padding(vertical = 8.dp),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            Text("Payment Method", style = MaterialTheme.typography.labelMedium, color = InkSecondary)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                methods.chunked(2).forEach { rowMethods ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowMethods.forEach { method ->
                            val selected = selectedMethod == method
                            Surface(
                                color = if (selected) DeltaOrangeContainer else TerminalCard,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, if (selected) DeltaOrange else TerminalBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { selectedMethod = method; errorMsg = null }
                            ) {
                                Text(
                                    text = method,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) DeltaOrange else InkPrimary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (isUpiFlow) {
                if (isAdmin) {
                    OutlinedTextField(
                        value = upiInput,
                        onValueChange = { upiInput = it; errorMsg = null },
                        label = { Text("Admin UPI ID (e.g. name@okaxis / merchant@ybl)", color = InkSecondary) },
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
                            .testTag("deposit_upi_id_input")
                    )
                } else if (activeUpi.isNotBlank()) {
                    Surface(
                        color = TerminalCard,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, TerminalBorder, RoundedCornerShape(12.dp))
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "ADMIN PAYMENT UPI (${activePayee.uppercase()})",
                                style = MaterialTheme.typography.labelSmall,
                                color = DeltaMint
                            )
                            Text(
                                text = activeUpi,
                                style = MaterialTheme.typography.titleSmall,
                                color = InkPrimary
                            )
                        }
                    }
                }

                // Scannable QR Card + Direct UPI App Launcher
                Surface(
                    color = TerminalCard,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, TerminalBorder, RoundedCornerShape(16.dp))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (displayQr != null) {
                            Text(
                                text = "Scan QR with GPay, PhonePe, Paytm or BHIM",
                                style = MaterialTheme.typography.labelMedium,
                                color = DeltaMint
                            )
                            Box(
                                modifier = Modifier
                                    .size(182.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.White)
                                    .padding(8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    bitmap = displayQr.asImageBitmap(),
                                    contentDescription = "Scan UPI QR Code",
                                    modifier = Modifier.size(166.dp),
                                    contentScale = ContentScale.Fit
                                )
                            }
                        } else if (isAdmin) {
                            Text(
                                text = "Enter your UPI ID above or upload a QR photo to generate your payment QR.",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary,
                                textAlign = TextAlign.Center
                            )
                            OutlinedButton(
                                onClick = onOpenManageUpiQr,
                                border = BorderStroke(1.dp, DeltaOrange),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = DeltaOrange),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Default.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Add UPI ID or Upload QR Photo")
                            }
                        } else {
                            Text(
                                text = "Admin payment QR/UPI abhi set nahi hai. Please select IMPS / Bank or USDT TRC-20, ya Admin se contact karein.",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary,
                                textAlign = TextAlign.Center
                            )
                        }

                        if (activeUpi.contains("@")) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(activeUpi))
                                        infoMsg = "Copied UPI ID: $activeUpi"
                                    },
                                    border = BorderStroke(1.dp, TerminalBorder),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = InkPrimary),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = "Copy UPI", modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Copy UPI")
                                }

                                Button(
                                    onClick = {
                                        if (upiUri.isNotBlank()) {
                                            val launched = launchUpiPaymentApp(context, upiUri)
                                            if (!launched) {
                                                infoMsg = "No UPI app found on device. Scan QR or enter UTR below."
                                            }
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = DeltaOrange,
                                        contentColor = OnDeltaOrange
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("open_upi_app_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "Open UPI App", modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Pay via App")
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = utrText,
                    onValueChange = { utrText = it; errorMsg = null },
                    label = { Text("UPI Ref / 12-Digit UTR No. (Optional)", color = InkSecondary) },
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
                        .testTag("deposit_utr_input")
                )
            } else {
                OutlinedTextField(
                    value = destinationText,
                    onValueChange = { destinationText = it; errorMsg = null },
                    label = { Text("Source Account / Wallet Address", color = InkSecondary) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = DeltaMint,
                        unfocusedBorderColor = TerminalBorder,
                        focusedTextColor = InkPrimary,
                        unfocusedTextColor = InkPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (infoMsg != null) {
                Text(infoMsg ?: "", color = DeltaAmber, style = MaterialTheme.typography.bodySmall)
            }
            if (errorMsg != null) {
                Text(errorMsg ?: "", color = DeltaCrimson, style = MaterialTheme.typography.bodySmall)
            }

            Button(
                onClick = {
                    val amt = amountText.toDoubleOrNull() ?: 0.0
                    val dest = if (isUpiFlow) {
                        activeUpi.ifBlank { if (customQrBitmap != null) "UPI QR Verified" else "" }
                    } else {
                        destinationText.trim()
                    }
                    when {
                        amt < 1.0 -> errorMsg = "Enter a valid deposit amount ($1.00 minimum)"
                        isUpiFlow && dest.isBlank() -> errorMsg = if (isAdmin) {
                            "Enter a UPI ID or upload a QR photo first"
                        } else {
                            "Admin payment UPI/QR is not set yet. Use IMPS / USDT."
                        }
                        !isUpiFlow && dest.length < 2 -> errorMsg = "Enter a valid payment source"
                        else -> onConfirmDeposit(amt, selectedMethod, dest, utrText.trim().takeIf { it.isNotBlank() })
                    }
                },
                enabled = !isBusy,
                colors = ButtonDefaults.buttonColors(containerColor = DeltaOrange, contentColor = OnDeltaOrange),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("confirm_deposit_button")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = OnDeltaOrange, strokeWidth = 2.dp)
                } else {
                    Text(
                        text = if (isAdmin) "Credit Admin Wallet" else "Submit Deposit Request to Admin",
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@Composable
private fun AdminDepositRequestCard(
    request: DepositRequest,
    onApprove: (Double) -> Unit,
    onReject: () -> Unit
) {
    var transferAmountText by remember(request.id, request.amount) {
        mutableStateOf(
            if (request.amount % 1.0 == 0.0) request.amount.toInt().toString()
            else String.format(Locale.US, "%.2f", request.amount)
        )
    }
    var err by remember { mutableStateOf<String?>(null) }

    Surface(
        color = TerminalCard,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, DeltaAmber.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = request.clientName,
                        style = MaterialTheme.typography.titleSmall,
                        color = InkPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = buildString {
                            if (request.clientPhone.isNotBlank()) append("${request.clientPhone} • ")
                            append(request.clientEmail.ifBlank { request.userId.take(10) })
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary
                    )
                }
                Surface(color = DeltaAmberContainer, shape = RoundedCornerShape(6.dp)) {
                    Text(
                        text = "PENDING",
                        style = MaterialTheme.typography.labelSmall,
                        color = DeltaAmber,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Text(
                text = "Requested: ${Formatters.formatUsd(request.amount)} • ${request.method} • Ref: ${request.referenceCode}",
                style = MaterialTheme.typography.bodySmall,
                color = DeltaMint
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = transferAmountText,
                    onValueChange = { transferAmountText = it; err = null },
                    label = { Text("Transfer USD", color = InkSecondary) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = DeltaMint,
                        unfocusedBorderColor = TerminalBorder,
                        focusedTextColor = InkPrimary,
                        unfocusedTextColor = InkPrimary
                    ),
                    modifier = Modifier.weight(1f)
                )

                Surface(
                    color = DeltaOrangeContainer,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, DeltaOrange),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { transferAmountText = "1000"; err = null }
                ) {
                    Text(
                        text = "$1000",
                        style = MaterialTheme.typography.labelMedium,
                        color = DeltaOrange,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp)
                    )
                }
            }

            if (err != null) {
                Text(err ?: "", style = MaterialTheme.typography.bodySmall, color = DeltaCrimson)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onReject,
                    border = BorderStroke(1.dp, DeltaCrimson.copy(alpha = 0.6f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = DeltaCrimson),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(0.4f)
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Reject", modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Reject")
                }

                Button(
                    onClick = {
                        val amt = transferAmountText.toDoubleOrNull() ?: 0.0
                        if (amt < 1.0) {
                            err = "Enter valid amount"
                        } else {
                            onApprove(amt)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DeltaOrange, contentColor = OnDeltaOrange),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(0.6f)
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = "Approve", modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Approve & Transfer", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun AdminClientWalletRow(
    client: UserWallet,
    onTransferClick: () -> Unit
) {
    val isSuspended = client.accountStatus == "SUSPENDED"
    Surface(
        color = TerminalCard,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                1.dp,
                if (isSuspended) DeltaCrimson.copy(alpha = 0.5f) else TerminalBorder,
                RoundedCornerShape(14.dp)
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = client.displayName.ifBlank { "Deltaa Client" },
                        style = MaterialTheme.typography.titleSmall,
                        color = InkPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    if (isSuspended) {
                        Surface(color = DeltaCrimsonContainer, shape = RoundedCornerShape(4.dp)) {
                            Text(
                                text = "SUSPENDED",
                                style = MaterialTheme.typography.labelSmall,
                                color = DeltaCrimson,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
                Text(
                    text = buildString {
                        append(client.kycPhone?.takeIf { it.isNotBlank() } ?: "No Mobile")
                        val mail = client.kycEmail?.takeIf { it.isNotBlank() }
                        if (mail != null) append(" • $mail")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary
                )
                val hasClientUpi = !client.upiId.isNullOrBlank()
                val hasClientQr = !client.qrImageBase64.isNullOrBlank()
                if (hasClientUpi || hasClientQr) {
                    val paymentSummary = buildList {
                        if (hasClientUpi) add("UPI: ${client.upiId}")
                        if (hasClientQr) add("Custom QR")
                    }.joinToString(" • ")
                    Text(
                        text = paymentSummary,
                        style = MaterialTheme.typography.labelSmall,
                        color = InkMuted
                    )
                }
                Text(
                    text = "Wallet Balance: ${Formatters.formatUsd(client.cashBalance)}",
                    style = MonoPriceStyle.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold),
                    color = DeltaMint
                )
            }

            Button(
                onClick = onTransferClick,
                colors = ButtonDefaults.buttonColors(containerColor = DeltaOrange, contentColor = OnDeltaOrange),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier.testTag("admin_transfer_client_${client.userId}")
            ) {
                Icon(Icons.Default.ManageAccounts, contentDescription = "Manage Client", modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Manage", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun ClientDepositRequestRow(request: DepositRequest) {
    val (accent, container, statusLabel) = when (request.status) {
        "APPROVED" -> Triple(DeltaMint, DeltaMintContainer, "CREDITED ${Formatters.formatUsd(request.creditedAmount)}")
        "REJECTED" -> Triple(DeltaCrimson, DeltaCrimsonContainer, "REJECTED")
        else -> Triple(DeltaAmber, DeltaAmberContainer, "PENDING ADMIN")
    }
    Surface(
        color = TerminalCard,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, TerminalBorder, RoundedCornerShape(14.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "${Formatters.formatUsd(request.amount)} • ${request.method}",
                    style = MaterialTheme.typography.titleSmall,
                    color = InkPrimary
                )
                Text(
                    text = "Ref: ${request.referenceCode} • ${Formatters.formatTimestamp(request.createdAt)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary
                )
            }
            Surface(color = container, shape = RoundedCornerShape(6.dp)) {
                Text(
                    text = statusLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminTransferToClientSheet(
    client: UserWallet,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onConfirmTransfer: (amount: Double, note: String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var amountText by remember { mutableStateOf("1000") }
    var noteText by remember { mutableStateOf("Admin Wallet Credit") }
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
                text = "Transfer Funds to Client",
                style = MaterialTheme.typography.headlineSmall,
                color = InkPrimary
            )
            Text(
                text = "${client.displayName} • ${client.kycPhone ?: client.kycEmail ?: client.userId}",
                style = MaterialTheme.typography.bodySmall,
                color = InkSecondary
            )
            Text(
                text = "Current Balance: ${Formatters.formatUsd(client.cashBalance)}",
                style = MaterialTheme.typography.labelLarge,
                color = DeltaMint
            )

            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it; errorMsg = null },
                label = { Text("Transfer Amount (USDT)", color = InkSecondary) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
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
                    .testTag("admin_transfer_amount_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("100", "500", "1000", "5000").forEach { preset ->
                    Surface(
                        color = TerminalElevated,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, TerminalBorder),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { amountText = preset; errorMsg = null }
                    ) {
                        Text(
                            text = "+$$preset",
                            style = MaterialTheme.typography.labelMedium,
                            color = DeltaOrange,
                            modifier = Modifier.padding(vertical = 8.dp),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            OutlinedTextField(
                value = noteText,
                onValueChange = { noteText = it },
                label = { Text("Note / Reference", color = InkSecondary) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = DeltaMint,
                    unfocusedBorderColor = TerminalBorder,
                    focusedTextColor = InkPrimary,
                    unfocusedTextColor = InkPrimary
                ),
                modifier = Modifier.fillMaxWidth()
            )

            if (errorMsg != null) {
                Text(errorMsg ?: "", color = DeltaCrimson, style = MaterialTheme.typography.bodySmall)
            }

            Button(
                onClick = {
                    val amt = amountText.toDoubleOrNull() ?: 0.0
                    if (amt < 1.0) {
                        errorMsg = "Enter a valid transfer amount ($1.00 minimum)"
                    } else {
                        onConfirmTransfer(amt, noteText.trim().ifBlank { "Admin Wallet Credit" })
                    }
                },
                enabled = !isBusy,
                colors = ButtonDefaults.buttonColors(containerColor = DeltaOrange, contentColor = OnDeltaOrange),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("confirm_admin_client_transfer_button")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = OnDeltaOrange, strokeWidth = 2.dp)
                } else {
                    Text("Transfer to Client Wallet", fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PayoutSheet(
    availableBalance: Double,
    savedUpiId: String?,
    isBusy: Boolean,
    submittedRefCode: String? = null,
    onDismiss: () -> Unit,
    onConfirmPayout: (Double, String, String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var amountText by remember { mutableStateOf("") }
    var selectedMethod by remember { mutableStateOf(if (!savedUpiId.isNullOrBlank()) "UPI Payout" else "IMPS / NEFT Bank") }
    var destinationText by remember(selectedMethod, savedUpiId) {
        mutableStateOf(
            if (selectedMethod == "UPI Payout") savedUpiId ?: ""
            else if (selectedMethod == "IMPS / NEFT Bank") "HDFC •••• 4821"
            else ""
        )
    }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val methods = listOf("UPI Payout", "IMPS / NEFT Bank", "USDT TRC-20")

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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (submittedRefCode != null) {
                Surface(
                    color = DeltaMintContainer,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, DeltaMint.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                        .testTag("payout_24h_confirmation_card")
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Withdrawal Submitted",
                            tint = DeltaMint,
                            modifier = Modifier.size(44.dp)
                        )
                        Text(
                            text = "Withdrawal Request Submitted!",
                            style = MaterialTheme.typography.titleMedium,
                            color = DeltaMint,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "24 hours ke andar aapka payout aapke account / UPI mein credit ho jaayega.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = InkPrimary,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Reference ID: $submittedRefCode • $selectedMethod",
                            style = MaterialTheme.typography.labelMedium,
                            color = InkSecondary
                        )
                    }
                }

                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = DeltaOrange, contentColor = OnDeltaOrange),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("payout_done_button")
                ) {
                    Text("Done", fontWeight = FontWeight.Bold)
                }

                Spacer(modifier = Modifier.height(14.dp))
                return@Column
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Payout / Withdraw Funds", style = MaterialTheme.typography.headlineSmall, color = InkPrimary)
                TextButton(
                    onClick = {
                        amountText = String.format(Locale.US, "%.2f", availableBalance)
                        errorMsg = null
                    }
                ) {
                    Text("MAX", color = DeltaOrange, fontWeight = FontWeight.Bold)
                }
            }

            Surface(
                color = DeltaAmberContainer,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, DeltaAmber.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
            ) {
                Text(
                    text = "Withdrawal confirm karne ke baad aapka payout 24 hours mein aapke bank / UPI par bhej diya jaayega.",
                    style = MaterialTheme.typography.bodySmall,
                    color = DeltaAmber,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }

            Text(
                text = "Available to payout: ${Formatters.formatUsd(availableBalance)}",
                style = MaterialTheme.typography.bodyMedium,
                color = DeltaMint
            )

            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it; errorMsg = null },
                label = { Text("Payout Amount (USDT)", color = InkSecondary) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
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
                    .testTag("payout_amount_input")
            )

            Text("Payout Rail", style = MaterialTheme.typography.labelMedium, color = InkSecondary)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                methods.forEach { method ->
                    val selected = selectedMethod == method
                    Surface(
                        color = if (selected) DeltaOrangeContainer else TerminalCard,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, if (selected) DeltaOrange else TerminalBorder),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                selectedMethod = method
                                errorMsg = null
                            }
                    ) {
                        Text(
                            text = method,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) DeltaOrange else InkPrimary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)
                        )
                    }
                }
            }

            OutlinedTextField(
                value = destinationText,
                onValueChange = { destinationText = it; errorMsg = null },
                label = {
                    Text(
                        text = if (selectedMethod == "UPI Payout") "Receiver UPI ID (e.g. name@okaxis)" else "Bank Account / Wallet Address",
                        color = InkSecondary
                    )
                },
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
                    .testTag("payout_destination_input")
            )

            if (errorMsg != null) {
                Text(errorMsg ?: "", color = DeltaCrimson, style = MaterialTheme.typography.bodySmall)
            }

            Button(
                onClick = {
                    val amt = amountText.toDoubleOrNull() ?: 0.0
                    when {
                        amt < 1.0 -> errorMsg = "Minimum payout is $1.00"
                        amt > availableBalance + 1e-6 -> errorMsg = "Exceeds available cash balance"
                        destinationText.trim().length < 2 -> errorMsg = "Enter valid payout destination"
                        else -> onConfirmPayout(amt, selectedMethod, destinationText.trim())
                    }
                },
                enabled = !isBusy,
                colors = ButtonDefaults.buttonColors(containerColor = DeltaOrange, contentColor = OnDeltaOrange),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("confirm_payout_button")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = OnDeltaOrange, strokeWidth = 2.dp)
                } else {
                    Text("Confirm & Send Payout (24h)", fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
