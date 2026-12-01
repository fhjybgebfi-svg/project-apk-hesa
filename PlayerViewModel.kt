package com.xhsa.forever

import android.app.Application
import android.content.ComponentName
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class PlayerUiState(
    val currentTrack: Track? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val queue: List<Track> = emptyList(),
)

class PlayerViewModel(app: Application) : AndroidViewModel(app) {
    private var controller: MediaController? = null
    private var controllerFuture: ListenableFuture<MediaController>? = null

    private val _state = MutableStateFlow(PlayerUiState())
    val state: StateFlow<PlayerUiState> = _state.asStateFlow()

    private val _tracks = MutableStateFlow<List<Track>>(emptyList())
    val tracks: StateFlow<List<Track>> = _tracks.asStateFlow()

    init {
        connectController()
        viewModelScope.launch { refreshLibrary() }
        viewModelScope.launch {
            while (true) {
                syncPosition()
                delay(500)
            }
        }
    }

    private fun connectController() {
        val ctx = getApplication<Application>()
        val token = SessionToken(ctx, ComponentName(ctx, PlayerService::class.java))
        val future = MediaController.Builder(ctx, token).buildAsync()
        controllerFuture = future
        future.addListener({
            controller = future.get()
            controller?.addListener(playerListener)
            syncPosition()
        }, ContextCompat.getMainExecutor(ctx))
    }

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) { syncPosition() }
        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) { syncPosition() }
        override fun onPlaybackStateChanged(playbackState: Int) { syncPosition() }
    }

    private fun syncPosition() {
        val c = controller ?: return
        val idx = c.currentMediaItemIndex.coerceAtLeast(0)
        val track = _tracks.value.getOrNull(idx)
        val durFromPlayer = c.duration
        val durationMs = if (durFromPlayer > 0) durFromPlayer else (track?.duration ?: 0L)
        _state.value = PlayerUiState(
            currentTrack = track,
            isPlaying = c.isPlaying,
            positionMs = c.currentPosition.coerceAtLeast(0L),
            durationMs = durationMs,
            queue = _tracks.value,
        )
    }

    suspend fun refreshLibrary() = withContext(Dispatchers.IO) {
        _tracks.value = MediaScanner.scan(getApplication())
    }

    fun playTrack(track: Track, all: List<Track>) {
        val c = controller ?: return
        val items = all.map {
            MediaItem.Builder().setMediaId(it.id.toString()).setUri(it.uri).build()
        }
        val startIdx = all.indexOf(track).coerceAtLeast(0)
        c.setMediaItems(items, startIdx, 0L)
        c.prepare()
        c.play()
    }

    fun togglePlayPause() {
        val c = controller ?: return
        if (c.isPlaying) c.pause() else c.play()
    }

    fun seekTo(ms: Long) { controller?.seekTo(ms) }

    fun next() {
        val c = controller ?: return
        if (c.hasNextMediaItem()) c.seekToNextMediaItem() else c.seekTo(0, 0L)
    }

    fun prev() {
        val c = controller ?: return
        if (c.currentPosition > 3000L) c.seekTo(0L)
        else if (c.hasPreviousMediaItem()) c.seekToPreviousMediaItem()
        else c.seekTo(0L)
    }

    override fun onCleared() {
        controller?.removeListener(playerListener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        super.onCleared()
    }
}