package com.example.ui.components

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.UploadFile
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.DeltaCrimson
import com.example.ui.theme.DeltaMint
import com.example.ui.theme.DeltaOrange
import com.example.ui.theme.IconSecondary
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.OnDeltaMint
import com.example.ui.theme.OnDeltaOrange
import com.example.ui.theme.TerminalBorder
import com.example.ui.theme.TerminalCard
import com.example.ui.theme.TerminalSurface
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import android.util.Base64
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.Locale

const val USDT_TO_INR_RATE = 84.5

fun buildUpiPaymentUri(
    upiId: String,
    payeeName: String,
    amountInr: Double? = null,
    note: String = "Deltaa Exchange Deposit"
): String {
    val builder = Uri.Builder()
        .scheme("upi")
        .authority("pay")
        .appendQueryParameter("pa", upiId.trim())
        .appendQueryParameter("pn", payeeName.trim().ifBlank { "Deltaa Exchange" })
        .appendQueryParameter("cu", "INR")
        .appendQueryParameter("tn", note)
    if (amountInr != null && amountInr > 0.0) {
        builder.appendQueryParameter("am", String.format(Locale.US, "%.2f", amountInr))
    }
    return builder.build().toString()
}

fun generateUpiQrBitmap(upiUri: String, sizePx: Int = 512): Bitmap? {
    if (upiUri.isBlank()) return null
    return try {
        val hints = mapOf(EncodeHintType.MARGIN to 1)
        val bitMatrix = QRCodeWriter().encode(upiUri, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
        val width = bitMatrix.width
        val height = bitMatrix.height
        val pixels = IntArray(width * height)
        for (y in 0 until height) {
            val offset = y * width
            for (x in 0 until width) {
                pixels[offset + x] = if (bitMatrix[x, y]) Color.BLACK else Color.WHITE
            }
        }
        Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply {
            setPixels(pixels, 0, width, 0, 0, width, height)
        }
    } catch (_: Exception) {
        null
    }
}

private fun customQrFile(context: Context, userId: String): File {
    val safeId = userId.replace(Regex("[^a-zA-Z0-9_-]"), "_")
    return File(context.filesDir, "upi_qr_$safeId.png")
}

fun saveCustomQrImage(context: Context, userId: String, sourceUri: Uri): Boolean {
    return try {
        val bytes = context.contentResolver.openInputStream(sourceUri)?.use { it.readBytes() }
            ?: return false
        val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return false
        val target = customQrFile(context, userId)
        target.outputStream().use { out ->
            decoded.compress(Bitmap.CompressFormat.PNG, 95, out)
        }
        true
    } catch (_: Exception) {
        false
    }
}

fun loadCustomQrBitmap(context: Context, userId: String): Bitmap? {
    val file = customQrFile(context, userId)
    if (!file.exists()) return null
    return try {
        BitmapFactory.decodeFile(file.absolutePath)
    } catch (_: Exception) {
        null
    }
}

fun deleteCustomQrImage(context: Context, userId: String) {
    val file = customQrFile(context, userId)
    if (file.exists()) {
        file.delete()
    }
}

fun encodeCustomQrToBase64(context: Context, userId: String): String? {
    val bitmap = loadCustomQrBitmap(context, userId) ?: return null
    return encodeBitmapToBase64(bitmap)
}

fun encodeBitmapToBase64(bitmap: Bitmap): String? {
    return try {
        val maxSide = 360
        val scale = minOf(
            1f,
            maxSide.toFloat() / bitmap.width.coerceAtLeast(1),
            maxSide.toFloat() / bitmap.height.coerceAtLeast(1)
        )
        val scaled = if (scale < 1f) {
            Bitmap.createScaledBitmap(
                bitmap,
                (bitmap.width * scale).toInt().coerceAtLeast(1),
                (bitmap.height * scale).toInt().coerceAtLeast(1),
                true
            )
        } else bitmap

        val baos = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 78, baos)
        var bytes = baos.toByteArray()
        if (bytes.size > 170_000) {
            baos.reset()
            scaled.compress(Bitmap.CompressFormat.JPEG, 55, baos)
            bytes = baos.toByteArray()
        }
        Base64.encodeToString(bytes, Base64.NO_WRAP).takeIf { it.length <= 240_000 }
    } catch (_: Exception) {
        null
    }
}

fun decodeBase64QrBitmap(base64: String?): Bitmap? {
    val clean = base64?.trim()?.takeIf { it.length >= 20 } ?: return null
    return try {
        val bytes = Base64.decode(clean, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    } catch (_: Exception) {
        null
    }
}

fun launchUpiPaymentApp(context: Context, upiUri: String): Boolean {
    return try {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(upiUri))
        val chooser = Intent.createChooser(intent, "Pay with UPI App")
        context.startActivity(chooser)
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: Exception) {
        false
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManageUpiQrSheet(
    userId: String,
    initialUpiId: String?,
    initialPayeeName: String?,
    initialQrBase64: String? = null,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSaveUpiConfig: (upiId: String, payeeName: String, qrBase64: String?) -> Unit,
    onDeleteUpiConfig: (() -> Unit)? = null,
    onQrUpdated: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var upiIdInput by remember(initialUpiId) { mutableStateOf(initialUpiId ?: "") }
    var payeeNameInput by remember(initialPayeeName) { mutableStateOf(initialPayeeName ?: "Deltaa Exchange") }
    var qrVersion by remember { mutableIntStateOf(0) }
    var qrRemovedExplicitly by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val localCustomQrBitmap = remember(userId, qrVersion) {
        loadCustomQrBitmap(context, userId)
    }
    val remoteCustomQrBitmap = remember(initialQrBase64, qrRemovedExplicitly) {
        if (qrRemovedExplicitly) null else decodeBase64QrBitmap(initialQrBase64)
    }
    val customQrBitmap = localCustomQrBitmap ?: remoteCustomQrBitmap

    val generatedQrBitmap = remember(upiIdInput, payeeNameInput) {
        val clean = upiIdInput.trim()
        if (clean.contains("@") && clean.length >= 3) {
            generateUpiQrBitmap(buildUpiPaymentUri(clean, payeeNameInput))
        } else null
    }
    val previewBitmap = customQrBitmap ?: generatedQrBitmap

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val saved = saveCustomQrImage(context, userId, uri)
            if (saved) {
                qrRemovedExplicitly = false
                qrVersion++
                onQrUpdated()
                errorMsg = null
            } else {
                errorMsg = "Could not load selected QR image"
            }
        }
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
                text = "UPI ID & QR Payment Setup",
                style = MaterialTheme.typography.headlineSmall,
                color = InkPrimary
            )
            Text(
                text = "Add your UPI ID to generate a scannable payment QR, or upload your own QR code image from gallery.",
                style = MaterialTheme.typography.bodySmall,
                color = InkSecondary
            )

            OutlinedTextField(
                value = upiIdInput,
                onValueChange = { upiIdInput = it; errorMsg = null },
                label = { Text("UPI ID (e.g. name@okaxis / 98xxxx@ybl)", color = InkSecondary) },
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
                    .testTag("upi_id_input")
            )

            if (upiIdInput.isNotBlank() || !initialUpiId.isNullOrBlank()) {
                OutlinedButton(
                    onClick = {
                        val cleanName = payeeNameInput.trim().ifBlank { "Deltaa Exchange" }
                        val encodedQr = when {
                            qrRemovedExplicitly -> ""
                            localCustomQrBitmap != null -> encodeBitmapToBase64(localCustomQrBitmap) ?: initialQrBase64.orEmpty()
                            else -> initialQrBase64.orEmpty()
                        }
                        upiIdInput = ""
                        errorMsg = null
                        if (encodedQr.length >= 20) {
                            onSaveUpiConfig("", cleanName, encodedQr)
                        } else if (onDeleteUpiConfig != null) {
                            onDeleteUpiConfig()
                        } else {
                            errorMsg = "Upload a QR photo first or enter another UPI ID"
                        }
                    },
                    enabled = !isBusy,
                    border = BorderStroke(1.dp, DeltaCrimson.copy(alpha = 0.5f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = DeltaCrimson),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("delete_admin_upi_only_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Delete UPI ID Only",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Delete UPI ID Only", fontWeight = FontWeight.SemiBold)
                }
            }

            OutlinedTextField(
                value = payeeNameInput,
                onValueChange = { payeeNameInput = it; errorMsg = null },
                label = { Text("Payee / Account Name", color = InkSecondary) },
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
                    .testTag("upi_payee_name_input")
            )

            // QR Preview & Upload Controls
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
                    Text(
                        text = if (customQrBitmap != null) "Uploaded Custom QR Code" else "Auto-Generated UPI QR Preview",
                        style = MaterialTheme.typography.labelMedium,
                        color = DeltaMint
                    )

                    if (previewBitmap != null) {
                        Box(
                            modifier = Modifier
                                .size(176.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(androidx.compose.ui.graphics.Color.White)
                                .padding(8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                bitmap = previewBitmap.asImageBitmap(),
                                contentDescription = "UPI QR Code Preview",
                                modifier = Modifier.size(160.dp),
                                contentScale = ContentScale.Fit
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .size(150.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(1.dp, TerminalBorder, RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.QrCode2,
                                    contentDescription = "QR Placeholder",
                                    tint = IconSecondary,
                                    modifier = Modifier.size(42.dp)
                                )
                                Text(
                                    text = "Enter UPI ID or upload QR",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkSecondary
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            border = BorderStroke(1.dp, DeltaOrange.copy(alpha = 0.7f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = DeltaOrange),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("upload_qr_image_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.UploadFile,
                                contentDescription = "Upload QR Image",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (customQrBitmap != null) "Change QR" else "Upload QR")
                        }

                        if (customQrBitmap != null) {
                            OutlinedButton(
                                onClick = {
                                    deleteCustomQrImage(context, userId)
                                    qrRemovedExplicitly = true
                                    qrVersion++
                                    onQrUpdated()
                                    val cleanUpi = upiIdInput.trim()
                                    val cleanName = payeeNameInput.trim().ifBlank { "Deltaa Exchange" }
                                    if (cleanUpi.length >= 3 && cleanUpi.contains("@")) {
                                        onSaveUpiConfig(cleanUpi, cleanName, "")
                                    } else if (!initialQrBase64.isNullOrBlank() && onDeleteUpiConfig != null) {
                                        onDeleteUpiConfig()
                                    }
                                },
                                enabled = !isBusy,
                                border = BorderStroke(1.dp, DeltaCrimson.copy(alpha = 0.5f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = DeltaCrimson),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("delete_admin_qr_only_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DeleteOutline,
                                    contentDescription = "Delete Custom QR Only",
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Delete QR")
                            }
                        }
                    }
                }
            }

            if (errorMsg != null) {
                Text(errorMsg ?: "", color = DeltaCrimson, style = MaterialTheme.typography.bodySmall)
            }

            Button(
                onClick = {
                    val cleanUpi = upiIdInput.trim()
                    val cleanName = payeeNameInput.trim().ifBlank { "Deltaa Exchange" }
                    val encodedQr = when {
                        qrRemovedExplicitly -> ""
                        localCustomQrBitmap != null -> encodeBitmapToBase64(localCustomQrBitmap) ?: initialQrBase64.orEmpty()
                        else -> initialQrBase64.orEmpty()
                    }
                    val hasValidUpi = cleanUpi.length >= 3 && cleanUpi.contains("@")
                    val hasValidQr = encodedQr.length >= 20
                    when {
                        cleanUpi.isNotEmpty() && !hasValidUpi -> {
                            errorMsg = "Please enter a valid UPI ID (example: name@okaxis)"
                        }
                        !hasValidUpi && !hasValidQr -> {
                            errorMsg = "Enter a valid UPI ID or upload a QR photo"
                        }
                        else -> {
                            onSaveUpiConfig(cleanUpi, cleanName, encodedQr)
                        }
                    }
                },
                enabled = !isBusy,
                colors = ButtonDefaults.buttonColors(containerColor = DeltaOrange, contentColor = OnDeltaOrange),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_upi_qr_button")
            ) {
            if (isBusy) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = OnDeltaOrange, strokeWidth = 2.dp)
                } else {
                    Text("Save UPI ID & QR", fontWeight = FontWeight.Bold)
                }
            }

            if (onDeleteUpiConfig != null && (!initialUpiId.isNullOrBlank() || previewBitmap != null)) {
                OutlinedButton(
                    onClick = {
                        deleteCustomQrImage(context, userId)
                        qrRemovedExplicitly = true
                        upiIdInput = ""
                        qrVersion++
                        onQrUpdated()
                        onDeleteUpiConfig()
                    },
                    enabled = !isBusy,
                    border = BorderStroke(1.dp, DeltaCrimson.copy(alpha = 0.6f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = DeltaCrimson),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("delete_admin_upi_qr_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Delete UPI & QR",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Delete UPI ID & QR", fontWeight = FontWeight.SemiBold)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}
