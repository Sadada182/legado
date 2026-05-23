package io.legado.app.ui.video.player

import android.annotation.SuppressLint
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.os.Bundle
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.SeekBar
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.mediarouter.app.MediaRouteButton
import io.legado.app.R
import io.legado.app.help.exoplayer.CastHelper
import io.legado.app.utils.dpToPx
import io.legado.app.utils.gone
import io.legado.app.utils.invisible
import io.legado.app.utils.visible
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class VideoPlayerActivity : AppCompatActivity() {

    private val viewModel by viewModels<VideoPlayerViewModel>()
    private var playerView: androidx.media3.ui.PlayerView? = null
    private var controlsContainer: View? = null
    private var seekBar: SeekBar? = null
    private var btnPlayPause: View? = null
    private var btnFullscreen: View? = null
    private var btnCast: View? = null
    private var mediaRouteButton: MediaRouteButton? = null
    private var controlsJob: Job? = null

    @SuppressLint("ClickableViewAccessibility")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_video_player)

        playerView = findViewById(R.id.player_view)
        controlsContainer = findViewById(R.id.video_controls)
        seekBar = findViewById(R.id.seek_bar)
        btnPlayPause = findViewById(R.id.btn_play_pause)
        btnFullscreen = findViewById(R.id.btn_fullscreen)
        btnCast = findViewById(R.id.btn_cast)

        val playUrl = intent.getStringExtra("playUrl") ?: return finish()
        val title = intent.getStringExtra("title") ?: ""
        val headers: HashMap<String, String>? =
            intent.getSerializableExtra("headers") as? HashMap<String, String>

        supportActionBar?.title = title
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        viewModel.initPlayer(this, playUrl, title, headers)

        playerView?.player = viewModel.exoPlayer
        playerView?.useController = false

        setupControls()
        setupCastButton()
        setupGestureDetector()

        viewModel.isPlaying.observe(this) { playing ->
            btnPlayPause?.isSelected = playing
        }

        viewModel.isCasting.observe(this) { casting ->
            mediaRouteButton?.isSelected = casting
        }
    }

    private fun setupControls() {
        btnPlayPause?.setOnClickListener {
            if (viewModel.isPlaying.value == true) {
                viewModel.pause()
            } else {
                viewModel.play()
            }
        }

        btnFullscreen?.setOnClickListener {
            toggleFullscreen()
        }

        seekBar?.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar, progress: Int, fromUser: Boolean) {
                if (fromUser) {
                    val player = viewModel.getActivePlayer()
                    val duration = player?.duration ?: 0
                    player?.seekTo((duration * progress / 100).toLong())
                }
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        viewModel.progress.observe(this) { progress ->
            seekBar?.progress = progress
        }

        playerView?.setOnClickListener {
            toggleControls()
        }
    }

    private fun setupCastButton() {
        viewModel.castAvailable.observe(this) { available ->
            if (available) {
                val castBtn = btnCast ?: return@observe
                castBtn.gone()

                mediaRouteButton = MediaRouteButton(this).apply {
                    val size = 48.dpToPx()
                    layoutParams = android.widget.LinearLayout.LayoutParams(size, size)
                }

                val parent = castBtn.parent as? android.view.ViewGroup
                val index = parent?.indexOfChild(castBtn) ?: -1
                parent?.removeView(castBtn)
                if (index >= 0) {
                    parent?.addView(mediaRouteButton, index)
                } else {
                    parent?.addView(mediaRouteButton)
                }
            }
        }
    }

    private val gestureDetector = GestureDetector(this, object : GestureDetector.SimpleOnGestureListener() {
        override fun onDoubleTap(e: MotionEvent): Boolean {
            if (viewModel.isPlaying.value == true) viewModel.pause()
            else viewModel.play()
            return true
        }

        override fun onSingleTapConfirmed(e: MotionEvent): Boolean {
            toggleControls()
            return true
        }

        override fun onScroll(
            e1: MotionEvent?,
            e2: MotionEvent,
            distanceX: Float,
            distanceY: Float
        ): Boolean {
            val screenWidth = resources.displayMetrics.widthPixels.toFloat()
            val x = e2.x
            val delta = distanceY / resources.displayMetrics.heightPixels.toFloat()

            if (x < screenWidth / 3) {
                adjustBrightness(-delta)
            } else if (x > screenWidth * 2 / 3) {
                adjustVolume(-delta)
            } else {
                seekBar?.let { sb ->
                    val newProgress = sb.progress + (if (delta > 0) 1 else -1)
                    sb.progress = newProgress.coerceIn(0, 100)
                }
            }
            return true
        }
    })

    @SuppressLint("ClickableViewAccessibility")
    private fun setupGestureDetector() {
        playerView?.setOnTouchListener { _, event ->
            gestureDetector.onTouchEvent(event)
            true
        }
    }

    private fun toggleControls() {
        if (controlsContainer?.visibility == View.VISIBLE) {
            hideControls()
        } else {
            showControls()
        }
    }

    private fun showControls() {
        controlsContainer?.visible()
        supportActionBar?.show()
        controlsJob?.cancel()
        controlsJob = lifecycleScope.launch {
            delay(5000)
            if (isActive) hideControls()
        }
    }

    private fun hideControls() {
        controlsContainer?.invisible()
        supportActionBar?.hide()
        window.decorView.systemUiVisibility = (
            View.SYSTEM_UI_FLAG_FULLSCREEN
                or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_IMMERSIVE
            )
    }

    private fun adjustBrightness(delta: Float) {
        val params = window.attributes
        params.screenBrightness = (params.screenBrightness + delta).coerceIn(0.01f, 1f)
        window.attributes = params
    }

    private fun adjustVolume(delta: Float) {
        val audioManager = getSystemService(AUDIO_SERVICE) as android.media.AudioManager
        val maxVolume = audioManager.getStreamMaxVolume(android.media.AudioManager.STREAM_MUSIC)
        val currentVolume = audioManager.getStreamVolume(android.media.AudioManager.STREAM_MUSIC)
        val newVolume = (currentVolume + (delta * maxVolume).toInt()).coerceIn(0, maxVolume)
        audioManager.setStreamVolume(android.media.AudioManager.STREAM_MUSIC, newVolume, 0)
    }

    private fun toggleFullscreen() {
        if (resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE) {
            requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        } else {
            requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        }
    }

    override fun onPause() {
        super.onPause()
        if (!isFinishing && !CastHelper.isCasting) viewModel.pause()
    }

    override fun onDestroy() {
        super.onDestroy()
        mediaRouteButton = null
        viewModel.release()
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        val isLandscape = newConfig.orientation == Configuration.ORIENTATION_LANDSCAPE
        window.apply {
            if (isLandscape) {
                addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN)
            } else {
                clearFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN)
            }
        }
    }
}
