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
import androidx.compose.material.icons.filled.ContentCopy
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
import com.example.data.model.FundTransaction
import com.example.data.model.TransactionType
import com.example.ui.components.Formatters
import com.example.ui.components.KycDocType
import com.example.ui.components.USDT_TO_INR_RATE
import com.example.ui.components.buildUpiPaymentUri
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

@Composable
fun WalletScreen(
    userId: String,
    userName: String,
    userEmail: String,
    portfolio: PortfolioSummary,
    qrRefreshKey: Int,
    kycRefreshKey: Int,
    transactionsState: UiState<List<FundTransaction>>,
    onOpenAddFunds: () -> Unit,
    onOpenPayout: () -> Unit,
    onManageUpiQr: () -> Unit,
    onOpenKyc: () -> Unit,
    onEditMobileNumber: () -> Unit,
    onOpenShareApp: () -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val customQrBitmap = remember(userId, qrRefreshKey) {
        loadCustomQrBitmap(context, userId)
    }
    val hasAadhaarLocal = remember(userId, kycRefreshKey) {
        loadKycBitmap(context, userId, KycDocType.AADHAAR) != null
    }
    val hasLivePhotoLocal = remember(userId, kycRefreshKey) {
        loadKycBitmap(context, userId, KycDocType.LIVE_PHOTO) != null
    }
    val kycSubmitted = portfolio.kycStatus == "SUBMITTED" || portfolio.kycStatus == "VERIFIED"
    val generatedPreview = remember(portfolio.upiId, portfolio.upiPayeeName) {
        val id = portfolio.upiId?.trim().orEmpty()
        if (id.contains("@") && id.length >= 3) {
            generateUpiQrBitmap(buildUpiPaymentUri(id, portfolio.upiPayeeName ?: userName), 220)
        } else null
    }
    val previewQr = customQrBitmap ?: generatedPreview

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Trader Profile & Sign Out
        item {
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
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(DeltaMintContainer)
                                .border(1.dp, DeltaMint, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = userName.take(1).uppercase().ifBlank { "D" },
                                style = MaterialTheme.typography.titleMedium,
                                color = DeltaMint,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Column(modifier = Modifier.weight(1f, fill = false)) {
                            Text(userName, style = MaterialTheme.typography.titleSmall, color = InkPrimary)
                            Text(userEmail, style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                            Spacer(modifier = Modifier.height(4.dp))
                            val phoneText = portfolio.kycPhone?.takeIf { it.isNotBlank() }
                            Surface(
                                color = if (phoneText != null) DeltaMintContainer else DeltaAmberContainer,
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable { onEditMobileNumber() }
                                    .testTag("wallet_mobile_badge")
                            ) {
                                Text(
                                    text = if (phoneText != null) "Mobile: $phoneText" else "+ Add Mobile Number",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (phoneText != null) DeltaMint else DeltaAmber,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = onSignOut,
                        modifier = Modifier.testTag("sign_out_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = "Sign Out",
                            tint = InkSecondary
                        )
                    }
                }
            }
        }

        // Main Wallet Balance & Add Funds / Payout Buttons
        item {
            Surface(
                color = TerminalCard,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, TerminalBorder, RoundedCornerShape(18.dp))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Column {
                        Text("AVAILABLE CASH BALANCE", style = MaterialTheme.typography.labelSmall, color = InkMuted)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = Formatters.formatUsd(portfolio.availableBalance),
                            style = MonoPriceStyle.copy(fontSize = 30.sp, fontWeight = FontWeight.Bold),
                            color = DeltaMint
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        WalletStat("Total Equity", Formatters.formatUsd(portfolio.totalEquity))
                        WalletStat("Total Deposited", Formatters.formatUsd(portfolio.totalDeposited))
                        WalletStat("Total Payout", Formatters.formatUsd(portfolio.totalPayout))
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onOpenAddFunds,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = DeltaMint,
                                contentColor = OnDeltaMint
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("wallet_add_funds_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.AddCircle,
                                contentDescription = "Add Funds",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Add Funds", fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = onOpenPayout,
                            border = BorderStroke(1.dp, DeltaMint.copy(alpha = 0.5f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = DeltaMint),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("wallet_payout_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.ArrowUpward,
                                contentDescription = "Payout Funds",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Payout", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Saved UPI ID & QR Payment Setup Card
        item {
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
                                text = "UPI ID & QR PAYMENT",
                                style = MaterialTheme.typography.labelSmall,
                                color = DeltaMint
                            )
                            Text(
                                text = portfolio.upiId?.takeIf { it.isNotBlank() } ?: "No UPI ID added yet",
                                style = MaterialTheme.typography.titleSmall,
                                color = InkPrimary
                            )
                            Text(
                                text = if (customQrBitmap != null) {
                                    "Custom QR photo attached"
                                } else if (!portfolio.upiId.isNullOrBlank()) {
                                    "Scannable UPI QR ready"
                                } else {
                                    "Add UPI ID or upload QR for deposits & payouts"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onManageUpiQr,
                        border = BorderStroke(1.dp, DeltaMint.copy(alpha = 0.5f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = DeltaMint),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("manage_upi_qr_button")
                    ) {
                        Text(if (portfolio.upiId.isNullOrBlank() && customQrBitmap == null) "Add UPI/QR" else "Edit")
                    }
                }
            }
        }

        // KYC Verification Card (Mail ID, Mobile, Aadhaar Photo, Live Photo)
        item {
            val docsDoneCount = listOf(
                !portfolio.kycEmail.isNullOrBlank(),
                !portfolio.kycPhone.isNullOrBlank(),
                portfolio.kycAadhaarAttached || hasAadhaarLocal,
                portfolio.kycLivePhotoAttached || hasLivePhotoLocal
            ).count { it }
            Surface(
                color = TerminalCard,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        1.dp,
                        if (kycSubmitted) DeltaMint.copy(alpha = 0.5f) else TerminalBorder,
                        RoundedCornerShape(16.dp)
                    )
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
                                .size(46.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (kycSubmitted) DeltaMintContainer else DeltaAmberContainer)
                                .border(
                                    1.dp,
                                    (if (kycSubmitted) DeltaMint else DeltaAmber).copy(alpha = 0.4f),
                                    RoundedCornerShape(10.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.VerifiedUser,
                                contentDescription = "KYC Verification",
                                tint = if (kycSubmitted) DeltaMint else DeltaAmber,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = if (kycSubmitted) "KYC ${portfolio.kycStatus}" else "KYC VERIFICATION ($docsDoneCount/4)",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (kycSubmitted) DeltaMint else DeltaAmber
                            )
                            Text(
                                text = if (kycSubmitted) {
                                    "${portfolio.kycEmail ?: userEmail} • ${portfolio.kycPhone ?: ""}".trimEnd(' ', '•')
                                } else {
                                    "Add Mail, Mobile, Aadhaar & Live Photo"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                color = InkPrimary
                            )
                            Text(
                                text = if (kycSubmitted) {
                                    "Aadhaar Card & Live Selfie attached"
                                } else {
                                    "Verify identity for deposits & fast payouts"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onOpenKyc,
                        border = BorderStroke(1.dp, (if (kycSubmitted) DeltaMint else DeltaAmber).copy(alpha = 0.6f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = if (kycSubmitted) DeltaMint else DeltaAmber
                        ),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("wallet_kyc_button")
                    ) {
                        Text(if (kycSubmitted) "View / Edit" else "Verify KYC", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // Share App & Client APK Download Link Card
        item {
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
                                text = "CLIENT SHARE & APK LINK",
                                style = MaterialTheme.typography.labelSmall,
                                color = DeltaMint
                            )
                            Text(
                                text = "Share Deltaa Exchange with Clients",
                                style = MaterialTheme.typography.titleSmall,
                                color = InkPrimary
                            )
                            Text(
                                text = "Get share link, download link & QR code",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary
                            )
                        }
                    }

                    Button(
                        onClick = onOpenShareApp,
                        colors = ButtonDefaults.buttonColors(containerColor = DeltaMint, contentColor = OnDeltaMint),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("wallet_share_app_button")
                    ) {
                        Text("Share / Link", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        item {
            Text(
                text = "DEPOSIT & PAYOUT LEDGER",
                style = MaterialTheme.typography.labelSmall,
                color = InkMuted,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }

        when (transactionsState) {
            is UiState.Loading -> item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = DeltaMint)
                }
            }

            is UiState.Error -> item {
                Surface(
                    color = DeltaCrimsonContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = transactionsState.message,
                        color = DeltaCrimson,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            is UiState.Success -> {
                if (transactionsState.data.isEmpty()) {
                    item {
                        Surface(
                            color = TerminalCard,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, TerminalBorder, RoundedCornerShape(16.dp))
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AccountBalanceWallet,
                                    contentDescription = "Empty wallet ledger",
                                    tint = DeltaMint,
                                    modifier = Modifier.size(36.dp)
                                )
                                Text("No Transactions Yet", style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                                Text(
                                    text = "Tap Add Funds to deposit via UPI/QR or Payout to withdraw.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkSecondary
                                )
                            }
                        }
                    }
                } else {
                    items(transactionsState.data, key = { it.id }) { tx ->
                        TransactionRow(tx = tx)
                    }
                }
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
                        text = "${if (isDeposit) "Fund Added" else "Payout Sent"} • ${tx.method}",
                        style = MaterialTheme.typography.titleSmall,
                        color = InkPrimary
                    )
                    Text(
                        text = "${tx.destination} • ${tx.referenceCode}",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary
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
    savedUpiId: String?,
    savedPayeeName: String?,
    qrRefreshKey: Int,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onOpenManageUpiQr: () -> Unit,
    onConfirmDeposit: (amount: Double, method: String, destination: String, utrRef: String?) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var amountText by remember { mutableStateOf("100") }
    var selectedMethod by remember { mutableStateOf("UPI QR Scan") }
    var upiInput by remember(savedUpiId) { mutableStateOf(savedUpiId ?: "") }
    var destinationText by remember { mutableStateOf("HDFC / IMPS Bank") }
    var utrText by remember { mutableStateOf("") }
    var infoMsg by remember { mutableStateOf<String?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val methods = listOf("UPI QR Scan", "UPI Instant", "IMPS / NEFT Bank", "USDT TRC-20")
    val isUpiFlow = selectedMethod == "UPI QR Scan" || selectedMethod == "UPI Instant"

    val amountUsdt = amountText.toDoubleOrNull() ?: 0.0
    val amountInr = amountUsdt * USDT_TO_INR_RATE

    val customQrBitmap = remember(userId, qrRefreshKey) {
        loadCustomQrBitmap(context, userId)
    }
    val activeUpi = upiInput.trim().ifBlank { savedUpiId?.trim().orEmpty() }
    val activePayee = savedPayeeName?.trim().orEmpty().ifBlank { "Deltaa Exchange" }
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
                TextButton(onClick = onOpenManageUpiQr) {
                    Text("Setup UPI / QR", color = DeltaMint, fontWeight = FontWeight.SemiBold)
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
                listOf("50", "100", "500", "1000").forEach { preset ->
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
                            color = DeltaMint,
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
                                color = if (selected) DeltaMintContainer else TerminalCard,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, if (selected) DeltaMint else TerminalBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { selectedMethod = method; errorMsg = null }
                            ) {
                                Text(
                                    text = method,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) DeltaMint else InkPrimary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (isUpiFlow) {
                OutlinedTextField(
                    value = upiInput,
                    onValueChange = { upiInput = it; errorMsg = null },
                    label = { Text("UPI ID (e.g. name@okaxis / merchant@ybl)", color = InkSecondary) },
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
                        } else {
                            Text(
                                text = "Enter your UPI ID above or upload a QR photo to generate your payment QR.",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary,
                                textAlign = TextAlign.Center
                            )
                            OutlinedButton(
                                onClick = onOpenManageUpiQr,
                                border = BorderStroke(1.dp, DeltaMint),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = DeltaMint),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Default.QrCode2, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Add UPI ID or Upload QR Photo")
                            }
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
                                        containerColor = TerminalElevated,
                                        contentColor = DeltaMint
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
                        isUpiFlow && dest.isBlank() -> errorMsg = "Enter a UPI ID or upload a QR photo first"
                        !isUpiFlow && dest.length < 2 -> errorMsg = "Enter a valid payment source"
                        else -> onConfirmDeposit(amt, selectedMethod, dest, utrText.trim().takeIf { it.isNotBlank() })
                    }
                },
                enabled = !isBusy,
                colors = ButtonDefaults.buttonColors(containerColor = DeltaMint, contentColor = OnDeltaMint),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("confirm_deposit_button")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = OnDeltaMint, strokeWidth = 2.dp)
                } else {
                    Text("Verify Payment & Credit Funds", fontWeight = FontWeight.Bold)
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
                    Text("MAX", color = DeltaMint, fontWeight = FontWeight.Bold)
                }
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
                        color = if (selected) DeltaMintContainer else TerminalCard,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, if (selected) DeltaMint else TerminalBorder),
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
                            color = if (selected) DeltaMint else InkPrimary,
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
                colors = ButtonDefaults.buttonColors(containerColor = DeltaMint, contentColor = OnDeltaMint),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("confirm_payout_button")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = OnDeltaMint, strokeWidth = 2.dp)
                } else {
                    Text("Confirm & Send Payout", fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
