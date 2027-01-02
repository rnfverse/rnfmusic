package com.rnfverse.data.extension

internal actual val Throwable.errorText: String?
    get() = localizedMessage
