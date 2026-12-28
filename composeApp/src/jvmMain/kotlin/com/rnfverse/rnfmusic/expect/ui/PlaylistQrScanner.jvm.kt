package com.rnfverse.rnfmusic.expect.ui

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.google.zxing.BinaryBitmap
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import java.awt.FileDialog
import java.awt.Frame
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

private fun readQr(file: File): String? =
    runCatching {
        val image = ImageIO.read(file)
        val pixels = image.getRGB(0, 0, image.width, image.height, null, 0, image.width)
        QRCodeReader().decode(BinaryBitmap(HybridBinarizer(RGBLuminanceSource(image.width, image.height, pixels)))).text
    }.getOrNull()
