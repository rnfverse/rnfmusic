package com.rnfverse.rnfmusic.viewModel

internal actual fun Throwable.browserLoginSite(): String {
    val site = stackTrace.firstOrNull { it.className.startsWith("com.rnfverse.data.browserlogin.") }
    return site?.let { "${it.className}.${it.methodName}:${it.lineNumber}" } ?: "unknown"
}
