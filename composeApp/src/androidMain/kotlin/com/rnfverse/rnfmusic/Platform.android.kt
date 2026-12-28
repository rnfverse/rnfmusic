package com.rnfverse.rnfmusic

actual fun getPlatform(): Platform = Platform.Android

internal actual fun desktopOsName(): String = System.getProperty("os.name") ?: "jvm"
