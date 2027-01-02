package com.rnfverse.rnfmusic.expect.ui

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import java.awt.Color
import java.awt.FileDialog
import java.awt.Frame
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO

/** Computers rarely have a camera pointed at a phone, so Desktop reads the code from a saved picture. */
@Composable
actual fun PlaylistQrScanner(
    onCode: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var problem by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add from a QR picture") },
        text = { Text(problem.ifEmpty { "Choose a screenshot or photo of the QR code." }) },
        confirmButton = {
            TextButton(onClick = {
                val dialog = FileDialog(null as Frame?, "Choose QR picture", FileDialog.LOAD)
                dialog.isVisible = true
                val name = dialog.file
                if (name != null) {
                    val text = readQr(File(dialog.directory, name))
                    if (text != null) {
                        onCode(text)
                    } else {
                        problem = "No QR code was found in that picture."
                    }
                }
            }) { Text("Choose picture") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } },
    )
}

private val QR_HINTS =
    mapOf(
        DecodeHintType.TRY_HARDER to true,
        DecodeHintType.ALSO_INVERTED to true,
        DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE),
    )

private fun readQr(file: File): String? =
    runCatching {
        val raw = ImageIO.read(file) ?: return null
        // Composite onto white so transparent PNG QR codes never collapse to black-on-black.
        val flat = BufferedImage(raw.width, raw.height, BufferedImage.TYPE_INT_ARGB)
        flat.createGraphics().apply {
            color = Color.WHITE
            fillRect(0, 0, raw.width, raw.height)
            drawImage(raw, 0, 0, null)
            dispose()
        }
        findWhiteQrBox(flat)?.let { box -> decodeWithPadding(box)?.let { return it } }
        decodeWithPadding(flat)
    }.getOrNull()

private fun findWhiteQrBox(image: BufferedImage): BufferedImage? {
    val w = image.width
    val h = image.height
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
            val p = image.getRGB(x, y)
            val r = (p shr 16) and 0xFF
            val g = (p shr 8) and 0xFF
            val b = p and 0xFF
            if (r >= 220 && g >= 220 && b >= 220) {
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
    if (cw < 80 || ch < 80 || (cw > w * 0.94f && ch > h * 0.94f)) return null
    return image.getSubimage(x0, y0, cw, ch)
}

private fun decodeWithPadding(image: BufferedImage): String? {
    val pixels = image.getRGB(0, 0, image.width, image.height, null, 0, image.width)
    decodePixels(pixels, image.width, image.height)?.let { return it }
    val pad = (minOf(image.width, image.height) * 0.16f).toInt().coerceIn(28, 120)
    val padded = BufferedImage(image.width + pad * 2, image.height + pad * 2, BufferedImage.TYPE_INT_ARGB)
    padded.createGraphics().apply {
        color = Color.WHITE
        fillRect(0, 0, padded.width, padded.height)
        drawImage(image, pad, pad, null)
        dispose()
    }
    val pp = padded.getRGB(0, 0, padded.width, padded.height, null, 0, padded.width)
    return decodePixels(pp, padded.width, padded.height)
}

private fun decodePixels(
    pixels: IntArray,
    w: Int,
    h: Int,
): String? {
    decodeSource(RGBLuminanceSource(w, h, pixels))?.let { return it }
    var sum = 0L
    val lums = IntArray(pixels.size)
    for (i in pixels.indices) {
        val p = pixels[i]
        val lum = (((p shr 16) and 0xFF) * 30 + ((p shr 8) and 0xFF) * 59 + (p and 0xFF) * 11) / 100
        lums[i] = lum
        sum += lum
    }
    val avg = (sum / pixels.size.coerceAtLeast(1)).toInt()
    val bw = IntArray(pixels.size) { if (lums[it] >= avg) 0xFFFFFFFF.toInt() else 0xFF000000.toInt() }
    decodeSource(RGBLuminanceSource(w, h, bw))?.let { return it }

    // Seal tiny white corner pinholes between rounded-dot QR modules (older saved RnfMusic cards).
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
                dilated[y * w + x] = if (dark) 0xFF000000.toInt() else 0xFFFFFFFF.toInt()
            }
        }
        decodeSource(RGBLuminanceSource(w, h, dilated))?.let { return it }
    }
    return null
}

private fun decodeSource(source: LuminanceSource): String? {
    val qrReader = QRCodeReader()
    val multiReader = MultiFormatReader().apply { setHints(QR_HINTS) }
    val candidates =
        listOf(
            BinaryBitmap(HybridBinarizer(source)),
            BinaryBitmap(GlobalHistogramBinarizer(source)),
            BinaryBitmap(HybridBinarizer(source.invert())),
            BinaryBitmap(GlobalHistogramBinarizer(source.invert())),
        )
    for (bmp in candidates) {
        try {
            return qrReader.decode(bmp, QR_HINTS).text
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
