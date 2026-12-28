package com.rnfverse.rnfmusic.ui.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.rnfverse.rnfmusic.Platform
import com.rnfverse.rnfmusic.getPlatform

/** Pull-to-refresh on touch screens only: with a mouse wheel it fires on every scroll to the top. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlatformRefreshBox(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    state: PullToRefreshState,
    indicator: @Composable BoxScope.() -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    if (getPlatform() == Platform.Desktop) {
        Box(modifier, content = content)
    } else {
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            modifier = modifier,
            state = state,
            indicator = indicator,
            content = content,
        )
    }
}
