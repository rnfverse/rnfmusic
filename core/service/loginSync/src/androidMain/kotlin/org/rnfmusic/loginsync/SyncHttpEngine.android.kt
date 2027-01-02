package org.rnfmusic.loginsync

import com.rnfverse.ktorext.getEngine
import io.ktor.client.engine.HttpClientEngineConfig
import io.ktor.client.engine.HttpClientEngineFactory

internal actual fun syncHttpEngine(): HttpClientEngineFactory<HttpClientEngineConfig> = getEngine()
