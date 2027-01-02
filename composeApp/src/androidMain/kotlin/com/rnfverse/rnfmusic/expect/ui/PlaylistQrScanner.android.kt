package com.rnfverse.rnfmusic.expect.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import java.nio.ByteBuffer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.LuminanceSource
import com.google.zxing.MultiFormatReader
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.ReaderException
import com.google.zxing.common.GlobalHistogramBinarizer
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import com.rnfverse.logger.Logger
import com.rnfverse.rnfmusic.expect.ui.DialogBlurBehind
import com.rnfverse.rnfmusic.ui.component.QrScanner
import com.rnfverse.rnfmusic.ui.component.rnfGlass
import com.rnfverse.rnfmusic.ui.icon.Close
import com.rnfverse.rnfmusic.ui.icon.Photo
import com.rnfverse.rnfmusic.ui.icon.QrCodeScanner
import com.rnfverse.rnfmusic.ui.icon.RnfIcons
import com.rnfverse.rnfmusic.ui.theme.LocalLiquidGlassEnabled
import com.rnfverse.rnfmusic.ui.theme.typo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

@Composable
actual fun PlaylistQrScanner(
    onCode: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var allowed by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    var problem by remember { mutableStateOf("") }
    var manualCode by remember { mutableStateOf("") }
    var isScanningImage by remember { mutableStateOf(false) }
    // The camera reports the same code many times.
    var finished by remember { mutableStateOf(false) }
    val galleryPicker =
        rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
            if (uri == null || finished) return@rememberLauncherForActivityResult
            isScanningImage = true
            problem = ""
            scope.launch {
                val decoded =
                    withTimeoutOrNull(8_000L) {
                        withContext(Dispatchers.IO) { decodeQrFromUri(context, uri) }
                    }
                isScanningImage = false
                if (!decoded.isNullOrBlank()) {
                    if (!finished) {
                        finished = true
                        onCode(decoded)
                    }
                } else {
                    problem = "No QR code found in this image."
                }
            }
        }
    val permission =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            allowed = granted
            if (!granted) problem = "Allow camera access for RnfMusic in your phone's settings."
        }
    LaunchedEffect(Unit) { if (!allowed) permission.launch(Manifest.permission.CAMERA) }

    val glassOn = LocalLiquidGlassEnabled.current
    val cardShape = RoundedCornerShape(28.dp)
    val accent = MaterialTheme.colorScheme.primary
    val scanAnim = rememberInfiniteTransition(label = "qrScan")
    val scanProgress by scanAnim.animateFloat(
        initialValue = 0.08f,
        targetValue = 0.92f,
        animationSpec = infiniteRepeatable(tween(1800, easing = LinearEasing), RepeatMode.Reverse),
        label = "qrScanLine",
    )

    fun submitManual() {
        val cleaned = manualCode.trim()
        if (cleaned.isNotEmpty() && !finished) {
            finished = true
            onCode(cleaned)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        DialogBlurBehind(blurRadiusPx = 115, dimAmount = 0.56f)
        Column(
            modifier =
                Modifier
                    .padding(horizontal = 20.dp)
                    .fillMaxWidth()
                    .widthIn(max = 360.dp)
                    .clip(cardShape)
                    .background(
                        if (glassOn) {
                            Color(0xFF10131F).copy(alpha = 0.60f)
                        } else {
                            Color(0xFF14141C)
                        },
                    ).then(
                        if (glassOn) {
                            Modifier.background(
                                Brush.linearGradient(
                                    listOf(
                                        Color.White.copy(alpha = 0.24f),
                                        Color.White.copy(alpha = 0.04f),
                                        Color.White.copy(alpha = 0.14f),
                                    ),
                                ),
                            )
                        } else {
                            Modifier
                        },
                    ).border(
                        if (glassOn) 1.5.dp else 1.dp,
                        Brush.linearGradient(
                            if (glassOn) {
                                listOf(Color.White.copy(alpha = 0.65f), Color.White.copy(alpha = 0.14f), Color.White.copy(alpha = 0.42f))
                            } else {
                                listOf(Color.White.copy(alpha = 0.18f), Color.White.copy(alpha = 0.10f))
                            },
                        ),
                        cardShape,
                    ).padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Header
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(RnfIcons.QrCodeScanner, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Scan QR code", style = typo().titleMedium, color = Color.White, fontWeight = FontWeight.Bold)
                    Text("Playlist, song, sign-in or sync", style = typo().bodySmall, color = Color.White.copy(alpha = 0.65f))
                }
                Box(
                    Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.1f))
                        .clickable {
                            problem = ""
                            galleryPicker.launch("image/*")
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(RnfIcons.Photo, contentDescription = "Scan from gallery", tint = Color.White, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.width(8.dp))
                Box(
                    Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.1f))
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(RnfIcons.Close, contentDescription = "Close", tint = Color.White, modifier = Modifier.size(18.dp))
                }
            }

            Spacer(Modifier.height(18.dp))

            // Viewfinder with rounded corners, corner brackets, and animated scan line
            val frameShape = RoundedCornerShape(22.dp)
            Box(
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(frameShape)
                    .background(Color.Black.copy(alpha = 0.65f))
                    .border(1.dp, Color.White.copy(alpha = 0.12f), frameShape),
                contentAlignment = Alignment.Center,
            ) {
                when {
                    isScanningImage -> {
                        Box(Modifier.fillMaxSize().background(Color(0xFF0B0D14)), contentAlignment = Alignment.Center) {
                            // Animated scan laser across the preview while decoding the selected image.
                            Canvas(Modifier.fillMaxSize().padding(22.dp)) {
                                val y = size.height * scanProgress
                                drawLine(
                                    brush = Brush.horizontalGradient(listOf(Color.Transparent, accent, Color.White, accent, Color.Transparent)),
                                    start = Offset(0f, y),
                                    end = Offset(size.width, y),
                                    strokeWidth = 3.dp.toPx(),
                                    cap = StrokeCap.Round,
                                )
                            }
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                androidx.compose.material3.CircularProgressIndicator(
                                    color = accent,
                                    strokeWidth = 3.dp,
                                    modifier = Modifier.size(36.dp),
                                )
                                Text(
                                    "Scanning image…",
                                    color = Color.White,
                                    style = typo().bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                    problem.isNotEmpty() ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.padding(24.dp),
                        ) {
                            Text(
                                problem,
                                color = Color.White.copy(alpha = 0.88f),
                                style = typo().bodyMedium,
                                textAlign = TextAlign.Center,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                if (allowed) {
                                    Button(
                                        onClick = { problem = "" },
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = MaterialTheme.colorScheme.onPrimary),
                                    ) {
                                        Text("Use camera", fontWeight = FontWeight.SemiBold)
                                    }
                                }
                                Button(
                                    onClick = {
                                        problem = ""
                                        galleryPicker.launch("image/*")
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.14f), contentColor = Color.White),
                                ) {
                                    Text("Pick another", fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    allowed -> {
                        QrScanner(
                            onResult = { text ->
                                if (!finished) {
                                    finished = true
                                    onCode(text)
                                }
                            },
                            onCameraUnavailable = { problem = "The camera is not available." },
                            modifier = Modifier.fillMaxSize(),
                        )
                        // Corner brackets & glowing scan bar overlay
                        Canvas(Modifier.fillMaxSize().padding(22.dp)) {
                            val stroke = 3.5.dp.toPx()
                            val corner = 26.dp.toPx()
                            val w = size.width
                            val h = size.height
                            val c = Color.White.copy(alpha = 0.92f)
                            // Top-left
                            drawLine(c, Offset(0f, 0f), Offset(corner, 0f), stroke, StrokeCap.Round)
                            drawLine(c, Offset(0f, 0f), Offset(0f, corner), stroke, StrokeCap.Round)
                            // Top-right
                            drawLine(c, Offset(w - corner, 0f), Offset(w, 0f), stroke, StrokeCap.Round)
                            drawLine(c, Offset(w, 0f), Offset(w, corner), stroke, StrokeCap.Round)
                            // Bottom-left
                            drawLine(c, Offset(0f, h), Offset(corner, h), stroke, StrokeCap.Round)
                            drawLine(c, Offset(0f, h - corner), Offset(0f, h), stroke, StrokeCap.Round)
                            // Bottom-right
                            drawLine(c, Offset(w - corner, h), Offset(w, h), stroke, StrokeCap.Round)
                            drawLine(c, Offset(w, h - corner), Offset(w, h), stroke, StrokeCap.Round)
                            // Animated scan line
                            val y = h * scanProgress
                            drawLine(
                                brush = Brush.horizontalGradient(listOf(Color.Transparent, accent, Color.White, accent, Color.Transparent)),
                                start = Offset(10.dp.toPx(), y),
                                end = Offset(w - 10.dp.toPx(), y),
                                strokeWidth = 2.5.dp.toPx(),
                                cap = StrokeCap.Round,
                            )
                        }
                    }
                    else ->
                        Text(
                            "Waiting for camera permission…",
                            color = Color.White.copy(alpha = 0.8f),
                            style = typo().bodyMedium,
                            textAlign = TextAlign.Center,
                        )
                }
            }

            // "or" separator
            Row(
                Modifier.fillMaxWidth().padding(vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.weight(1f).height(1.dp).background(Color.White.copy(alpha = 0.16f)))
                Text(
                    "or",
                    color = Color.White.copy(alpha = 0.6f),
                    fontSize = 13.sp,
                    modifier = Modifier.padding(horizontal = 12.dp),
                )
                Box(Modifier.weight(1f).height(1.dp).background(Color.White.copy(alpha = 0.16f)))
            }

            // Enter code field + Add button
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = manualCode,
                    onValueChange = { manualCode = it },
                    textStyle = TextStyle(color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium),
                    placeholder = { Text("Enter code", color = Color.White.copy(alpha = 0.86f), fontSize = 14.sp) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { submitManual() }),
                    colors =
                        OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = accent,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.45f),
                            focusedContainerColor = Color(0xFF0E1019).copy(alpha = 0.90f),
                            unfocusedContainerColor = Color(0xFF0E1019).copy(alpha = 0.78f),
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedPlaceholderColor = Color.White.copy(alpha = 0.86f),
                            unfocusedPlaceholderColor = Color.White.copy(alpha = 0.86f),
                            cursorColor = accent,
                        ),
                    modifier = Modifier.weight(1f),
                )
                Button(
                    onClick = { submitManual() },
                    enabled = manualCode.isNotBlank(),
                    shape = RoundedCornerShape(14.dp),
                    colors =
                        ButtonDefaults.buttonColors(
                            containerColor = accent,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            disabledContainerColor = Color.White.copy(alpha = 0.16f),
                            disabledContentColor = Color.White.copy(alpha = 0.45f),
                        ),
                    modifier = Modifier.height(52.dp),
                ) {
                    Text("Add", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

private val GALLERY_QR_HINTS =
    mapOf(
        DecodeHintType.TRY_HARDER to true,
        DecodeHintType.ALSO_INVERTED to true,
        DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE),
    )

private val PURE_QR_HINTS =
    mapOf(
        DecodeHintType.TRY_HARDER to true,
        DecodeHintType.PURE_BARCODE to true,
        DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE),
    )

/**
 * Decodes a QR code from a gallery/downloads image URI.
 * Reads the URI stream ONCE into memory (many Downloads/Photo providers return empty bytes on a
 * second openInputStream call), decodes with ImageDecoder on API 28+ (PNG/WebP/HEIC/AVIF/EXIF),
 * then runs pure-barcode, white-box crop, smooth downscale, quiet-zone padding, and contrast passes.
 */
private fun decodeQrFromUri(
    context: Context,
    uri: Uri,
): String? {
    fun tryDecodeSource(source: LuminanceSource): String? {
        val qrReader = QRCodeReader()
        val multiReader = MultiFormatReader().apply { setHints(GALLERY_QR_HINTS) }
        val candidates =
            listOf(
                BinaryBitmap(HybridBinarizer(source)),
                BinaryBitmap(GlobalHistogramBinarizer(source)),
                BinaryBitmap(HybridBinarizer(source.invert())),
                BinaryBitmap(GlobalHistogramBinarizer(source.invert())),
            )
        for (bmp in candidates) {
            try {
                return qrReader.decode(bmp, PURE_QR_HINTS).text
            } catch (_: ReaderException) {
            } finally {
                qrReader.reset()
            }
            try {
                return qrReader.decode(bmp, GALLERY_QR_HINTS).text
            } catch (_: ReaderException) {
            } finally {
                qrReader.reset()
            }
            try {
                return multiReader.decodeWithState(bmp).text
            } catch (_: ReaderException) {
            } finally {
                multiReader.reset()
            }
        }
        return null
    }

    fun tryDecodePixels(
        pixels: IntArray,
        w: Int,
        h: Int,
    ): String? {
        // 1) Standard luminance pass
        tryDecodeSource(RGBLuminanceSource(w, h, pixels))?.let { return it }

        // 2) High-contrast binarized grayscale pass (recovers washed-out or styled dark-mode QRs)
        var sum = 0L
        var minLum = 255
        var maxLum = 0
        val lums = IntArray(pixels.size)
        for (i in pixels.indices) {
            val p = pixels[i]
            val r = (p shr 16) and 0xFF
            val g = (p shr 8) and 0xFF
            val b = p and 0xFF
            val lum = (r * 30 + g * 59 + b * 11) / 100
            lums[i] = lum
            sum += lum
            if (lum < minLum) minLum = lum
            if (lum > maxLum) maxLum = lum
        }
        val avg = (sum / pixels.size.coerceAtLeast(1)).toInt()
        val mid = (minLum + maxLum) / 2
        val thresholds = listOf(avg, mid).distinct()
        for (th in thresholds) {
            val bw = IntArray(pixels.size)
            for (i in pixels.indices) {
                bw[i] = if (lums[i] >= th) android.graphics.Color.WHITE else android.graphics.Color.BLACK
            }
            tryDecodeSource(RGBLuminanceSource(w, h, bw))?.let { return it }
        }

        // 3) Single-channel max/min contrast pass (recovers tinted/gradient colored QR modules)
        val stretched = IntArray(pixels.size)
        val span = (maxLum - minLum).coerceAtLeast(1)
        for (i in pixels.indices) {
            val v = (((lums[i] - minLum) * 255) / span).coerceIn(0, 255)
            stretched[i] = android.graphics.Color.rgb(v, v, v)
        }
        tryDecodeSource(RGBLuminanceSource(w, h, stretched))?.let { return it }

        // 4) Morphological dark dilation (seals tiny white corner pinholes between rounded-dot QR
        // modules — proven fix for RnfMusic share cards saved with drawRoundRect!).
        val threshold = avg.coerceIn(96, 175)
        for (radius in intArrayOf(2, 3)) {
            if (w * h > 1_600_000) break
            val dilated = IntArray(w * h)
            for (y in 0 until h) {
                val y0 = (y - radius).coerceAtLeast(0)
                val y1 = (y + radius).coerceAtMost(h - 1)
                for (x in 0 until w) {
                    val x0 = (x - radius).coerceAtLeast(0)
                    val x1 = (x + radius).coerceAtMost(w - 1)
                    var dark = false
                    outer@ for (ny in y0..y1) {
                        val row = ny * w
                        for (nx in x0..x1) {
                            if (lums[row + nx] < threshold) {
                                dark = true
                                break@outer
                            }
                        }
                    }
                    dilated[y * w + x] = if (dark) android.graphics.Color.BLACK else android.graphics.Color.WHITE
                }
            }
            tryDecodeSource(RGBLuminanceSource(w, h, dilated))?.let { return it }
        }

        return null
    }

    fun decodeWithPadding(raw: Bitmap): String? {
        val w = raw.width
        val h = raw.height
        if (w < 24 || h < 24) return null

        // Composite onto a solid WHITE background first so downloaded PNG QR codes with
        // transparent backgrounds don't collapse to black-on-black pixels.
        val flat = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        try {
            val flatCanvas = android.graphics.Canvas(flat)
            flatCanvas.drawColor(android.graphics.Color.WHITE)
            flatCanvas.drawBitmap(raw, 0f, 0f, null)
            val pixels = IntArray(w * h)
            flat.getPixels(pixels, 0, w, 0, 0, w, h)
            tryDecodePixels(pixels, w, h)?.let { return it }

            // Add a white quiet zone around tightly cropped QR codes.
            val pad = (minOf(w, h) * 0.16f).toInt().coerceIn(28, 120)
            val padded = Bitmap.createBitmap(w + pad * 2, h + pad * 2, Bitmap.Config.ARGB_8888)
            try {
                val canvas = android.graphics.Canvas(padded)
                canvas.drawColor(android.graphics.Color.WHITE)
                canvas.drawBitmap(flat, pad.toFloat(), pad.toFloat(), null)
                val pw = padded.width
                val ph = padded.height
                val pPixels = IntArray(pw * ph)
                padded.getPixels(pPixels, 0, pw, 0, 0, pw, ph)
                tryDecodePixels(pPixels, pw, ph)?.let { return it }
            } finally {
                padded.recycle()
            }

            // Large crisp PNG QRs can break HybridBinarizer's 8x8 blocks when a single module is
            // 25-40px wide; smoothly downscaling to ~440px makes finder patterns lock immediately.
            val longest = maxOf(w, h)
            if (longest > 680) {
                val scale = 440f / longest.toFloat()
                val dw = (w * scale).toInt().coerceAtLeast(64)
                val dh = (h * scale).toInt().coerceAtLeast(64)
                val small = Bitmap.createScaledBitmap(flat, dw, dh, true)
                try {
                    val sPad = (minOf(dw, dh) * 0.12f).toInt().coerceIn(20, 64)
                    val sPadded = Bitmap.createBitmap(dw + sPad * 2, dh + sPad * 2, Bitmap.Config.ARGB_8888)
                    try {
                        val sCanvas = android.graphics.Canvas(sPadded)
                        sCanvas.drawColor(android.graphics.Color.WHITE)
                        sCanvas.drawBitmap(small, sPad.toFloat(), sPad.toFloat(), null)
                        val spw = sPadded.width
                        val sph = sPadded.height
                        val spPixels = IntArray(spw * sph)
                        sPadded.getPixels(spPixels, 0, spw, 0, 0, spw, sph)
                        tryDecodePixels(spPixels, spw, sph)?.let { return it }
                    } finally {
                        sPadded.recycle()
                    }
                } finally {
                    small.recycle()
                }
            }

            // Upscale small crisp PNG QR codes with nearest-neighbor so module edges stay sharp.
            if (longest < 520) {
                val scale = if (maxOf(w, h) < 220) 4 else 2
                val scaled = Bitmap.createScaledBitmap(flat, w * scale, h * scale, false)
                try {
                    val sw = scaled.width
                    val sh = scaled.height
                    val sPad = (minOf(sw, sh) * 0.16f).toInt().coerceIn(32, 120)
                    val sPadded = Bitmap.createBitmap(sw + sPad * 2, sh + sPad * 2, Bitmap.Config.ARGB_8888)
                    try {
                        val sCanvas = android.graphics.Canvas(sPadded)
                        sCanvas.drawColor(android.graphics.Color.WHITE)
                        sCanvas.drawBitmap(scaled, sPad.toFloat(), sPad.toFloat(), null)
                        val spw = sPadded.width
                        val sph = sPadded.height
                        val spPixels = IntArray(spw * sph)
                        sPadded.getPixels(spPixels, 0, spw, 0, 0, spw, sph)
                        tryDecodePixels(spPixels, spw, sph)?.let { return it }
                    } finally {
                        sPadded.recycle()
                    }
                } finally {
                    scaled.recycle()
                }
            }
            return null
        } finally {
            flat.recycle()
        }
    }

    fun findWhiteQrBoxCrop(bitmap: Bitmap): Bitmap? {
        val w = bitmap.width
        val h = bitmap.height
        if (w < 120 || h < 120) return null
        val step = (maxOf(w, h) / 240).coerceAtLeast(1)
        val gw = (w + step - 1) / step
        val gh = (h + step - 1) / step
        val isWhite = BooleanArray(gw * gh)
        val rowCounts = IntArray(gh)
        for (gy in 0 until gh) {
            val y = (gy * step).coerceAtMost(h - 1)
            var count = 0
            for (gx in 0 until gw) {
                val x = (gx * step).coerceAtMost(w - 1)
                val p = bitmap.getPixel(x, y)
                val a = (p ushr 24) and 0xFF
                val r = (p shr 16) and 0xFF
                val g = (p shr 8) and 0xFF
                val b = p and 0xFF
                // Transparent pixels count as white when composited onto a white card background.
                if (a < 32 || (r >= 220 && g >= 220 && b >= 220)) {
                    isWhite[gy * gw + gx] = true
                    count++
                }
            }
            rowCounts[gy] = count
        }
        val minRowWhite = (gw * 0.28f).toInt().coerceAtLeast(1)
        var bestTop = -1
        var bestBottom = -1
        var curTop = -1
        for (gy in 0 until gh) {
            if (rowCounts[gy] >= minRowWhite) {
                if (curTop == -1) curTop = gy
            } else if (curTop != -1) {
                if (gy - curTop > bestBottom - bestTop) {
                    bestTop = curTop
                    bestBottom = gy - 1
                }
                curTop = -1
            }
        }
        if (curTop != -1 && gh - curTop > bestBottom - bestTop) {
            bestTop = curTop
            bestBottom = gh - 1
        }
        if (bestTop == -1 || bestBottom - bestTop < 12) return null
        val bandH = bestBottom - bestTop + 1
        val minColWhite = (bandH * 0.25f).toInt().coerceAtLeast(1)
        var left = -1
        var right = -1
        for (gx in 0 until gw) {
            var count = 0
            for (gy in bestTop..bestBottom) {
                if (isWhite[gy * gw + gx]) count++
            }
            if (count >= minColWhite) {
                if (left == -1) left = gx
                right = gx
            }
        }
        if (left == -1 || right - left < 12) return null
        val x0 = (left * step).coerceIn(0, w - 1)
        val y0 = (bestTop * step).coerceIn(0, h - 1)
        val cw = (((right + 1) * step) - x0).coerceAtMost(w - x0)
        val ch = (((bestBottom + 1) * step) - y0).coerceAtMost(h - y0)
        if (cw < 80 || ch < 80) return null
        // Skip if essentially the entire image (already decoded in the full-image pass).
        if (cw > w * 0.94f && ch > h * 0.94f) return null
        return runCatching { Bitmap.createBitmap(bitmap, x0, y0, cw, ch) }.getOrNull()
    }

    fun decodeRegions(bitmap: Bitmap): String? {
        // First isolate the bright white QR box inside colored gradient share cards or screenshots.
        findWhiteQrBoxCrop(bitmap)?.let { box ->
            try {
                decodeWithPadding(box)?.let { return it }
            } finally {
                if (box !== bitmap) box.recycle()
            }
        }
        decodeWithPadding(bitmap)?.let { return it }
        val w = bitmap.width
        val h = bitmap.height
        // Also try cropped sub-regions common in full phone screenshots & RnfMusic share cards.
        val crops =
            listOf(
                Triple((w * 0.08f).toInt(), (h * 0.15f).toInt(), Pair((w * 0.84f).toInt(), (h * 0.70f).toInt())),
                Triple(0, (h * 0.10f).toInt(), Pair(w, (h * 0.55f).toInt())),
                Triple(0, (h * 0.35f).toInt(), Pair(w, (h * 0.55f).toInt())),
                Triple((w * 0.15f).toInt(), (h * 0.22f).toInt(), Pair((w * 0.70f).toInt(), (h * 0.50f).toInt())),
            )
        for ((x, y, size) in crops) {
            val cw = size.first.coerceAtMost(w - x)
            val ch = size.second.coerceAtMost(h - y)
            if (cw < 64 || ch < 64) continue
            val crop = runCatching { Bitmap.createBitmap(bitmap, x, y, cw, ch) }.getOrNull() ?: continue
            try {
                decodeWithPadding(crop)?.let { return it }
            } finally {
                if (crop !== bitmap) crop.recycle()
            }
        }
        return null
    }

    return try {
        // Read the URI ONCE into memory so Downloads/Photo providers never return EOF on a second open.
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
        if (bytes == null || bytes.isEmpty()) {
            Logger.w("QrScanner", "Gallery image stream was empty for uri=$uri")
            return null
        }

        // Prefer ImageDecoder on API 28+ (handles PNG, WebP, HEIC, AVIF, indexed PNG, EXIF rotation).
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val decodedBitmap =
                runCatching {
                    val source = ImageDecoder.createSource(ByteBuffer.wrap(bytes))
                    ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                        val maxSide = maxOf(info.size.width, info.size.height)
                        if (maxSide > 1600) {
                            val scale = 1600f / maxSide.toFloat()
                            decoder.setTargetSize(
                                (info.size.width * scale).toInt().coerceAtLeast(1),
                                (info.size.height * scale).toInt().coerceAtLeast(1),
                            )
                        }
                    }
                }.getOrNull()
            if (decodedBitmap != null) {
                try {
                    decodeRegions(decodedBitmap)?.let { return it }
                } finally {
                    decodedBitmap.recycle()
                }
            }
        }

        // Fallback to BitmapFactory from the same in-memory ByteArray.
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
        if (maxDim <= 0) {
            Logger.w("QrScanner", "Could not read image bounds for uri=$uri (${bytes.size} bytes)")
            return null
        }

        val deadlineMs = System.currentTimeMillis() + 7_500L
        val targets = listOf(1280, 720, 1800)
        for (target in targets) {
            if (System.currentTimeMillis() > deadlineMs) break
            var sample = 1
            while (maxDim / sample > target) {
                sample *= 2
            }
            val decodeOpts =
                BitmapFactory.Options().apply {
                    inSampleSize = sample
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
            val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts) ?: continue
            try {
                decodeRegions(bitmap)?.let { return it }
            } finally {
                bitmap.recycle()
            }
        }
        Logger.w("QrScanner", "No QR found in ${bounds.outWidth}x${bounds.outHeight} image (${bytes.size} bytes)")
        null
    } catch (e: Exception) {
        Logger.e("QrScanner", "Gallery decode error: ${e.message}")
        null
    }
}
