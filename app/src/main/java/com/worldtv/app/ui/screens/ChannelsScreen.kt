package com.worldtv.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.worldtv.app.TvViewModel
import com.worldtv.app.data.Load
import com.worldtv.app.ui.Routes
import com.worldtv.app.ui.components.ChannelGrid
import com.worldtv.app.ui.components.LoadingView
import com.worldtv.app.ui.components.MessageView

/** Ek mulk ke tamam channels, categories ke saath. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChannelsScreen(vm: TvViewModel, nav: NavController, code: String) {
    LaunchedEffect(code) { vm.loadChannels(code) }

    val state by vm.channels.collectAsStateWithLifecycle()
    val countries by vm.countries.collectAsStateWithLifecycle()
    val favorites by vm.favorites.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf("All") }

    val country = (countries as? Load.Ok)?.data?.firstOrNull { it.code == code }
    val title = country?.let { "${it.flag} ${it.name}" } ?: code

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(title)
                        (state as? Load.Ok)?.let {
                            Text("${it.data.size} channels", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { nav.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { vm.loadChannels(code, force = true) }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh")
                    }
                }
            )
        }
    ) { padding ->
        when (val s = state) {
            is Load.Loading -> LoadingView(padding)
            is Load.Error -> MessageView(s.message, padding, actionLabel = "Retry") { vm.loadChannels(code, force = true) }
            is Load.Ok -> {
                val all = s.data
                if (all.isEmpty()) {
                    MessageView("No free channels found for this country", padding, "Try another country.")
                    return@Scaffold
                }
                val categories = remember(all) {
                    listOf("All") + all.groupingBy { it.category }.eachCount()
                        .entries.sortedByDescending { it.value }.map { it.key }
                }
                val filtered = remember(all, query, category) {
                    all.filter {
                        (category == "All" || it.category == category) &&
                            (query.isBlank() || it.name.contains(query.trim(), ignoreCase = true))
                    }
                }
                Column(
                    Modifier
                        .fillMaxSize()
                        .padding(top = padding.calculateTopPadding())
                ) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text("Search channels") },
                        leadingIcon = { Icon(Icons.Default.Search, null) },
                        trailingIcon = {
                            if (query.isNotEmpty()) IconButton(onClick = { query = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear")
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(28.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(categories, key = { it }) { cat ->
                            FilterChip(
                                selected = category == cat,
                                onClick = { category = cat },
                                label = { Text(cat) }
                            )
                        }
                    }
                    if (filtered.isEmpty()) {
                        MessageView("No channels found", PaddingValues(0.dp))
                    } else {
                        ChannelGrid(
                            channels = filtered,
                            favorites = favorites,
                            contentPadding = PaddingValues(
                                start = 16.dp, end = 16.dp, top = 10.dp,
                                bottom = padding.calculateBottomPadding() + 16.dp
                            ),
                            onPlay = { index ->
                                vm.play(filtered, index)
                                nav.navigate(Routes.PLAYER)
                            },
                            onToggleFavorite = vm::toggleFavorite
                        )
                    }
                }
            }
        }
    }
}
