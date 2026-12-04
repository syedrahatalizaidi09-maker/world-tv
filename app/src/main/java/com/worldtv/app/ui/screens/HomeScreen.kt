package com.worldtv.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.worldtv.app.TvViewModel
import com.worldtv.app.data.Country
import com.worldtv.app.data.Load
import com.worldtv.app.ui.Routes
import com.worldtv.app.ui.components.CategoryCard
import com.worldtv.app.ui.components.ChannelGrid
import com.worldtv.app.ui.components.CountryCard
import com.worldtv.app.ui.components.LoadingView
import com.worldtv.app.ui.components.MessageView
import com.worldtv.app.ui.components.TV_CATEGORIES

private val tabs = listOf("Countries", "Categories", "Favourites")

/** Pehli screen: Countries / Categories / Favourites tabs. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(vm: TvViewModel, nav: NavController) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    BackHandler(enabled = tab != 0) { tab = 0 }

    Scaffold(
        topBar = {
            TopAppBar(title = {
                Text(if (tab == 0) "World TV" else tabs[tab], fontWeight = FontWeight.Bold)
            })
        },
        bottomBar = {
            NavigationBar {
                val icons = listOf(Icons.Outlined.Public, Icons.Outlined.Category, Icons.Outlined.FavoriteBorder)
                tabs.forEachIndexed { i, title ->
                    NavigationBarItem(
                        selected = tab == i,
                        onClick = { tab = i },
                        icon = { Icon(icons[i], contentDescription = title) },
                        label = { Text(title) }
                    )
                }
            }
        }
    ) { padding ->
        when (tab) {
            0 -> CountriesTab(vm, nav, padding)
            1 -> CategoriesTab(nav, padding)
            else -> FavoritesTab(vm, nav, padding)
        }
    }
}

@Composable
private fun CountriesTab(vm: TvViewModel, nav: NavController, padding: PaddingValues) {
    val state by vm.countries.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }

    when (val s = state) {
        is Load.Loading -> LoadingView(padding)
        is Load.Error -> MessageView(s.message, padding, actionLabel = "Retry", onAction = vm::loadCountries)
        is Load.Ok -> {
            val all = s.data
            val filtered = remember(all, query) {
                val q = query.trim()
                if (q.isEmpty()) all
                else all.filter { it.name.contains(q, ignoreCase = true) || it.code.equals(q, ignoreCase = true) }
            }
            val popular = remember(all) {
                TvViewModel.POPULAR.mapNotNull { code -> all.firstOrNull { it.code == code } }
            }
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(top = padding.calculateTopPadding())
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search countries (Pakistan, India...)") },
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
                CountryGrid(
                    popular = if (query.isBlank()) popular else emptyList(),
                    countries = filtered,
                    bottomPadding = padding.calculateBottomPadding(),
                    onOpen = { nav.navigate(Routes.country(it.code)) }
                )
            }
        }
    }
}

@Composable
private fun CountryGrid(
    popular: List<Country>,
    countries: List<Country>,
    bottomPadding: Dp,
    onOpen: (Country) -> Unit
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 108.dp),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottomPadding + 16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (popular.isNotEmpty()) {
            item(key = "h_popular", span = { GridItemSpan(maxLineSpan) }) { SectionTitle("Popular") }
            items(popular, key = { "p_" + it.code }) { c -> CountryCard(c) { onOpen(c) } }
            item(key = "h_all", span = { GridItemSpan(maxLineSpan) }) { SectionTitle("All countries") }
        }
        items(countries, key = { "c_" + it.code }) { c -> CountryCard(c) { onOpen(c) } }
    }
}

@Composable
private fun CategoriesTab(nav: NavController, padding: PaddingValues) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 108.dp),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp, end = 16.dp,
            top = padding.calculateTopPadding() + 8.dp,
            bottom = padding.calculateBottomPadding() + 16.dp
        ),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "h_cat", span = { GridItemSpan(maxLineSpan) }) {
            Text(
                "Channels from all over the world",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        items(TV_CATEGORIES, key = { it.id }) { cat ->
            CategoryCard(cat) { nav.navigate(Routes.category(cat.id)) }
        }
    }
}

@Composable
private fun FavoritesTab(vm: TvViewModel, nav: NavController, padding: PaddingValues) {
    val favorites by vm.favorites.collectAsStateWithLifecycle()
    val health by vm.health.collectAsStateWithLifecycle()
    if (favorites.isEmpty()) {
        MessageView("No favourite channels yet", padding, "Tap ♡ on any channel to add it here.")
        return
    }
    ChannelGrid(
        channels = favorites,
        favorites = favorites,
        health = health,
        contentPadding = PaddingValues(
            start = 16.dp, end = 16.dp,
            top = padding.calculateTopPadding() + 8.dp,
            bottom = padding.calculateBottomPadding() + 16.dp
        ),
        showCountry = true,
        onVisible = vm::checkChannel,
        onPlay = { index ->
            vm.play(favorites, index)
            nav.navigate(Routes.PLAYER)
        },
        onToggleFavorite = vm::toggleFavorite
    )
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)
    )
}
