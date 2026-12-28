package com.rnfverse.ktorext

import com.rnfverse.ktorext.network.AppEngine
import com.rnfverse.ktorext.network.applyAppNetwork
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.HttpClientEngineConfig
import io.ktor.client.engine.HttpClientEngineFactory
import io.ktor.client.engine.okhttp.OkHttp

/** OkHttp with the app's network settings (Secure DNS, proxy, "Downloaded music only"). */
actual fun getEngine(): HttpClientEngineFactory<HttpClientEngineConfig> = AppOkHttp

private object AppOkHttp : HttpClientEngineFactory<HttpClientEngineConfig> {
    override fun create(block: HttpClientEngineConfig.() -> Unit): HttpClientEngine =
        AppEngine(
            OkHttp.create {
                block()
                config { applyAppNetwork() }
            },
        )
}
