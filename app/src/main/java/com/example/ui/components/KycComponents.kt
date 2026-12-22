package com.example.ui.components

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.VerifiedUser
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.ui.theme.DeltaAmber
import com.example.ui.theme.DeltaAmberContainer
import com.example.ui.theme.DeltaCrimson
import com.example.ui.theme.DeltaIconOrange
import com.example.ui.theme.DeltaMint
import com.example.ui.theme.DeltaMintContainer
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.OnDeltaMint
import com.example.ui.theme.TerminalBorder
import com.example.ui.theme.TerminalCard
import com.example.ui.theme.TerminalElevated
import com.example.ui.theme.TerminalSurface
import java.io.File
import kotlin.math.max

enum class KycDocType(val filePrefix: String) {
    AADHAAR("kyc_aadhaar"),
    LIVE_PHOTO("kyc_live")
}

const val KYC_AUTO_VERIFY_DELAY_MS = 10 * 60 * 1000L // 10 minutes
private const val KYC_PREFS = "deltaa_kyc_prefs"

data class KycDisplayState(
    val isSubmitted: Boolean,
    val isVerified: Boolean,
    val remainingMillis: Long
)

fun recordKycSubmittedTime(context: Context, userId: String, timestampMs: Long = System.currentTimeMillis()) {
    context.getSharedPreferences(KYC_PREFS, Context.MODE_PRIVATE)
        .edit()
        .putLong("kyc_submit_ms_$userId", timestampMs)
        .apply()
}

fun getKycSubmittedTime(context: Context, userId: String): Long? {
    val value = context.getSharedPreferences(KYC_PREFS, Context.MODE_PRIVATE)
        .getLong("kyc_submit_ms_$userId", -1L)
    return value.takeIf { it > 0L }
}

fun resolveKycDisplayState(
    context: Context,
    userId: String,
    kycStatus: String?,
    kycUpdatedAtMillis: Long?,
    nowMillis: Long
): KycDisplayState {
    if (kycStatus == "VERIFIED") {
        return KycDisplayState(isSubmitted = true, isVerified = true, remainingMillis = 0L)
    }
    if (kycStatus == "SUBMITTED") {
        val localSubmit = getKycSubmittedTime(context, userId)
        val submitMs = localSubmit ?: kycUpdatedAtMillis ?: nowMillis
        val elapsed = (nowMillis - submitMs).coerceAtLeast(0L)
        val remaining = (KYC_AUTO_VERIFY_DELAY_MS - elapsed).coerceAtLeast(0L)
        return KycDisplayState(
            isSubmitted = true,
            isVerified = remaining == 0L,
            remainingMillis = remaining
        )
    }
    return KycDisplayState(isSubmitted = false, isVerified = false, remainingMillis = KYC_AUTO_VERIFY_DELAY_MS)
}

fun formatKycRemainingTime(remainingMillis: Long): String {
    val totalSecs = ((remainingMillis + 999L) / 1000L).coerceAtLeast(0L)
    val mins = totalSecs / 60L
    val secs = totalSecs % 60L
    return String.format("%dm %02ds", mins, secs)
}

private fun kycPhotoFile(context: Context, userId: String, docType: KycDocType): File {
    val safeId = userId.replace(Regex("[^a-zA-Z0-9_-]"), "_")
    return File(context.filesDir, "${docType.filePrefix}_$safeId.jpg")
}

private fun createTempCaptureTarget(context: Context, userId: String, docType: KycDocType): Pair<Uri, File> {
    val safeId = userId.replace(Regex("[^a-zA-Z0-9_-]"), "_")
    val tempFile = File(context.cacheDir, "tmp_${docType.filePrefix}_$safeId.jpg")
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", tempFile)
    return uri to tempFile
}

private fun decodeScaledRotatedBitmap(bytes: ByteArray, orientation: Int, maxDim: Int = 1080): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    var sampleSize = 1
    val largest = max(bounds.outWidth, bounds.outHeight)
    while (largest / sampleSize > maxDim * 2) {
        sampleSize *= 2
    }
    val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
    val raw = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts) ?: return null

    val rotationDegrees = when (orientation) {
        ExifInterface.ORIENTATION_ROTATE_90 -> 90f
        ExifInterface.ORIENTATION_ROTATE_180 -> 180f
        ExifInterface.ORIENTATION_ROTATE_270 -> 270f
        else -> 0f
    }
    val scale = if (max(raw.width, raw.height) > maxDim) {
        maxDim.toFloat() / max(raw.width, raw.height).toFloat()
    } else 1f

    if (rotationDegrees == 0f && scale == 1f) return raw

    val matrix = Matrix().apply {
        if (scale < 1f) postScale(scale, scale)
        if (rotationDegrees != 0f) postRotate(rotationDegrees)
    }
    return Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true).also {
        if (it != raw) raw.recycle()
    }
}

fun saveKycImageFromUri(context: Context, userId: String, docType: KycDocType, sourceUri: Uri): Boolean {
    return try {
        val bytes = context.contentResolver.openInputStream(sourceUri)?.use { it.readBytes() }
            ?: return false
        val orientation = try {
            context.contentResolver.openInputStream(sourceUri)?.use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            } ?: ExifInterface.ORIENTATION_NORMAL
        } catch (_: Exception) {
            ExifInterface.ORIENTATION_NORMAL
        }

        val bitmap = decodeScaledRotatedBitmap(bytes, orientation) ?: return false
        val target = kycPhotoFile(context, userId, docType)
        target.outputStream().use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 88, out)
        }
        true
    } catch (_: Exception) {
        false
    }
}

fun saveKycImageFromFile(context: Context, userId: String, docType: KycDocType, sourceFile: File): Boolean {
    if (!sourceFile.exists() || sourceFile.length() == 0L) return false
    return try {
        val bytes = sourceFile.readBytes()
        val orientation = try {
            ExifInterface(sourceFile.absolutePath).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        } catch (_: Exception) {
            ExifInterface.ORIENTATION_NORMAL
        }
        val bitmap = decodeScaledRotatedBitmap(bytes, orientation) ?: return false
        val target = kycPhotoFile(context, userId, docType)
        target.outputStream().use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 88, out)
        }
        sourceFile.delete()
        true
    } catch (_: Exception) {
        false
    }
}

fun loadKycBitmap(context: Context, userId: String, docType: KycDocType): Bitmap? {
    val file = kycPhotoFile(context, userId, docType)
    if (!file.exists()) return null
    return try {
        BitmapFactory.decodeFile(file.absolutePath)
    } catch (_: Exception) {
        null
    }
}

fun deleteKycPhoto(context: Context, userId: String, docType: KycDocType) {
    val file = kycPhotoFile(context, userId, docType)
    if (file.exists()) {
        file.delete()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KycVerificationSheet(
    userId: String,
    defaultEmail: String,
    initialKycEmail: String?,
    initialKycPhone: String?,
    initialKycStatus: String?,
    isKycVerified: Boolean = false,
    kycRemainingMillis: Long = 0L,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onKycFilesUpdated: () -> Unit,
    onSubmitKyc: (email: String, phone: String, aadhaarAttached: Boolean, livePhotoAttached: Boolean) -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var emailInput by remember(initialKycEmail, defaultEmail) {
        mutableStateOf(initialKycEmail?.takeIf { it.isNotBlank() } ?: defaultEmail)
    }
    var phoneInput by remember(initialKycPhone) {
        mutableStateOf(initialKycPhone ?: "")
    }
    var docVersion by remember { mutableIntStateOf(0) }
    var pendingDocType by remember { mutableStateOf<KycDocType?>(null) }
    var pendingCaptureFile by remember { mutableStateOf<File?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val aadhaarBitmap = remember(userId, docVersion) {
        loadKycBitmap(context, userId, KycDocType.AADHAAR)
    }
    val liveBitmap = remember(userId, docVersion) {
        loadKycBitmap(context, userId, KycDocType.LIVE_PHOTO)
    }

    val emailReady = emailInput.trim().let { it.length >= 5 && it.contains("@") && it.contains(".") }
    val phoneReady = phoneInput.count { it.isDigit() } >= 10
    val completedSteps = listOf(
        emailReady,
        phoneReady,
        aadhaarBitmap != null,
        liveBitmap != null
    ).count { it }

    val aadhaarPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            if (saveKycImageFromUri(context, userId, KycDocType.AADHAAR, uri)) {
                docVersion++
                onKycFilesUpdated()
                errorMsg = null
            } else {
                errorMsg = "Could not load selected Aadhaar photo"
            }
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val docType = pendingDocType
        val tempFile = pendingCaptureFile
        if (success && docType != null && tempFile != null) {
            if (saveKycImageFromFile(context, userId, docType, tempFile)) {
                docVersion++
                onKycFilesUpdated()
                errorMsg = null
            } else {
                errorMsg = "Could not save captured photo"
            }
        }
        pendingDocType = null
        pendingCaptureFile = null
    }

    fun startCameraCapture(docType: KycDocType) {
        try {
            val (uri, file) = createTempCaptureTarget(context, userId, docType)
            pendingDocType = docType
            pendingCaptureFile = file
            takePictureLauncher.launch(uri)
        } catch (_: Exception) {
            errorMsg = "Unable to open device camera"
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val target = pendingDocType
        if (granted && target != null) {
            startCameraCapture(target)
        } else {
            pendingDocType = null
            errorMsg = "Camera permission is required to capture Live Photo."
        }
    }

    fun requestCameraAndCapture(docType: KycDocType) {
        errorMsg = null
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            startCameraCapture(docType)
        } else {
            pendingDocType = docType
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.VerifiedUser,
                        contentDescription = "KYC Verification",
                        tint = DeltaIconOrange,
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        text = "KYC Verification",
                        style = MaterialTheme.typography.headlineSmall,
                        color = InkPrimary
                    )
                }

                val isSubmitted = initialKycStatus == "SUBMITTED" || initialKycStatus == "VERIFIED"
                val badgeText = when {
                    isKycVerified || initialKycStatus == "VERIFIED" -> "VERIFIED"
                    isSubmitted -> "Verifying (${formatKycRemainingTime(kycRemainingMillis)})"
                    else -> "$completedSteps / 4 Ready"
                }
                val badgeSuccess = isKycVerified || initialKycStatus == "VERIFIED" || (!isSubmitted && completedSteps == 4)
                Surface(
                    color = if (badgeSuccess) DeltaMintContainer else DeltaAmberContainer,
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (badgeSuccess) DeltaMint else DeltaAmber,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            Text(
                text = if (isKycVerified || initialKycStatus == "VERIFIED") {
                    "Aapka KYC Verified ho chuka hai. Aap bina kisi rukawat ke trade aur withdrawal kar sakte hain."
                } else {
                    "Apna Mail ID, Mobile Number, Aadhaar Card photo aur Live Selfie submit karein — submit karne ke 10 minutes baad KYC VERIFIED show hoga."
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (isKycVerified || initialKycStatus == "VERIFIED") DeltaMint else InkSecondary
            )

            OutlinedTextField(
                value = emailInput,
                onValueChange = { emailInput = it; errorMsg = null },
                label = { Text("Mail ID (Email Address)", color = InkSecondary) },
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
                    .testTag("kyc_email_input")
            )

            OutlinedTextField(
                value = phoneInput,
                onValueChange = { phoneInput = it; errorMsg = null },
                label = { Text("Mobile Number (e.g. +91 98XXXXXXXX)", color = InkSecondary) },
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
                    .testTag("kyc_phone_input")
            )

            // Aadhaar Card Photo Card
            KycPhotoSectionCard(
                title = "Aadhaar Card Photo",
                subtitle = if (aadhaarBitmap != null) "Aadhaar photo attached" else "Upload Aadhaar front/card photo from gallery or camera",
                bitmap = aadhaarBitmap,
                placeholderIcon = Icons.Default.Badge,
                emptyPlaceholderText = "No Aadhaar Card photo added",
                isDone = aadhaarBitmap != null
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            errorMsg = null
                            aadhaarPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        border = BorderStroke(1.dp, DeltaMint.copy(alpha = 0.6f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = DeltaMint),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .testTag("kyc_upload_aadhaar_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.PhotoLibrary,
                            contentDescription = "Upload Aadhaar Photo",
                            tint = DeltaIconOrange,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (aadhaarBitmap != null) "Replace Photo" else "Add Aadhaar")
                    }

                    OutlinedButton(
                        onClick = { requestCameraAndCapture(KycDocType.AADHAAR) },
                        border = BorderStroke(1.dp, TerminalBorder),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = InkPrimary),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier
                            .height(46.dp)
                            .testTag("kyc_camera_aadhaar_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.CameraAlt,
                            contentDescription = "Capture Aadhaar via Camera",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Camera")
                    }

                    if (aadhaarBitmap != null) {
                        OutlinedButton(
                            onClick = {
                                deleteKycPhoto(context, userId, KycDocType.AADHAAR)
                                docVersion++
                                onKycFilesUpdated()
                            },
                            border = BorderStroke(1.dp, DeltaCrimson.copy(alpha = 0.5f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = DeltaCrimson),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            modifier = Modifier.height(46.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = "Remove Aadhaar Photo",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // Live Photo Capture Card
            KycPhotoSectionCard(
                title = "Live Selfie Photo",
                subtitle = if (liveBitmap != null) "Live photo captured" else "Capture a real-time selfie using device camera",
                bitmap = liveBitmap,
                placeholderIcon = Icons.Default.Face,
                emptyPlaceholderText = "No Live Photo captured yet",
                isDone = liveBitmap != null
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { requestCameraAndCapture(KycDocType.LIVE_PHOTO) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TerminalElevated,
                            contentColor = DeltaMint
                        ),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("kyc_take_live_photo_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.CameraAlt,
                            contentDescription = "Take Live Photo",
                            tint = DeltaIconOrange,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (liveBitmap != null) "Retake Live Photo" else "Take Live Photo",
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    if (liveBitmap != null) {
                        OutlinedButton(
                            onClick = {
                                deleteKycPhoto(context, userId, KycDocType.LIVE_PHOTO)
                                docVersion++
                                onKycFilesUpdated()
                            },
                            border = BorderStroke(1.dp, DeltaCrimson.copy(alpha = 0.5f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = DeltaCrimson),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = "Remove Live Photo",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            if (errorMsg != null) {
                Text(errorMsg ?: "", color = DeltaCrimson, style = MaterialTheme.typography.bodySmall)
            }

            Button(
                onClick = {
                    val cleanEmail = emailInput.trim()
                    val cleanPhone = phoneInput.trim()
                    val digitCount = cleanPhone.count { it.isDigit() }
                    when {
                        cleanEmail.length < 5 || !cleanEmail.contains("@") || !cleanEmail.contains(".") ->
                            errorMsg = "Please enter a valid Mail ID"
                        digitCount < 10 ->
                            errorMsg = "Please enter a valid 10-digit Mobile Number"
                        aadhaarBitmap == null ->
                            errorMsg = "Please upload or capture your Aadhaar Card photo"
                        liveBitmap == null ->
                            errorMsg = "Please take a Live Photo using your camera"
                        else ->
                            onSubmitKyc(cleanEmail, cleanPhone, true, true)
                    }
                },
                enabled = !isBusy,
                colors = ButtonDefaults.buttonColors(containerColor = DeltaMint, contentColor = OnDeltaMint),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("submit_kyc_button")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = OnDeltaMint, strokeWidth = 2.dp)
                } else {
                    Text("Submit KYC Verification", fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
        }
    }
}

@Composable
private fun KycPhotoSectionCard(
    title: String,
    subtitle: String,
    bitmap: Bitmap?,
    placeholderIcon: androidx.compose.ui.graphics.vector.ImageVector,
    emptyPlaceholderText: String,
    isDone: Boolean,
    actions: @Composable () -> Unit
) {
    Surface(
        color = TerminalCard,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, if (isDone) DeltaMint.copy(alpha = 0.5f) else TerminalBorder, RoundedCornerShape(16.dp))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleSmall, color = InkPrimary)
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                }
                if (isDone) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "$title Ready",
                        tint = DeltaIconOrange,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            if (bitmap != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(132.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(TerminalElevated)
                        .border(1.dp, TerminalBorder, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = title,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(84.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(TerminalElevated)
                        .border(1.dp, TerminalBorder, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = placeholderIcon,
                            contentDescription = null,
                            tint = InkMuted,
                            modifier = Modifier.size(24.dp)
                        )
                        Text(
                            text = emptyPlaceholderText,
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary
                        )
                    }
                }
            }

            actions()
        }
    }
}
