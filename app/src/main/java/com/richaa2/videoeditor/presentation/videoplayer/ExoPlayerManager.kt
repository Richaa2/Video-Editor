package com.richaa2.videoeditor.presentation.videoplayer

import android.content.Context
import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow


class ExoPlayerManager(private val context: Context) {

    private var _player: ExoPlayer? = null
    val player: ExoPlayer?
        get() = _player

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _duration = MutableStateFlow(0L)
    val duration: StateFlow<Long> = _duration.asStateFlow()
    
    fun initializePlayer(videoUri: Uri) {
        releasePlayer()

        _player = ExoPlayer.Builder(context).build().apply {
            val mediaItem = MediaItem.fromUri(videoUri)
            setMediaItem(mediaItem)
            prepare()

            addListener(object : Player.Listener {
                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    _isPlaying.value = isPlaying
                }

                override fun onPlaybackStateChanged(playbackState: Int) {
                    if (playbackState == Player.STATE_READY) {
                        _duration.value = duration
                    }
                }
            })
        }
    }
    
    fun play() {
        _player?.play()
    }
    
    fun pause() {
        _player?.pause()
    }
    
    fun togglePlayPause() {
        _player?.let { player ->
            if (player.isPlaying) {
                pause()
            } else {
                play()
            }
        }
    }
    
    fun seekTo(positionMs: Long) {
        _player?.seekTo(positionMs)
    }

    fun getCurrentPosition(): Long {
        return _player?.currentPosition ?: 0L
    }
    
    fun getDuration(): Long {
        return _player?.duration ?: 0L
    }
    
    fun releasePlayer() {
        _player?.release()
        _player = null
        _isPlaying.value = false
        _duration.value = 0L
    }
    
    fun getPlaybackState(): Int {
        return _player?.playbackState ?: Player.STATE_IDLE
    }
    
    fun isReady(): Boolean {
        return _player?.playbackState == Player.STATE_READY
    }
}
