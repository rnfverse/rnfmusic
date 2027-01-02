package com.rnfverse.rnfmusic.ui.component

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import com.rnfverse.rnfmusic.expect.saveImageToDevice
import com.rnfverse.rnfmusic.expect.shareImage
import com.rnfverse.rnfmusic.expect.ui.DialogBlurBehind
import com.rnfverse.rnfmusic.expect.ui.encodeQrMatrix
import com.rnfverse.rnfmusic.expect.ui.rememberSaveImagePermission
import com.rnfverse.rnfmusic.expect.ui.toImageBitmap
import com.rnfverse.rnfmusic.expect.ui.toPngByteArray
import com.rnfverse.rnfmusic.ui.component.capture.capturable
import com.rnfverse.rnfmusic.ui.component.capture.rememberCaptureController
import com.rnfverse.rnfmusic.ui.theme.LocalLiquidGlassEnabled
import kotlinx.coroutines.launch

private val PRESETS =
    listOf(
        Color(0xFF8E5BFF) to Color(0xFFFF4F8B),
        Color(0xFF00B4DB) to Color(0xFF2B4CCB),
        Color(0xFFFF9966) to Color(0xFFD9345A),
        Color(0xFF11998E) to Color(0xFF38C172),
    )

/**
 * A share card: the QR code on a gradient the person picks, from the covers' own colours or a preset.
 * [payload] null means the code is still being made; [status] says what is happening.
 */
@Composable
fun QrShareDialog(
    title: String,
    payload: String?,
    coverUrls: List<String>,
    onDismiss: () -> Unit,
    status: String = "",
    codeText: String? = null,
) {
    var fromCovers by remember { mutableStateOf(mapOf<String, Pair<Color, Color>>()) }
    var chosen by remember { mutableStateOf<Pair<Color, Color>?>(null) }
    var message by remember { mutableStateOf("") }
    val gradient = chosen ?: coverUrls.firstNotNullOfOrNull { fromCovers[it] } ?: PRESETS.first()
    val controller = rememberCaptureController()
    val scope = rememberCoroutineScope()
    val fileName = remember(title) { "RnfMusic_" + title.take(24).map { if (it.isLetterOrDigit()) it else '_' }.joinToString("") + ".png" }
    val save =
        rememberSaveImagePermission { granted ->
            if (granted) {
                scope.launch {
                    val bytes = controller.captureAsync().await().toPngByteArray()
                    message = if (bytes != null && saveImageToDevice(bytes, fileName)) "Saved." else "Could not save."
                }
            } else {
                message = "Storage permission was refused."
            }
        }

    val glassOn = LocalLiquidGlassEnabled.current
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        DialogBlurBehind(blurRadiusPx = 120, dimAmount = 0.58f)
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .clickable(onClick = onDismiss),
            contentAlignment = Alignment.Center,
        ) {
            // Deep frosted backdrop scrim + heavily blurred ambient glow behind the glass QR card.
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = if (glassOn) 0.44f else 0.72f)),
            )
            Box(
                Modifier
                    .size(480.dp)
                    .blur(110.dp)
                    .background(
                        Brush.radialGradient(
                            listOf(gradient.first.copy(alpha = 0.48f), gradient.second.copy(alpha = 0.34f), Color.Transparent),
                        ),
                        CircleShape,
                    ),
            )
            val cardShape = RoundedCornerShape(28.dp)
            Column(
                Modifier
                    .padding(horizontal = 24.dp)
                    .widthIn(max = 360.dp)
                    .clip(cardShape)
                    .background(
                        if (glassOn) Color(0xFF141520).copy(alpha = 0.64f) else Color(0xFF16151F).copy(alpha = 0.96f),
                    ).then(
                        if (glassOn) {
                            Modifier.background(
                                Brush.linearGradient(
                                    listOf(Color.White.copy(alpha = 0.24f), Color.White.copy(alpha = 0.04f), Color.White.copy(alpha = 0.14f)),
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
                                listOf(Color.White.copy(alpha = 0.26f), Color.White.copy(alpha = 0.08f), Color.White.copy(alpha = 0.18f))
                            },
                        ),
                        cardShape,
                    ).clickable(enabled = false) {}
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
            if (payload == null) {
                // Sleek glass status card when signing in / syncing is required or generating a code.
                Box(
                    Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(listOf(gradient.first.copy(alpha = 0.30f), gradient.second.copy(alpha = 0.25f))),
                        ).border(1.dp, Color.White.copy(alpha = 0.28f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("♪", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = if (status.contains("Sign in", ignoreCase = true)) "Share playlist" else "Creating QR code",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = status.ifEmpty { "Creating your code…" },
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 6.dp),
                )
                Spacer(Modifier.height(4.dp))
            } else {
                val qrTextColor =
                    if ((gradient.first.luminance() + gradient.second.luminance()) / 2f > 0.52f) {
                        Color(0xFF141414)
                    } else {
                        Color.White
                    }
                Column(
                    Modifier
                        .capturable(controller)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(Brush.linearGradient(listOf(gradient.first, gradient.second)))
                        .padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(title, color = qrTextColor, fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 2, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(16.dp))
                    GradientQr(payload, gradient)
                    Spacer(Modifier.height(14.dp))
                    Text(codeText ?: "Scan with RnfMusic", color = qrTextColor, fontSize = 13.sp)
                    Text("RnfMusic", color = qrTextColor.copy(alpha = 0.8f), fontSize = 11.sp)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    // Cover colours first; a cover that has not loaded yet shows nothing.
                    (coverUrls.mapNotNull { fromCovers[it] }.distinct() + PRESETS).take(7).forEach { pair ->
                        Box(
                            Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(pair.first, pair.second)))
                                .border(if (pair == gradient) 2.dp else 0.dp, if (pair == gradient) Color.White else Color.Transparent, CircleShape)
                                .clickable { chosen = pair },
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = {
                        scope.launch {
                            val bytes = controller.captureAsync().await().toPngByteArray()
                            if (bytes == null || !shareImage(bytes, fileName, "Share QR code")) message = "Could not share."
                        }
                    }) { Text("Share image", color = Color.White) }
                    TextButton(onClick = { save.requestIfNeeded() }) { Text("Save image", color = Color.White) }
                }
                if (message.isNotEmpty()) Text(message, color = Color.White, fontSize = 12.sp)
            }
            TextButton(onClick = onDismiss) { Text("Close", color = Color.White.copy(alpha = 0.7f)) }
            }
        }
    }

    // Loaded out of sight, only to read their colours.
    coverUrls.take(4).forEach { url ->
        AsyncImage(
            model = ImageRequest.Builder(LocalPlatformContext.current).data(url).build(),
            contentDescription = null,
            modifier = Modifier.size(1.dp),
            onSuccess = { state ->
                state.result.image.toImageBitmap().dominantColors()?.let { fromCovers = fromCovers + (url to it) }
            },
        )
    }
}

/** Rounded dots in darkened versions of the gradient on white, with crisp square finder patterns so every scanner reads it immediately. */
@Composable
private fun GradientQr(
    text: String,
    gradient: Pair<Color, Color>,
) {
    val matrix = remember(text) { encodeQrMatrix(text) }
    val margin =
        remember(matrix) {
            var m = 0
            while (m < matrix.size && !matrix[m, m]) m++
            m
        }
    val ink = listOf(lerp(gradient.first, Color.Black, 0.65f), lerp(gradient.second, Color.Black, 0.65f))
    Canvas(
        Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(RoundedCornerShape(20.dp))
            .background(Color.White)
            .padding(18.dp),
    ) {
        val s = matrix.size
        val cell = size.minDimension / s
        val brush = Brush.linearGradient(ink, Offset.Zero, Offset(size.width, size.height))
        for (y in 0 until s) {
            for (x in 0 until s) {
                if (!matrix[x, y]) continue
                val inFinder =
                    (x in margin until margin + 7 && y in margin until margin + 7) ||
                        (x in s - margin - 7 until s - margin && y in margin until margin + 7) ||
                        (x in margin until margin + 7 && y in s - margin - 7 until s - margin)
                val hasLeft = x > 0 && matrix[x - 1, y]
                val hasRight = x + 1 < s && matrix[x + 1, y]
                val hasUp = y > 0 && matrix[x, y - 1]
                val hasDown = y + 1 < s && matrix[x, y + 1]
                if (inFinder || hasLeft || hasRight || hasUp || hasDown) {
                    // Connected modules & finder patterns draw as solid overlapping rects — zero
                    // white corner pinholes so every scanner reads saved PNGs on the first try.
                    drawRect(brush, Offset(x * cell, y * cell), Size(cell + 1f, cell + 1f))
                } else {
                    drawRoundRect(brush, Offset(x * cell, y * cell), Size(cell + 0.5f, cell + 0.5f), CornerRadius(cell * 0.25f))
                }
            }
        }
    }
}
