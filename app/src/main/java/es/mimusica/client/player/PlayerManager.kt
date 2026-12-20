package es.mimusica.client.player

import android.content.ComponentName
import android.content.Context
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import es.mimusica.client.data.ApiClient
import es.mimusica.client.data.Track
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class PlayerUiState(
    val connected: Boolean = false,
    val playing: Boolean = false,
    val buffering: Boolean = false,
    val positionMs: Long = 0,
    val durationMs: Long = 0,
    val bufferedPct: Int = 0,
    val itemIndex: Int = -1,
    val itemCount: Int = 0,
    val currentId: String? = null,
    val currentTitle: String? = null,
    val currentArtist: String? = null,
    val currentAlbum: String? = null,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val shuffle: Boolean = false,
    val error: String? = null,
)

/** Convierte una pista en elemento de la cola con su URL absoluta. */
fun Track.toMediaItem(baseUrl: String): MediaItem {
    val md = MediaMetadata.Builder()
        .setTitle(title)
        .setArtist(artistName)
        .setAlbumTitle(album.ifBlank { null })
        .setTrackNumber(track)
        .setDurationMs(if (duration != null) duration!!.toLong() * 1000L else null)
        .build()
    return MediaItem.Builder()
        .setMediaId(id)
        .setUri(ApiClient.absoluteUrl(baseUrl, url))
        .setMediaMetadata(md)
        .build()
}

/**
 * Fachada única del reproductor para toda la UI. Se conecta al MediaSessionService
 * y publica el estado en un [StateFlow] (sondeo ligero + reconexión automática).
 */
object PlayerManager {

    private val _state = MutableStateFlow(PlayerUiState())
    val state: StateFlow<PlayerUiState> = _state.asStateFlow()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var controller: MediaController? = null
    private var pollJob: Job? = null
    private var reconnectJob: Job? = null
    private var appContext: Context? = null
    @Volatile private var connecting = false

    // ------------------------------------------------------------ conexión

    suspend fun connect(context: Context) {
        appContext = context.applicationContext
        controller?.let { if (it.isConnected) { startPolling(); return } }
        if (connecting) return
        connecting = true
        try {
            val ctx = appContext!!
            val token = SessionToken(ctx, ComponentName(ctx, MusicaService::class.java))
            val future = MediaController.Builder(ctx, token)
                .setListener(object : MediaController.Listener {
                    override fun onDisconnected(ctrl: MediaController) {
                        controller = null
                        _state.value = _state.value.copy(connected = false, playing = false)
                        scheduleReconnect()
                    }
                })
                .buildAsync()
            val ctrl = withContext(Dispatchers.IO) { future.get() }
            controller = ctrl
            _state.value = _state.value.copy(connected = true, error = null)
            startPolling()
        } catch (e: Exception) {
            _state.value = _state.value.copy(connected = false, error = e.localizedMessage)
            scheduleReconnect()
        } finally {
            connecting = false
        }
    }

    private fun scheduleReconnect() {
        reconnectJob?.cancel()
        reconnectJob = scope.launch {
            delay(2500)
            val ctx = appContext ?: return@launch
            connect(ctx)
        }
    }

    private suspend fun ensureConnected(): MediaController? {
        controller?.let { if (it.isConnected) return it }
        val ctx = appContext ?: return null
        connect(ctx)
        return controller?.takeIf { it.isConnected }
    }

    // ------------------------------------------------------------ sondeo de estado

    private fun startPolling() {
        pollJob?.cancel()
        pollJob = scope.launch {
            while (isActive) {
                val c = controller ?: break
                if (!c.isConnected) break
                val item = c.currentMediaItem
                _state.value = _state.value.copy(
                    connected = true,
                    playing = c.isPlaying,
                    buffering = c.playbackState == Player.STATE_BUFFERING,
                    positionMs = c.currentPosition.coerceAtLeast(0),
                    durationMs = c.duration.takeIf { it > 0 } ?: 0L,
                    bufferedPct = c.bufferedPercentage,
                    itemIndex = c.currentMediaItemIndex,
                    itemCount = c.mediaItemCount,
                    currentId = item?.mediaId,
                    currentTitle = item?.mediaMetadata?.title?.toString(),
                    currentArtist = item?.mediaMetadata?.artist?.toString(),
                    currentAlbum = item?.mediaMetadata?.albumTitle?.toString(),
                    repeatMode = c.repeatMode,
                    shuffle = c.shuffleModeEnabled,
                    error = c.playerError?.errorCodeName,
                )
                delay(if (c.isPlaying) 250 else 900)
            }
        }
    }

    // ------------------------------------------------------------ comandos

    fun playQueue(items: List<MediaItem>, startIndex: Int) {
        if (items.isEmpty()) return
        scope.launch {
            val c = ensureConnected() ?: return@launch
            val idx = startIndex.coerceIn(0, items.size - 1)
            c.setMediaItems(items, idx, 0L)
            c.prepare()
            c.play()
        }
    }

    fun togglePlayPause() {
        scope.launch {
            val c = ensureConnected() ?: return@launch
            if (c.playWhenReady) c.pause() else c.play()
        }
    }

    fun next() {
        scope.launch {
            val c = ensureConnected() ?: return@launch
            if (c.hasNextMediaItem()) c.seekToNextMediaItem()
        }
    }

    fun prev() {
        scope.launch {
            val c = ensureConnected() ?: return@launch
            val pos = _state.value.positionMs
            when {
                pos > 3000 -> c.seekTo(0)
                c.hasPreviousMediaItem() -> c.seekToPreviousMediaItem()
                else -> c.seekTo(0)
            }
        }
    }

    fun seekTo(ms: Long) {
        controller?.seekTo(ms)
    }

    fun toggleShuffle() {
        scope.launch {
            val c = ensureConnected() ?: return@launch
            c.setShuffleModeEnabled(!c.shuffleModeEnabled)
        }
    }

    fun setShuffle(on: Boolean) {
        scope.launch {
            val c = ensureConnected() ?: return@launch
            c.setShuffleModeEnabled(on)
        }
    }

    fun cycleRepeat() {
        scope.launch {
            val c = ensureConnected() ?: return@launch
            c.setRepeatMode(
                when (c.repeatMode) {
                    Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                    Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                    else -> Player.REPEAT_MODE_OFF
                }
            )
        }
    }

    fun stopAndClear() {
        val c = controller ?: return
        c.pause()
        c.clearMediaItems()
    }
}
