package com.rnfverse.rnfmusic

import com.eygraber.uri.Uri
import com.rnfverse.domain.data.model.intent.GenericIntent
import com.rnfverse.rnfmusic.viewModel.SharedViewModel
import org.koin.mp.KoinPlatform.getKoin

fun handleIosUrl(url: String) {
    getKoin().get<SharedViewModel>().setIntent(GenericIntent(data = Uri.parse(url)))
}
