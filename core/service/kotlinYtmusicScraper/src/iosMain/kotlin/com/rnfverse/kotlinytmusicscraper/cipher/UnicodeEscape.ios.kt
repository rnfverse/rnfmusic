package com.rnfverse.kotlinytmusicscraper.cipher

internal actual fun unicodeEscape(code: Int): String = "\\u" + code.toString(16).padStart(4, '0')
