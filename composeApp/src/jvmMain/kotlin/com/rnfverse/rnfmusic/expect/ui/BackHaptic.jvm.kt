package com.rnfverse.rnfmusic.expect.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

@Composable
actual fun rememberBackHaptic(): () -> Unit = remember { {} }
