package io.legado.app.ui.video.player

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.MutableLiveData
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import io.legado.app.help.exoplayer.CastHelper
import io.legado.app.help.exoplayer.ExoPlayerHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class VideoPlayerViewModel(application: Application) : AndroidViewModel(application) {

    var exoPlayer: ExoPlayer? = null
        private set

    val isPlaying = MutableLiveData(false)
    val progress = MutableLiveData(0)
    val error = MutableLiveData<String?>()
    val isCasting = MutableLiveData(false)
    val castAvailable = MutableLiveData(false)

    private var progressJob: Job? = null
    private var currentUrl: String = ""
    private var currentTitle: String = ""

    fun initPlayer(context: Context, url: String, title: String, headers: Map<String, String>?) {
        currentUrl = url
        currentTitle = title
        exoPlayer = ExoPlayerHelper.createHttpExoPlayer(context).apply {
            val mediaItem = MediaItem.Builder().setUri(url).build()
            setMediaItem(mediaItem)
            prepare()
            playWhenReady = true
            this@VideoPlayerViewModel.isPlaying.value = true

            addListener(object : Player.Listener {
                override fun onPlaybackStateChanged(state: Int) {
                    when (state) {
                        Player.STATE_READY -> {
                            this@VideoPlayerViewModel.isPlaying.value = playWhenReady
                        }
                        Player.STATE_ENDED -> {
                            this@VideoPlayerViewModel.isPlaying.value = false
                        }
                        Player.STATE_IDLE -> {}
                        Player.STATE_BUFFERING -> {}
                    }
                }

                override fun onIsPlayingChanged(playing: Boolean) {
                    this@VideoPlayerViewModel.isPlaying.value = playing
                }

                override fun onPlayerError(e: PlaybackException) {
                    error.value = e.localizedMessage
                }
            })
        }
        startProgressTracking()
        initCast(context)
    }

    private fun initCast(context: Context) {
        castAvailable.value = CastHelper.init(context)
        if (castAvailable.value == true) {
            CastHelper.onCastStateChanged = { casting ->
                isCasting.postValue(casting)
                if (casting) {
                    CastHelper.loadMedia(currentUrl, currentTitle)
                }
            }
            CastHelper.onCastError = { msg ->
                error.postValue(msg)
            }
        }
    }

    fun getActivePlayer(): Player? = exoPlayer

    fun play() {
        exoPlayer?.playWhenReady = true
        this.isPlaying.value = true
    }

    fun pause() {
        exoPlayer?.playWhenReady = false
        this.isPlaying.value = false
    }

    fun release() {
        progressJob?.cancel()
        CastHelper.release()
        exoPlayer?.release()
        exoPlayer = null
    }

    private fun startProgressTracking() {
        progressJob?.cancel()
        progressJob = CoroutineScope(Dispatchers.Main).launch {
            while (isActive) {
                val player = exoPlayer ?: break
                val dur = player.duration
                if (dur > 0) {
                    progress.postValue((player.currentPosition * 100 / dur).toInt())
                }
                delay(500)
            }
        }
    }
}
