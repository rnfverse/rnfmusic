package com.rnfverse.rnfmusic.expect.ui

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView

@Composable
actual fun rememberBackHaptic(): () -> Unit {
    val view = LocalView.current
    val context = LocalContext.current
    return remember(view, context) {
        {
            val vibrator =
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
                } else {
                    @Suppress("DEPRECATION")
                    context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                }
            val vibrated =
                runCatching {
                    if (vibrator != null && vibrator.hasVibrator()) {
                        when {
                            Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q -> {
                                vibrator.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_HEAVY_CLICK))
                                true
                            }
                            Build.VERSION.SDK_INT >= Build.VERSION_CODES.O -> {
                                vibrator.vibrate(VibrationEffect.createOneShot(22L, 210))
                                true
                            }
                            else -> {
                                @Suppress("DEPRECATION")
                                vibrator.vibrate(22L)
                                true
                            }
                        }
                    } else {
                        false
                    }
                }.getOrDefault(false)
            if (!vibrated) {
                view.performHapticFeedback(
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        HapticFeedbackConstants.CONFIRM
                    } else {
                        HapticFeedbackConstants.LONG_PRESS
                    },
                    HapticFeedbackConstants.FLAG_IGNORE_GLOBAL_SETTING,
                )
            }
        }
    }
}
