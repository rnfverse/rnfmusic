package com.rnfverse.kotlinytmusicscraper.cipher

internal actual fun unicodeEscape(code: Int): String = "\\u%04x".format(code)
