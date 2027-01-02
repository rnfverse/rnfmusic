package com.rnfverse.rnfmusic.expect.ui

import androidx.compose.runtime.Composable

/** Returns a trigger that plays a crisp, stronger tactile haptic when navigating back. */
@Composable
expect fun rememberBackHaptic(): () -> Unit
