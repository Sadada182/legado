package io.legado.app.help.exoplayer

import android.content.Context
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import com.google.android.gms.cast.framework.CastContext
import com.google.android.gms.cast.framework.Session
import com.google.android.gms.cast.framework.SessionManagerListener
import com.google.android.gms.cast.MediaInfo
import com.google.android.gms.cast.MediaMetadata
import com.google.android.gms.cast.framework.media.RemoteMediaClient

object CastHelper {

    private var castContext: CastContext? = null
    var isCasting: Boolean = false
        private set
    var onCastStateChanged: ((Boolean) -> Unit)? = null
    var onCastError: ((String) -> Unit)? = null
    private var pendingMediaUrl: String? = null
    private var pendingMediaTitle: String? = null

    fun init(context: Context): Boolean {
        return try {
            castContext = CastContext.getSharedInstance(context.applicationContext)
            castContext?.sessionManager?.addSessionManagerListener(sessionListener)
            isCasting = castContext?.sessionManager?.currentCastSession != null
            true
        } catch (e: Exception) {
            castContext = null
            false
        }
    }

    fun isCastAvailable(): Boolean = castContext != null

    fun getCastContext(): CastContext? = castContext

    fun loadMedia(url: String, title: String) {
        pendingMediaUrl = url
        pendingMediaTitle = title
        castIfReady()
    }

    private fun castIfReady() {
        val session = castContext?.sessionManager?.currentCastSession ?: return
        val remoteClient = session.remoteMediaClient ?: return
        val url = pendingMediaUrl ?: return
        val title = pendingMediaTitle ?: ""

        val metadata = MediaMetadata(MediaMetadata.MEDIA_TYPE_MOVIE).apply {
            putString(MediaMetadata.KEY_TITLE, title)
        }

        val mediaInfo = MediaInfo.Builder(url)
            .setStreamType(MediaInfo.STREAM_TYPE_BUFFERED)
            .setContentType("video/*")
            .setMetadata(metadata)
            .build()

        remoteClient.load(mediaInfo)
        pendingMediaUrl = null
        pendingMediaTitle = null
    }

    fun release() {
        castContext?.sessionManager?.removeSessionManagerListener(sessionListener)
        castContext = null
    }

    private val sessionListener = object : SessionManagerListener<Session> {
        override fun onSessionStarted(session: Session, sessionId: String) {
            isCasting = true
            onCastStateChanged?.invoke(true)
            castIfReady()
        }

        override fun onSessionEnded(session: Session, error: Int) {
            isCasting = false
            onCastStateChanged?.invoke(false)
        }

        override fun onSessionResumed(session: Session, wasSuspended: Boolean) {
            isCasting = true
            onCastStateChanged?.invoke(true)
        }

        override fun onSessionSuspended(session: Session, reason: Int) {
            isCasting = false
        }

        override fun onSessionStarting(session: Session) {}
        override fun onSessionStartFailed(session: Session, error: Int) {
            onCastError?.invoke("Cast session start failed (error $error)")
        }

        override fun onSessionEnding(session: Session) {}
        override fun onSessionResuming(session: Session, sessionId: String) {}
        override fun onSessionResumeFailed(session: Session, error: Int) {}
    }
}
