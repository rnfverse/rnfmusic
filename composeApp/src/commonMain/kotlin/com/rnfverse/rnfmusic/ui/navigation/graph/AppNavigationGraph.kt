package com.rnfverse.rnfmusic.ui.navigation.graph

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.rnfverse.rnfmusic.Platform
import com.rnfverse.rnfmusic.getPlatform
import com.rnfverse.rnfmusic.ui.navigation.destination.home.AnalyticsDestination
import com.rnfverse.rnfmusic.ui.navigation.destination.home.HomeDestination
import com.rnfverse.rnfmusic.ui.navigation.destination.home.WrappedDestination
import com.rnfverse.rnfmusic.ui.theme.ForceDarkContent
import com.rnfverse.rnfmusic.ui.navigation.destination.library.LibraryDestination
import com.rnfverse.rnfmusic.ui.navigation.destination.library.MixForYouDestination
import com.rnfverse.rnfmusic.ui.navigation.destination.library.LocalSongsDestination
import com.rnfverse.rnfmusic.ui.navigation.destination.library.RnfMixDestination
import com.rnfverse.rnfmusic.ui.screen.library.LocalSongsScreen
import com.rnfverse.rnfmusic.ui.screen.library.RnfMixScreen
import com.rnfverse.rnfmusic.ui.navigation.destination.player.FullscreenDestination
import com.rnfverse.rnfmusic.ui.navigation.destination.search.SearchDestination
import com.rnfverse.rnfmusic.ui.screen.home.HomeScreen
import com.rnfverse.rnfmusic.ui.screen.home.analytics.AnalyticsScreen
import com.rnfverse.rnfmusic.ui.screen.home.wrapped.WrappedScreen
import com.rnfverse.rnfmusic.ui.screen.library.LibraryScreen
import com.rnfverse.rnfmusic.ui.screen.library.MixForYouScreen
import com.rnfverse.rnfmusic.ui.screen.other.SearchScreen
import com.rnfverse.rnfmusic.ui.screen.player.FullscreenPlayer

internal inline fun <reified T : Any> NavGraphBuilder.screen(
    crossinline content: @Composable (NavBackStackEntry) -> Unit,
) {
    composable<T> { entry ->
        if (getPlatform() == Platform.Android) {
            // Predictive back scales the destination. Its background must move with it.
            Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                content(entry)
            }
        } else {
            content(entry)
        }
    }
}

@Composable
@ExperimentalMaterial3Api
@ExperimentalFoundationApi
fun AppNavigationGraph(
    innerPadding: PaddingValues,
    navController: NavHostController,
    startDestination: Any = HomeDestination,
    hideNavBar: () -> Unit = { },
    showNavBar: (shouldShowNowPlayingSheet: Boolean) -> Unit = { },
    showNowPlayingSheet: () -> Unit = {},
    onScrolling: (onTop: Boolean) -> Unit = {},
) {
    NavHost(
        navController,
        startDestination = startDestination,
        enterTransition = {
            fadeIn(animationSpec = tween(220)) +
                slideInHorizontally(animationSpec = tween(220)) { it / 6 }
        },
        exitTransition = {
            fadeOut(animationSpec = tween(180)) +
                slideOutHorizontally(animationSpec = tween(180)) { -it / 10 }
        },
        popEnterTransition = {
            fadeIn(animationSpec = tween(180)) +
                slideInHorizontally(animationSpec = tween(180)) { -it / 10 }
        },
        popExitTransition = {
            fadeOut(animationSpec = tween(220)) +
                slideOutHorizontally(animationSpec = tween(220)) { it / 6 }
        },
    ) {
        // Bottom bar destinations
        screen<HomeDestination> {
            HomeScreen(
                onScrolling = onScrolling,
                navController = navController,
            )
        }
        screen<SearchDestination> {
            SearchScreen(
                navController = navController,
            )
        }
        screen<LibraryDestination> {
            LibraryScreen(
                innerPadding = innerPadding,
                navController = navController,
                onScrolling = onScrolling,
            )
        }
        composable<LocalSongsDestination> {
            LocalSongsScreen(
                innerPadding = innerPadding,
                navController = navController,
            )
        }
        composable<RnfMixDestination> {
            RnfMixScreen(
                innerPadding = innerPadding,
                navController = navController,
                onScrolling = onScrolling,
            )
        }
        // Only reachable as a tab while signed in to YouTube
        screen<MixForYouDestination> {
            MixForYouScreen(
                innerPadding = innerPadding,
                navController = navController,
                onScrolling = onScrolling,
            )
        }
        // Only reachable as a tab while local tracking is enabled.
        // ForceDarkContent for the same reason as album/playlist/artist: the page background comes
        // from the artwork via toImmersiveBackground(), which always lands dark, so the light
        // theme's dark-on-light text and icons would be unreadable on it.
        screen<AnalyticsDestination> {
            ForceDarkContent {
                AnalyticsScreen(
                    navController = navController,
                    innerPadding = innerPadding,
                )
            }
        }
        // Reached only from the Analytics screen's entry banner, so it inherits that screen's
        // gate on local tracking. ForceDarkContent for a different reason than Analytics: the reel
        // is drawn on its own near-black ground whatever the user's theme is, because it is an
        // event and because every card is also a share image that has to survive leaving the app.
        screen<WrappedDestination> {
            ForceDarkContent {
                WrappedScreen(
                    navController = navController,
                    hideNavBar = hideNavBar,
                    // Deliberately not the fullscreen player's `showNavBar(true)` + open sheet:
                    // leaving the reel goes back to Analytics, and raising the Now Playing sheet
                    // over it would be a screen the user never asked for.
                    showNavBar = { showNavBar(false) },
                )
            }
        }
        screen<FullscreenDestination> {
            ForceDarkContent {
                FullscreenPlayer(
                    navController,
                    hideNavBar = hideNavBar,
                    showNavBar = {
                        showNavBar.invoke(true)
                        showNowPlayingSheet.invoke()
                    },
                )
            }
        }
        // Home screen graph
        homeScreenGraph(
            innerPadding = innerPadding,
            navController = navController,
        )
        // Library screen graph
        libraryScreenGraph(
            innerPadding = innerPadding,
            navController = navController,
        )
        // List screen graph
        listScreenGraph(
            innerPadding = innerPadding,
            navController = navController,
        )
        // Login screen graph
        loginScreenGraph(
            innerPadding = innerPadding,
            navController = navController,
            hideBottomBar = hideNavBar,
            showBottomBar = {
                showNavBar(false)
            },
        )
    }
}
