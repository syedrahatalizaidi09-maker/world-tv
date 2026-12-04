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
import androidx.compose.material.icons.filled.CheckCircle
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
import com.worldtv.app.data.Channel
import com.worldtv.app.data.Health
import com.worldtv.app.data.Load
import com.worldtv.app.data.Source
import com.worldtv.app.data.flagOf
import com.worldtv.app.ui.Routes
import com.worldtv.app.ui.components.ChannelGrid
import com.worldtv.app.ui.components.LoadingView
import com.worldtv.app.ui.components.MessageView
import com.worldtv.app.ui.components.categoryName

private const val ALL = "All"

/**
 * Channels ki list:
 *  - mulk se khole to upar category ke buttons
 *  - category se khole to upar mulkon ke buttons (poori duniya)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChannelsScreen(vm: TvViewModel, nav: NavController, source: Source) {
    LaunchedEffect(source.key) { vm.loadChannels(source) }

    val state by vm.channels.collectAsStateWithLifecycle()
    val countries by vm.countries.collectAsStateWithLifecycle()
    val favorites by vm.favorites.collectAsStateWithLifecycle()
    val health by vm.health.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf(ALL) }
    var workingOnly by rememberSaveable { mutableStateOf(false) }

    val countryList = (countries as? Load.Ok)?.data.orEmpty()
    val byCategory = source is Source.ByCategory
    val title = when (source) {
        is Source.ByCountry -> countryList.firstOrNull { it.code == source.code }
            ?.let { "${it.flag} ${it.name}" } ?: source.code
        is Source.ByCategory -> categoryName(source.id)
    }

    /** Chip par kya likha ho. */
    fun facetLabel(value: String): String =
        if (!byCategory || value == ALL) value
        else "${flagOf(value)} ${countryList.firstOrNull { it.code == value }?.name ?: value}"

    fun facetOf(c: Channel): String = if (byCategory) c.countryCode.ifBlank { "INT" } else c.category

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(title)
                        (state as? Load.Ok)?.let {
                            Text(
                                if (byCategory) "${it.data.size} channels worldwide" else "${it.data.size} channels",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { nav.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { vm.loadChannels(source, force = true) }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh")
                    }
                }
            )
        }
    ) { padding ->
        when (val s = state) {
            is Load.Loading -> LoadingView(padding)
            is Load.Error -> MessageView(s.message, padding, actionLabel = "Retry") {
                vm.loadChannels(source, force = true)
            }
            is Load.Ok -> {
                val all = s.data
                if (all.isEmpty()) {
                    MessageView("No free channels found here", padding, "Try another country or category.")
                    return@Scaffold
                }
                val facets = remember(all, byCategory) {
                    listOf(ALL) + all.groupingBy { facetOf(it) }.eachCount()
                        .entries.sortedByDescending { it.value }.map { it.key }
                }
                val filtered = remember(all, query, filter, workingOnly, health) {
                    all.filter {
                        (filter == ALL || facetOf(it) == filter) &&
                            (query.isBlank() || it.name.contains(query.trim(), ignoreCase = true)) &&
                            (!workingOnly || health[it.url] != Health.OFFLINE)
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
                        item(key = "working") {
                            FilterChip(
                                selected = workingOnly,
                                onClick = { workingOnly = !workingOnly },
                                label = { Text("Working only") },
                                leadingIcon = {
                                    if (workingOnly) Icon(Icons.Default.CheckCircle, null)
                                }
                            )
                        }
                        items(facets, key = { "f_$it" }) { value ->
                            FilterChip(
                                selected = filter == value,
                                onClick = { filter = value },
                                label = { Text(facetLabel(value)) }
                            )
                        }
                    }
                    if (filtered.isEmpty()) {
                        MessageView("No channels found", PaddingValues(0.dp))
                    } else {
                        ChannelGrid(
                            channels = filtered,
                            favorites = favorites,
                            health = health,
                            contentPadding = PaddingValues(
                                start = 16.dp, end = 16.dp, top = 10.dp,
                                bottom = padding.calculateBottomPadding() + 16.dp
                            ),
                            showCountry = byCategory,
                            onVisible = vm::checkChannel,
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
