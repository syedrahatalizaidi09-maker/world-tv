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
import com.worldtv.app.data.Health
import com.worldtv.app.data.Load
import com.worldtv.app.data.Source
import com.worldtv.app.data.TvRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

class TvViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = TvRepository()
    private val favStore = FavoritesStore(app)

    private val _countries = MutableStateFlow<Load<List<Country>>>(Load.Loading)
    val countries: StateFlow<Load<List<Country>>> = _countries.asStateFlow()

    private val _channels = MutableStateFlow<Load<List<Channel>>>(Load.Loading)
    val channels: StateFlow<Load<List<Channel>>> = _channels.asStateFlow()

    private val _favorites = MutableStateFlow(favStore.load())
    val favorites: StateFlow<List<Channel>> = _favorites.asStateFlow()

    /** Har channel ka haal: checking / live / offline. */
    private val _health = MutableStateFlow<Map<String, Health>>(emptyMap())
    val health: StateFlow<Map<String, Health>> = _health.asStateFlow()
    private val checkLimit = Semaphore(6)

    private val channelCache = mutableMapOf<String, List<Channel>>()
    private var channelJob: Job? = null
    private var loadedKey: String? = null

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

    fun loadChannels(source: Source, force: Boolean = false) {
        val key = source.key
        if (!force && loadedKey == key && _channels.value is Load.Ok) return
        loadedKey = key
        channelCache[key]?.takeIf { !force }?.let {
            _channels.value = Load.Ok(it)
            return
        }
        channelJob?.cancel()
        _channels.value = Load.Loading
        if (force) _health.value = emptyMap()
        channelJob = viewModelScope.launch {
            _channels.value = try {
                val list = repo.fetchChannels(source)
                channelCache[key] = list
                Load.Ok(list)
            } catch (e: Exception) {
                Load.Error("Couldn't load channels. Check your internet connection and try again.")
            }
        }
    }

    /** Card screen par aaye to us channel ko check karo (ek dafa). */
    fun checkChannel(channel: Channel) {
        if (_health.value.containsKey(channel.url)) return
        _health.update { it + (channel.url to Health.CHECKING) }
        viewModelScope.launch {
            val alive = checkLimit.withPermit { repo.isStreamAlive(channel) }
            _health.update { it + (channel.url to if (alive) Health.ONLINE else Health.OFFLINE) }
        }
    }

    fun markHealth(channel: Channel, health: Health) {
        _health.update { it + (channel.url to health) }
    }

    fun play(list: List<Channel>, index: Int) {
        playQueue = list
        playIndex = index.coerceIn(0, (list.size - 1).coerceAtLeast(0))
    }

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
