package com.worldtv.app.ui.screens

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.worldtv.app.TvViewModel
import com.worldtv.app.ui.Routes
import com.worldtv.app.ui.components.ChannelGrid
import com.worldtv.app.ui.components.MessageView

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FavoritesScreen(vm: TvViewModel, nav: NavController) {
    val favorites by vm.favorites.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Favourites") },
                navigationIcon = {
                    IconButton(onClick = { nav.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        if (favorites.isEmpty()) {
            MessageView(
                "No favourite channels yet", padding,
                "Tap ♡ on any channel to add it here."
            )
        } else {
            ChannelGrid(
                channels = favorites,
                favorites = favorites,
                contentPadding = PaddingValues(
                    start = 16.dp, end = 16.dp,
                    top = padding.calculateTopPadding() + 8.dp,
                    bottom = padding.calculateBottomPadding() + 16.dp
                ),
                onPlay = { index ->
                    vm.play(favorites, index)
                    nav.navigate(Routes.PLAYER)
                },
                onToggleFavorite = vm::toggleFavorite
            )
        }
    }
}
