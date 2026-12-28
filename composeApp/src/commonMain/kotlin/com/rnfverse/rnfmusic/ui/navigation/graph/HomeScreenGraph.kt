package com.rnfverse.rnfmusic.ui.navigation.graph

import com.rnfverse.rnfmusic.ui.navigation.destination.home.RecentlySongsDestination
import com.rnfverse.rnfmusic.ui.screen.home.RecentlySongsScreen
import androidx.compose.foundation.layout.PaddingValues
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.toRoute
import com.rnfverse.rnfmusic.ui.navigation.destination.home.AppLogDestination
import com.rnfverse.rnfmusic.ui.navigation.destination.home.CreditDestination
import com.rnfverse.rnfmusic.ui.navigation.destination.home.ListenTogetherDestination
import com.rnfverse.rnfmusic.ui.navigation.destination.home.ListenTogetherSettingsDestination
import com.rnfverse.rnfmusic.ui.navigation.destination.home.MoodDestination
import com.rnfverse.rnfmusic.ui.navigation.destination.home.NotificationDestination
import com.rnfverse.rnfmusic.ui.navigation.destination.home.ProfileDestination
import com.rnfverse.rnfmusic.ui.navigation.destination.home.RadioBuilderDestination
import com.rnfverse.rnfmusic.ui.navigation.destination.home.SettingsDestination
import com.rnfverse.rnfmusic.ui.screen.home.ListenTogetherScreen
import com.rnfverse.rnfmusic.ui.screen.home.ListenTogetherSettingsScreen
import com.rnfverse.rnfmusic.ui.screen.home.MoodScreen
import com.rnfverse.rnfmusic.ui.screen.home.NotificationScreen
import com.rnfverse.rnfmusic.ui.screen.home.ProfileScreen
import com.rnfverse.rnfmusic.ui.screen.home.SettingScreen
import com.rnfverse.rnfmusic.ui.screen.other.AppLogScreen
import com.rnfverse.rnfmusic.ui.screen.other.CreditScreen
import com.rnfverse.rnfmusic.ui.screen.other.RadioBuilderScreen
import com.rnfverse.rnfmusic.ui.navigation.destination.home.MediaQualityDestination
import com.rnfverse.rnfmusic.ui.screen.home.MediaQualityScreen

fun NavGraphBuilder.homeScreenGraph(
    innerPadding: PaddingValues,
    navController: NavController,
) {
    screen<CreditDestination> {
        CreditScreen(
            paddingValues = innerPadding,
            navController = navController,
        )
    }
    screen<MediaQualityDestination> {
        MediaQualityScreen(
            innerPadding = innerPadding,
            navController = navController,
        )
    }
    screen<AppLogDestination> {
        AppLogScreen(
            paddingValues = innerPadding,
            navController = navController,
        )
    }
    screen<MoodDestination> { entry ->
        val params = entry.toRoute<MoodDestination>().params
        MoodScreen(
            navController = navController,
            params = params,
        )
    }
    screen<ListenTogetherDestination> {
        ListenTogetherScreen(
            navController = navController,
            innerPadding = innerPadding,
        )
    }
    screen<RadioBuilderDestination> {
        RadioBuilderScreen(
            navController = navController,
            innerPadding = innerPadding,
        )
    }
    screen<ListenTogetherSettingsDestination> {
        ListenTogetherSettingsScreen(
            navController = navController,
            innerPadding = innerPadding,
        )
    }
    screen<NotificationDestination> {
        NotificationScreen(
            navController = navController,
        )
    }
    screen<RecentlySongsDestination> {
        RecentlySongsScreen(innerPadding = innerPadding, navController = navController)
    }
    screen<ProfileDestination> {
        ProfileScreen(
            navController = navController,
        )
    }
    screen<SettingsDestination> {
        SettingScreen(
            navController = navController,
            innerPadding = innerPadding,
        )
    }
}
