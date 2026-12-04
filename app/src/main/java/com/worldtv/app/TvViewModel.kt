package com.worldtv.app

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.worldtv.app.data.Channel
import com.worldtv.app.data.Country
import com.worldtv.app.data.FavoritesStore
import com.worldtv.app.data.Load
import com.worldtv.app.data.TvRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class TvViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = TvRepository()
    private val favStore = FavoritesStore(app)

    private val _countries = MutableStateFlow<Load<List<Country>>>(Load.Loading)
    val countries: StateFlow<Load<List<Country>>> = _countries.asStateFlow()

    private val _channels = MutableStateFlow<Load<List<Channel>>>(Load.Loading)
    val channels: StateFlow<Load<List<Channel>>> = _channels.asStateFlow()

    private val _favorites = MutableStateFlow(favStore.load())
    val favorites: StateFlow<List<Channel>> = _favorites.asStateFlow()

    private val channelCache = mutableMapOf<String, List<Channel>>()
    private var channelJob: Job? = null
    private var loadedCode: String? = null

    /** Player ki channel list aur mojooda channel. */
    var playQueue by mutableStateOf<List<Channel>>(emptyList())
        private set
    var playIndex by mutableIntStateOf(0)

    init {
        loadCountries()
    }

    fun loadCountries() {
        _countries.value = Load.Loading
        viewModelScope.launch {
            _countries.value = try {
                Load.Ok(repo.fetchCountries())
            } catch (e: Exception) {
                Load.Error("Couldn't load countries. Check your internet connection and try again.")
            }
        }
    }

    fun loadChannels(code: String, force: Boolean = false) {
        if (!force && loadedCode == code && _channels.value is Load.Ok) return
        loadedCode = code
        channelCache[code]?.takeIf { !force }?.let {
            _channels.value = Load.Ok(it)
            return
        }
        channelJob?.cancel()
        _channels.value = Load.Loading
        channelJob = viewModelScope.launch {
            _channels.value = try {
                val list = repo.fetchChannels(code)
                channelCache[code] = list
                Load.Ok(list)
            } catch (e: Exception) {
                Load.Error("Couldn't load channels. Check your internet connection and try again.")
            }
        }
    }

    fun play(list: List<Channel>, index: Int) {
        playQueue = list
        playIndex = index.coerceIn(0, (list.size - 1).coerceAtLeast(0))
    }

    fun isFavorite(channel: Channel): Boolean = _favorites.value.any { it.url == channel.url }

    fun toggleFavorite(channel: Channel) {
        val current = _favorites.value
        val updated = if (current.any { it.url == channel.url }) current.filterNot { it.url == channel.url }
        else current + channel
        _favorites.value = updated
        favStore.save(updated)
    }

    companion object {
        /** Yeh mulk list mein sab se upar dikhenge. */
        val POPULAR = listOf("PK", "IN", "AE", "SA", "UK", "US", "TR", "QA", "BD", "AF")
    }
}
