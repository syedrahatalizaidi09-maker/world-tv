package com.worldtv.app.ui

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.worldtv.app.TvViewModel
import com.worldtv.app.ui.screens.ChannelsScreen
import com.worldtv.app.ui.screens.FavoritesScreen
import com.worldtv.app.ui.screens.HomeScreen
import com.worldtv.app.ui.screens.PlayerScreen

object Routes {
    const val HOME = "home"
    const val CHANNELS = "channels/{code}"
    const val FAVORITES = "favorites"
    const val PLAYER = "player"
    fun channels(code: String) = "channels/$code"
}

@Composable
fun WorldTvApp(vm: TvViewModel) {
    val nav = rememberNavController()
    NavHost(navController = nav, startDestination = Routes.HOME) {
        composable(Routes.HOME) { HomeScreen(vm, nav) }
        composable(Routes.CHANNELS) { entry ->
            ChannelsScreen(vm, nav, entry.arguments?.getString("code").orEmpty())
        }
        composable(Routes.FAVORITES) { FavoritesScreen(vm, nav) }
        composable(Routes.PLAYER) { PlayerScreen(vm, nav) }
    }
}
