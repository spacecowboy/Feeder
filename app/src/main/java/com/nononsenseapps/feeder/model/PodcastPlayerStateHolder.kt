package com.nononsenseapps.feeder.model

import android.app.Application
import android.content.Intent
import androidx.compose.runtime.Immutable
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import com.nononsenseapps.feeder.R
import com.nononsenseapps.feeder.util.logDebug
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/** UI facade; PodcastPlaybackService owns the player and media session. */
class PodcastPlayerStateHolder(
    private val application: Application,
    private val coroutineScope: CoroutineScope,
) {
    private val _playerState = MutableStateFlow(PodcastPlayerState())
    val playerState: StateFlow<PodcastPlayerState> = _playerState.asStateFlow()

    private var player: Player? = null
    private var service: PodcastPlaybackService? = null
    private var progressJob: Job? = null
    private var pendingStart = false

    fun playLink(link: String) {
        if (link.isBlank()) return
        _playerState.value = PodcastPlayerState(audioUrl = link, isVisible = true, isLoading = true)
        pendingStart = true
        try {
            val intent = Intent(application, PodcastPlaybackService::class.java)
            intent.action = PodcastPlaybackService.ACTION_PREPARE
            ContextCompat.startForegroundService(application, intent)
        } catch (error: Exception) {
            pendingStart = false
            logDebug(LOG_TAG, "Failed to start podcast service", error)
            _playerState.update { it.copy(isLoading = false, errorMessage = application.getString(R.string.audio_playback_failed)) }
        }
    }

    internal fun attach(
        owner: PodcastPlaybackService,
        player: Player,
    ) {
        service = owner
        this.player = player
        player.addListener(
            object : Player.Listener {
                override fun onPlayerError(error: PlaybackException) {
                    logDebug(LOG_TAG, "Podcast playback failed", error)
                }

                override fun onEvents(
                    player: Player,
                    events: Player.Events,
                ) {
                    if (this@PodcastPlayerStateHolder.player === player) updatePosition()
                }
            },
        )
        progressJob?.cancel()
        progressJob =
            coroutineScope.launch(Dispatchers.Main.immediate) {
                while (isActive) {
                    updatePosition()
                    delay(500)
                }
            }
    }

    internal fun prepare() {
        // External controllers may control this episode, not select arbitrary URLs.
        if (!pendingStart) {
            if (!_playerState.value.isVisible) service?.stopSelf()
            return
        }
        pendingStart = false
        val state = _playerState.value
        val item =
            MediaItem
                .Builder()
                .setMediaId(state.audioUrl)
                .setUri(state.audioUrl)
                .setMediaMetadata(
                    MediaMetadata
                        .Builder()
                        .setTitle(state.audioUrl.toUri().lastPathSegment ?: application.getString(R.string.play_audio))
                        .setArtist(application.getString(R.string.app_name))
                        .build(),
                ).build()
        player?.apply {
            setMediaItem(item, state.positionMillis.toLong())
            prepare()
            play()
        }
    }

    fun play() {
        val state = _playerState.value
        if (!state.isVisible) return
        val player = player
        if (player == null) {
            playLink(state.audioUrl)
            return
        }
        if (player.playbackState == Player.STATE_ENDED) player.seekTo(0)
        if (player.playbackState == Player.STATE_IDLE) player.prepare()
        player.play()
    }

    fun pause() {
        player?.pause()
    }

    fun stop() {
        pendingStart = false
        _playerState.value = PodcastPlayerState()
        progressJob?.cancel()
        player?.stop()
        player?.clearMediaItems()
        service?.stopForeground(android.app.Service.STOP_FOREGROUND_REMOVE)
        service?.stopSelf()
    }

    fun seekBy(deltaMillis: Int) = seekTo(_playerState.value.positionMillis + deltaMillis)

    fun seekTo(positionMillis: Int) {
        if (!_playerState.value.canSeek) return
        player?.seekTo(positionMillis.coerceIn(0, _playerState.value.durationMillis).toLong())
        updatePosition()
    }

    private fun updatePosition() {
        val player = player ?: return
        if (pendingStart || !_playerState.value.isVisible || player.mediaItemCount == 0) return
        val error = player.playerError
        _playerState.update {
            it.copy(
                isLoading = player.playbackState == Player.STATE_BUFFERING && player.duration < 0,
                isBuffering = player.playbackState == Player.STATE_BUFFERING,
                isPlaying = error == null && player.playWhenReady && player.playbackState != Player.STATE_ENDED && player.playbackState != Player.STATE_IDLE,
                canSeek = error == null && player.isCurrentMediaItemSeekable,
                durationMillis = if (player.duration >= 0) player.duration.coerceAtMost(Int.MAX_VALUE.toLong()).toInt() else it.durationMillis,
                positionMillis = if (error == null) player.currentPosition.coerceIn(0, Int.MAX_VALUE.toLong()).toInt() else it.positionMillis,
                errorMessage = if (error != null) application.getString(R.string.audio_playback_failed) else null,
            )
        }
    }

    internal fun detach(owner: PodcastPlaybackService) {
        if (service !== owner) return
        updatePosition()
        progressJob?.cancel()
        player = null
        service = null
        if (!pendingStart) {
            _playerState.update { it.copy(isPlaying = false, isBuffering = false, isLoading = false, canSeek = false) }
        }
    }

    companion object {
        private const val LOG_TAG = "FEEDER_PODCAST"
    }
}

@Immutable
data class PodcastPlayerState(
    val audioUrl: String = "",
    val isVisible: Boolean = false,
    val isLoading: Boolean = false,
    val isBuffering: Boolean = false,
    val isPlaying: Boolean = false,
    val canSeek: Boolean = false,
    val durationMillis: Int = 0,
    val positionMillis: Int = 0,
    val errorMessage: String? = null,
)
