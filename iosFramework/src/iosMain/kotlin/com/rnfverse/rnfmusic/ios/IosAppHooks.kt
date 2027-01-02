package com.rnfverse.rnfmusic.ios

import com.rnfverse.rnfmusic.MetricsBridge
import com.rnfverse.rnfmusic.WebViewLinkBridge
import com.rnfverse.rnfmusic.cast.CastBridge

fun iosAppDidLaunch() = com.rnfverse.rnfmusic.iosAppDidLaunch()

fun iosAppDidBecomeActive() = com.rnfverse.rnfmusic.iosAppDidBecomeActive()

fun iosAppDidEnterBackground() = com.rnfverse.rnfmusic.iosAppDidEnterBackground()

fun iosHandleBackgroundSessionEvents(
    identifier: String,
    completion: () -> Unit,
) = com.rnfverse.rnfmusic.iosHandleBackgroundSessionEvents(identifier, completion)

fun iosSetCastBridge(bridge: CastBridge) = com.rnfverse.rnfmusic.iosSetCastBridge(bridge)

fun iosSetMetricsBridge(bridge: MetricsBridge) = com.rnfverse.rnfmusic.iosSetMetricsBridge(bridge)

fun iosSetWebViewLinkBridge(bridge: WebViewLinkBridge) = com.rnfverse.rnfmusic.iosSetWebViewLinkBridge(bridge)

/** What Swift's GoogleCast listeners report (CastBridge.swift); composeApp's own object is not exported. */
object CastEvents {
    fun devicesChanged(
        ids: List<String>,
        names: List<String>,
        connectedId: String?,
    ) = com.rnfverse.rnfmusic.cast.CastEvents.devicesChanged(ids, names, connectedId)

    fun sessionChanged(deviceName: String?) = com.rnfverse.rnfmusic.cast.CastEvents.sessionChanged(deviceName)

    fun statusChanged(
        playing: Boolean,
        buffering: Boolean,
        positionMs: Long,
        durationMs: Long,
        finished: Boolean,
    ) = com.rnfverse.rnfmusic.cast.CastEvents.statusChanged(playing, buffering, positionMs, durationMs, finished)
}
