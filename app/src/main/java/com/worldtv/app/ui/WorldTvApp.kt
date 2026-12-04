package com.worldtv.app.ui

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.worldtv.app.TvViewModel
import com.worldtv.app.data.Source
import com.worldtv.app.ui.screens.ChannelsScreen
import com.worldtv.app.ui.screens.HomeScreen
import com.worldtv.app.ui.screens.PlayerScreen

object Routes {
    const val HOME = "home"
    const val CHANNELS = "channels/{type}/{id}"
    const val PLAYER = "player"
    fun country(code: String) = "channels/country/$code"
    fun category(id: String) = "channels/category/$id"
}

@Composable
fun WorldTvApp(vm: TvViewModel) {
    val nav = rememberNavController()
    NavHost(navController = nav, startDestination = Routes.HOME) {
        composable(Routes.HOME) { HomeScreen(vm, nav) }
        composable(Routes.CHANNELS) { entry ->
            val type = entry.arguments?.getString("type").orEmpty()
            val id = entry.arguments?.getString("id").orEmpty()
            ChannelsScreen(vm, nav, Source.fromRoute(type, id))
        }
        composable(Routes.PLAYER) { PlayerScreen(vm, nav) }
    }
}
