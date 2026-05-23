package io.legado.app.service

import android.annotation.SuppressLint
import android.app.PendingIntent
import androidx.lifecycle.lifecycleScope
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import io.legado.app.constant.AppLog
import io.legado.app.help.config.AppConfig
import io.legado.app.help.tts.EdgeTTS
import io.legado.app.model.ReadBook
import io.legado.app.utils.servicePendingIntent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers.IO
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@SuppressLint("UnsafeOptInUsageError")
class EdgeReadAloudService : BaseReadAloudService(), Player.Listener {

    private val exoPlayer: ExoPlayer by lazy {
        ExoPlayer.Builder(this)
            .setLoadControl(
                DefaultLoadControl.Builder().setBufferDurationsMs(
                    1800_000_000,
                    1800_000_000,
                    DefaultLoadControl.DEFAULT_BUFFER_FOR_PLAYBACK_MS,
                    DefaultLoadControl.DEFAULT_BUFFER_FOR_PLAYBACK_AFTER_REBUFFER_MS
                ).build()
            )
            .build()
    }

    private var playJob: Job? = null
    private var voiceName: String = "zh-CN-XiaoxiaoNeural"
    private var rateHint: String = "+0%"
    private var pitchHint: String = "+0Hz"
    private var tempAudioFile: File? = null

    override fun onCreate() {
        super.onCreate()
        val engine = AppConfig.ttsEngine
        if (!engine.isNullOrBlank() && engine.startsWith("edge:")) {
            val rest = engine.removePrefix("edge:")
            val parts = rest.split("|")
            voiceName = parts.getOrElse(0) { "zh-CN-XiaoxiaoNeural" }
            rateHint = parts.getOrElse(1) { "+0%" }
            pitchHint = parts.getOrElse(2) { "+0Hz" }
        }
        exoPlayer.addListener(this)
    }

    override fun onDestroy() {
        super.onDestroy()
        playJob?.cancel()
        exoPlayer.release()
        tempAudioFile?.delete()
    }

    override fun play() {
        pageChanged = false
        exoPlayer.stop()
        if (!requestFocus()) return
        if (contentList.isEmpty()) {
            AppLog.putDebug("Edge TTS: 朗读列表为空")
            ReadBook.readAloud()
        } else {
            super.play()
            playJob?.cancel()
            playJob = lifecycleScope.launch {
                exoPlayer.stop()
                speakLoop()
            }
        }
    }

    override fun playStop() {
        exoPlayer.stop()
        playJob?.cancel()
        tempAudioFile?.delete()
    }

    override fun resumeReadAloud() {
        super.resumeReadAloud()
        if (pageChanged) {
            play()
        } else {
            exoPlayer.playWhenReady = true
        }
    }

    override fun upSpeechRate(reset: Boolean) {
        exoPlayer.stop()
        val speed = AppConfig.speechRatePlay + 5
        rateHint = when {
            speed >= 20 -> "+40%"
            speed >= 15 -> "+20%"
            speed >= 10 -> "+0%"
            speed >= 5  -> "-20%"
            else        -> "-40%"
        }
        playJob?.cancel()
        playJob = lifecycleScope.launch {
            exoPlayer.stop()
            speakLoop()
        }
    }

    private suspend fun CoroutineScope.speakLoop() {
        for (i in nowSpeak until contentList.size) {
            ensureActive()
            val rawText = contentList[i]
            val text = if (i == nowSpeak && paragraphStartPos > 0) {
                rawText.drop(paragraphStartPos)
            } else rawText

            if (text.isBlank()) {
                readAloudNumber += rawText.length + 1 - paragraphStartPos
                paragraphStartPos = 0
                continue
            }

            upTtsProgress(readAloudNumber + 1)

            val bytes = withContext(IO) {
                EdgeTTS.synthesizeToBytes(text, voiceName, rateHint, pitchHint)
            }

            tempAudioFile?.delete()
            tempAudioFile = File(cacheDir, "edge_tts_${i}.mp3").also { f ->
                f.parentFile?.mkdirs()
                f.writeBytes(bytes)
            }

            val mediaItem = MediaItem.fromUri(tempAudioFile!!.toURI().toString())
            exoPlayer.setMediaItem(mediaItem)
            exoPlayer.prepare()
            exoPlayer.playWhenReady = true

            // Wait for this paragraph to finish playing
            while (isActive) {
                val state = exoPlayer.playbackState
                if (state == Player.STATE_ENDED) break
                if (state == Player.STATE_IDLE && exoPlayer.duration > 0) break

                val dur = exoPlayer.duration
                val pos = exoPlayer.currentPosition
                if (dur > 0 && pos >= dur - 200) break
                delay(100)
            }

            readAloudNumber += rawText.length + 1 - paragraphStartPos
            paragraphStartPos = 0

            if (i + 1 >= contentList.size && isActive) {
                nextChapter()
            }
        }
    }

    override fun onPlaybackStateChanged(state: Int) {}

    override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
        AppLog.putDebug("Edge TTS error: ${error.localizedMessage}")
    }

    override fun onIsPlayingChanged(isPlaying: Boolean) {}

    override fun aloudServicePendingIntent(actionStr: String): PendingIntent? {
        return servicePendingIntent<EdgeReadAloudService>(actionStr)
    }
}
