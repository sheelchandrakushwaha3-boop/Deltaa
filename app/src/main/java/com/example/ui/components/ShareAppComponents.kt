package com.example.ui.components

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.ui.theme.DeltaAmber
import com.example.ui.theme.DeltaCrimson
import com.example.ui.theme.DeltaMint
import com.example.ui.theme.DeltaMintContainer
import com.example.ui.theme.DeltaOrange
import com.example.ui.theme.DeltaOrangeContainer
import com.example.ui.theme.OnDeltaOrange
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.OnDeltaMint
import com.example.ui.theme.TerminalBorder
import com.example.ui.theme.TerminalCard
import com.example.ui.theme.TerminalElevated
import com.example.ui.theme.TerminalSurface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

const val DEFAULT_SHARED_APP_URL =
    "https://ais-pre-5m3qpndn5floqolonshazz-921765341444.asia-northeast1.run.app"

const val APP_DEEP_LINK = "deltaaexchange://trade"

fun buildClientInviteMessage(
    downloadUrl: String
): String = buildString {
    append("DELTAA EXCHANGE - Live Trading & Options App\n\n")
    if (downloadUrl.isNotBlank() && downloadUrl != DEFAULT_SHARED_APP_URL) {
        append("1) Download & Install APK:\n")
        append(downloadUrl)
        append("\n\n")
    }
    append("2) Open Installed App Directly:\n")
    append(APP_DEEP_LINK)
    append("\n\n3) Client Login Step:\n")
    append("App open karke apna Mobile Number aur Mail ID daalein, phir Google se Sign In karke apni live trading shuru karein.")
}

fun shareClientAppLink(
    context: Context,
    downloadUrl: String
) {
    val body = buildClientInviteMessage(downloadUrl)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "Deltaa Exchange - Live Trading App")
        putExtra(Intent.EXTRA_TEXT, body)
    }
    try {
        context.startActivity(Intent.createChooser(intent, "Share Deltaa Exchange with Client"))
    } catch (_: Exception) {
    }
}

fun shareClientAppOnWhatsApp(
    context: Context,
    downloadUrl: String
) {
    val body = buildClientInviteMessage(downloadUrl)
    val packages = listOf("com.whatsapp", "com.whatsapp.w4b")
    for (pkg in packages) {
        try {
            val waIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                setPackage(pkg)
                putExtra(Intent.EXTRA_TEXT, body)
            }
            context.startActivity(waIntent)
            return
        } catch (_: Exception) {
        }
    }
    val waUrl = "https://wa.me/?text=${Uri.encode(body)}"
    if (!openUrlInBrowser(context, waUrl)) {
        shareClientAppLink(context, downloadUrl)
    }
}

suspend fun shareApkFileWithClient(
    context: Context,
    downloadUrl: String,
    whatsappPreferred: Boolean = true
): Result<Unit> {
    return try {
        val apkUri = withContext(Dispatchers.IO) {
            val sourcePath = context.applicationInfo.publicSourceDir ?: context.applicationInfo.sourceDir
                ?: throw IllegalStateException("APK package path unavailable on this device")
            val sourceFile = File(sourcePath)
            if (!sourceFile.exists() || !sourceFile.canRead()) {
                throw IllegalStateException("APK file not accessible for sharing on this device")
            }
            val destFile = File(context.cacheDir, "DeltaaExchange.apk")
            sourceFile.inputStream().use { input ->
                destFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", destFile)
        }

        val caption = buildClientInviteMessage(downloadUrl)
        val packages = if (whatsappPreferred) listOf("com.whatsapp", "com.whatsapp.w4b") else emptyList()
        for (pkg in packages) {
            try {
                val waIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "application/vnd.android.package-archive"
                    setPackage(pkg)
                    putExtra(Intent.EXTRA_STREAM, apkUri)
                    putExtra(Intent.EXTRA_TEXT, caption)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(waIntent)
                return Result.success(Unit)
            } catch (_: Exception) {
            }
        }

        val genericIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/vnd.android.package-archive"
            putExtra(Intent.EXTRA_STREAM, apkUri)
            putExtra(Intent.EXTRA_TEXT, caption)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(genericIntent, "Send Deltaa Exchange APK"))
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }
}

fun openUrlInBrowser(context: Context, url: String): Boolean {
    return try {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url.trim()))
        context.startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: Exception) {
        false
    }
}

private enum class ShareQrMode(val label: String) {
    APP_OPEN_LINK("App Open QR"),
    DOWNLOAD_LINK("APK Link QR")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShareDownloadSheet(
    savedDownloadLink: String?,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSaveDownloadLink: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var downloadLinkInput by remember(savedDownloadLink) {
        mutableStateOf(
            savedDownloadLink?.takeIf { it.isNotBlank() && it != DEFAULT_SHARED_APP_URL }.orEmpty()
        )
    }
    val hasRealApkLink = downloadLinkInput.trim().isNotBlank() && downloadLinkInput.trim() != DEFAULT_SHARED_APP_URL
    var qrMode by remember(hasRealApkLink) {
        mutableStateOf(if (hasRealApkLink) ShareQrMode.DOWNLOAD_LINK else ShareQrMode.APP_OPEN_LINK)
    }
    var isPreparingApk by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val activeDownloadUrl = downloadLinkInput.trim()
    val qrTargetUrl = if (qrMode == ShareQrMode.DOWNLOAD_LINK && activeDownloadUrl.isNotBlank()) {
        activeDownloadUrl
    } else {
        APP_DEEP_LINK
    }
    val qrBitmap = remember(qrTargetUrl) {
        generateUpiQrBitmap(qrTargetUrl, 440)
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Send APK & Client Login Link",
                style = MaterialTheme.typography.headlineSmall,
                color = InkPrimary
            )
            Text(
                text = "Multiple clients ko seedha APK file aur app-open link WhatsApp par bhejein — har client apna Mobile Number daal kar apni alag trading kar sakta hai.",
                style = MaterialTheme.typography.bodySmall,
                color = InkSecondary
            )

            // 1. Direct APK File + Deep Link Share on WhatsApp
            Surface(
                color = TerminalCard,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, DeltaMint.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "DIRECT WHATSAPP APK + APP OPEN LINK",
                        style = MaterialTheme.typography.labelSmall,
                        color = DeltaMint
                    )
                    Text(
                        text = "Installed APK file aur Direct Open Link ($APP_DEEP_LINK) seedha WhatsApp par send karein.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary
                    )

                    Button(
                        onClick = {
                            if (isPreparingApk) return@Button
                            isPreparingApk = true
                            errorMsg = null
                            statusMessage = null
                            scope.launch {
                                val res = shareApkFileWithClient(
                                    context = context,
                                    downloadUrl = activeDownloadUrl,
                                    whatsappPreferred = true
                                )
                                isPreparingApk = false
                                res.onFailure {
                                    errorMsg = "Direct APK file send nahi ho paayi; neeche Google Drive APK link use karein."
                                }
                            }
                        },
                        enabled = !isPreparingApk,
                        colors = ButtonDefaults.buttonColors(containerColor = DeltaOrange, contentColor = OnDeltaOrange),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("send_apk_file_whatsapp_button")
                    ) {
                        if (isPreparingApk) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = OnDeltaMint, strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Default.Android, contentDescription = "Send APK File", modifier = Modifier.size(18.dp))
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Send APK File on WhatsApp", fontWeight = FontWeight.Bold)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(APP_DEEP_LINK))
                                statusMessage = "Direct App Open Link copied: $APP_DEEP_LINK"
                            },
                            border = BorderStroke(1.dp, TerminalBorder),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = InkPrimary),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("copy_app_open_link_button")
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = "Copy Open Link", modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Copy Open Link")
                        }

                        OutlinedButton(
                            onClick = {
                                shareClientAppOnWhatsApp(context, activeDownloadUrl)
                            },
                            border = BorderStroke(1.dp, DeltaOrange.copy(alpha = 0.7f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = DeltaOrange),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("share_whatsapp_button")
                        ) {
                            Icon(Icons.Default.Share, contentDescription = "Share Link on WhatsApp", modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("WhatsApp Link")
                        }
                    }
                }
            }

            // 2. Hosted APK Download Link Section (Google Drive / GitHub / Firebase)
            Surface(
                color = TerminalCard,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, TerminalBorder, RoundedCornerShape(16.dp))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "HOSTED APK DOWNLOAD LINK (OPTIONAL CLOUD URL)",
                        style = MaterialTheme.typography.labelSmall,
                        color = DeltaAmber
                    )
                    Text(
                        text = "Agar aap Google Drive ('Anyone with link') ya GitHub par APK upload karein to uska link yahan save karke QR aur WhatsApp message mein jodein:",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkMuted
                    )

                    OutlinedTextField(
                        value = downloadLinkInput,
                        onValueChange = { downloadLinkInput = it; errorMsg = null },
                        placeholder = { Text("https://drive.google.com/...", color = InkMuted) },
                        label = { Text("Hosted APK URL (https://...)", color = InkSecondary) },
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
                            .testTag("client_download_link_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                val clean = downloadLinkInput.trim()
                                if (clean.length < 10 || (!clean.startsWith("https://") && !clean.startsWith("http://"))) {
                                    errorMsg = "Enter a valid URL starting with https:// or http://"
                                } else {
                                    onSaveDownloadLink(clean)
                                }
                            },
                            enabled = !isBusy,
                            colors = ButtonDefaults.buttonColors(containerColor = DeltaOrange, contentColor = OnDeltaOrange),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("save_download_link_button")
                        ) {
                            if (isBusy) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), color = OnDeltaOrange, strokeWidth = 2.dp)
                            } else {
                                Text("Save Link", fontWeight = FontWeight.SemiBold)
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                if (activeDownloadUrl.isBlank()) {
                                    errorMsg = "Pehle upar apna Google Drive / GitHub .apk link paste karein"
                                } else {
                                    clipboard.setText(AnnotatedString(activeDownloadUrl))
                                    statusMessage = "APK download URL copied!"
                                }
                            },
                            border = BorderStroke(1.dp, TerminalBorder),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = InkPrimary),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Download, contentDescription = "Copy Download Link", modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Copy URL")
                        }

                        OutlinedButton(
                            onClick = {
                                if (activeDownloadUrl.isBlank()) {
                                    errorMsg = "Pehle upar apna Google Drive / GitHub .apk link paste karein"
                                } else {
                                    val opened = openUrlInBrowser(context, activeDownloadUrl)
                                    if (!opened) {
                                        statusMessage = "Unable to open browser for this URL"
                                    }
                                }
                            },
                            border = BorderStroke(1.dp, TerminalBorder),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = InkPrimary),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "Open Link", modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            // 3. Scannable Client QR Code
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
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(TerminalElevated)
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        ShareQrMode.entries.forEach { mode ->
                            val selected = qrMode == mode
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (selected) DeltaOrangeContainer else Color.Transparent)
                                    .clickable { qrMode = mode }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) DeltaOrange else InkSecondary
                                )
                            }
                        }
                    }

                    if (qrBitmap != null) {
                        Box(
                            modifier = Modifier
                                .size(176.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White)
                                .padding(8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                bitmap = qrBitmap.asImageBitmap(),
                                contentDescription = "Client App Share QR Code",
                                modifier = Modifier.size(160.dp),
                                contentScale = ContentScale.Fit
                            )
                        }
                        Text(
                            text = if (qrMode == ShareQrMode.DOWNLOAD_LINK && activeDownloadUrl.isNotBlank()) {
                                "Client can scan to download & install APK"
                            } else {
                                "Client can scan to open installed Deltaa Exchange app"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary
                        )
                    }
                }
            }

            if (statusMessage != null) {
                Text(statusMessage ?: "", color = DeltaAmber, style = MaterialTheme.typography.bodySmall)
            }
            if (errorMsg != null) {
                Text(errorMsg ?: "", color = DeltaCrimson, style = MaterialTheme.typography.bodySmall)
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
