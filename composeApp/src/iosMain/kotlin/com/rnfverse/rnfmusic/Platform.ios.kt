package com.rnfverse.rnfmusic

actual fun getPlatform(): Platform = Platform.iOS

internal actual fun desktopOsName(): String = "jvm"
