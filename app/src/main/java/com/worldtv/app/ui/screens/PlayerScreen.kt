package com.worldtv.app.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.view.View
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.PlayerView
import androidx.navigation.NavController
import com.worldtv.app.TvViewModel
import com.worldtv.app.data.Health
import com.worldtv.app.data.TvRepository
import android.net.Uri
import androidx.compose.runtime.rememberUpdatedState

private const val DEFAULT_UA = TvRepository.BROWSER_UA
private const val VLC_UA = "VLC/3.0.20 LibVLC/3.0.20"

/** Channel na chale to 3 mukhtalif tareeqon se koshish. */
private const val MAX_ATTEMPT = 2

private fun Context.findActivity(): Activity? {
    var c: Context? = this
    while (c is ContextWrapper) {
        if (c is Activity) return c
        c = c.baseContext
    }
    return null
}

/** Full-screen live TV player. */
@OptIn(UnstableApi::class)
@Composable
fun PlayerScreen(vm: TvViewModel, nav: NavController) {
    val queue = vm.playQueue
    if (queue.isEmpty()) {
        LaunchedEffect(Unit) { nav.popBackStack() }
        return
    }

    val context = LocalContext.current
    val favorites by vm.favorites.collectAsStateWithLifecycle()
    var index by remember { mutableIntStateOf(vm.playIndex.coerceIn(0, queue.lastIndex)) }
    val channel = queue[index.coerceIn(0, queue.lastIndex)]
    val isFav = favorites.any { it.url == channel.url }

    val attemptState = remember(channel.url) { mutableIntStateOf(0) }
    val attempt by attemptState
    val latestChannel by rememberUpdatedState(channel)
    val latestAttempt by rememberUpdatedState(attemptState)

    var error by remember { mutableStateOf<String?>(null) }
    var buffering by remember { mutableStateOf(true) }
    var overlayVisible by remember { mutableStateOf(true) }

    val player = remember { ExoPlayer.Builder(context).build() }

    // Landscape + full screen
    DisposableEffect(Unit) {
        val activity = context.findActivity()
        val previous = activity?.requestedOrientation ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        val controller = activity?.window?.let { WindowCompat.getInsetsController(it, it.decorView) }
        controller?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller?.hide(WindowInsetsCompat.Type.systemBars())
        onDispose {
            controller?.show(WindowInsetsCompat.Type.systemBars())
            activity?.requestedOrientation = previous
        }
    }

    // Player events + release
    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onPlayerError(e: PlaybackException) {
                // Live stream peeche reh gaya: seedha live par wapas
                if (e.errorCode == PlaybackException.ERROR_CODE_BEHIND_LIVE_WINDOW) {
                    player.seekToDefaultPosition()
                    player.prepare()
                    return
                }
                val tries = latestAttempt
                if (tries.intValue < MAX_ATTEMPT) {
                    tries.intValue += 1          // dusre tareeqe se dobara koshish
                    return
                }
                buffering = false
                vm.markHealth(latestChannel, Health.OFFLINE)
                error = "This channel is not available right now.\n" +
                    "It may be offline or blocked in your region.\n(${e.errorCodeName})"
            }

            override fun onPlaybackStateChanged(state: Int) {
                buffering = state == Player.STATE_BUFFERING
                if (state == Player.STATE_READY) {
                    error = null
                    vm.markHealth(latestChannel, Health.ONLINE)
                }
            }
        }
        player.addListener(listener)
        onDispose {
            player.removeListener(listener)
            player.release()
        }
    }

    // App background mein jaye to rok do, wapas aaye to live par chalao
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, player) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> player.pause()
                Lifecycle.Event.ON_START -> {
                    player.seekToDefaultPosition()
                    player.play()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Channel badalne par naya stream
    LaunchedEffect(channel.url, attempt) {
        error = null
        buffering = true
        vm.playIndex = index

        // Koshish 0: playlist wali settings
        // Koshish 1: VLC user-agent (kai servers sirf isay chalne dete hain)
        // Koshish 2: site ka Referer/Origin header
        val userAgent = when (attempt) {
            1 -> VLC_UA
            else -> channel.userAgent ?: DEFAULT_UA
        }
        val headers = mutableMapOf<String, String>()
        channel.referrer?.let { headers["Referer"] = it }
        if (attempt == 2 && channel.referrer == null) {
            val uri = Uri.parse(channel.url)
            val origin = "${uri.scheme}://${uri.host}"
            headers["Referer"] = "$origin/"
            headers["Origin"] = origin
        }
        val dataSource = DefaultHttpDataSource.Factory()
            .setUserAgent(userAgent)
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(12_000)
            .setReadTimeoutMs(12_000)
        if (headers.isNotEmpty()) dataSource.setDefaultRequestProperties(headers)

        val forceHls = attempt == 0 && channel.url.contains(".m3u8", ignoreCase = true)
        val item = MediaItem.Builder()
            .setUri(channel.url)
            .apply { if (forceHls) setMimeType(MimeTypes.APPLICATION_M3U8) }
            .build()
        player.setMediaSource(DefaultMediaSourceFactory(dataSource).createMediaSource(item))
        player.prepare()
        player.playWhenReady = true
    }

    fun next() { index = (index + 1) % queue.size }
    fun previous() { index = (index - 1 + queue.size) % queue.size }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    this.player = player
                    useController = true
                    keepScreenOn = true
                    setShowNextButton(false)
                    setShowPreviousButton(false)
                    setControllerVisibilityListener(
                        PlayerView.ControllerVisibilityListener { visibility ->
                            overlayVisible = visibility == View.VISIBLE
                        }
                    )
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        if (buffering && error == null) {
            CircularProgressIndicator(Modifier.align(Alignment.Center), color = Color.White)
        }

        // Upar wali patti: wapas, naam, favourite, pichla/agla channel
        if (overlayVisible || error != null) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .background(Color.Black.copy(alpha = 0.5f))
                    .safeDrawingPadding()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { nav.popBackStack() }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        channel.name, color = Color.White, fontWeight = FontWeight.SemiBold,
                        maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        if (attempt > 0 && error == null) "Trying another way… (${attempt + 1}/3)"
                        else "${channel.category} • ${index + 1}/${queue.size}",
                        color = Color.White.copy(alpha = 0.7f),
                        style = MaterialTheme.typography.labelSmall
                    )
                }
                IconButton(onClick = { vm.toggleFavorite(channel) }) {
                    Icon(
                        if (isFav) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = "Favourite",
                        tint = if (isFav) MaterialTheme.colorScheme.primary else Color.White
                    )
                }
                IconButton(onClick = { previous() }) {
                    Icon(Icons.Filled.SkipPrevious, contentDescription = "Previous channel", tint = Color.White)
                }
                IconButton(onClick = { next() }) {
                    Icon(Icons.Filled.SkipNext, contentDescription = "Next channel", tint = Color.White)
                }
            }
        }

        // Error
        error?.let { message ->
            Column(
                Modifier
                    .align(Alignment.Center)
                    .background(Color.Black.copy(alpha = 0.75f), MaterialTheme.shapes.large)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(message, color = Color.White, textAlign = TextAlign.Center)
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.Center) {
                    OutlinedButton(onClick = {
                        error = null
                        buffering = true
                        if (attemptState.intValue == 0) {
                            player.prepare()
                            player.play()
                        } else {
                            attemptState.intValue = 0   // shuru se dobara
                        }
                    }) { Text("Retry", color = Color.White) }
                    Spacer(Modifier.width(12.dp))
                    Button(onClick = { next() }) { Text("Next channel") }
                }
            }
        }
    }
}
