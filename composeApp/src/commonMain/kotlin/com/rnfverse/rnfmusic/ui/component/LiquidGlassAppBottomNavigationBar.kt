package com.rnfverse.rnfmusic.ui.component

import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.navigation.NavController
import com.rnfverse.rnfmusic.expect.ui.PlatformBackdrop
import com.rnfverse.rnfmusic.ui.icon.AutoGraph
import com.rnfverse.rnfmusic.ui.icon.Home
import com.rnfverse.rnfmusic.ui.icon.LibraryMusic
import com.rnfverse.rnfmusic.ui.icon.Search
import com.rnfverse.rnfmusic.ui.icon.Sensors
import com.rnfverse.rnfmusic.ui.icon.Shuffle
import com.rnfverse.rnfmusic.ui.icon.SimpIcons
import com.rnfverse.rnfmusic.ui.navigation.destination.home.AnalyticsDestination
import com.rnfverse.rnfmusic.ui.navigation.destination.home.HomeDestination
import com.rnfverse.rnfmusic.ui.navigation.destination.library.LibraryDestination
import com.rnfverse.rnfmusic.ui.navigation.destination.library.MixForYouDestination
import com.rnfverse.rnfmusic.ui.navigation.destination.library.RnfMixDestination
import com.rnfverse.rnfmusic.ui.navigation.destination.search.SearchDestination
import com.rnfverse.rnfmusic.viewModel.SharedViewModel
import org.jetbrains.compose.resources.StringResource
import rnfmusic.composeapp.generated.resources.Res
import rnfmusic.composeapp.generated.resources.analytics
import rnfmusic.composeapp.generated.resources.home
import rnfmusic.composeapp.generated.resources.library
import rnfmusic.composeapp.generated.resources.mix
import rnfmusic.composeapp.generated.resources.rnfmix_title
import rnfmusic.composeapp.generated.resources.search
import kotlin.reflect.KClass

@Composable
expect fun LiquidGlassAppBottomNavigationBar(
    startDestination: Any = HomeDestination,
    navController: NavController,
    backdrop: PlatformBackdrop,
    viewModel: SharedViewModel,
    isScrolledToTop: Boolean = false,
    showAnalyticsTab: Boolean = false,
    showMixForYouTab: Boolean = false,
    onOpenNowPlaying: () -> Unit = {},
    // False draws the same folding bar in the flat material (liquid glass turned off).
    liquidGlass: Boolean = true,
    reloadDestinationIfNeeded: (KClass<*>) -> Unit = { _ -> },
)

sealed class BottomNavScreen(
    val ordinal: Int,
    val destination: Any,
    val title: StringResource,
    val icon: @Composable () -> Unit,
) {
    data object Home : BottomNavScreen(
        ordinal = 0,
        destination = HomeDestination,
        title = Res.string.home,
        icon = {
            Icon(
                SimpIcons.Home,
                contentDescription = null,
            )
        },
    )

    data object Search : BottomNavScreen(
        ordinal = 1,
        destination = SearchDestination,
        title = Res.string.search,
        icon = {
            Icon(
                SimpIcons.Search,
                contentDescription = null,
            )
        },
    )

    data object Library : BottomNavScreen(
        ordinal = 2,
        destination = LibraryDestination,
        title = Res.string.library,
        icon = {
            Icon(
                imageVector = SimpIcons.LibraryMusic,
                contentDescription = null,
            )
        },
    )

    // Only shown when local tracking is enabled.
    data object Analytics : BottomNavScreen(
        ordinal = 3,
        destination = AnalyticsDestination,
        title = Res.string.analytics,
        icon = {
            Icon(
                imageVector = SimpIcons.AutoGraph,
                contentDescription = null,
            )
        },
    )

    // Only shown while signed in to YouTube — an anonymous session gets no mixes.
    // Labelled "Mix", not "Mix for you": the full title is the widest label in the bar and forces
    // every tab to be that wide. The screen itself still uses the full title.
    data object MixForYou : BottomNavScreen(
        ordinal = 4,
        destination = MixForYouDestination,
        title = Res.string.mix,
        icon = {
            Icon(
                imageVector = SimpIcons.Sensors,
                contentDescription = null,
            )
        },
    )

    // Your artists as one continuous mix.
    data object RnfMix : BottomNavScreen(
        ordinal = 5,
        destination = RnfMixDestination,
        title = Res.string.rnfmix_title,
        icon = {
            Icon(
                imageVector = SimpIcons.Shuffle,
                contentDescription = null,
            )
        },
    )
}