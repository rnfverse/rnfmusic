package com.rnfverse.rnfmusic.expect.ui

import android.Manifest
import android.content.pm.PackageManager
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
import com.rnfverse.rnfmusic.expect.ui.DialogBlurBehind
import com.rnfverse.rnfmusic.ui.component.QrScanner
import com.rnfverse.rnfmusic.ui.component.rnfGlass
import com.rnfverse.rnfmusic.ui.icon.Close
import com.rnfverse.rnfmusic.ui.icon.QrCodeScanner
import com.rnfverse.rnfmusic.ui.icon.SimpIcons
import com.rnfverse.rnfmusic.ui.theme.LocalLiquidGlassEnabled
import com.rnfverse.rnfmusic.ui.theme.typo

@Composable
actual fun PlaylistQrScanner(
    onCode: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var allowed by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    var problem by remember { mutableStateOf("") }
    var manualCode by remember { mutableStateOf("") }
    // The camera reports the same code many times.
    var finished by remember { mutableStateOf(false) }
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
                    Icon(SimpIcons.QrCodeScanner, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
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
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(SimpIcons.Close, contentDescription = "Close", tint = Color.White, modifier = Modifier.size(18.dp))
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
                    problem.isNotEmpty() ->
                        Text(
                            problem,
                            color = Color.White.copy(alpha = 0.85f),
                            style = typo().bodyMedium,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(24.dp),
                        )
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
